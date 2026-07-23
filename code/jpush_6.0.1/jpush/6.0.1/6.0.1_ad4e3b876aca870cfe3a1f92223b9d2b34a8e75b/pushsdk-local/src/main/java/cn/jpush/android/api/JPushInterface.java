package cn.jpush.android.api;

import android.app.Activity;
import android.app.NotificationManager;
import android.content.Context;
import android.os.Bundle;
import android.text.TextUtils;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import cn.jiguang.api.JCoreInterface;
import cn.jiguang.api.JCoreManager;
import cn.jiguang.internal.JConstants;
import cn.jpush.android.BuildConfig;
import cn.jpush.android.briage.JPushActionConstants;
import cn.jpush.android.briage.JPushGobal;
import cn.jpush.android.cache.PushConfig;
import cn.jpush.android.data.JPushConfig;
import cn.jpush.android.data.JPushCollectControl;
import cn.jpush.android.data.JPushLocalNotification;
import cn.jpush.android.helper.JCoreHelper;
import cn.jpush.android.helper.JPushDispacthAction;
import cn.jpush.android.helper.JPushReportHelper;
import cn.jpush.android.helper.Logger;
import cn.jpush.android.helper.MobileNumberHelper;
import cn.jpush.android.helper.ReportStateCode;
import cn.jpush.android.local.ActionHelper;
import cn.jpush.android.local.JPushConstants;
import cn.jpush.android.localnotify.LocalNotificationHelper;
import cn.jpush.android.notification.NotificationHelper;
import cn.jpush.android.tagalias.TagAliasHelper;
import cn.jpush.android.util.AndroidUtil;

import static cn.jpush.android.briage.JPushActionConstants.TAGALIAS.ACTION_TYPE_ADD;
import static cn.jpush.android.briage.JPushActionConstants.TAGALIAS.ACTION_TYPE_CLEAN;
import static cn.jpush.android.briage.JPushActionConstants.TAGALIAS.ACTION_TYPE_DEFAULT;
import static cn.jpush.android.briage.JPushActionConstants.TAGALIAS.ACTION_TYPE_DEL;
import static cn.jpush.android.briage.JPushActionConstants.TAGALIAS.ACTION_TYPE_GET;
import static cn.jpush.android.briage.JPushActionConstants.TAGALIAS.ACTION_TYPE_SET;
import static cn.jpush.android.briage.JPushActionConstants.TAGALIAS.ACTION_TYPE_VALIDE;
import static cn.jpush.android.briage.JPushActionConstants.TAGALIAS.PROTO_TYPE_ALIAS;
import static cn.jpush.android.briage.JPushActionConstants.TAGALIAS.PROTO_TYPE_DEFAULT;
import static cn.jpush.android.briage.JPushActionConstants.TAGALIAS.PROTO_TYPE_PROS;
import static cn.jpush.android.briage.JPushActionConstants.TAGALIAS.PROTO_TYPE_TAG;

/**
 * Main API class for developers
 */
public class JPushInterface {
    private static final String TAG = "JPushInterface";
    public static final String PUSH_MESSAGE_PERMISSION_POSTFIX = ".permission.JPUSH_MESSAGE";

    public static final String ACTION_CONNECTION_CHANGE = "cn.jpush.android.intent.CONNECTION";
    public static final String ACTION_REGISTRATION_ID = "cn.jpush.android.intent.REGISTRATION";
    public static final String ACTION_MESSAGE_RECEIVED = "cn.jpush.android.intent.MESSAGE_RECEIVED";
    public static final String ACTION_NOTIFICATION_RECEIVED = "cn.jpush.android.intent.NOTIFICATION_RECEIVED";
    public static final String ACTION_NOTIFICATION_OPENED = "cn.jpush.android.intent.NOTIFICATION_OPENED";
    public static final String ACTION_NOTIFICATION_CLICK_ACTION = "cn.jpush.android.intent.NOTIFICATION_CLICK_ACTION";
    public static final String ACTION_NOTIFICATION_CLICK_ACTION_PROXY = "cn.jpush.android.intent.NOTIFICATION_CLICK_ACTION_PROXY";
    public static final String ACTION_NOTIFICATION_RECEIVED_PROXY = "cn.jpush.android.intent.NOTIFICATION_RECEIVED_PROXY";

    /** 应用内消息 START ***********/
    public static final String ACTION_IN_APP_MSG_SHOW = "cn.jpush.android.intent.IN_APP_MSG_SHOW";
    public static final String ACTION_IN_APP_MSG_CLICK = "cn.jpush.android.intent.IN_APP_MSG_CLICK";
    /*** 应用内消息 END ***********/

    public static final String EXTRA_CONNECTION_CHANGE = "cn.jpush.android.CONNECTION_CHANGE";
    public static final String EXTRA_REGISTRATION_ID = "cn.jpush.android.REGISTRATION_ID";
    public static final String EXTRA_APP_KEY = "cn.jpush.android.APPKEY";
    public static final String EXTRA_NOTIFICATION_DEVELOPER_ARG0 = "cn.jpush.android.NOTIFICATION_DEVELOPER_ARG0";
    public static final String EXTRA_NOTIFICATION_TITLE = "cn.jpush.android.NOTIFICATION_CONTENT_TITLE";
    public static final String EXTRA_NOTIFICATION_URL = "cn.jpush.android.NOTIFICATION_URL";


    public static final String EXTRA_PUSH_ID = "cn.jpush.android.PUSH_ID";
    public static final String EXTRA_MSG_ID = "cn.jpush.android.MSG_ID";
    public static final String EXTRA_NOTI_TYPE = "cn.jpush.android.NOTIFICATION_TYPE";
    public static final String EXTRA_ALERT = "cn.jpush.android.ALERT";
    public static final String EXTRA_ALERT_TYPE = "cn.jpush.android.ALERT_TYPE";
    public static final String EXTRA_MESSAGE = "cn.jpush.android.MESSAGE";
    public static final String EXTRA_CONTENT_TYPE = "cn.jpush.android.CONTENT_TYPE";
    public static final String EXTRA_TITLE = "cn.jpush.android.TITLE";
    public static final String EXTRA_BIG_TEXT = "cn.jpush.android.BIG_TEXT";
    public static final String EXTRA_INBOX = "cn.jpush.android.INBOX";
    public static final String EXTRA_BIG_PIC_PATH = "cn.jpush.android.BIG_PIC_PATH";
    public static final String EXTRA_EXTRA = "cn.jpush.android.EXTRA";
    public static final String EXTRA_NOTI_PRIORITY = "cn.jpush.android.NOTI_PRIORITY";
    public static final String EXTRA_NOTI_IMPORTANCE = "cn.jpush.android.NOTI_IMPORTANCE";
    public static final String EXTRA_NOTI_CATEGORY = "cn.jpush.android.NOTI_CATEGORY";
    public static final String EXTRA_NOTIFICATION_ID = "cn.jpush.android.NOTIFICATION_ID";
    public static final String EXTRA_NOTIFICATION_ACTION_EXTRA = "cn.jpush.android.NOTIFIACATION_ACTION_EXTRA";
    public static final String EXTRA_NOTIFICATION_SMALL_ICON = "cn.jpush.android.NOTIFICATION_SMALL_ICON";
    public static final String EXTRA_NOTIFICATION_LARGET_ICON = "cn.jpush.android.NOTIFICATION_LARGE_ICON";
    public static final String EXTRA_ACTIVITY_PARAM = "cn.jpush.android.ACTIVITY_PARAM";
    public static final String EXTRA_TYPE_PLATFORM = "cn.jpush.android.TYPE_PLATFORM";

