package cn.jpush.android.notification;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationChannelGroup;
import android.app.NotificationManager;
import android.content.Context;
import android.net.Uri;
import android.os.Build;
import android.text.TextUtils;

import java.util.Locale;

import cn.jpush.android.helper.Logger;
import cn.jpush.android.util.AndroidUtil;

public class ChannelHelper {
    private static final String TAG = "ChannelHelper";
    public static final String DEFAULT_NOTI_CHANNEL_ID_PRE = "JPush";
    private static final String DEFAULT_NOTI_CHANNEL_NAME = "Notification";
    private static final String DEFAULT_NOTI_CHANNEL_GROUP_ID = "JIGUANG_CHANNEL_GROUP";


    //创建
    public static void prepareAllDefaultChannel(Context context){
        prepareNotificationChannel(context, -1, 0);
        prepareNotificationChannel(context,  0, 7);
    }

    private static NotificationChannel findChannelWithId(Context context, ChannelInfo info){
        try {
            if (Build.VERSION.SDK_INT < 26){
                return null;
            }
            if (null ==  info){
                return null;
            }
            String channelId =  info.channelId;
            if (!TextUtils.isEmpty(channelId)) {
                NotificationManager nm = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
                NotificationChannel notificationChannel = (nm != null) ? nm.getNotificationChannel(channelId) : null;
                if (notificationChannel != null) {
                    if (info.hasImportance) {
                        int importance = getImportance(info.priority);
                        notificationChannel.setImportance(importance);
                        Logger.dd(TAG,"channel has created: "+channelId + ",set importance:" + importance);
                    }
                    Logger.dd(TAG,"channel has created: "+channelId);
                    return notificationChannel;
                }else{
                    //如果开发者本地未创建对应的channelID,则使用sdk自动生成的。
                    Logger.dd(TAG,"not found channed id from user set,will use sdk default channel ID");
                }
            }
        } catch (Throwable e){
            Logger.e(TAG, "config channelID error,will use sdk default channel ID:" + e);
        }
        return null;
    }

    //由于channel获取不到是否开启了声音，因此分辨不出默认铃声，和无声音的channel，会导致遍历找错。因此弃用这种方式
//    private static NotificationChannel findChannelWithInfo(Context context, Uri uri, int importance, int defaults){
//        try {
//            if (Build.VERSION.SDK_INT < 26){
//                return null;
//            }
//            NotificationManager nm = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
//            List<NotificationChannel> list = nm != null ? nm.getNotificationChannels() : null;
//            if (list != null){
//                for (NotificationChannel channel : list) {
//                    if (channel.getImportance() != importance){
//                        continue;
//                    }
//                    if (uri != null && !uri.equals(channel.getSound())){    //TODO 默认非默认还需要校验下
//                        continue;
//                    }
//                    if (uri == null && channel.getSound() != null){
//                        continue;
//                    }
//
//                    boolean defaultSound = (defaults & Notification.DEFAULT_SOUND) != 0;
//                    if (defaultSound && channel.getSound() != null){
//                        continue;
//                    }
//
//                    boolean hasLights = (defaults & Notification.DEFAULT_LIGHTS) != 0;
//                    if (channel.shouldShowLights() != hasLights){
//                        continue;
//                    }
//                    boolean hasVibrate = (defaults & Notification.DEFAULT_VIBRATE) != 0;
//                    if (channel.shouldVibrate() != hasVibrate){
//                        continue;
//                    }
//                    Logger.d(TAG, "found channel=" + channel.getId() + " has this sound=" + uri);
//                    return channel;
//                }
//            }
//        } catch (Throwable e){
//            Logger.w(TAG, "find channel with sound e:" + e);
//        }
//        return null;
//    }

