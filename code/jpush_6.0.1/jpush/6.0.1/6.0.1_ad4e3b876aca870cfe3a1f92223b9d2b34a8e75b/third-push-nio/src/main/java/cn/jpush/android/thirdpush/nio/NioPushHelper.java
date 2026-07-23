package cn.jpush.android.thirdpush.nio;

import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.text.TextUtils;

import com.skyui.push.sdk.SkyPushAgent;

import org.json.JSONObject;

import cn.jpush.android.cache.Key;
import cn.jpush.android.cache.Sp;
import cn.jpush.android.helper.JCoreHelper;
import cn.jpush.android.helper.Logger;

public class NioPushHelper {
    public static final String TAG = "NioPushHelper";
    public static final byte PLATFORM_NIO = 16;
    public static final String NIO = "NIO";
    public static Context mContext;
    public static final String APP_KEY = "nio_appkey";
    public static final String KEY_NIO_ID = "nio_push_app_id";
    public static String APP_ID = "";
    private static boolean isInit;
    private static boolean isSupport;
    private static Bundle configBundle;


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
        mContext = context;
        String manufacturer = "";
        try {
            manufacturer = Build.MANUFACTURER;
        } catch (Throwable e) {
            Logger.ww(TAG, "get manufacturer error:" + e);
        }
        if (NIO.equalsIgnoreCase(manufacturer) && checkCanInvokeNioSDK(context)) {
            isSupport = true;
        }
        Logger.kd(TAG, (isSupport ? "support " : "not support ") + NIO);
        isInit = true;
    }

    private static boolean checkCanInvokeNioSDK(Context context) {
        boolean ret = false;
        try {
            ret = SkyPushAgent.getPushService().isSupportPush(context);
        } catch (Throwable e) {
            Logger.ee(TAG, "Please check *.jar files your project depends on, can't load class - SkyPushAgent \nerror:" + e);
            throw new RuntimeException("Please check *.jar files your project depends on.", e);
        }
        return ret;
    }


    private static boolean checkService(Context context) {
        try {

        } catch (Throwable e) {
            Logger.ww(TAG, "checkService error:" + e);
        }
        return false;

    }


    public static void register(Context context, Bundle bundle) {
        try {
            configBundle = bundle;
            init(context);
            if (TextUtils.isEmpty(getAppID(context))) {
                sendException(NioPushManager.KEY_VENDOR_PUSH_APP_KEY_MISS);
                Logger.ke(TAG, "nio sdk  appid was empty,please check your manifest config");
                return;
            }
            if (!SkyPushAgent.getPushService().isPushResume(context)) {
                SkyPushAgent.getPushService().resumePush(context);
            }
            Logger.ke(TAG, "current package="+context.getPackageName());
            SkyPushAgent.getPushService().register(context);
            SkyPushAgent.getPushService().setPushCallback(new NioCallback());
        } catch (Throwable throwable) {
            sendException(NioPushManager.KEY_VENDOR_PUSH_INIT_UNKNOWN_EXCEPTION);
            Logger.e(TAG, "#unexpected - register error:", throwable);
        }

    }

    public static String getToken(final Context context) {
        try {
            if (context == null) {
                Logger.d(TAG, "context is null");
                return null;
            }

            return SkyPushAgent.getPushService().getRid(context);

        } catch (Throwable throwable) {
            Logger.kw(TAG, "get token error:" + throwable.getMessage());
        }
        return null;
    }

    private static void sendException(String code, String extra) {
        try {
            Bundle bundle = new Bundle();
            bundle.putString(NioPushManager.KEY_CODE, code);
            JSONObject object = new JSONObject();
            object.put(NioPushManager.KEY_ROM_TYPE, String.valueOf(PLATFORM_NIO));
            object.put(NioPushManager.KEY_PLUGIN_SDK_VER, BuildConfig.plugin_sdk_version_name);
            object.put(NioPushManager.KEY_VENDOR_SDK_VER, "getVendorSDKVersionName(context)");
            object.put(NioPushManager.KEY_EXTRA, extra);
            bundle.putString(NioPushManager.KEY_EXTRA, object.toString());
            NioPushManager.doAction(NioPushHelper.mContext, NioPushManager.ACTION_SEND_EXCEPTION, bundle);
        } catch (Throwable throwable) {
        }
    }

    public static void doAction(String msgId, String appData, String action) {
        try {
            if (!TextUtils.isEmpty(msgId)) {
                Bundle bundle = new Bundle();
                bundle.putString(NioPushManager.KEY_DATA, appData);
                bundle.putString(NioPushManager.KEY_MSG_ID, msgId);
                bundle.putInt(NioPushManager.KEY_NOTI_ID, NioPushManager.getNofiticationID(msgId, 0));
                bundle.putByte(NioPushManager.KEY_PLATFORM, PLATFORM_NIO);
                NioPushManager.doAction(mContext, action, bundle);
            }
        } catch (Throwable throwable) {
            Logger.w(TAG, "doMiPushMessage error:" + throwable.getMessage());
        }
    }

    public static void sendException(String code) {
        sendException(code, "");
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
                APP_ID = configBundle.getString(KEY_NIO_ID);
                if (!TextUtils.isEmpty(APP_ID)) {
                    if (APP_ID.startsWith("appid=")) {
                        APP_ID = appid.replace("appid=", "");
                    }
                    Logger.d(TAG, "use config data, appid: " + APP_ID);
                    return APP_ID;
                }
            }
            appid = getMetaData(context, KEY_NIO_ID);
            if (!TextUtils.isEmpty(appid) && appid.startsWith("appid=")) {
                appid = appid.replace("appid=", "");
            }

        } catch (Throwable e) {
            Logger.ww(TAG, "get nio appId from meta error:" + e);
        }
        Logger.kd(TAG, "get nio appId from meta - " + KEY_NIO_ID + " value:" + appid);
        return appid;

    }

    public static byte getRomType(Context context) {
        return PLATFORM_NIO;
    }

    public static boolean isNeedClearToken(Context context) {
        String jpushAppKey = JCoreHelper.getAppKey(context);
        if (TextUtils.isEmpty(jpushAppKey)) {
            Logger.ii(TAG, "jpush appkey is empty,need not clear plugin rid");
            return false;
        }
        String cacheAppInfo = Sp.get(context, Key.ThirdPush_ClearFlag());
        String currentAppInfo = NioPushManager.toHash(jpushAppKey + JCoreHelper.getJCoreSDKVersionInt() + JCoreHelper.getJPushSDKVersionInt());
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

    public static void sendToken(String token) {
        try {
            Bundle bundle = new Bundle();
            bundle.putString(NioPushManager.KEY_TTOKEN, token);
            bundle.putByte(NioPushManager.KEY_PLATFORM, PLATFORM_NIO);
            NioPushManager.doAction(mContext, NioPushManager.ACTION_RREGISTER_TTOKEN, bundle);
        } catch (Throwable throwable) {
            Logger.w(TAG, "sendToken error:" + throwable.getMessage());
        }
    }
}
