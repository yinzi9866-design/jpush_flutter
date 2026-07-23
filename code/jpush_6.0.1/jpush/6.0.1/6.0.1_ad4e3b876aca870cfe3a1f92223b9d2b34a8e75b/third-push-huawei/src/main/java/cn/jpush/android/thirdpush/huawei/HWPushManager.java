package cn.jpush.android.thirdpush.huawei;

import android.content.Context;
import android.os.Bundle;

import cn.jpush.android.api.JThirdPlatFormInterface;

public class HWPushManager extends JThirdPlatFormInterface {

    @Override
    public void init(Context context) {
        HWPushHelper.init(context);
    }

    @Override
    public String getToken(Context context) {
        return HWPushHelper.getToken(context,true);
    }

    @Override
    public boolean isSupport(Context context) {
        return HWPushHelper.isSupport(context);
    }

    @Override
    public byte getRomType(Context context) {
        return HWPushHelper.getRomType(context);
    }

    @Override
    public void register(Context context, Bundle bundle) {
        HWPushHelper.register(context, bundle);
    }

    @Override
    public String getRomName() {
        return HWPushHelper.HUAWEI;
    }

    @Override
    public String getAppkey(Context context) {
        return HWPushHelper.APP_KEY;
    }

    @Override
    public String getAppId(Context context) {
        return HWPushHelper.getAppID(context);
    }

    @Override
    public boolean isNeedClearToken(Context context) {
        return HWPushHelper.isNeedClearToken(context);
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
