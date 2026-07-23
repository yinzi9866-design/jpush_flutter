package cn.jpush.android.statistic;

import android.content.Context;
import android.text.TextUtils;

import java.util.Map;

import cn.jpush.android.briage.JPushActionConstants;
import cn.jpush.android.cache.Key;
import cn.jpush.android.cache.Sp;
import cn.jpush.android.helper.JCoreHelper;
import cn.jpush.android.helper.JPushReportHelper;
import cn.jpush.android.helper.Logger;
import cn.jpush.android.util.JRunnable;

/**
 * jiguang longc
 * 2021/9/6
 * Description: count number of user call  interfaces
 */
public class JPushApiStatistics {
    private static final String TAG = "JPushApiStatistics";
    //清除通知 API
    public final static String API_CLEAR_NOTIFICATION_BY_ID = "JPushInterface#clearNotificationById";
    private final static String API_CLEAR_ALL_NOTIFICATIONS = "JPushInterface#clearAllNotifications";
    //设置手机号码 API
    private final static String API_SET_MOBILE_NUMBER = "JPushInterface#setMobileNumber";
    //本地通知 API
    private final static String API_ADD_lOCAL_NOTIFICATION = "JPushInterface#addLocalNotification";
    private final static String API_REMOVE_lOCAL_NOTIFICATION = "JPushInterface#removeLocalNotification";
    private final static String API_CLEAR_LOCAL_NOTIFICATIONS = "JPushInterface#clearLocalNotifications";
    //地理围栏 API
    private final static String API_SET_GEOFENCE_INTERVAL = "JPushInterface#setGeofenceInterval";
    private final static String API_SET_MAX_GEOFENCE_NUMBER = "JPushInterface#setMaxGeofenceNumber";
    private final static String API_DELETE_GEOFENCE = "JPushInterface#deleteGeofence";
    //通知开关 API
    public final static String API_GO_TO_APP_NOTIFICATION_SETTINGS = "JPushInterface#goToAppNotificationSettings";
    public final static String API_IS_NOTIFICATION_ENABLE = "JPushInterface#isNotificationEnabled";
    public final static String API_ON_NOTIFICATION_SETTINGS_CHECK = "JPushMessageReceiver#onNotificationSettingsCheck";
    private Context mContext;
    private StatisticsSp mStatisticsSp;

    private JPushApiStatistics() {
    }

    private static class SingleHolder {
        private static final JPushApiStatistics instance = new JPushApiStatistics();
    }

    public static final JPushApiStatistics getInstance() {
        return SingleHolder.instance;
    }

    public void init(Context context) {
        if (mContext == null || mStatisticsSp == null) {
            mContext = context.getApplicationContext();
            mStatisticsSp = new StatisticsSp(mContext);
        }
    }

    public void statistics(Context context, String action) {
        init(context);
        String api = "";
        switch (action) {
            //clearNotificationById
            case JPushActionConstants.ACTION.ACTION_CLEAR_NOTIFICATION_BY_ID:
                api = API_CLEAR_NOTIFICATION_BY_ID;
                break;
            //clearAllNotifications
            case JPushActionConstants.ACTION.ACTION_CLEAR_ALL_NOTIFY:
                api = API_CLEAR_ALL_NOTIFICATIONS;
                break;
            //setMobileNumber
            case JPushActionConstants.ACTION.ACTION_SET_MOBILE:
                api = API_SET_MOBILE_NUMBER;
                break;
            //addLocalNotification
            case JPushActionConstants.ACTION.ACTION_ADD_LOCAL_NOTIFICATION:
                api = API_ADD_lOCAL_NOTIFICATION;
                break;
            //removeLocalNotification
            case JPushActionConstants.ACTION.ACTION_RM_LOCAL_NOTIFICATION:
                api = API_REMOVE_lOCAL_NOTIFICATION;
                break;
            //clearLocalNotifications
            case JPushActionConstants.ACTION.ACTION_CLEAR_LOCAL_NOTIFICATION:
                api = API_CLEAR_LOCAL_NOTIFICATIONS;
                break;
            //setGeofenceInterval
            case JPushActionConstants.ACTION.ACTION_GEOFENCE_INTERVAL:
                api = API_SET_GEOFENCE_INTERVAL;
                break;
            //setMaxGeofenceNumber
            case JPushActionConstants.ACTION.ACTION_UPDATE_GEOFENCE_MAXNUM:
                api = API_SET_MAX_GEOFENCE_NUMBER;
                break;
            //deleteGeofence
            case JPushActionConstants.ACTION.ACTION_DELETE_GEOFENCE:
                api = API_DELETE_GEOFENCE;
                break;
            //goToAppNotificationSettings
            case JPushActionConstants.ACTION.ACTION_GO_TO_APP_NOTIFICATION_SETTINGS:
                api = API_GO_TO_APP_NOTIFICATION_SETTINGS;
                break;
            //isNotificationEnabled
            case JPushActionConstants.ACTION.ACTION_IS_NOTIFICATION_ENABLE:
                api = API_IS_NOTIFICATION_ENABLE;
                break;
            //API_ON_NOTIFICATION_SETTINGS_CHECK
            case JPushActionConstants.ACTION.ACTION_ON_NOTIFICATION_SETTINGS_CHECK:
                api = API_ON_NOTIFICATION_SETTINGS_CHECK;
                break;
        }
        if (TextUtils.isEmpty(api)) {
            return;
        }
        Logger.d(TAG, "  statistic api ="+api);
        JCoreHelper.normalExecutor(mContext, null, new Action(api));
    }

    class Action extends JRunnable {
        private String mApi;

        public Action(String api) {
            mApi = api;
        }

        @Override
        public void JRun() {
            try {
                if (!TextUtils.isEmpty(mApi)) {
                    mStatisticsSp.save(mApi);
                } else {
                    Map<String, Integer> mAllStatistics = mStatisticsSp.getAllStatistics();
                    if (mAllStatistics != null && mAllStatistics.size() > 0) {
                        Sp.set(mContext, Key.LastReportApiStatisticTime().set(System.currentTimeMillis()));
                        boolean isSuccess = JPushReportHelper.reportApiStatistics(mContext, mAllStatistics);
                        if (isSuccess) {
                            mStatisticsSp.clearAllData();
                        }
                    }
                }
            } catch (Throwable e) {
            }
        }
    }

    public void reportApiStatistics() {
        long mLastTime = Sp.get(mContext, Key.LastReportApiStatisticTime());
        long currentTime = System.currentTimeMillis();
        long diff =Math.abs( currentTime - mLastTime);
        if (mLastTime !=0 && diff < 24 * 60 * 60 * 1000) {
            Logger.dd(TAG, "Less 24 hours since the last report so return. lastTime=" + mLastTime + " currentTime=" + currentTime + " diffTime=" + diff);
            return;
        }
        JCoreHelper.normalExecutor(mContext, null, new Action(""));
    }
}
