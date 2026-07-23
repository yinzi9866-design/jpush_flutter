package cn.jpush.android.thirdpush.nio;

import android.content.Context;
import android.os.Bundle;


import com.skyui.push.sdk.SkyPushAgent;

import cn.jpush.android.api.JThirdPlatFormInterface;

public class NioPushManager extends JThirdPlatFormInterface {

    @Override
    public void init(Context context) {
        NioPushHelper.init(context);
    }

    @Override
    public String getToken(Context context) {
        return NioPushHelper.getToken(context);
    }

    @Override
    public boolean isSupport(Context context) {
        return NioPushHelper.isSupport(context);
    }

    @Override
    public byte getRomType(Context context) {
        return NioPushHelper.getRomType(context);
    }

    @Override
    public void register(Context context, Bundle bundle) {
        NioPushHelper.register(context, bundle);
    }

    @Override
    public String getRomName() {
        return NioPushHelper.NIO;

    }

    @Override
    public String getAppkey(Context context) {
        return NioPushHelper.APP_KEY;
    }

    @Override
    public String getAppId(Context context) {
        return NioPushHelper.getAppID(context);
    }

    @Override
    public boolean isNeedClearToken(Context context) {
        return NioPushHelper.isNeedClearToken(context);
    }

    @Override
    public void clearNotification(Context context, int notificationID) {

    }

    @Override
    public boolean needSendToMainProcess() {
        return true;
    }

    @Override
    public void stopPush(Context context) {
        SkyPushAgent.getPushService().pausePush(context);
    }

    @Override
    public void resumePush(Context context) {
        SkyPushAgent.getPushService().resumePush(context);
    }
    @Override
    public void clearAllNotification(Context context) {
    }

}
