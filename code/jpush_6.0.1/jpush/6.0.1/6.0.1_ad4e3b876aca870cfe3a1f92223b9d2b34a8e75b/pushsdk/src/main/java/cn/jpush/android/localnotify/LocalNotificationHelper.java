package cn.jpush.android.localnotify;

import android.content.Context;
import android.os.Bundle;

import cn.jpush.android.briage.JPushActionConstants;
import cn.jpush.android.briage.JPushGobal;
import cn.jpush.android.data.JPushLocalNotification;
import cn.jpush.android.helper.JCoreHelper;

public class LocalNotificationHelper {
    public static void addLocalNotification(Context context, JPushLocalNotification notification){
        Bundle bundle = new Bundle();
        bundle.putSerializable(JPushActionConstants.ACTION.KEY.LOCAL_NOTIFY_BEAN,notification);
        JCoreHelper.runActionWithService(context, JPushGobal.SDK_TYPE, JPushActionConstants.ACTION.ACTION_ADD_LOCAL_NOTIFICATION,bundle);
    }

    public static void removeLocalNotification(Context context, long notificationId){
        Bundle bundle = new Bundle();
        bundle.putSerializable(JPushActionConstants.ACTION.KEY.LOCAL_NOTIFY_ID,notificationId);
        JCoreHelper.runActionWithService(context, JPushGobal.SDK_TYPE, JPushActionConstants.ACTION.ACTION_RM_LOCAL_NOTIFICATION,bundle);

    }

    public static void clearLocalNotifications(Context context){
        Bundle bundle = new Bundle();
        JCoreHelper.runActionWithService(context, JPushGobal.SDK_TYPE, JPushActionConstants.ACTION.ACTION_CLEAR_LOCAL_NOTIFICATION,bundle);

    }
}
