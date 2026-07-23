package cn.jpush.android.thirdpush.vivo;

import android.annotation.SuppressLint;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.ActivityInfo;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.text.TextUtils;

import com.vivo.push.IPushActionListener;
import com.vivo.push.PushClient;
import com.vivo.push.PushConfig;
import com.vivo.push.listener.IPushQueryActionListener;
import com.vivo.push.model.UPSNotificationMessage;
import com.vivo.push.sdk.OpenClientPushMessageReceiver;

import org.json.JSONObject;

import java.lang.reflect.Method;

import cn.jpush.android.cache.Key;
import cn.jpush.android.cache.Sp;
import cn.jpush.android.helper.JCoreHelper;
import cn.jpush.android.helper.Logger;
import cn.jpush.android.thirdpush.vivo.BuildConfig;

public class VivoPushHelper {
    private static final String TAG = "VivoPushHelper";
    private static final String VIVO_APPKEY = "com.vivo.push.api_key";
    private static final String VIVO_APPID = "com.vivo.push.app_id";
    private static final String KEY_FLAG_CLEAR_PLUGIN_RID = "flag_clear_plugin_oppo_rid";
    private static final String KEY_VIVO_APPKEY = "VIVO_APPKEY";
    private static final String KEY_VIVO_APPID = "VIVO_APPID";
    private static final String VIVO_SP_NAME = "com.vivo.push_preferences.appconfig_v1";
    private static final String KEY_API_KEY = "APP_APIKEY";
    private static final String KEY_APP_ID = "APP_APPID";
    private static final String K_API_KEY = "api_key";
    private static final String K_APP_ID = "app_id";
    private static boolean isInit;
    public final static String VIVO = "VIVO";
    private static boolean isSupport;
    public static final byte PLATFORM_VIVO = 5;
    private static String APP_KEY;
    private static String APP_ID;
    private static Bundle configBundle;
//    private static String vivoToken;
//    private static boolean isTokenReported = false;

    public static void init(Context context) {
        if (isInit) {
            return;
        }
        if (context == null) {
            Logger.d(TAG, "context is null");
            return;
        }
        String MANUFACTURER = "";
        try {
            MANUFACTURER = Build.MANUFACTURER;
        } catch (Throwable e) {
            Logger.ww(TAG, "get MANUFACTURER failed - error:" + e);
        }
        if (VIVO.equalsIgnoreCase(MANUFACTURER)) {
            if (checkCanInvokeVivoSDK(context)) {
                isSupport = true;
            }
        }
        Logger.kd(TAG, (isSupport ? "support " : "not support ") + VIVO);
        isInit = true;
    }

    private static boolean checkCanInvokeVivoSDK(Context context) {
        boolean ret = false;
        //1. PushService is config
        //2. load com.vivo.push.PushClient class success
        try {
            if (PushClient.getInstance(context).isSupport()) {
                ret = checkReceiver(context);
            } else {
                Logger.kd(TAG, "should not Use Vivo Push");
            }
        } catch (Throwable e) {
            Logger.ke(TAG, "Please check *.jar files your project depends on, can't load class - com.vivo.push.PushClient \nerror:" + e);
            throw new RuntimeException("Please check *.jar files your project depends on.", e);
        }
        return ret;
    }




