package cn.jpush.android.cache;

import android.content.Context;
import android.content.SharedPreferences;
import android.text.TextUtils;

import cn.jpush.android.api.JPushInterface;
import cn.jpush.android.helper.Logger;
import cn.jpush.android.util.Secure;

import static cn.jpush.android.util.Utils.AES_ENCRYPTION_SEED;

public class PushConfig {
    private static final String TAG = "PushConfig";
    public static final String JPUSH_PREF = "cn.jpush.config";
    private static final String OLD_SP_FILE = "cn.jpush.android.user.profile";

    private static SharedPreferences sharedPreferences;

    public static void init(Context context) {
        sharedPreferences = context.getSharedPreferences(JPUSH_PREF, Context.MODE_PRIVATE);
    }

    private static synchronized SharedPreferences getSp(Context context, boolean reload) {
        SharedPreferences sp = null;
        if (reload) {
            sp = Sp.reload(context, JPUSH_PREF);
        }
        if (null == sp) {
            sp = getSp(context);
        }
        return sp;
    }
    private static synchronized SharedPreferences getSp(Context context) {
        if (sharedPreferences == null) {
            init(context);
        }

        return sharedPreferences;
    }

    /**
     * 0: resume push
     * 1: stop all by stopPush
     */
    private static final String KEY_SERVICE_STOPED_FLAG = "service_stoped";

    public static void setServiceStopedFlag(Context context, int stopFlag) {
        getSp(context).edit().putInt(KEY_SERVICE_STOPED_FLAG, stopFlag).commit();
    }

    public static int getServiceStoppedFlag(Context context) {
        return getServiceStoppedFlag(context,false);
    }

    public static int getServiceStoppedFlag(Context context, boolean reload) {
        SharedPreferences sp = getSp(context,reload);
        int flag = sp.getInt(KEY_SERVICE_STOPED_FLAG, -1);
        if (flag < 0) {
            //第一次获取一次之前缓存的状态。
            flag = context.getSharedPreferences(OLD_SP_FILE, Context.MODE_PRIVATE).getInt(KEY_SERVICE_STOPED_FLAG, 0);
            setServiceStopedFlag(context, flag);
        }
        return flag;
    }

    public static boolean isServiceStoped(Context context) {
        boolean flag = (getServiceStoppedFlag(context) >= 1);
        if (flag)
            Logger.dd(TAG, "The service is stopped, it will give up all the actions until you call resumePush method to resume the service. isServiceStoped");
        return flag;
    }

    private static final String KEY_UPS_STATE = "ups_state";

    public static void setUPSState(Context context, boolean state) {
        getSp(context).edit().putBoolean(KEY_UPS_STATE, state).apply();
    }

    public static boolean getUPSState(Context context) {
        return getSp(context).getBoolean(KEY_UPS_STATE, true);
    }

    private static final String KEY_TCP_STATE = "tcp_state";

    public static void setTcpState(Context context, boolean state) {
        getSp(context).edit().putBoolean(KEY_TCP_STATE, state).apply();
    }

    public static boolean getTcpState(Context context) {
        return getTcpState(context,false);
    }
	
    public static boolean getTcpState(Context context,boolean reload) {
        return getSp(context, reload).getBoolean(KEY_TCP_STATE, false);
    }

    public static boolean isStoped(Context context) {
        return isStoped(context,false);
    }
	
    public static boolean isStoped(Context context, boolean reload) {
        boolean serviceStopped = getServiceStoppedFlag(context, reload) >= 1;
        boolean tcpState = getTcpState(context, reload);
        if (serviceStopped || tcpState) {
            Logger.dd(TAG, "The service is stopped, it will give up all the actions until you call resumePush method to resume the service. serviceStopped:" + serviceStopped + ",tcpState:" + tcpState);
            return true;
        }
        if (!getUPSState(context)) {
            Logger.dd(TAG, "The service is stopped, it will give up all the actions until you call JPushUPSManager.trunOn method to resume the service.");
            return true;
        }
        if (!Sp.get(context, Key.UPSRegister())) {
            Logger.dd(TAG, "The service is stopped, it will give up all the actions until you call JPushUPSManager.registerToken method to resume the service.");
            return true;
        }

        return false;
    }

