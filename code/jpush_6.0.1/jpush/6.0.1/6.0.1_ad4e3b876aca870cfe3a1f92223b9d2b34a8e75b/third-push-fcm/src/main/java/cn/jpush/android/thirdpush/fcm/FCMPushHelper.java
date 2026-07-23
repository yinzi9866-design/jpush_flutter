package cn.jpush.android.thirdpush.fcm;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Base64;


import com.google.android.gms.common.GoogleApiAvailabilityLight;
import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.Task;
import com.google.firebase.FirebaseApp;
import com.google.firebase.messaging.FirebaseMessaging;

import org.json.JSONObject;

import java.util.regex.Pattern;

import cn.jpush.android.briage.JPushActionConstants;
import cn.jpush.android.cache.Key;
import cn.jpush.android.cache.Sp;
import cn.jpush.android.helper.JCoreHelper;
import cn.jpush.android.helper.Logger;
import cn.jpush.android.service.JNotifyActivity;
import cn.jpush.android.thirdpush.fcm.BuildConfig;
/**
 * Created by cloud on 18/4/26.
 */

public class FCMPushHelper {
    private static final String TAG = "FCMPushHelper";
    public static final byte PLATFORM_FCM = 8;
    private static boolean isSupport;
    private static boolean isInit;
    public static final String FCM = "FCM".toLowerCase();

    public static String APP_KEY = "fcm_appkey";
    public static String APP_ID = "fcm_appid";

