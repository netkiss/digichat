package com.AndFlmsg;

import android.Manifest;
import android.app.Activity;
import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Handler;
import android.os.Looper;
import android.telephony.SmsManager;
import android.widget.Toast;
import android.util.Log;

import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

public class SmsSender {

  private static final String TAG = "SmsSender";
  private static final int SMS_PERMISSION_CODE = 100;

  // =================================================================
  // 1. МЕТОД ОТПРАВКИ SMS
  // =================================================================
  public static void send(Context context, String message) {
    String recipient = config.getPreferenceS("GATE_TELEPHONE", "");

    if (recipient.isEmpty()) {
      showToast(context, "Номер получателя не указан");
      return;
    }

    if (message == null || message.isEmpty()) {
      showToast(context, "Сообщение пустое");
      return;
    }

    // Проверка прав
    if (!checkSmsPermission(context)) {
      requestSmsPermission((Activity) context);
      return;
    }

    // Отправка в отдельном потоке
    new Thread(() -> {
      try {
        SmsManager smsManager = SmsManager.getDefault();

        // Разбиваем длинное сообщение на части (160 символов)
        java.util.ArrayList<String> parts = smsManager.divideMessage(message);

        if (parts.size() <= 1) {
          smsManager.sendTextMessage(recipient, null, message, null, null);
        } else {
          smsManager.sendMultipartTextMessage(recipient, null, parts, null, null);
        }

        Log.d(TAG, "SMS отправлен на: " + recipient);
        showToast(context, "SMS отправлено");

      } catch (Exception e) {
        Log.e(TAG, "Ошибка отправки SMS: " + e.getMessage(), e);
        showToast(context, "Ошибка: " + e.getLocalizedMessage());
      }
    }).start();
  }

  // =================================================================
  // 2. ПРОВЕРКА И ЗАПРОС РАЗРЕШЕНИЙ
  // =================================================================
  private static boolean checkSmsPermission(Context context) {
    return ContextCompat.checkSelfPermission(context,
        Manifest.permission.SEND_SMS) == PackageManager.PERMISSION_GRANTED;
  }

  private static void requestSmsPermission(Activity activity) {
    ActivityCompat.requestPermissions(activity,
        new String[] { Manifest.permission.SEND_SMS },
        SMS_PERMISSION_CODE);
  }

  // =================================================================
  // 3. ВСПОМОГАТЕЛЬНЫЙ МЕТОД ДЛЯ TOAST (из любого потока)
  // =================================================================
  private static void showToast(Context context, String text) {
    new Handler(Looper.getMainLooper()).post(() -> Toast.makeText(context, text, Toast.LENGTH_SHORT).show());
  }

  // =================================================================
  // 4. ОБРАБОТКА РЕЗУЛЬТАТА ЗАПРОСА РАЗРЕШЕНИЙ
  // (вызывайте в вашей Activity)
  // =================================================================
  public static void onRequestPermissionsResult(int requestCode,
      int[] grantResults,
      Context context,
      String pendingMessage) {
    if (requestCode == SMS_PERMISSION_CODE) {
      if (grantResults.length > 0 &&
          grantResults[0] == PackageManager.PERMISSION_GRANTED) {
        send(context, pendingMessage);
      } else {
        showToast(context, "Разрешение на отправку SMS не получено");
      }
    }
  }
}
