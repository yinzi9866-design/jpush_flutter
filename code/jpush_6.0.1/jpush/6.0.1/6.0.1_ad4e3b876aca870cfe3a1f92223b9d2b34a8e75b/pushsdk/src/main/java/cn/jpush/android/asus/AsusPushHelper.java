package cn.jpush.android.asus;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.pm.ActivityInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.text.TextUtils;


import org.json.JSONObject;

import java.lang.reflect.Field;

import cn.jiguang.push.asus.api.UPSPushManager;
import cn.jiguang.push.asus.api.callback.TokenResult;
import cn.jiguang.push.asus.api.callback.UPSRegisterCallBack;
import cn.jpush.android.cache.Key;
import cn.jpush.android.cache.Sp;
import cn.jpush.android.helper.JCoreHelper;
import cn.jpush.android.helper.Logger;
import cn.jpush.android.local.JPushConstants;
import cn.jpush.android.thirdpush.ThirdPushManager;


/**
 * Created by cloud on 18/4/23.
 */

public class AsusPushHelper {
    private static final String TAG = "AsusPushHelper";
    public static final byte PLATFORM_ASUS = 6;
    private static boolean isSupport;
    private static boolean isInit;
    public static final String ASUS = "asus".toLowerCase();

    public static String APP_KEY = "";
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
        if(isAsusDevice()){
           if (checkReceiver(context)&& (UPSPushManager.isSupportPush(context))) {
            isSupport = true;
           }
        }
        Logger.d(TAG, (isSupport ? "support " : "not support ") + ASUS);
        isInit = true;
    }

    private static boolean isAsusDevice() {
        boolean isAsus = "asus".equalsIgnoreCase(Build.BRAND);
        if (!isAsus){
            isAsus = "asus".equalsIgnoreCase(Build.MANUFACTURER);
        }
        return isAsus;
    }

    public static void register(final Context context) {
        try {
            init(context);
            if (!isSupport) {
                return;
            }

            UPSPushManager.registerToken(context, getAppkey(context), new UPSRegisterCallBack() {
                @Override
                public void onResult(TokenResult tokenResult) {
                    try {
                        Logger.dd(TAG, "tokenResult:" + tokenResult);
                        sendException(context,tokenResult.getCode());
                        String token = tokenResult.getToken();
                        ThirdPushManager.getInstance().uploadRegIdOnMainProcess(context,PLATFORM_ASUS,token);
                    }catch (Throwable throwable){

                    }
                }
            });
        } catch (Throwable throwable) {
            Logger.w(TAG, "register error:" + throwable.getMessage());
        }

    }

    public static byte getRomType(Context context) {
        byte romType = PLATFORM_ASUS;
        return romType;
    }

    public static String getAppkey(Context context) {
        if(!TextUtils.isEmpty(APP_KEY)){
            return APP_KEY;
        }
        return JCoreHelper.getAppKey(context);
    }

    public static String getAppId(Context context) {
        return "";
    }

    private static boolean checkReceiver(Context context){
        ActivityInfo receiver = getSubReceiver(context, context.getPackageName(), AsusPushMessageReceiver.class);
        if (receiver != null){
            Logger.d(TAG, "found receiver:" + receiver.name);
            return true;
        } else {
            Logger.ww(TAG, "AndroidManifest.xml missing receiver extends asus's AsusPushMessageReceiver");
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
                Logger.d(TAG, "pkgInfo info is null");
                return null;
            }

            for (ActivityInfo receiver : pkgInfo.receivers) {
                try {
//                    Logger.d(TAG, "receiver:" + receiver.name);

                    // Class.forName 会对查找类静态代码进行初始化，如果用户receiver有没创建looper的Handler执行，会
                    // 报 Can't create handler inside thread that has not called Looper.prepare() 异常。该段代码在子线程执行。
                    if (cls.isAssignableFrom(Class.forName(receiver.name, false, cls.getClassLoader()))){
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



    public static String getToken(Context context) {
        return UPSPushManager.getPushToken(context);
    }

    public static boolean isNeedClearToken(Context context) {

        String appKey = getAppkey(context);
        if (TextUtils.isEmpty(appKey)) {
            Logger.ii(TAG, ASUS + " appkey or appid is empty,need not clear plugin rid");
            return false;
        }

        String jpushAppKey = JCoreHelper.getAppKey(context);

        if (TextUtils.isEmpty(jpushAppKey)) {
            Logger.ii(TAG, "jpush appkey is empty,need not clear plugin rid");
            return false;
        }
        String cacheAppInfo = Sp.get(context, Key.ThirdPush_ClearFlag());
        String currentAppInfo = AsusPushManager.toHash(appKey + jpushAppKey + JCoreHelper.getJCoreSDKVersionInt()+JCoreHelper.getJPushSDKVersionInt());
        if (TextUtils.isEmpty(cacheAppInfo)) {
            //3.3.9之前的版本一直为空。导致升级到3.3.9时不会重新刷新token
            Sp.set(context,Key.ThirdPush_ClearFlag().set(currentAppInfo));
            return true;

        }

        if (TextUtils.isEmpty(currentAppInfo)) {
            //MD5失败时清除一下
            return true;
        }

        if (!TextUtils.equals(cacheAppInfo, currentAppInfo)) {
            Logger.d(TAG,"local set changed,re bind token");
            Sp.set(context,Key.ThirdPush_ClearFlag().set(currentAppInfo));
            return true;
        }
        return false;
    }

    public static void sendException(Context context, int code) {
        try {
            Bundle bundle = new Bundle();
            bundle.putString(AsusPushManager.KEY_CODE, code+"");
            JSONObject object = new JSONObject();
            object.put(AsusPushManager.KEY_ROM_TYPE, String.valueOf(PLATFORM_ASUS));
            object.put(AsusPushManager.KEY_PLUGIN_SDK_VER, JPushConstants.SDK_VERSION_NAME );
            object.put(AsusPushManager.KEY_VENDOR_SDK_VER, getSDKVersion());
            bundle.putString(AsusPushManager.KEY_EXTRA, object.toString());
            AsusPushManager.doAction(context, AsusPushManager.ACTION_SEND_EXCEPTION, bundle);
        } catch (Throwable throwable) {
        }
    }

    private static String getSDKVersion() {
        try {
            Class<?> asusCore = Class.forName("cn.jiguang.push.asus.b.e");
                Field declaredField = asusCore.getDeclaredField("SDK_VERSION");
                declaredField.setAccessible(true);
                String versionName = (String) declaredField.get(asusCore);
                return versionName;
        } catch (Throwable throwable) {
        }
        return "";
    }
}
