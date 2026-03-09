package com.andflmsg;

import android.Manifest;
import android.app.Activity;
import android.content.ContentResolver;
import android.content.Context;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.provider.Telephony;
import android.telephony.SmsManager;
import android.util.Log;
import android.widget.Toast;

import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

// ============================================================================
// 📱 SmsController: отправка и чтение SMS
// ============================================================================
public class SmsController {

  private static final String TAG = "SmsController";
  private static final int SMS_PERMISSION_CODE = 100;

  // Храним контекст приложения (инициализируется один раз)
  private static Context appContext;

  // ========================================================================
  // ИНИЦИАЛИЗАЦИЯ (вызовите из Application или MainActivity.onCreate)
  // ========================================================================
  public static void init(Context context) {
    appContext = context.getApplicationContext();
  }

  // ========================================================================
  // 1. ОТПРАВКА SMS
  // ========================================================================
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
      if (context instanceof Activity) {
        requestSmsPermission((Activity) context);
      }
      return;
    }

    // Отправка в отдельном потоке
    new Thread(() -> {
      try {
        SmsManager smsManager = SmsManager.getDefault();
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

  // ========================================================================
  // 2. ПРОВЕРКА И ЗАПРОС РАЗРЕШЕНИЙ
  // ========================================================================
  private static boolean checkSmsPermission(Context context) {
    return ContextCompat.checkSelfPermission(context,
        Manifest.permission.SEND_SMS) == PackageManager.PERMISSION_GRANTED;
  }

  private static void requestSmsPermission(Activity activity) {
    ActivityCompat.requestPermissions(activity,
        new String[] { Manifest.permission.SEND_SMS },
        SMS_PERMISSION_CODE);
  }

  // ========================================================================
  // 3. TOAST из любого потока
  // ========================================================================
  private static void showToast(Context context, String text) {
    if (context == null)
      return;
    new Handler(Looper.getMainLooper()).post(() -> Toast.makeText(context, text, Toast.LENGTH_SHORT).show());
  }

  // ========================================================================
  // 4. ОБРАБОТКА РЕЗУЛЬТАТА ЗАПРОСА РАЗРЕШЕНИЙ
  // ========================================================================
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

  // ========================================================================
  // 5. ЧТЕНИЕ ПОСЛЕДНЕГО SMS (от номера из настроек)
  // ========================================================================
  public static SmsItem getLastSms() {
    if (appContext == null) {
      Log.e(TAG, "SmsController не инициализирован! Вызовите init()");
      return null;
    }

    String phoneNumber = config.getPreferenceS("GATE_TELEPHONE", "");
    if (phoneNumber == null || phoneNumber.trim().isEmpty()) {
      Log.w(TAG, "Номер телефона не указан в настройках");
      return null;
    }

    return getLastSmsFromNumber(phoneNumber);
  }

  // ========================================================================
  // 6. ЧТЕНИЕ ПОСЛЕДНЕГО SMS ОТ КОНКРЕТНОГО НОМЕРА
  // ========================================================================
  public static SmsItem getLastSmsFromNumber(String phoneNumber) {
    if (appContext == null) {
      Log.e(TAG, "SmsController не инициализирован!");
      return null;
    }

    if (phoneNumber == null || phoneNumber.trim().isEmpty()) {
      return null;
    }

    String normalized = normalizePhoneNumber(phoneNumber);
    List<String> numberVariants = generateNumberVariants(normalized);

    Uri inboxUri = Uri.parse("content://sms/inbox");
    String[] projection = new String[] {
        Telephony.Sms._ID,
        Telephony.Sms.ADDRESS,
        Telephony.Sms.BODY,
        Telephony.Sms.DATE,
        Telephony.Sms.READ,
        Telephony.Sms.THREAD_ID
    };

    // Строим WHERE с несколькими вариантами номера
    StringBuilder selection = new StringBuilder();
    List<String> selectionArgsList = new ArrayList<>();

    for (int i = 0; i < numberVariants.size(); i++) {
      if (i > 0)
        selection.append(" OR ");
      selection.append(Telephony.Sms.ADDRESS).append(" LIKE ?");
      selectionArgsList.add("%" + numberVariants.get(i));
    }

    String[] selectionArgs = selectionArgsList.toArray(new String[0]);
    String sortOrder = Telephony.Sms.DATE + " DESC LIMIT 1";

    ContentResolver resolver = appContext.getContentResolver(); // Используем сохранённый контекст
    Cursor cursor = null;

    try {
      cursor = resolver.query(inboxUri, projection, selection.toString(), selectionArgs, sortOrder);

      if (cursor != null && cursor.moveToFirst()) {
        SmsItem msg = new SmsItem();
        msg.id = cursor.getLong(cursor.getColumnIndexOrThrow(Telephony.Sms._ID));
        msg.address = cursor.getString(cursor.getColumnIndexOrThrow(Telephony.Sms.ADDRESS));
        msg.body = cursor.getString(cursor.getColumnIndexOrThrow(Telephony.Sms.BODY));
        msg.date = cursor.getLong(cursor.getColumnIndexOrThrow(Telephony.Sms.DATE));
        msg.threadId = cursor.getLong(cursor.getColumnIndexOrThrow(Telephony.Sms.THREAD_ID));
        msg.read = cursor.getInt(cursor.getColumnIndexOrThrow(Telephony.Sms.READ)) == 1;
        return msg;
      }
    } catch (Exception e) {
      Log.e(TAG, "Ошибка при чтении SMS", e);
    } finally {
      if (cursor != null) {
        cursor.close();
      }
    }
    return null;
  }

  // ========================================================================
  // 7. ЧТЕНИЕ ВСЕХ НЕПРОЧИТАННЫХ SMS
  // ========================================================================
  public static List<SmsItem> getUnreadSms() {
    List<SmsItem> result = new ArrayList<>();
    if (appContext == null)
      return result;

    Uri inboxUri = Uri.parse("content://sms/inbox");
    String[] projection = new String[] {
        Telephony.Sms._ID,
        Telephony.Sms.ADDRESS,
        Telephony.Sms.BODY,
        Telephony.Sms.DATE,
        Telephony.Sms.THREAD_ID
    };

    String selection = Telephony.Sms.READ + " = ?";
    String[] selectionArgs = new String[] { "0" };
    String sortOrder = Telephony.Sms.DATE + " DESC";

    Cursor cursor = null;
    try {
      ContentResolver resolver = appContext.getContentResolver();
      cursor = resolver.query(inboxUri, projection, selection, selectionArgs, sortOrder);

      if (cursor != null) {
        while (cursor.moveToNext()) {
          SmsItem msg = new SmsItem();
          msg.id = cursor.getLong(cursor.getColumnIndexOrThrow(Telephony.Sms._ID));
          msg.address = cursor.getString(cursor.getColumnIndexOrThrow(Telephony.Sms.ADDRESS));
          msg.body = cursor.getString(cursor.getColumnIndexOrThrow(Telephony.Sms.BODY));
          msg.date = cursor.getLong(cursor.getColumnIndexOrThrow(Telephony.Sms.DATE));
          msg.threadId = cursor.getLong(cursor.getColumnIndexOrThrow(Telephony.Sms.THREAD_ID));
          msg.read = false;
          result.add(msg);
        }
      }
    } catch (Exception e) {
      Log.e(TAG, "Ошибка при чтении непрочитанных SMS", e);
    } finally {
      if (cursor != null)
        cursor.close();
    }
    return result;
  }

  // ========================================================================
  // 8. ПОМЕТКА SMS КАК ПРОЧИТАННОЕ
  // ========================================================================
  public static void markAsRead(long smsId) {
    if (appContext == null)
      return;

    Uri uri = Uri.withAppendedPath(Telephony.Sms.CONTENT_URI, String.valueOf(smsId));
    try {
      ContentResolver resolver = appContext.getContentResolver();
      resolver.update(uri, null, null, null);
    } catch (Exception e) {
      Log.e(TAG, "Ошибка при пометке как прочитанное", e);
    }
  }

  // ========================================================================
  // ВСПОМОГАТЕЛЬНЫЕ МЕТОДЫ
  // ========================================================================

  // Нормализация номера: убирает всё кроме цифр и +
  private static String normalizePhoneNumber(String phone) {
    if (phone == null)
      return "";
    return phone.replaceAll("[^0-9+]", "");
  }

  // Генерация вариантов номера для поиска
  private static List<String> generateNumberVariants(String normalized) {
    List<String> variants = new ArrayList<>();
    variants.add(normalized);

    if (normalized.startsWith("+7")) {
      variants.add(normalized.substring(1)); // 7999...
      variants.add("8" + normalized.substring(2)); // 8999...
    }
    if (normalized.startsWith("7") && normalized.length() > 10) {
      variants.add("8" + normalized.substring(1)); // 8999...
    }
    if (normalized.startsWith("8") && normalized.length() > 10) {
      variants.add("+7" + normalized.substring(1)); // +7999...
      variants.add("7" + normalized.substring(1)); // 7999...
    }

    return new ArrayList<>(new HashSet<>(variants)); // убираем дубликаты
  }

  // ========================================================================
  // 📦 МОДЕЛЬ СООБЩЕНИЯ (статический вложенный класс)
  // ========================================================================
  public static class SmsItem {
    public long id;
    public String address;
    public String body;
    public long date;
    public long threadId;
    public boolean read;

    public String getFormattedDate() {
      return android.text.format.DateFormat.format("dd.MM.yyyy HH:mm", date).toString();
    }

    @Override
    public String toString() {
      return "SmsItem{" +
          "id=" + id +
          ", address='" + address + '\'' +
          ", body='" + body + '\'' +
          ", date=" + date +
          ", read=" + read +
          '}';
    }
  }
}
