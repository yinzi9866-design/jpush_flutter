package cn.jpush.android.api;

import android.annotation.TargetApi;
import android.app.ActivityOptions;
import android.app.Notification;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.lang.reflect.Method;

import cn.jpush.android.briage.JPushActionConstants;
import cn.jpush.android.helper.Logger;
import cn.jpush.android.notification.NotificationHelper;
import cn.jpush.android.service.JNotifyActivity;


/**
 * Created by wangmeng on 16/9/21.
 */
public class MultiActionsNotificationBuilder extends DefaultPushNotificationBuilder {
    private static final String TAG = "MultiActionsNotificationBuilder";

    private static final String NOTI_ACT_RES_ID = "notification_action_res_id";
    private static final String NOTI_ACT_TEXT = "notification_action_text";
    private static final String NOTI_ACT_EXTRA_STR = "notification_action_extra_string";

    private static final String INTENT_NOTIFICATION_CLICK_ACTION_PROXY = "cn.jpush.android.intent.NOTIFICATION_CLICK_ACTION_PROXY";
    protected Context mContext;
    private JSONArray actionJSONArray = new JSONArray();

    public MultiActionsNotificationBuilder(Context context) {
        mContext = context;
    }

    public void addJPushAction(int actResId, String actString, String actAction) {
        JSONObject jsonObj = new JSONObject();
        try {
            jsonObj.put(NOTI_ACT_RES_ID, actResId);
            jsonObj.put(NOTI_ACT_TEXT, actString);
            jsonObj.put(NOTI_ACT_EXTRA_STR, actAction);
            actionJSONArray.put(jsonObj);

            Logger.i(TAG, actionJSONArray.toString());
        } catch (JSONException e) {
            Logger.ww(TAG, "Construct action failed!"+e);
//            e.printStackTrace();
        }
    }

    //父类中最终构建 notification 的回调, api 11 以下不会走到这个回调。
    @TargetApi(Build.VERSION_CODES.HONEYCOMB)
    Notification getNotification(Notification.Builder builder) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.JELLY_BEAN) {
            for (int index = 0; index < actionJSONArray.length(); index++) {
                try {
                    JSONObject jsonObj = actionJSONArray.getJSONObject(index);
                    ActivityOptions activityOptions = null;
                    if (Build.VERSION.SDK_INT >= 34) {
                        try {
                            activityOptions = ActivityOptions.makeBasic();
                            Class<?> activityOptionsCompatClass = ActivityOptions.class;
                            int modeAllowed = activityOptionsCompatClass.getField("MODE_BACKGROUND_ACTIVITY_START_ALLOWED").getInt(null);
                            int modeDenied = activityOptionsCompatClass.getField("MODE_BACKGROUND_ACTIVITY_START_DENIED").getInt(null);
                            Method setModeMethod = activityOptionsCompatClass.getMethod("setPendingIntentCreatorBackgroundActivityStartMode", int.class);
                            setModeMethod.invoke(activityOptions, true ? modeAllowed : modeDenied);
                        } catch (Throwable e) {
                        }
                    }
                    Intent intent = new Intent(INTENT_NOTIFICATION_CLICK_ACTION_PROXY);
                    intent.putExtra(JPushInterface.EXTRA_NOTIFICATION_ACTION_EXTRA, jsonObj.getString(NOTI_ACT_EXTRA_STR));
                    PendingIntent pendingIntent = null;
                    intent.setClass(mContext, JNotifyActivity.class);
                    intent.setFlags(Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS);
                    intent.putExtra("isNotification", true);
                    intent.putExtra("multi_notification_msg", notificationMessage);
                    pendingIntent = PendingIntent.getActivity(
                            mContext, index, intent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE, activityOptions == null ? null : activityOptions.toBundle());

                    Logger.i(TAG, "Add notification action: res - " + jsonObj.getInt(NOTI_ACT_RES_ID) + ", string - " +
                            jsonObj.getString(NOTI_ACT_TEXT) + ", extra - " + jsonObj.getString(NOTI_ACT_EXTRA_STR));

                    builder.addAction(jsonObj.getInt(NOTI_ACT_RES_ID), jsonObj.getString(NOTI_ACT_TEXT), pendingIntent)
                            .setAutoCancel(true);
                } catch (JSONException e) {
                    Logger.ww(TAG, "Parse Action from preference preference failed!"+e);
//                    e.printStackTrace();
                }
            }

            if (actionJSONArray.length() == 0) {
                NotificationHelper.addCustomButtons(context, notificationMessage.customButtons, builder, notificationMessage.msgId, (byte) notificationMessage.platform);
            }

            return builder.build();
        } else {
            Logger.i(TAG, "Device with SDK_VERSION < 16, show original notification style.");
            return builder.getNotification();
        }

    }

    //收到对应的 builder 编号后从本地保存的字符串中解析出对象。 已经通过字符串前缀区分 builder 的类型。
    public static PushNotificationBuilder parseFromPreference(Context context,String preferenceBuilderString) {
        MultiActionsNotificationBuilder builder = new MultiActionsNotificationBuilder(context);
        try {
            builder.actionJSONArray = new JSONArray(preferenceBuilderString);
        } catch (JSONException e) {
            Logger.ww(TAG, "Parse builder from preference failed!"+e);
//            e.printStackTrace();
        }
        return builder;
    }

    //把 Builder 字符串化之后传输。
    public String toString() {
        return actionJSONArray.toString();
    }

}
