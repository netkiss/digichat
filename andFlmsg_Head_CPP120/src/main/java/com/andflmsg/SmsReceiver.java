package com.andflmsg;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.telephony.SmsMessage;
import android.util.Log;

public class SmsReceiver extends BroadcastReceiver {

  private static final String TAG = "SmsBroadcastReceiver";
  private static final String SMS_RECEIVED_ACTION = "android.provider.Telephony.SMS_RECEIVED";

  @Override
  public void onReceive(Context context, Intent intent) {
    if (!SMS_RECEIVED_ACTION.equals(intent.getAction())) {
      return;
    }

    Bundle bundle = intent.getExtras();
    if (bundle == null)
      return;

    Object[] pdus = (Object[]) bundle.get("pdus");
    if (pdus == null)
      return;

    for (Object pdu : pdus) {
      SmsMessage sms = SmsMessage.createFromPdu((byte[]) pdu, bundle.getString("format"));

      String sender = sms.getOriginatingAddress();
      String message = sms.getMessageBody();
      long timestamp = sms.getTimestampMillis();

      Log.d(TAG, "Получено SMS от: " + sender + ", текст: " + message);

      // 🔍 Фильтр: обрабатываем только от доверенного номера
//      String allowedNumber = сonfig.getPreferenceS("GATE_TELEPHONE", "");
//      if (allowedNumber.isEmpty() || sender != null && sender.contains(allowedNumber)) {
        // Передаём в обработчик
        Processor.SendByRadio(message, false);
//      } else {
//        Log.d(TAG, "SMS от " + sender + " пропущено (не в списке разрешённых)");
//      }
    }
  }
}
