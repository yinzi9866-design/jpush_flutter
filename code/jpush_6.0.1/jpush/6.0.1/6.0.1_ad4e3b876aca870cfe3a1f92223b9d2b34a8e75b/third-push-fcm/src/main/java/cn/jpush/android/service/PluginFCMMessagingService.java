package cn.jpush.android.service;

import android.app.Application;
import android.app.Notification;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.drawable.Icon;
import android.os.Build;
import android.os.Bundle;
import android.text.TextUtils;

import com.google.firebase.messaging.FirebaseMessagingService;
import com.google.firebase.messaging.RemoteMessage;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.FileInputStream;
import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

import cn.jpush.android.api.NotificationMessage;
import cn.jpush.android.briage.JPushActionConstants;
import cn.jpush.android.helper.JCoreHelper;
import cn.jpush.android.helper.Logger;
import cn.jpush.android.helper.ReportStateCode;
import cn.jpush.android.local.JPushConstants;
import cn.jpush.android.message.PushEntity;
import cn.jpush.android.thirdpush.fcm.FCMPushHelper;
import cn.jpush.android.thirdpush.fcm.FCMPushManager;
import cn.jpush.android.thirdpush.fcm.FileUtils;
import cn.jpush.android.thirdpush.fcm.HttpManager;
import cn.jpush.android.thirdpush.fcm.JRunnable;

/**
 * Created by tziyao on 17/5/8.
 */

public class PluginFCMMessagingService extends FirebaseMessagingService {
    private static final String TAG = "PluginFCMMessagingService";
    private static final int MAX_PIC_SIZE = 300 * 1024;
    private static int mId;
    private static String messageId;

    @Override
    public void onMessageReceived(RemoteMessage remoteMessage) {
        Logger.dd(TAG, "onMessageReceived is called:" + remoteMessage);
        RemoteMessage.Notification notification = remoteMessage.getNotification();
        Map<String, String> data = remoteMessage.getData();
        if (data == null || data.isEmpty()) {
            Logger.ww(TAG, "data is null");
            return;
        }
        Bundle bundle = new Bundle();
        Set<Map.Entry<String, String>> entries = data.entrySet();
        for (Map.Entry<String, String> entry : entries) {
            String key = entry.getKey();
            String value = entry.getValue();
            bundle.putString(key, value);
        }

        if (notification != null) {
            try{
                Context context = getApplicationContext();
                if(null != context) {
                    //使用单独线程处理fcm通知展示，对于大图标样式，需要同步获取图片资源， onMessageReceived跑在
                    //fcm Firebase-Messaging-Intent-Handle 子线程中 add by llx 2020.09.10
                    if (JCoreHelper.getJCoreSDKVersionInt() >= 238 && JCoreHelper.getJPushSDKVersionInt() >= 366) {//238才支持线程优化调度方案
                        JCoreHelper.majorExecutor(context, TAG, new FcmNotificationHelper(context, bundle, notification));
                    } else {
                        Logger.d(TAG, "handle fcm notification by Firebase-Messaging-Intent-Handle thread");

                        handleNotification(context, bundle, notification);
                    }
                }
            }catch (Throwable ex){
                Logger.w(TAG, "[onMessageReceived] handleNotification failed:" + ex.getMessage());
            }
        } else {
            handleMessage(bundle);
        }
    }

    @Override
    public void onNewToken(String token) {
        Logger.ki(TAG, "onNewToken:" + token);

        FCMPushHelper.tokenRefesh(JPushConstants.getAppContext(this),token);
    }

