package cn.jpush.android.local;

import android.app.Activity;
import android.app.Application;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ComponentInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.os.Build;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Base64;

import java.lang.reflect.Method;
import java.util.List;

import cn.jiguang.api.JCoreManager;
import cn.jiguang.internal.JConstants;
import cn.jpush.android.BuildConfig;
import cn.jpush.android.briage.JPushActionConstants;
import cn.jpush.android.cache.PushConfig;
import cn.jpush.android.helper.JCoreHelper;
import cn.jpush.android.helper.Logger;
import cn.jpush.android.message.PushEntity;
import cn.jpush.android.notification.NotificationHelper;
import cn.jpush.android.service.JCommonService;
import cn.jpush.android.service.JPushMessageReceiver;
import cn.jpush.android.util.AndroidUtil;

public class JPushConstants {
    private static final String TAG = "JPushConstants";
    public static int SDK_VERSION_CODE = BuildConfig.VERSION_CODE;
    public static String SDK_VERSION_NAME = BuildConfig.VERSION_NAME;
    public static int BUILD_ID = BuildConfig.Build_ID;
    public static String GIT_COMMIT_HASH = BuildConfig.GIT_COMMIT_HASH;
    public static String SDK_NAME = BuildConfig.SDK_NAME;
    public static boolean SUPPORT_DY = JConstants.SUPPORT_DY;
    public static final String SDK_TYPE = "JPUSH";
    public static final String ENCODING_UTF_8 = "UTF-8";
    public static final String HTTP_PRE = "http://";
    public static final String HTTPS_PRE = "https://";

    public static boolean THIRD_ENABLE = true;
    public static boolean IS_HB_PERIOD_ENABLE = true;//Inapp心跳是否启用，放在这避免动态加载设置值失效

    private static boolean tcpConnected;
    public static final boolean IG = BuildConfig.IS_FOR_GOOGLE_PLAY_USE;
    public static Context mApplicationContext;

    private static Bundle configBundle;

    //just for qa test
    public static class TEST_CONFIG {
        //inapp动画配置文件url，文件版本配置
        public static String TEST_FILE_URL = "";
        public static String TEST_FILE_VERSION = "";
    }

    public static Context getAppContext(Context context) {
        if (mApplicationContext == null && context != null) {
            mApplicationContext = context.getApplicationContext();
        }
        return mApplicationContext;
    }

    public static void init(Context context) {
        getAppContext(context);
        initPageLifecycle(context);
    }

    public static int isForeGround = -1;
    public static final int FORE_GROUND_UNKNOWN = -1;
    public static final int FORE_GROUND = 0;
    public static final int FORE_GROUND_NO = 1;

    public static boolean canGetLbsInBackGround(Context context) {
        //兼容Android Q如果是后台需检查是否有权限
        if (isAndroidQ(context, true, "canGetLbsInBackGround")) {
            if (isForeGround == FORE_GROUND_NO && !AndroidUtil.hasPermission(context, "android.permission.ACCESS_BACKGROUND_LOCATION")) {
                Logger.ww(TAG, "app is not in foreground and no android.permission.ACCESS_BACKGROUND_LOCATION");
                return false;
            } else if (isForeGround == FORE_GROUND_UNKNOWN && !AndroidUtil.hasPermission(context, "android.permission.ACCESS_BACKGROUND_LOCATION")) {
                Logger.ww(TAG, "app is unkonwn foreground stat and no android.permission.ACCESS_BACKGROUND_LOCATION");
                return false;
            }
        }
        return true;
    }

    public static void changeForegroudStat(Context context, boolean stat) {
        Logger.d(TAG, "changeForegroudStat:" + stat);
        isForeGround = stat ? 0 : 1;
        Bundle bundle = new Bundle();
        bundle.putBoolean(JPushActionConstants.ACTION.KEY.KEY_FOREGROUND_STAT, stat);
        JCoreHelper.runActionWithService(context, SDK_TYPE, JPushActionConstants.ACTION.ACTION_CHANGE_FORGROUND, bundle);
    }

    private static boolean isInitLife;

