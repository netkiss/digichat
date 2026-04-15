package com.andflmsg;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.provider.Telephony;
import android.telephony.SmsMessage;
import android.util.Log;

public class SmsReceiver extends BroadcastReceiver {

    private static final String TAG = "SmsReceiver";

    @Override
    public void onReceive(Context context, Intent intent) {
        String action = intent.getAction();

        // Логируем тип полученного броадкаста для отладки
        Log.d(TAG, "Received action: " + action);

        if (Telephony.Sms.Intents.SMS_DELIVER_ACTION.equals(action)) {
            // ✅ Приложение — дефолтное для SMS: обрабатываем SMS_DELIVER
            handleSmsDeliver(context, intent);
        }
        else if (Telephony.Sms.Intents.SMS_RECEIVED_ACTION.equals(action)) {
            // ⚠️ Приложение НЕ дефолтное: обрабатываем SMS_RECEIVED
            handleSmsReceived(context, intent);
        }
        else if (Telephony.Sms.Intents.WAP_PUSH_DELIVER_ACTION.equals(action)) {
            // 📎 MMS-уведомление (опционально)
//            handleMmsDeliver(context, intent);
        }
    }

    /**
     * Обработка SMS_DELIVER (когда приложение — дефолтное для SMS)
     * Важно: НЕ вызывать abortBroadcast() — это нарушит работу системы
     */
    private void handleSmsDeliver(Context context, Intent intent) {
        try {
            // Правильный способ извлечения сообщений для SMS_DELIVER
            SmsMessage[] messages = Telephony.Sms.Intents.getMessagesFromIntent(intent);

            if (messages == null || messages.length == 0) {
                Log.w(TAG, "No messages found in SMS_DELIVER intent");
                return;
            }

            // Собираем мульти-частное сообщение (если было разбито на части)
            StringBuilder fullMessage = new StringBuilder();
            String sender = null;
            long timestamp = 0;

            for (SmsMessage sms : messages) {
                if (sender == null) {
                    sender = sms.getOriginatingAddress();
                    timestamp = sms.getTimestampMillis();
                }
                fullMessage.append(sms.getMessageBody());
            }

            String messageBody = fullMessage.toString();
            Log.d(TAG, "SMS from " + sender + ": " + messageBody);

            // ✅ Передаём в ваш контроллер для обработки
            if (messageBody != null && !messageBody.isEmpty()) {
                processReceivedSms(context, sender, messageBody, timestamp);
            }

        } catch (Exception e) {
            Log.e(TAG, "Error handling SMS_DELIVER", e);
        }
    }

    /**
     * Обработка SMS_RECEIVED (когда приложение НЕ дефолтное)
     */
    private void handleSmsReceived(Context context, Intent intent) {
        try {
            // Для SMS_RECEIVED также используем стандартный метод
            SmsMessage[] messages = Telephony.Sms.Intents.getMessagesFromIntent(intent);

            if (messages == null || messages.length == 0) {
                return;
            }

            StringBuilder fullMessage = new StringBuilder();
            String sender = null;
            long timestamp = 0;

            for (SmsMessage sms : messages) {
                if (sender == null) {
                    sender = sms.getOriginatingAddress();
                    timestamp = sms.getTimestampMillis();
                }
                fullMessage.append(sms.getMessageBody());
            }

            // ⚠️ Здесь МОЖНО вызвать abortBroadcast(), если хотите заблокировать
            // дальнейшую обработку другими приложениями (но это не рекомендуется)
            // abortBroadcast();
            // ❗ При работе как дефолтное приложение — НИКОГДА не вызывайте abortBroadcast()

            String messageBody = fullMessage.toString();
            if (messageBody != null && !messageBody.isEmpty()) {
                processReceivedSms(context, sender, messageBody, timestamp);
            }

        } catch (Exception e) {
            Log.e(TAG, "Error handling SMS_RECEIVED", e);
        }
    }

    /**
     * Единая точка обработки полученной SMS
     */
    private void processReceivedSms(Context context, String sender, String message, long timestamp) {

    }
}