    public static boolean checkStoped(Context context, int flag) {
        if (flag != 0) {
            if (getServiceStoppedFlag(context) >= 1) {
                Logger.ww(TAG, "The service is stopped, it will give up all the actions until you call resumePush method to resume the service. checkStoped");
                return true;
            }
        }
        if (flag != 1) {
            if (!getUPSState(context)) {
                Logger.ww(TAG, "The service is stopped, it will give up all the actions until you call JPushUPSManager.trunOn method to resume the service.");
                return true;
            }
        }
        if (flag != 2) {
            if (!Sp.get(context, Key.UPSRegister())) {
                Logger.ww(TAG, "The service is stopped, it will give up all the actions until you call JPushUPSManager.registerToken method to resume the service.");
                return true;
            }
        }
        return false;
    }

    private static final String KEY_LAST_SET_MOBILE_NUMBER = "mobile_number";

    public static String getLastSaveMobileNumber(Context context) {
        String str = getSp(context).getString(KEY_LAST_SET_MOBILE_NUMBER, null);
        if (!TextUtils.isEmpty(str)) {
            str = Secure.aesDecrypt(str, AES_ENCRYPTION_SEED);
        }
        return str;
    }

    public static void setLastSaveMobileNumber(Context context, String mobileNumber) {
        if (!TextUtils.isEmpty(mobileNumber)) {
            mobileNumber = Secure.aesEncrypt(mobileNumber, AES_ENCRYPTION_SEED);
        }
        getSp(context).edit().putString(KEY_LAST_SET_MOBILE_NUMBER, mobileNumber).apply();
    }

    //是否允许通知.
    private static final String KEY_NOTIFICATION_ENABLED = "notification_enabled";

    public static void setNotificationEnabled(Context context, boolean enableFlag) {
        getSp(context).edit().putBoolean(KEY_NOTIFICATION_ENABLED, enableFlag).apply();
    }

    public static boolean isNotificationEnabled(Context context) {
        return getSp(context).getBoolean(KEY_NOTIFICATION_ENABLED, true);
    }

    // 允许的推送时间
    private static final String KEY_PUSH_TIME = "setting_push_time";//pushtime

    public static String getPushTime(Context context) {
        return getSp(context).getString(KEY_PUSH_TIME, "");
    }

    public static void setPushTime(Context context, String pushTime) {
        getSp(context).edit().putString(KEY_PUSH_TIME, pushTime).apply();
    }

    //静默推送时间
    private static final String KEY_SILENCE_PUSH_TIME = "setting_silence_push_time";

    public static String getSilencePushTime(Context context) {
        return getSp(context).getString(KEY_SILENCE_PUSH_TIME, "");
    }

    public static void setSilencePushTime(Context context, String sliencePushTime) {
        getSp(context).edit().putString(KEY_SILENCE_PUSH_TIME, sliencePushTime).apply();
    }

    // 推送的最大通知数;默认5条
    private static final String KEY_NOTIFICATION_MAX_NUM = "notification_num";

    public static void setNotificationMaxNum(Context context, int maxNum) {
        getSp(context).edit().putInt(KEY_NOTIFICATION_MAX_NUM, maxNum).apply();
    }

    public static int getNotificationMaxNum(Context context) {
        return getSp(context).getInt(KEY_NOTIFICATION_MAX_NUM, JPushInterface.DEFAULT_NOTIFICATION_NUM);
    }


    /**
     * 新的Tag/alias 协议中当返回server_unavaliable 时,需要增加一个新的tag/alias操作的冻结时间,默认冻结时间为0
     */
    private static final String KEY_TAGA_ALIAS_ACTION_FREEZE_ENDTIME = "TAFreezeEndTime";
    private static final String KEY_TAGA_ALIAS_ACTION_FREEZE_SetTime = "TAFreezeSetTime";
    private static final long MAX_TAG_ALIAS_FREEZE_TIME_DU = 30 * 60;

