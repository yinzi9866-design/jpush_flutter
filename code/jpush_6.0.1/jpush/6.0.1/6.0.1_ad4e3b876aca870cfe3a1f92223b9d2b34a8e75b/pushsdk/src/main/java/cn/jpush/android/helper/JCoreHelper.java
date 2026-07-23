package cn.jpush.android.helper;

import android.content.Context;
import android.content.pm.PackageInfo;
import android.os.Bundle;
import android.text.TextUtils;

import org.json.JSONObject;

import cn.jiguang.api.JCoreManager;
import cn.jiguang.internal.JConstants;
import cn.jpush.android.briage.JPushGobal;
import cn.jpush.android.cache.PushConfig;
import cn.jpush.android.local.JPushConstants;

public class JCoreHelper {
    private static final String TAG = "JCoreHelper";

    public static void runActionWithService(Context context, String sdkType, String internalAction, Bundle bundle) {
        JCoreManager.onEvent(context, sdkType, 3, internalAction, bundle);
    }
    /**
     * 获取RegistrationID,如果初始化失败则返回空
     *
     * @param context
     */
    public static String getRegistrationID(Context context) {
        Object o = JCoreManager.onEvent(context, JPushGobal.SDK_TYPE, 4, null, null);
        if (o instanceof String) {
            return (String) o;
        }
        return "";
    }
    /**
     * 获取RegistrationID,如果初始化失败则返回空
     *
     * @param context
     */
    public static void setChannel(Context context, String channel) {
        JCoreManager.onEvent(context, JPushGobal.SDK_TYPE, 9, channel, null);
    }
    /**
     * 获取deviceid，如果初始化失败则返回空
     *
     * @param context
     */
    public static String getDeviceId(Context context) {
        Object o = JCoreManager.onEvent(context, null, 8, null, null);
        if (o instanceof String) {
            return (String) o;
        }
        return "";
    }

    public static void openLog(Context context, Bundle bundle) {
        JCoreManager.onEvent(context, JPushGobal.SDK_TYPE, 105, null, bundle);
    }

    public static void sendData(Context context, String sdkType, int cmd, int ver, long rid, byte[] body) {
        send(context, sdkType, cmd, ver, rid, 0, body, false);
    }

    public static void sendRequest(Context context, String sdkType, int cmd, int ver, long requstId, long timeout, byte[] body) {
        send(context, sdkType, cmd, ver, requstId, timeout, body, true);

    }

    private static void send(Context context, String sdkType, int cmd, int ver, long requstId, long timeout, byte[] body, boolean isRequest) {
        Bundle bundle = new Bundle();
        bundle.putInt("cmd", cmd);
        bundle.putInt("ver", ver);
        bundle.putLong("rid", requstId);
        bundle.putLong("timeout", timeout);
        bundle.putByteArray("body", body);
        JCoreManager.onEvent(context, sdkType, isRequest ? 17 : 16, null, bundle);
    }

    public static void netMonitor(Context context, String url, String type, long reqLength, int resLenght) {
        Bundle bundle = new Bundle();
        bundle.putString("url", url);
        bundle.putString("type", type);
        bundle.putLong("req", reqLength);
        bundle.putLong("res", resLenght);
        JCoreManager.onEvent(context, JPushGobal.SDK_TYPE, 122, null, bundle);
    }

    public static boolean isContinueBusiness(Context context) {
        if (JPushGobal.JCORE_SDK_VERSION_CODE < 470) {
            return true;
        }
        Object ret = JCoreManager.onEvent(context, null, 123, null, null);
        if (ret instanceof Boolean) {
            return (Boolean) ret;
        }
        return false;
    }
//    /**
//     * 是否已经注册过了
//     * */
//    public static boolean isValidRegistered(){
//        Object o = JCoreManager.onEvent(mApplicationContext, null, 21, null, null, null);
//        if(o instanceof Boolean){
//            return (boolean) o;
//        }
//        return false;
//    }
    /**
     * 返回appkey，如果没有初始化成功有可能为空
     */
    public static String getAppKey(Context context) {
        Object o = JCoreManager.onEvent(context, null, 7, null, null);
        if (o instanceof String) {
            return (String) o;
        }
        return "";
    }

