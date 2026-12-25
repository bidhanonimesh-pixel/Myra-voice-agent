package com.omnipersona.ai.service;

import android.inputmethodservice.InputMethodService;
import android.view.inputmethod.InputConnection;

/**
 * Custom AI Keyboard Service written in Java (demonstrating Java + Kotlin interoperability).
 * Allows OmniPersona AI to write directly inside any app's text field.
 */
public class OmniKeyboardService extends InputMethodService {

    private static OmniKeyboardService instance;

    @Override
    public void onCreate() {
        super.onCreate();
        instance = this;
    }

    public static void commitAiText(String text) {
        if (instance == null) return;
        InputConnection ic = instance.getCurrentInputConnection();
        if (ic != null) {
            ic.commitText(text, 1);
        }
    }

    @Override
    public void onDestroy() {
        instance = null;
        super.onDestroy();
    }
}