    public static synchronized void addActivityLifeCallback() {
        if (isInitLife) {
            Logger.d(TAG, "ActivityLifeCallback already initialized");
            return;
        }
        try {
            isInitLife = true;
            JCoreManager.addActivityLifeCallback(ActivityLifeCallBack.getInstance());
            Logger.d(TAG, "addActivityLifeCallback init to JCore ");
        } catch (Throwable throwable) {
            isInitLife = false;
        }
    }
    private static synchronized void initPageLifecycle(Context context) {
        //仅初始化hook机制，不再JCore.init中调用，避免JCore.init失败影响统计sdk功能
        //只在主进程进行registerActivityLifecycleCallbacks操作。
        if (null == context) {
            Logger.w(TAG, "[initPageLifecycle] context is null");
            return;
        }
        Logger.d(TAG, "initPageLifecycle init, isInitLife: " + isInitLife);
        if (isInitLife) {
            return;
        }
        //如果Activity中初始化，传入Activity context无法注册生命周期监听，这里换成application context
        context = context.getApplicationContext();

        try {
            isInitLife = true;
            defaultRegister(context, ActivityLifeCallBack.getInstance());
                Logger.d(TAG, "initPageLifecycle init to JPush ");
        } catch (Throwable throwable) {
            Logger.ww(TAG, "registerActivityLifecycleCallbacks failed:" + throwable.getMessage());
        }
    }

