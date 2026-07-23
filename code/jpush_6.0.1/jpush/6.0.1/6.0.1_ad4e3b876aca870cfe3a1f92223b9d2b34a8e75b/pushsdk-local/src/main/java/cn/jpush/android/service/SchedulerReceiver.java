package cn.jpush.android.service;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

import cn.jiguang.api.JCoreManager;
import cn.jpush.android.briage.JPushActionConstants;
import cn.jpush.android.briage.JPushGobal;
import cn.jpush.android.helper.JCoreHelper;
import cn.jpush.android.helper.Logger;

public class SchedulerReceiver extends BroadcastReceiver {
    private static final String TAG = "SchedulerReceiver";
    public static final String DELAY_NOTIFY = "delay_notify";

    @Override
    public void onReceive(Context context, Intent intent) {
        try {
            Logger.dd(TAG, "onReceive action=" + intent.getAction());
            if (DELAY_NOTIFY.equals(intent.getAction())) {
                JCoreHelper.runActionWithService(context,JPushGobal.SDK_TYPE,JPushActionConstants.ACTION.ACTION_DELAY_NOTIFY, null);
            }
        } catch (Throwable e){
            Logger.w(TAG, "onReceive e:" + e);
        }
    }

}
