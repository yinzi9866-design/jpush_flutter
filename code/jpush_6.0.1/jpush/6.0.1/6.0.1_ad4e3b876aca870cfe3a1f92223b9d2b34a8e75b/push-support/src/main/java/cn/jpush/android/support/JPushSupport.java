package cn.jpush.android.support;

import android.content.Context;
import android.text.TextUtils;

import cn.jpush.android.api.BasicPushNotificationBuilder;
import cn.jpush.android.api.MultiActionsNotificationBuilder;
import cn.jpush.android.api.NotificationMessage;
import cn.jpush.android.api.PushNotificationBuilder;
import cn.jpush.android.cache.PushConfig;
import cn.jpush.android.helper.Logger;

public class JPushSupport {
    private static final String TAG = "JPushSupport";
    private static final Integer DEFAULT_NOTIFICATION_ID = 0;
    public static PushNotificationBuilder getNotificationBuilder(Context context, NotificationMessage notificationMessage){
        try{
            int id = notificationMessage.notificationBuilderId;
            if(id<1){
                id = DEFAULT_NOTIFICATION_ID;
            }
            String customBuilder = PushConfig.getCustomBuilder(context, id + "");
            if(TextUtils.isEmpty(customBuilder)){
                Logger.d(TAG,"not found custom notification");
                return null;
            }
            Logger.ii(TAG,"get customBuilder:"+customBuilder);
            PushNotificationBuilder pushNotificationBuilder = null;
            if (customBuilder.startsWith("basic") || customBuilder.startsWith("custom")) {
                pushNotificationBuilder = BasicPushNotificationBuilder.parseFromPreference(context,customBuilder);
            } else {
                pushNotificationBuilder =  MultiActionsNotificationBuilder.parseFromPreference(context,customBuilder);
            }
            return pushNotificationBuilder;
        }catch (Throwable throwable){
            Logger.ww(TAG,"getNotification failed:"+throwable.getMessage());
        }
        return null;
    }
}
