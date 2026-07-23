package cn.jpush.android.asus;

import android.content.Context;
import android.os.Bundle;

import cn.jiguang.push.asus.api.UPSPushManager;
import cn.jpush.android.api.JThirdPlatFormInterface;

/**
 * Created by cloud on 18/4/20.
 */

public class AsusPushManager extends JThirdPlatFormInterface{

    @Override
    public void init(Context context) {
        AsusPushHelper.init(context);
    }

    @Override
    public String getToken(Context context) {
        return AsusPushHelper.getToken(context);
    }

    @Override
    public boolean isSupport(Context context) {
        return AsusPushHelper.isSupport(context);
    }

    @Override
    public byte getRomType(Context context) {
        return AsusPushHelper.getRomType(context);
    }

    @Override
    public void register(Context context, Bundle bundle) {
        AsusPushHelper.register(context);
    }

    @Override
    public String getRomName() {
        return AsusPushHelper.ASUS;
    }

    @Override
    public String getAppkey(Context context) {
        return AsusPushHelper.getAppkey(context);
    }

    @Override
    public String getAppId(Context context) {
        return AsusPushHelper.getAppId(context);
    }

    @Override
    public boolean isNeedClearToken(Context context) {
        return AsusPushHelper.isNeedClearToken(context);
    }

    @Override
    public void clearNotification(Context context, int notificationID) {

    }
    @Override
    public void clearAllNotification(Context context) {

    }

    @Override
    public void stopPush(Context context) {
        UPSPushManager.turnOffPush(context);
    }

    @Override
    public void resumePush(Context context) {
        UPSPushManager.turnOnPush(context);
    }
}