    public static final String EXTRA_RICHPUSH_FILE_PATH = "cn.jpush.android.FILE_PATH";
    public static final String EXTRA_RICHPUSH_FILE_TYPE = "cn.jpush.android.FILE_TYPE";
    public static final String EXTRA_RICHPUSH_HTML_PATH = "cn.jpush.android.HTML_PATH";
    public static final String EXTRA_RICHPUSH_HTML_RES = "cn.jpush.android.HTML_RES";

    public static final String EXTRA_STATUS = "cn.jpush.android.STATUS";

    public static  int DEFAULT_NOTIFICATION_NUM = BuildConfig.DEFAULT_NOTIFICATION_NUM;
    private static final String PUSH_TIME = "0123456_0^23";
    private static final Integer DEFAULT_NOTIFICATION_ID = 0;
    private static final int CFG_SESSION_TIMEOUT = 1000 * 10;
    public static final String ACTION_RICHPUSH_CALLBACK = "cn.jpush.android.intent.ACTION_RICHPUSH_CALLBACK";

    static {
        //TODO::如果init接口在某个service或者activity则会出问题
        JCoreManager.addDispatchAction(JPushGobal.SDK_TYPE, JPushDispacthAction.class.getName());
        JPushConstants.addActivityLifeCallback();
    }
    /**
     * Start JPush Service
     *
     * Normally you can call this API from the main entrance of your application
     *
     *
     * @param context Android application context
     */
    public static void init(Context context) {
        Logger.ki(TAG, "action:init - jpush, SdkVersion:" + JPushConstants.SDK_VERSION_NAME +
                ", build id:" + JPushConstants.BUILD_ID+", build type:"+(JPushConstants.IG?"google play":"release") +
                ", hash:" + JPushConstants.GIT_COMMIT_HASH);

        checkContext(context);
        boolean validManifest = AndroidUtil.checkValidManifest(context);
        if(!validManifest){
            return;
        }
        Logger.kd(TAG, "check config suceess!!! ");
        JPushConstants.init(context);
        JCoreHelper.initSdkType(context);
        JCoreHelper.runActionWithService(context, JPushGobal.SDK_TYPE, JPushActionConstants.ACTION.ACTION_INIT,null);
   }
    public static void init(Context context, JPushConfig config) {
        Logger.ki(TAG, "action:init - jpush, SdkVersion:" + JPushConstants.SDK_VERSION_NAME +
                ", build id:" + JPushConstants.BUILD_ID+", build type:"+(JPushConstants.IG?"google play":"release") +
                ", hash:" + JPushConstants.GIT_COMMIT_HASH);
        checkContext(context);

        boolean validManifest = AndroidUtil.checkValidManifest(context);
        if(!validManifest){
            return;
        }
        Logger.kd(TAG, "check config suceess!!!");
        if(config==null){
            Logger.kw(TAG, "JPushConfig is null, return");
            return;
        }
        JPushConstants.init(context);
        Bundle bundle=new Bundle();
        bundle.putSerializable("config",config);
        if(!TextUtils.isEmpty(config.getjAppKey())){
            JCoreHelper.registerSdkType(context,config.getjAppKey());
        } else {
            JCoreHelper.initSdkType(context);
            Logger.kw(TAG, "init  initSdkType");
        }
        ActionHelper.getInstance().doSingleAction(context,JPushActionConstants.ThirdPush.ACTION_THIRD_INIT,bundle);
        JCoreHelper.runActionWithService(context, JPushGobal.SDK_TYPE, JPushActionConstants.ACTION.ACTION_INIT,bundle);
   }

    /**
     * 数据采集控制接口
     * @param context
     * @param control
     */
    public static void setCollectControl(Context context, JPushCollectControl control) {
        checkContext(context);
        try {
            if (control != null) {
                Bundle bundle = new Bundle();
                bundle.putIntegerArrayList("enable_c_c", control.getEnableDatas());
                bundle.putIntegerArrayList("disable_c_c", control.getDisableDatas());
                JCoreManager.onEvent(context, JPushGobal.SDK_TYPE, 111, null, bundle);
            }
        } catch (Throwable throwable) {

        }
    }
    public static void setNotificationCallBackEnable(Context context,boolean isEnable) {
        Logger.dd(TAG, "setNotificationCallBackEnable");
       checkContext(context);
        try{
            PushConfig.setNotificationCallBackEnable(context,isEnable);
            Bundle bundle = new Bundle();
            bundle.putBoolean(JPushActionConstants.ACTION.KEY.ENABLE, isEnable);
            JCoreHelper.runActionWithService(context, JPushGobal.SDK_TYPE, JPushActionConstants.ACTION.ACTION_ENABLE_NOTIFICATION_CALL_BACK,bundle);
        }catch (Throwable t){
        }
    }
    public static void resumePush(Context context) {
        Logger.kd(TAG, "action:resumePush");
        checkContext(context);
        JCoreHelper.runActionWithService(context, JPushGobal.SDK_TYPE, JPushActionConstants.ACTION.ACTION_RESUME,null);
    }

    public static void stopPush(Context context) {
        Logger.kd(TAG, "action:stopPush");
        checkContext(context);
        JCoreHelper.runActionWithService(context, JPushGobal.SDK_TYPE, JPushActionConstants.ACTION.ACTION_STOP,null);
    }

    /**
     * @deprecated
     * @see getPushStatus
     * @param context
     * @return
     */
    public static boolean isPushStopped(Context context) {
        checkContext(context);
        JCoreHelper.runActionWithService(context, JPushGobal.SDK_TYPE, JPushActionConstants.ACTION.ACTION_CHECK_STATE,null);
        return PushConfig.isStoped(context,true);
    }

    public static void getPushStatus(Context context) {
        Logger.kd(TAG, "action:getPushStatus");
        checkContext(context);
        JCoreHelper.runActionWithService(context, JPushGobal.SDK_TYPE, JPushActionConstants.ACTION.ACTION_GET_PUSH_STATUS,null);
    }

    /**
     * Set whether the SDK is in debug mode
     * If true, SDK will output log, otherwise will not.
     * 应该在初始化 JPush 的代码后调用。不会记住状态到存储里。
     *
     * @param debug
     */
    public static void setDebugMode(boolean debug) {
        JCoreManager.setDebugMode(debug);
    }

    /**
     * 设置channel
     * 优先使用这里设置的，其次使用manifest里配置的
     */
    public static void setChannel(Context context, String channel){
        JCoreHelper.setChannel(context,channel);
    }


    public static void setPushTime(Context context, Set<Integer> weekDays, int startHour, int endHour){
        checkContext(context);
        if (!AndroidUtil.isConnected(context)) {
            Logger.dd(TAG, "检测到当前没有网络。此动作将在有网络时自动继续执行。");
        }
        if (null == weekDays){
            Bundle bundle = new Bundle();
            bundle.putString(JPushActionConstants.ACTION.KEY.PUSH_TIME,PUSH_TIME);
            JCoreHelper.runActionWithService(context, JPushGobal.SDK_TYPE, JPushActionConstants.ACTION.ACTION_SET_PUST_TIME,bundle);
            return;
        }
        if (weekDays.size() == 0 || weekDays.isEmpty()) {
            JCoreHelper.runActionWithService(context, JPushGobal.SDK_TYPE, JPushActionConstants.ACTION.ACTION_DISABLE_PUSH,null);
            return;
        }
        if (startHour > endHour) {
            Logger.ee(TAG, "Invalid time format - startHour should less than endHour" );
            return;
        }
        StringBuilder pushtime = new StringBuilder();
        for (Integer day : weekDays) {
            if(day > 6 || day < 0 ){
                Logger.ee(TAG, "Invalid day format - " + day);
                return;
            }
            pushtime.append(day);

        }
        pushtime.append("_");
        pushtime.append(startHour);
        pushtime.append("^");
        pushtime.append(endHour);
        Bundle bundle = new Bundle();
        bundle.putString(JPushActionConstants.ACTION.KEY.PUSH_TIME,pushtime.toString());
        JCoreHelper.runActionWithService(context, JPushGobal.SDK_TYPE, JPushActionConstants.ACTION.ACTION_SET_PUST_TIME,bundle);

    }


