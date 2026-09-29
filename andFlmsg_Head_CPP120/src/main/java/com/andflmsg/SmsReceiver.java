package com.andflmsg;

import android.content.BroadcastReceiver;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.provider.Telephony;
import android.telephony.SmsMessage;
import android.util.Log;

public class SmsReceiver extends BroadcastReceiver {
    
    private static final String TAG = "SmsReceiver";
    
    @Override
    public void onReceive(Context context, Intent intent) {
        String action = intent.getAction();
        
        // Обрабатываем только нужные действия
        if (Telephony.Sms.Intents.SMS_DELIVER_ACTION.equals(action) || 
            Telephony.Sms.Intents.SMS_RECEIVED_ACTION.equals(action)) {
            
            SmsMessage[] messages = Telephony.Sms.Intents.getMessagesFromIntent(intent);
            if (messages == null || messages.length == 0) return;
            
            // Собираем сообщение (если разбито на части)
            StringBuilder body = new StringBuilder();
            String address = null;
            long timestamp = 0;
            
            for (SmsMessage sms : messages) {
                if (address == null) {
                    address = sms.getOriginatingAddress();
                    timestamp = sms.getTimestampMillis();
                }
                body.append(sms.getMessageBody());
            }
            
            // Сохраняем в системную базу и всё
            saveToSystemSms(context, address, body.toString(), timestamp);
        }
    }
    
    /**
     * Сохраняет SMS в системный провайдер (content://sms/inbox)
     * После этого сообщение доступно через Telephony.Sms.query()
     */
    private void saveToSystemSms(Context context, String address, String body, long timestamp) {
        try {
            ContentValues values = new ContentValues();
            values.put(Telephony.Sms.ADDRESS, address);
            values.put(Telephony.Sms.BODY, body);
            values.put(Telephony.Sms.DATE, timestamp);
            values.put(Telephony.Sms.READ, 0);
            values.put(Telephony.Sms.SEEN, 0);
            values.put(Telephony.Sms.TYPE, Telephony.Sms.MESSAGE_TYPE_INBOX);
            
            context.getContentResolver().insert(Telephony.Sms.CONTENT_URI, values);
            
        } catch (Exception e) {
            Log.e(TAG, "Failed to save SMS", e);
        }
    }
}
