package cn.jpush.android.analytics;

import android.content.Context;
import android.os.Bundle;
import android.text.TextUtils;

import org.json.JSONObject;

import cn.jiguang.api.JCoreManager;
import cn.jpush.android.api.NotificationMessage;
import cn.jpush.android.cache.Key;
import cn.jpush.android.cache.Sp;
import cn.jpush.android.helper.JCoreHelper;
import cn.jpush.android.helper.Logger;
import cn.jpush.android.message.PushEntity;
import cn.jpush.android.notification.NotificationHelper;


public class JAnalytics {

    private static final String TAG = "JAnalytics";


    //点击通知栏消息	JPush	通知点击时	2025
    public static void sendClickNotificationMessage(Context context, PushEntity pushEntity) {
        Logger.d(TAG, "sendClickNotificationMessage");
        JSONObject jsonObject = getJsonNotificationMessage(context, pushEntity);
        report(context, "jg_message_click", jsonObject);
    }


    //清除通知栏消息	JPush	通知被清除时	2026
    public static void sendClearNotificationMessage(Context context, PushEntity pushEntity) {
//        send(context, ReportStateCode.NOTIFICATION_MESSAGE_REMOVE, "Clear the notification bar message");
        Logger.d(TAG, "sendClearNotificationMessage");
        JSONObject jsonObject = getJsonNotificationMessage(context, pushEntity);
        report(context, "jg_message_clean", jsonObject);
    }


    public static void report(Context context, String eventId, JSONObject eventProperty) {
        Logger.d(TAG, "report eventId:" + eventId + ", eventProperty:" + eventProperty);
        Bundle bundle = new Bundle();
        bundle.putString("event_id", eventId);
        if (null != eventProperty) {
            bundle.putString("event_property", eventProperty.toString());
        }
        JCoreManager.onEvent(context, "JPUSH", 89, "report_reserved", bundle);
    }

    private static JSONObject getJsonNotificationMessage(Context context, PushEntity pushEntity) {

//        jg_msg_id	推送ID	字符串
//        jg_task_id	任务ID	字符串?
//        jg_project_id	计划ID	字符串?
//        jg_msg_title	消息标题	字符串
//        jg_msg_content	消息内容	字符串
//        jg_msg_type	消息类型	字符串?
//        jg_msg_url	跳转页面	字符串?
        JSONObject jsonObject = new JSONObject();
        try {
            NotificationMessage notificationMessage = pushEntity.toNotificationMessage();
            if (TextUtils.isEmpty(notificationMessage.appkey)) {
                notificationMessage.appkey = JCoreHelper.getAppKey(context);
            }
            Logger.w(TAG, "notificationMessage:" + notificationMessage);
            jsonObject.put("jg_msg_id", notificationMessage.msgId);
            jsonObject.put("jg_msg_title", notificationMessage.notificationTitle);
            jsonObject.put("jg_msg_content", notificationMessage.notificationContent);
            jsonObject.put("jg_msg_type", pushEntity.msgType);
            jsonObject.put("jg_msg_url", notificationMessage.deeplink);
            jsonObject.put("jg_target_event", notificationMessage.notificationTargetEvent);
            String extras = notificationMessage.notificationExtras;
            if (null != extras) {
                try {
                    JSONObject jsonO = new JSONObject(extras);
                    jsonObject.put("jg_task_id", jsonO.optString("_jg_taskid", ""));//任务
                    jsonObject.put("jg_plan_id", jsonO.optString("_jg_planid", ""));//计划
                } catch (Throwable e) {
                }
            }
        } catch (Throwable e) {
//            e.printStackTrace();
            Logger.ee(TAG, "getJsonNotificationMessage:", e);
        }
        return jsonObject;
    }


}
