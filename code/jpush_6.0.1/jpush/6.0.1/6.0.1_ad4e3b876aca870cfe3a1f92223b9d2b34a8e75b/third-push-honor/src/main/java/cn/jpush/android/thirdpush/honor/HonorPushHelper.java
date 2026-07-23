package cn.jpush.android.thirdpush.honor;

import android.app.Service;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.ServiceInfo;
import android.os.Build;
import android.os.Bundle;
import android.text.TextUtils;

import com.hihonor.push.sdk.HonorPushCallback;
import com.hihonor.push.sdk.HonorPushClient;

import org.json.JSONObject;

import cn.jpush.android.cache.Key;
import cn.jpush.android.cache.Sp;
import cn.jpush.android.helper.JCoreHelper;
import cn.jpush.android.helper.Logger;
import cn.jpush.android.thirdpush.honor.BuildConfig;
public class HonorPushHelper {
    private static final String TAG = "HonorPushHelper";

    public static final byte PLATFORM_HONOR = 7;

    public static final String HONOR = "honor";
    public static final String APP_KEY = "honor_appkey";
    private static String APP_ID = "";
    private static final String HONOR_APPID = "com.hihonor.push.app_id";
    private static final String HONOR_VERSION = "com.hihonor.push.sdk_version";
    private static final String HONOR_SP_NAME = "com.honor.push_preferences.appconfig_v1";
    private static final String KEY_APP_ID = "hihonor_app_id";
    private static final String KEY_HONOR_ID = "HONOR_APPID";

    private static boolean isInit;
    private static boolean isSupport;
    private static Bundle configBundle;
//    private static boolean isTokenReported = false;
//    private static String honorToken;

    public static boolean isSupport(Context context) {
        init(context);
        return isSupport;
    }

    public synchronized static void init(Context context) {
        if (isInit) {
            return;
        }
        if (context == null) {
            Logger.d(TAG, "context is null");
            return;
        }
        String manufacturer = "";
        try {
            manufacturer = Build.MANUFACTURER;
        } catch (Throwable e) {
            Logger.ww(TAG, "get manufacturer error:" + e);
        }
        if (checkCanInvokeHonorSDK(context)) {
            isSupport = true;
            if (!HONOR.equalsIgnoreCase(manufacturer)) {
                //这里统计下非HONOR厂商，但支持荣耀推送情况
                sendException(context, HonorPushManager.KEY_VENDOR_PUSH_MANUFACTURE_UNKNOWN, "hr: " + manufacturer);
            }
        }
        Logger.kd(TAG, (isSupport ? "support " : "not support ") + HONOR);
        isInit = true;
    }

    private static boolean checkCanInvokeHonorSDK(Context context) {
        boolean ret = false;
        try {
            boolean isSupport = HonorPushClient.getInstance().checkSupportHonorPush(context);
            Logger.d(TAG, "isSupport=" + isSupport);
            if (isSupport) {
                ret = checkService(context);
            }
        } catch (Throwable e) {
            Logger.ee(TAG, "Please check *.jar files your project depends on, can't load class - com.hihonor.push.sdk.HonorInstanceId \nerror:" + e);
            throw new RuntimeException("Please check *.jar files your project depends on.", e);
        }
        return ret;
    }


    private static boolean checkService(Context context) {
        try {
            ServiceInfo service = getSubService(context, context.getPackageName(), com.hihonor.push.sdk.HonorMessageService.class);
            if (service != null) {
                Logger.dd(TAG, "found service:" + service.name);
                return true;
            } else {
                Logger.ww(TAG, "AndroidManifest.xml missing service extends honor's PushService");
                return false;
            }
        } catch (Throwable e) {
            Logger.ww(TAG, "checkService error:" + e);
            return false;
        }
    }

