package cn.jpush.android.thirdpush.vivo;

import android.content.Context;
import android.os.Bundle;

import cn.jpush.android.api.JThirdPlatFormInterface;

public class VivoPushManager extends JThirdPlatFormInterface{
    private final static String TAG = "VivoPushManager";

    @Override
    public void init(Context context) {
        VivoPushHelper.init(context);
    }

    @Override
    public String getToken(Context context) {
        return VivoPushHelper.getToken(context);
    }

    @Override
    public boolean isSupport(Context context) {
        return VivoPushHelper.isSupport(context);
    }

    @Override
    public byte getRomType(Context context) {
        return VivoPushHelper.getRomType(context);
    }

    @Override
    public void register(Context context, Bundle bundle) {
        VivoPushHelper.register(context, bundle);
    }

    @Override
    public String getRomName() {
        return VivoPushHelper.VIVO;
    }

    @Override
    public String getAppkey(Context context) {
        return VivoPushHelper.getAppkey(context);
    }

    @Override
    public String getAppId(Context context) {
        return VivoPushHelper.getAppId(context);
    }

    @Override
    public boolean isNeedClearToken(Context context) {
        return VivoPushHelper.isNeedClearToken(context);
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
