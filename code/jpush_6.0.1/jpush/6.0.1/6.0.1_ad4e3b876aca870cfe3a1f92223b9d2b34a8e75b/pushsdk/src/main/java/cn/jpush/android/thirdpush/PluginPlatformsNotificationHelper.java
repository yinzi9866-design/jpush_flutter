package cn.jpush.android.thirdpush;


import android.content.Context;
import android.content.Intent;
import android.text.TextUtils;

import java.util.LinkedList;
import java.util.List;

import cn.jpush.android.briage.JPushActionConstants;
import cn.jpush.android.cache.Key;
import cn.jpush.android.cache.Sp;
import cn.jpush.android.helper.JPushReportHelper;
import cn.jpush.android.helper.Logger;
import cn.jpush.android.helper.ReportStateCode;
import cn.jpush.android.message.MessageHelper;
import cn.jpush.android.message.PushEntity;
import cn.jpush.android.notification.NotificationHelper;
import cn.jpush.android.notification.NotificationRecords;

/**
 * 接入三方通知后,相关通知的处理
 */
public class PluginPlatformsNotificationHelper {
    private static final String TAG = "PluginPlatformsNotificationHelper";
    public static int id = 0;
    public static final int HANDLE_TYPE_CLICKED = 0;
    public static final int HANDLE_TYPE_ARRIVED = 1;
    public static final int HANDLE_TYPE_UNSHOW = 2;
    public static final int HANDLE_TYPE_CUSTOM_BUTTON_CLICKED = 3;
    public static void handleNotification(Context context, String content,String tMessageId, int notificationID, byte plateform,int handleType) {
        if (context == null) {
            Logger.ww(TAG, "context was null");
            return;
        }
        if (TextUtils.isEmpty(content)) {
            Logger.ww(TAG, "content was null");
            return;
        }
        Logger.v(TAG, "message content:" + content);
        PushEntity entity = parseContent(context, content,tMessageId);
        Logger.v(TAG, "entity:" + entity);
        if (entity == null) {
            Logger.ww(TAG, "entity was null");
            return;
        }
        if(TextUtils.isEmpty(entity.messageId)){
            Logger.ww(TAG,"message id was empty");
            return;
        }
        entity.platform = plateform;
        entity.notificationId = notificationID;
        switch (handleType){
            case HANDLE_TYPE_CLICKED:
                //点击通知的行为
                onNotificationMessageClick(context, entity, tMessageId, notificationID);
                // 点击后，添加到已清除列表里
                List<String> idList = new LinkedList<>();
                idList.add(entity.messageId);
                NotificationRecords.saveCancelIds(context, idList, MessageHelper.MESSAGE_TYPE_NOTIFICATION);
                break;
            case HANDLE_TYPE_ARRIVED:
                //通知展示
                onNotificationMessageArrived(context, entity, tMessageId, notificationID);
                break;
            case HANDLE_TYPE_UNSHOW:
                //通知前台不展示
                onNotificationMessageUnShow(context, entity, tMessageId, notificationID);
                break;
        }
    }
    public static void handleNotificationCustomButton(Context context, String content,String tMessageId, int notificationID, byte plateform,int handleType) {
        if (context == null) {
            Logger.ww(TAG, "customButton context was null");
            return;
        }
        if (TextUtils.isEmpty(content)) {
            Logger.ww(TAG, "customButton content was null");
            return;
        }
        Logger.v(TAG, "customButton content:" + content);
        PushEntity.CustomButton customButton = PushEntity.CustomButton.fromJSON(content);
        Logger.v(TAG, "customButton:" + customButton);
        if (customButton == null) {
            Logger.ww(TAG, "customButton was null");
            return;
        }
        if(TextUtils.isEmpty(customButton.msgId)){
            Logger.ww(TAG,"customButton id was empty");
            return;
        }
        switch (handleType){
            case HANDLE_TYPE_CUSTOM_BUTTON_CLICKED:
                //点击通知的行为
                onCustomButtonClick(context, customButton);
                // 点击后，添加到已清除列表里
                List<String> idList = new LinkedList<>();
                idList.add(customButton.msgId);
                NotificationRecords.saveCancelIds(context, idList, MessageHelper.MESSAGE_TYPE_NOTIFICATION);
                break;
        }
    }

