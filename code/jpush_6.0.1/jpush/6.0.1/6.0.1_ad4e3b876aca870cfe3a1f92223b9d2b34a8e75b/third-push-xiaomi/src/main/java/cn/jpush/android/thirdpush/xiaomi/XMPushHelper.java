package cn.jpush.android.thirdpush.xiaomi;

import android.annotation.SuppressLint;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.pm.ActivityInfo;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.text.TextUtils;

import com.xiaomi.mipush.sdk.MiPushClient;
import com.xiaomi.mipush.sdk.MiPushMessage;
import com.xiaomi.mipush.sdk.PushMessageReceiver;

import org.json.JSONObject;

import java.lang.reflect.Method;

import cn.jpush.android.cache.Key;
import cn.jpush.android.cache.Sp;
import cn.jpush.android.helper.JCoreHelper;
import cn.jpush.android.helper.Logger;
import cn.jpush.android.thirdpush.xiaomi.BuildConfig;
/**
 * Created by cloud on 18/4/25.
 */

public class XMPushHelper {
    private static final String TAG = "XMPushHelper";
    public static final byte PLATFORM_XIAOMI = 1;
    private static final String XIAOMI_APPKEY = "XIAOMI_APPKEY";
    private static final String XIAOMI_APPID = "XIAOMI_APPID";
    //TODO 需要每次更新小米插件时，修改此字段
    private static final String VENDOR_SDK_VERSION_NAME = "5.7.8-C";
    private static boolean isSupport;
    private static boolean isInit;
    public static final String XIAOMI = "Xiaomi".toLowerCase();
    public static final String BLACK_SHARK = "blackshark";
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
            Logger.d(TAG, "context is null");
            return;
        }
        String MANUFACTURER = "";
        try {
            MANUFACTURER = Build.MANUFACTURER;
        } catch (Throwable e) {
            Logger.ww(TAG, "get MANUFACTURER failed - error:" + e);
        }
        if (!TextUtils.isEmpty(MANUFACTURER) && (TextUtils.equals(XIAOMI, MANUFACTURER.toLowerCase())||TextUtils.equals(BLACK_SHARK, MANUFACTURER.toLowerCase()))) {
            if (checkCanInvokeXiaoMiSDK(context)) {
                isSupport = true;
            }
        }
        Logger.kd(TAG, (isSupport?"support ":"not support ")+XIAOMI);
        isInit = true;
    }

    public static void register(Context context, Bundle bundle) {
        init(context);
        try {
            if(mBundle==null){
                mBundle=bundle;
            }
            loadAppkeyAndAppId(context);
            if(TextUtils.isEmpty(APP_KEY) || TextUtils.isEmpty(APP_ID)){
                sendException(context,XMPushManager.KEY_VENDOR_PUSH_APP_KEY_MISS);
                Logger.ke(TAG,"xiaomi sdk appkey or appid was empty,please check your manifest config");
                return;
            }
            MiPushClient.registerPush(context, APP_ID, APP_KEY);
            if(!isPushStopped(context)){
                MiPushClient.enablePush(context);
            }
        } catch (Throwable e) {
            sendException(context,XMPushManager.KEY_VENDOR_PUSH_INIT_UNKNOWN_EXCEPTION);
            Logger.e(TAG, "#unexpected - register error:", e);
        }
    }
    private static boolean isPushStopped(Context context){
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

    public static byte getRomType(Context context) {
        byte romType = PLATFORM_XIAOMI;
        return romType;
    }
    public static void sendException(Context context,String code){
        try {
            Bundle bundle = new Bundle();
            bundle.putString(XMPushManager.KEY_CODE, code);
            JSONObject object=new JSONObject();
            object.put(XMPushManager.KEY_ROM_TYPE,String.valueOf(PLATFORM_XIAOMI));
            object.put(XMPushManager.KEY_PLUGIN_SDK_VER, BuildConfig.plugin_sdk_version_name);
            object.put(XMPushManager.KEY_VENDOR_SDK_VER,VENDOR_SDK_VERSION_NAME);
            bundle.putString(XMPushManager.KEY_EXTRA, object.toString());
            XMPushManager.doAction(context, XMPushManager.ACTION_SEND_EXCEPTION, bundle);
        }catch (Throwable throwable){
        }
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
                    APP_KEY=mBundle.getString(XIAOMI_APPKEY);
                    APP_ID=mBundle.getString(XIAOMI_APPID);
                }else {
                    Logger.d(TAG, "NO push  config from api.");
                }
            }catch (Throwable throwable){
                Logger.d(TAG, "load push data defined from api error="+throwable);
            }
            //API 设置都没有配置时，使用清单文件中的配置
            if(TextUtils.isEmpty(APP_ID)&&TextUtils.isEmpty(APP_KEY)) {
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
                APP_KEY = metaData.getString(XIAOMI_APPKEY);
                APP_ID = metaData.getString(XIAOMI_APPID);
                Logger.d(TAG, "use manifest push config");
            }else {
                Logger.d(TAG, "use api push config");
            }
            if (TextUtils.isEmpty(APP_KEY) || APP_KEY.length() <= 3) {
                Logger.w(TAG, "metadata: " + XIAOMI_APPKEY + " - not defined in manifest");
                APP_KEY = null;
            } else if (APP_KEY.startsWith("MI-")){
                APP_KEY = APP_KEY.substring(3, APP_KEY.length());
            }
            if (TextUtils.isEmpty(APP_ID) || APP_ID.length() <= 3) {
                Logger.w(TAG, "metadata: " + XIAOMI_APPID + " - not defined in manifest");
                APP_ID = null;
            } else if (APP_ID.startsWith("MI-")){
                APP_ID = APP_ID.substring(3, APP_ID.length());
            }
        } catch (Throwable e) {
            Logger.w(TAG, "load plugin sdk config info error:" + e);
        }
        Logger.kd(TAG, XIAOMI_APPKEY + " value:" + APP_KEY);
        Logger.kd(TAG, XIAOMI_APPID + " value:" + APP_ID);

    }


    private static boolean isXiaoMiDevice(Context context) throws Throwable {
        if (com.xiaomi.mipush.sdk.MiPushClient.shouldUseMIUIPush(context)) {
            return true;
        }
        return false;
    }

    private static boolean checkCanInvokeXiaoMiSDK(Context context) {
        boolean ret = false;
        //1. PluginXiaomiPlatformsReceiver is config
        //2. load com.xiaomi.mipush.sdk.MiPushClient class success
        try {
            if (isXiaoMiDevice(context)) {
                ret = checkReceiver(context);
            } else {
                Logger.kd(TAG, "should not Use MIUIPush");
            }
        } catch (Throwable e) {
            Logger.ke(TAG, "Please check *.jar files your project depends on, can't load class - com.xiaomi.mipush.sdk.MiPushClient \nerror:" + e);
            throw new RuntimeException("Please check *.jar files your project depends on.", e);
        }
        return ret;
    }

    private static boolean checkReceiver(Context context){
        ActivityInfo receiver = getSubReceiver(context, context.getPackageName(), PushMessageReceiver.class);
        if (receiver != null){
            Logger.d(TAG, "found receiver:" + receiver.name);
            return true;
        } else {
            Logger.ww(TAG, "AndroidManifest.xml missing receiver extends xiaomi's PushMessageReceiver");
            return false;
        }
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
        return MiPushClient.getRegId(context);
    }

    private static final String KEY_FLAG_CLEAR_PLUGIN_RID = "flag_clear_plugin_xiaomi_rid";

    public static boolean isNeedClearToken(Context context){

        String appKey = getAppkey(context);
        String appId = getAppId(context);
        if (TextUtils.isEmpty(appId) || TextUtils.isEmpty(appKey)) {
            Logger.ii(TAG, XIAOMI+ "appkey or appid is empty,need not clear plugin rid");
            return false;
        }

        String jpushAppKey = JCoreHelper.getAppKey(context);

        if (TextUtils.isEmpty(jpushAppKey)) {
            Logger.ii(TAG, "jpush appkey is empty,need not clear plugin rid");
            return false;
        }
        String cacheAppInfo = Sp.get(context, Key.ThirdPush_ClearFlag());
        String currentAppInfo = XMPushManager.toHash(appKey + appId + jpushAppKey + JCoreHelper.getJCoreSDKVersionInt()+JCoreHelper.getJPushSDKVersionInt());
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



    /**
     * 处理通知送达
     * @param context
     * @param miPushMessage
     * @param action 0:arrived,1:show 2:clicked
     */
    public static void doMiPushMessage(Context context, MiPushMessage miPushMessage, String action){
        try{
            if(miPushMessage==null){
                Logger.d(TAG,"miPushMessage is null");
                return;
            }
            Logger.d(TAG,"MiPushMessage:"+miPushMessage);
            if(!TextUtils.isEmpty(action)){
                Bundle bundle = new Bundle();
                bundle.putString(XMPushManager.KEY_DATA,miPushMessage.getContent());
                bundle.putString(XMPushManager.KEY_MSG_ID,miPushMessage.getMessageId());
                bundle.putInt(XMPushManager.KEY_NOTI_ID,miPushMessage.getNotifyId());
                bundle.putByte(XMPushManager.KEY_PLATFORM,PLATFORM_XIAOMI);
                XMPushManager.doAction(context,action,bundle);
            }
        }catch (Throwable throwable){
            Logger.w(TAG,"doMiPushMessage error:"+throwable.getMessage());
        }
    }

    public static void clearNotification(Context context,int notificationID) {
        Logger.d(TAG,"clearNotification ,notificationID:"+notificationID);
        MiPushClient.clearNotification(context,notificationID);
    }
    public static void clearAllNotification(Context context) {
        Logger.d(TAG,"clearAllNotification ");
        MiPushClient.clearNotification(context);
    }
}
