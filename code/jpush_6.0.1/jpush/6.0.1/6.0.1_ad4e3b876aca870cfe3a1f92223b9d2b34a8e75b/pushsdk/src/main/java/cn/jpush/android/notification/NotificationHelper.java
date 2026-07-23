package cn.jpush.android.notification;

import android.annotation.SuppressLint;
import android.annotation.TargetApi;
import android.app.ActivityOptions;
import android.app.AppOpsManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.ContentProviderClient;
import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.drawable.AdaptiveIconDrawable;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.Icon;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.service.notification.StatusBarNotification;
import android.text.TextUtils;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.File;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Calendar;
import java.util.Iterator;
import java.util.TreeMap;
import java.util.UUID;
import java.util.zip.Adler32;

import cn.jpush.android.BuildConfig;
import cn.jpush.android.analytics.JAnalytics;
import cn.jpush.android.api.JPushInterface;
import cn.jpush.android.api.NotificationCustomButton;
import cn.jpush.android.api.NotificationMessage;
import cn.jpush.android.api.PushNotificationBuilder;
import cn.jpush.android.briage.JPushActionConstants;
import cn.jpush.android.briage.JPushGobal;
import cn.jpush.android.cache.Key;
import cn.jpush.android.cache.PushConfig;
import cn.jpush.android.cache.Sp;
import cn.jpush.android.helper.JCoreHelper;
import cn.jpush.android.helper.JMessageReceiverHelper;
import cn.jpush.android.helper.JPushReportHelper;
import cn.jpush.android.helper.Logger;
import cn.jpush.android.helper.ReportStateCode;
import cn.jpush.android.local.JPushConstants;
import cn.jpush.android.message.MessageHelper;
import cn.jpush.android.message.PushEntity;
import cn.jpush.android.net.HttpManager;
import cn.jpush.android.service.JNotifyActivity;
import cn.jpush.android.service.JPushMessageReceiver;
import cn.jpush.android.statistic.JPushApiStatistics;
import cn.jpush.android.thirdpush.ThirdPushManager;
import cn.jpush.android.ui.PopWinActivity;
import cn.jpush.android.ui.PushActivity;
import cn.jpush.android.util.AndroidUtil;
import cn.jpush.android.util.DateUtils;
import cn.jpush.android.util.FileUtils;
import cn.jpush.android.util.JRunnable;
import cn.jpush.android.util.Secure;
import cn.jpush.android.util.UniqueIntGenerator;

public class NotificationHelper {
    private static final String TAG = "NotificationHelper";
    public static final int NOT_DEEP_LINK_MESSAGE = 0;
    public static final int DEV_DEEP_LINK_MESSAGE = 1;
    public static final int AD_DEEP_LINK_MESSAGE = 2;
    public static final int TYPE_MESSAGE_SHOW = 0;
    public static final int DEFAULT_ICON_SIZE = 30*1024 * 10;//默认下载图标的最大尺寸，超过该尺寸图片不进行下载，通知不展示 图片大小限制放大到300kb


    // 包括本地通知和通道的通知
    public static void processMessage(Context context, PushEntity pushEntity) {
        Logger.d(TAG, "[processMessage] pushEntity:" + pushEntity);
        if (pushEntity.showMode != 0) {
            Logger.d(TAG, "Unexpected: unknown show  mode - " + pushEntity.showMode);
            JPushReportHelper.reportMsgResult(pushEntity.messageId, ReportStateCode.RESULT_TYPE_PUSH_ERROR_SHOW_MODE_INVALID, context);
            return;
        }
        //异步处理通知
        JCoreHelper.majorExecutor(context, JPushGobal.SDK_TYPE, new NotifyAction(context, pushEntity));
    }

    public static int getNotificationID(PushEntity entity){
        return getNotificationID(TextUtils.isEmpty(entity.overrideMessageId)?entity.messageId:entity.overrideMessageId,ThirdPushManager.PLATFORM_UNKNOW);
    }


    public static int getNotificationID(String msgId,int idType) {
//        if (idType == ThirdPushManager.PLATFORM_MEIZU){
//            try {
//                String md5str = AndroidUtil.toMD5(msgId);
//                if (!TextUtils.isEmpty(md5str) && md5str.length()>=8){
//                    String notiID = md5str.substring(0, 8);
//                    return Integer.parseInt(notiID);
//                }
//            } catch (Throwable e) {
//                Logger.e(TAG,"parse meizu getNotificationID failed,"+e.getMessage());
//            }
//        }
        if (TextUtils.isEmpty(msgId)) {
            Logger.d(TAG, "action:getNotificationID - empty messageId");
            return 0;
        }
        int nId = 0;
        try {
            nId = Integer.valueOf(msgId);
            return nId;
        } catch (Exception e) {
            Logger.w(TAG, "Ths msgId is not a integer");
        }

        Adler32 adler32 = new Adler32();
        adler32.update(msgId.getBytes());
        nId = (int) adler32.getValue();
        if (nId < 0) {
            nId = Math.abs(nId);
        }
        return nId;
    }
    public static Uri findUri(Context context, String sound){
        try {
            if (!TextUtils.isEmpty(sound)){
                int resId = context.getResources().getIdentifier(sound, "raw", context.getPackageName());
                if (resId != 0){
                    Uri soundUri = Uri.parse(ContentResolver.SCHEME_ANDROID_RESOURCE + "://" + context.getPackageName() + "/raw/" + sound);
                    Logger.d(TAG, "found sound uri=" + soundUri);
                    return soundUri;
                } else {
                    Logger.d(TAG, "not found sound=" + sound);
                }
            }
        } catch (Throwable e){
            Logger.w(TAG, "find sound e:" + e);
        }
        return null;
    }

