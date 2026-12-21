package com.dhanunjay1729.chefspeak;

import com.getcapacitor.BridgeActivity;

public class MainActivity extends BridgeActivity {
    @Override
    public void onCreate(android.os.Bundle state) {
        registerPlugin(CookingVoice.class);
        super.onCreate(state);
    }
}