    public static PushEntity parseContent(Context context, String content, String tMessageId) {
        PushEntity pushEntity = PushEntity.parseThirdNotification(context, content, tMessageId);
        return pushEntity;
    }

    private static void onNotificationMessageArrived(Context context, PushEntity entity,String tMessageId, int notificationID) {
        Logger.v(TAG, "Action - onNotificationMessageArrived");
        NotificationHelper.sendToUserReceiver(context, JPushActionConstants.Notification.ACTION_NOTIFICATION_ARRIVED,entity, null);
        JPushReportHelper.reportThirdSDKMsgActionResult(entity.messageId, tMessageId,
                    entity.platform, ReportStateCode.RESULT_TYPE_NOTIFACTION_SHOW, context);
    }

    private static void onNotificationMessageUnShow(Context context, PushEntity entity,String tMessageId, int notificationID) {
        Logger.v(TAG, "Action - onNotificationMessageUnShow in foreground");
        entity.notificationId = notificationID;
        NotificationHelper.sendToUserReceiver(context, JPushActionConstants.Notification.ACTION_NOTIFICATION_UN_SHOW,entity, null);
        JPushReportHelper.reportThirdSDKMsgActionResult(entity.messageId, tMessageId,
                entity.platform, ReportStateCode.RESULT_TYPE_DISPLAY_BY_FOREGROUND, context);
    }

    private static void onNotificationMessageClick(Context context, PushEntity entity,String tMessageId, int notificationID) {
        Logger.v(TAG, "Action - onNotificationMessageClick");
        if (!entity.isRichPush) {
            //仅仅是通知,发送通知点开的通知
            NotificationHelper.sendToUserReceiver(context, JPushActionConstants.Notification.ACTION_NOTIFICATION_OPENED,entity, null);
//            JPushReportHelper.reportThirdSDKMsgActionResult(entity.messageId, tMessageId,
//                    entity.platform,ReportStateCode.RESULT_TYPE_CLICK, context);
        } else {
            //只处理FCM 前台 时候的富媒体
            if(entity.platform==JPushActionConstants.ThirdPush.PLATFORM_FCM){
                openRichPushActivity(context,entity);
            }
        }
    }
    private static void onCustomButtonClick(Context context, PushEntity.CustomButton customButton) {
        Logger.v(TAG, "Action - onCustomButtonClick");
        Intent intent = new Intent();
        intent.putExtra(JPushActionConstants.Notification.KEY.MSG_CUSTOM_BUTTON,customButton.toJSON().toString());
        NotificationHelper.sendToUserReceiver(context, JPushActionConstants.Notification.ACTION_NOTIFICATION_OPENED_CUSTOM_BUTTON,null, intent);
    }

    private static void openRichPushActivity(Context context, PushEntity entity){
        Intent openIntent = null;
        if(PushEntity.RICH_TYPE_POP_WINDOW ==entity.richType){
            openIntent = NotificationHelper.getPopActivityIntent(context,JPushActionConstants.Notification.ACTION_NOTIFICATION_OPENED,entity);
        }else{
            openIntent = NotificationHelper.getPushActivityIntent(context,JPushActionConstants.Notification.ACTION_NOTIFICATION_OPENED,entity);
        }

        if (openIntent != null) {
            //TODO::小米设备上测试结果发现该段代码是跑在小米sdk的IntentService中,测试结果为不增加FLAG_ACTIVITY_NEW_TASK flag start不了对应的activity
            openIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            context.getApplicationContext().startActivity(openIntent);
        } else {
            //TODO:: 解析失败添加上报
        }
    }
}