    /**
     * @param context
     * @param freezeTime tag/alias需要被冻结的时间,单位为秒
     */
    public static void setTagAliasFreezeEndTime(Context context, long freezeTime) {
        if (freezeTime < 0) {
            Logger.w(TAG, "freeze end time was incorrect!");
            return;
        }
        if (freezeTime > MAX_TAG_ALIAS_FREEZE_TIME_DU) {
            Logger.i(TAG, "freeze end time was greate than half an hour");
            freezeTime = MAX_TAG_ALIAS_FREEZE_TIME_DU;
        }
        getSp(context).edit().putLong(KEY_TAGA_ALIAS_ACTION_FREEZE_SetTime, System.currentTimeMillis())
                .putLong(KEY_TAGA_ALIAS_ACTION_FREEZE_ENDTIME, freezeTime * 1000).apply();
    }

    /**
     * @return tag/alias 操作是否被冻结住
     */
    public static boolean isTagAliasActionFreezed(Context context) {
        long freezeTime = getSp(context).getLong(KEY_TAGA_ALIAS_ACTION_FREEZE_ENDTIME, -1);
        if (freezeTime > MAX_TAG_ALIAS_FREEZE_TIME_DU) {
            freezeTime = 0;
        }
        long lastSetFreezeTime = getSp(context).getLong(KEY_TAGA_ALIAS_ACTION_FREEZE_SetTime, -1);

        if (freezeTime == -1 || lastSetFreezeTime == -1) {
            return false;
        }
        /**
         * 1. 用户改变时间戳,将时间往以前调,将tag/alias操作通借状态清除
         * 2. 用户没有操作系统时间,但是此时已经处于冻结状态之外允许tag/alias操作,并且清除之前tag/alias的冻结时间记录
         * */
        if ((System.currentTimeMillis() - lastSetFreezeTime < 0) ||
                ((System.currentTimeMillis() - lastSetFreezeTime) > freezeTime)) {
            getSp(context).edit().putLong(KEY_TAGA_ALIAS_ACTION_FREEZE_SetTime, -1)
                    .putLong(KEY_TAGA_ALIAS_ACTION_FREEZE_ENDTIME, -1).apply();
            Logger.w(TAG, "incorrect timestamp");
            return true;
        }
        return false;
    }

    // 展示通知的样式类型
    private static final String KEY_SAVED_CUSTOM_BUILDER = "jpush_save_custom_builder";

    public static void setCustomBuilder(Context context, String id, String value) {
        getSp(context).edit().putString(KEY_SAVED_CUSTOM_BUILDER + id, value).apply();
    }

    public static String getCustomBuilder(Context context, String paramKey) {
        String string = getSp(context).getString(KEY_SAVED_CUSTOM_BUILDER + paramKey, "");
        if (TextUtils.isEmpty(string)) {
            string = context.getSharedPreferences(OLD_SP_FILE, Context.MODE_PRIVATE).getString(KEY_SAVED_CUSTOM_BUILDER + paramKey, "");
            setCustomBuilder(context, paramKey, string);
        }
        return string;
    }

    public static boolean getJCoreStop(Context context) {
        return context.getSharedPreferences(OLD_SP_FILE, Context.MODE_PRIVATE).getBoolean("is_tcp_close", false);
    }

    private static final String KEY_GEOFENCE_INTERVAL = "geofence_interval";

    public static void setGeofenceInterval(Context context, long interval) {
        getSp(context).edit().putLong(KEY_GEOFENCE_INTERVAL, interval).apply();
    }

    public static long getGeofenceInterval(Context context, long defaultValue) {
        long interval = getSp(context).getLong(KEY_GEOFENCE_INTERVAL, -1l);
        if (interval == -1) {
            interval = context.getSharedPreferences(OLD_SP_FILE, Context.MODE_PRIVATE).getLong(KEY_GEOFENCE_INTERVAL, -1);
            if (interval != -1) {
                setGeofenceInterval(context, interval);
            }
        }
        if (interval == -1) {
            interval = defaultValue;
        }
        return interval;
    }

    private static final String KEY_GEOFENCE_MAX_NUM = "geofence_max_num";

    public static void setGeofenceMaxNum(Context context, int num) {
        getSp(context).edit().putInt(KEY_GEOFENCE_MAX_NUM, num).apply();
    }

