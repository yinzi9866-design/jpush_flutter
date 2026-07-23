package com.xiaomi.push.service.receivers;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.util.Log;

public class NetworkStatusReceiver extends BroadcastReceiver {
    private static final String TAG = "NetworkStatusReceiver";
    @Override
    public void onReceive(Context context, Intent intent) {
        Log.d(TAG,"[thid push basic onReceive]");
    }
}
