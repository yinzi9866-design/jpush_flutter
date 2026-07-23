package cn.jpush.android.thirdpush.honor;

import android.content.Context;
import android.os.Bundle;


import cn.jpush.android.api.JThirdPlatFormInterface;
import cn.jpush.android.helper.Logger;
import cn.jpush.android.thirdpush.honor.HonorPushHelper;

public class HonorPushManager extends JThirdPlatFormInterface {

    @Override
    public void init(Context context) {
        HonorPushHelper.init(context);
    }

    @Override
    public String getToken(Context context) {
        return HonorPushHelper.getToken(context,true);
    }

    @Override
    public boolean isSupport(Context context) {
        return HonorPushHelper.isSupport(context);
    }

    @Override
    public byte getRomType(Context context) {
        return HonorPushHelper.getRomType(context);
    }

    @Override
    public void register(Context context, Bundle bundle) {
        HonorPushHelper.register(context, bundle);
    }

    @Override
    public String getRomName() {
        return HonorPushHelper.HONOR;
    }

    @Override
    public String getAppkey(Context context) {
        return HonorPushHelper.APP_KEY;
    }

    @Override
    public String getAppId(Context context) {
        return HonorPushHelper.getAppID(context);
    }

    @Override
    public boolean isNeedClearToken(Context context) {
        return HonorPushHelper.isNeedClearToken(context);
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
    }

    @Override
    public void resumePush(Context context) {

    }
    @Override
    public void clearAllNotification(Context context) {

    }

}