    public static boolean isAuth(Context context) {
        Object o = JCoreManager.onEvent(context, null, 98, null, null);
        if (o instanceof Boolean) {
            return (Boolean) o;
        }
        return true;
    }

    private static Integer mJCoreSDKVersion;

    public static int getJCoreSDKVersionInt() {
        if (mJCoreSDKVersion != null) {
            return mJCoreSDKVersion;
        }
        Object o = JCoreManager.onEvent(null, null, 25, null, null);
        if (o instanceof Integer) {
            mJCoreSDKVersion = (int) o;
            return mJCoreSDKVersion;
        }
        return 0;
    }

    public static boolean geoEnable(Context context) {
        try {
            if (JConstants.SDK_VERSION_INT >= 490) {
                Bundle bundle = new Bundle();
                bundle.putInt("configID", 1502);
                bundle.putBoolean("isFromJCore", true);
                Object o = JCoreManager.onEvent(null, null, 116, null, bundle);
                if (o instanceof Boolean) {
                    return (Boolean) o;
                }
            } else {
                return PushConfig.isSmartPushEnable(context) || PushConfig.isGeofenceEnable(context)||PushConfig.isDataInsightsEnable(context);
            }
        } catch (Throwable throwable) {

        }
        return true;
    }

    public static int getJPushSDKVersionInt() {
        return JPushGobal.SDK_VERSION_CODE;
    }


    public static JSONObject fillBase(Context context, JSONObject content, String type) {
        Object obj = JCoreManager.onEvent(context, JPushGobal.SDK_TYPE, 26, "", null, content, type);
        if (obj instanceof JSONObject) {
            return (JSONObject) obj;
        }
        return null;
    }

    public static void saEvent(Context context, String action, Object extra) {
        JCoreManager.onEvent(context, JPushGobal.SDK_TYPE, 56, action, null, extra);
    }

    public static void triggerSceneCheck(Context context) {
        JCoreManager.onEvent(context, JPushGobal.SDK_TYPE, 29, null, null, 3);
    }

    public static void updateDy(Context context, int id) {
        JCoreManager.onEvent(context, JPushConstants.SDK_TYPE, 65, null, null, id);
    }

    public static Object getDyInfo(Context context, int id) {
        return JCoreManager.onEvent(context, JPushGobal.SDK_TYPE, 64, null, null, id);
    }

    public static void execue(Context context, String tag, Runnable action) {
        JCoreManager.onEvent(context, JPushConstants.SDK_TYPE, 11, tag, null, action);
    }

    public static void majorExecutor(Context context, String tag, Runnable action) {
        if (JPushGobal.JCORE_SDK_VERSION_CODE >= JPushGobal.JCORE_NEW_THRD_CODE) {//238才支持线程优化调度方案
            JCoreManager.onEvent(context, JPushConstants.SDK_TYPE, 75, null, null, action);
        } else {
            execue(context, tag, action);
        }
    }

    //兼容老版本线程调度
    public static void futureExecutor(Context context, String tag, Runnable action) {
        if (JPushGobal.JCORE_SDK_VERSION_CODE >= JPushGobal.JCORE_NEW_THRD_CODE) {//238才支持线程优化调度方案
            JCoreManager.onEvent(context, JPushConstants.SDK_TYPE, 76, null, null, action);
        } else {
            execue(context, tag, action);
        }
    }

    public static void futureExecutor(Context context, Runnable action) {
        futureExecutor(context, "FUTURE", action);//兼容线程优化前jcore238
//        JCoreManager.onEvent(context, JPushConstants.SDK_TYPE, 76, null, null, action);
    }

    public static void normalExecutor(Context context, String tag, Runnable action) {
        if (JPushGobal.JCORE_SDK_VERSION_CODE >= JPushGobal.JCORE_NEW_THRD_CODE)//238才支持线程优化调度方案
            JCoreManager.onEvent(context, JPushConstants.SDK_TYPE, 77, null, null, action);
        else {
            execue(context, tag, action);
        }
    }