    private static String APP_NAME = "";
    private static int ICON_RES = -1;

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
        isSupport = isIntegrateFCM(context);
        Logger.kd(TAG, (isSupport?"support ":"not support ")+FCM);
        isInit = true;
    }

    public static void register(Context context) {
        Logger.d(TAG,"register");
        init(context);
        try{
            FirebaseApp.initializeApp(context);
        }catch (Throwable throwable){
            sendException(context,FCMPushManager.KEY_VENDOR_PUSH_INIT_UNKNOWN_EXCEPTION);
            Logger.kw(TAG,"register error:"+throwable.getMessage());
        }
    }

    public static byte getRomType(Context context) {
        byte romType = PLATFORM_FCM;
        return romType;
    }


    public static boolean isIntegrateFCM(Context context) {
        if (context == null) {
            Logger.ww(TAG, "context was null");
            return false;
        }
        return checkCaninvokeFCM(context);
    }

    private static boolean checkCaninvokeFCM(Context context) {
        //1. config Service for fcm
        //2. google play services is system app
        //3. google play services is available
        boolean ret = false;
        if (hasService(context, "cn.jpush.android.service.PluginFCMMessagingService")) {
            if (Build.VERSION.SDK_INT < 14) {
                Logger.ww(TAG, "Os version is lower 14 ,will not use fcm");
                return false;
            }
            try {
                boolean importFCM = isImportFCM();
                int googlePlayServicesAvailable = GoogleApiAvailabilityLight.getInstance().isGooglePlayServicesAvailable(context);
                if (importFCM && 0== googlePlayServicesAvailable) {
                    ret = true;
                }
            } catch (Throwable e) {
                Logger.ee(TAG, "Please check *.jar files your project depends on, can't load class - com.google.firebase.iid.FirebaseInstanceId \nerror:" + e);
                throw new RuntimeException("Please check *.jar files your project depends on.", e);
            }
        } else {
            Logger.d(TAG, "AndroidManifest.xml missing service: cn.jpush.android.platforms.PluginFCMMessagingService");
        }
        return ret;
    }

    private static boolean isImportFCM() throws ClassNotFoundException {
        Class<?> aClass = Class.forName("com.google.firebase.messaging.FirebaseMessaging");
        return true;
    }

    private static boolean hasRightGooglePlayService(Context context) {
        boolean isSystemApp = false;
        boolean isAvailable = false;
        String googlePlayPackName = "com.google.android.gms";
        try {
            ApplicationInfo applicationInfo = context.getPackageManager().getApplicationInfo(googlePlayPackName, 0);
            isSystemApp = (applicationInfo.flags & ApplicationInfo.FLAG_SYSTEM) != 0;
            if (!isSystemApp) {
                Logger.ww(TAG,"google play services is not system app!");
                return false;
            }
            ApplicationInfo ai = context.getPackageManager().getApplicationInfo(context.getPackageName(), PackageManager.GET_META_DATA);
            Object minVersionObj = ai.metaData.get("com.google.android.gms.version");
            if (minVersionObj == null) return false;
            int minVersion = (int) minVersionObj;
            PackageInfo packageInfo = JCoreHelper.getPackageInfo(context, googlePlayPackName, 0);
            isAvailable = null!=packageInfo?packageInfo.versionCode >= minVersion : isAvailable;
            if (!isAvailable) {
                Logger.ww(TAG, "google play services is out of date , please update.");
            }

        } catch (PackageManager.NameNotFoundException e) {
            Logger.dd(TAG, "no google play services in the device!");
        } catch (Throwable e) {
            Logger.dd(TAG, "get google play services error:" + e);
        }
        return isSystemApp && isAvailable;
    }
    public static String getToken(final Context context){
        try {
            if(context == null){
                Logger.d(TAG, "context is null");
                return null;
            }
            FirebaseMessaging.getInstance().getToken().addOnCompleteListener(new OnCompleteListener<String>() {
                @Override
                public void onComplete(Task<String> task) {
                    if (!task.isSuccessful()) {
                        String code = getCode(task.getException());
                        if (!TextUtils.isEmpty(code)) {
                            sendException(context, code);
                        }
                        Logger.kd(TAG, "Fetching FCM registration token failed=" + task.getException());
                        return;
                    }
                    String mResult = task.getResult();
                    sendException(context, "0");
                    Logger.kd(TAG, "fcm token is success " + String.valueOf(mResult));
                    tokenRefesh(context,mResult);
                }
            });
        } catch (Throwable throwable) {
            Logger.kw(TAG, "get token error:" + throwable.getMessage());
        }

        return null;
    }

    private static String regEx = "[^0-9]";
    private static void sendException(Context context, String code) {
        try {
            Bundle bundle = new Bundle();
            bundle.putString(FCMPushManager.KEY_CODE, code);
            JSONObject object=new JSONObject();
            object.put(FCMPushManager.KEY_ROM_TYPE,String.valueOf(PLATFORM_FCM));
            object.put(FCMPushManager.KEY_PLUGIN_SDK_VER,BuildConfig.plugin_sdk_version_name);
            object.put(FCMPushManager.KEY_VENDOR_SDK_VER,getVendorSDKVersionName(context));
            bundle.putString(FCMPushManager.KEY_EXTRA, object.toString());
            FCMPushManager.doAction(context, FCMPushManager.ACTION_SEND_EXCEPTION, bundle);
        } catch (Throwable throwable) {

        }
    }
    public static String getVendorSDKVersionName(Context context) {
        return com.google.firebase.messaging.BuildConfig.VERSION_NAME;
    }
    private static String getCode(Exception exception) {
        try {
            Pattern compile = Pattern.compile(regEx);
            String code = compile.matcher(exception.getMessage()).replaceAll("").trim();
            return code;
        } catch (Throwable throwable) {

        }
        return "";
    }

    private static final String KEY_FLAG_CLEAR_PLUGIN_RID = "flag_clear_plugin_fcm_rid";

    public static boolean isNeedClearToken(Context context){
        String jpushAppKey = JCoreHelper.getAppKey(context);
        if (TextUtils.isEmpty(jpushAppKey)) {
            Logger.ii(TAG, "jpush appkey is empty,need not clear plugin rid");
            return false;
        }
        String cacheAppInfo = Sp.get(context, Key.ThirdPush_ClearFlag());
        String currentAppInfo = FCMPushManager.toHash(jpushAppKey + JCoreHelper.getJCoreSDKVersionInt()+JCoreHelper.getJPushSDKVersionInt());
        if(TextUtils.isEmpty(cacheAppInfo)){
            Sp.set(context,Key.ThirdPush_ClearFlag().set(currentAppInfo));
            return false;
        }
        if(TextUtils.isEmpty(currentAppInfo)){
            //MD5失败时清除一下
            return true;
        }
        if(!TextUtils.equals(cacheAppInfo,currentAppInfo)){
            Sp.set(context,Key.ThirdPush_ClearFlag().set(currentAppInfo));
            return true;
        }
        return false;
    }

    public static boolean hasService(Context context, String compoentName) {

        try {
            PackageManager pm = context.getPackageManager();
            ComponentName service = new ComponentName(context.getPackageName(), compoentName);
            pm.getServiceInfo(service, PackageManager.GET_META_DATA);
            return true;
        } catch (Throwable e) {
        }
        return false;
    }

    /**
     * 处理通知送达
     * @param context
     * @param action 0:arrived,1:show 2:clicked
     */
    public static void doFCMPushMessage(Context context, String content,String msgid,int notiId, String action){
        try{
            Logger.d(TAG,"FCMPushMessage,content:"+content+",msgid:"+msgid+",notiId:"+notiId+",ation:"+action);
            if(!TextUtils.isEmpty(action)){
                Bundle bundle = new Bundle();
                bundle.putString(FCMPushManager.KEY_DATA,content);
                bundle.putString(FCMPushManager.KEY_MSG_ID,msgid);
                bundle.putInt(FCMPushManager.KEY_NOTI_ID,notiId);
                bundle.putByte(FCMPushManager.KEY_PLATFORM,PLATFORM_FCM);
                FCMPushManager.doAction(context,action,bundle);
            }
        }catch (Throwable throwable){
            Logger.w(TAG,"doFCMPushMessage error:"+throwable.getMessage());
        }
    }
    public static String getAPPNAME(Context context){
        if(TextUtils.isEmpty(APP_NAME)){
            loadAppInfo(context);
        }
        return APP_NAME;
    }
    public static int getIconRes(Context context){
        if(ICON_RES<0){
            loadAppInfo(context);
        }
        return ICON_RES;
    }

    private static void loadAppInfo(Context context){
        try {
            ApplicationInfo applicationInfo = context.getPackageManager().getApplicationInfo(context.getPackageName(), 0);
            ICON_RES = applicationInfo.icon;
            APP_NAME = context.getPackageManager().getApplicationLabel(applicationInfo).toString();
        } catch (Throwable e) {
//            e.printStackTrace();
        }
    }

    public static void tokenRefesh(Context context,String token){
        try{
            Bundle bundle = new Bundle();
            bundle.putString(FCMPushManager.KEY_TTOKEN,token);
            bundle.putByte(FCMPushManager.KEY_PLATFORM, FCMPushHelper.PLATFORM_FCM);
            FCMPushManager.doAction(context,FCMPushManager.ACTION_RREGISTER_TTOKEN,bundle);
        }catch (Throwable throwable){
            Logger.w(TAG,"tokenRefesh error:"+throwable.getMessage());
        }
    }

    public static Intent getNotifyActivityIntentCustomButton(Context context, JSONObject customButton) {
        Intent intent = new Intent();
        intent.setAction("fcm." + JNotifyActivity.class.getCanonicalName());
        intent.setClass(context, JNotifyActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS);
        if (null != customButton) {
            intent.putExtra("jg_button", customButton.toString());
        } else {
            Logger.ee(TAG, "CustomButton parse failed, customButton is null");
        }

        return intent;
    }


    public static String getGUnzip(String data) {
        if (!TextUtils.isEmpty(data)){
            try {
                JSONObject dataJson = new JSONObject(data);
                String jg_c = "jg_c";
                if (dataJson.has(jg_c)) {
                    String jgC = dataJson.optString(jg_c);
                    byte[] bytes = Base64.decode(jgC, Base64.NO_WRAP);
                    byte[] gUnzip = GUnzip.gUnzip(bytes);
                    data = new String(gUnzip);
                }
            } catch (Throwable e) {
            }
        }
        return data;
    }




    /**
     * 根据本地路径获取资源ID（仅支持res资源，不支持assets）
     *
     * @param context 上下文
     * @param path 本地资源路径，支持以下格式：
     *             - res/drawable/xxx：如 "res/drawable/image.png" 或 "drawable/image.png"
     *             - res/drawable-ldpi/xxx：如 "res/drawable-ldpi/image.png" 或 "drawable-ldpi/image.png"
     *             - res/mipmap/xxx：如 "res/mipmap/image.png" 或 "mipmap/image.png"
     *             - res/mipmap-ldpi/xxx：如 "res/mipmap-ldpi/image.png" 或 "mipmap-ldpi/image.png"
     *             - res/raw/xxx：如 "res/raw/image.png" 或 "raw/image.png"
     *             - 如果path直接就是文件名（没有前缀），默认是drawable下的，如 "image.png" 会查找 "drawable/image"
     *             - 注意：assets资源没有resId，如果传入assets路径会返回0
     * @return 资源ID，如果获取失败或资源不存在返回0
     */
    public static int getResIdFromResource(Context context, String path) {
        if (context == null || path == null || path.isEmpty()) {
            Logger.w(TAG, "getResIdFromResource: context or path is null or empty");
            return 0;
        }

        try {
            // 规范化路径
            path = normalizePath(path);

            // 去掉开头的"res/"前缀（如果存在）
            if (path.startsWith("res/")) {
                path = path.substring(4); // 去掉 "res/" 或 "Res/"
            }

            // 判断path是否包含"/"来区分是否有前缀
            if (path.contains("/")) {
                String[] parts = path.split("/", 2);
                if (parts.length != 2) {
                    Logger.w(TAG, "getResIdFromResource: invalid path format: " + path);
                    return 0;
                }

                String prefix = parts[0].toLowerCase();
                String resourceName = parts[1];

                // 去掉文件扩展名（如果有）
                if (resourceName.contains(".")) {
                    resourceName = resourceName.substring(0, resourceName.lastIndexOf("."));
                }

                // assets资源没有resId
                if ("assets".equals(prefix)) {
                    Logger.w(TAG, "getResIdFromResource: assets resource does not have resId: " + path);
                    return 0;
                }
                // 处理drawable资源（包括drawable-ldpi, drawable-mdpi等）
                else if (prefix.startsWith("drawable")) {
                    return getResIdFromResourceType(context, resourceName, "drawable");
                }
                // 处理mipmap资源（包括mipmap-ldpi, mipmap-mdpi等）
                else if (prefix.startsWith("mipmap")) {
                    return getResIdFromResourceType(context, resourceName, "mipmap");
                }
                // 处理raw资源
                else if ("raw".equals(prefix)) {
                    return getResIdFromResourceType(context, resourceName, "raw");
                } else {
                    Logger.w(TAG, "getResIdFromResource: unsupported prefix: " + prefix);
                    return 0;
                }
            } else {
                // 没有前缀，默认当作drawable处理
                String resourceName = path;
                // 去掉文件扩展名（如果有）
                if (resourceName.contains(".")) {
                    resourceName = resourceName.substring(0, resourceName.lastIndexOf("."));
                }
                return getResIdFromResourceType(context, resourceName, "drawable");
            }
        } catch (Throwable e) {
            Logger.ee(TAG, "getResIdFromResource failed: " + path, e);
            return 0;
        }
    }

    /**
     * 从资源文件获取资源ID
     */
    private static int getResIdFromResourceType(Context context, String resourceName, String resourceType) {
        try {
            int resId = context.getResources().getIdentifier(
                    resourceName, resourceType, context.getPackageName());
            if (resId == 0) {
                Logger.w(TAG, "getResIdFromResourceType: resource not found - " + resourceType + "/" + resourceName);
            } else {
                Logger.d(TAG, "getResIdFromResourceType success: " + resourceType + "/" + resourceName + ", resId: " + resId);
            }
            return resId;
        } catch (Throwable e) {
            Logger.ee(TAG, "getResIdFromResourceType failed: " + resourceType + "/" + resourceName, e);
            return 0;
        }
    }
    /**
     * 规范化路径：如果以 "/assets/" 或 "/res/" 开头，去掉开头的 "/"
     *
     * @param path 原始路径
     * @return 规范化后的路径
     */
    private static String normalizePath(String path) {
        if (path == null || path.isEmpty()) {
            return path;
        }
        // 如果以 "/assets/" 或 "/res/" 开头，先去掉开头的 "/"
        if (path.startsWith("/assets/") || path.startsWith("/res/")) {
            return path.substring(1); // 去掉开头的 "/"
        }
        return path;
    }

}
