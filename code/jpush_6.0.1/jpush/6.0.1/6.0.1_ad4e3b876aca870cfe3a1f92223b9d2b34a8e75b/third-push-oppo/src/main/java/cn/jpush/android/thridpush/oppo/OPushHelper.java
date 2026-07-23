package cn.jpush.android.thridpush.oppo;

import android.annotation.SuppressLint;
import android.app.Service;
import android.content.ComponentName;
import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.ServiceInfo;
import android.os.Build;
import android.os.Bundle;
import android.text.TextUtils;


import com.heytap.msp.push.HeytapPushManager;

import org.json.JSONObject;

import java.lang.reflect.Method;

import cn.jpush.android.cache.Key;
import cn.jpush.android.cache.Sp;
import cn.jpush.android.helper.JCoreHelper;
import cn.jpush.android.helper.Logger;
import cn.jpush.android.service.OPushCallback;
import cn.jpush.android.thirdpush.oppo.BuildConfig;

public class OPushHelper {
    private static String TAG = "OPushHelper";
    private static final String KEY_FLAG_CLEAR_PLUGIN_RID = "flag_clear_plugin_oppo_rid";
    private static boolean isSupport = false;
    private static boolean isInit;
    public final static String OPPO = "OPPO";
    public final static String REALME = "REALME";
    public final static String ONEPLUS = "ONEPLUS";

    public static final byte PLATFORM_OPPO = 4;
    private static String APP_KEY;
    private static String APP_ID;
    private static String APP_SECRET;
    private static String OPPO_APPKEY = "OPPO_APPKEY";
    private static String OPPO_APPID = "OPPO_APPID";
    private static String OPPO_APPSECRET = "OPPO_APPSECRET";
    public static Context mContext;
    private static Bundle mBundle;

    public static void init(Context context) {
        if (isInit) {
            return;
        }
        if (context == null) {
            Logger.d(TAG, "context is null");
            return;
        }
        mContext = context.getApplicationContext();
        if (checkCanInvokeOppoSDK(context)) {
            isSupport = true;
        }
        Logger.kd(TAG, (isSupport ? "support " : "not support ") + OPPO);
        isInit = true;
    }