    public static void setSilenceTime(Context context, int startHour, int startMinute, int endHour, int endMinute) {
        checkContext(context);
        if (startHour < 0 || startMinute < 0 || endHour < 0 || endMinute < 0 || startMinute > 59 || endMinute > 59 || endHour > 23 || startHour > 23) {
            Logger.ee(TAG, "Invalid parameter format, startHour and endHour should between 0 ~ 23, startMins and endMins should between 0 ~ 59. " );
            return;
        }
        if (startHour == 0 && startMinute == 0 && endHour == 0 && endMinute == 0) {
            Bundle bundle = new Bundle();
            bundle.putString(JPushActionConstants.ACTION.KEY.PUSH_TIME,"");
            JCoreHelper.runActionWithService(context, JPushGobal.SDK_TYPE, JPushActionConstants.ACTION.ACTION_SET_SILENCE_TIME,bundle);
            Logger.dd(TAG, "Remove the silence time!" );
            return;
        }
//    	if (startHour == endHour &&  startMinute > endMinute) {
//    		Logger.ee(TAG, "Invalid time format - startTime should less than endTime" );
//    		return;
//    	}
        JSONObject timeJson = new JSONObject();
        try {
            timeJson.put(JPushActionConstants.ACTION.KEY.START_HOUR, startHour);
            timeJson.put(JPushActionConstants.ACTION.KEY.START_MINS, startMinute);
            timeJson.put(JPushActionConstants.ACTION.KEY.END_HOUR, endHour);
            timeJson.put(JPushActionConstants.ACTION.KEY.END_MINS, endMinute);
            Bundle bundle = new Bundle();
            bundle.putString(JPushActionConstants.ACTION.KEY.PUSH_TIME,timeJson.toString());
            JCoreHelper.runActionWithService(context, JPushGobal.SDK_TYPE, JPushActionConstants.ACTION.ACTION_SET_SILENCE_TIME,bundle);
        } catch (JSONException e) {
        }
    }


    /**
     * 获取 JPush 内部的注册ID。
     *
     * 注册ID 是 JPush 对这个设备的唯一标识。开发者应用可以把这个 ID 保存到自己的服务器，使用这个 ID ：
     * 1. 向该设备推送消息；
     * 2. 变更 tag,alias 设备等。
     *
     * @param context
     * @return String "" if not exist.
     */
    public static String getRegistrationID(Context context){
        checkContext(context);
        JCoreHelper.runActionWithService(context, JPushGobal.SDK_TYPE, JPushActionConstants.ACTION.ACTION_GET_REGISTION_ID,null);
        return JCoreHelper.getRegistrationID(context);
    }

    private static void checkContext(Context context)  {
        if (null == context) {
            throw new IllegalArgumentException("NULL context");
        }
        JPushConstants.mApplicationContext = context.getApplicationContext();
//        CommonConfigs.init(context);
        //JPush.init(context);
    }

    /**
     * JPush 考虑 Android 设备上各种设备标识的不靠谱性，综合多种因素，自己维护一个用户设备ID。
     *
     * 这个方案可以规避多种问题：
     * 1）设备无 IMEI或者大批一样；
     * 2）设备的 Mac Address 完全一样；
     * 3）设备上的系统被批量复制。
     *
     * @param context Application context
     * @return The ID of user device.
     */
    public static String getUdid(Context context) {
        checkContext(context);
        // 内部更新使用 DeviceId 这个名称，因为算法更新了。UDID 是之前老的名称。API 名称保留不变。
//		return AndroidUtil.getDeviceId(context);
        return JCoreHelper.getDeviceId(context);
    }

    // ============================================
    // ------------------ 通知栏定制
    // ============================================

    public static void setLatestNotificationNumber(Context context, int maxNum) {
        checkContext(context);
        Logger.dd(TAG, "action:setLatestNotificationNumber : " + maxNum);

        if(maxNum <= 0){
            Logger.ee(TAG, "maxNum should > 0, Give up action..");
            return;
        }
        Bundle bundle = new Bundle();
        bundle.putInt(JPushActionConstants.ACTION.KEY.NUM,maxNum);
        JCoreHelper.runActionWithService(context, JPushGobal.SDK_TYPE, JPushActionConstants.ACTION.ACTION_SET_MAX_NUM,bundle);
    }

    public static void clearAllNotifications(Context context) {
        checkContext(context);
        JCoreHelper.runActionWithService(context, JPushGobal.SDK_TYPE, JPushActionConstants.ACTION.ACTION_CLEAR_ALL_NOTIFY,null);
        ActionHelper.getInstance().doSingleAction(context,JPushActionConstants.ThirdPush.ACTION_CLEAR_ALL_NOTIFY,null);

    }

    public static void clearNotificationById(Context context, int notificationId) {
        checkContext(context);
		if(notificationId <= 0) {
			Logger.ee(TAG, "Invalid notificationId, Give up action..");
			return;
		}
        NotificationManager nm = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        nm.cancel(notificationId);
        Bundle bundle = new Bundle();
        bundle.putInt(JPushActionConstants.ACTION.KEY.ID,notificationId);
        ActionHelper.getInstance().doSingleAction(context,JPushActionConstants.ACTION.ACTION_CLEAR_NOTIFICATION_BY_ID, bundle);
//        JCoreHelper.runActionWithService(JPushConstants.mApplicationContext, JPushGobal.SDK_TYPE, JPushActionConstants.ACTION.ACTION_CLEAR_NOTIFICATION_BY_ID,bundle);
    }

    /**
     //     * Set notification for notiOnly message pushed by developer
     //     *
     //     * @param builder
     //     */
    public static void setDefaultPushNotificationBuilder(PushNotificationBuilder builder) {
        if (null == builder) throw new IllegalArgumentException("NULL notification");
        Bundle bundle = new Bundle();
        bundle.putInt(JPushActionConstants.ACTION.KEY.CUSTOM_NOTIFY_BUILDER_ID,DEFAULT_NOTIFICATION_ID);
        bundle.putString(JPushActionConstants.ACTION.KEY.CUSTOM_NOTIFY_BUILDER_STRING,builder.toString());
        JCoreHelper.runActionWithService(JPushConstants.mApplicationContext, JPushGobal.SDK_TYPE, JPushActionConstants.ACTION.ACTION_SET_CUSTOM_NOTIFICATION,bundle);
    }

    public static void setPushNotificationBuilder(Integer id, PushNotificationBuilder builder) {
        Logger.vv(TAG, "action:setPushNotificationBuilder - id:" + id);
        if (null == builder) throw new IllegalArgumentException("NULL pushNotificationBuilder");
        if (id < 1) {
            Logger.ee(TAG, "id should be larger than 0");
            return;
        }
        Bundle bundle = new Bundle();
        bundle.putInt(JPushActionConstants.ACTION.KEY.CUSTOM_NOTIFY_BUILDER_ID,id);
        bundle.putString(JPushActionConstants.ACTION.KEY.CUSTOM_NOTIFY_BUILDER_STRING,builder.toString());
        JCoreHelper.runActionWithService(JPushConstants.mApplicationContext, JPushGobal.SDK_TYPE, JPushActionConstants.ACTION.ACTION_SET_CUSTOM_NOTIFICATION,bundle);
    }

//    // 内部使用
//    static boolean isValidNotificationBuilderId(int id) {
//        if (id < 1) {
//            return false;
//        }
//        if (null == getRecordPushNotificationBuilder(id + "")) {
//            Logger.ww(TAG, "The builder with id:" + id + " has not been set in your app, use default builder!");
//            return false;
//        }
//        return true;
//    }
//
//    // 内部使用
//    static PushNotificationBuilder getPushNotificationBuilder(int id) {
//        Logger.vv(TAG, "action:getPushNotificationBuilder : " + id);
//        if (id < 1) {
//            id = DEFAULT_NOTIFICATION_ID;
//        }
//
//        PushNotificationBuilder builder = null;
//
//        try {
//            builder = getRecordPushNotificationBuilder(id + "");
//        } catch (Exception e) {
//            Logger.d(TAG, "获取记录builder出错!", e);
//        }
//        if (null == builder) {
//            Logger.d(TAG, "No developer customized builder. Use default one.");
//            builder = new DefaultPushNotificationBuilder();
//        }
//
//        return builder;
//    }


