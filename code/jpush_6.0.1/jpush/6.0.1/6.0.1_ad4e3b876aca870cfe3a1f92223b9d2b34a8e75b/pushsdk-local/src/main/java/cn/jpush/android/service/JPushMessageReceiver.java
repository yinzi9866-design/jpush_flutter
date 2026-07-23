package cn.jpush.android.service;

import android.app.Notification;
import android.app.Service;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.Message;
import android.os.Messenger;
import android.util.Log;

import java.lang.ref.WeakReference;

import cn.jpush.android.api.CmdMessage;
import cn.jpush.android.api.CustomMessage;
import cn.jpush.android.api.JPushMessage;
import cn.jpush.android.api.NotificationCustomButton;
import cn.jpush.android.api.NotificationMessage;
import cn.jpush.android.local.ActionHelper;
import cn.jpush.android.local.JPushConstants;

/**
 * 极光消息接收器
 */
public abstract class JPushMessageReceiver extends BroadcastReceiver {


//    @Override
    public final void onReceive(Context context, Intent intent) {
        ActionHelper.getInstance().onJPushMessageReceive(context,this,intent);
    }

    /**
     * 以下是对外接口
     */

    public Notification getNotification(Context context, NotificationMessage pushMessage) {

        return null;
    }

    public void onMessage(Context context, CustomMessage customMessage) {
        ActionHelper.getInstance().onMessage(context, customMessage);
    }

    public void onNotifyMessageOpened(Context context, NotificationMessage message) {
        ActionHelper.getInstance().onNotifyMessageOpened(context, message);
    }

    public void onNotifyMessageArrived(Context context, NotificationMessage message) {
        ActionHelper.getInstance().onNotifyMessageArrived(context, message);
    }

    public void onNotifyMessageUnShow(Context context, NotificationMessage message) {

    }

    public void onNotifyMessageDismiss(Context context, NotificationMessage message) {

    }

    public void onRegister(Context context, String registrationId) {

    }

    public void onConnected(Context context, boolean isConnected) {

    }

    public void onCommandResult(Context context, CmdMessage cmdMessage) {

    }

    /**
     * 自定义通知按钮点击回调
     * @param context
     * @param notificationCustomButton
     */
    public void onNotifyButtonClick(Context context, NotificationCustomButton notificationCustomButton){

    }

    public void onMultiActionClicked(Context context, Intent intent) {
        ActionHelper.getInstance().onMultiAction(context, intent);
    }

    /**
     * property操作相关的回调
     *
     * @param context
     * @param jPushMessage tag操作的结果信息
     */
    public void onPropertyOperatorResult(Context context, JPushMessage jPushMessage) {
    }

    /**
     * tag操作相关的回调
     *
     * @param context
     * @param jPushMessage tag操作的结果信息
     */
    public void onTagOperatorResult(Context context, JPushMessage jPushMessage) {
    }

    /**
     * check tag与当前用户绑定状态的回调
     *
     * @param context
     * @param jPushMessage check tag绑定状态操作的结果信息
     */
    public void onCheckTagOperatorResult(Context context, JPushMessage jPushMessage) {
    }

    /**
     * alias操作相关的回调
     *
     * @param context
     * @param jPushMessage alias操作的结果信息
     */
    public void onAliasOperatorResult(Context context, JPushMessage jPushMessage) {
    }

    /**
     * alias操作相关的回调
     *
     * @param context
     * @param jPushMessage alias操作的结果信息
     */
    public void onMobileNumberOperatorResult(Context context, JPushMessage jPushMessage) {
    }


    /**
     * SDK检测到当前应用的系统设置里通知开关是否打开
     *
     * @param isOn   true表示打开，false表示关闭
     * @param source 0表示初始化后检测到，1表示检测到开关状态变更
     */
    public void onNotificationSettingsCheck(Context context, boolean isOn, int source) {
    }


    public boolean isNeedShowNotification(Context context, NotificationMessage notificationMessage, String processName) {

        return true;
    }

    //二期对外回调
    public void onInAppMessageShow(Context context, NotificationMessage message) {
        ActionHelper.getInstance().onInAppMessageShow(context, message);
    }

    public void onInAppMessageClick(Context context, NotificationMessage message) {
        ActionHelper.getInstance().onInAppMessageClick(context, message);
    }

    /**
     * 触发地理围栏
     *
     * @param context
     * @param geofence  围栏详情
     * @param longitude 触发时经度
     * @param latitude  触发时维度
     */
    public void onGeofenceRegion(Context context, String geofence, double longitude, double latitude) {

    }

    /**
     * 拉取地理围栏列表的回调，拉取仅支持回调类型
     *
     * @param context
     * @param geofences 地理围栏列表
     */
    public void onGeofenceReceived(Context context, String geofences) {

    }



}
