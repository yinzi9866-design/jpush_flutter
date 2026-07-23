package cn.jpush.android.thirdpush.meizu;

import android.content.Context;
import android.os.Bundle;

import cn.jpush.android.api.JThirdPlatFormInterface;

/**
 * Created by cloud on 18/4/20.
 */

public class MeizuPushManager extends JThirdPlatFormInterface{

    @Override
    public void init(Context context) {
        MeizuPushHelper.init(context);
    }

    @Override
    public String getToken(Context context) {
        return MeizuPushHelper.getToken(context);
    }

    @Override
    public boolean isSupport(Context context) {
        return MeizuPushHelper.isSupport(context);
    }

    @Override
    public byte getRomType(Context context) {
        return MeizuPushHelper.getRomType(context);
    }

    @Override
    public void register(Context context, Bundle bundle) {
        MeizuPushHelper.register(context,bundle);
    }

    @Override
    public String getRomName() {
        return MeizuPushHelper.MEIZU;
    }

    @Override
    public String getAppkey(Context context) {
        return MeizuPushHelper.getAppkey(context);
    }

    @Override
    public String getAppId(Context context) {
        return MeizuPushHelper.getAppId(context);
    }

    @Override
    public boolean isNeedClearToken(Context context) {
        return MeizuPushHelper.isNeedClearToken(context);
    }

    @Override
    public void clearNotification(Context context, int notificationID) {
        MeizuPushHelper.clearNotification(context,notificationID);
    }
    @Override
    public void clearAllNotification(Context context) {
      MeizuPushHelper.clearAllNotification(context);
    }
}