    // =============================================
    // ------------ tag & alias
    // =============================================

    // =============================================
    // ------------ tag & alias
    // =============================================

    /**
     * Set alias for the current AppKey, and at the same time set tags, then update to server
     *
     *
     * @param alias the desired alias. null no action, empty to remove
     * @param tags the desired set of tags. null no action, empty set will remove all tags before set.
     */
    @Deprecated
    public  void setAliasAndTags(Context context, String alias, Set<String> tags) {
        checkContext(context);
        setAliasAndTags(context,alias,tags,null);
    }

    /**
     * @Param context ApplicationContext
     * @Param alias
     * @Param tags
     */
    @Deprecated
    public static void setAliasAndTags(Context context, String alias, Set<String> tags, TagAliasCallback callback) {
        checkContext(context);
        ActionHelper.getInstance().setAliasAndTagsWithCallBack(context, alias, tags, callback, PROTO_TYPE_DEFAULT,ACTION_TYPE_DEFAULT);
    }
    /**
     * 设置tag,用该方法设置tag是覆盖式的
     * @param context
     * @param tags 设置的tags
     * @param callback 开发者接收设置tag的回调
     * */
    @Deprecated
    public static void setTags(Context context, Set<String> tags, TagAliasCallback callback) {
        checkContext(context);
        setAliasAndTags(context, null, tags, callback);
    }
    /**
     * 设置别名
     * @param context
     * @param alias
     * @param callback
     * */
    @Deprecated
    public static void setAlias(Context context, String alias, TagAliasCallback callback) {
        checkContext(context);
        setAliasAndTags(context, alias, null, callback);
    }

    /**
     * Filter original tags to get valid tags recognized by JPush
     */
    public static Set<String> filterValidTags(Set<String> tags) {
        return TagAliasHelper.filterValidTags(tags);
    }

    /**
     * 设置推送个性化属性/更新用户指定推送个性化属性
     * @param context
     * @param sequence
     * @param properties
     */
    public static void setProperties(Context context,int sequence,Map<String,Object> properties){
        checkContext(context);
        ActionHelper.getInstance().setPropertyWithCallBack(context,sequence,properties,PROTO_TYPE_PROS,JPushActionConstants.PushProperty.ACTION_TYPE_SET);

    }

    /**
     * 删除指定推送个性化属性
     * @param context
     * @param sequence
     * @param properties
     */
    public static void deleteProperties(Context context,int sequence,Map<String,Object> properties){
        checkContext(context);
        ActionHelper.getInstance().setPropertyWithCallBack(context,sequence,properties,PROTO_TYPE_PROS,JPushActionConstants.PushProperty.ACTION_TYPE_DEL);

    }

    /**
     * 清除所有推送个性化属性
     * @param context
     * @param sequence
     */
    public static void cleanProperties(Context context,int sequence){
        checkContext(context);
        ActionHelper.getInstance().setPropertyWithCallBack(context,sequence,new HashMap<String,Object>(),PROTO_TYPE_PROS,JPushActionConstants.PushProperty.ACTION_TYPE_CLEAN);

    }


    //**============================================new tags proto method
    /**
     * 设置tag,用该方法设置tag是覆盖式的
     * @param context
     * @param sequence 开发者传的sequence
     * @param tags 设置的tags
     * */
    public static void setTags(Context context, int sequence,Set<String> tags) {
        checkContext(context);
        ActionHelper.getInstance().setTagsWithCallBack(context,sequence,tags,PROTO_TYPE_TAG,ACTION_TYPE_SET);
        Logger.kd(TAG, "current use set tags is:"+ tags);
    }
    /**
     * 增加tag,用该方法设置tag是累加的,后台当前单个用户支持的最多的tag数量--当前未知(有可能是1000个)
     * @param context
     * @param sequence 开发者传的sequence
     * @param tags 增加的tags
     * */
    public static void addTags(Context context, int sequence,Set<String> tags){
        checkContext(context);
        ActionHelper.getInstance().setTagsWithCallBack(context,sequence,tags,PROTO_TYPE_TAG,ACTION_TYPE_ADD);
    }
    /**
     * 删除tag-需要注意删除的tag中如有部分是未支持的tag,需要看后台的处理逻辑
     * @param context
     * @param sequence 开发者传的sequence
     * @param tags     需要被删除的的tag
     * */
    public static void deleteTags(Context context, int sequence,Set<String> tags){
        checkContext(context);
        ActionHelper.getInstance().setTagsWithCallBack(context,sequence,tags,PROTO_TYPE_TAG,ACTION_TYPE_DEL);
    }
    /**
     * 删除所有tag
     * @param context
     * @param sequence 开发者传的sequence
     * */
    public static void cleanTags(Context context, int sequence){
        checkContext(context);
        ActionHelper.getInstance().setTagsWithCallBack(context,sequence,new HashSet<String>(),PROTO_TYPE_TAG,ACTION_TYPE_CLEAN);
    }
    /**
     * 获取所有的tag
     * @param context
     * @param sequence 开发者传的sequence
     * */
    public static void getAllTags(Context context, int sequence){
        checkContext(context);
        ActionHelper.getInstance().setTagsWithCallBack(context,sequence,new HashSet<String>(),PROTO_TYPE_TAG,ACTION_TYPE_GET);
    }
    /**
     * 判断该tag是否已经绑定了当前用户
     * @param context
     * @param sequence 开发者传的sequence
     * @param tag   开发者需要check的tag
     * */
    public static void checkTagBindState(Context context,int sequence,String tag){
        checkContext(context);
        HashSet<String> tags = null;
        if(!TextUtils.isEmpty(tag)) {
            tags = new HashSet<String>();
            tags.add(tag);
        }
        ActionHelper.getInstance().setTagsWithCallBack(context,sequence,tags,PROTO_TYPE_TAG,ACTION_TYPE_VALIDE);
    }

    //**============================================alias method
    //TODO::因目前tag/alias协议分开仅仅做tag相关的功能,alias目前还是按照原来老的协议实现,后续有需求下来时再把alias分发到新协议中去
    /**
     * 设置别名
     * @param context
     * @param sequence 开发者传的sequence
     * @param alias
     * */
    public static void setAlias(Context context, int sequence,String alias) {
        checkContext(context);
        ActionHelper.getInstance().setAliasWithCallBack(context,sequence,alias,PROTO_TYPE_ALIAS,ACTION_TYPE_SET);
        Logger.kd(TAG, "current use set alias is:"+ alias);
    }
    /**
     * 删除别名
     * @param context
     * @param sequence 开发者传的sequence
     * */
    public static void deleteAlias(Context context,int sequence){
        checkContext(context);
        ActionHelper.getInstance().setAliasWithCallBack(context,sequence,null,PROTO_TYPE_ALIAS,ACTION_TYPE_DEL);
    }
    /**
     * 获取别名
     * @param context
     * @param sequence 开发者传的sequence
     * */
    public static void getAlias(Context context, int sequence){
        checkContext(context);
        ActionHelper.getInstance().setAliasWithCallBack(context,sequence,null,PROTO_TYPE_ALIAS,ACTION_TYPE_GET);
    }

    // ========================= tag & alias END