    private static void defaultRegister(Context context, ActivityLifeCallBack lifecycle) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.ICE_CREAM_SANDWICH && context instanceof Application) {
            String currentProcessName = AndroidUtil.getCurProcessName(context);
            String packageName = context.getPackageName();
            if (currentProcessName != null && packageName != null && context.getPackageName().equals(currentProcessName)) {
                ((Application) context).registerActivityLifecycleCallbacks(lifecycle);

                if (ActivityLifeCallBack.activityTaskCount == 0) {//since 4.2.0
                    //当用户在非Application初始化SDK，需要补充第一次的Activity生命周期回调
                    Activity activity = AndroidUtil.getCurrentActivity(context);
                    if (activity != null) {
                        lifecycle.onActivityCreated(activity, null);
                        lifecycle.onActivityStarted(activity);
                        lifecycle.onActivityResumed(activity);
                    }
                }
                Logger.d(TAG, "initPageLifecycle in main process, packageName:" + packageName + ", currentProcessName:" + currentProcessName);
            } else {
                Logger.d(TAG, "need not initPageLifecycle in other process :" + currentProcessName);
                //push4.2.0，用户service进程初始化Sdk，同步主进程，进行一次lifecycle监听注册（处理用户仅以service进程初始化SDK特殊场景）
                PushEntity entity = new PushEntity();
                entity.type = 1;//区分是需要进程同步本地lifecycle注册，还是动态更新代码中lifecycle注册。1本地；2.lifecyclde
                NotificationHelper.sendToUserReceiver(context, JPushActionConstants.MessageReceiver.SYNC_REG_LIFECYCLE, entity, null);
            }
        }
    }

    public static boolean isTcpConnected() {
        return tcpConnected;
    }

    //未做跨进程处理，只在service进程使用
    public static void setTcpConnected(boolean isConnected) {
        tcpConnected = isConnected;
    }

    private static boolean isTestAndroidQ = false;

    public static void testAndroidQ() {
        if (BuildConfig.INTERNAL_USE) {
            Logger.d(TAG, "call testAndroidQ");
            isTestAndroidQ = true;
        }
    }

    public static boolean isAndroidQ(Context context, boolean checkTarget, String msg) {
        boolean isAndroidQ = false;
        if (!checkTarget) {
            isAndroidQ = isTestAndroidQ ? Build.VERSION.SDK_INT >= 28 : Build.VERSION.SDK_INT > 28;
        } else {
            isAndroidQ = (isTestAndroidQ ? (Build.VERSION.SDK_INT >= 28) : Build.VERSION.SDK_INT > 28) && context.getApplicationInfo().targetSdkVersion > 28;
        }
        if (isAndroidQ) {
            Logger.d(TAG, "is Android Q, msg: " + msg);
        }
        return isAndroidQ;
    }

    public static Bundle getBundle() {
        return configBundle;
    }

    public static void setBundle(Bundle arg) {
        configBundle = arg;
    }

    private static final String USER_MESSAGE_RECEIVER_ACTION = "cn.jpush.android.intent.RECEIVER_MESSAGE";

    private static String messageReceiverClass;
    private static String messageReceiverProcess;
    private static Boolean isSameProcessWithJCommonReceiver;
    private static JPushMessageReceiver jPushMessageReceiver;

    public static JPushMessageReceiver getPushMessageReceiver(Context context) {
        getMessageReceiverClass(getAppContext(context));
        return jPushMessageReceiver;
    }

    public static boolean isSameProcessWithJCommonService(Context context) {
        try {
            if (isSameProcessWithJCommonReceiver != null) {
                return isSameProcessWithJCommonReceiver;
            }
            if (messageReceiverProcess == null) {
                getMessageReceiverClass(context);
            }
            ComponentInfo componentInfo = AndroidUtil.getComponentInfo(context, context.getPackageName(), JCommonService.class);
            if (componentInfo != null) {
                if (componentInfo.processName.equals(messageReceiverProcess)) {
                    Logger.dd(TAG, "same process with JCommonService");
                    isSameProcessWithJCommonReceiver = true;
                } else {
                    Logger.dd(TAG, "is not same process with JCommonService");
                    isSameProcessWithJCommonReceiver = false;
                }
                return isSameProcessWithJCommonReceiver;
            }
        } catch (Throwable throwable) {
            Logger.w(TAG, "call isSameProcessWithJCommonService failed:" + throwable.getMessage());

        }
        return false;

    }

    public static String getMessageReceiverClass(Context context) {
        if (messageReceiverClass != null) {
            return messageReceiverClass;
        }
        try {
            ComponentInfo componentInfo = AndroidUtil.getComponentInfo(context, context.getPackageName(), JPushMessageReceiver.class);
            if (componentInfo != null) {
                messageReceiverClass = componentInfo.name;
                messageReceiverProcess = componentInfo.processName;
                Logger.ii(TAG, "found messageServiceClass :" + messageReceiverClass + " at " + messageReceiverProcess + " by getComponentInfo");
                try {
                    //只在receiver所在的进程创建
                    if (messageReceiverProcess != null && messageReceiverProcess.equals(AndroidUtil.getCurProcessName(context))) {
                        jPushMessageReceiver = (JPushMessageReceiver) Class.forName(messageReceiverClass).newInstance();
                    }
//                    if (isSameProcessWithJCommonService(context)) {
//                        jPushMessageReceiver = (JPushMessageReceiver) Class.forName(messageServiceClass).newInstance();
//                    }
                } catch (Throwable e) {
//                    e.printStackTrace();
                }
            }
        } catch (Throwable throwable) {

        }

        try {
            if (TextUtils.isEmpty(messageReceiverClass)) {
                Intent intent = new Intent();
                intent.setAction(USER_MESSAGE_RECEIVER_ACTION);
                intent.setPackage(context.getPackageName());
                PackageManager packageManager = context.getPackageManager();
                Method queryBroadcastReceiversMethod = packageManager.getClass().getMethod(new String(Base64.decode("cXVlcnlCcm9hZGNhc3RSZWNlaXZlcnM=", Base64.NO_WRAP)), Intent.class, int.class);
                List<ResolveInfo> resolveInfos = (List<ResolveInfo>) queryBroadcastReceiversMethod.invoke(packageManager, intent, 0);
                for (ResolveInfo info : resolveInfos) {
                    if (info.activityInfo != null) {
                        String serviceName = info.activityInfo.name;
                        if (!TextUtils.isEmpty(serviceName)) {
                            Class<?> cls = Class.forName(serviceName);
                            if (JPushMessageReceiver.class.isAssignableFrom(cls)) {
                                messageReceiverClass = serviceName;
                                messageReceiverProcess = info.activityInfo.processName;
                                Logger.ii(TAG, "found messageReceiverClass :" + messageReceiverClass + " at " + messageReceiverProcess + " by getCommonReceiverNames");
                                try {
                                    //只在receiver所在的进程创建
                                    if (messageReceiverProcess != null && messageReceiverProcess.equals(AndroidUtil.getCurProcessName(context))) {
                                        jPushMessageReceiver = (JPushMessageReceiver) cls.newInstance();
                                    }
//                                if (isSameProcessWithJCommonService(context)) {
//                                    jPushMessageReceiver = (JPushMessageReceiver) cls.newInstance();
//                                }
                                } catch (Throwable throwable) {
//                                throwable.printStackTrace();
                                }
                                break;
                            }
                        }
                    }
                }
            }

        } catch (Throwable throwable) {
            Logger.d(TAG, "getUserServiceClass failed:" + throwable.getMessage());
        }
        if (TextUtils.isEmpty(messageReceiverClass)) {
            messageReceiverClass = "";
        }
        if (TextUtils.isEmpty(messageReceiverProcess)) {
            messageReceiverProcess = "";
        }
        return messageReceiverClass;
    }
}