    private static void handleNotification(Context context, Bundle data, RemoteMessage.Notification notification) {
        try {
            String jMessageExtra = data.getString("JMessageExtra");
            jMessageExtra = FCMPushHelper.getGUnzip(jMessageExtra);
            JSONObject jsonObject = new JSONObject(jMessageExtra);
            String msgId = jsonObject.optString("_jmsgid_");
            if (TextUtils.isEmpty(msgId)) {
                msgId = jsonObject.optString("msg_id");
            }
            String mOverrideMsgId = jsonObject.optString("override_msg_id");
            if(!TextUtils.isEmpty(mOverrideMsgId)){
                msgId=mOverrideMsgId;
            }
            messageId = msgId;
            if(checkDisplayForeGround(context,jMessageExtra)){
                return;
            }
            int nofiticationID = FCMPushManager.getNofiticationID(msgId, 0);
            Notification notifi = getNotification(context, data, notification, nofiticationID,jMessageExtra,msgId);
            if (notifi != null) {
                NotificationManager nm = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
                if(null != nm) {
                    nm.notify(nofiticationID, notifi);
                }
            }else{
                Logger.ww(TAG,"notify is null");
            }
            FCMPushHelper.doFCMPushMessage(context, jMessageExtra, "", nofiticationID, FCMPushManager.ACTION_NOTIFICATION_ARRIVED);
        } catch (Throwable e) {
            Logger.ww(TAG, "#unexcepted - action handleNotification error:" + e);
        }
    }

    private static boolean checkDisplayForeGround(Context context, String data) {
        try {
            NotificationMessage notificationMessage = FCMPushManager.parseMessage(context, data);
            String messageServiceClass = JPushConstants.getMessageReceiverClass(context);
            //有值，但是不是0
            JPushMessageReceiver jPushMessageReceiver = (JPushMessageReceiver) Class.forName(messageServiceClass).newInstance();
            //为0则判断前后台
            if (!TextUtils.isEmpty(notificationMessage.displayForeground)) {
                if (notificationMessage.displayForeground.equals("0")) {
                    Logger.dd(TAG, "displayForeground...");
                    jPushMessageReceiver.onNotifyMessageUnShow(context, notificationMessage);
                    FCMPushManager.reportThirdSDKMsgActionResult(notificationMessage.msgId, "", FCMPushHelper.PLATFORM_FCM, ReportStateCode.RESULT_TYPE_DISPLAY_BY_FOREGROUND, context);
                    return true;
                } else {
                    boolean needShowNotification = jPushMessageReceiver.isNeedShowNotification(context, notificationMessage, getCurProcessName(context));
                    if (!needShowNotification) {
                        Logger.dd(TAG, "need not show notication by user");
                        jPushMessageReceiver.onNotifyMessageUnShow(context, notificationMessage);
                        FCMPushManager.reportThirdSDKMsgActionResult(notificationMessage.msgId, "", FCMPushHelper.PLATFORM_FCM, ReportStateCode.RESULT_TYPE_NEED_NOT_SHOW_NOTIFY, context);
                        return true;
                    }
                }
            }
        } catch (Throwable throwable) {
            Logger.ww(TAG, "check display foreground failed:" + throwable.getMessage());
        }
        return false;
    }

    private static String curProcessName;
    private static String getCurProcessName(Context context) {
        if (!TextUtils.isEmpty(curProcessName)) {
            return curProcessName;
        } else {
            try {
                //1)通过Application的API获取当前进程名
                if (Build.VERSION.SDK_INT >= 28) {
                    curProcessName = Application.getProcessName();
                    if(!TextUtils.isEmpty(curProcessName)){
                        return curProcessName;
                    }
                }

                //2)通过反射ActivityThread获取当前进程名
                try {
                    final Method declaredMethod = Class.forName("android.app.ActivityThread", false, Application.class.getClassLoader())
                            .getDeclaredMethod("currentProcessName", (Class<?>[]) new Class[0]);
                    declaredMethod.setAccessible(true);
                    final Object invoke = declaredMethod.invoke(null, new Object[0]);
                    if (invoke instanceof String) {
                        curProcessName = (String) invoke;
                        if(!TextUtils.isEmpty(curProcessName)){
                            return curProcessName;
                        }
                    }
                } catch (Throwable e) {
                }

                //3)通过ActivityManager获取当前进程名
                curProcessName = getCurProcessNameByCmd();

            } catch (Throwable var6) {
                Logger.ww(TAG, "#unexcepted - getCurProcessName failed:" + var6.getMessage());
            }

            Logger.d(TAG,"curProcessName:"+curProcessName);
            return curProcessName;
        }
    }