    public static class ErrorCode {
        public static int SUCCESS = 0;
        public static int NULL_TAGANDALIAS = 6001;
        public static int TIMEOUT = 6002;
        public static int INVALID_ALIAS = 6003;
        public static int TOO_LONG_ALIAS = 6004;
        public static int INVALID_TAGS = 6005;
        public static int TOO_LONG_TAGS = 6006;
        public static int TOO_MANY_TAGS = 6007;
        public static int TOO_LONG_TAGALIAS = 6008;
        public static int UNKNOWN_ERROR = 6009;
        public static int INVALID_JSON = 6010;
        public static int INVOKE_TOO_SOON = 6011;
        public static int PUSH_STOPED = 6012;
        public static int INCORRECT_TIME = 6013;
        public static int ERROR_CODE_TOO_BUSY = 6014;
        public static int ERROR_CODE_BLACKLIST = 6015;
        public static int ERROR_CODE_INVALIDUSER = 6016;
        public static int ERROR_CODE_INVALIDREQ = 6017;
        public static int ERROR_CODE_TOO_MANY_TAGS = 6018;
        public static int ERROR_CODE_GET_FAILED = 6019;
        public static int ERROR_CODE_SERVER_UNAVAILABLE = 6020;
        public static int ERROR_CODE_TAG_OPERATORING = 6021;
        public static int ERROR_CODE_ALIAS_OPERATORING = 6022;
        public static int ERROR_CODE_INVALID_MOBILENUMBER = 6023;
        public static int ERROR_CODE_INTERNEL_SERVER_ERROR = 6024;
        public static int ERROR_CODE_TOO_LONG_MOBILENUMBER = 6025;
        public static int ERROR_CODE_ALIAS_LIMIT = 6027;
        public static int ERROR_CODE_PROPERTIES_OPERATORING = 6038;


        //in app
        public static int HAS_IN_APP_DATA = 6028;//有in app data
        public static int ERROR_CODE_NO_IN_APP_DATA = 6029;//无in app data
        public static int ERROR_CODE_OVER_FREQUENCY_SRV = 6030;//后台返回请求超频率
        public static int ERROR_CODE_OVER_FREQUENCY = 6031;//in app接口请求超频
        public static int ERROR_CODE_STYLE_NOT_SUPPORT = 6032;//请求样式不支持
        public static int ERROR_CODE_SERVER_INTERNAL_ERROR = 6033;//服务器内部错误
        public static int ERROR_CODE_MODE_NOT_MATCH = 6034;//请求模式不匹配，未开通拉取权限
        public static int ERROR_CODE_NOT_PULL_IN_BLOCK_LIST = 6035;//黑名单页面，不进行in app拉取
        //推送文案
        public static int ERROR_CODE_APPKEY_NOT_AUTH_TO_SET_PROPERTY = 6036;//appKey没有开通属性权限
        public static int ERROR_CODE_PROPERTY_ERROR = 6037;//推送文案属性key值错误未在Portal上创建/ value 值长度超过50

    }

    //广告in app样式
    public static class InAppStyle{
        public static int STYLE_BANNER = 1;
        public static int STYLE_MODAL = 2;
        public static int STYLE_FLOAT = 4;
    }

    /**
     * 设置手机号码
     * */
    public static void setMobileNumber(Context context,int sequence, String mobileNumber){
        checkContext(context);
        MobileNumberHelper.getInstance().setMobileNubmer(context,sequence,mobileNumber);
    }

    /**
     * 自定义消息点击
     * @param context
     * @param msgId
     * @param whichPushSDK sdk类型，0 jiguang, 1 xiaomi, 2 huawei, 3 meizu, 4 oppo, 8 fcm
     */
    public static void reportMessageOpened(Context context, String msgId, byte whichPushSDK){
        checkContext(context);
        if (TextUtils.isEmpty(msgId)) {
            Logger.ee(TAG, "The msgId is not valid - " + msgId);
            return;
        }
        JPushReportHelper.reportThirdSDKMsgActionResult(msgId, "",whichPushSDK, ReportStateCode.RESULT_TYPE_NOTIFACTION_OPENED, context);
    }

    /**
     * 自定义消息点击
     * @param context
     * @param msgId
     */
    public static void reportNotificationOpened(Context context, String msgId) {
        checkContext(context);
        if (TextUtils.isEmpty(msgId)) {
            Logger.ee(TAG, "The msgId is not valid - " + msgId);
            return;
        }
        JPushReportHelper.reportMsgResult(msgId, ReportStateCode.RESULT_TYPE_NOTIFACTION_OPENED, context);
    }

    /**
     * 通知栏消息点击
     * @param context
     * @param msgId
     * @param whichPushSDK sdk类型，0 jiguang, 1 xiaomi, 2 huawei, 3 meizu, 4 oppo, 8 fcm
     * @deprecated
     */
    public static void reportNotificationOpened(Context context, String msgId, byte whichPushSDK){
//        reportNotificationOpened(context,msgId,whichPushSDK,null);
    }

    /**
     * 通知栏消息点击
     * @param context
     * @param msgId
     * @param whichPushSDK sdk类型，0 jiguang, 1 xiaomi, 2 huawei, 3 meizu, 4 oppo, 8 fcm
     * @param msgData 消息体，用于补充其他上报字段
     * @deprecated
     */
    public static void reportNotificationOpened(Context context, String msgId, byte whichPushSDK,String msgData){
//        checkContext(context);
//        if (TextUtils.isEmpty(msgId)) {
//            Logger.ee(TAG, "The msgId is not valid - " + msgId);
//            return;
//        }
//        JPushReportHelper.reportThirdSDKMsgActionResult(msgId, "",whichPushSDK, ReportStateCode.RESULT_TYPE_CLICK, context,msgData);
    }

    @Deprecated
    public static boolean getConnectionState(Context context){
        checkContext(context);
        JCoreHelper.runActionWithService(context, JPushGobal.SDK_TYPE, JPushActionConstants.ACTION.ACTION_GET_CONNECTED,null);
        return JCoreManager.getConnectionState(context);
    }


    // =================================================
    // -------------    统计相关
    // =================================================

    public static void onResume(Context context){
        JCoreHelper.saEvent(context,"resume",null);
    }

    public static void onPause(Context context){
        JCoreHelper.saEvent(context,"pause",null);
    }

    /**
     * in app展示控制，调用该接口
     * @param context
     * @param fragmentName
     */
    public static void onFragmentResume(Context context, String fragmentName){
        JCoreHelper.saEvent(context,"f_resume",fragmentName);

        if (TextUtils.isEmpty(fragmentName)) {
            Logger.ee(TAG, "fragmentName can not null");
            return;
        }

        Bundle bundle = new Bundle();
        bundle.putString(JPushActionConstants.ACTION.KEY.ACTIVITY_NAME, fragmentName);
        bundle.putBoolean(JPushActionConstants.ACTION.KEY.STATE, true);
        ActionHelper.getInstance().doSingleAction(context,JPushActionConstants.ACTION.ACTION_SYNC_FRAGMENT_LIEF, bundle);
    }

    /**
     * in app展示控制，调用该接口
     * @param context
     * @param fragmentName
     */
    public static void onFragmentPause(Context context, String fragmentName){
        JCoreHelper.saEvent(context,"f_pause",fragmentName);

        if (TextUtils.isEmpty(fragmentName)) {
            Logger.ee(TAG, "fragmentName can not null");
            return;
        }

        Bundle bundle = new Bundle();
        bundle.putString(JPushActionConstants.ACTION.KEY.ACTIVITY_NAME, fragmentName);
        bundle.putBoolean(JPushActionConstants.ACTION.KEY.STATE, false);
        ActionHelper.getInstance().doSingleAction(context,JPushActionConstants.ACTION.ACTION_SYNC_FRAGMENT_LIEF, bundle);
    }

