package cn.jpush.android.inapp.cache;

import android.content.Context;
import android.content.SharedPreferences;

public class InAppBridgeUnionSp {
    private static final String NAME = "cn.jiguang.union.ads.core.common.prefs";
    private static final String TAG = "InAppBridgeUnionSp";

    private static SharedPreferences sharedPreferences;

    private static SharedPreferences getSharedPreferences(Context context) {
        if (sharedPreferences == null) {
            sharedPreferences = context.getApplicationContext().getSharedPreferences(NAME, Context.MODE_PRIVATE);
        }
        return sharedPreferences;
    }

    /***
     * 因为联盟广告上横幅与通知转inapp，都是屏幕顶部展示，未避免二者叠加，在收到对应消息，曝光前通过判断最近另
     * 一类相同位置消息是否正在展示，并通过延时来避免这种重叠问题
     */
    private static final String KEY_IN_APP_NOTIFY_INAPP_LATEST_STATE = "notify_inapp_latest_state";
    //state格式： 最近曝光时间戳 + “," + 下发曝光时长
    public static void setNotifyInAppState(Context context, String state){
        getSharedPreferences(context).edit().putString(KEY_IN_APP_NOTIFY_INAPP_LATEST_STATE, state).apply();
    }
    private static final String KEY_IN_APP_LAST_SHOW_TIME = "key_in_app_last_show_time";
    public static void setInAppShowTime(Context context, long  time){
        getSharedPreferences(context).edit().putLong(KEY_IN_APP_LAST_SHOW_TIME, time).apply();
    }
    public static long getInAppShowTime(Context context){
       return getSharedPreferences(context).getLong(KEY_IN_APP_LAST_SHOW_TIME,-1);
    }
    //联盟上横幅广告最近曝光信息
    private static final String KEY_IN_APP_TOP_BANNER_LATEST_STATE = "top_banner_latest_state";
    public static String getUnionTopBannerState(Context context){
        return getSharedPreferences(context).getString(KEY_IN_APP_TOP_BANNER_LATEST_STATE, "");
    }
}