    public static void modifyNotification(Context context,Notification.Builder builder, ChannelHelper.ChannelInfo channelInfo){
        try {
            if (channelInfo != null){
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && channelInfo.found){
                    Logger.d(TAG, "setChannelId =" + channelInfo.channelId);
                    checkNotificationChannel(context,channelInfo.channelId);
                    builder.setChannelId(channelInfo.channelId);
                }

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.JELLY_BEAN) {
                    builder.setPriority(channelInfo.priority);
                    builder.setDefaults(channelInfo.defaults);
                    builder.setSound(channelInfo.soundUri);
                }
            }
        } catch (Throwable e){
        }
    }
    // 返回通知channle状态。 true ： channel正常； false：channel被关闭
    private static boolean checkNotificationChannel(Context context,String channelId){
        try{
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !TextUtils.isEmpty(channelId)){
                NotificationManager nm = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
                NotificationChannel notificationChannel = (nm != null) ? nm.getNotificationChannel(channelId) : null;
                if(notificationChannel==null||notificationChannel.getImportance()==NotificationManager.IMPORTANCE_NONE){
                    Logger.ww(TAG,channelId+" channel maybe closed,please check it");
                    return false;
                }else{
                    Logger.dd(TAG,channelId+" channel is opened,will use it");
                }
            }
        }catch (Throwable throwable){

        }
        return true;
    }

    public static void modifyNotification(Notification notification, ChannelHelper.ChannelInfo channelInfo){
        try {
            if (channelInfo != null){
                if (Build.VERSION.SDK_INT < Build.VERSION_CODES.JELLY_BEAN) {
                    notification.defaults = channelInfo.defaults;
                    notification.sound = channelInfo.soundUri;
                }
            }
        } catch (Throwable e){
        }
    }

    public static void showNotification(Context context, PushEntity pushEntity) {
        Logger.d(TAG,"showNotification start :"+pushEntity);
        //触发检查通知状态上报
        JCoreHelper.triggerSceneCheck(context);
        //是否为jpush本地默认通知
        boolean isDefaultNotification = false;
        try {
            if (TextUtils.isEmpty(pushEntity.notificationContent)) {
                sendToUserReceiver(context, JPushActionConstants.Notification.ACTION_NOTIFICATION_ARRIVED, pushEntity, null);
                Logger.w(TAG, "notificationContent is empty");
                JPushReportHelper.reportMsgResult(pushEntity.messageId, ReportStateCode.RESULT_TYPE_PUSH_ERROR_NOTIFICATION_CONTENT_EMPTY, context);
                return;
            }
            String messageServiceClass = JPushConstants.getMessageReceiverClass(context);
            NotificationMessage notificationMessage = pushEntity.toNotificationMessage();
            if(checkDisplayForeGround(context,messageServiceClass,pushEntity,notificationMessage)){
                return;
            }
            //老的自定义通知样式开发者自己自定义的附加参数
            String developerArg0 = "";
            //获取大图标和小图标, 支持普通通知小图标设置
            String smallIcon = !TextUtils.isEmpty(pushEntity.source) ? pushEntity.smallIcon : pushEntity.normalSmallIcon;
            NotificationIcon buildSmallIcon = NotificationHelper.buildSmallIcon(JPushConstants.mApplicationContext, pushEntity.source, pushEntity.targetPkgName, smallIcon, pushEntity.messageId,pushEntity.deeplink);
            if (buildSmallIcon.getResultCode()!= NotificationIcon.BUILD_RESULT_CODE_SUCCESS) {
                JPushReportHelper.reportMsgResult(pushEntity.messageId, buildSmallIcon.getResultCode(), context);
                Logger.ww(TAG, "build small icon failed,will not notify this notification");
                return;
            }

            NotificationIcon buildLargeIcon = new NotificationIcon();
            if(!TextUtils.isEmpty(pushEntity.largeIcon)) {//大图标为可选设置，如果大图标有值，则需要检测图标是否下载成功
                //since395图片大小限制默认放开支持到300kb，则轻推送无需针对样式确定图片大小限制
                buildLargeIcon = NotificationHelper.buildLargeIcon(JPushConstants.mApplicationContext,
                        pushEntity.largeIcon, DEFAULT_ICON_SIZE);
                if (buildLargeIcon.getResultCode() != NotificationIcon.BUILD_RESULT_CODE_SUCCESS) {
                    buildLargeIcon = new NotificationIcon();
                }
            }

            //获取自定义通知对象，未获取到则本地构建
            Notification notification = null;
            JPushMessageReceiver pushMessageReceiver = null;
            try {
                if(!TextUtils.isEmpty(messageServiceClass)){
                    pushMessageReceiver = (JPushMessageReceiver) Class.forName(messageServiceClass).newInstance();
                    notification = pushMessageReceiver.getNotification(context, notificationMessage);
                }
            }catch (Throwable throwable){
                Logger.ww(TAG,"get notification from JPushMessageReceiver failed:"+throwable.getMessage());
            }
            if (notification == null) {
                // TODO: 2019/1/4  获取老的自定义通知样式
                PushNotificationBuilder pushNotificationBuilder = getOldCustomNotification(context, notificationMessage);
                if (pushNotificationBuilder != null) {
                    notification = pushNotificationBuilder.buildNotification(context, notificationMessage);
                    developerArg0 = pushNotificationBuilder.getDeveloperArg0();
                }
                if (notification == null) {
                    isDefaultNotification = true;
                    notification = buildDefaultNotification(context, pushEntity, buildSmallIcon,buildLargeIcon);
                }
            }

            int notificationId = getNotificationID(pushEntity);
            pushEntity.notificationId = notificationId;
            pushEntity.developerArg0 = developerArg0;
            Intent openIntent = null;
            if (pushEntity.isRichPush) {
                if (PushEntity.RICH_TYPE_POP_WINDOW == pushEntity.richType) {
                    openIntent = getPopActivityIntent(context, JPushActionConstants.Notification.ACTION_NOTIFICATION_OPENED, pushEntity);
                } else {
                    openIntent = getPushActivityIntent(context, JPushActionConstants.Notification.ACTION_NOTIFICATION_OPENED, pushEntity);
                }
            } else {
                openIntent = getNotifyActivityIntent(context, JPushActionConstants.Notification.ACTION_NOTIFICATION_OPENED, pushEntity);
            }
            notification.contentIntent = getNotificationPendingIntent(context, openIntent);
            //自定义消息不绑定清除事件
            Intent dismissIntent = getNotifyActivityIntent(context, JPushActionConstants.Notification.ACTION_NOTIFICATION_DISMISS, pushEntity);
            notification.deleteIntent = getNotificationPendingIntent(context, dismissIntent);

            //本地通知flag固定为auto cancle
            if (pushEntity.notificationType == 1) {
                pushEntity.notificationRemoveMode = 1;
            }
            notification.flags = Notification.FLAG_SHOW_LIGHTS | getNotifiFlag(pushEntity.notificationRemoveMode);

            //当前是否为静默推送时间
            if (isInSilencePushTime(context)) {
                notification.defaults = 0;
            }
            NotificationManager nm = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm != null) {
                Logger.dd(TAG, "notify: id=" + notificationId + " messageId=" + pushEntity.messageId + " overmessageid=" + pushEntity.overrideMessageId);

                supportBadgeNumber(context, pushEntity.badgeAddNum, notification);
//                long l = System.currentTimeMillis();
                nm.notify(notificationId, notification);
                checkNotficationShow(context,notificationId);
//                Logger.e(TAG,"notify use time:"+(System.currentTimeMillis()-l));

            } else {
                Logger.w(TAG, "NotificationManager is null");
            }
            if (pushEntity.notificationType == 1) {
                Logger.d(TAG, "local notification not offer to notification queue");
            } else {
                //add function to contral notifaction num, remove the notifaction if the num > NOTIFACTION_MAX_NUM
                if (pushEntity.platform == JPushActionConstants.ThirdPush.PLATFORM_UNKNOW) {

                    notificationQueueOffer(context, notificationId);

                    if (isNotificationEnabled(context) == OFF){
                        Logger.kd(TAG, "notification trigger is off, will not show notification");
                        JPushReportHelper.reportMsgResult(pushEntity.messageId, ReportStateCode.RESULT_TYPE_NOTI_OFF, context);
                    }
                } else {
                    Logger.d(TAG, "Third notification:" + pushEntity.platform);
                }
                JPushReportHelper.reportMsgResult(pushEntity.messageId, ReportStateCode.RESULT_TYPE_NOTIFACTION_SHOW, context);
            }
            //通知且非三方厂商通知，均回调给开发者
            if (pushEntity.platform == JPushActionConstants.ThirdPush.PLATFORM_UNKNOW) {
                sendToUserReceiver(context, JPushActionConstants.Notification.ACTION_NOTIFICATION_ARRIVED, pushEntity, null);
            }

        } catch (Throwable throwable) {
            JPushReportHelper.reportMsgResult(pushEntity.messageId,ReportStateCode.RESULT_TYPE_SHOW_NOTIFICATION_UNKNOWN_ERROR,context);
            //如果使用的开发者自定义的通知样式发生错误，需要回调给开发者。
            if (!isDefaultNotification) {
                sendCmdMsgToUser(context, JPushActionConstants.Notification.CMD_CUSTOM_NOTIFICATION_FAILED, 0, throwable.getMessage());
            }
            Logger.e(TAG, "showNotification failed:" + throwable.getMessage());
        }
    }

    private static ActivityOptions getActivityOptions() {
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
        return activityOptions;
    }

    // 厂商通知无法检测
    public static boolean checkNotficationShow(Context context,int notifyId){
        boolean isShow = false;
        try{
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M) {
                NotificationManager nm = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
                StatusBarNotification[]  activeNotifications = nm.getActiveNotifications();
                Logger.d(TAG,"active size:"+activeNotifications.length);
                if(activeNotifications!=null){
                    for (StatusBarNotification sbn :activeNotifications) {
                        if(sbn.getId()==notifyId){
                            isShow = true;
                            break;
                        }
                    }
                }
            }
            if (isShow){
                Logger.dd(TAG,"show  notification success:"+notifyId);
            }else{
                Logger.dd(TAG,"show  notification maybe failed:"+notifyId);
            }
        }catch (Throwable throwable){
            Logger.ww(TAG,"[checkNotficationShow] failed:"+throwable.getMessage());
        }
        return isShow;

    }

    public static void supportBadgeNumber(Context context, Integer addNum, Notification notification){
        if (addNum == null){  //为null则不特别处理，保持系统原本的样子
            return;
        }
        Key<Integer> badgeCurNumKey = Key.BadgeCurNum();
        int curNum = Sp.get(context, badgeCurNumKey);
        if (curNum < 0){    //过滤负数
            curNum = 0;
        }
        if (addNum != 0){   //为0可以不调整数字
            if (curNum + addNum < 0){       //如果将减到负数，保持减到0
                addNum = -curNum;
            }

            curNum += addNum;
            Sp.set(context, badgeCurNumKey.set(curNum));
        }
        Logger.d(TAG,"curNum："+curNum+",addNum:"+addNum);
        setBadgeNumber(context, notification, addNum, curNum);
    }

    public static boolean setBadgeNumber(Context context, Notification notification,  int addNum, int curNum){
        if (Build.MANUFACTURER.equalsIgnoreCase("xiaomi")){
            return setMIUIBadge(notification, addNum);
        } else if (isEmui8()){
            if (curNum == 0 || addNum != 0){  //add为0不需要处理
                return setEMUIBadge(context, curNum);
            }
        } else if (AndroidUtil.isViVo()) {
            if (curNum == 0 || addNum != 0) {  //add为0不需要处理
                return setViVoBadge(context, curNum);
            }
        } else if (Build.MANUFACTURER.equalsIgnoreCase("HONOR")) {
            if (curNum == 0 || addNum != 0) {  //add为0不需要处理
                return setHonorBadge(context, curNum);
            }
        } else if (Build.MANUFACTURER.equalsIgnoreCase("NIO")) {
            if (curNum == 0 || addNum != 0) {  //add为0不需要处理
                return setNioBadge(context, curNum);
            }
        } else {
            Logger.d(TAG, "not support");
        }
        return false;
    }

    private static boolean setNioBadge(Context context, int curNum) {
        try {
            Class<?> skyPushAgentClass = Class.forName("com.skyui.push.sdk.SkyPushAgent"); // 替换为实际包名
            Method getPushServiceMethod = skyPushAgentClass.getMethod("getPushService");
            Object pushService = getPushServiceMethod.invoke(null); // 静态方法，所以传 null
            Method setAppBadgeCountMethod = pushService.getClass().getMethod("setAppBadgeCount", Context.class, int.class, String.class);
            setAppBadgeCountMethod.invoke(pushService, context, curNum, null);
            return true;
        } catch (Throwable e) {

        }
        return false;
    }

    private static boolean setHonorBadge(Context context, int curNum) {
        try {
            String URI_OLD = "content://com.huawei.android.launcher.settings/badge/";
            String URI_NEW = "content://com.hihonor.android.launcher.settings/badge/";
            ContentResolver mContentResolver = context.getContentResolver();
            Uri uri = Uri.parse(URI_NEW);
            String type = mContentResolver.getType(uri);
            if (TextUtils.isEmpty(type)) {
                uri = Uri.parse(URI_OLD);
                type = mContentResolver.getType(uri);
                if (TextUtils.isEmpty(type)) {
                    uri = null;
                    Logger.e(TAG, " setHonorBadge fail, uri is null");
                    return false;
                }
            }
            Bundle extra = new Bundle();
            extra.putString("package", context.getPackageName());
            extra.putString("class", getLaunchIntentClassName(context));
            extra.putInt("badgenumber", curNum);
            mContentResolver.call(uri, "change_badge", null, extra);
            return true;
        } catch (Throwable e) {
            Logger.e(TAG, " setHonorBadge wrong error:" + e);
        }
        return false;
    }
    private static boolean setViVoBadge(Context context, int curNum) {
        try {
            Logger.d(TAG,"setViVoBadge curNum:"+curNum);
            boolean setViVoBadgeFuntouchOS = false;
            try {
                setViVoBadgeFuntouchOS = setViVoBadgeFuntouchOS(context, curNum);
            } catch (Throwable e) {
            }
            boolean setViVoBadgeVOS = false;
            try {
                setViVoBadgeVOS = setViVoBadgeVOS(context, curNum);
            } catch (Throwable e) {
            }
            return setViVoBadgeVOS || setViVoBadgeFuntouchOS;
        } catch (Throwable e) {
            Logger.e(TAG, " setVivoBadge wrong error:" + e);
        }
        return false;
    }

    @SuppressLint("WrongConstant")
    private static boolean setViVoBadgeFuntouchOS(Context context, int curNum) {
        try {
            Intent intent = new Intent();
            intent.setAction("launcher.action.CHANGE_APPLICATION_NOTIFICATION_NUM");
            intent.putExtra("packageName", context.getPackageName());
            intent.putExtra("className", getLaunchIntentClassName(context));
            intent.putExtra("notificationNum", curNum);
            intent.addFlags(0x01000000);
            context.sendBroadcast(intent);
            return true;
        } catch (Throwable e) {
            Logger.e(TAG, " setVivoBadge wrong error:" + e);
        }
        return false;
    }
    private static boolean setViVoBadgeVOS(Context context, int curNum) {
        try {
            Uri uri = Uri.parse("content://" +"com.vivo.abe.provider.launcher.notification.num");
            Bundle extra = new Bundle();
            String packageName = context.getPackageName();
            String className = getLaunchIntentClassName(context);
            extra.putString("package", packageName);//接入的App包名
            extra.putString("class", className);//接入的App class名
            extra.putInt("badgenumber", curNum);//目标的角标数
//            Logger.d(TAG, "[setViVoBadgeVOS] Package: " + packageName + ", Class: " + className);
            /*这里一定要先使用 ContentProviderClient 建立非稳连接，不可以直接通过 getContentResolver()调用 call 方法，会有 Server 端崩溃带崩 Client 端的风险*/
            ContentProviderClient client = null;
            try {
                client = context.getContentResolver().acquireUnstableContentProviderClient(uri);
                if (client != null) {
                    int result = client.call("change_badge", null, extra).getInt("result");
                    if (0 == result) {
                        return true;
                    } else {
                        Logger.w(TAG, "[setViVoBadgeVOS] result: " + result);
                    }
                } else {
                    Logger.w(TAG, "[setViVoBadgeVOS] Failed to get ContentProviderClient, VIVO badge interface not supported");
                }
            } catch (Exception e) {
                Logger.e(TAG, "[setViVoBadgeVOS] Exception calling VIVO badge interface: " + e.getMessage(), e);
            } finally {
                if (client != null) {
                    if(Build.VERSION.SDK_INT >=Build.VERSION_CODES.N){
                        client.close();
                    } else {
                        client.release();
                    }
                }
            }
        } catch (Throwable e) {
            Logger.e(TAG, "[setViVoBadgeVOS] Failed to set VIVO badge: " + e.getMessage(), e);
        }
        Logger.w(TAG, "[setViVoBadgeVOS] VIVO badge setting failed, returning false");
        return false;
    }


    private static boolean isEmui8() {
        try {
            Class<?>[] clsArray = new Class<?>[]{String.class};
            Object[] objArray = new Object[]{"ro.build.version.emui"};
            Class<?> SystemPropertiesClass = Class.forName("android.os.SystemProperties");
            Method get = SystemPropertiesClass.getDeclaredMethod("get", clsArray);
            String version = (String) get.invoke(SystemPropertiesClass, objArray);
            if (!TextUtils.isEmpty(version)) {
                Logger.i(TAG, "get EMUI version is:" + version);
                version = version.toLowerCase().replace("emotionui_", "");
                return AndroidUtil.compareVersion(version, "8.0") >= 0;
            }
        } catch (Throwable e) {
            Logger.e(TAG, " getEmuiVersion wrong error:" + e);
        }
        return false;
    }



    private static boolean setEMUIBadge(Context context, int number) {
        try {
            Logger.d(TAG,"【setEMUIBadge】number："+number);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.HONEYCOMB) {
                Bundle bundle = new Bundle();
                bundle.putString("package", context.getPackageName());
                bundle.putString("class", getLaunchIntentClassName(context));
                bundle.putInt("badgenumber", number);
                context.getContentResolver().call(Uri.parse("content://com.huawei.android.launcher.settings/badge/"), "change_badge", null, bundle);
                return true;
            }
        } catch (Exception e) {
            Logger.e(TAG, "e: " + e);
        }
        return false;
    }

    /**
     * Retrieve launcher activity name of the application from the context
     */
    private static String getLaunchActivityName(Context context) {
        try {
            PackageManager packageManager = context.getPackageManager();

            Intent intent = new Intent(Intent.ACTION_MAIN);
            intent.setPackage(context.getPackageName());
            intent.addCategory(Intent.CATEGORY_LAUNCHER);
            ResolveInfo info = packageManager.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY);
            if (info == null) {
                info = packageManager.resolveActivity(intent, 0);
            }

            return info != null ? info.activityInfo.name : null;
        } catch (Throwable e){
            return null;
        }
    }

    private static String getLaunchIntentClassName(Context context) {
        try {
            Intent intent = context.getPackageManager().getLaunchIntentForPackage(context.getPackageName());
            if (intent != null && intent.getComponent() != null) {
                return intent.getComponent().getClassName();
            }
        } catch (Throwable e){
        }
        return getLaunchActivityName(context);
    }


    private static Integer mVersion;

    private static boolean setMIUIBadge(Notification notification, int addNum) {
        try {
            if (mVersion == null) {
                try {
                    String versionStr = AndroidUtil.getSystemProperty("ro.miui.ui.version.name");
                    mVersion = Integer.valueOf(versionStr);
                } catch (Throwable throwable) {
                    mVersion = 7;
                }
            }
            if (notification == null) {
                return false;
            }
            if (mVersion >= 12) {
                notification.number = addNum;
            } else {
                Field field = notification.getClass().getDeclaredField("extraNotification");
                Object extraNotification = field.get(notification);
                Method method = extraNotification.getClass().getDeclaredMethod("setMessageCount", int.class);
                method.invoke(extraNotification, addNum);
                return true;
            }
        } catch (Exception e) {
        }
        return false;
    }

    /**
     * 重载兼容老版本对该接口调用
     * @param context
     * @param largeIcon
     * @return
     */
    public static NotificationIcon buildLargeIcon(Context context, String largeIcon) {
        return buildLargeIcon(context, largeIcon, DEFAULT_ICON_SIZE);
    }


    @TargetApi(Build.VERSION_CODES.HONEYCOMB)
    public static NotificationIcon buildLargeIcon(Context context, String largeIcon, int maxDownloadSize) {
        NotificationIcon notificationIcon = new NotificationIcon();
        Object o = loadBigIcon(context, largeIcon, maxDownloadSize);
        if (o == null){
            notificationIcon.setResultCode(ReportStateCode.RESULT_TYPE_SSP_SET_LARGE_ICON_FAILED);
            return notificationIcon;
        }
        if (Build.VERSION.SDK_INT >= 23 && o instanceof Icon) {
            notificationIcon.setIconType(NotificationIcon.ICON_TYPE_ICON);
            notificationIcon.setIcon(o);
        } else if (o instanceof Bitmap) {
            notificationIcon.setIconType(NotificationIcon.ICON_TYPE_BITMAP);
            notificationIcon.setBitmap((Bitmap) o);
        }else {
            notificationIcon.setResultCode(ReportStateCode.RESULT_TYPE_SSP_SET_LARGE_ICON_FAILED);
            return notificationIcon;
        }
        return notificationIcon;
    }

    /**
     * 重载兼容老版本对该接口调用
     * @param context
     * @param largeIcon
     * @return
     */
    public static Object loadBigIcon(Context context, String largeIcon){
        return loadBigIcon(context, largeIcon, DEFAULT_ICON_SIZE);
    }

    public static Object loadBigIcon(Context context, String largeIcon, int maxDownloadSize) {
        Object bigIcon = null;
        if (TextUtils.isEmpty(largeIcon)) {
            Logger.d(TAG, "large icon is empty");
            return null;
        }
//        String largeIconPath = "";
//        int largeResId = 0;
        Bitmap bitmap = null;
        try {
            if (!TextUtils.isEmpty(largeIcon)) {
                if (AndroidUtil.checkValidUrl(largeIcon)) {
                    String largeIconPath = NotificationHelper.downloadNotiPicPath(JPushConstants.mApplicationContext, largeIcon, maxDownloadSize);
                    if (!TextUtils.isEmpty(largeIconPath) && new File(largeIconPath).exists()) {
                        bitmap = BitmapFactory.decodeFile(largeIconPath);
                        Logger.d(TAG, "set large icon with path bitmap:" + largeIconPath);
                    }
                } else {
                    bitmap = ResourceHelper.getBitmapFromLocalResource(context,largeIcon);
                    Logger.d(TAG, "set large icon with res bitmap:" + largeIcon);
                }
            }
        } catch (Throwable throwable) {
            Logger.d(TAG, "load large icon failed:" + throwable.getMessage());
        }

        try {
            if (bitmap != null) {
                bigIcon = bitmap;
            }else if (Build.VERSION.SDK_INT >= 23) {
                Icon icon = ResourceHelper.getIconFromLocalResource(context,largeIcon);
                if (icon != null) {
                    bigIcon = icon;
                } else {
                    Logger.d(TAG, "not set large icon");
                }
            } else {
                Logger.d(TAG, "not set large icon by bitmap");
            }
        } catch (Throwable e) {
            Logger.w(TAG, "setLargeIcon failed:" + e.getMessage());
        }
        return bigIcon;
    }

    public static String loadPictureResource(Context context, String url, int maxDownloadSize) {
        if (AndroidUtil.checkValidImageUrl(url,false)) {
            Logger.i(TAG, "The url is a picture resources.");

            String fileName = AndroidUtil.toHash(url);
            if (TextUtils.isEmpty(fileName)) {
                fileName = UUID.randomUUID().toString();
            }
            fileName = fileName + AndroidUtil.getFileFormatFromUrl(url);
            String filePath = FileUtils.getDirectoryRichPush(context, "noti_res") + fileName;

            Logger.i(TAG, "picture notification resource path: " + filePath);
            if (new File(filePath).exists()) {
                Logger.d(TAG, "need not download again with same url:" + url);
                return filePath;
            }
            byte[] picBytes = HttpManager.httpGetIconBytes(context,url,"notify_img", 2, maxDownloadSize);
            if (null != picBytes) {
                if (FileUtils.createImgFile(filePath, picBytes)) {
                    return filePath;
                } else {
                    return "";
                }
            } else {
                return "";
            }
        } else {
            Logger.i(TAG, "The url is not a picture resources.");
            return "";
        }
    }

    @TargetApi(Build.VERSION_CODES.HONEYCOMB)
    public static NotificationIcon buildSmallIcon(Context context, String source, String targetPkgname, String smallIcon, String msgId,String deeplink) {
        NotificationIcon notificationIcon = new NotificationIcon();
        try {
            if (!TextUtils.isEmpty(smallIcon)) {
                if (AndroidUtil.checkValidUrl(smallIcon)) {
                    try {
                        String smallPath = NotificationHelper.downloadNotiPicPath(JPushConstants.mApplicationContext, smallIcon, DEFAULT_ICON_SIZE);
                        if (!TextUtils.isEmpty(smallPath)) {
                            try {
                                Bitmap bitmap = null;
                                if (FileUtils.isFileExist(smallPath)) {
                                    bitmap = BitmapFactory.decodeFile(smallPath);
                                }
                                if (bitmap != null) {
                                    Logger.d(TAG, "set small icon with path bitmap:" + bitmap);
                                    notificationIcon.setIconType(NotificationIcon.ICON_TYPE_BITMAP);
                                    notificationIcon.setBitmap(bitmap);
                                    return notificationIcon;
                                } else {
                                    Logger.d(TAG, "not set small icon by bitmap");
                                }
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                                    Icon icon = ResourceHelper.createIcon(smallPath);
                                    if (icon != null) {
                                        Logger.d(TAG, "set small icon success by path:" + smallPath);
                                        notificationIcon.setIconType(NotificationIcon.ICON_TYPE_ICON);
                                        notificationIcon.setIcon(icon);
                                        return notificationIcon;
                                    }
                                }
                            } catch (Throwable throwable) {
                                Logger.w(TAG, "resource not found with sdcard path",throwable);
                            }
                        }
                    } catch (Throwable e) {
                        Logger.w(TAG, smallIcon + " load small bitmap failed:", e);
                    }
                } else {
                    try {
                        int smallResId = ResourceHelper.getResIdFromDrawable(context, smallIcon);
                        //获取到本地资源
                        if (smallResId != 0) {
                            notificationIcon.setIconType(NotificationIcon.ICON_TYPE_RES_ID);
                            notificationIcon.setResourceID(smallResId);
                            Logger.d(TAG, "set small icon success by resId:" + smallResId + ",resName:" + smallIcon);
                            return notificationIcon;
                        }
                    } catch (Throwable e) {
                        Logger.w(TAG, smallIcon + " load small res id failed:", e);
                    }

                    try {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                            Bitmap bitmap = ResourceHelper.getBitmapFromLocalResource(context, smallIcon);
                            if (bitmap != null) {
                                Logger.d(TAG, "set small icon with local resource bitmap:" + bitmap);
                                notificationIcon.setIconType(NotificationIcon.ICON_TYPE_BITMAP);
                                notificationIcon.setBitmap(bitmap);
                                return notificationIcon;
                            } else {
                                Logger.d(TAG, "not set small icon by bitmap local");
                            }
                        }
                    } catch (Throwable e) {
                        Logger.w(TAG, smallIcon + " load small Bitmap res id failed:", e);
                    }
                }
            }else{
                Logger.d(TAG, "[buildSmallIcon] smallIcon is empty");
            }
        } catch (Throwable throwable) {
            Logger.d(TAG, "load small icon failed:" + throwable.getMessage());
        }

        //未获取到本地资源
        //检测是否为其它应用，如果为其它应用则尝试获取目标应用icon并转换为bitmap进行设置。获取不到则该通知不展示
        if (!TextUtils.isEmpty(targetPkgname) && !targetPkgname.equals(context.getPackageName())) {
            try {
                if (!AndroidUtil.isAppInstalled(context, targetPkgname,deeplink)) {
                    Logger.w(TAG, "targetApp ：" + targetPkgname + " is not install,will give up notify the msg");
                    notificationIcon.setResultCode(ReportStateCode.RESULT_TYPE_APP_UNINSTALL_NOT_FOUND_SAMALLICON);
                    return  notificationIcon;
                }
                Bitmap targetAppBitmap = getTargetAppBitmap(context, targetPkgname);
                if (targetAppBitmap == null) {
                    Logger.w(TAG, "not found targetApp small icon bitmap,will give up notify the msg");
                    notificationIcon.setResultCode(ReportStateCode.RESULT_TYPE_SSP_SET_SMALL_ICON_FAILED);
                    return notificationIcon;
                }
                notificationIcon.setIconType(NotificationIcon.ICON_TYPE_BITMAP);
                notificationIcon.setBitmap(targetAppBitmap);
                Logger.d(TAG, "set small icon success by targetAppBitmap");
                return notificationIcon;
            } catch (Throwable throwable) {
                Logger.w(TAG, "set small icon by targetApp icon bitmap failed:" + throwable.getMessage());
                notificationIcon.setResultCode(ReportStateCode.RESULT_TYPE_SSP_SET_SMALL_ICON_FAILED);
                return notificationIcon;
            }
        }

        //获取本应用icon
        int smallResId = ResourceHelper.getIconResId(context);
        if (smallResId != 0) {
            notificationIcon.setIconType(NotificationIcon.ICON_TYPE_RES_ID);
            notificationIcon.setResourceID(smallResId);
            Logger.d(TAG, "set small icon success by mine icon resId:" + smallResId);
            return notificationIcon;
        }
        notificationIcon.setResultCode(ReportStateCode.RESULT_TYPE_SSP_SET_SMALL_ICON_FAILED);
        return notificationIcon;
    }

    /**
     * 获取图标 bitmap
     *
     * @param context
     */
    public static synchronized Bitmap getTargetAppBitmap(Context context, String pkgname) {
        try {
            PackageManager packageManager = null;
            ApplicationInfo applicationInfo = null;
            packageManager = context.getApplicationContext()
                    .getPackageManager();
            applicationInfo = packageManager.getApplicationInfo(
                    pkgname, 0);
            Drawable d = packageManager.getApplicationIcon(applicationInfo);
            if(d != null) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && d instanceof AdaptiveIconDrawable) {
                    //应用适配了API 26的自适配图标adaptive-icon，使用下面的方法读取icon，
                    // 读取到应用的默认的ICON图标是个adaptive-icon 类型，直接强转BitmapDrawable 会出错 add by llx 2020.11.12
                    Bitmap bitmap = Bitmap.createBitmap(d.getIntrinsicWidth(), d.getIntrinsicHeight(), Bitmap.Config.ARGB_8888);
                    Canvas canvas = new Canvas(bitmap);
                    d.setBounds(0, 0, canvas.getWidth(), canvas.getHeight());
                    d.draw(canvas);
                    Logger.d(TAG, "adaptive-icon to bitmap");
                    return bitmap;
                } else {
                    return ((BitmapDrawable) d).getBitmap();
                }
            }
        } catch (Throwable throwable) {
            Logger.w(TAG, "getTargetAppBitmap failed:" + throwable.getMessage());
        }
        return null;

    }

    private static String downloadNotiPicPath(Context context, String originPath, int maxDownloadSize) {
        if (!TextUtils.isEmpty(originPath) && (originPath.startsWith(JPushGobal.HTTP_PRE) || originPath.startsWith(JPushGobal.HTTPS_PRE))) {
//            if (!AndroidUtil.isSdcardExist()) {
//                Logger.ww(TAG, "SDCard is not mounted,need not download pic");
//            } else {
                String createFilePath = loadPictureResource(context, originPath, maxDownloadSize);
                if (!TextUtils.isEmpty(createFilePath)) {
                    return createFilePath;
                } else {
                    Logger.ww(TAG, "Get network picture failed.");
                }
//            }
        }
        return null;
    }

    private static PushNotificationBuilder getOldCustomNotification(Context context, NotificationMessage notificationMessage) {
        try {
            Class<?> aClass = Class.forName("cn.jpush.android.support.JPushSupport");
            Method getNotification = aClass.getDeclaredMethod("getNotificationBuilder", Context.class, NotificationMessage.class);
            return (PushNotificationBuilder) getNotification.invoke(aClass, context, notificationMessage);
        } catch (Throwable e) {
//            e.printStackTrace();
        }
        return null;
    }

    private static int getNotifiFlag(int code) {
        int icon_id = Notification.FLAG_SHOW_LIGHTS;
        switch (code) {
            case 0:
                icon_id = Notification.FLAG_SHOW_LIGHTS;
                break;
            case 1:
                icon_id = Notification.FLAG_AUTO_CANCEL;
                break;
            case 2:
                icon_id = Notification.FLAG_NO_CLEAR;
                break;
        }
        return icon_id;
    }

    private static Notification buildDefaultNotification(Context context, PushEntity pushEntity, NotificationIcon smallIcon,NotificationIcon largetIcon) {
        ChannelHelper.ChannelInfo channelInfo = new ChannelHelper.ChannelInfo(pushEntity.notificationChannelId, "",
                pushEntity.notificationPriority, pushEntity.notificationAlertType, pushEntity.sound, pushEntity.notificationImportance);
        ChannelHelper.fixChannel(context, channelInfo);

        Notification notification = null;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.HONEYCOMB) {
            Notification.Builder notificationBuilder = new Notification.Builder(context);
            notificationBuilder.setContentTitle(pushEntity.notificationTitle)
                    .setContentText(pushEntity.notificationContent)
                    .setTicker(pushEntity.notificationContent);

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                if (!TextUtils.isEmpty(pushEntity.notificationBgColor)) {
                    int colorValue = Color.parseColor(pushEntity.notificationBgColor);
                    notificationBuilder.setColor(colorValue);
                }
            }

            setNotifyIcons(JPushConstants.mApplicationContext, notificationBuilder, smallIcon,largetIcon);
            //兼容target设置为21以后，通知不显示时间
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.JELLY_BEAN_MR1) {
                notificationBuilder.setShowWhen(true);
            }

            modifyNotification(context,notificationBuilder, channelInfo);
            if (!checkNotificationChannel(context,channelInfo.channelId)){
                JPushReportHelper.reportMsgResult(pushEntity.messageId,ReportStateCode.RESULT_TYPE_NOTI_CHANNEL_OFF,context);
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.JELLY_BEAN) {
                if (pushEntity.notificationStyle == PushEntity.NOTI_STYLE_BIG_TEXT && !TextUtils.isEmpty(pushEntity.notificationBigText)) {
                    Notification.BigTextStyle bigTextStyle = null;
                    bigTextStyle = new Notification.BigTextStyle();
                    bigTextStyle.bigText(pushEntity.notificationBigText);
                    notificationBuilder.setStyle(bigTextStyle);
                }

                if (pushEntity.notificationStyle == PushEntity.NOTI_STYLE_INBOX && !TextUtils.isEmpty(pushEntity.notificationInbox)) {
                    //inbox
                    Notification.InboxStyle inboxStyle = new Notification.InboxStyle();
                    try {
                        TreeMap<String, String> treeMap = new TreeMap<>();
                        JSONObject json = new JSONObject(pushEntity.notificationInbox);
                        Iterator<String> it = json.keys();

                        while (it.hasNext()) {
                            String key = it.next();
                            String value = json.optString(key);
                            treeMap.put(key, value);
                        }

                        for (String value : treeMap.values()) {
                            inboxStyle.addLine(value);
                        }
                        inboxStyle.setSummaryText(" + " + json.length() + " new messages");
                    } catch (Throwable e) {
                        Logger.ee(TAG, "Set inbox style error: " + e.getMessage());
                    }
                    notificationBuilder.setStyle(inboxStyle);
                }

                if (pushEntity.notificationStyle == PushEntity.NOTI_STYLE_BIG_PICTURE && !TextUtils.isEmpty(pushEntity.notificationBigPicPath)) {
                    Logger.i(TAG, "Set notification BPS with picture path:" + pushEntity.notificationBigPicPath);
                    try {
                        Notification.BigPictureStyle bigPictureStyle = new Notification.BigPictureStyle();
                        Bitmap bm = BitmapFactory.decodeFile(pushEntity.notificationBigPicPath);
                        bigPictureStyle.bigPicture(bm);
                        notificationBuilder.setStyle(bigPictureStyle);
                    } catch (OutOfMemoryError err) {
                        Logger.ww(TAG, "Create bitmap failed caused by OutOfMemoryError.error:" + err);
                    } catch (Throwable e) {
                        Logger.ww(TAG, "Create big picture style failed. error:" + e);
                    }
                }

                if (!TextUtils.isEmpty(pushEntity.notificationCategory)) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                        notificationBuilder.setCategory(pushEntity.notificationCategory);
                    }
                }
            }

            JSONArray customButtons = pushEntity.customButtons;
            addCustomButtons(context, customButtons, notificationBuilder,pushEntity.messageId , pushEntity.platform);


            notification = getNotification(notificationBuilder);
        } else {
            notification = new Notification(ResourceHelper.getIconResId(context), pushEntity.notificationContent, System.currentTimeMillis());
            modifyNotification(notification, channelInfo);
            if (null == pushEntity.notificationTitle) {
                pushEntity.notificationTitle = context.getApplicationInfo().name;
            }
            NotificationHelper.methodInvokeNoti(notification, context, pushEntity.notificationTitle, pushEntity.notificationContent, null);
        }
        return notification;
    }

    public static void addCustomButtons(Context context, JSONArray customButtons, Notification.Builder notificationBuilder, String messageId, byte platform) {
        Logger.d(TAG, "addCustomButtons: customButtons = " + (customButtons != null ? customButtons.toString() : "null"));
        if (null != customButtons && customButtons.length() > 0){
            for (int i = 0; i < customButtons.length(); i++) {
                JSONObject customButton = customButtons.optJSONObject(i);
                PushEntity.CustomButton fromJSON = PushEntity.CustomButton.fromJSON(customButton);
                if (null == fromJSON){
                    Logger.w(TAG, "CustomButton parse failed, fromJSON is null, customButton: " + (customButton != null ? customButton.toString() : "null"));
                    continue;
                }
                if (TextUtils.isEmpty(fromJSON.name)) {
                    Logger.w(TAG, "CustomButton name is Empty");
                    continue;
                }
                fromJSON.msgId = messageId;
                fromJSON.platform = platform;

                Intent openIntent = getNotifyActivityIntentCustomButton(context, JPushActionConstants.Notification.ACTION_NOTIFICATION_OPENED_CUSTOM_BUTTON, fromJSON.toJSON());
                PendingIntent pendingIntent = getNotificationPendingIntent(context, openIntent);


                notificationBuilder.addAction(ResourceHelper.getIconResId(context), fromJSON.name, pendingIntent);
            }
        }
    }

    private static PendingIntent getNotificationPendingIntent(Context context, Intent openIntent) {
        ActivityOptions activityOptions = getActivityOptions();
        return PendingIntent.getActivity(context, UniqueIntGenerator.getNextIncrement(), openIntent, PendingIntent.FLAG_ONE_SHOT|PendingIntent.FLAG_IMMUTABLE, activityOptions == null ? null : activityOptions.toBundle());
    }

    @TargetApi(Build.VERSION_CODES.HONEYCOMB)
    private static boolean setNotifyIcons(Context context, Notification.Builder builder,NotificationIcon smallIcon,NotificationIcon largeIcon) {
        boolean smallIconSuccess = false;
        int iconType = smallIcon.getIconType();
        if (iconType == NotificationIcon.ICON_TYPE_ICON && Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            builder.setSmallIcon((Icon) smallIcon.getIcon());
            smallIconSuccess = true;
        }
        if (!smallIconSuccess && iconType == NotificationIcon.ICON_TYPE_BITMAP) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                builder.setSmallIcon(Icon.createWithBitmap(smallIcon.getBitmap()));
                smallIconSuccess = true;
            }
        }
        if (!smallIconSuccess && iconType == NotificationIcon.ICON_TYPE_RES_ID) {
            boolean resFound = false;
            try {
                context.getResources().getDrawable(smallIcon.getResourceID());
                resFound = true;
            } catch (Throwable e) {
                Logger.w(TAG, "resource not found with local app");
            }
            if (resFound) {    //找到资源则直接设置
                Logger.d(TAG, "set small icon by local resId:" + smallIcon.getResourceID());
                builder.setSmallIcon((Integer) smallIcon.getResourceID());
                smallIconSuccess = true;
            }
        }
        if (!smallIconSuccess) {
            return false;
        }
        // large icon
        iconType = largeIcon.getIconType();
        if (iconType == NotificationIcon.ICON_TYPE_ICON) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                builder.setLargeIcon((Icon) largeIcon.getIcon());
            }
        } else if (iconType == NotificationIcon.ICON_TYPE_BITMAP) {
            builder.setLargeIcon(largeIcon.getBitmap());
        } else {
            Logger.d(TAG, "not set large icon");
        }
        return true;
    }

    //api 11以上用builder获取通知，又分两种情况，11~16和16以上，分别用不同方法。
    private static Notification getNotification(Notification.Builder builder) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.JELLY_BEAN) {
                return builder.build();
            } else {
                return builder.getNotification();
            }
        } catch (Throwable e) {
            Logger.ww(TAG, "Build notification error:" + e.getMessage());
        }
        return null;
    }

    public static void notificationQueueOffer(Context context, int notifiId) {
        if (!QueueHelper.queueContains(notifiId)) {
            QueueHelper.queueOffer(notifiId);
        }
        int maxNumb = PushConfig.getNotificationMaxNum(context);
        Logger.d(TAG, "queueSize:" + QueueHelper.queueSize() + ", max num:" + maxNumb);
        if (QueueHelper.queueSize() > maxNumb) {
            int idCancel = QueueHelper.queuePoll();
            if (0 != idCancel) {
                cancelNotification(context, idCancel);
            }
        }
    }

    public static void decreaseNotificationQueue(Context context, int numToDes) {
        Integer notifId;

        if (numToDes <= 0) {

        } else {
            for (int i = 0; i < numToDes; i++) {
                if ((notifId = QueueHelper.queuePoll()) != 0) {
                    cancelNotification(context, notifId);
                }
            }
        }
    }

    public static void cancelNotification(Context context, PushEntity entity) {
        if (entity != null) {
            int nofiticationID = getNotificationID(entity);
            cancelNotification(context, nofiticationID);
        }
    }

    public static void cancelAllNotifications(Context context) {
        Integer notifId;
        while ((notifId = QueueHelper.queuePoll()) != 0) {
            cancelNotification(context, notifId);
        }
    }

    public static void cancelNotification(Context context, int notifiId) {
        try {
            Logger.d(TAG, "action:cleanNotification - notificationId:" + notifiId);
            NotificationManager nm = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
            nm.cancel(notifiId);
        } catch (Throwable throwable) {
            Logger.w(TAG, "cancelNotification failed:" + throwable.getMessage());
        }
    }

    private static void handleRich(Context context, PushEntity pushEntity) {
        String webPageContent = "";
        String msgId = pushEntity.messageId;
        boolean resourceGetSucceed = false;
        String showUrl = pushEntity.showUrl;
        if (!TextUtils.isEmpty(showUrl)) {
            String httpResponse = HttpManager.httpSimpleGet(context,showUrl, "rich", PushEntity.RESOURCE_RETRY_TIMES, PushEntity.RESOURCE_RETRY_INTERVAL);
            if (!TextUtils.isEmpty(httpResponse)) {
                resourceGetSucceed = true;
                webPageContent = httpResponse;
            } else {
                resourceGetSucceed = false;
            }
        } else {
            Logger.w(TAG, "Show url is Empty! Give up to download!");
        }
        String webPagePath = "";
        String webPagePathPrefix = FileUtils.getDirectoryRichPush(context, msgId);
        if (resourceGetSucceed) {
            webPagePath = webPagePathPrefix + msgId + ".html";
        } else {
            Logger.w(TAG, "NOTE: failed to download html page. Give up this.");
            JPushReportHelper.reportMsgResult(msgId, ReportStateCode.RESULT_TYPE_RESOURCE_REQUIRED_PRELOAD_FAILED, context);
            //report failed download info ,since 1.2.4
            JPushReportHelper.reportMsgActionResult(msgId, ReportStateCode.RESULT_TYPE_HTML_LOAD_FAIL, null, context);
            return;
        }

        String urlPrefix = showUrl.substring(0, showUrl.lastIndexOf("/") + 1);
        //如果没有资源需要下载(服务端json串出错)
        if (!pushEntity.showResourceList.isEmpty()) {
            boolean loadResourceTotalSucceed = RichHelper.loadHtmlImageResources(pushEntity.showResourceList, context, urlPrefix, msgId, true);
            if (!loadResourceTotalSucceed) {
                //缓存富媒体失败，上报该情况，并使用url加载。
                Logger.d(TAG, "Loads rich push resources failed, webView will open url!");
                JPushReportHelper.reportMsgResult(msgId, ReportStateCode.RESULT_TYPE_RESOURCE_REQUIRED_PRELOAD_FAILED, context);
                NotificationHelper.showNotification(context, pushEntity);
                return;
            } else {
                //缓存富文本成功。
                Logger.d(TAG, "Loads rich push resources succeed, webView will open cache!");
            }
            //用本地png地址替换html中外网的png地址。
            webPageContent = webPageContent.replaceAll("img src=\"" + urlPrefix, "img src=\"" + webPagePathPrefix);

            //为富媒体创建本地缓存。
            if (FileUtils.createHtmlFile(webPagePath, webPageContent)) {
                pushEntity._webPagePath = "file://" + webPagePath;
                JPushReportHelper.reportMsgResult(msgId, ReportStateCode.RESULT_TYPE_JSON_LOAD_SUC, context);
                NotificationHelper.showNotification(context, pushEntity);
            } else {
                JPushReportHelper.reportMsgResult(msgId, ReportStateCode.RESULT_TYPE_RESOURCE_REQUIRED_PRELOAD_FAILED, context);
            }
        } else {
            pushEntity._webPagePath = pushEntity.showUrl;
            NotificationHelper.showNotification(context, pushEntity);
        }
    }

    public static boolean checkData(Context context,Intent intent){
        String msgID="";
        try {
            String string = intent.getStringExtra(JPushActionConstants.Notification.KEY.MSG_DATA);
            //当获取字段为空，表示来自厂商。直接校验通过
            if(TextUtils.isEmpty(string)){
                return true;
            }
            Logger.d(TAG, "handleOriginalMessage string=" + string);
            JSONObject json = new JSONObject(string);
            Logger.d(TAG, "handleOriginalMessage json=" + json);
             msgID=json.optString("messageId");
            Logger.d(TAG, "handleOriginalMessage msgID=" + msgID);
            String originalMessage=json.optString("originalMessage");
            Logger.d(TAG, "handleOriginalMessage originalMessage=" + originalMessage);
            JSONObject jsonObject = new JSONObject(originalMessage);
            Logger.d(TAG, "handleOriginalMessage jsonObject=" + jsonObject);
            int type = jsonObject.optInt(PushEntity.KEY_NOTIFICATION_TYPE);
            if (1 == type) {
                Logger.d(TAG, "handleOriginalMessage local notification return true");
                return true;
            }
            String ssl = jsonObject.optString("n_ssl");
            Logger.d(TAG,"handleOriginalMessage server ssl=" + ssl);
            String s = Secure.toSHA256( JCoreHelper.getUid(context) + msgID);
            if (!TextUtils.isEmpty(s)){
                s=s.toLowerCase().replace(":","");
            }
            Logger.d(TAG, "handleOriginalMessage local ssl=" + s);
            if(TextUtils.equals(s,ssl)){
                Logger.d(TAG,"handleOriginalMessage check success");
                return true;
            }
        }catch (Throwable throwable){

        }
        Logger.d(TAG, "handleOriginalMessage check fail drop it");
        JPushReportHelper.reportMsgResult(msgID, ReportStateCode.RESULT_TYPE_CLICK_ILLEGAL_JUMP, context);
        return false;
    }
    /**
     * 通过intent获取PushEntity实例
     *
     * @param context
     * @param intent
     * @return
     */
    public static PushEntity parsePushEntityFromIntent(Context context, Intent intent) {
        String string = intent.getStringExtra(JPushActionConstants.Notification.KEY.MSG_DATA);
        if(TextUtils.isEmpty(string)){
            return null;
        }
        return PushEntity.parseJSONString(string);
    }

    public static PushEntity.CustomButton parseCustomButtonFromIntent(Context context, Intent intent) {
        String string = intent.getStringExtra(JPushActionConstants.Notification.KEY.MSG_CUSTOM_BUTTON);
        Logger.d(TAG, "parseCustomButtonFromIntent: " + string);
        return PushEntity.CustomButton.fromJSON(string);
    }

    /**
     * @param context
     * @param intent
     * @return
     */
    public static NotificationMessage parseMessageFromIntent(Context context, Intent intent) {
        PushEntity pushEntity = parsePushEntityFromIntent(context, intent);
        NotificationMessage notificationMessage = new NotificationMessage();
        if(null != pushEntity) notificationMessage = pushEntity.toNotificationMessage();
        if (TextUtils.isEmpty(notificationMessage.appkey)) {
            notificationMessage.appkey = JCoreHelper.getAppKey(context);
        }
        return notificationMessage;
    }

    public static void sendToUserReceiver(Context context, String action, PushEntity pushEntity, Intent lastIntent) {
        sendToUserReceiver(context,action,pushEntity,lastIntent,null);
    }
    /**
     * 转发到receiver
     *
     * @param context
     * @param action
     * @param pushEntity
     * @param lastIntent
     */
    public static void sendToUserReceiver(Context context, String action, PushEntity pushEntity, Intent lastIntent,String clickAction) {
        try {
            String messageReceiverClass = JPushConstants.getMessageReceiverClass(context);
            Intent intent = new Intent(context, Class.forName(messageReceiverClass));
            //兼容multiaction
            if (lastIntent != null) {
                Bundle data = lastIntent.getExtras();
                if(null != data) {
//                    String actionExtra = data.getString(JPushInterface.EXTRA_NOTIFICATION_ACTION_EXTRA);
//                    if (!TextUtils.isEmpty(actionExtra)) {
//                        intent.putExtra(JPushInterface.EXTRA_NOTIFICATION_ACTION_EXTRA, actionExtra);
//                    }
                    intent.putExtras(data);
                }
            }
            intent.setAction(action);
            //multiaction不存在pushEntity
            if(pushEntity!=null){
                if(!TextUtils.isEmpty(clickAction)){
                    pushEntity.setClickAction(clickAction);
                }
                intent.putExtra(JPushActionConstants.Notification.KEY.MSG_DATA, pushEntity.toJSONString());
                Logger.d(TAG, "send broadcast pushEntry: " + pushEntity.toJSONString());
            }
            JPushMessageReceiver pushMessageReceiver = JPushConstants.getPushMessageReceiver(context);
            if(pushMessageReceiver !=null){
                if(action.equals(JPushInterface.ACTION_NOTIFICATION_CLICK_ACTION_PROXY)){
                    intent.setAction(JPushInterface.ACTION_NOTIFICATION_CLICK_ACTION);
                    pushMessageReceiver.onMultiActionClicked(context,intent);
                }else{
                    NotificationMessage notificationMessage = new NotificationMessage();
                    if(null != pushEntity)
                        notificationMessage = pushEntity.toNotificationMessage();

                    if(TextUtils.isEmpty(notificationMessage.appkey)){
                        notificationMessage.appkey = JCoreHelper.getAppKey(context);
                    }
                    if (action.equals(JPushActionConstants.Notification.ACTION_NOTIFICATION_OPENED_CUSTOM_BUTTON)) {
                        // 从Intent中获取自定义按钮数据
                        PushEntity.CustomButton customButton = NotificationHelper.parseCustomButtonFromIntent(context, intent);
                        if (customButton != null) {
                            // 使用构造方法创建NotificationCustomButton
                            NotificationCustomButton notificationCustomButton = new NotificationCustomButton(customButton.msgId, customButton.platform, customButton.name, customButton.actionType, customButton.action, customButton.data);
                            pushMessageReceiver.onNotifyButtonClick(context, notificationCustomButton);
                        } else {
                            Logger.e(TAG, "CustomButton is null");
                        }
                    } else if (action.equals(JPushActionConstants.Notification.ACTION_NOTIFICATION_ARRIVED)) {
                        pushMessageReceiver.onNotifyMessageArrived(context, notificationMessage);
                    } else if (action.equals(JPushActionConstants.Notification.ACTION_NOTIFICATION_DISMISS)) {
                        pushMessageReceiver.onNotifyMessageDismiss(context, notificationMessage);
                    } else if (action.equals(JPushActionConstants.Notification.ACTION_NOTIFICATION_OPENED)) {
                        pushMessageReceiver.onNotifyMessageOpened(context, notificationMessage);
                    } else if (action.equals(JPushActionConstants.Notification.ACTION_NOTIFICATION_UN_SHOW)) {
                        pushMessageReceiver.onNotifyMessageUnShow(context, notificationMessage);
                    } else if (action.equals(JPushActionConstants.NotifyInApp.Action.ACTION_IN_APP_MSG_SHOW)) {
                        pushMessageReceiver.onInAppMessageShow(context, notificationMessage);
                    } else if (action.equals(JPushActionConstants.NotifyInApp.Action.ACTION_IN_APP_MSG_CLICK)) {
                        pushMessageReceiver.onInAppMessageClick(context, notificationMessage);
                    } else {
                        JMessageReceiverHelper.selectSendMethod(context,intent);

//                        context.sendBroadcast(intent, context.getPackageName() + JPushInterface.PUSH_MESSAGE_PERMISSION_POSTFIX);
//                        context.startService(intent);
                    }
                }
            } else {
                Logger.d(TAG, "send intent: " + intent);
                JMessageReceiverHelper.selectSendMethod(context,intent);
//                context.sendBroadcast(intent, context.getPackageName() + JPushInterface.PUSH_MESSAGE_PERMISSION_POSTFIX);
//                context.startService(intent);
            }

            if(action.equals(JPushActionConstants.Notification.ACTION_NOTIFICATION_DISMISS)){
                JAnalytics.sendClearNotificationMessage(context,pushEntity);
            }
        } catch (Throwable throwable) {
            Logger.w(TAG, "sendToUserReceiver failed:" + throwable.getMessage());
        }
    }

    /**
     * 点击和cancle通知的intent
     *
     * @param context
     * @param action
     * @param pushEntity
     * @return
     */
    private static Intent getNotifyActivityIntent(Context context, String action, PushEntity pushEntity) {
        Intent intent = new Intent(action);
        intent.setClass(context, JNotifyActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS);
        if (pushEntity != null){
            intent.putExtra(JPushActionConstants.Notification.KEY.MSG_DATA, pushEntity.toJSONString());
        }
        return intent;
    }

    private static Intent getNotifyActivityIntentCustomButton(Context context, String action,JSONObject customButton) {
        Intent intent = new Intent(action);
        intent.setClass(context, JNotifyActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS);
        if (null != customButton){
            intent.putExtra(JPushActionConstants.Notification.KEY.MSG_CUSTOM_BUTTON, customButton.toString());
        } else {
            Logger.ee(TAG, "CustomButton parse failed, customButton is null, action: " + action);
        }

        return intent;
    }

    /**
     * @return
     */
    public static Intent getPushActivityIntent(Context context, String action, PushEntity pushEntity) {
        Intent intent = new Intent(action);
        intent.setClass(context, PushActivity.class);
        if (pushEntity != null){
            intent.putExtra(JPushActionConstants.Notification.KEY.MSG_DATA, pushEntity.toJSONString());
        }
        //避免在通过home键退到后台，然后在退出不打开应用的富媒体推送时，进入到应用
        if (!AndroidUtil.isAppOnForeground(context) && Build.VERSION.SDK_INT >= Build.VERSION_CODES.HONEYCOMB) {
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK);
        }
        return intent;
    }

    /**
     * @return
     */
    public static Intent getPopActivityIntent(Context context, String action, PushEntity pushEntity) {
        Intent intent = new Intent(action);
        intent.setClass(context, PopWinActivity.class);
        if (pushEntity != null){
            intent.putExtra(JPushActionConstants.Notification.KEY.MSG_DATA, pushEntity.toJSONString());
        }
        return intent;
    }

    /**
     *
     * @param context
     * @param cmd  100001 收到ssp消息 100002 进行了跳转 100003 应用未安装
     * @param code 0 成功 1失败
     * @param msg 跳转时的url
     */
    public static void sendSSPCmdMsgToUser(Context context, int cmd, int code, String msg) {
        if(BuildConfig.IS_FOR_SSP_DEMO){
            sendCmdMsgToUser(context,cmd,code,msg,null);
        }
    }

    public static void sendCmdMsgToUser(Context context, int cmd, int code, String msg) {
        sendCmdMsgToUser(context,cmd,code,msg,null);
    }

    public static void sendCmdMsgToUser(Context context, int cmd, int code, String msg,Bundle bundle) {
        try {
            String messageServiceClass = JPushConstants.getMessageReceiverClass(context);
            if (!TextUtils.isEmpty(messageServiceClass)) {
                boolean needSendToUser = true;
                try {
                    if (cmd == -1 || cmd == 1) {
                        Class<?> baseClass = JPushMessageReceiver.class;
                        Class<?> derivedClass = Class.forName(messageServiceClass);
                        String methodName = "onConnected";
                        Class<?>[] parameterTypes = {Context.class, boolean.class};
                        needSendToUser = isMethodImplemented(baseClass, derivedClass, methodName, parameterTypes);
                        Logger.d(TAG, "method isImplemented: " + needSendToUser);
                    }
                }catch (Throwable throwable){

                }
                if (needSendToUser) {
                    Intent intent = new Intent();
                    intent.setClassName(context, messageServiceClass);
                    intent.setAction(AndroidUtil.getPkgAction(context, JPushActionConstants.MessageReceiver.CMD_MESSAGE));
                    intent.putExtra(JPushActionConstants.MessageReceiver.KEY.CMD, cmd);
                    intent.putExtra(JPushActionConstants.MessageReceiver.KEY.CODE, code);
                    intent.putExtra(JPushActionConstants.MessageReceiver.KEY.MESSAGE, msg);
                    if (bundle != null) {
                        intent.putExtras(bundle);
                    }
                    if (JPushConstants.getPushMessageReceiver(context) != null) {
                        JMessageReceiverHelper.callCmdMessage(JPushConstants.getPushMessageReceiver(context), context, intent);
                    } else {
                        JMessageReceiverHelper.selectSendMethod(context, intent);
//                    context.sendBroadcast(intent, context.getPackageName() + JPushInterface.PUSH_MESSAGE_PERMISSION_POSTFIX);
//                    context.startService(intent);
                    }
                }
            }
        } catch (Throwable throwable) {
            Logger.w(TAG, "sendCmdMsgToUser failed:" + throwable.getMessage());
        }

    }

    public static boolean isMethodImplemented(Class<?> baseClass, Class<?> derivedClass, String methodName, Class<?>... parameterTypes) {
        try {
            Method baseMethod = baseClass.getDeclaredMethod(methodName, parameterTypes);
            Method derivedMethod = derivedClass.getDeclaredMethod(methodName, parameterTypes);
            return !derivedMethod.getDeclaringClass().equals(baseMethod.getDeclaringClass());
        } catch (NoSuchMethodException e) {
            return false;
        } catch (Throwable throwable) {
            return true;
        }
    }

    static class NotifyAction extends JRunnable {
        private Context context;
        private PushEntity pushEntity;

        public NotifyAction(Context context, PushEntity pushEntity) {
            this.context = context;
            this.pushEntity = pushEntity;
            this.mName = "NotificationHelper#NotifyAction";
        }
        public static void handleNotification(Context context, PushEntity pushEntity){
            handleBigPicStyle(context, pushEntity);
            //非富媒体通知或者url富媒体通知直接弹出通知，其它富媒体需sd卡权限才能弹出
            if (pushEntity.richType == PushEntity.RICH_TYPE_NONE || pushEntity.richType == PushEntity.RICH_TYPE_URL) {
                JPushReportHelper.reportMsgResult(pushEntity.messageId, ReportStateCode.RESULT_TYPE_JSON_LOAD_SUC, context);
                showNotification(context, pushEntity);
            } else {
                handleRich(context, pushEntity);
            }
        }

        @Override
        public void JRun() {
            try {
                long beginTime = DateUtils.getTime(pushEntity.showBeginTime);
                long endTime= DateUtils.getTime(pushEntity.showEndTime);
                if ((beginTime > 0) && (beginTime == endTime)) {
                    Logger.ww(TAG, "the beginTime == endTime,not deal this notification");
                    JPushReportHelper.reportMsgResult(pushEntity.messageId, ReportStateCode.RESULT_TYPE_PUSH_ERROR_BEGIN_TIME_EQUALS_END_TIME, context);
                    return;
                }
                long now = System.currentTimeMillis();
                if (endTime > 0){
                    if (endTime < beginTime){   //结束时间小于开始时间，排除掉
                        Logger.e(TAG, "illegal argument, endTime earlier than beginTime");
                        JPushReportHelper.reportMsgResult(pushEntity.messageId, ReportStateCode.RESULT_TYPE_PUSH_ERROR_END_TIME_EARLIER_THAN_BEGIN_TIME, context);
                        return;
                    }
                    if (endTime < now){        //已过期的，排除掉
                        Logger.w(TAG, pushEntity.messageId+" already end");
                        JPushReportHelper.reportMsgResult(pushEntity.messageId, ReportStateCode.RESULT_TYPE_MSG_ALREADY_END, context);
                        return;
                    }
                }

                if (beginTime < now){
                    handleNotification(context, pushEntity);
                    if (endTime > 0){   //存在延时任务，endTime自动取消
                        NotificationScheduler.Item item = new NotificationScheduler.Item(endTime, getNotificationID(pushEntity));
                        NotificationScheduler.getInstance().update(context, item);
                    }
                } else {//若SSP设置定时展示，则以SSP定时展示时间为准，即使之前展示in app需要延时，仍使用定时时间延时处理。
                    NotificationScheduler.Item item = new NotificationScheduler.Item(beginTime, pushEntity, false);
                    NotificationScheduler.getInstance().update(context, item);
                    JPushReportHelper.reportMsgResult(pushEntity.messageId, ReportStateCode.RESULT_TYPE_MSG_DELAY_SHOW, context);
                }

            } catch (Throwable throwable) {
                Logger.w(TAG, "run NotifyAction failed:" + throwable.getMessage());
                JPushReportHelper.reportMsgResult(pushEntity.messageId, ReportStateCode.RESULT_TYPE_PUSH_ERROR_NOTIFY_ACTION_EXCEPTION, context);
            }

        }
    }



    private static void handleBigPicStyle(Context context, PushEntity entity) {
        String bigPicPath = entity.notificationBigPicPath;
        entity.notificationBigPicPath = "";
        if ((entity.notificationStyle == PushEntity.NOTI_STYLE_BIG_PICTURE) && !TextUtils.isEmpty(bigPicPath)) {
            if (bigPicPath.startsWith(JPushGobal.HTTP_PRE) || bigPicPath.startsWith(JPushGobal.HTTPS_PRE)) {
                String createFilePath = loadBigPictureResource(context, bigPicPath, entity.messageId);
                if (!TextUtils.isEmpty(createFilePath)) {
                    entity.notificationBigPicPath = createFilePath;
                } else {
                    Logger.ww(TAG, "Get network picture failed, show basic notification only.");
                }
            } else {
                // 用户传入指定的本地图片路径。bigPicPath： 38280710836994204/38280710836994204.png
                String developerPicPath = FileUtils.getDirectoryBigPicPath(context, bigPicPath);
                if (!TextUtils.isEmpty(developerPicPath)) {
                    entity.notificationBigPicPath = developerPicPath;
                } else {
                    Logger.ww(TAG, "Get developer picture failed, show basic notification only.");
                }
            }
        }
    }

    private static String loadBigPictureResource(Context context, String url, String msgId) {
        if (AndroidUtil.checkValidImageUrl(url,false)) {
            Logger.i(TAG, "The url is a picture resources.");

            String fileName = msgId + AndroidUtil.getFileFormatFromUrl(url);
            String filePath = FileUtils.getDirectoryRichPush(context, msgId) + fileName;
            Logger.i(TAG, "Big picture notification resource path: " + filePath);

            byte[] picBytes = HttpManager.httpGet(context,url, "notify_img",5, 5000, 4);
            if (null != picBytes) {
                if (FileUtils.createImgFile(filePath, picBytes)) {
                    return filePath;
                } else {
                    return "";
                }
            } else {
                return "";
            }
        } else {
            Logger.i(TAG, "The url is not a picture resources.");
            return "";
        }
    }

    /**
     * notification 在6.0上编译,兼容11以下的版本
     *
     * @param notification
     * @param context
     * @param title
     * @param content
     * @param pintent
     */
    public static void methodInvokeNoti(Notification notification, Context context, String title, String content, PendingIntent pintent) {
        try {
            Class notiHelper = Class.forName("android.app.Notification");
            Method method = notiHelper.getDeclaredMethod("setLatestEventInfo",
                    Context.class, CharSequence.class, CharSequence.class, PendingIntent.class);
            method.invoke(notification, context, title, content, pintent);
        } catch (Exception e) {
//            e.printStackTrace();
            notification = null;
        }
    }

    public static boolean isInValidPushTime(Context context) {
        try {

            boolean notificationEnabled = PushConfig.isNotificationEnabled(context);
            if (!notificationEnabled) {
                Logger.ii(TAG, "Notification was disabled by JPushInterface.setPushTime !");
                return false;
            }

            String pushTime = PushConfig.getPushTime(context);
            if (TextUtils.isEmpty(pushTime)) {
                Logger.i(TAG, "no time limited");
                return true;
            } else {
                Logger.i(TAG, "push time is ：" + pushTime);
                String[] times = pushTime.split("_");
                String time0 = times[0];
                String time1 = times[1];
                char[] setDayOfWeeks = time0.toCharArray();
                String[] setTimeOfDays = time1.split("\\^");
                Calendar calendar = Calendar.getInstance();
                int nowDayOfWeek = calendar.get(Calendar.DAY_OF_WEEK);
                int nowTimeOfDay = calendar.get(Calendar.HOUR_OF_DAY);
                for (char c : setDayOfWeeks) {
                    int settingDay = Integer.valueOf(String.valueOf(c));
                    if (nowDayOfWeek == settingDay + 1) {
                        int beginHour = Integer.valueOf(setTimeOfDays[0]);
                        int endHour = Integer.valueOf(setTimeOfDays[1]);
                        if (nowTimeOfDay >= beginHour && nowTimeOfDay <= endHour) {
                            return true;
                        }
                    }
                }
            }
            Logger.ii(TAG, "Current time is out of the push time - " + pushTime);
            return false;
        } catch (Exception e) {
            return true;
        }
    }

    public static boolean isInSilencePushTime(Context context) {
        String pushTime = PushConfig.getSilencePushTime(context);
        if (TextUtils.isEmpty(pushTime)) {
            return false;
        } else {
            JSONObject js;
            try {
                js = new JSONObject(pushTime);
                int startHour = js.optInt(JPushActionConstants.ACTION.KEY.START_HOUR, -1);
                int startMins = js.optInt(JPushActionConstants.ACTION.KEY.START_MINS, -1);
                int endHour = js.optInt(JPushActionConstants.ACTION.KEY.END_HOUR, -1);
                int endMins = js.optInt(JPushActionConstants.ACTION.KEY.END_MINS, -1);
                if (startHour < 0 || startMins < 0 || endHour < 0 || endMins < 0 || startMins > 59 || endMins > 59 || endHour > 23 || startHour > 23) {
                    return false;
                }
                Calendar calendar = Calendar.getInstance();
                int nowHour = calendar.get(Calendar.HOUR_OF_DAY);
                int nowMins = calendar.get(Calendar.MINUTE);
                Logger.v(TAG, "nowHour:" + nowHour + ", nowMin:" + nowMins +
                        ", startHour:" + startHour + ", startMin:" + startMins +
                        ", endHour:" + endHour + ", endMin:" + endMins);

                if (startHour < endHour) {
                    if ((nowHour > startHour && nowHour < endHour) ||
                            (nowHour == startHour && nowMins >= startMins) ||
                            (nowHour == endHour && nowMins <= endMins)) {
                        //will return true and print time range;
                    } else {
                        return false;
                    }
                } else if (startHour == endHour) {
                    if (startMins >= endMins) {
                        // 12:30 － 12:10   当天12:30到第二天12点10

                        // other 每天的12:10到 12:30不静音
                        if (nowHour == startHour && nowMins > endMins && nowMins < startMins) {
                            return false;
                        }
                    } else {
                        if (nowHour == startHour && nowMins >= startMins && nowMins <= endMins) {
                            //will return true and print time range;
                            // 12:12 - 12:33 当天的时间段静音
                        } else {
                            // 不静音...
                            return false;
                        }
                    }

                } else if (startHour > endHour) {
                    if ((nowHour > startHour && nowHour <= 23) ||
                            (nowHour >= 0 && nowHour < endHour) ||
                            (nowHour == startHour && nowMins >= startMins) ||
                            (nowHour == endHour && nowMins <= endMins)) {
                        //will return true and print time range;
                    } else {
                        return false;
                    }
                } else {
                    return false;
                }

                Logger.ii(TAG, "Current time is in the range of silence time - " + startHour + ":" + startMins +
                        " ~ " + endHour + ":" + endMins);
                return true;
            } catch (JSONException e) {
                return false;
            }
        }
    }


    /**
     * 判断deeplink相关信息决定之后是否需要继续发送广播
     *
     * @return 0：没有url字段(保持原有处理) 1：有url字段但是没有source(跳转并发送广播) 2：有soure字段(跳转不发送广播)
     */
    public static int isDeepLink(Context context, PushEntity entity) {
        //没有url信息，当成普通通知处理
        if (entity == null || (TextUtils.isEmpty(entity.deeplink) && !entity.isWmDeepLink )
                || (!TextUtils.isEmpty(entity.source) && !entity.source.equals(MessageHelper.FLAG_SSP))) {
            Logger.d(TAG, "is not deep link notification");
            return NOT_DEEP_LINK_MESSAGE;
        }
        //没有source信息并且没有pkgname信息，应该是开发者/portal端推送。
        if (TextUtils.isEmpty(entity.source) && TextUtils.isEmpty(entity.targetPkgName)) {
            Logger.d(TAG, "source is empty and targetPkgName is empty,will use mine pkgname replace targetPkgName");
            entity.targetPkgName = context.getPackageName();
        }
        try {
            Logger.d(TAG, "open deeplink notification,source:" + entity.source + ",targetPkg:" + entity.targetPkgName);
            if (TextUtils.isEmpty(entity.targetPkgName)) {
                //拉新广告
                boolean openWebUri = handleSSP(context, entity.deeplink);
                if (openWebUri) {
                    JPushReportHelper.reportMsgResult(entity.messageId, ReportStateCode.RESULT_TYPE_DEEPLINK_JUMPED, context);
                } else {
                    JPushReportHelper.reportMsgResult(entity.messageId, ReportStateCode.RESULT_TYPE_DEEPLINK_JUMP_FAILED, context);
                }
            } else {
                if (AndroidUtil.isAppInstalled(context, entity.targetPkgName,entity.deeplink)) {
                    boolean openWebUri;
                    // wx小程序跳转
                    if (entity.isWmDeepLink){
//                        openWebUri = handleWxMini(context,"wx6e7d5ce72032fbbe","gh_61bd3ef0625c","",0);
                        openWebUri = handleWxMini(context,entity.sspWxAppId,entity.sspWmOriginId,entity.deeplink,entity.sspWmType);
                        if (!openWebUri){
                            JPushReportHelper.reportMsgResult(entity.messageId,ReportStateCode.RESULT_TYPE_SSP_OPEN_MINI_FAILED,context);
                        }
                    }else{
                        //拉活广告，进行跳转
                        openWebUri = handleSSP(context, entity.deeplink);
                    }

                    if (openWebUri) {
                        JPushReportHelper.reportMsgResult(entity.messageId, ReportStateCode.RESULT_TYPE_DEEPLINK_JUMPED, context);
                    } else {
                        JPushReportHelper.reportMsgResult(entity.messageId, ReportStateCode.RESULT_TYPE_DEEPLINK_JUMP_FAILED, context);
                    }
                } else {
                    //给 demo发送消息
                    sendSSPCmdMsgToUser(context,JPushActionConstants.Notification.CMD_SSP_APP_NOT_INSTALL,1,entity.targetPkgName+","+entity.failedAction+","+entity.failedLink);
                    JPushReportHelper.reportMsgResult(entity.messageId, ReportStateCode.RESULT_TYPE_TARGET_APP_UNINSTALLED, context);
                    Logger.d(TAG, "app not installed,fail_handle_type:" + entity.failedAction + ",fail_handle_url:" + entity.failedLink);
                    switch (entity.failedAction) {
                        case 0: //跳本应用首页
                            Intent launchIntent = AndroidUtil.getLaunchIntent(context);
                            if (launchIntent != null) {
                                try {
                                    context.startActivity(launchIntent);
                                } catch (Throwable throwable) {
                                    Logger.d(TAG, "start main intent error:" + throwable.getMessage());
                                }
                            }
                            break;
                        case 1: //跳LinkUri,可能是web页面
                        case 2:
                            if (TextUtils.isEmpty(entity.failedLink)) {
                                Logger.d(TAG, "fail_handle_url is empty");
                            } else {
                                boolean openWebUri = handleSSP(context, entity.failedLink);
                                if (openWebUri) {
                                    JPushReportHelper.reportMsgResult(entity.messageId, ReportStateCode.RESULT_TYPE_FAIL_DEEPLINK_JUMPED, context);
                                } else {
                                    JPushReportHelper.reportMsgResult(entity.messageId, ReportStateCode.RESULT_TYPE_FAIL_DEEPLINK_JUMP_FAILED, context);
                                }

                            }
                            break;
                        default:
                    }
                }
            }
        } catch (Throwable throwable) {
            Logger.w(TAG, "url failed:" + throwable.getMessage());
        }
        if (TextUtils.isEmpty(entity.source)) {
            return DEV_DEEP_LINK_MESSAGE;
        } else {
            return AD_DEEP_LINK_MESSAGE;
        }
    }

    private static void hookIntent(Context context,Intent intent){
        //美图秀秀需要加上这个字段才可跳转
        if ("com.mt.mtxx.mtxx".equals(context.getPackageName())) {
            intent.putExtra("infoProvider", "JPush");
        }
    }

    public static boolean handleSSP(Context context, String url, String packageName){
        if (TextUtils.isEmpty(url)) {
            Logger.d(TAG, "link uri is empty");
            return false;
        }
        boolean openSuccess = true;
        try {
            Logger.d(TAG,"url:"+url);
            if (url.startsWith("http")) {
                openSuccess = openWebUri(context, url);
            } else {
                Logger.d(TAG,"jump intent:"+url);
                openSuccess = openDeeplink(context, url, packageName);
            }
        } catch (Throwable e1) {
            Logger.d(TAG, "[handleSSP] start fail uri error:" + e1.getMessage());
            sendSSPCmdMsgToUser(context,JPushActionConstants.Notification.CMD_SSP_JUMP,1,url+"---"+e1.getMessage());
            openSuccess = false;
        }
        return openSuccess;
    }

    public static boolean handleSSP(Context context, String url) {
        if (TextUtils.isEmpty(url)) {
            Logger.d(TAG, "link uri is empty");
            return false;
        }
        boolean openSuccess = true;
        try {
            Logger.d(TAG,"url:"+url);
            if (url.startsWith("http")) {
                openSuccess = openWebUri(context, url);
            } else {
                Logger.d(TAG,"jump intent:"+url);
                openSuccess = openDeeplink(context, url, "");
            }
        } catch (Throwable e1) {
            Logger.d(TAG, "[handleSSP] start fail uri error:" + e1.getMessage());
            sendSSPCmdMsgToUser(context,JPushActionConstants.Notification.CMD_SSP_JUMP,1,url+"---"+e1.getMessage());
            openSuccess = false;
        }
        return openSuccess;
    }

    public static boolean openDeeplink(Context context, String url, String packageName){
        try{
            Intent intent = null;    //重新生成intent
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.LOLLIPOP_MR1) {
                intent = AndroidUtil.parseUri(url, Intent.URI_ALLOW_UNSAFE);
            }else{
                intent = AndroidUtil.parseUri(url, 0);
            }
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            if (!TextUtils.isEmpty(packageName)) {
                intent.setPackage(packageName);
            }
            ResolveInfo resolveInfo = context.getPackageManager().resolveActivity(intent, 0);
            if (resolveInfo == null) {
                Logger.d(TAG, "deeplink is wrong, " + url);
                return false;
            }
            hookIntent(context,intent);
            context.startActivity(intent);
            sendSSPCmdMsgToUser(context,JPushActionConstants.Notification.CMD_SSP_JUMP,0,url);

            return true;
        }catch (Throwable t){

        }

        return false;
    }

    public static boolean handleWxMini(Context context, String sspWxAppId, String sspWmOriginId, String path, int sspWmType){
        Logger.d(TAG,"[handleWxMini] appid="+sspWxAppId+",originid="+sspWmOriginId+",path="+path+", type="+sspWmType);
        try {
            if (Build.VERSION.SDK_INT >= 29) {
                Logger.d(TAG, "launchWXUsingPendingIntent");
                Intent var1 = context.getPackageManager().getLaunchIntentForPackage("com.tencent.mm");
                PendingIntent.getActivity(context, 1, var1, PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE).send(context,
                        2, null, new PendingIntent.OnFinished() {
                            public void onSendFinished(PendingIntent var1, Intent var2, int var3, String var4, Bundle var5) {
                                Logger.d(TAG, "onSendFinished resultCode: " + var3 + ", resultData: " + var4);
                            }
                        }, null);
            }
        } catch (Throwable var2) {
            Logger.w(TAG, "launchWXUsingPendingIntent pendingIntent send failed: " + var2.getMessage());
            return false;
        }
        try {
            ContentResolver contentResolver = context.getContentResolver();
            Uri uri = Uri.parse("content://com.tencent.mm.sdk.comm.provider/launchWXMiniprogram");
            String[] param = new String[]{sspWxAppId, sspWmOriginId, path, "" + sspWmType, ""};
            Cursor cursor = contentResolver.query(uri, null, null, param, null);
            if (cursor != null){
                cursor.close();
            }
        } catch (Throwable e) {
            Logger.d(TAG,"[handleWxMini] open wx mini failed,e:"+e.getMessage());
            return false;
        }
        return true;
    }

    // 使用系统浏览器打开url，如果调用系统浏览器失败，则由系统决定怎样打开链接。
    private static boolean openWebUri(Context context, String url) {
        if (TextUtils.isEmpty(url)) {
            Logger.d(TAG, "link uri is empty");
            return false;
        }
        Logger.d(TAG,"[openWebUri]:"+url);
        boolean openSuccess = true;
        try {
            if(!AndroidUtil.isAppInstalled(context,"com.android.browser")){//AndroidR 系统应用可以直接获取
                Logger.dd(TAG,"not found com.android.browser,user will choose other browser");
                throw new Throwable("not found com.android.browser,user will choose other browser");
            }
            Intent intent = new Intent();
            intent.setAction("android.intent.action.VIEW");
            Uri content_url = Uri.parse(url);
            intent.setData(content_url);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            //intent.setClassName("com.UCMobile","com.uc.browser.InnerUCMobile");//打开UC浏览器
            //intent.setClassName("com.tencent.mtt","com.tencent.mtt.MainActivity");//打开QQ浏览器
            intent.setClassName("com.android.browser", "com.android.browser.BrowserActivity");
            hookIntent(context,intent);
            context.startActivity(intent);
            sendSSPCmdMsgToUser(context,JPushActionConstants.Notification.CMD_SSP_JUMP,0,url+"---by default browser");
        } catch (Throwable e) {
            Logger.d(TAG, "start android default browser failed");
            try {
                Intent intent = AndroidUtil.parseUri(url, 0);    //重新生成intent
                intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                hookIntent(context,intent);
                context.startActivity(intent);
                sendSSPCmdMsgToUser(context,JPushActionConstants.Notification.CMD_SSP_JUMP,0,url+"---by parse");
            } catch (Throwable e1) {
//                e1.printStackTrace();
                Logger.d(TAG, "[openWebUri] start fail uri error:" + e1.getMessage());
                sendSSPCmdMsgToUser(context,JPushActionConstants.Notification.CMD_SSP_JUMP,1,url+"---"+e1.getMessage());
                openSuccess = false;
            }
        }
        return openSuccess;
    }

    private static final String CHECK_OP_NO_THROW = "checkOpNoThrow";
    private static final String OP_POST_NOTIFICATION = "OP_POST_NOTIFICATION";

    public static final int ON = 1;
    public static final int OFF = 0;
    public static final int UNKNOWN = -1;

    public static final int FROM_INIT_CHECK = 0;
    public static final int FROM_CHANGE = 1;
    public static final int FROM_CTRL = 2;



    public static int isNotificationEnabled(Context mContext){
        if(JCoreHelper.checkSdkBanned(mContext)){
            Logger.ww(TAG, "sdk is banned, call failed");
            return 0;
        }
        if (Build.VERSION.SDK_INT >= 24) {         //Android 7.x及以上
            try {
                NotificationManager mNotificationManager = (NotificationManager) mContext.getSystemService(
                        Context.NOTIFICATION_SERVICE);
                if (mNotificationManager != null) {
                    boolean ret =  mNotificationManager.areNotificationsEnabled();
                    Logger.d(TAG,"from NotificationManager enable=" + ret);
                    return ret ? ON : OFF;
                } else {
                    return UNKNOWN;
                }
            } catch (Throwable e){
                Logger.w(TAG,"isNotificationEnabled e:" + e);
                return UNKNOWN;
            }
        } else if (Build.VERSION.SDK_INT >= 19) {   //Android4.4及以上
            try {
                AppOpsManager appOps = (AppOpsManager) mContext.getSystemService(Context.APP_OPS_SERVICE);
                ApplicationInfo appInfo = mContext.getApplicationInfo();
                String pkg = mContext.getApplicationContext().getPackageName();
                int uid = appInfo.uid;

                Class<?> appOpsClass = Class.forName(AppOpsManager.class.getName());
                Method checkOpNoThrowMethod = appOpsClass.getMethod(CHECK_OP_NO_THROW, Integer.TYPE,
                        Integer.TYPE, String.class);
                Field opPostNotificationValue = appOpsClass.getDeclaredField(OP_POST_NOTIFICATION);
                int value = (int) opPostNotificationValue.get(Integer.class);
                boolean ret = ((int) checkOpNoThrowMethod.invoke(appOps, value, uid, pkg)
                        == AppOpsManager.MODE_ALLOWED);
                Logger.d(TAG,"from AppOpsManager enable=" + ret);
                return ret ? ON : OFF;
            } catch (Throwable e){
                Logger.w(TAG,"appOps check e:" + e);
                return UNKNOWN;
            }
        } else {
            Logger.d(TAG,"below 19 return true");
            return ON;
        }
    }

    //跳转至通知开关设置页
    public static boolean go2AppNotificationSettings(Context context){
        try {
            if(JCoreHelper.checkSdkBanned(context)){
                Logger.ww(TAG, "sdk is banned, call failed");
                return false;
            }
            Intent intent = new Intent();
            intent.setAction("android.settings.APP_NOTIFICATION_SETTINGS"); //Settings.ACTION_APP_NOTIFICATION_SETTINGS
            if (Build.VERSION.SDK_INT >= 26){
                //这种方案适用于 API 26, 即8.0（含8.0）以上可以用
                intent.putExtra(Settings.EXTRA_APP_PACKAGE, context.getPackageName());
                intent.putExtra(Settings.EXTRA_CHANNEL_ID, context.getApplicationInfo().uid);
            } else if (Build.VERSION.SDK_INT >= 21){
                //这种方案适用于 API21——25，即 5.0——7.1 之间的版本可以使用
                intent.putExtra("app_package", context.getPackageName());
                intent.putExtra("app_uid", context.getApplicationInfo().uid);
            }
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            context.startActivity(intent);
            return true;
        } catch (Throwable e){
//            e.printStackTrace();
            return false;
        }
    }

    //跳转至应用设置页面
    public static boolean go2AppDetailSettings(Context context){
        //下面这种方案是直接跳转到当前应用的设置界面。
        try {
            Intent intent = new Intent();
            intent.setAction(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
            Uri uri = Uri.fromParts("package", context.getPackageName(), null);
            intent.setData(uri);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            context.startActivity(intent);
            return true;
        } catch (Throwable e){
            return false;
        }
    }
    private static Boolean isOn;

    public static void checkNotificationSettings(Context context, int source,boolean isForce){
        try {
            boolean newState = isNotificationEnabled(context) == ON;
            Logger.d(TAG,"[checkNotificationSettings] new state:"+newState+",last state:"+isOn+",soucre:"+source+",isFocre:"+isForce);
            if(!newState){
                Logger.kd(TAG, "notification trigger is off, will not show notification");
            }
            if(isOn!=null&&newState==isOn&&!isForce){
                Logger.d(TAG,"[checkNotificationSettings] no change");
                return;
            }
            isOn = newState;
            JPushMessageReceiver jPushMessageReceiver = JPushConstants.getPushMessageReceiver(context);
            if (jPushMessageReceiver != null){
                jPushMessageReceiver.onNotificationSettingsCheck(context, isOn, source);
            } else {
                try {
                    String messageServiceClass = JPushConstants.getMessageReceiverClass(context);
                    Intent intent = new Intent(context, Class.forName(messageServiceClass));
                    intent.setAction(JPushActionConstants.MessageReceiver.ON_NOTIFICATION_SETTINGS_CHECK);
                    intent.putExtra(JPushActionConstants.MessageReceiver.KEY.IS_ON, isOn);
                    intent.putExtra(JPushActionConstants.MessageReceiver.KEY.SOURCE, source);
                    JMessageReceiverHelper.selectSendMethod(context,intent);
//                    context.sendBroadcast(intent, context.getPackageName() + JPushInterface.PUSH_MESSAGE_PERMISSION_POSTFIX);
//                    context.startService(intent);
                } catch (Throwable e){
                    Logger.w(TAG, "checkNotificationSettings send to user e:" + e);
                }
            }
            JPushApiStatistics.getInstance().statistics(context,JPushActionConstants.ACTION.ACTION_ON_NOTIFICATION_SETTINGS_CHECK);

        }catch (Throwable throwable){
            Logger.w(TAG, "checkNotificationSettings e:" + throwable);
        }

    }

    public static boolean checkDisplayForeGround(Context context,String messageServiceClass,
                                                 PushEntity pushEntity,NotificationMessage notificationMessage){
        try{
            Method onNotifyMessageUnShow = Class.forName(messageServiceClass).getMethod("onNotifyMessageUnShow",
                    Context.class, NotificationMessage.class);
            //未找到onNotifyMessageUnShow方法，则可能为老版本动态加载到了358版本
            if(onNotifyMessageUnShow==null){
                Logger.dd(TAG,"not found onNotifyMessageUnShow method");
                return false;
            }
            if(!TextUtils.isEmpty(pushEntity.displayForeground)){
                //为0则判断前后台
                if(pushEntity.displayForeground.equals("0")){
                    if(AndroidUtil.isAppOnForeground(context)){
                        Logger.dd(TAG,"displayForeground...");
                        sendToUserReceiver(context, JPushActionConstants.Notification.ACTION_NOTIFICATION_UN_SHOW, pushEntity, null);
                        JPushReportHelper.reportMsgResult(pushEntity.messageId, ReportStateCode.RESULT_TYPE_DISPLAY_BY_FOREGROUND, context);
                        return true;
                    }
                }else{
                    //有值，但是不是0
                    JPushMessageReceiver jPushMessageReceiver = (JPushMessageReceiver) Class.forName(messageServiceClass).newInstance();
                    boolean needShowNotification = jPushMessageReceiver.isNeedShowNotification(context, notificationMessage, AndroidUtil.getCurProcessName(context));
                    if(!needShowNotification){
                        Logger.dd(TAG,"need not show notication by user");
                        sendToUserReceiver(context, JPushActionConstants.Notification.ACTION_NOTIFICATION_UN_SHOW, pushEntity, null);
                        JPushReportHelper.reportMsgResult(pushEntity.messageId, ReportStateCode.RESULT_TYPE_NEED_NOT_SHOW_NOTIFY, context);
                        return true;
                    }
                }
            }
        }catch (Throwable throwable){
            Logger.ww(TAG,"check display foreground failed:"+throwable.getMessage());
        }
        return false;
    }

}