    private static boolean checkReceiver(Context context){
        ActivityInfo receiver = getSubReceiver(context, context.getPackageName(), OpenClientPushMessageReceiver.class);
        if (receiver != null){
            Logger.d(TAG, "found receiver:" + receiver.name);
            return true;
        } else {
            Logger.ww(TAG, "AndroidManifest.xml missing receiver extends vivo's OpenClientPushMessageReceiver");
            return false;
        }
    }
    public static String getVendorSDKVersionName(Context context) {
        try {
//            return com.vivo.push.BuildConfig.VERSION_NAME+"_"+com.vivo.push.BuildConfig.VERSION_CODE;
            return PushClient.getInstance(context).getVersion()+"_"+PushClient.getInstance(context).getVersion();
        }catch (Throwable throwable){
        }
        return "";
    }
    private static ActivityInfo getSubReceiver(Context context, String packageName, Class<? extends BroadcastReceiver> cls){
        if(context == null|| TextUtils.isEmpty(packageName) || cls == null) {
            Logger.w(TAG,"Action - hasComponent, invalid param, context:"+context+",packageName:"+packageName+",cls:"+cls);
            return null;
        }
        try {
            PackageInfo pkgInfo = JCoreHelper.getPackageInfo(context, packageName, PackageManager.GET_RECEIVERS);
            if (pkgInfo==null || pkgInfo.receivers == null || pkgInfo.receivers.length == 0){
                return null;
            }

            for (ActivityInfo receiver : pkgInfo.receivers) {
                try {
//                    Logger.d(TAG, "receiver:" + receiver.name);
                    // 直接调用 Class.forName(name）会导致初始化其他类的静态代码块和静态变量,通过调用 Class.forName（name,false,classloader）可以防止类初始化。
                    if (cls.isAssignableFrom(Class.forName(receiver.name,false,cls.getClassLoader()))){
                        if (receiver.enabled){
                            return receiver;
                        }
                    }
                } catch (Throwable e){}
            }
        } catch (Throwable e) {
            Logger.ww(TAG,"getReceiver error:"+e);
        }
        return null;
    }
    public static void sendException(Context context,String code){
        try {
            Bundle bundle = new Bundle();
            bundle.putString(VivoPushManager.KEY_CODE, code);
            JSONObject object=new JSONObject();
            object.put(VivoPushManager.KEY_ROM_TYPE,String.valueOf(PLATFORM_VIVO));
            object.put(VivoPushManager.KEY_PLUGIN_SDK_VER,BuildConfig.plugin_sdk_version_name);
            object.put(VivoPushManager.KEY_VENDOR_SDK_VER,getVendorSDKVersionName(context));
            bundle.putString(VivoPushManager.KEY_EXTRA, object.toString());
            VivoPushManager.doAction(context, VivoPushManager.ACTION_SEND_EXCEPTION, bundle);
        }catch (Throwable throwable){
        }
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
        String regId = null;
        try {
            final Context finalContext = context.getApplicationContext();
            PushClient.getInstance(context).getRegId(new IPushQueryActionListener() {
                @Override
                public void onSuccess(String token) {
                    sendException(finalContext, "0");
                    Logger.kd(TAG, "getRegId Vivo success token:" + token);
                    uploadRegId(token, finalContext);
                }

                @Override
                public void onFail(Integer code) {
                    sendException(finalContext, code + "");
                    Logger.kd(TAG, "getRegId Vivo failed code=" + code);
                }
            });
            Logger.kd(TAG,"VIVO regId:" + regId);
        } catch (Throwable e) {
            Logger.kw(TAG, "get Token error#"+ e);
        }
        return regId;
    }

    public static boolean isSupport(Context context) {
        init(context);
        return isSupport;
    }

    public static byte getRomType(Context context) {
        return PLATFORM_VIVO;
    }

