package com.xiaomi.push.service.receivers;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.util.Log;

public class PingReceiver extends BroadcastReceiver {
    private static final String TAG = "PingReceiver";
    @Override
    public void onReceive(Context context, Intent intent) {
        Log.d(TAG,"[thid push basic onReceive]");
    }
}
