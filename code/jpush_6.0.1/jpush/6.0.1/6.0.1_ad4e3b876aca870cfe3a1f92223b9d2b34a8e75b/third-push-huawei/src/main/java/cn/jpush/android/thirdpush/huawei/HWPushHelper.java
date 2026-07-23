package cn.jpush.android.thirdpush.huawei;

import android.annotation.SuppressLint;
import android.app.Service;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.ServiceInfo;
import android.os.Build;
import android.os.Bundle;
import android.text.TextUtils;

import com.huawei.agconnect.config.AGConnectServicesConfig;
import com.huawei.hms.aaid.HmsInstanceId;
import com.huawei.hms.aaid.init.AutoInitHelper;
import com.huawei.hms.api.HuaweiApiAvailability;
import com.huawei.hms.push.HmsMessaging;
import com.huawei.hms.push.RemoteMessage;

import org.json.JSONObject;

import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.regex.Pattern;

import cn.jpush.android.cache.Key;
import cn.jpush.android.cache.Sp;
import cn.jpush.android.helper.JCoreHelper;
import cn.jpush.android.helper.Logger;
import cn.jpush.android.thirdpush.huawei.BuildConfig;
public class HWPushHelper {
    private static final String TAG = "HWPushHelper";

    public static final byte PLATFORM_HUAWEI = 2;
    private static final String HMS_PKG_NAME = "com.huawei.hwid";

