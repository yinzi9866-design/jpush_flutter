package cn.jpush.android.api;

import android.app.Notification;
import android.content.Context;
import android.os.Bundle;

import cn.jpush.android.briage.JPushActionConstants;
import cn.jpush.android.briage.JPushGobal;
import cn.jpush.android.helper.JCoreHelper;
import cn.jpush.android.helper.JPushReportHelper;
import cn.jpush.android.local.ActionHelper;
import cn.jpush.android.message.PushEntity;
import cn.jpush.android.notification.ChannelHelper;
import cn.jpush.android.notification.NotificationHelper;
import cn.jpush.android.util.AndroidUtil;

/**
 * Created by cloud on 18/4/23.
 */

public abstract class JThirdPlatFormInterface {
    public static final String ACTION_NOTIFICATION_SHOW = "action_notification_show";
    public static final String ACTION_NOTIFICATION_ARRIVED = "action_notification_arrived";
    public static final String ACTION_NOTIFICATION_UN_SHOW = "action_notification_unshow";
    public static final String ACTION_NOTIFICATION_CLCKED = "action_notification_clicked";
    public static final String ACTION_NOTIFICATION_CUSTOM_BUTTON_CLCKED = "action_notification_custom_button_clcked";
    public static final String ACTION_RREGISTER_TTOKEN = "action_rregister_ttoken";
    public static final String ACTION_SEND_EXCEPTION = "action_send_exception";
    public static final String KEY_DATA = "data";
    public static final String KEY_MSG_ID = "msg_id";
    public static final String KEY_NOTI_ID = "noti_id";
    public static final String KEY_PLATFORM = "platform";
    public static final String KEY_CODE = "code";
    public static final String KEY_MSG = "msg";
    public static final String KEY_ROM_TYPE = "rom_type";
    public static final String EXCEPTION_TYPE = "exception_type";
    public static final String KEY_EXTRA = "extra";
    public static final String KEY_VENDOR_SDK_VER= "vendor_sdk_ver";
    public static final String KEY_PLUGIN_SDK_VER = "plugin_sdk_ver";
    public static final String KEY_VENDOR_PUSH_APP_KEY_MISS = "j10000" ;
    public static final String KEY_VENDOR_PUSH_INIT_UNKNOWN_EXCEPTION = "j10001" ;
    public static final String KEY_VENDOR_PUSH_STATUS_EXCEPTION = "j10002" ;
    public static final String KEY_VENDOR_PUSH_MANUFACTURE_UNKNOWN = "j10003";
    public static final int CMD_CALL_BACK = JPushActionConstants.Notification.CMD_CALL_BACK;


    public static final String KEY_TTOKEN = "token";

    //发送regid
    public static final String ACTION_PLUGIN_PALTFORM_REQUEST_REGID = "intent.plugin.platform.REQUEST_REGID";
    //刷新token
    public static final String ACTION_PLUGIN_PALTFORM_REFRESSH_REGID = "intent.plugin.platform.REFRESSH_REGID";

    //转入service进程进行统一处理
    public static final String ACTION_PLUGIN_PALTFORM_ON_MESSAGING = "intent.plugin.platform.ON_MESSAGING";


    public abstract void init(Context context);

    public abstract String getToken(Context context);

    public abstract boolean isSupport(Context context);

    public abstract byte getRomType(Context context);

    public abstract void register(Context context, Bundle bundle);

    public void stopPush(Context context){

    }
    public void resumePush(Context context){

    }
    public abstract  String getRomName();

    public abstract String getAppkey(Context context);

    public abstract String getAppId(Context context);

    public abstract boolean isNeedClearToken(Context context);

    public abstract void clearNotification(Context context,int notificationID);
    public abstract void clearAllNotification(Context context);

    public boolean needSendToMainProcess(){
        return false;
    }
    public static void onEvent(Thread t, Throwable e){
        ActionHelper.getInstance().onEvent(t,e);
    }
    public static void doAction(Context context, String action, Bundle bundle){
        if(bundle==null){
            bundle = new Bundle();
        }
        bundle.putString(JPushActionConstants.ThirdPush.KEY_ACTION,action);
        ActionHelper.getInstance().doAction(context, JPushActionConstants.ThirdPush.ACTION_THIRD_ACTION,bundle);
    }
    public static int getNofiticationID(String msgId,int idType){
        return NotificationHelper.getNotificationID(msgId,idType);
    }
    public static void sendActionByJCore(Context context,Bundle bundle,String action){
        JCoreHelper.runActionWithService(context, JPushGobal.SDK_TYPE,action,bundle);
    }
    public static String toHash(String source){
        return AndroidUtil.toHash(source);
    }
    public static  void setNotificationChannel(Context context,Notification.Builder builder, String channelId, CharSequence channelName, int priority, int notificationAlertType, int importance){
        ChannelHelper.fixChannel(context, builder, channelId, channelName, priority,notificationAlertType, null, importance);
    }

    public static  void setNotificationChannel(Context context,Notification.Builder builder, String channelId, CharSequence channelName, int priority, int notificationAlertType, String sound, int importance){
        ChannelHelper.fixChannel(context, builder, channelId, channelName, priority,notificationAlertType, sound, importance);
    }

    public static  void setNotification(Context context, Notification notification, String channelId, CharSequence channelName, int priority, int notificationAlertType, String sound, int importance){
        ChannelHelper.fixNoti(context, notification, channelId, channelName, priority,notificationAlertType, sound, importance);
    }

    public static void reportThirdSDKMsgActionResult(String messageId, String tMessageId, byte sdkType, long resultCode, Context context) {
        JPushReportHelper.reportThirdSDKMsgActionResult(messageId,tMessageId,sdkType,resultCode,context);
    }

    public static NotificationMessage parseMessage(Context context,String data){
       return PushEntity.parseThirdNotification(context, data, "").toNotificationMessage();
    }

}
