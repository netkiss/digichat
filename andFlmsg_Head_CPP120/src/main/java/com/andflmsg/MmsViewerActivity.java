package com.andflmsg;

import android.app.Activity;
import android.os.Bundle;
import android.util.Log;

public class MmsViewerActivity extends Activity {
    private static final String TAG = "MmsViewerActivity";
    
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Log.d(TAG, "Opened: " + getIntent().getData());
        // Если не реализуете просмотр — просто закройте:
        finish();
    }
}