    public static void onKillProcess(Context context){
        JCoreHelper.saEvent(context,"kill",null);
    }

    public static void setStatisticsSessionTimeout(long timeout) {

    }

    public static void setStatisticsEnable(boolean enable){

    }

//    private static void setAppListEnable(Context context, boolean enable) {
//        Configs.setAppListEnabled(context, enable);
//    }
//
//    private static void setLBSEnable(Context context, boolean enable) {
//        Configs.setLbsEnabled(context, enable);
//    }

    public static void initCrashHandler(Context context){
        checkContext(context);
        JCoreManager.initCrashHandler(context);
    }

    public static void stopCrashHandler(Context context) {
        checkContext(context);
        JCoreManager.stopCrashHandler(context);
    }

    // ==================================================
    // -------------------- 本地通知
    // ==================================================

    public static void addLocalNotification(Context context, JPushLocalNotification notification){
        checkContext(context);
        LocalNotificationHelper.addLocalNotification(context,notification);
    }

    public static void removeLocalNotification(Context context, long notificationId){
        checkContext(context);
        LocalNotificationHelper.removeLocalNotification(context,notificationId);
    }

    public static void clearLocalNotifications(Context context){
        checkContext(context);
        LocalNotificationHelper.clearLocalNotifications(context);
    }


    // ==================================================
    // ------------------- private methods
    // ==================================================
    private static boolean checkLengthOfTags(String tags) {
        int length = 0 ;
        if (!TextUtils.isEmpty(tags)) length += tags.getBytes().length;
        Logger.v(TAG,"tags length:"+length);
        return (length <= JPushGobal.DEFAULT_MAX_TAGS_LENGTH);
    }

    public static String getStringTags(Set<String> tags) {
        return TagAliasHelper.getStringTags(tags);
    }
    private static void setDefaultNotifactionNumber(Context context) {
        setLatestNotificationNumber(context, DEFAULT_NOTIFICATION_NUM);
    }

//    private static PushNotificationBuilder getRecordPushNotificationBuilder(String id) throws NumberFormatException {
//        Logger.v(TAG, "getRecordPushNotificationBuilder - " + id);
//        String customBuilderStr = JPushCommonConfig.getCustomBuilder(JPush.mApplicationContext, id);
//        if (TextUtils.isEmpty(customBuilderStr)) {
//            return null;
//        }
//        Logger.v(TAG, "Customized builder from saved preference - " + customBuilderStr);
//
//        if (customBuilderStr.startsWith("basic") || customBuilderStr.startsWith("custom")) {
//            return BasicPushNotificationBuilder.parseFromPreference(customBuilderStr);
//        } else {
//            return MultiActionsNotificationBuilder.parseFromPreference(customBuilderStr);
//        }
//    }

    /**
     * android 6.0 permission request interface
     * 注:一旦获取某个权限,不会重复请求的
     * @param context
     */
    public static void requestPermission(Context context){
        if(context == null){
            Logger.ww(TAG,"[requestPermission] unexcepted - context was null");
            return;
        }
        JCoreManager.requestPermission(context);
    }
    public static void requestRequiredPermission(Activity activity){
        if(activity == null){
            Logger.ww(TAG,"[requestRequiredPermission] unexcepted - context was null");
            return;
        }
        AndroidUtil.requestRequiredPermission(activity);
    }

    /**
     * 改变被拉起app的action配置。只会拉起配置了这个action的app。
     * 如不设置则拉起配置了DAEMON_ACTION的app
     * @param daemonActionExtra
     */
    public static void setDaemonAction(String daemonActionExtra){
//        JCoreInterface.setDaemonAction(daemonActionExtra);
    }

    /**
     * 是否开启省电模式，默认为不开启
     * @param context
     * @param enable true为开启，false为关闭
     */
    public static void setPowerSaveMode(Context context,boolean enable){
//        JCoreInterface.setPowerSaveMode(context,enable);
    }
    /**
     * 设置地理围栏扫描周期
     *
     * @param interval 间隔，单位毫秒
     */
    public static void setGeofenceInterval(Context context, long interval) {
        checkContext(context);
        if (interval < 3 * 60 * 1000 || interval > 24 * 60 * 60 * 1000) {
            Logger.ee(TAG, "Invalid interval, it should be a ms number between 3 mins and 1 day!");
            return;
        }
        Bundle bundle = new Bundle();
        bundle.putLong(JPushActionConstants.ACTION.KEY.INTERVAL,interval);
        JCoreHelper.runActionWithService(context, JPushGobal.SDK_TYPE, JPushActionConstants.ACTION.ACTION_GEOFENCE_INTERVAL,bundle);
    }


    /**
     * 设置允许地理围栏的最大数量
     * @param context
     * @param maxNumber
     */
    public static void setMaxGeofenceNumber(Context context, int maxNumber){
        checkContext(context);
        if(maxNumber < 1 || maxNumber > 100){
            Logger.ee(TAG,"Invalid maxNumber,it should be a number between 1 and 100!");
            return;
        }
        Bundle bundle = new Bundle();
        bundle.putInt(JPushActionConstants.ACTION.KEY.NUM,maxNumber);
        JCoreHelper.runActionWithService(context, JPushGobal.SDK_TYPE, JPushActionConstants.ACTION.ACTION_UPDATE_GEOFENCE_MAXNUM,bundle);

    }

    public static void deleteGeofence(Context context, String geofenceid){
        checkContext(context);
        Bundle bundle = new Bundle();
        bundle.putString(JPushActionConstants.ACTION.KEY.ID, geofenceid);
        JCoreHelper.runActionWithService(context, JPushGobal.SDK_TYPE, JPushActionConstants.ACTION.ACTION_DELETE_GEOFENCE,bundle);
    }
    private static void taq(){
        JPushConstants.testAndroidQ();
    }

    public static void setBadgeNumber(Context context, int curNum){
        context = JPushConstants.getAppContext(context);
        if (curNum < 0){
            curNum = 0;
        }
        Bundle bundle = new Bundle();
        bundle.putInt(JPushActionConstants.ACTION.KEY.NUM, curNum);
        JCoreHelper.runActionWithService(context, JPushGobal.SDK_TYPE, JPushActionConstants.ACTION.ACTION_SET_BADGE,bundle);

    }

    /**
     * 地理围栏推送开关
     * @param context
     * @param isEnable
     */
//    public static void setLbsEnable(Context context,boolean isEnable){
//        try{
//            JCoreManager.setLBSEnable(context,isEnable);
//        }catch (Throwable throwable){
//            Logger.ee(TAG,"not found [setLBSEnable] in jcore");
//        }
//        try{
//            if(!isEnable){
//                //避免多进程下不生效
////                PushConfig.setLbsEnable(context,false);
//            }
//
//            Bundle bundle = new Bundle();
//            bundle.putBoolean(JPushActionConstants.ACTION.KEY.ENABLE, isEnable);
//            JCoreHelper.runActionWithService(context, JPushGobal.SDK_TYPE, JPushActionConstants.ACTION.ACTION_ENABLE_LBS,bundle);
//        }catch (Throwable throwable){
//
//        }
//    }

