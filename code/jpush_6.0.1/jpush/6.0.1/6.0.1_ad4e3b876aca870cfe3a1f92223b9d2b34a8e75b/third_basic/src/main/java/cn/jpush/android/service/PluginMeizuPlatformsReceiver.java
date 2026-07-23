package cn.jpush.android.service;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.util.Log;

public class PluginMeizuPlatformsReceiver extends BroadcastReceiver {
    private static final String TAG = "P-MEIZU";
    @Override
    public void onReceive(Context context, Intent intent) {
        Log.d(TAG,"[thid push basic onReceive]");
    }
}
