package cn.jpush.android.service;

import android.content.Context;

import com.vivo.push.model.UPSNotificationMessage;
import com.vivo.push.sdk.OpenClientPushMessageReceiver;

import cn.jpush.android.helper.Logger;
import cn.jpush.android.thirdpush.vivo.VivoPushHelper;

public class PluginVivoMessageReceiver extends OpenClientPushMessageReceiver {
    /*
    vivo 3.0.0 移除onNotificationMessageClicked回调，自定义参数需要统一在被拉起的Activity中通过Intent接收
    @Override
    public void onNotificationMessageClicked(Context context, UPSNotificationMessage upsNotificationMessage) {
        Logger.dd(TAG, "onNotificationMessageClicked is called. " + upsNotificationMessage);
        if (upsNotificationMessage == null) {
            Logger.v(TAG, "message was null");
            return;
        }
        //Clicked a notification message. Content is
        try {
            VivoPushHelper.onMessageClicked(context, upsNotificationMessage);
        } catch (Throwable e) {
            Logger.ww(TAG, "onNotificationMessageClicked error#", e);
        }
    }*/

    @Override
    public void onReceiveRegId(Context context, String regId) {
        Logger.kd(TAG, "Vivo regId:" + regId);
        try {
            VivoPushHelper.uploadRegId(regId, context);
        } catch (Throwable e) {
            Logger.kw(TAG, "onReceiveRegId error#", e);
        }
    }
}
