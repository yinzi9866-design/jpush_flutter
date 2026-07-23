package cn.jpush.android.thirdpush.meizu;

import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.text.TextUtils;

import com.meizu.cloud.pushsdk.MzPushMessageReceiver;
import com.meizu.cloud.pushsdk.PushManager;
import com.meizu.cloud.pushsdk.handler.MzPushMessage;

import org.json.JSONException;
import org.json.JSONObject;

import java.lang.reflect.Method;

import cn.jpush.android.cache.Key;
import cn.jpush.android.cache.Sp;
import cn.jpush.android.helper.JCoreHelper;
import cn.jpush.android.helper.JPushReportHelper;
import cn.jpush.android.helper.Logger;
import cn.jpush.android.thirdpush.meizu.BuildConfig;

/**
 * Created by cloud on 18/4/23.
 */

public class MeizuPushHelper {
    private static final String TAG = "MeizuPushHelper";
    public static final byte PLATFORM_MEIZU = 3;
    private static final String MEIZU_APPKEY = "MEIZU_APPKEY";
    private static final String MEIZU_APPID = "MEIZU_APPID";
    private static boolean isSupport;
    private static boolean isInit;
    public static final String MEIZU = "Meizu".toLowerCase();
    private static Bundle mBundle;
    private static String APP_KEY = null;
    private static String APP_ID = null;

    public static boolean isSupport(Context context) {
        init(context);
        return isSupport;
    }

    public synchronized static void init(Context context) {
        if (isInit) {
            return;
        }
        if (context == null) {
            Logger.ww(TAG, "context is null");
            return;
        }
        if (isBrandMeizu(context)) {
            if (checkCanInvokeMeiZuSDK(context)) {
                isSupport = true;
            }
        }
        Logger.kd(TAG, (isSupport ? "support " : "not support ") + MEIZU);
        isInit = true;
    }

    public static void register(Context context, Bundle bundle) {
        try {
            init(context);
            if (!isSupport) {
                return;
            }
            if (mBundle == null) {
                mBundle = bundle;
            }
            loadAppkeyAndAppId(context);
            Logger.d(TAG, "meizuAppKey:" + String.valueOf(APP_KEY) + ",meizuAppId:" + String.valueOf(APP_ID));
            if (TextUtils.isEmpty(APP_KEY) || TextUtils.isEmpty(APP_ID)) {
                sendException(context, MeizuPushManager.KEY_VENDOR_PUSH_APP_KEY_MISS);
                Logger.ke(TAG, "meizu sdk appkey or appid was empty,please check your manifest config");
                return;
            }
            String pushId = PushManager.getPushId(context);
            Logger.w(TAG, "register check pushId="+pushId);
            if (TextUtils.isEmpty(pushId)) {
                Logger.w(TAG, "start register");
                PushManager.register(context, APP_ID, APP_KEY);
            }
        } catch (Throwable throwable) {
            sendException(context, MeizuPushManager.KEY_VENDOR_PUSH_INIT_UNKNOWN_EXCEPTION);
            Logger.kw(TAG, "register error:" + throwable.getMessage());
        }

    }

    /**
     * 判断是否为魅族设备
     */
    private static boolean isBrandMeizu(Context context) {
        boolean isMeizu = false;
        String model = "";
        try {
            Class<?> SystemProperties = Class
                    .forName("android.os.SystemProperties");
            Class[] paramTypes = new Class[1];
            paramTypes[0] = String.class;
            Method get = SystemProperties.getMethod("get", paramTypes);
            //Parameters
            Object[] params = new Object[1];
            params[0] = new String("o.meizu.product.model");
            model = (String) get.invoke(SystemProperties, params);
        } catch (Throwable throwable) {
            Logger.w(TAG, "isBrandMeizu get model:" + throwable.getMessage());
        }
        Logger.ki(TAG, "get model:" + model + ",brand:" + Build.BRAND);
        isMeizu = (!TextUtils.isEmpty(model)) ||
                "meizu".equalsIgnoreCase(Build.BRAND) ||
                "22c4185e".equalsIgnoreCase(Build.BRAND);
        return isMeizu;
    }

    public static byte getRomType(Context context) {
        byte romType = PLATFORM_MEIZU;
        return romType;
    }

    public static String getAppkey(Context context) {
        if (TextUtils.isEmpty(APP_KEY)) {
            loadAppkeyAndAppId(context);
        }
        return APP_KEY;
    }