    public static int getGeofenceMaxNum(Context context, int defaultVale) {
        int num = getSp(context).getInt(KEY_GEOFENCE_MAX_NUM, -1);
        if (num == -1) {
            num = context.getSharedPreferences(OLD_SP_FILE, Context.MODE_PRIVATE).getInt(KEY_GEOFENCE_MAX_NUM, -1);
            if (num != -1) {
                setGeofenceMaxNum(context, num);
            }
        }
        if (num == -1) {
            num = defaultVale;
        }
        return num;
    }

    private static final String KEY_GEOFENCE_PULL_ENABLE = "geofence_pull_enable";

    public static void setGeofencePullEnable(Context context, boolean isEnable) {
        getSp(context).edit().putBoolean(KEY_GEOFENCE_PULL_ENABLE, isEnable).apply();
    }

    public static boolean isGeofencePullEnable(Context context) {
        return getSp(context).getBoolean(KEY_GEOFENCE_PULL_ENABLE, false);
    }

    private static final String KEY_GEOFENCE_PULL_LIMIT = "geofence_pull_limit";

    public static void setGeofencepullLimit(Context context, String limitJson) {
        getSp(context).edit().putString(KEY_GEOFENCE_PULL_LIMIT, limitJson).apply();
    }

    public static String getGeofencePullLimit(Context context) {
        return getSp(context).getString(KEY_GEOFENCE_PULL_LIMIT, "");
    }

    private static final String KEY_GEOFENCE_LAST_PULL_STATE = "geofence_last_pull_state";

    public static void setGeofenceLastPullState(Context context, String pullJson) {
        getSp(context).edit().putString(KEY_GEOFENCE_LAST_PULL_STATE, pullJson).apply();
    }

    public static String getGeofenceLastPullState(Context context) {
        return getSp(context).getString(KEY_GEOFENCE_LAST_PULL_STATE, "");
    }

    private static final String KEY_GEOFENCE_ENABLE = "push_geofence_enable";

    public static void setGeofenceEnable(Context context, boolean isEnable) {
        getSp(context).edit().putBoolean(KEY_GEOFENCE_ENABLE, isEnable).apply();
    }

    public static boolean isGeofenceEnable(Context context) {
        return getSp(context).getBoolean(KEY_GEOFENCE_ENABLE, true);
    }

    private static final String KEY_LINK_MERGE_ENABLE = "push_link_enable";

    public static void setLinkMergeEnable(Context context, boolean isEnable) {
        getSp(context).edit().putBoolean(KEY_LINK_MERGE_ENABLE, isEnable).apply();
    }

    public static boolean isLinkMergeEnable(Context context) {
        return getSp(context).getBoolean(KEY_LINK_MERGE_ENABLE, true);
    }
    private static final String KEY_DATA_INSIGHTS_ENABLE = "push_data_insights_enable";

    public static void setDataInsightsEnable(Context context, boolean isEnable) {
        getSp(context).edit().putBoolean(KEY_DATA_INSIGHTS_ENABLE, isEnable).apply();
    }

    public static boolean isDataInsightsEnable(Context context) {
        return getSp(context).getBoolean(KEY_DATA_INSIGHTS_ENABLE, true);
    }

    private static final String KEY_NOTIFICATION_CALL_BACK_ENABLE = "push_notification_callback_enable";

    public static void setNotificationCallBackEnable(Context context, boolean isEnable) {
        getSp(context).edit().putBoolean(KEY_NOTIFICATION_CALL_BACK_ENABLE, isEnable).apply();
    }

    public static boolean getNotificationCallBackEnable(Context context) {
        return getSp(context).getBoolean(KEY_NOTIFICATION_CALL_BACK_ENABLE, false);
    }

    private static final String KEY_SMART_PUSH_ENABLE = "push_smart_enable";

    public static void setSmartPushEnable(Context context, boolean isEnable) {
        getSp(context).edit().putBoolean(KEY_SMART_PUSH_ENABLE, isEnable).apply();
    }

    public static boolean isSmartPushEnable(Context context) {
        return getSp(context).getBoolean(KEY_SMART_PUSH_ENABLE, true);
    }

    private static final String KEY_PCONFIG_LAST_TIME = "p_last_time";

    public static void setPConfigLastTime(Context context, long curTimeMillSec) {
        getSp(context).edit().putLong(KEY_PCONFIG_LAST_TIME, curTimeMillSec).apply();
    }