    private static ServiceInfo getSubService(Context context, String packageName, Class<? extends Service> cls) {
        if (context == null || TextUtils.isEmpty(packageName) || cls == null) {
            Logger.w(TAG, "Action - hasComponent, invalid param, context:" + context + ",packageName:" + packageName + ",cls:" + cls);
            return null;
        }
        try {
            PackageInfo pkgInfo = JCoreHelper.getPackageInfo(context, packageName, PackageManager.GET_SERVICES);
            if (pkgInfo == null || pkgInfo.services == null || pkgInfo.services.length == 0) {
                return null;
            }

            for (ServiceInfo service : pkgInfo.services) {
                try {
                    // 直接调用 Class.forName(name）会导致初始化其他类的静态代码块和静态变量,通过调用 Class.forName（name,false,classloader）可以防止类初始化。
                    if (cls.isAssignableFrom(Class.forName(service.name, false, cls.getClassLoader()))) {
                        if (service.enabled) {
                            return service;
                        }
                    }
                } catch (Throwable e) {
                }
            }
        } catch (Throwable e) {
            Logger.ww(TAG, "getReceiver error:" + e);
        }
        return null;
    }

    public static void register(Context context, Bundle bundle) {
        try {
            configBundle = bundle;
            init(context);
            if (TextUtils.isEmpty(getAppID(context))) {
                sendException(context, HonorPushManager.KEY_VENDOR_PUSH_APP_KEY_MISS);
                Logger.ke(TAG, "honor sdk  appid was empty,please check your manifest config");
                return;
            }
            HonorPushClient.getInstance().init(context, false);
        } catch (Throwable throwable) {
            sendException(context, HonorPushManager.KEY_VENDOR_PUSH_INIT_UNKNOWN_EXCEPTION);
            Logger.e(TAG, "#unexpected - register error:", throwable);
        }

    }

    public static String getToken(final Context context, boolean isNeedReport) {
        try {
            if (context == null) {
                Logger.d(TAG, "context is null");
                return null;
            }
            if (TextUtils.isEmpty(getAppID(context))) {
                return null;
            }
            HonorPushClient.getInstance().getPushToken(new HonorPushCallback<String>() {
                @Override
                public void onSuccess(String token) {
                    Logger.ki(TAG, "get honor token success:" + token);
                    Logger.ki(TAG, "isNeedReport:" + isNeedReport);
                    if (isNeedReport && !TextUtils.isEmpty(token)) {
                        sendToken(context, token);
                    }
                    sendException(context,"0");

                }

                @Override
                public void onFailure(int i, String s) {
                    Logger.ki(TAG, "get honor token onFailure code=" + i + " msg=" + s);
                    sendException(context,String.valueOf(i));
                }
            });
        } catch (Throwable throwable) {
            Logger.kw(TAG, "get token error:" + throwable.getMessage());
        }
        return null;
    }

    private static void sendException(Context context, String code, String extra) {
        try {
            Bundle bundle = new Bundle();
            bundle.putString(HonorPushManager.KEY_CODE, code);
            JSONObject object = new JSONObject();
            object.put(HonorPushManager.KEY_ROM_TYPE, String.valueOf(PLATFORM_HONOR));
            object.put(HonorPushManager.KEY_PLUGIN_SDK_VER, BuildConfig.plugin_sdk_version_name);
            object.put(HonorPushManager.KEY_VENDOR_SDK_VER, getVendorSDKVersionName(context));
            object.put(HonorPushManager.KEY_EXTRA, extra);
            bundle.putString(HonorPushManager.KEY_EXTRA, object.toString());
            HonorPushManager.doAction(context, HonorPushManager.ACTION_SEND_EXCEPTION, bundle);
        } catch (Throwable throwable) {
        }
    }

    private static void sendException(Context context, String code) {
        sendException(context, code, "");
    }

    public static String getAppID(Context context) {
        if (!TextUtils.isEmpty(APP_ID)) {
            return APP_ID;
        }
        if (context == null) {
            Logger.ww(TAG, "getAppID error context was null");
            return null;
        }

        APP_ID = loadAppIdFromMeta(context);

        return APP_ID;
    }

    private static String sdkVersionName;

    public static String getVendorSDKVersionName(Context context) {
        if (!TextUtils.isEmpty(sdkVersionName)) {
            return sdkVersionName;
        }
        try {
//            Bundle metaData = getMetaData(context);
//            if (metaData == null) {
//                Logger.d(TAG, "NO meta data defined in manifest.");
//                return "";
//            }
            sdkVersionName = getMetaData(context, HONOR_VERSION);
        } catch (Throwable e) {
            Logger.ww(TAG, "get honor version from meta error:" + e);
        }
        return sdkVersionName;
    }

