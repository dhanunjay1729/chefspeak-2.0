import { Capacitor, registerPlugin } from '@capacitor/core';
import { useEffect, useRef, useState } from 'react';

const voice = registerPlugin('CookingVoice');

export function CookingVoice({ tts, next, back, repeat, timer, busy }) {
  const [enabled, setEnabled] = useState(false);
  const [message, setMessage] = useState('');
  const actions = useRef({});
  useEffect(() => {
    actions.current = { next, back, repeat, timer, busy };
  });

  useEffect(() => {
    if (!enabled) return;
    let active = true;
    let retry;
    function stop(reason) {
      if (!active) return;
      active = false;
      clearTimeout(retry);
      clearTimeout(limit);
      document.removeEventListener('visibilitychange', hidden);
      void voice.stop();
      if (reason) {
        setEnabled(false);
        setMessage(reason);
      }
    }
    function hidden() {
      if (document.hidden) stop('Voice off');
    }
    const limit = setTimeout(() => stop('Voice session ended'), 120000);
    document.addEventListener('visibilitychange', hidden);
    async function listen() {
      if (!active) return;
      if (tts.isPlaying) {
        setMessage('Waiting for narration');
        retry = setTimeout(listen, 400);
        return;
      }
      const request = tts.requestId;
      const playback = tts.playAttempt;
      try {
        setMessage('Listening…');
        const { text } = await voice.listen();
        if (!active) return;
        if (!tts.isPlaying && request === tts.requestId && playback === tts.playAttempt) {
          const command = text.trim().toLowerCase().replace(/[.!?]+$/, '');
          const current = actions.current;
          switch (command) {
            case 'next': case 'next step': current.next(); break;
            case 'previous': case 'previous step': case 'go back': current.back(); break;
            case 'repeat': case 'repeat step': current.repeat(); break;
            case 'start timer':
              if (current.busy) setMessage('Timer already running');
              else if (current.timer) current.timer();
              else setMessage('No timer for this step');
              break;
            case 'stop listening': return stop('Voice off');
            default: if (command) setMessage('Try saying “next step”');
          }
        }
        retry = setTimeout(listen, 1200);
      } catch {
        stop('Voice stopped. Check microphone and speech recognition settings.');
      }
    }
    listen();
    return () => stop();
  }, [enabled, tts]);

  if (Capacitor.getPlatform() !== 'android') return null;
  async function toggle() {
    if (enabled) {
      setMessage('');
      setEnabled(false);
      return;
    }
    try {
      const { mic } = await voice.requestPermissions();
      if (mic === 'granted' && !document.hidden) setEnabled(true);
      else setMessage('Allow microphone access to use voice commands.');
    } catch {
      setMessage('Voice input unavailable');
    }
  }
  return <div className="mb-3 text-sm">
    <button type="button" aria-pressed={enabled} onClick={toggle}
      className="rounded-full bg-emerald-700 px-4 py-2 font-medium text-white">
      {enabled ? 'Stop listening' : 'Enable voice · 2 min'}
    </button>
    <span className="ml-2" role="status">{message}</span>
    <p className="mt-2">Say “next”, “previous”, “repeat”, “start timer” or “stop listening” between steps.</p>
    {!enabled && <p>Android speech recognition may send audio to its provider.</p>}
  </div>;
}