    public static long getPConfigLastTime(Context context) {
        return getSp(context).getLong(KEY_PCONFIG_LAST_TIME, 0L);
    }

    public static void setRegisterType(Context context, int type) {
        Sp.set(context, Key.registerType().set(type));
    }

    public static int getRegisterType(Context context) {
        return Sp.get(context, Key.registerType());
    }

    public static void setJAppKey(Context context, String preKey, String jAppKey) {
        Sp.set(context, Key.JAppKey(preKey).set(jAppKey));
    }

    public static String getJAppKey(Context context, String preKey) {
        return Sp.get(context, Key.JAppKey(preKey));
    }

    public static void setMAppKey(Context context, String preKey, String mAppKey) {
        Sp.set(context, Key.MAppKey(preKey).set(mAppKey));
    }

    public static String getMAppKey(Context context, String preKey) {
        return Sp.get(context, Key.MAppKey(preKey));
    }

    public static void setMAppId(Context context, String preKey, String mAppId) {
        Sp.set(context, Key.MAppId(preKey).set(mAppId));
    }

    public static String getMAppId(Context context, String preKey) {
        return Sp.get(context, Key.MAppId(preKey));
    }

    public static void setMAppSecret(Context context, String preKey, String mAppSecret) {
        Sp.set(context, Key.MAppSecret(preKey).set(mAppSecret));
    }

    public static String getMAppSecret(Context context, String preKey) {
        return Sp.get(context, Key.MAppSecret(preKey));
    }

    private static final String KEY_SSP_LAST_COUNT = "push_ssp_last_state";

    public static void setSSPLastState(Context context, String state) {
        getSp(context).edit().putString(KEY_SSP_LAST_COUNT, state).apply();
    }

    public static String getSSPLastState(Context context) {
        return getSp(context).getString(KEY_SSP_LAST_COUNT, 0 + "," + 0);
    }

    private static final String KEY_IN_APP_LAST_COUNT = "push_inapp_last_state";

    public static void setInAppLastState(Context context, String state) {
        getSp(context).edit().putString(KEY_IN_APP_LAST_COUNT, state).apply();
    }

    public static String getInAppLastState(Context context) {
        return getSp(context).getString(KEY_IN_APP_LAST_COUNT, 0 + "," + 0);
    }

    //广告代码位兜底频控
    private static final String KEY_IN_APP_POS_STATE = "push_inapp_pos_state";

    public static void setInAppPosState(Context context, String state) {
        getSp(context).edit().putString(KEY_IN_APP_POS_STATE, state).apply();
    }

    public static String getInAppPosState(Context context) {
        return getSp(context).getString(KEY_IN_APP_POS_STATE, "");
    }

    //广告样式频控,仅支持间隔频控
    private static final String KEY_AD_STYLE_STATE = "ad_style_state";

    public static void setAdStyleState(Context context, String state) {
        getSp(context).edit().putString(KEY_AD_STYLE_STATE, state).apply();
    }

    public static String getAdStyleState(Context context) {
        return getSp(context).getString(KEY_AD_STYLE_STATE, "");
    }

    private static final String KEY_LATEST_SSP = "push_ssp_last_info";

    public static void setLatestSsp(Context context, String sspInfo) {
        //sspInfo: notificationId + (title+content)-md5 + displayTime = "notificationId,md5,time)
        getSp(context).edit().putString(KEY_LATEST_SSP, sspInfo).apply();
    }

    public static String getLatestSsp(Context context) {
        SharedPreferences sp = Sp.reload(context, JPUSH_PREF);
        if (sp == null) {
            sp = getSp(context);
        }
        return sp.getString(KEY_LATEST_SSP, 0 + ","
                + "" + "," + 0);
    }

    private static final String KEY_LATEST_IN_APP = "push_inapp_last_info";

    public static void setLatestInApp(Context context, String sspInfo) {
        getSp(context).edit().putString(KEY_LATEST_IN_APP, sspInfo).apply();
    }

    public static String getLatestInApp(Context context) {
        SharedPreferences sp = Sp.reload(context, JPUSH_PREF);
        if (sp == null) {
            sp = getSp(context);
        }
        return sp.getString(KEY_LATEST_IN_APP, "" + "," + 0);
    }
}
