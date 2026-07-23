package cn.jpush.android.thirdpush.fcm;

import android.content.Context;
import android.os.Bundle;

import cn.jpush.android.api.JThirdPlatFormInterface;

/**
 * Created by cloud on 18/4/26.
 */

public class FCMPushManager extends JThirdPlatFormInterface {
    @Override
    public void init(Context context) {
        FCMPushHelper.init(context);
    }

    @Override
    public String getToken(Context context) {
        return FCMPushHelper.getToken(context);
    }

    @Override
    public boolean isSupport(Context context) {
        return FCMPushHelper.isSupport(context);
    }

    @Override
    public byte getRomType(Context context) {
        return FCMPushHelper.getRomType(context);
    }

    @Override
    public void register(Context context, Bundle bundle) {
        FCMPushHelper.register(context);
    }

    @Override
    public String getRomName() {
        return FCMPushHelper.FCM;
    }

    @Override
    public String getAppkey(Context context) {
        return FCMPushHelper.APP_KEY;
    }

    @Override
    public String getAppId(Context context) {
        return FCMPushHelper.APP_ID;
    }

    @Override
    public boolean isNeedClearToken(Context context) {
        return FCMPushHelper.isNeedClearToken(context);
    }

    @Override
    public void clearNotification(Context context, int notificationID) {

    }
    @Override
    public void clearAllNotification(Context context) {

    }

    @Override
    public boolean needSendToMainProcess() {
        return true;
    }
}