    /**
     * 用户分群推送开关
     * 隐私协议描述，获取应用列表是为了智能推送，监管要求提供开关接口。此接口实际功能用于控制jcore应用列表+ lbs采集
     * @param context
     * @param isEnable
     */
    public static void setSmartPushEnable(Context context,boolean isEnable){
        try{
            Bundle bundle = new Bundle();
            bundle.putBoolean(JPushActionConstants.ACTION.KEY.ENABLE, isEnable);
            bundle.putBoolean(JPushActionConstants.ACTION.ACTION_ENABLE_SMART_PUSH, isEnable);
            PushConfig.setSmartPushEnable(context, isEnable);
            try {
                if (JConstants.SDK_VERSION_INT >= 490) {
                    Logger.d(TAG, "setSmartPushEnable  for 129 bundle=" + bundle+" jcore version="+JConstants.SDK_VERSION_INT);
                    ActionHelper.getInstance().doSingleAction(context, JPushActionConstants.ACTION.ACTION_ENABLE_SMART_PUSH, bundle);
                } else {
                    Logger.d(TAG, "setSmartPushEnable  runActionWithService bundle=" + bundle+" jcore version="+JConstants.SDK_VERSION_INT);
                    JCoreHelper.runActionWithService(context, JPushGobal.SDK_TYPE, JPushActionConstants.ACTION.ACTION_ENABLE_SMART_PUSH, bundle);
                }
            } catch (Throwable throwable) {
                Logger.d(TAG, "setSmartPushEnable  err runActionWithService bundle=" + bundle+" jcore version="+JConstants.SDK_VERSION_INT);
                JCoreHelper.runActionWithService(context, JPushGobal.SDK_TYPE, JPushActionConstants.ACTION.ACTION_ENABLE_SMART_PUSH, bundle);
            }
        } catch (Throwable throwable) {

        }
    }
    /**
     * 链路调节开关
     * 此接口实际功能用于控制jcore应用列表采集
     * @param context
     * @param isEnable
     */
    public static void setLinkMergeEnable(Context context,boolean isEnable){
        try{
            Bundle bundle = new Bundle();
            bundle.putBoolean(JPushActionConstants.ACTION.KEY.ENABLE, isEnable);
            bundle.putBoolean(JPushActionConstants.ACTION.ACTION_ENABLE_LINK_PUSH, isEnable);
            PushConfig.setLinkMergeEnable(context, isEnable);
            JCoreInterface.setWakeEnable(context, isEnable);
            try {
                if (JConstants.SDK_VERSION_INT >= 490) {
                    Logger.d(TAG, "setLinkMergeEnable  for 129 bundle=" + bundle+" jcore version="+JConstants.SDK_VERSION_INT);
                    ActionHelper.getInstance().doSingleAction(context, JPushActionConstants.ACTION.ACTION_ENABLE_LINK_PUSH, bundle);
                } else {
                    Logger.d(TAG, "setLinkMergeEnable  runActionWithService bundle=" + bundle+" jcore version="+JConstants.SDK_VERSION_INT);
                    JCoreHelper.runActionWithService(context, JPushGobal.SDK_TYPE, JPushActionConstants.ACTION.ACTION_ENABLE_LINK_PUSH, bundle);
                }
            } catch (Throwable throwable) {
                Logger.d(TAG, "setLinkMergeEnable  err runActionWithService bundle=" + bundle+" jcore version="+JConstants.SDK_VERSION_INT);
                JCoreHelper.runActionWithService(context, JPushGobal.SDK_TYPE, JPushActionConstants.ACTION.ACTION_ENABLE_LINK_PUSH, bundle);
            }

        } catch (Throwable throwable) {

        }
    }
    /**
     * 地理围栏开关
     * 此接口实际功能用于控制jpush 地理围栏lbs 采集
     * @param context
     * @param isEnable
     */
    public static void setGeofenceEnable(Context context,boolean isEnable){
        try{
            Bundle bundle = new Bundle();
            bundle.putBoolean(JPushActionConstants.ACTION.KEY.ENABLE, isEnable);
            bundle.putBoolean(JPushActionConstants.ACTION.ACTION_ENABLE_GEO_PUSH, isEnable);
            PushConfig.setGeofenceEnable(context, isEnable);
            try {
                if (JConstants.SDK_VERSION_INT >= 490) {
                    Logger.d(TAG, "setGeofenceEnable  for 129 bundle=" + bundle+" jcore version="+JConstants.SDK_VERSION_INT);
                    ActionHelper.getInstance().doSingleAction(context, JPushActionConstants.ACTION.ACTION_ENABLE_GEO_PUSH, bundle);
                } else {
                    Logger.d(TAG, "setGeofenceEnable  runActionWithService bundle=" + bundle+" jcore version="+JConstants.SDK_VERSION_INT);
                    JCoreHelper.runActionWithService(context, JPushGobal.SDK_TYPE, JPushActionConstants.ACTION.ACTION_ENABLE_GEO_PUSH, bundle);
                }
            } catch (Throwable throwable) {
                Logger.d(TAG, "setGeofenceEnable  err runActionWithService bundle=" + bundle+" jcore version="+JConstants.SDK_VERSION_INT);
                JCoreHelper.runActionWithService(context, JPushGobal.SDK_TYPE, JPushActionConstants.ACTION.ACTION_ENABLE_GEO_PUSH, bundle);
            }
        } catch (Throwable throwable) {

        }
    }
    public static void setDataInsightsEnable(Context context,boolean isEnable){
        try{
            Bundle bundle = new Bundle();
            bundle.putBoolean(JPushActionConstants.ACTION.KEY.ENABLE, isEnable);
            bundle.putBoolean(JPushActionConstants.ACTION.ACTION_ENABLE_DATA_INSIGHTS, isEnable);
            PushConfig.setDataInsightsEnable(context, isEnable);
            try {
                if (JConstants.SDK_VERSION_INT >= 490) {
                    Logger.d(TAG, "setDataInsightsEnable   bundle=" + bundle+" jcore version="+JConstants.SDK_VERSION_INT);
                    ActionHelper.getInstance().doSingleAction(context, JPushActionConstants.ACTION.ACTION_ENABLE_DATA_INSIGHTS, bundle);
                } else {
                    Logger.d(TAG, "setDataInsightsEnable  runActionWithService bundle=" + bundle+" jcore version="+JConstants.SDK_VERSION_INT);
                    JCoreHelper.runActionWithService(context, JPushGobal.SDK_TYPE, JPushActionConstants.ACTION.ACTION_ENABLE_DATA_INSIGHTS, bundle);
                }
            } catch (Throwable throwable) {
                Logger.d(TAG, "setDataInsightsEnable  err runActionWithService bundle=" + bundle+" jcore version="+JConstants.SDK_VERSION_INT);
                JCoreHelper.runActionWithService(context, JPushGobal.SDK_TYPE, JPushActionConstants.ACTION.ACTION_ENABLE_DATA_INSIGHTS, bundle);
            }
        } catch (Throwable throwable) {

        }
    }


    public static void attachBaseContext(Context context){
        try{
            long l = System.currentTimeMillis();
            Class.forName("cn.jpush.android.dy.JPushThirdDyManager").getDeclaredMethod("attachBaseContext", Context.class).invoke(null,context);
            Logger.d(TAG,"use time:"+(System.currentTimeMillis()-l));
        }catch (Throwable throwable){

        }
    }

    public static int isNotificationEnabled(Context context){
        JCoreHelper.runActionWithService(context, JPushGobal.SDK_TYPE, JPushActionConstants.ACTION.ACTION_IS_NOTIFICATION_ENABLE,null);
        return NotificationHelper.isNotificationEnabled(context);
    }

    public static void goToAppNotificationSettings(Context context){
        JCoreHelper.runActionWithService(context, JPushGobal.SDK_TYPE, JPushActionConstants.ACTION.ACTION_GO_TO_APP_NOTIFICATION_SETTINGS,null);
        boolean done = NotificationHelper.go2AppNotificationSettings(context);
        if (!done){
            NotificationHelper.go2AppDetailSettings(context);
        }
    }


    public static void setThirdPushEnable(Context context,boolean enable){
        try{
            JPushConstants.THIRD_ENABLE = enable;
            Bundle bundle = new Bundle();
            bundle.putBoolean(JPushActionConstants.ACTION.KEY.ENABLE, enable);
            ActionHelper.getInstance().doSingleAction(context,JPushActionConstants.ACTION.ACTION_THIRD_ENABLE, bundle);
//            JCoreHelper.runActionWithService(context, JPushGobal.SDK_TYPE, JPushActionConstants.ACTION.ACTION_THIRD_ENABLE,bundle);
        }catch (Throwable throwable){

        }
    }