    public static String getAppId(Context context) {
        if (TextUtils.isEmpty(APP_ID)) {
            loadAppkeyAndAppId(context);
        }
        return APP_ID;
    }

    private static void loadAppkeyAndAppId(Context context) {
        if (context == null) {
            Logger.w(TAG, "context was null");
            return;
        }
        try {
            try {
                if (mBundle != null) {
                    APP_KEY = mBundle.getString(MEIZU_APPKEY);
                    APP_ID = mBundle.getString(MEIZU_APPID);
                } else {
                    Logger.d(TAG, "NO push  config from api.");
                }
            } catch (Throwable throwable) {
                Logger.d(TAG, "load push data defined from api error=" + throwable);
            }
            //API 设置都没有配置时，使用清单文件中的配置
            if (TextUtils.isEmpty(APP_ID) && TextUtils.isEmpty(APP_KEY)) {
                ApplicationInfo ai = context.getPackageManager().getApplicationInfo(context.getPackageName(), PackageManager.GET_META_DATA);
                Bundle metaData = null;
                if (null == ai) {
                    Logger.w(TAG, "metadata: Can not get metaData from ApplicationInfo");
                    return;
                }
                metaData = ai.metaData;
                if (metaData == null) {
                    Logger.d(TAG, "NO meta data defined in manifest.");
                    return;
                }
                APP_KEY = metaData.getString(MEIZU_APPKEY);
                APP_ID = metaData.getString(MEIZU_APPID);
                Logger.d(TAG, "use manifest push config");
            } else {
                Logger.d(TAG, "use api push config");
            }
            if (TextUtils.isEmpty(APP_KEY) || APP_KEY.length() <= 3) {
                Logger.ww(TAG, "metadata: " + MEIZU_APPKEY + " - not defined in manifest");
                APP_KEY = null;
            } else if (APP_KEY.startsWith("MZ-")) {
                APP_KEY = APP_KEY.substring(3, APP_KEY.length());
            }
            if (TextUtils.isEmpty(APP_ID) || APP_ID.length() <= 3) {
                Logger.ww(TAG, "metadata: " + MEIZU_APPID + " - not defined in manifest");
                APP_ID = null;
            } else if (APP_ID.startsWith("MZ-")) {
                APP_ID = APP_ID.substring(3, APP_ID.length());
            }
        } catch (Throwable e) {
            Logger.ww(TAG, "load plugin sdk config info error:" + e);
        }
        Logger.kd(TAG, MEIZU_APPKEY + " value:" + APP_KEY);
        Logger.kd(TAG, MEIZU_APPID + " value:" + APP_ID);

    }


    private static boolean checkCanInvokeMeiZuSDK(Context context) {
        //1. Meizu SDK minSDKversion was 11
        //2. PluginMeizuPlatformsReceiver is config
        //3. flyme version >= flyme5.1.11.1A
        boolean ret = false;
        if (Build.VERSION.SDK_INT >= 11) {   //允许客户用自定义的receiver，再回调我们的
            try {
                if (Class.forName("com.meizu.cloud.pushsdk.PushManager") != null) {
                    ret = checkReceiver(context);
                } else {
                    Logger.dd(TAG, "meizu PushManager is null");
                }
            } catch (Throwable e) {
                Logger.ee(TAG, "Please check *.jar files your project depends on, can't load class - com.meizu.cloud.pushsdk.PushManager \nerror:" + e);
                throw new RuntimeException("Please check *.jar files your project depends on.", e);
            }
        } else {
            Logger.d(TAG, "android sdk version required 11");
        }

        return ret;
    }


    private static boolean checkReceiver(Context context) {
        ActivityInfo receiver = getSubReceiver(context, context.getPackageName(), MzPushMessageReceiver.class);
        if (receiver != null) {
            Logger.d(TAG, "found receiver:" + receiver.name);
            return true;
        } else {
            Logger.ww(TAG, "AndroidManifest.xml missing receiver extends meizu's MzPushMessageReceiver");
            return false;
        }
    }