    /**
     * 根据各种情况重置属性
     * 1. 静默时间只用静默的channel
     * 2. 指定了channelId，用指定的channel
     * 3. 压缩可能性，只留1_0,2_0,3_1~7,4_1~7
     * 4. 有自定义声音的，寻找是否有现成的
     */
    public static void fixChannel(Context context, ChannelInfo info){

        //静默时间，只用静默channel
        if (NotificationHelper.isInSilencePushTime(context)) {
            Logger.d(TAG, "in silence push time,change defaults to 0");
            info.channelId = "";
            info.defaults = 0;
            info.sound = null;
        } else if (Build.VERSION.SDK_INT >= 26){
            //寻找对应channelId的channel
            NotificationChannel channel = findChannelWithId(context, info);
            if (channel != null){
                info.channelId = channel.getId();
                info.channelName = channel.getName();
                info.importance = channel.getImportance();
                info.priority = getPriority(info.importance);
                info.soundUri = channel.getSound();
                if (info.soundUri != null){
                    info.sound = info.soundUri.getPath();
                }
                info.found = true;
                return;
            }
        }

        if (info.priority == -2 || info.priority == -1) {
            info.defaults = 0;   //priority为-2和-1时，无法开启声音、震动、led灯，因此直接default直接设置为0
            info.sound = null;
        } else if (info.priority >= 0 && info.defaults == 0 && TextUtils.isEmpty(info.sound)) {
            info.priority = -1;  //如果无声音、震动、led灯，可以直接改成priority为-1
        }
        info.defaults &= 7;   //只取后三位，避免出现-1和7这样的多种值
        if (info.priority == 2){
            info.priority = 1;
        }
        //上面的做法是为了精简通道数量

        info.importance = getImportance(info.priority);
        info.priority = getPriority(info.importance);
        info.soundUri = NotificationHelper.findUri(context, info.sound);
        if (info.soundUri != null){
            info.defaults = info.defaults & ~Notification.DEFAULT_SOUND;
        } else {
            info.sound = null;
        }
        //以上为了对齐属性

        if (TextUtils.isEmpty(info.channelId)) { //未指定channelid的，根据属性推导出channelid，尝试查找是否有
            info.channelId = generateChannelId(info);
            //寻找预期的channel
            if (Build.VERSION.SDK_INT >= 26){
                NotificationChannel channel = findChannelWithId(context, info);
                if (channel != null){
                    info.channelId = channel.getId();
                    info.channelName = channel.getName();
                    info.found = true;
                    return;
                }
            }
        }

        if (TextUtils.isEmpty(info.channelName)) {
            if ("KG_channel_normal".equals(info.channelId) && "com.tencent.karaoke".equals(context.getPackageName())){
                info.channelName = "普通_K歌";
            }else {
                info.channelName = getChannelNameByPriority(context, info.priority);
            }
        }
        Logger.d(TAG,"create channelId:"+ info.channelId+",channelName:"+ info.channelName + ",soundUri:" + info.soundUri+ ",importance:"+info.importance + ", hasImportance:" + info.hasImportance);
        info.found = createNotificationChannel(context, info.channelId, info.channelName, info.importance, info.defaults, info.soundUri, info.hasImportance);
    }

    private static String generateChannelId(ChannelInfo info){
        String channelId = DEFAULT_NOTI_CHANNEL_ID_PRE + "_" + info.importance + "_" + info.defaults;
        if (info.soundUri != null){
            channelId = channelId + "_" + info.sound;
        }
        return channelId;
    }

    public static class ChannelInfo{
        public String channelId;
        public CharSequence channelName;
        public int priority;
        public int importance;
        public boolean hasImportance;
        public int defaults;
        public String sound;
        public Uri soundUri;

        public boolean found;

        public ChannelInfo(String channelId, CharSequence channelName, int priority, int defaults, String sound, int importance) {
            this.channelId = channelId;
            this.channelName = channelName;
            this.priority = priority;
            this.defaults = defaults;
            this.sound = sound;
            this.importance = importance;
            this.hasImportance = -1 != this.importance;
        }
    }


    public static void fixChannel(Context context, Notification.Builder builder, String channelId, CharSequence channelName, int priority, int defaults, String sound, int importance) {
        ChannelHelper.ChannelInfo channelInfo = new ChannelHelper.ChannelInfo(channelId, channelName,
                priority, defaults, sound, importance);
        fixChannel(context, channelInfo);
        NotificationHelper.modifyNotification(context,builder, channelInfo);
    }

    public static void fixNoti(Context context, Notification notification, String channelId, CharSequence channelName, int priority, int defaults, String sound, int importance){
        ChannelHelper.ChannelInfo channelInfo = new ChannelHelper.ChannelInfo(channelId, channelName,
                priority, defaults, sound, importance);
        fixChannel(context, channelInfo);
        NotificationHelper.modifyNotification(notification, channelInfo);
    }


    private static String getChannelNameByPriority(Context context,int priority) {
        //判断语言增加中英文适配
        String name;
        switch (priority) {
            case Notification.PRIORITY_MIN: //静默推送
                name = "MIN";
                break;
            case Notification.PRIORITY_LOW: //状态栏会一闪而过
                name =  "LOW";
                break;
            case Notification.PRIORITY_HIGH:    //会弹浮窗
            case Notification.PRIORITY_MAX:
                name = "HIGH";
                break;
            case Notification.PRIORITY_DEFAULT: //默认的
            default:
                name =  "DEFAULT";
                break;
        }
        String channelName = "";
        try{
            String stringName = "jg_channel_name_p_"+name.toLowerCase();
            int resId = context.getResources().getIdentifier(stringName, "string", context.getPackageName());
            if(resId!=0){
                channelName = context.getResources().getString(resId);
                Logger.dd(TAG,"found "+channelName+" from resource by name:"+stringName);
            }else{
                Logger.dd(TAG,"not found string value from resource by name:"+stringName);
            }
        }catch (Throwable throwable){
            Logger.ww(TAG,"get resource channel ID failed:"+throwable.getMessage());
        }
        if (!TextUtils.isEmpty(channelName)) {
            return channelName;
        }
        boolean isZh = true;
        try {
            Locale locale = Locale.getDefault();
            String language = locale.getLanguage();
            isZh = language.contains("zh");
        }catch (Throwable throwable){
            Logger.ww(TAG,"get language failed:"+throwable.getMessage());
        }
        switch (priority){
            case Notification.PRIORITY_MIN:
            case Notification.PRIORITY_LOW:
                name = isZh?"不重要":"LOW";
                break;
            case Notification.PRIORITY_HIGH:
            case Notification.PRIORITY_MAX:
                name = isZh?"重要":"HIGH";
                break;
            case Notification.PRIORITY_DEFAULT:
            default:
                name =  isZh?"普通":"NORMAL";   //IMPORTANCE_DEFAULT    High     make sound
                break;
        }

        return name;

    }