    public static void register(final Context context, Bundle bundle) {
        init(context);
        try {
            configBundle = bundle;
            loadAppkeyAndAppId(context);
            String mAppKey = getAppkey(context);
            String mAppId = getAppId(context);
            Logger.d(TAG, "vivoAppKey:" + String.valueOf(mAppKey) + ",vivoAppId:" + String.valueOf(mAppId));
            if (TextUtils.isEmpty(mAppKey) || TextUtils.isEmpty(mAppId)) {
                sendException(context,VivoPushManager.KEY_VENDOR_PUSH_APP_KEY_MISS);
                Logger.ke(TAG, "vivo sdk appkey or appid was empty,please check your manifest config");
                return;
            }
            //使用方法
            PushConfig config = new PushConfig.Builder()
                    .agreePrivacyStatement(true)
                    .build();
            PushClient.getInstance(context).initialize(config);
            PushClient.getInstance(context).turnOnPush(new IPushActionListener() {
                @Override
                public void onStateChanged(int state) {
                    Logger.kd(TAG, "register state:" + state);
                    //vivo 不能在子进程获取token，调用了则会回调错误码，因此需过滤这种错误
                    if(isMainProcess(context)){
                        sendException(context,String.valueOf(state));
                    }
                }
            });
        } catch (Throwable e) {
            sendException(context,VivoPushManager.KEY_VENDOR_PUSH_INIT_UNKNOWN_EXCEPTION);
            Logger.ee(TAG, "register error#" + e);
        }
    }
    private static boolean isMainProcess(Context context){
        try {
            Class<?>[] clsArray = new Class<?>[]{Context.class};
            Object[] objArray = new Object[]{context};
            @SuppressLint("PrivateApi") Class<?> honorApiAvailabilityClass = Class.forName("cn.jpush.android.util.AndroidUtil");
            Method available = honorApiAvailabilityClass.getDeclaredMethod("getCurProcessName", clsArray);
            String  process = (String) available.invoke(honorApiAvailabilityClass, objArray);
            return TextUtils.equals(process,context.getPackageName());
        } catch (Throwable e) {
        }
        return true;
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

    private static void updateVivoSpConfig(Context context){
        if(!TextUtils.isEmpty(APP_KEY) && !TextUtils.isEmpty(APP_ID)){
            SharedPreferences vivoSp = context.getSharedPreferences(VIVO_SP_NAME, Context.MODE_PRIVATE);
            if(null != vivoSp){
                SharedPreferences.Editor editor = vivoSp.edit();
                if(null != editor){
                    editor.putString(KEY_API_KEY, APP_KEY);
                    editor.putString(KEY_APP_ID, APP_ID);
                    editor.putString(VIVO_APPKEY, APP_KEY);
                    editor.putString(VIVO_APPID, APP_ID);
                    editor.putString(K_API_KEY, APP_KEY);
                    editor.putString(K_APP_ID, APP_ID);
                    editor.commit();
                    Logger.d(TAG, "update appkey config success");
                }
            }
        }
    }

    private static void loadAppkeyAndAppId(Context context) {
        if (context == null) {
            Logger.w(TAG, "context was null");
            return;
        }
        try {
            if(null != configBundle){
                APP_KEY = configBundle.getString(KEY_VIVO_APPKEY);
                APP_ID = configBundle.getString(KEY_VIVO_APPID);
                if(!TextUtils.isEmpty(APP_KEY) && !TextUtils.isEmpty(APP_ID)){
                    Logger.d(TAG, "use config data, appkey: " + APP_KEY + ", appid: " + APP_ID);
                    updateVivoSpConfig(context);
                    return;
                }
            }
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
            APP_KEY = metaData.getString(VIVO_APPKEY);
            Object tmp = metaData.get(VIVO_APPID);
            APP_ID = tmp == null ? null : String.valueOf(tmp);
            if (TextUtils.isEmpty(APP_KEY)) {
                Logger.w(TAG, "metadata: " + VIVO_APPKEY + " - not defined in manifest");
                APP_KEY = null;
            }
            if (TextUtils.isEmpty(APP_ID)) {
                Logger.w(TAG, "metadata: " + VIVO_APPID + " - not defined in manifest");
                APP_ID = null;
            }
        } catch (Throwable e) {
            Logger.w(TAG, "load plugin sdk config info error:" + e);
        }
        Logger.kd(TAG, VIVO_APPKEY + " value:" + APP_KEY);
        Logger.kd(TAG, VIVO_APPID + " value:" + APP_ID);

    }

    public static boolean isNeedClearToken(Context context) {
        String appKey = getAppkey(context);
        String appId = getAppId(context);
        if (TextUtils.isEmpty(appId) || TextUtils.isEmpty(appKey)) {
            Logger.ii(TAG, VIVO + "appkey or appid is empty,need not clear plugin rid");
            return false;
        }

        String jpushAppKey = JCoreHelper.getAppKey(context);

        if (TextUtils.isEmpty(jpushAppKey)) {
            Logger.ii(TAG, "jpush appkey is empty,need not clear plugin rid");
            return false;
        }
        String cacheAppInfo = Sp.get(context,Key.ThirdPush_ClearFlag());
        String currentAppInfo = VivoPushManager.toHash(appKey + appId + jpushAppKey + JCoreHelper.getJCoreSDKVersionInt()+JCoreHelper.getJPushSDKVersionInt());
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

//    public static void onMessageClicked(Context context, UPSNotificationMessage upsNotificationMessage) {
//        if(upsNotificationMessage.getSkipType()==4){
//            Logger.dd(TAG,"skip type is 4,need not call jpush_ic_action_cancle");
//            return;
//        }
//        Bundle bundle = new Bundle();
//        bundle.putString(VivoPushManager.KEY_DATA, upsNotificationMessage.getSkipContent());
//        bundle.putString(VivoPushManager.KEY_MSG_ID, upsNotificationMessage.getMsgId() + "");
//        bundle.putInt(VivoPushManager.KEY_NOTI_ID, 0);
//        bundle.putByte(VivoPushManager.KEY_PLATFORM, VivoPushHelper.PLATFORM_VIVO);
//        VivoPushManager.doAction(context, VivoPushManager.ACTION_NOTIFICATION_CLCKED, bundle);
//    }

    public static void uploadRegId(String regId, Context context) {
        Bundle bundle = new Bundle();
        bundle.putString(VivoPushManager.KEY_TTOKEN, regId);
        bundle.putByte(VivoPushManager.KEY_PLATFORM, VivoPushHelper.PLATFORM_VIVO);
        VivoPushManager.doAction(context, VivoPushManager.ACTION_RREGISTER_TTOKEN, bundle);
    }
}