    public static final String HUAWEI = "huawei";
    public static final String HONOR = "honor";
    public static final String APP_KEY = "huawei_appkey";
    private static  String APP_ID = "";
    private static final String HUAWEI_SP_NAME = "push_config_huawei";
    private static final String HUAWEI_APPID = "com.huawei.hms.client.appid";
    private static final String HUAWEI_VERSION = "com.huawei.hms.client.service.name:push";
    private static final String HONOR_APPID = "com.hihonor.push.app_id";
    private static final String KEY_HUAWEI_ID = "HW_APPID";
    private static boolean isInit;
    private static boolean isSupport;
    private static Bundle configBundle;
//    private static String hwToken;
//    private static boolean isTokenReported = false;
    private static String regEx = "[^0-9]";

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
        isSupport = isSupportHUAWEI(context);
        Logger.kd(TAG, (isSupport ? "support " : "not support ") + HUAWEI);
        isInit = true;
    }

    public static final String MEIZU = "meizu";
    public final static String OPPO = "oppo";
    public final static String REALME = "realme";
    public final static String ONEPLUS = "oneplus";
    public final static String VIVO = "vivo";
    public static final String XIAOMI = "xiaomi";
    public static final String BLACK_SHARK = "blackshark";
    private static boolean isSupportHUAWEI(Context context) {
        String manufacturer = "";
        try {
            manufacturer = Build.MANUFACTURER;
            manufacturer = manufacturer.toLowerCase();
        } catch (Throwable e) {
            Logger.ww(TAG, "get manufacturer error:" + e);
        }
        //MANUFACTURER字段不为空 且 (是华为设备 / 是honor设备但不支持Honor推送)
        if (!TextUtils.isEmpty(manufacturer)) {
            if (((HUAWEI.equals(manufacturer)) || (HONOR.equals(manufacturer) && !isSupportHonorPush(context) && isHonorOldDevice()))) {
                boolean result = isAvailableEMMIVersion() && checkAppInstalled(context) && checkService(context);
                if (result) {
                    //关闭自动初始化
                    AutoInitHelper.setAutoInitEnabled(context, false);
                }
                return result;
            } else {
                if (TextUtils.equals(manufacturer, MEIZU)
                        || TextUtils.equals(manufacturer, HONOR)
                        || TextUtils.equals(manufacturer, OPPO)
                        || TextUtils.equals(manufacturer, REALME)
                        || TextUtils.equals(manufacturer, ONEPLUS)
                        || TextUtils.equals(manufacturer, VIVO)
                        || TextUtils.equals(manufacturer, XIAOMI)
                        || TextUtils.equals(manufacturer, BLACK_SHARK)) {
                    return false;
                }

                if (!isSupportHonorPush(context) && checkAppInstalled(context) && checkService(context)) {
                    //关闭自动初始化
                    AutoInitHelper.setAutoInitEnabled(context, false);
                    //统计非华为厂商，支持华为推送的厂商设备情况。
                    sendException(context, HWPushManager.KEY_VENDOR_PUSH_MANUFACTURE_UNKNOWN, "hw: " + manufacturer);
                    return true;
                }
            }
        }
        return false;
    }
    private static String sdkVersionName = "";
    public static String getVendorSDKVersionName(Context context) {
        if(!TextUtils.isEmpty(sdkVersionName)){
            return sdkVersionName;
        }
        try {
//            Bundle metaData = getMetaData(context);
//            if (metaData == null) {
//                Logger.d(TAG, "NO meta data defined in manifest.");
//                return "";
//            }
            sdkVersionName =String.valueOf(getMetaData(context,HUAWEI_VERSION)).split(":")[1];
        } catch (Throwable e) {
            Logger.ww(TAG, "get huawei version from meta error:" + e);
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

            if (null != mMetaData){
                Object o = mMetaData.get(key);
                if (null != o){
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

    private static void sendException(Context context, String code, String extra){
        try {
            Bundle bundle = new Bundle();
            bundle.putString(HWPushManager.KEY_CODE, code);
            JSONObject object=new JSONObject();
            object.put(HWPushManager.KEY_ROM_TYPE,String.valueOf(PLATFORM_HUAWEI));
            object.put(HWPushManager.KEY_PLUGIN_SDK_VER,BuildConfig.plugin_sdk_version_name);
            object.put(HWPushManager.KEY_VENDOR_SDK_VER,getVendorSDKVersionName(context));
            object.put(HWPushManager.KEY_EXTRA, extra);
            bundle.putString(HWPushManager.KEY_EXTRA, object.toString());
            HWPushManager.doAction(context, HWPushManager.ACTION_SEND_EXCEPTION, bundle);
        }catch (Throwable throwable){
        }
    }

    private static void sendException(Context context,String code){
        sendException(context, code, "");
    }

    private static String getCode(Throwable exception) {
        try {
            Pattern compile = Pattern.compile(regEx);
            String code = compile.matcher(exception.getMessage()).replaceAll("").trim();
            return code;
        } catch (Throwable throwable) {
        }
        return "";
    }

    private static boolean isHonorOldDevice() {
        String isEmotionOs = getSystemProperty("ro.build.version.emui");
        Logger.kd(TAG, "isEmotionOs name:" + isEmotionOs);
        if (!TextUtils.isEmpty(isEmotionOs)) {
            String lowerCase = isEmotionOs.toLowerCase();
            if (lowerCase.contains("magicui") || lowerCase.contains("magicos")) {
                Logger.kd(TAG, "isEmotionOs true");
                return true;
            }
        }
        return false;
    }

    private static String getSystemProperty(String key){
        try {
            Class<?>[] clsArray = new Class<?>[]{String.class};
            Object[] objArray = new Object[]{key};
            Class<?> SystemPropertiesClass = Class
                    .forName("android.os.SystemProperties");
            Method get = SystemPropertiesClass.getDeclaredMethod("get",
                    clsArray);
            String version = (String) get.invoke(SystemPropertiesClass,
                    objArray);
            Logger.d(TAG, "get "+key+" version is:" + version);
            return version;
        }catch (Throwable throwable){
            Logger.e(TAG, " get "+key+"wrong error:" + throwable.getMessage());
        }
        return "";
    }

    private static boolean isSupportHonorPush(Context context){
        //有配置，再判断是否支持Honor推送
        try {
            Class<?> honorPushClientClass = Class.forName("com.hihonor.push.sdk.HonorPushClient");
            Method getInstanceMethod = honorPushClientClass.getMethod("getInstance");
            Object honorPushClientInstance = getInstanceMethod.invoke(null);

            Class<?>[] parameterTypes = {Context.class};
            Method checkSupportHonorPushMethod = honorPushClientClass.getMethod("checkSupportHonorPush", parameterTypes);
            boolean isSupport = (boolean) checkSupportHonorPushMethod.invoke(honorPushClientInstance, context);
            Logger.d(TAG, "isSupportHonorPush ="+isSupport);
            return isSupport;
        } catch (Throwable e) {
            Logger.e(TAG, " isSupportHonorPush error:" + e);
        }
        return false;
    }
    private static String honorAppId;
    public static boolean hasHonorAppId(Context context){
        if(TextUtils.isEmpty(honorAppId)){
            try {
//                Bundle metaData = getMetaData(context);
                honorAppId = getMetaData(context ,HONOR_APPID);
            }catch (Throwable throwable){
                Logger.ww(TAG, "hasHonorAppId meta error:" + throwable);
            }
        }
        Logger.kd(TAG, "hasHonorAppId:" + !TextUtils.isEmpty(honorAppId)+" appid="+honorAppId);
        return !TextUtils.isEmpty(honorAppId);
    }
    private static boolean checkService(Context context) {
        try {
            ServiceInfo service = getSubService(context, context.getPackageName(), com.huawei.hms.push.HmsMessageService.class);
            if (service != null) {
                Logger.dd(TAG, "found service:" + service.name);
                return true;
            } else {
                Logger.ww(TAG, "AndroidManifest.xml missing service extends huawei's PushService");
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
            if (pkgInfo==null || pkgInfo.services == null || pkgInfo.services.length == 0) {
                return null;
            }

            for (ServiceInfo service : pkgInfo.services) {
                try {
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

    public static void register(Context context, Bundle bundle) {
        configBundle = bundle;
        init(context);
    }

    public static String getToken(final Context context,boolean isNeedReport) {
        try {
            if(context == null){
                Logger.d(TAG, "context is null");
                return null;
            }
            if(JCoreHelper.getJCoreSDKVersionInt() >= 238 && JCoreHelper.getJPushSDKVersionInt() >= 366) {//238才支持线程优化调度方案
                JCoreHelper.futureExecutor(context.getApplicationContext(), new TokenTask(context,isNeedReport));
            }else{
                new Thread(new TokenTask(context,isNeedReport)).start();
            }

        } catch (Throwable throwable) {
            Logger.w(TAG, "get token error:" + throwable.getMessage());
        }
        return null;
    }

    static class TokenTask extends JRunnable {

        Context context;
        boolean mIsNeedReport;

        TokenTask(Context context,boolean isNeedReport) {
            this.context = context;
            this.mName = "TokenTask";
            this.mIsNeedReport=isNeedReport;
        }

        @Override
        public void JRun() {
            try {
                if(null == context){
                    Logger.d(TAG, "context is null");
                    return;
                }
                String appId = getAppID(context);
                Logger.ki(TAG, "get huawei appId:" + appId);

                // 华为获取token，如果context传的是activity，即可以触发华为升级检测服务
                String token = HmsInstanceId.getInstance(context).getToken(appId, "HCM");
                Logger.ki(TAG, "get huawei token:" + token);
                Logger.ki(TAG, "isNeedReport:" + mIsNeedReport);
                sendException(context,"0");
                if (mIsNeedReport && !TextUtils.isEmpty(token)) {
                    sendToken(context, token);
                }
            } catch (Throwable e) {
                String code =getCode(e);
                if(!TextUtils.isEmpty(code)){
                    sendException(context,code);
                }
                Logger.kw(TAG, "get huawei token error:" + e.getMessage());
            }
        }
    }

    private static void updateHwSpConfig(Context context){
        if(!TextUtils.isEmpty(APP_ID)){
            SharedPreferences vivoSp = context.getSharedPreferences(HUAWEI_SP_NAME, Context.MODE_PRIVATE);
            if(null != vivoSp){
                SharedPreferences.Editor editor = vivoSp.edit();
                if(null != editor){
                    editor.putString(HUAWEI_APPID, APP_ID);
                    editor.apply();
                    Logger.d(TAG, "update appkey config success");
                }
            }
        }
    }

    public static String getAppID(Context context){
        if(!TextUtils.isEmpty(APP_ID)){
            return APP_ID;
        }
        if (context == null) {
            Logger.ww(TAG, "getAppID error context was null");
            return null;
        }
        if(null != configBundle){
            APP_ID = configBundle.getString(KEY_HUAWEI_ID);
            Logger.d(TAG, "use config data, app_id: " + APP_ID);
            updateHwSpConfig(context);
        }
        if(TextUtils.isEmpty(APP_ID)) {
            APP_ID = loadAppIdFromJson(context);

            if (TextUtils.isEmpty(APP_ID)) {
                APP_ID = loadAppIdFromMeta(context);
            }
        }

        return APP_ID;
    }

    /**
     * 从华为 json 文件获取 appid
     * @param context
     * @return
     */
    private static String loadAppIdFromJson(Context context) {
        String appId = "";
        try {
            appId = AGConnectServicesConfig.fromContext(context).getString("client/app_id");
            Logger.kd(TAG, "get huawei appId from json:" + appId);
        } catch (Throwable e) {
            Logger.kw(TAG, "get huawei appId from json error:" + e);
        }
        return appId;
    }

    /**
     * 从AndroidManifest 的 meta 中获取 appid
     * @param context
     * @return
     */
    private static String loadAppIdFromMeta(Context context) {

        String appid ="";
        try {
//           Bundle metaData =getMetaData(context);
//            if (metaData == null) {
//                Logger.d(TAG, "NO meta data defined in manifest.");
//                return "";
//            }
            // 华为有两种设置meta方式
            // <meta-data android:name=”com.huawei.hms.client.appid” android:value=”您的appid”/>或
            // <meta-data android:name=”com.huawei.hms.client.appid” android:value=”appid=您的appid”/>
            appid = getMetaData(context, HUAWEI_APPID);
            if(!TextUtils.isEmpty(appid)&& appid.startsWith("appid=")){
                appid = appid.replace("appid=","");
            }

        } catch (Throwable e) {
            Logger.ww(TAG, "get huawei appId from meta error:" + e);
        }
        Logger.kd(TAG, "get huawei appId from meta - "+HUAWEI_APPID + " value:" + appid);
        return appid;

    }

    public static byte getRomType(Context context) {
        return PLATFORM_HUAWEI;
    }

    public static boolean isNeedClearToken(Context context){
        String jpushAppKey = JCoreHelper.getAppKey(context);
        if (TextUtils.isEmpty(jpushAppKey)) {
            Logger.ii(TAG, "jpush appkey is empty,need not clear plugin rid");
            return false;
        }
        String cacheAppInfo = Sp.get(context, Key.ThirdPush_ClearFlag());
        String currentAppInfo = HWPushManager.toHash(jpushAppKey + JCoreHelper.getJCoreSDKVersionInt()+JCoreHelper.getJPushSDKVersionInt());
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

    public static void sendToken(Context context, String token) {
        try {
            Bundle bundle = new Bundle();
            bundle.putString(HWPushManager.KEY_TTOKEN, token);
            bundle.putByte(HWPushManager.KEY_PLATFORM, PLATFORM_HUAWEI);
            HWPushManager.doAction(context, HWPushManager.ACTION_RREGISTER_TTOKEN, bundle);
        } catch (Throwable throwable) {
            Logger.w(TAG, "sendToken error:" + throwable.getMessage());
        }
    }

    private static boolean isAvailableEMMIVersion() {
        try {
            Class<?>[] clsArray = new Class<?>[]{String.class};
            Object[] objArray = new Object[]{"ro.build.version.emui"};
            @SuppressLint("PrivateApi") Class<?> SystemPropertiesClass = Class.forName("android.os.SystemProperties");
            Method get = SystemPropertiesClass.getDeclaredMethod("get", clsArray);
            String version = (String) get.invoke(SystemPropertiesClass, objArray);
            Logger.i(TAG, "get EMUI version is:" + version);
            if (!TextUtils.isEmpty(version)) {
                version = version.toLowerCase().replace("emotionui_", "");
                return compareVersion(version, "4.1") >= 0;
            }
        } catch (Throwable e) {
            Logger.e(TAG, " getEMUIVersion error:" + e);
        }
        return false;
    }

    private static boolean checkAppInstalled(Context context) {
        try {
            boolean b = true;
            if (getCheckAppInstalled(context)) {
                b = 0 == HuaweiApiAvailability.getInstance().isHuaweiMobileServicesAvailable(context);
            } else {
                Logger.ww(TAG, "checkAppInstalled is false");
            }
            return b;
        } catch (Throwable throwable) {
            Logger.ee(TAG, "Please check *.jar files your project depends on, can't load class - com.huawei.hms.api.HuaweiApiAvailability \nerror:" + throwable);
            throw new RuntimeException("Please check *.jar files your project depends on.", throwable);
        }
    }



    private static final String HW_CHECK_APP_INSTALLED = "hw_check_app_installed";
    private static Boolean checkAppInstalled = null;
    private static synchronized boolean getCheckAppInstalled(Context context){
        if (null != checkAppInstalled){
            return checkAppInstalled;
        }
        checkAppInstalled = true;
        String metaData = getMetaData(context, HW_CHECK_APP_INSTALLED);
        if ("false".equals(metaData)) {
           checkAppInstalled = false;
        }
        return checkAppInstalled;
    }

    private static int compareVersion(String v1Str, String v2Str) {
        if (v1Str.equals(v2Str)) {
            return 0;
        }
        try {
            String[] v1 = v1Str.split("[._]");
            String[] v2 = v2Str.split("[._]");

            if (v1.length > v2.length) {
                v2 = Arrays.copyOf(v2, v1.length);
            } else if (v1.length < v2.length) {
                v1 = Arrays.copyOf(v1, v2.length);
            }

            long diff;
            long l1;
            long l2;
            for (int i = 0; i < v1.length; i++) {
                if (TextUtils.isEmpty(v1[i])) {
                    l1 = 0;
                } else {
                    l1 = Long.parseLong(v1[i]);
                }

                if (TextUtils.isEmpty(v2[i])) {
                    l2 = 0;
                } else {
                    l2 = Long.parseLong(v2[i]);
                }

                diff = l1 - l2;

                //不为0可出结果，为0比下一位
                if (diff > 0) {
                    return 1;
                } else if (diff < 0) {
                    return -1;
                }
            }
            return 0;   //比较完所有位置，相等
        } catch (Throwable e) {  //出异常，保底用字符串比较
            return v1Str.compareTo(v2Str);
        }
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
     * 处理通知不展示消息
     *
     * @param context
     * @param notification
     * @param action           0:unshow
     */
    public static void doHWPushMessage(Context context, RemoteMessage.Notification notification, String action) {
        try {
            if (notification == null) {
                Logger.d(TAG, "notification is null");
                return;
            }
            if (!TextUtils.isEmpty(action)) {
                String intentUri = notification.getIntentUri();
                if (TextUtils.isEmpty(intentUri)) {
                    Logger.ww(TAG, "intentUri is null");
                    return;
                }
                Logger.dd(TAG, "intentUri is :"+intentUri);
                Intent uriIntent =Intent.parseUri(intentUri,0);
                Intent intent = new Intent(uriIntent);
                uriIntent.addCategory("android.intent.category.BROWSABLE");
                uriIntent.setComponent(null);
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.ICE_CREAM_SANDWICH_MR1) {
                    uriIntent.setSelector(null);
                }

                String content = intent.getDataString();
                if (TextUtils.isEmpty(content)) {
                    Logger.ww(TAG, "content is null");
                    return;
                }
                Bundle bundle = new Bundle();
                bundle.putByte(HWPushManager.KEY_PLATFORM, PLATFORM_HUAWEI);
                bundle.putInt(HWPushManager.KEY_NOTI_ID, notification.getNotifyId());
                bundle.putString(HWPushManager.KEY_DATA, content);
                HWPushManager.doAction(context, action, bundle);

            }
        } catch (Throwable throwable) {
            Logger.ww(TAG, "doHWPushMessage error:" + throwable.getMessage());
        }
    }


}
