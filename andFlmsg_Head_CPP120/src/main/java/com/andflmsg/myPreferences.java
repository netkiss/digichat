/*
 * Preferences.java  
 *   
 * Copyright (C) 2011 John Douyere (VK2ETA)  
 *   
 * This program is distributed in the hope that it will be useful,  
 * but WITHOUT ANY WARRANTY; without even the implied warranty of  
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the  
 * GNU General Public License for more details.  
 *   
 * You should have received a copy of the GNU General Public License  
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.  
 */

package com.andflmsg;

/**
 * @author John Douyere <vk2eta@gmail.com>
 */

import android.content.SharedPreferences;
import android.os.Bundle;
import android.preference.ListPreference;
import android.preference.Preference;
import android.preference.PreferenceActivity;
import android.preference.PreferenceScreen;

import android.app.role.RoleManager;
import android.content.Intent;
import android.os.Build;
import android.provider.Telephony;

import android.util.Log;
import android.widget.Toast;
import android.app.AlertDialog;

public class myPreferences extends PreferenceActivity {
  private static final int REQUEST_CODE_SMS_ROLE = 1001;
  private static final String TAG = "SMS_ROLE_DEBUG";

  public void requestDefaultSmsRole() {
    Log.d(TAG, ">>> requestDefaultSmsRole() вызван");

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
      Log.d(TAG, "Android 10+: используем RoleManager");

      RoleManager roleManager = getSystemService(RoleManager.class);

      // Проверка 1: доступен ли менеджер ролей
      if (roleManager == null) {
        Log.e(TAG, "RoleManager = null");
        return;
      }

      // Проверка 2: доступна ли роль SMS на этом устройстве
      if (!roleManager.isRoleAvailable(RoleManager.ROLE_SMS)) {
        Log.e(TAG, "Роль SMS не доступна на этом устройстве");
        return;
      }

      // Проверка 3: не является ли приложение уже дефолтным
      if (roleManager.isRoleHeld(RoleManager.ROLE_SMS)) {
        Log.i(TAG, "Приложение УЖЕ является дефолтным для SMS");
        onRoleGranted();
        return;
      }

      // Создаём и запускаем интент
      Intent intent = roleManager.createRequestRoleIntent(RoleManager.ROLE_SMS);
      if (intent == null) {
        Log.e(TAG, "createRequestRoleIntent вернул null");
        return;
      }

      Log.d(TAG, "Запускаем startActivityForResult (код=" + REQUEST_CODE_SMS_ROLE + ")");
      startActivityForResult(intent, REQUEST_CODE_SMS_ROLE);

    } else {
      // Android 4.4 - 9: старый метод
      Log.d(TAG, "Android < 10: используем ACTION_CHANGE_DEFAULT");
      Intent intent = new Intent(Telephony.Sms.Intents.ACTION_CHANGE_DEFAULT);
      intent.putExtra(Telephony.Sms.Intents.EXTRA_PACKAGE_NAME, getPackageName());
      startActivity(intent);
      // Примечание: старый метод не возвращает результат через onActivityResult
    }
  }

  // ОБЯЗАТЕЛЬНО: обработка результата запроса роли
  @Override
  protected void onActivityResult(int requestCode, int resultCode, Intent data) {
    super.onActivityResult(requestCode, resultCode, data);

    Log.d(TAG, "onActivityResult: requestCode=" + requestCode + ", resultCode=" + resultCode);

    if (requestCode == REQUEST_CODE_SMS_ROLE) {
      if (resultCode == RESULT_OK) {
        Log.i(TAG, "ПОЛЬЗОВАТЕЛЬ СОГЛАСИЛСЯ! Роль получена.");
        onRoleGranted();
      } else if (resultCode == RESULT_CANCELED) {
        Log.w(TAG, "Пользователь отменил запрос или диалог не показался.");
        showRoleDeniedMessage();
      } else {
        Log.e(TAG, "Неизвестный resultCode: " + resultCode);
      }
    }
  }

  // Действия после успешного получения роли
  private void onRoleGranted() {
    runOnUiThread(() -> {
      Toast.makeText(this, "Приложение теперь дефолтное для SMS", Toast.LENGTH_LONG).show();
      // Здесь можно обновить UI или начать работу с SMS
    });
  }

  // Сообщение при отказе
  private void showRoleDeniedMessage() {
    runOnUiThread(() -> {
      new AlertDialog.Builder(this)
          .setTitle("Доступ к SMS")
          .setMessage("Для работы функции необходимо сделать приложение стандартным для SMS.")
          .setPositiveButton("Повторить", (d, w) -> requestDefaultSmsRole())
          .setNegativeButton("Отмена", null)
          .show();
    });
  }

  @Override
  protected void onCreate(Bundle savedInstanceState) {
    super.onCreate(savedInstanceState);

    /*
     * No theme for the preferences as the checkboxes do not show on some devices.
     * Use system default instead.
     * //Set the Activity's Theme
     * int myTheme = config.getPreferenceI("APPTHEME", 0);
     * switch (myTheme) {
     * case 1:
     * setTheme(R.style.AndFlmsgStandardDark);
     * break;
     * 
     * case 2:
     * setTheme(R.style.AndFlmsgSmallScreen);
     * break;
     * default:
     * setTheme(R.style.AndFlmsgStandard);
     * break;
     * }
     */

    // Start from the fixed section of the preferences
    addPreferencesFromResource(R.xml.preferences);

    // Предлагать сделать приложение дефолтным для SMS только при входе в раздел PERSONAL DATA
    Preference personalDataPS = findPreference("userPS");
    if (personalDataPS != null) {
      personalDataPS.setOnPreferenceClickListener(preference -> {
        requestDefaultSmsRole();
        return false; // false — чтобы экран всё равно открылся
      });
    }

    // Находим кнопки проверки SMS по ключу из XML
    Preference testSmsSendPref = findPreference("TEST_SMS_SEND");
    if (testSmsSendPref != null) {
      testSmsSendPref.setOnPreferenceClickListener(preference -> {
        SmsController.send("Testing SMS-message");
        return true;
      });
    }

    Preference testSmsReadPref = findPreference("TEST_SMS_READ");
    if (testSmsReadPref != null) {
      testSmsReadPref.setOnPreferenceClickListener(preference -> {
        SmsController.SmsItem sms = SmsController.getLastSms();
        if (sms != null) {
          Toast.makeText(this, sms.body, Toast.LENGTH_LONG).show();
        } else {
          Toast.makeText(this, "There are no messages", Toast.LENGTH_LONG).show();
        }
        return true;
      });
    }

    if (Modem.numModes > 0) {
      ListPreference modulationPref = new ListPreference(this);
      modulationPref.setKey("MODULATION");
      modulationPref.setTitle(R.string.pref_Modulation);
      String[] entries = new String[Modem.numModes];
      for (int i = 0; i < Modem.numModes; i++) {
          entries[i] = Modem.modemCapListString[i];
      }
      modulationPref.setEntries(entries);
      modulationPref.setEntryValues(entries);
      modulationPref.setDefaultValue("OLIVIA_4_125");

      // добавляем прямо в корневой PreferenceScreen
      getPreferenceScreen().addPreference(modulationPref);
    }

  }

  @Override
  protected void onResume() {
    super.onResume();

    // Use instance field for listener
    // It will not be gc'd as long as this instance is kept referenced

    Digichat.splistener = new SharedPreferences.OnSharedPreferenceChangeListener() {
      public void onSharedPreferenceChanged(SharedPreferences prefs, String key) {
        // Implementation
        if (key.equals("AFREQUENCY") || key.equals("SLOWCPU") ||
            key.equals("MODULATION")) {
          Digichat.RXParamsChanged = true;
        }
      }
    };

    Digichat.mysp.registerOnSharedPreferenceChangeListener(Digichat.splistener);

  }

}
