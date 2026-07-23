package cn.jpush.android.thridpush.oppo;

import android.content.Context;
import android.os.Bundle;


import com.heytap.msp.push.HeytapPushManager;

import cn.jpush.android.api.JThirdPlatFormInterface;
import cn.jpush.android.helper.Logger;

public class OPushManager extends JThirdPlatFormInterface {
    private final static String TAG = "OPushManager";

    @Override
    public void init(Context context) {
        OPushHelper.init(context);
    }

    @Override
    public String getToken(Context context) {
        return OPushHelper.getToken(context);
    }

    @Override
    public boolean isSupport(Context context) {
        return OPushHelper.isSupport(context);
    }

    @Override
    public byte getRomType(Context context) {
        return OPushHelper.getRomType(context);
    }

    @Override
    public void register(Context context, Bundle bundle) {
        OPushHelper.register(context,bundle);
    }

    @Override
    public String getRomName() {
        return OPushHelper.OPPO;
    }

    @Override
    public String getAppkey(Context context) {
        return OPushHelper.getAppkey(context);
    }

    @Override
    public String getAppId(Context context) {
        return OPushHelper.getAppId(context);
    }

    @Override
    public boolean isNeedClearToken(Context context) {
        return OPushHelper.isNeedClearToken(context);
    }

    @Override
    public void clearNotification(Context context, int notificationID) {

    }
    @Override
    public void clearAllNotification(Context context) {
     OPushHelper.clearAllNotification(context);
    }

    @Override
    public void stopPush(Context context) {
        Logger.d(TAG, "stopPush");
        try {
            HeytapPushManager.pausePush();
        } catch (Throwable e) {
            Logger.ww(TAG, "stopPush error#" + e);
        }
    }

    @Override
    public void resumePush(Context context) {
        Logger.d(TAG, "resumePush");
        try {
            HeytapPushManager.resumePush();
        } catch (Throwable e) {
            Logger.ww(TAG, "resumePush error#" + e);
        }
    }

    @Override
    public boolean needSendToMainProcess() {
        return true;
    }
}
