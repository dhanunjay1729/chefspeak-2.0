package com.dhanunjay1729.chefspeak;

import android.Manifest;
import android.content.Intent;
import android.os.Bundle;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import com.getcapacitor.*;
import com.getcapacitor.annotation.CapacitorPlugin;
import com.getcapacitor.annotation.Permission;

@CapacitorPlugin(name = "CookingVoice", permissions = {
    @Permission(alias = "mic", strings = {Manifest.permission.RECORD_AUDIO})
})
public class CookingVoice extends Plugin {
    private SpeechRecognizer recognizer;
    private PluginCall pending;
    private boolean paused;
    private boolean ownsScreenFlag;

    private void keepAwake(boolean enabled) {
        var window = getActivity().getWindow();
        int flag = android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON;
        if (enabled && (window.getAttributes().flags & flag) == 0) {
            window.addFlags(flag);
            ownsScreenFlag = true;
        } else if (!enabled && ownsScreenFlag) {
            window.clearFlags(flag);
            ownsScreenFlag = false;
        }
    }

    @PluginMethod
    public void listen(PluginCall call) {
        getActivity().runOnUiThread(() -> {
            if (paused || pending != null || getPermissionState("mic") != PermissionState.GRANTED
                    || !SpeechRecognizer.isRecognitionAvailable(getContext())) {
                call.reject("Voice input unavailable");
                return;
            }
            keepAwake(true);
            pending = call;
            try {
                recognizer = SpeechRecognizer.createSpeechRecognizer(getContext());
                recognizer.setRecognitionListener(new Listener(call));
                Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
                intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
                intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "en-IN");
                intent.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1);
                recognizer.startListening(intent);
            } catch (RuntimeException error) {
                finish(call, null);
            }
        });
    }

    private void finish(PluginCall call, String text) {
        if (call == null || call != pending) return;
        pending = null;
        if (recognizer != null) {
            recognizer.destroy();
            recognizer = null;
        }
        if (text == null) call.reject("Voice input stopped");
        else call.resolve(new JSObject().put("text", text));
    }

    @PluginMethod
    public void stop(PluginCall call) {
        getActivity().runOnUiThread(() -> {
            keepAwake(false);
            finish(pending, null);
            call.resolve();
        });
    }

    @Override protected void handleOnResume() { paused = false; }
    @Override protected void handleOnPause() { paused = true; keepAwake(false); finish(pending, null); }
    @Override protected void handleOnDestroy() { keepAwake(false); finish(pending, null); }

    private class Listener implements RecognitionListener {
        private final PluginCall call;
        Listener(PluginCall call) { this.call = call; }
        public void onResults(Bundle results) {
            var matches = results.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
            finish(call, matches == null || matches.isEmpty() ? "" : matches.get(0));
        }
        public void onError(int error) {
            boolean silence = error == SpeechRecognizer.ERROR_NO_MATCH || error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT;
            finish(call, silence ? "" : null);
        }
        public void onReadyForSpeech(Bundle b) {}
        public void onBeginningOfSpeech() {}
        public void onRmsChanged(float rms) {}
        public void onBufferReceived(byte[] bytes) {}
        public void onEndOfSpeech() {}
        public void onPartialResults(Bundle b) {}
        public void onEvent(int type, Bundle b) {}
    }
}