    private static boolean checkCanInvokeOppoSDK(Context context) {
        String manufacturer = Build.MANUFACTURER.toUpperCase();
        if (TextUtils.isEmpty(manufacturer)) {
            return false;
        }
        if (!TextUtils.equals(manufacturer, OPPO) &&
                !TextUtils.equals(manufacturer, REALME) &&
                !TextUtils.equals(manufacturer, ONEPLUS)) {
            return false;
        }
        boolean ret = false;
        //1. PushService is config
        //2. load com.coloros.mcssdk.PushManager class success
        try {
            HeytapPushManager.init(context,true);//oppo v2.1.0 开始必须先初始化才能调用其他接口，否则报错
            if (HeytapPushManager.isSupportPush(context)) {
                ret = checkService(context);
            } else {
                Logger.dd(TAG, "should not Use OPush");
            }
        } catch (Throwable e) {
            Logger.ke(TAG, "Please check *.jar files your project depends on, can't load class - com.heytap.msp.push.HeytapPushManager \nerror:" + e);
            throw new RuntimeException("Please check *.jar files your project depends on.", e);
        }
        return ret;
    }
    public static String getVendorSDKVersionName() {
        try {
            return HeytapPushManager.getSDKVersionName();
        }catch (Throwable throwable){
        }
        return "";
    }
    private static boolean checkService(Context context) {
        ServiceInfo service = getSubService(context, context.getPackageName(), com.heytap.msp.push.service.CompatibleDataMessageCallbackService.class);
        if (service != null) {
            Logger.d(TAG, "found service:" + service.name);
            return true;
        } else {
            Logger.ww(TAG, "AndroidManifest.xml missing service extends oppo's PushService");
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
            if (pkgInfo==null || pkgInfo.services == null || pkgInfo.services.length == 0){
                return null;
            }

            for (ServiceInfo service : pkgInfo.services) {
                try {
//                    Logger.d(TAG, "receiver:" + receiver.name);
                    // 直接调用 Class.forName(name）会导致初始化其他类的静态代码块和静态变量,通过调用 Class.forName（name,false,classloader）可以防止类初始化。
                    if (cls.isAssignableFrom(Class.forName(service.name,false,cls.getClassLoader()))) {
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

    public static boolean hasService(Context context, String compoentName) {
        try {
            PackageManager pm = context.getPackageManager();
            ComponentName service = new ComponentName(context.getPackageName(), compoentName);
            pm.getServiceInfo(service, PackageManager.GET_META_DATA);
            return true;
        } catch (Throwable e) {
            Logger.ww(TAG, "hasService error:" + e.getMessage());
        }
        return false;
    }


    public static boolean isSupport(Context context) {
        init(context);
        return isSupport;
    }

    public static void register(Context context, Bundle bundle) {
        init(context);
        try {
            if(mBundle==null){
                mBundle=bundle;
            }
            loadAppkeyAndAppId(context);
            if (TextUtils.isEmpty(APP_KEY)  || TextUtils.isEmpty(APP_ID) ||  TextUtils.isEmpty(APP_SECRET)) {
                sendException(context,OPushManager.KEY_VENDOR_PUSH_APP_KEY_MISS);
                Logger.ke(TAG, "oppo sdk appkey 、appid appSecret or was empty,please check your manifest config");
                return;
            }
            HeytapPushManager.register(context, APP_KEY, APP_SECRET, new OPushCallback());
            HeytapPushManager.getPushStatus();
        } catch (Throwable e) {
            sendException(context,OPushManager.KEY_VENDOR_PUSH_INIT_UNKNOWN_EXCEPTION);
            Logger.ke(TAG, "#unexpected - register error:", e);
        }
    }
    public static boolean isPushStopped(Context context){
        try {
            Class<?>[] clsArray = new Class<?>[]{Context.class};
            Object[] objArray = new Object[]{context};
            @SuppressLint("PrivateApi") Class<?> jpushInterface = Class.forName("cn.jpush.android.api.JPushInterface");
            Method available = jpushInterface.getDeclaredMethod("isPushStopped", clsArray);
            boolean is = (boolean) available.invoke(jpushInterface, objArray);
            Logger.ki(TAG, " isPushStopped:" + is);
            return is;
        } catch (Throwable e) {
            Logger.e(TAG, " isSupportHonorPush error:" + e);
        }
        return false;
    }
    private static String getAppSecret(Context context) {
        if (TextUtils.isEmpty(APP_SECRET)) {
            loadAppkeyAndAppId(context);
        }
        return APP_SECRET;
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
                if(mBundle!=null){
                    APP_KEY=mBundle.getString(OPPO_APPKEY);
                    APP_ID=mBundle.getString(OPPO_APPID);
                    APP_SECRET=mBundle.getString(OPPO_APPSECRET);
                }else {
                    Logger.d(TAG, "NO push  config from api.");
                }
            }catch (Throwable throwable){
                Logger.d(TAG, "load push data defined from api error="+throwable);
            }
            //API 设置都没有配置时，使用清单文件中的配置
            if(TextUtils.isEmpty(APP_SECRET)&&TextUtils.isEmpty(APP_KEY)&&TextUtils.isEmpty(APP_ID)) {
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
                APP_KEY = metaData.getString(OPPO_APPKEY);
                APP_ID = metaData.getString(OPPO_APPID);
                APP_SECRET = metaData.getString(OPPO_APPSECRET);
                Logger.d(TAG, "use manifest push config");
            }else {
                Logger.d(TAG, "use api push config");
            }
            if (TextUtils.isEmpty(APP_KEY) || APP_KEY.length() <= 3) {
                Logger.w(TAG, "metadata: " + OPPO_APPKEY + " - not defined in manifest");
                APP_KEY = null;
            } else if(APP_KEY.startsWith("OP-")){
                APP_KEY = APP_KEY.substring(3, APP_KEY.length());
            }
            if (TextUtils.isEmpty(APP_ID) || APP_ID.length() <= 3) {
                Logger.w(TAG, "metadata: " + OPPO_APPID + " - not defined in manifest");
                APP_ID = null;
            } else if (APP_ID.startsWith("OP-")){
                APP_ID = APP_ID.substring(3, APP_ID.length());
            }
            if (TextUtils.isEmpty(APP_SECRET) || APP_SECRET.length() <= 3) {
                Logger.w(TAG, "metadata: " + OPPO_APPSECRET + " - not defined in manifest");
                APP_SECRET = null;
            } else  if (APP_SECRET.startsWith("OP-")){
                APP_SECRET = APP_SECRET.substring(3, APP_SECRET.length());
            }
        } catch (Throwable e) {
            Logger.w(TAG, "load plugin sdk config info error:" + e);
        }
        Logger.kd(TAG, OPPO_APPKEY + " value:" + APP_KEY);
        Logger.kd(TAG, OPPO_APPID + " value:" + APP_ID);
        Logger.kd(TAG, OPPO_APPSECRET + " value:" + APP_SECRET);

    }

    public static String getToken(Context context) {
        return HeytapPushManager.getRegisterID();
    }
    public static void sendException(Context context,String code){
        try {
            Bundle bundle = new Bundle();
            bundle.putString(OPushManager.KEY_CODE, code);
            JSONObject object=new JSONObject();
            object.put(OPushManager.KEY_ROM_TYPE,String.valueOf(PLATFORM_OPPO));
            object.put(OPushManager.KEY_PLUGIN_SDK_VER,BuildConfig.plugin_sdk_version_name);
            object.put(OPushManager.KEY_VENDOR_SDK_VER,getVendorSDKVersionName());
            bundle.putString(OPushManager.KEY_EXTRA, object.toString());
            OPushManager.doAction(context, OPushManager.ACTION_SEND_EXCEPTION, bundle);
        }catch (Throwable throwable){
        }
    }
    public static byte getRomType(Context context) {
        return PLATFORM_OPPO;
    }

    public static boolean isNeedClearToken(Context context) {
        String appKey = getAppkey(context);
        String appId = getAppId(context);
        String appSecret = getAppSecret(context);
        if (TextUtils.isEmpty(appId) || TextUtils.isEmpty(appKey) || TextUtils.isEmpty(appSecret)) {
            Logger.ii(TAG, OPPO + "appkey 、 appid  or appSecret is empty,need not clear plugin rid");
            return false;
        }

        String jpushAppKey = JCoreHelper.getAppKey(context);

        if (TextUtils.isEmpty(jpushAppKey)) {
            Logger.ii(TAG, "jpush appkey is empty,need not clear plugin rid");
            return false;
        }
        String cacheAppInfo = Sp.get(context, Key.ThirdPush_ClearFlag());
        String currentAppInfo = OPushManager.toHash(appKey + appId + appSecret + jpushAppKey + JCoreHelper.getJCoreSDKVersionInt() + JCoreHelper.getJPushSDKVersionInt());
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

    public static void clearAllNotification(Context context) {
        Logger.d(TAG,"clearAllNotification ");
        HeytapPushManager.clearNotifications();
    }

}
