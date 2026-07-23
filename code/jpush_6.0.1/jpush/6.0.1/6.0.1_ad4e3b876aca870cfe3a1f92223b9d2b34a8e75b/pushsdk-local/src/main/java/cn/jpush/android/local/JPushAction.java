package cn.jpush.android.local;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;

import java.util.Set;

import cn.jpush.android.api.CallBackParams;
import cn.jpush.android.api.CustomMessage;
import cn.jpush.android.api.NotificationMessage;
import cn.jpush.android.briage.JPushGobal;
import cn.jpush.android.proto.JPushCommands;
import cn.jpush.android.service.JPushMessageReceiver;

public abstract class JPushAction {
    public abstract Object handleAction(Context context, String action, Object data);
    public boolean isSupportedCMD(String sdkType, int command) {
        return command == JPushCommands.PushMessage.CMD ||
                command == JPushCommands.Alias.CMD ||
                command == JPushCommands.Tag.CMD ||
                command == JPushCommands.RefreshPluginPlatformRegID.CMD ||
                command == JPushCommands.TagAlias.CMD ||
                command == JPushCommands.UserCtrl.CMD ||
                command == JPushCommands.Ctrl.CMD ||
                command == JPushCommands.InAppMessageReq.CMD ||
                command == JPushCommands.GeoControl.CMD ||
                command == JPushCommands.GeoPull.CMD;
    }
    public String getSdkVersion(String sdkType){
        return JPushGobal.SDK_VERSION_NAME;
    }
    public abstract Object beforLogin(Context context, String s, int loginVer, String filedName);

    public abstract void handleNotificationIntent(Context context, Intent intent);

    public  abstract void onJPushMessageReceive(Context context, JPushMessageReceiver jPushMessageReceiver, Intent intent);

    public abstract void onJPushMessageReceive(Context context, String method,String arg, Bundle bundle) ;

    public abstract void onMessage(Context context, CustomMessage customMessage);

    public  abstract void onNotifyMessageOpened(Context context, NotificationMessage message);

    public  abstract void onNotifyMessageArrived(Context context, NotificationMessage message);

    public abstract void onMultiAction(Context context, Intent intent);

    public abstract void onTagAliasResponse(Context context, long rid, int errorCode, Intent intent);

    public abstract ProxyActivityAction getPopWinActivity(Context context);

    public abstract ProxyActivityAction getPushActivity(Context context);

    public abstract void setAliasAndTags(Context context, String alias, Set<String> tags, CallBackParams callback);

    public abstract void onInAppMessageShow(Context context, NotificationMessage message);

    public abstract void onInAppMessageClick(Context context, NotificationMessage message);

    public abstract void onActivityLifeCallback(Activity activity, String lifeType);

    public Object getDataByCmd(Context context, int cmd) {
        return null;
    }
}
