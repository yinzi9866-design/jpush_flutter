package cn.jpush.android.service;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.util.Log;

public class PluginHuaweiPlatformsReceiver extends BroadcastReceiver {
    private static final String TAG = "P-HUAWEI";
    @Override
    public void onReceive(Context context, Intent intent) {
        Log.d(TAG,"[thid push basic onReceive]");
    }
}
