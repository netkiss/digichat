package com.AndFlmsg;

import androidx.security.crypto.EncryptedSharedPreferences;
import androidx.security.crypto.MasterKeys;

import android.content.Context;
import android.content.SharedPreferences;

// SecurePreferences.java (обновлённый)
public class EmailSecurePreferences {
    private static SharedPreferences sharedPreferences;

    public static void init(Context context) {
        try {
            String masterKeyAlias = MasterKeys.getOrCreate(MasterKeys.AES256_GCM_SPEC);
            sharedPreferences = EncryptedSharedPreferences.create(
                    "secure_prefs",
                    masterKeyAlias,
                    context,
                    EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                    EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            );
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static void saveValue(String key, String value) {
        if (sharedPreferences != null && value != null) {
            sharedPreferences.edit().putString(key, value).apply();
        }
    }

    public static String getValue(String key, String defValue) {
        return sharedPreferences != null ? sharedPreferences.getString(key, defValue) : defValue;
    }

    // Специализированные методы (опционально)
    public static void saveEmailPassword(String password) {
        saveValue("EMAIL_PASSWORD", password);
    }

    public static String getEmailPassword() {
        return getValue("EMAIL_PASSWORD", null);
    }

    public static String getMyEmail() {
        return getValue("MY_EMAIL", null);
    }
}