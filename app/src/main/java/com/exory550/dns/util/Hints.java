package com.exory550.dns.util;

import android.text.InputType;
import androidx.preference.EditTextPreference;

/** Grey example text shown in an empty preference dialog field. */
public final class Hints {
    public static final int TEXT = InputType.TYPE_CLASS_TEXT;
    public static final int URL = InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI;
    public static final int NUMBER = InputType.TYPE_CLASS_NUMBER;

    private Hints() {
    }

    public static void set(EditTextPreference preference, int hint, int inputType) {
        preference.setOnBindEditTextListener(input -> {
            input.setHint(hint);
            input.setSingleLine(true);
            input.setInputType(inputType);
        });
    }
}
