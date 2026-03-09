package com.andflmsg;

import android.app.IntentService;
import android.content.Intent;
import android.util.Log;

public class SmsRespondService extends IntentService {
    private static final String TAG = "SmsRespondService";
    
    public SmsRespondService() {
        super("SmsRespondService");
    }
    
    @Override
    protected void onHandleIntent(Intent intent) {
        if (intent != null && "android.intent.action.RESPOND_VIA_MESSAGE".equals(intent.getAction())) {
            Log.d(TAG, "Quick response: " + intent.getData() + " / " + intent.getStringExtra(Intent.EXTRA_TEXT));
            // Здесь можно отправить ответ через SmsManager
        }
    }
}