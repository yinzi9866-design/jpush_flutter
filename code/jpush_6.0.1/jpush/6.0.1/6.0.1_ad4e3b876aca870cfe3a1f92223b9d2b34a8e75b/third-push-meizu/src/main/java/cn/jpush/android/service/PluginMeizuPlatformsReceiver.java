package cn.jpush.android.service;


import android.content.Context;
import android.content.Intent;
import android.os.Bundle;

import com.meizu.cloud.pushsdk.MzPushMessageReceiver;
import com.meizu.cloud.pushsdk.handler.MzPushMessage;
//import com.meizu.cloud.pushsdk.notification.PushNotificationBuilder;
import com.meizu.cloud.pushsdk.platform.message.PushSwitchStatus;
import com.meizu.cloud.pushsdk.platform.message.RegisterStatus;
import com.meizu.cloud.pushsdk.platform.message.SubAliasStatus;
import com.meizu.cloud.pushsdk.platform.message.SubTagsStatus;
import com.meizu.cloud.pushsdk.platform.message.UnRegisterStatus;

import cn.jpush.android.api.JThirdPlatFormInterface;
import cn.jpush.android.helper.Logger;
import cn.jpush.android.thirdpush.meizu.MeizuPushHelper;
import cn.jpush.android.thirdpush.meizu.MeizuPushManager;


/**
 * Created by jiguang on 17/3/31.P
 */

public class PluginMeizuPlatformsReceiver extends MzPushMessageReceiver {
    private static final String TAG = "MeizuPlatformsReceiver";
    private static Context mContext = null;
    @Override
    public void onReceive(Context context, Intent intent) {
        mContext = context;
        super.onReceive(context, intent);
    }

    public void onRegister(Context context, String s) {
        Logger.dd(TAG,"onRegister pushId:"+s);
    }

    public void onMessage(Context context, String s) {
        //透传消息回调，透传功能已停用
        Logger.dd(TAG, "onMessage is called" + s);
    }

    @Override
    public void onNotificationArrived(Context context, MzPushMessage mzPushMessage) {
        Logger.dd(TAG, "onNotificationArrived is called. " + mzPushMessage);
        if(mzPushMessage == null){
            Logger.dd(TAG,"message was null");
            return;
        }
        //Arrived a notification message. Content is
        MeizuPushHelper.doMeizuPushMessage(context,mzPushMessage, MeizuPushManager.ACTION_NOTIFICATION_ARRIVED);

    }

    @Override
    public void onNotificationClicked(Context context, MzPushMessage mzPushMessage) {
        Logger.dd(TAG, "onNotificationClicked is called. " + mzPushMessage);
        if(mzPushMessage == null){
            Logger.dd(TAG,"message was null");
            return;
        }
        //clicked a notification message. Content is
//        MeizuPushHelper.doMeizuPushMessage(context,mzPushMessage,MeizuPushManager.ACTION_NOTIFICATION_CLCKED);

    }

    @Override
    public void onNotificationDeleted(Context context, MzPushMessage mzPushMessage) {
        Logger.dd(TAG, "onNotificationDeleted is called. " + mzPushMessage);
    }

    public void onUnRegister(Context context, boolean b) {
        Logger.ii(TAG, "onUnRegister is called");
    }

    @Override
    public void onPushStatus(Context context, PushSwitchStatus pushSwitchStatus) {
        Logger.ii(TAG, "onPushStatus is called");

    }

    @Override
    public void onRegisterStatus(Context context, RegisterStatus registerStatus) {
        Logger.ki(TAG, "onRegisterStatus:" + String.valueOf(registerStatus));
        String pushId = null;
        if (registerStatus != null) {
            pushId = registerStatus.getPushId();
            Logger.kw(TAG, "PushId is " + String.valueOf(pushId));
            MeizuPushHelper.sendException(context,"0");
        }
        try {
            Bundle bundle = new Bundle();
            bundle.putString(JThirdPlatFormInterface.KEY_TTOKEN,pushId);
            bundle.putByte(JThirdPlatFormInterface.KEY_PLATFORM, MeizuPushHelper.PLATFORM_MEIZU);
            MeizuPushManager.doAction(context,MeizuPushManager.ACTION_RREGISTER_TTOKEN,bundle);
        } catch (Throwable e) {
            Logger.kw(TAG, "Update pushId unexpected error:" + e.getMessage());
        }

    }

    @Override
    public void onUnRegisterStatus(Context context, UnRegisterStatus unRegisterStatus) {
        Logger.dd(TAG, "onUnRegisterStatus:" + String.valueOf(unRegisterStatus));
    }

    @Override
    public void onSubTagsStatus(Context context, SubTagsStatus subTagsStatus) {
        Logger.dd(TAG, "onSubTagsStatus:" + String.valueOf(subTagsStatus));


    }

    @Override
    public void onSubAliasStatus(Context context, SubAliasStatus subAliasStatus) {
        Logger.ii(TAG, "onSubAliasStatus:" + String.valueOf(subAliasStatus));

    }

//    @Override
//    public void onUpdateNotificationBuilder(PushNotificationBuilder pushNotificationBuilder) {
//        try {
//            if (mContext == null){
//                Logger.ww(TAG,"onUpdateNotificationBuilder context is null");
//                return;
//            }
//
//            //先加载mz_push_notification_small_icon，失败再加载jpush_notification_icon，防止不设置可能通知无法显示
//            int icon = mContext.getResources().getIdentifier("mz_push_notification_small_icon", "drawable",
//                    mContext.getPackageName());
//
//            if(icon == 0) {
//                icon = mContext.getResources().getIdentifier("jpush_notification_icon", "drawable",
//                        mContext.getPackageName());
//            }
//
//            if (icon != 0) {
//                pushNotificationBuilder.setStatusBarIcon(icon);
//            }
//        } catch (Throwable e) {
//            Logger.ww(TAG, "set meizu statusbar icon error:" + e.toString());
//        }
//
//    }
}
