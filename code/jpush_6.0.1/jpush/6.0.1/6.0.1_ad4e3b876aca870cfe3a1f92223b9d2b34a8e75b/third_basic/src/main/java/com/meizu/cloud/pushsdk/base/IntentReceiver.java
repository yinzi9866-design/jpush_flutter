package com.meizu.cloud.pushsdk.base;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/**
 * Created by shikk on 2020-03-24 .
 */
public abstract class IntentReceiver extends BroadcastReceiver {
    protected abstract void onHandleIntent(Context var1, Intent var2);
}
