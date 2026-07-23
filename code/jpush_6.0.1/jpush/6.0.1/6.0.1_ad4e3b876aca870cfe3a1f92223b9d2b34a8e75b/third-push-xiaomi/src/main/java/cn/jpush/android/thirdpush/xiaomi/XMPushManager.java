package cn.jpush.android.thirdpush.xiaomi;

import android.content.Context;
import android.os.Bundle;

import com.xiaomi.mipush.sdk.MiPushClient;

import cn.jpush.android.api.JThirdPlatFormInterface;
import cn.jpush.android.helper.Logger;

/**
 * Created by cloud on 18/4/25.
 */

public class XMPushManager extends JThirdPlatFormInterface {
    private static final String TAG = "XMPushManager";
    @Override
    public void init(Context context) {
        XMPushHelper.init(context);
    }

    @Override
    public String getToken(Context context) {
        return XMPushHelper.getToken(context);
    }

    @Override
    public boolean isSupport(Context context) {
        return XMPushHelper.isSupport(context);
    }

    @Override
    public byte getRomType(Context context) {
        return XMPushHelper.getRomType(context);
    }

    @Override
    public void register(Context context, Bundle bundle) {
        XMPushHelper.register(context,bundle);
    }

    @Override
    public String getRomName() {
        return XMPushHelper.XIAOMI;
    }

    @Override
    public String getAppkey(Context context) {
        return XMPushHelper.getAppkey(context);
    }

    @Override
    public String getAppId(Context context) {
        return XMPushHelper.getAppId(context);
    }

    @Override
    public boolean isNeedClearToken(Context context) {
        return XMPushHelper.isNeedClearToken(context);
    }

    @Override
    public void clearNotification(Context context,int notificationID) {
        XMPushHelper.clearNotification(context,notificationID);
    }

    @Override
    public void clearAllNotification(Context context) {
        XMPushHelper.clearAllNotification(context);
    }


    @Override
    public boolean needSendToMainProcess() {
        return true;
    }

    @Override
    public void stopPush(Context context) {
        Logger.d(TAG,"stopPush");
        MiPushClient.disablePush(context);
    }

    @Override
    public void resumePush(Context context) {
        Logger.d(TAG,"resumePush");
        MiPushClient.enablePush(context);
    }
}