    private static ActivityInfo getSubReceiver(Context context, String packageName, Class<? extends BroadcastReceiver> cls) {
        if (context == null || TextUtils.isEmpty(packageName) || cls == null) {
            Logger.w(TAG, "Action - hasComponent, invalid param, context:" + context + ",packageName:" + packageName + ",cls:" + cls);
            return null;
        }
        try {
            PackageInfo pkgInfo = JCoreHelper.getPackageInfo(context, packageName, PackageManager.GET_RECEIVERS);
            if (pkgInfo == null || pkgInfo.receivers == null || pkgInfo.receivers.length == 0) {
                return null;
            }

            for (ActivityInfo receiver : pkgInfo.receivers) {
                try {
//                    Logger.d(TAG, "receiver:" + receiver.name);
                    // 直接调用 Class.forName(name）会导致初始化其他类的静态代码块和静态变量,通过调用 Class.forName（name,false,classloader）可以防止类初始化。
                    if (cls.isAssignableFrom(Class.forName(receiver.name, false, cls.getClassLoader()))) {
                        if (receiver.enabled) {
                            return receiver;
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

    //魅族现在市面上，手机基本都支持推送。 不再判断version，且该version 判断有BUG，在10.2.1.3 类似版本上，利用compareTo 比较是小于的
    private static boolean isAvaliableFlymeVersion() {
        try {
            Class<?>[] clsArray = new Class<?>[]{String.class};
            Object[] objArray = new Object[]{"ro.build.display.id"};
            Class<?> SystemPropertiesClass = Class
                    .forName("android.os.SystemProperties");
            Method get = SystemPropertiesClass.getDeclaredMethod("get",
                    clsArray);
            String version = (String) get.invoke(SystemPropertiesClass,
                    objArray);
            Logger.i(TAG, "get flyme version is:" + version);
            if (!TextUtils.isEmpty(version)) {
                return (!version.contains("OS") && (version.compareToIgnoreCase("Flyme 5.1.11.1A") >= 0))
                        || (version.contains("OS") && (version.compareToIgnoreCase("Flyme OS 5.1.11.1A") >= 0));
            }
        } catch (Throwable e) {
            Logger.e(TAG, " getFlymeVersion wrong error:" + e);
        }
        return false;
    }

    private static boolean hasReceiver(Context context, String compoentName) {
        try {
            PackageManager pm = context.getPackageManager();
            ComponentName receiver = new ComponentName(context.getPackageName(), compoentName);
            pm.getReceiverInfo(receiver, PackageManager.GET_META_DATA);
            return true;
        } catch (Throwable e) {
            Logger.w(TAG, "hasReceiver error:" + e.getMessage());
        }
        return false;
    }

    public static String getToken(Context context) {
        String pushId = PushManager.getPushId(context);
        Logger.w(TAG, "token=:" + pushId);
        return pushId;
    }

    private static final String KEY_FLAG_CLEAR_PLUGIN_RID = "flag_clear_plugin_meizu_rid";

    public static boolean isNeedClearToken(Context context) {

        String appKey = getAppkey(context);
        String appId = getAppId(context);
        if (TextUtils.isEmpty(appId) || TextUtils.isEmpty(appKey)) {
            Logger.ii(TAG, MEIZU + " appkey or appid is empty,need not clear plugin rid");
            return false;
        }

        String jpushAppKey = JCoreHelper.getAppKey(context);

        if (TextUtils.isEmpty(jpushAppKey)) {
            Logger.ii(TAG, "jpush appkey is empty,need not clear plugin rid");
            return false;
        }
        String cacheAppInfo = Sp.get(context, Key.ThirdPush_ClearFlag());
        String currentAppInfo = MeizuPushManager.toHash(appKey + appId + jpushAppKey + JCoreHelper.getJCoreSDKVersionInt() + JCoreHelper.getJPushSDKVersionInt());
        if (TextUtils.isEmpty(cacheAppInfo)) {
            //3.3.9之前的版本一直为空。导致升级到3.3.9时不会重新刷新token
            Sp.set(context, Key.ThirdPush_ClearFlag().set(currentAppInfo));
            return true;

        }

        if (TextUtils.isEmpty(currentAppInfo)) {
            //MD5失败时清除一下
            return true;
        }

        if (!TextUtils.equals(cacheAppInfo, currentAppInfo)) {
            Logger.d(TAG, "local set changed,re bind token");
            Sp.set(context, Key.ThirdPush_ClearFlag().set(currentAppInfo));
            return true;
        }
        return false;
    }

    /**
     * 处理通知送达
     *
     * @param context
     * @param meizuPushMessage
     * @param action           0:arrived,1:show 2:clicked
     */
    public static void doMeizuPushMessage(Context context, MzPushMessage meizuPushMessage, String action) {
        try {
            if (meizuPushMessage == null) {
                Logger.d(TAG, "meizuPushMessage is null");
                return;
            }
            Logger.d(TAG, "meizuPushMessage:" + meizuPushMessage);
            if (MeizuPushManager.ACTION_NOTIFICATION_CLCKED.equals(action)) {
                boolean startIntent = startIntent(context, meizuPushMessage);
                if (startIntent) {
                    return;
                }
            }
            if (!TextUtils.isEmpty(action)) {
                String content = meizuPushMessage.getSelfDefineContentString();
                if (TextUtils.isEmpty(content)) {
                    Logger.ww(TAG, "content is null");
                    return;
                }
                try {
                    JSONObject jsonObject = new JSONObject(content);
                    JSONObject messageExtra = jsonObject.optJSONObject("JMessageExtra");
                    // 兼容 JMessageExtra 为 String 的魅族消息
                    if (messageExtra == null) {
                        String jMessageExtra = jsonObject.optString("JMessageExtra");
                        if (!TextUtils.isEmpty(jMessageExtra)) {
                            messageExtra = new JSONObject(jMessageExtra);
                        }
                    }
                    if (messageExtra != null) {
                        Bundle bundle = new Bundle();
                        bundle.putByte(MeizuPushManager.KEY_PLATFORM, PLATFORM_MEIZU);
                        bundle.putInt(MeizuPushManager.KEY_NOTI_ID, meizuPushMessage.getNotifyId());
                        bundle.putString(MeizuPushManager.KEY_DATA, messageExtra.toString());
                        MeizuPushManager.doAction(context, action, bundle);
                    } else {
                        Logger.ww(TAG, "this msg is not from jiguang");
                    }
                } catch (JSONException e) {
                    Logger.ww(TAG, "content not parse to json");
                }
            }
        } catch (Throwable throwable) {
            Logger.ww(TAG, "doMiPushMessage error:" + throwable.getMessage());
        }
    }

    public static void clearNotification(Context context, int notificationID) {
        PushManager.clearNotification(context, notificationID);
    }

    public static void clearAllNotification(Context context) {
        PushManager.clearNotification(context);
    }

    private static boolean startIntent(Context context, MzPushMessage mzPushMessage) {
        String selfDefineContentString = mzPushMessage.getSelfDefineContentString();
        if (!TextUtils.isEmpty(selfDefineContentString)) {
            try {
                JSONObject jsonObject = new JSONObject(selfDefineContentString);
                JSONObject jMessageExtra = jsonObject.getJSONObject("JMessageExtra");
                String msgId = jMessageExtra.optString("_jmsgid_");

                JSONObject m_content = jMessageExtra.getJSONObject("m_content");

                boolean n_intent = m_content.has("n_intent");
                if (!n_intent) {//没有就说明是老版本协议，亲版本协议才会有
                    Logger.w(TAG, "not has n_intent");
                    return false;
                }
                m_content.put("msg_id", msgId);
                m_content.put("rom_type", MeizuPushHelper.PLATFORM_MEIZU);

                Bundle data = new Bundle();
                String value = m_content.toString();
                //Logger.w(TAG, "onNotificationClicked is JMessageExtra: " + value);
                data.putString("JMessageExtra", value);


                Intent intent = new Intent("cn.jpush.android.intent.JNotifyActivity");
                intent.setPackage(context.getPackageName());
                intent.putExtras(data);
                intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
                //Logger.w(TAG, "onNotificationClicked is intent. " + intent);
                context.startActivity(intent);
                return true;
            } catch (Throwable e) {
//                e.printStackTrace();
                Logger.w(TAG, "selfDefineContentString:" + e);
            }
        }
        return false;
    }

    public static String getVendorSDKVersionName(Context context) {
        return PushManager.TAG;
    }

    public static void sendException(Context context, String code) {
        try {
            Bundle bundle = new Bundle();
            bundle.putString(MeizuPushManager.KEY_CODE, code);
            JSONObject object = new JSONObject();
            object.put(MeizuPushManager.KEY_ROM_TYPE, String.valueOf(PLATFORM_MEIZU));
            object.put(MeizuPushManager.KEY_PLUGIN_SDK_VER, BuildConfig.plugin_sdk_version_name);
            object.put(MeizuPushManager.KEY_VENDOR_SDK_VER, getVendorSDKVersionName(context));
            bundle.putString(MeizuPushManager.KEY_EXTRA, object.toString());
            MeizuPushManager.doAction(context, MeizuPushManager.ACTION_SEND_EXCEPTION, bundle);
        } catch (Throwable throwable) {

        }

    }

}
