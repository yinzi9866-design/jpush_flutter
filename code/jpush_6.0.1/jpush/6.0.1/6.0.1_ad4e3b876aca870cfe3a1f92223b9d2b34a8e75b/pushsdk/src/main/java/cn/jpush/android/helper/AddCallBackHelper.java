package cn.jpush.android.helper;


import android.content.Context;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import cn.jpush.android.local.ActionHelper;
import cn.jpush.android.util.JRunnable;

public class AddCallBackHelper {
    private static final String TAG = "AddCallBackHelper";

    private static final Map<String, ActionHelper.CallBack> callBackCache = new ConcurrentHashMap<>();
    private static final Map<String, Object> eventTypeMap = new ConcurrentHashMap<>();

    public static void addCallBack(Context context, String clazz) {
        Logger.d(TAG, "addCallBack context: " + context + ", clazz: " + clazz);
        if (callBackCache.containsKey(clazz)) {
            return;
        }
        try {
            Class<?> clazzObj = Class.forName(clazz);
            boolean assignableFrom = ActionHelper.CallBack.class.isAssignableFrom(clazzObj);
            if (assignableFrom) {
                try {
                    ActionHelper.CallBack instance = (ActionHelper.CallBack) clazzObj.newInstance();
                    callBackCache.put(clazz, instance);
                    Logger.d(TAG, "addCallBack success: " + instance);
                    instance.onData(context, ActionHelper.CallBack.TYPE_ADD_CALLBACK_SUCCESS, eventTypeMap);
                } catch (Throwable e) {
                    Logger.d(TAG, "addCallBack error: " + e.getMessage());
                }
            }
        } catch (Throwable e) {
            Logger.d(TAG, "addCallBack error2: " + e.getMessage());
        }
    }

    public static void onRegister(Context context, String registrationId) {
        Logger.d(TAG, "onRegister context: " + context + ", registrationId: " + registrationId);

        try {
            onData(context, ActionHelper.CallBack.TYPE_REGISTER, registrationId);
        } catch (Throwable e) {
            Logger.d(TAG, "onRegister error: " + e.getMessage());
        }

    }

    public static void onConnected(Context context, boolean isConnected) {
        Logger.d(TAG, "onConnected context: " + context + ", isConnected: " + isConnected);
        try {
            onData(context, ActionHelper.CallBack.TYPE_TCP_CONNECTED, isConnected);
        } catch (Throwable e) {
            Logger.d(TAG, "onConnected error: " + e.getMessage());
        }

    }

    private static void onData(Context context, String type, Object object) {
        Logger.d(TAG, "onData context: " + context + ", type: " + type + ", object: " + object);
        JCoreHelper.futureExecutor(context, new JRunnable("add_call_back") {
            @Override
            public void JRun() {
                // 缓存事件类型
                try {
                    eventTypeMap.put(type, object);
                } catch (Throwable e) {
                    Logger.d(TAG, "onData error: " + e.getMessage());
                }

                try {
                    for (ActionHelper.CallBack callBack : callBackCache.values()) {
                        try {
                            Logger.d(TAG, "onData callBack: " + callBack + ", type: " + type + ", object: " + object);
                            callBack.onData(context, type, object);
                        } catch (Throwable e) {
                            Logger.d(TAG, "onData error1: " + e.getMessage());
                        }
                    }
                } catch (Throwable e) {
                    Logger.d(TAG, "onData error2: " + e.getMessage());
                }
            }
        });
    }


}