    private static Bundle mMetaData;

    private static String getMetaData(Context context, String key) {
        try {
            if (mMetaData == null) {
                ApplicationInfo ai = context.getPackageManager().getApplicationInfo(context.getPackageName(), PackageManager.GET_META_DATA);
                if (null == ai) {
                    Logger.w(TAG, "metadata: Can not get metaData from ApplicationInfo");
                    return null;
                }
                mMetaData = ai.metaData;
            }

            if (null != mMetaData) {
                Object o = mMetaData.get(key);
                if (null != o) {
                    return String.valueOf(o);
                }
            } else {
                Logger.w(TAG, "NO meta data defined in manifest.");
            }
        } catch (Throwable throwable) {
            Logger.ww(TAG, "get  meta error:" + throwable);
        }
        return "";
    }

    private static void updateHonorSpConfig(Context context) {
        if (!TextUtils.isEmpty(APP_ID)) {
            SharedPreferences vivoSp = context.getSharedPreferences(HONOR_SP_NAME, Context.MODE_PRIVATE);
            if (null != vivoSp) {
                SharedPreferences.Editor editor = vivoSp.edit();
                if (null != editor) {
                    editor.putString(KEY_APP_ID, APP_ID);
                    editor.apply();
                    Logger.d(TAG, "update appkey config success");
                }
            }
        }
    }

    /**
     * 从AndroidManifest 的 meta 中获取 appid
     *
     * @param context
     * @return
     */
    private static String loadAppIdFromMeta(Context context) {
        String appid = "";
        try {

            if (null != configBundle) {
                APP_ID = configBundle.getString(KEY_HONOR_ID);
                if (!TextUtils.isEmpty(APP_ID)) {
                    if (APP_ID.startsWith("appid=")) {
                        APP_ID = appid.replace("appid=", "");
                    }
                    Logger.d(TAG, "use config data, appid: " + APP_ID);
                    updateHonorSpConfig(context);
                    return APP_ID;
                }
            }
            appid = getMetaData(context, HONOR_APPID);
            if (!TextUtils.isEmpty(appid) && appid.startsWith("appid=")) {
                appid = appid.replace("appid=", "");
            }

        } catch (Throwable e) {
            Logger.ww(TAG, "get honor appId from meta error:" + e);
        }
        Logger.kd(TAG, "get honor appId from meta - " + HONOR_APPID + " value:" + appid);
        return appid;

    }

    public static byte getRomType(Context context) {
        return PLATFORM_HONOR;
    }

    public static boolean isNeedClearToken(Context context) {
        String jpushAppKey = JCoreHelper.getAppKey(context);
        if (TextUtils.isEmpty(jpushAppKey)) {
            Logger.ii(TAG, "jpush appkey is empty,need not clear plugin rid");
            return false;
        }
        String cacheAppInfo = Sp.get(context, Key.ThirdPush_ClearFlag());
        String currentAppInfo = HonorPushManager.toHash(jpushAppKey + JCoreHelper.getJCoreSDKVersionInt() + JCoreHelper.getJPushSDKVersionInt());
        if (TextUtils.isEmpty(cacheAppInfo)) {
            Sp.set(context, Key.ThirdPush_ClearFlag().set(currentAppInfo));
            return false;
        }
        if (TextUtils.isEmpty(currentAppInfo)) {
            //MD5失败时清除一下
            return true;
        }
        if (!TextUtils.equals(cacheAppInfo, currentAppInfo)) {
            Sp.set(context, Key.ThirdPush_ClearFlag().set(currentAppInfo));
            return true;
        }
        return false;
    }

    public static void sendToken(Context context, String token) {
        try {
            Bundle bundle = new Bundle();
            bundle.putString(HonorPushManager.KEY_TTOKEN, token);
            bundle.putByte(HonorPushManager.KEY_PLATFORM, PLATFORM_HONOR);
            HonorPushManager.doAction(context, HonorPushManager.ACTION_RREGISTER_TTOKEN, bundle);
        } catch (Throwable throwable) {
            Logger.w(TAG, "sendToken error:" + throwable.getMessage());
        }
    }
}