    public static int getImportance(int priority) {
        switch (priority) {
            case Notification.PRIORITY_MIN:
                return 1;   //IMPORTANCE_MIN        Low     no sound or visual interruption
            case Notification.PRIORITY_LOW:
                return 2;   //IMPORTANCE_LOW        Medium  no sound
            case Notification.PRIORITY_DEFAULT:
            default:
                return 3;   //IMPORTANCE_DEFAULT    High     make sound
            case Notification.PRIORITY_HIGH:
            case Notification.PRIORITY_MAX:
                return 4;   //IMPORTANCE_HIGH       Urgent   make sound and pop on screen
        }
    }

    public static int getPriority(int importance) {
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


    private static String prepareNotificationChannel(Context context, int priority, int defaults) {
        int importance = getImportance(priority);
        String channelId = DEFAULT_NOTI_CHANNEL_ID_PRE + "_" + importance + "_" + defaults;
        String channelName = getChannelNameByPriority(context, priority);

        Logger.d(TAG,"channelId:"+channelId+",channelName:"+channelName+",importance:"+importance);

        if (createNotificationChannel(context, channelId, channelName, importance, defaults, null, false)){
            return channelId;
        } else {
            return "";
        }
    }

    /**
     * 兼容Android 8.0 notificationChannel
     */
    private static boolean createNotificationChannel(Context context, String channelId, CharSequence channelName, int importance, int notificationAlertType, Uri soundUri, boolean hasImportance) {
        if (Build.VERSION.SDK_INT < 26 || context.getApplicationInfo().targetSdkVersion < 26) {
            Logger.d(TAG, "sdkversion < 26, no need use notificationChannel!");
            return false;
        }
        try {
            NotificationManager nm = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm == null) {
                Logger.ee(TAG, "NotificationManager is null!");
                return false;
            }
            Logger.dd(TAG, "prepare NotificationChannel, channelId=" + channelId + "");
            try{
                NotificationChannel notificationChannel = nm.getNotificationChannel(channelId);
                if(notificationChannel!=null){
                    notificationChannel.setName(channelName);
                    if (hasImportance) {
                        notificationChannel.setImportance(importance);
                        Logger.dd(TAG,"prepare NotificationChannel, channelId: "+channelId + "set importance:" + importance);
                    }
                    nm.createNotificationChannel(notificationChannel);
                    return true;
                }
            }catch (Throwable throwable){
                Logger.w(TAG,"check channelID failed:"+throwable.getMessage());
            }

            NotificationChannel notificationChannel = new NotificationChannel(channelId, channelName, importance);
            try {
                boolean createGroup = true;
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    NotificationChannelGroup notificationChannelGroup = nm.getNotificationChannelGroup(DEFAULT_NOTI_CHANNEL_GROUP_ID);
                    if (notificationChannelGroup != null) {
                        createGroup = false;
                    }
                }
                if (createGroup) {
                    NotificationChannelGroup notificationChannelGroup = new NotificationChannelGroup(DEFAULT_NOTI_CHANNEL_GROUP_ID, AndroidUtil.getAppName(context));
                    nm.createNotificationChannelGroup(notificationChannelGroup);
                }
                notificationChannel.setGroup(DEFAULT_NOTI_CHANNEL_GROUP_ID);
            } catch (Throwable throwable) {
                Logger.ww(TAG, "config channel group failed:" + throwable.getMessage());
            }
            try {
                boolean enableLights = (notificationAlertType & Notification.DEFAULT_LIGHTS) != 0;
                notificationChannel.enableLights(enableLights);
            } catch (Throwable throwable) {
                Logger.ww(TAG, "enableLights fail:" + throwable);
            }
            try {
                //enable vibrate
                boolean enableVibrate = (notificationAlertType & Notification.DEFAULT_VIBRATE) != 0;
                notificationChannel.enableVibration(enableVibrate);
            } catch (Throwable throwable) {
                Logger.ww(TAG, "enableVibration fail:" + throwable);
            }
            try {
                //fix sound
                if (soundUri != null){
                    notificationChannel.setSound(soundUri, null);
                } else {
                    boolean defaultSound = (notificationAlertType & Notification.DEFAULT_SOUND) != 0;
                    if (!defaultSound){
                        notificationChannel.setSound(null, null);
                    }
                }
            } catch (Throwable throwable) {
                Logger.ww(TAG, "setSound fail:" + throwable);
            }

            nm.createNotificationChannel(notificationChannel);
            return true;
        } catch (Throwable e) {
            Logger.ee(TAG, "new NotificationChannel fail:" + e);
        }

        return false;
    }
}