    public static void reportSdkType(Context context, String name, int custom, int dynamic, int ver) {
        JCoreManager.onEvent(context, JConstants.SDK_TYPE, 72, true, null, null, name, custom, dynamic, ver);
    }

//    /**
//     * 获取与后台服务器对齐的时间
//     * 如果没有初始化成功则返回当前时间
//     * */
//    public static long getReportTime(){
//        Object o = JCoreManager.onEvent(mApplicationContext, null, 19, null, null, null);
//        if(o instanceof Long){
//            return (long) o;
//        }
//        return System.currentTimeMillis()/1000;
//    }
    /**
     * 获取uid,当初始化失败时返回0
     * */
   /* public static long getUid(Context context){
        Object o = JCoreManager.onEvent(context, null, 20, null, null, null);
        if(o instanceof Long){
            return (long) o;
        }
        return 0;
    }*/

    /**
     * sdk是否被禁用
     *
     * @param context
     * @return
     */
    public static Boolean checkSdkBanned(Context context) {
        Object o = JCoreManager.onEvent(context, JPushGobal.SDK_TYPE, 82, null, null);
        if (o instanceof Boolean) {
            return (Boolean) o;
        }
        return false;
    }

    /**
     * 获取应用包名编号 return:  1&com.test1&&2&com.test2
     *
     * @param context
     * @return
     */
    private static String getPackageIndex(Context context) {
        Object o = JCoreManager.onEvent(context, JPushGobal.SDK_TYPE, 84, null, null);
        if (o instanceof String) {
            return (String) o;
        }

        return "";
    }

    /**
     * 获取uid,当初始化失败时返回0
     */
    public static long getUid(Context context) {
        Object o = JCoreManager.onEvent(context, null, 20, null, null, (Object) null);
        if (o instanceof Long) {
            return (long) o;
        }
        return 0;
    }

    /**
     * 获取本应用信息
     *
     * @param context
     * @param flag
     * @return
     */
    public static PackageInfo getPackageInfo(Context context, int flag) {
        if (null != context) {
            return getPackageInfo(context, context.getPackageName(), flag);
        }

        return null;
    }

    /**
     * 统一 getPackageInfo 接口调用
     *
     * @param context
     * @param packageName
     * @param flag
     * @return
     */
    public static PackageInfo getPackageInfo(Context context, String packageName, int flag) {
        PackageInfo packageInfo = null;
        try {
            if (context == null || TextUtils.isEmpty(packageName) || flag < 0) {
                Logger.d(TAG, "get p info failed, because param is illegal");
                return packageInfo;
            }

            if (JConstants.SDK_VERSION_INT >= 332) {//该版本JCoreSDK才支持 getPackageInfo 接口调用优化
                Object ret = JCoreManager.onEvent(context, JPushConstants.SDK_TYPE, 99, null, null, packageName, flag);
                if (ret instanceof PackageInfo) {
                    packageInfo = (PackageInfo) ret;
                }
            } else {
                packageInfo = context.getPackageManager().getPackageInfo(packageName, flag);
            }
        } catch (Throwable throwable) {
            Logger.w(TAG, "get p info failed, error: " + throwable.getMessage());
        }

        return packageInfo;
    }


    /**
     * 是否IPV6地址优先
     *
     * @param context
     * @return
     */
    public static boolean isIpv6Priority(Context context) {
        Object o = JCoreManager.onEvent(context, JPushGobal.SDK_TYPE, 121, null, null);
        if (o instanceof Boolean) {
            return (Boolean) o;
        }
        return false;
    }

    public static void initSdkType(Context context) {
        if (JConstants.SDK_VERSION_INT >= 520) {
            Bundle bundle = new Bundle();
            bundle.putString("jg_init_sdk_type", JPushConstants.SDK_TYPE);
            JCoreManager.onEvent(context, JPushGobal.SDK_TYPE, 132, null, bundle);
            JCoreManager.init(context, bundle);
        } else {
            JCoreManager.init(context);
        }

    }

    public static void registerSdkType(Context context, String appkey){
        //老版本的jcore没有这个方法
        if (JConstants.SDK_VERSION_INT >= 520) {
            Bundle bundle = new Bundle();
            bundle.putString("jg_init_sdk_type", JPushConstants.SDK_TYPE);
            JCoreManager.register(context, appkey, bundle);
        } else {
            JCoreManager.register(context, appkey);
        }
    }
}
