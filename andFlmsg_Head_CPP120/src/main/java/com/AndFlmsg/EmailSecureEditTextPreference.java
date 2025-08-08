// SecureEditTextPreference.java

package com.AndFlmsg;

import android.preference.EditTextPreference;

import android.content.Context;
import android.util.AttributeSet;


public class EmailSecureEditTextPreference extends EditTextPreference {

    private EmailSecurePreferences securePreferences;

    public EmailSecureEditTextPreference(Context context, AttributeSet attrs) {
        super(context, attrs);
        securePreferences = new EmailSecurePreferences();
        // Убедись, что SecurePreferences.init() уже был вызван (лучше в Application)
    }

    @Override
    protected boolean persistString(String value) {
        if (shouldPersist()) {
            securePreferences.saveValue(getKey(), value); // Сохраняем зашифрованно
        }

        return true;
    }

    @Override
    protected String getPersistedString(String defaultReturnValue) {
        return shouldPersist() ? securePreferences.getValue(getKey(), defaultReturnValue) : defaultReturnValue;
    }


    protected boolean isPersisted() {
        // Просто проверяем, есть ли ключ в зашифрованных настройках
        return securePreferences.getValue(getKey(), null) != null;
    }
}