    /**
     * 上报被拉起数据，补充接口，特定情况下调用
     * @param context
     * @param bundle
     */
    public static void reportWakedData(Context context,Bundle bundle,int type){
        checkContext(context);
        try{
            JCoreManager.reportWakedData(context,bundle,type);
        }catch (Throwable throwable){
            Logger.ee(TAG,"not found [reportWakedData] in jcore");
        }
    }

    /**
     * 拉取in app消息
     * @param context
     */
    @Deprecated
    public static void pullInAppMessage(Context context,int sequence){
        checkContext(context);
        try{
            Bundle bundle = new Bundle();
            bundle.putInt(JPushActionConstants.ACTION.KEY.SEQ,sequence);
            JCoreHelper.runActionWithService(context, JPushGobal.SDK_TYPE, JPushActionConstants.ACTION.ACTION_IN_APP_REQ,bundle);
        }catch (Throwable t){
        }
    }


    /**
     * 用户主动拉取in app消息
     * @param context
     * @param sequence
     * @param type 拉取in app样式：样式通过类 {@link cn.jpush.android.api.JPushInterface.InAppStyle}
     *             进行指定 , 同时支持多种样式，通过异或支持
     * add by llx 2021.03.08 / version:
     */
    @Deprecated
    public static void pullInAppMessage(Context context, int sequence, int type){
        checkContext(context);
        try{
            Bundle bundle = new Bundle();
            bundle.putInt(JPushActionConstants.ACTION.KEY.SEQ,sequence);
            bundle.putInt(JPushActionConstants.ACTION.KEY.TYPE, type);
            JCoreHelper.runActionWithService(context, JPushGobal.SDK_TYPE, JPushActionConstants.ACTION.ACTION_IN_APP_REQ,bundle);
        }catch (Throwable t){
        }
    }

    /**
     * 用户主动拉取in app消息
     * @param context
     * @param sequence
     * @param adPositionKey 广告位
     */
    public static void pullInAppMessage(Context context, int sequence, String adPositionKey){
        checkContext(context);
        try{
            Bundle bundle = new Bundle();
            bundle.putInt(JPushActionConstants.ACTION.KEY.SEQ,sequence);
            bundle.putString(JPushActionConstants.ACTION.KEY.AD_POSITION,adPositionKey);
            JCoreHelper.runActionWithService(context, JPushGobal.SDK_TYPE, JPushActionConstants.ACTION.ACTION_IN_APP_REQ,bundle);
        }catch (Throwable t){
        }
    }

    /**
     * 按条件主动拉取inapp消息
     * 通过类{@link cn.jpush.android.api.InAppSlotParams}指定广告拉取相关参数
     * @param context
     * @param params
     */
    public static void pullInAppMessageWithParams(Context context, InAppSlotParams params){
        checkContext(context);
        try{
            Bundle bundle = new Bundle();
            if(null != params){
                bundle.putString(JPushActionConstants.ACTION.KEY.IN_APP_PARAMS, params.toJSONString());
            }

            JCoreHelper.runActionWithService(context, JPushGobal.SDK_TYPE, JPushActionConstants.ACTION.ACTION_IN_APP_REQ, bundle);
        }catch (Throwable t){
        }
    }

    /**
     * 事件触发inapp请求
     * add push 4.2.0
     * @param context
     * @param sequence
     * @param eventName
     */
    public static void triggerInAppMsgByEvent(Context context, int sequence, String eventName){
        checkContext(context);
        try{
            Bundle bundle = new Bundle();
            bundle.putInt(JPushActionConstants.ACTION.KEY.SEQ,sequence);
            bundle.putString(JPushActionConstants.ACTION.KEY.EVENT_NAME,eventName);
            JCoreHelper.runActionWithService(context, JPushGobal.SDK_TYPE, JPushActionConstants.ACTION.ACTION_TRIGGER_INAPP_BY_EVENT,bundle);
        }catch (Throwable t){
        }
    }

    /**
     * 测试配置接口
     * @param context
     * @param args
     */
    public static void si(Context context, Bundle args){
        checkContext(context);
        JCoreHelper.runActionWithService(context, JPushGobal.SDK_TYPE, JPushActionConstants.ACTION.ACTION_SET_TEST_HOST,args);
    }

    /**
     * add by llx 2020.12.3
     * 检测sdk是否正确集成（支持）ssp或in app功能
     * @param context
     * @param type 1 ssp; 2 in app
     * @return
     */
    public static void checkSupportVasMessage(Context context, int type){
        checkContext(context);
        try{
            Bundle bundle = new Bundle();
            bundle.putInt(JPushActionConstants.ACTION.KEY.TYPE,type);
            JCoreHelper.runActionWithService(context, JPushGobal.SDK_TYPE, JPushActionConstants.ACTION.ACTION_CHECK_VAS_INTEGRATION,bundle);
        }catch (Throwable t){
        }
    }

    /**
     * 启用/禁用 sdk进行inapp主动拉取开关（cmd35上报开关）
     * since410
     * @param context
     * @param isEnable
     */
    public static void setHbPeriodEnable(Context context, boolean isEnable){
        checkContext(context);
        try{
            Bundle bundle = new Bundle();
            bundle.putBoolean(JPushActionConstants.ACTION.KEY.ENABLE, isEnable);
            JCoreHelper.runActionWithService(context, JPushGobal.SDK_TYPE, JPushActionConstants.ACTION.ACTION_SET_HB_PERIOD_ENABLE,bundle);
        }catch (Throwable t){
        }
    }

    /**
     * 设置厂商toekn。只支持：xiaomi=1;huawei=2;魅族=3;OPPO=4;vivo=5;honor=7
     * @param context
     * @param thidToken
     */
    public static void setThirdToken(Context context,String thidToken){
        if(!JPushConstants.THIRD_ENABLE){
            Logger.ee(TAG,"thirdEnable is false,won't set third token");
            return;
        }
        checkContext(context);
        try{
            Bundle bundle = new Bundle();
            bundle.putString(JPushActionConstants.ACTION.KEY.THIRD_TTOKEN, thidToken);
            ActionHelper.getInstance().doSingleAction(context,JPushActionConstants.ACTION.ACTION_SET_TTHIRD_TTOKEN, bundle);
//            JCoreHelper.runActionWithService(context, JPushGobal.SDK_TYPE, JPushActionConstants.ACTION.ACTION_SET_TTHIRD_TTOKEN,bundle);
        }catch (Throwable t){
        }
    }

    /**
     * 动态请求AppKey，初始化SDK
     * @param context
     * @param devKey
     */
    public static void registerByKey(Context context, String devKey){
        checkContext(context);
        if(TextUtils.isEmpty(devKey)){
            Logger.ee(TAG, "devKey is not valid - " + devKey);
            return;
        }
        Bundle bundle = new Bundle();
        bundle.putString(JPushActionConstants.ACTION.KEY.DEV_KEY, devKey);
        ActionHelper.getInstance().doSingleAction(context, JPushActionConstants.ACTION.ACTION_DY_REGISTER,bundle);
    }

    /**
     * 设置长连接心跳周期
     * @param context
     * @param heartbeatInterval 心跳周期，单位s，取值范围[30,290]
     */
    public static void setHeartbeatInterval(Context context, int heartbeatInterval) {
        Bundle arg = new Bundle();
        arg.putInt("heartbeat_interval", heartbeatInterval);//单位s
        JCoreManager.onEvent(context, null, 55, null, arg);
    }

    public static void triggerNotificationStateCheck(Context context) {
        JCoreManager.onEvent(context, JPushGobal.SDK_TYPE, 29, null, null, 4);
    }

}