    private static String getCurProcessNameByCmd() {
        FileInputStream in = null;
        try {
            String fn = "/proc/self/cmdline";
            in = new FileInputStream(fn);
            byte[] buffer = new byte[256];
            int len = 0;
            int b;
            while ((b = in.read()) > 0 && len < buffer.length) {
                buffer[len++] = (byte) b;
            }
            if (len > 0) {
                return new String(buffer, 0, len, "UTF-8");
            }
        } catch (Throwable e) {
        } finally {
            try {
                if (in != null) {
                    in.close();
                }
            } catch (Throwable e) {
            }
        }
        return "";
    }

    private static Notification getNotification(Context context, Bundle data, RemoteMessage.Notification notification, int nofiticationID, String jMessageExtra, String msgId) {
        if(null == context){
            Logger.ww(TAG, "[getNotification] unexpected error, context is null");
            return null;
        }
        String title = notification.getTitle();
        String body = notification.getBody();
        String clickAction = notification.getClickAction();
        Logger.dd(TAG, "收到通知 title:" + String.valueOf(title) + ",content:" + String.valueOf(body) + ",clickAction:" +
                String.valueOf(clickAction));

        if (TextUtils.isEmpty(title)) {
            title = FCMPushHelper.getAPPNAME(context);
        }

        int iconRes = 0;
        try {
            ApplicationInfo ai = context.getPackageManager().getApplicationInfo(context.getPackageName(), PackageManager.GET_META_DATA);
            if (ai != null && ai.metaData != null) {
                iconRes = ai.metaData.getInt("com.google.firebase.messaging.default_notification_icon");
            }
        } catch (Throwable e) {
            Logger.ww(TAG, "get fcm icon res error" + e);
        }
        if (0 == iconRes) {
            Logger.vv(TAG, "did not config fcm icon meta");
            if (FCMPushHelper.getIconRes(context) != 0) {
                iconRes = FCMPushHelper.getIconRes(context);
            }
        }
        String sound = null;
        String channelId = "";
        String category = "";
        String displayForeGround = "";

        int priority = 0;
        int importance = 0;
        int alertType = Notification.DEFAULT_ALL;
        Notification.Style style = null;
        String notificationBigIcon = "";
        String notificationSmallIconPath = "";
        JSONArray customButtons = null;
        try {
//            String jMessageExtra = data.getString("JMessageExtra");

            Logger.d(TAG, "JMessageExtra content: " + jMessageExtra);
//            {一条fcm bigpicture 信息
//                "n_title":"ddd",
//                    "n_content":"ddd",
//                    "n_channel_id":"JPush_3_7",
//                    "n_extras":{},
//                    "n_alert_type":7,
//                    "n_priority":0,
//                    "n_style":3,
//                    "n_big_pic_path":"https://www.baidu.com/img/PCfb_5bf082d29588c07f842ccde3f97243ea.png",
//                    "msg_id":38280697925049588,
//                    "rom_type":8
//            }

            JSONObject jsonObject = new JSONObject(jMessageExtra);
            sound = jsonObject.optString("n_sound");
            category = jsonObject.optString("n_category", "");
            channelId = jsonObject.optString("n_channel_id", "");
            priority = ImportanceV.getPriority(jsonObject);//jsonObject.optInt("n_priority");
            importance = ImportanceV.getNotificationImportance(jsonObject);
            alertType = jsonObject.optInt("n_alert_type", Notification.DEFAULT_ALL);

            customButtons = jsonObject.optJSONArray("custom_buttons");

            int notificationStyle = jsonObject.optInt(PushEntity.KEY_NOTI_STYLE, PushEntity.NOTI_STYLE_DEFAULT);
            String notificationBigText = jsonObject.optString(PushEntity.KEY_NOTI_BIG_TEXT, "");
            String notificationBigPicPath = jsonObject.optString(PushEntity.KEY_NOTI_BIG_PIC_PATH, "");
            String notificationInbox = jsonObject.optString(PushEntity.KEY_NOTI_INBOX, "");
            notificationBigIcon = jsonObject.optString("n_large_icon", "");//大图标
            notificationSmallIconPath = jsonObject.optString("n_small_icon_uri", "");//小图标
            style = getNotificationStyle(context, notificationStyle, notificationBigText, notificationBigPicPath, notificationInbox);

        } catch (Throwable e) {
        }

        Notification notifi = null;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.HONEYCOMB) {
            Notification.Builder notificationBuilder = new Notification.Builder(context)
                    .setContentTitle(title)
                    .setContentText(body)
                    .setTicker(body);

            //设置小图标
            if(!handleSmallIcon(context, notificationSmallIconPath, notificationBuilder)){
                notificationBuilder.setSmallIcon(iconRes);
            }

            //设置大图标
            if(!TextUtils.isEmpty(notificationBigIcon)) {
                String bigIconPath = handleBigPicStyle(context, notificationBigIcon);
                if(!TextUtils.isEmpty(bigIconPath)){
                    Logger.d(TAG, "success download large icon, path: " + bigIconPath);
                    Bitmap bm = BitmapFactory.decodeFile(bigIconPath);
                    if(null != bm) {
                        notificationBuilder.setLargeIcon(bm);
                    }
                }
            }

            if (null != style && Build.VERSION.SDK_INT >= Build.VERSION_CODES.JELLY_BEAN) {
                notificationBuilder.setStyle(style);
            }

            //适配8.0通知栏新特性
            FCMPushManager.setNotificationChannel(context, notificationBuilder, channelId, "",
                    priority, alertType, sound, importance); //todo sound


            if (!TextUtils.isEmpty(category)) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                    notificationBuilder.setCategory(category);
                }
            }

            if (null != customButtons){
                for (int i = 0; i < customButtons.length(); i++) {
                    JSONObject customButtonsJSONObject = customButtons.optJSONObject(i);
                    if (null != customButtonsJSONObject){
                        String name = customButtonsJSONObject.optString("name");
                        if (TextUtils.isEmpty(name)) {
                            Logger.w(TAG, "customButton name is Empty");
                            continue;
                        }
                        try {
                            customButtonsJSONObject.put(PushEntity.CustomButton.KEY_MSG_ID,msgId);
                            customButtonsJSONObject.put(PushEntity.CustomButton.KEY_ROM_TYPE,FCMPushHelper.PLATFORM_FCM);
                        } catch (JSONException e) {
                        }
                        Intent intent = FCMPushHelper.getNotifyActivityIntentCustomButton(context, customButtonsJSONObject);
                        PendingIntent contentIntent = PendingIntent.getActivity(context, nofiticationID + i, intent, PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
                        notificationBuilder.addAction(iconRes, name,contentIntent);
                    }
                }
            }


            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.JELLY_BEAN) {
                notifi = notificationBuilder.build();
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.HONEYCOMB) {
                notifi = notificationBuilder.getNotification();
            }
        } else {
            notifi = new Notification(iconRes, body, System.currentTimeMillis());
            FCMPushManager.setNotification(context, notifi, channelId, "", priority, alertType, sound, importance);
        }

        Intent intent = null;
        if (!TextUtils.isEmpty(clickAction)) {
            intent = new Intent(clickAction);
            intent.setPackage(context.getPackageName());
            intent.putExtras(data);
        } else {
             intent = new Intent("cn.jpush.android.intent.NOTIFICATION_OPENED");
            intent.setClass(context, JNotifyActivity.class);
            intent.putExtras(data);
        }

        intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
        notifi.contentIntent = PendingIntent.getActivity(context, nofiticationID, intent, PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);

        notifi.flags |= Notification.FLAG_AUTO_CANCEL;
        return notifi;
    }

    /**
     * 获取通知样式对象
     * 新增三种通知样式适配： 1：bigText; 2：inbox; 3：bigPic
     * add by llx 20200910
     * @param context
     * @param notificationStyle
     * @param notificationBigText
     * @param notificationBigPicPath
     * @param notificationInbox
     * @return
     */
    private static Notification.Style getNotificationStyle(Context context, int notificationStyle, String notificationBigText,
                                                           String notificationBigPicPath, String notificationInbox) {

        Logger.d(TAG, "[getNotificationStyle] style: " + notificationStyle + ", bigText: " + notificationBigText +
                ", inbox: " + notificationInbox + ", bigPic: " + notificationBigPicPath);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.JELLY_BEAN) {

            //big text style
            if (notificationStyle == PushEntity.NOTI_STYLE_BIG_TEXT && !TextUtils.isEmpty(notificationBigText)) {
                Notification.BigTextStyle bigTextStyle = new Notification.BigTextStyle();
                bigTextStyle.bigText(notificationBigText);

                return bigTextStyle;
            }

            //inbox style
            if (notificationStyle == PushEntity.NOTI_STYLE_INBOX && !TextUtils.isEmpty(notificationInbox)) {
                Notification.InboxStyle inboxStyle = new Notification.InboxStyle();
                try {
                    TreeMap<String, String> treeMap = new TreeMap<>();
                    JSONObject json = new JSONObject(notificationInbox);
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

                return inboxStyle;
            }

            //big picture style
            if (notificationStyle == PushEntity.NOTI_STYLE_BIG_PICTURE && !TextUtils.isEmpty(notificationBigPicPath)) {
                Logger.i(TAG, "Set notification BPS with picture path:" +notificationBigPicPath + ", messageId: " + messageId);
                try {
                    String bigPicPath = handleBigPicStyle(context, notificationBigPicPath);
                    if(!TextUtils.isEmpty(bigPicPath)) {
                        Logger.d(TAG, "success download big picture, path: " + bigPicPath);

                        Notification.BigPictureStyle bigPictureStyle = new Notification.BigPictureStyle();
                        Bitmap bm = BitmapFactory.decodeFile(bigPicPath);
                        bigPictureStyle.bigPicture(bm);

                        return bigPictureStyle;
                    }
                } catch (OutOfMemoryError err) {
                    Logger.ww(TAG, "Create bitmap failed caused by OutOfMemoryError.error:" + err);
                } catch (Throwable e) {
                    Logger.ww(TAG, "Create big picture style failed. error:" + e);
                }
            }
        }

        return null;
    }

    private static boolean handleSmallIcon(Context context, String smallIcon, Notification.Builder notificationBuilder){
        String smallPath = "";
        int smallResId = 0;
        try {
            if (!TextUtils.isEmpty(smallIcon)) {
                if (FileUtils.checkValidImageUrl(smallIcon)) {
                    smallPath = loadBigPictureResource(context, smallIcon, messageId, MAX_PIC_SIZE);
                } else {
//                    smallResId = context.getResources().getIdentifier(
//                            smallIcon, "drawable", context.getPackageName());
                    smallResId = FCMPushHelper.getResIdFromResource(context, smallIcon);
                }
            }else{
                Logger.d(TAG, "[handleSmallIcon] smallIcon is empty");
            }
        } catch (Throwable throwable) {
            Logger.d(TAG, "load small icon failed:" + throwable.getMessage());
        }

        if(!TextUtils.isEmpty(smallPath)){
            Logger.d(TAG, "success download small icon, path: " + smallPath);
            Bitmap bm = BitmapFactory.decodeFile(smallPath);
            if(null != bm) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    notificationBuilder.setSmallIcon(Icon.createWithBitmap(bm));
                    return true;
                }
            }
        }
        //获取到本地资源
        if (smallResId != 0) {
            notificationBuilder.setSmallIcon(smallResId);
            Logger.d(TAG, "set small icon success by resId:" + smallResId + ",resName:" + smallIcon);
            return true;
        }

        return false;
    }

    private static String handleBigPicStyle(Context context, String bigPicPath) {
        String localBigPicPath = "";
        try {
            if(context != null) {
                if (bigPicPath.startsWith("http://") || bigPicPath.startsWith("https://")) {
                    String createFilePath = loadBigPictureResource(context, bigPicPath, messageId, MAX_PIC_SIZE);
                    if (!TextUtils.isEmpty(createFilePath)) {
                        localBigPicPath = createFilePath;
                    } else {
                        Logger.ww(TAG, "Get network picture failed, show basic notification only.");
                    }
                } else {
                    // 用户传入指定的本地图片路径。
                    String developerPicPath = FileUtils.getDirectoryBigPicPath(context, bigPicPath);
                    if (!TextUtils.isEmpty(developerPicPath)) {
                        localBigPicPath = developerPicPath;
                    } else {
                        Logger.ww(TAG, "Get developer picture failed, show basic notification only.");
                    }
                }
            }
        }catch (Throwable t){
            Logger.w(TAG, "handle big picture failed, " + t.getMessage());
        }

        return localBigPicPath;
    }

    private static String loadBigPictureResource(Context context, String url, String msgId, int iconMaxSize) {
        if (FileUtils.checkValidImageUrl(url)) {//支持带参数图片资源下载
            Logger.i(TAG, "The url is a picture resources.");

            String fileName = msgId + FileUtils.getFileFormatFromUrl(url);
            String filePath = FileUtils.getDirectoryRichPush(context, msgId) + fileName;
            Logger.i(TAG, "picture notification resource path: " + filePath);

            byte[] picBytes = HttpManager.httpGet(url, 3, 5000, 1, iconMaxSize);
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

    private void handleMessage(Bundle bundle) {
        bundle.putByte(FCMPushManager.KEY_PLATFORM, FCMPushHelper.PLATFORM_FCM);
        FCMPushManager.sendActionByJCore(this, bundle, FCMPushManager.ACTION_PLUGIN_PALTFORM_ON_MESSAGING);
    }

    @Override
    public void onDeletedMessages() {
        Logger.dd(TAG, "onDeletedMessages is called");
        super.onDeletedMessages();
    }

    @Override
    public void onMessageSent(String s) {
        Logger.dd(TAG, "onMessageSent is called " + String.valueOf(s));
        super.onMessageSent(s);
    }

    @Override
    public void onSendError(String s, Exception e) {
        Logger.dd(TAG, "onSendError is called:" + e);
        super.onSendError(s, e);
    }

    static class FcmNotificationHelper extends JRunnable {

        private Context mContext;
        private Bundle mBundle;
        private RemoteMessage.Notification mNotification;

        FcmNotificationHelper(Context context, Bundle bundle, RemoteMessage.Notification notification){
            this.mContext = context;
            this.mBundle = bundle;
            this.mNotification = notification;
            this.mName = "FcmNotificationHelper";
        }

        @Override
        public void JRun() {
            Logger.d(TAG, "handle fcm notification by major thread, context: " + mContext);
            if(null != mContext) {
                handleNotification(mContext, mBundle, mNotification);
            }
        }
    }

    private static class ImportanceV {

        public static final String KEY_NOTI_PRIORITY = "n_priority";
        public static final String KEY_NOTI_IMPORTANCE = "n_importance";
        private static final int NOT_IMPORTANCE = -1;
        private static final Map<String,String> IMPORTANCE_MAP = new HashMap<>();
        private interface Manufacturer {
            String XIAOMI = "xiaomi";
            String BLACKSHARK = "blackshark";

            String HUAWEI = "huawei";
            String HONOR = "honor";

            String MEIZU = "meizu";

            String OPPO = "oppo";
            String REALME = "realme";
            String ONEPLUS = "oneplus";

            String VIVO = "vivo";

            String GOOGLE = "google";
        }
        static {
//        "n_importance":{//android 系统支持的//jpush 5.0.7
//                    "hw":3,//huawei厂商有限制时匹配n_category值映射，没有限制请不要携带下发
//                    "fc":3,//fcm厂商有限制时匹配n_category值映射，没有限制请不要携带下发
//                    "hn":3,//honor厂商有限制时匹配n_category值映射，没有限制请不要携带下发
//                    "mz":3,//meizu厂商有限制时匹配n_category值映射，没有限制请不要携带下发
//                    "op":3,//oppo厂商有限制时匹配n_category值映射，没有限制请不要携带下发
//                    "vi":3,//vivo厂商有限制时匹配n_category值映射，没有限制请不要携带下发
//                    "xm":3,//xiaomi厂商有限制时匹配n_category值映射，没有限制请不要携带下发
//        }
            IMPORTANCE_MAP.put(Manufacturer.GOOGLE,"fc");
            IMPORTANCE_MAP.put(Manufacturer.HUAWEI,"hw");
            IMPORTANCE_MAP.put(Manufacturer.HONOR,"hn");
            IMPORTANCE_MAP.put(Manufacturer.MEIZU,"mz");
            IMPORTANCE_MAP.put(Manufacturer.VIVO,"vi");

            IMPORTANCE_MAP.put(Manufacturer.OPPO,"op");
            IMPORTANCE_MAP.put(Manufacturer.REALME,"op");
            IMPORTANCE_MAP.put(Manufacturer.ONEPLUS,"op");

            IMPORTANCE_MAP.put(Manufacturer.XIAOMI,"xm");
            IMPORTANCE_MAP.put(Manufacturer.BLACKSHARK,"xm");
        }

        public static int getPriority(JSONObject jsonObject) {
            int priority = jsonObject.optInt(KEY_NOTI_PRIORITY, 0);
            int notificationImportance = getNotificationImportance(jsonObject);
            if (NOT_IMPORTANCE == notificationImportance) {
                return priority;
            } else {
                int priorityImpor = getPriority(notificationImportance);
                if (priority > priorityImpor) {
                    return priorityImpor;
                } else {
                    return priority;
                }
            }
        }

        private static int getNotificationImportance(JSONObject jsonObject) {
            JSONObject optJSONObject = jsonObject.optJSONObject(KEY_NOTI_IMPORTANCE);
            if (null != optJSONObject) {
                String manufacturer = Build.MANUFACTURER;
                if (null == manufacturer) {
                    return NOT_IMPORTANCE;
                }
                manufacturer = manufacturer.toLowerCase();
                String key = IMPORTANCE_MAP.get(manufacturer);
                if (null != key) {
                    int im_v = optJSONObject.optInt(key, NOT_IMPORTANCE);
                    Logger.d(TAG, "im_v:" + im_v);
                    return im_v;
                }
            }
            return NOT_IMPORTANCE;
        }
        private static int getPriority(int importance) {
            switch (importance) {
                case 0:
                case 1:
                    return -2;   //IMPORTANCE_MIN        Low     no sound or visual interruption
                case 2:
                    return -1;   //IMPORTANCE_LOW        Medium  no sound
                case 3:
                default:
                    return 0;   //IMPORTANCE_DEFAULT    High     make sound
                case 4:
                case 5:
                    return 1;   //IMPORTANCE_HIGH       Urgent   make sound and pop on screen
            }
        }

    }

}
