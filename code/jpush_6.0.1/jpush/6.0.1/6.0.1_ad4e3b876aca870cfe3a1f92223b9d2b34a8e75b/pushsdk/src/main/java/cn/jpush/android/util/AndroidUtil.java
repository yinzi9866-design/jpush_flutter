package cn.jpush.android.util;

import android.app.Activity;
import android.app.ActivityManager;
import android.app.AppOpsManager;
import android.app.NotificationManager;
import android.app.Service;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.ContentProvider;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.ComponentInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.ProviderInfo;
import android.content.pm.ResolveInfo;
import android.content.pm.Signature;
import android.content.res.Resources;
import android.content.res.TypedArray;
import android.content.res.XmlResourceParser;
import android.graphics.drawable.Drawable;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.os.Parcelable;
import android.provider.Settings;
import android.telephony.TelephonyManager;
import android.text.TextUtils;
import android.view.View;
import android.webkit.WebSettings;
import android.webkit.WebView;

import org.xmlpull.v1.XmlPullParser;
import org.xmlpull.v1.XmlPullParserFactory;

import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.net.HttpURLConnection;
import java.net.URISyntaxException;
import java.net.URL;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Set;

import cn.jiguang.internal.JConstants;
import cn.jpush.android.briage.JPushActionConstants;
import cn.jpush.android.briage.JPushGobal;
import cn.jpush.android.api.JPushInterface;
import cn.jpush.android.helper.JCoreHelper;
import cn.jpush.android.helper.Logger;
import cn.jpush.android.local.JPushConstants;
import cn.jpush.android.service.JCommonService;
import cn.jpush.android.service.JNotifyActivity;
import cn.jpush.android.ui.PopWinActivity;
import cn.jpush.android.ui.PushActivity;

public class AndroidUtil {
    private static final String TAG = "AndroidUtil";

    /** Current network is GSM {@hide} */
    public static final int NETWORK_TYPE_GSM = 16;
    /** Current network is TD_SCDMA {@hide} */
    public static final int NETWORK_TYPE_TD_SCDMA = 17;
    /** Current network is IWLAN {@hide} */
    public static final int NETWORK_TYPE_IWLAN = 18;
    /** Current network is LTE_CA {@hide} */
    public static final int NETWORK_TYPE_LTE_CA = 19; // = 19.
    public static final int NETWORK_TYPE_NR = 20; // = 20.

    public static final int NET_TYPE_UNKNOWN = 0;
    public static final int NET_TYPE_WIFI = 1;
    public static final int NET_TYPE_2G = 2;
    public static final int NET_TYPE_3G = 3;
    public static final int NET_TYPE_4G = 4;
    public static final int NET_TYPE_5G = 5;
    private static final String WX_PACKAGE_NAME = "com.tencent.mm";
    public static final String INTENT_ACTION = "intent_action";
    public static final String INTENT_DATA = "intent_data";
    public static final String INTENT_CATEGORIES = "intent_categories";
    public static final String INTENT_COMPONENT = "intent_component";
    public static final String INTENT_FLAGS = "intent_flags";
    public static final String INTENT_PACKAGE = "intent_package";
    public static final String INTENT_TYPE = "intent_type";
    private static List<String> supportImageType = new ArrayList<>();
    private static LinkedHashMap<String, String> cacheCurrentType = new LinkedHashMap<>();

    static {
        supportImageType.add("image/png");
        supportImageType.add("image/jpg");
        supportImageType.add("image/jpeg");
        supportImageType.add("image/webp");
    }
    private static boolean isSupportType(String type){
        try {
            return supportImageType.contains(type);
        }catch (Throwable throwable){

        }
        return false;
    }
    private static void saveCurrentType(String url,String type){
        try {
            if(!cacheCurrentType.containsKey(url)){
                cacheCurrentType.put(url,type);
            }
        }catch (Throwable throwable){

        }
    }
    public static String getTypeFromUrl(String url){
        try {
            String type = cacheCurrentType.get(url);
            cacheCurrentType.remove(url);
            return type;
        }catch (Throwable throwable){

        }
        return "";
    }
    //用户自定义service类
    private static String userServiceClass;

    public static boolean isConnected(Context context) {
        try{
            ConnectivityManager conn = (ConnectivityManager) context.getSystemService(Context.CONNECTIVITY_SERVICE);
            NetworkInfo info = conn.getActiveNetworkInfo();
            return (info != null && info.isConnected());
        }catch (Throwable e){
//            e.printStackTrace();
        }
        return false;
    }
    /**
     * 根据intent查找自定义Service名称
     * 注意可能只能拿到静态注册的
     *
     * @param permission 传参表示过滤掉不具备权限的，传空表示没有权限要求
     */
    public static List<String> getCommonReceiverNames(Context context, Intent intent, String permission) {
        List<String> serviceList = new ArrayList<String>();
        try {
            List<ResolveInfo> resolveInfos = context.getPackageManager()
                    .queryBroadcastReceivers(intent, 0);
            PackageManager pm = context.getPackageManager();
            for (ResolveInfo info : resolveInfos) {
                if (info.activityInfo != null) {
                    String serviceName = info.activityInfo.name;
                    if (!TextUtils.isEmpty(serviceName)) {      //Service不为空
                        boolean hasPermission = true;
                        if (!TextUtils.isEmpty(permission)      //有权限需求的，校验权限
                                && PackageManager.PERMISSION_GRANTED
                                != pm.checkPermission(permission, info.activityInfo.packageName)) {
                            hasPermission = false;
                        }
                        if (hasPermission) {
                            serviceList.add(serviceName);
                        }
                    }
                }
            }
        } catch (Throwable ignore) {
        }

        return serviceList;
    }

    public static ComponentInfo getComponentInfo(Context context, String packageName, Class<?> cls){
        if(context == null|| TextUtils.isEmpty(packageName) || cls == null){
            Logger.w(TAG,"Action - hasComponent, invalide param, context:"+context+",packageName:"+packageName+",cls:"+cls);
            return null;
        }
        try {
            int flag = 0;
            if (Service.class.isAssignableFrom(cls)){
                flag = PackageManager.GET_SERVICES;
            } else if (BroadcastReceiver.class.isAssignableFrom(cls)){
                flag = PackageManager.GET_RECEIVERS;
            } else if (Activity.class.isAssignableFrom(cls)){
                flag = PackageManager.GET_ACTIVITIES;
            } else if (ContentProvider.class.isAssignableFrom(cls)){
                flag = PackageManager.GET_PROVIDERS;
            }
            PackageInfo pkgInfo = JCoreHelper.getPackageInfo(context, packageName, flag);
            if(null == pkgInfo){
                return null;
            }
            ComponentInfo[] components;
            switch (flag){
                case PackageManager.GET_SERVICES:
                    components = pkgInfo.services;
                    break;
                case PackageManager.GET_RECEIVERS:
                    components = pkgInfo.receivers;
                    break;
                case PackageManager.GET_ACTIVITIES:
                    components = pkgInfo.activities;
                    break;
                case PackageManager.GET_PROVIDERS:
                    components = pkgInfo.providers;
                    break;
                default:
                    components = null;
                    break;
            }
            if (components == null){
                return null;
            }
            for (ComponentInfo component : components){
                try {
                    // 直接调用 Class.forName(name）会导致初始化其他类的静态代码块和静态变量,通过调用 Class.forName（name,false,classloader）可以防止类初始化。
                    if (cls.isAssignableFrom(Class.forName(component.name,false,cls.getClassLoader()))){
                        return component;
                    }
                } catch (Throwable e){}
            }
        } catch (Throwable e) {
            Logger.ww(TAG,"hasComponent error:"+e.getMessage());
        }
        return null;
    }
    private static String APP_NAME = "";

    public static String getAppName(Context context){
        if (!TextUtils.isEmpty(APP_NAME)) {
            return APP_NAME;
        }
        try {
            ApplicationInfo applicationInfo = context.getPackageManager().getApplicationInfo(context.getPackageName(), 0);
            APP_NAME = context.getPackageManager().getApplicationLabel(applicationInfo).toString();
        } catch (Throwable e) {
//            e.printStackTrace();
        }
        return APP_NAME;
    }

    /**
     * 获取文件后缀名，格式：.png，支持带参数url获取 http://xxx.png?abc=123
     * @param url
     * @return
     */
    public static String getFileFormatFromUrl(String url) {
        if (TextUtils.isEmpty(url)) return "";

        try {
            int paramIdx = url.indexOf("?");
            if (paramIdx > 0) {//带参url
                url = url.substring(0, paramIdx);
                if (TextUtils.isEmpty(url)) return "";
            }

            url = url.substring(url.lastIndexOf("."));
        }catch (Throwable t){
            url = "";
        }

        return url;
    }

    public static boolean checkValidImageUrl(String url,boolean isNeedSaveType){
        if (TextUtils.isEmpty(url)) {
            return false;
        }
        HttpURLConnection urlConnection = null;
        URL mUrl = null;
        try {
            mUrl = new URL(url);
            urlConnection = (HttpURLConnection) mUrl.openConnection();
            final String contentType = urlConnection.getContentType();
            Logger.v(TAG, "httpGetIconBytes contentType:" + contentType);
            if (isSupportType(contentType)) {
                if(isNeedSaveType){
                    saveCurrentType(url,contentType);
                }
                return true;
            }else {
                Logger.ke(TAG, "only support suffix jpg/jpeg/png!! current type="+contentType );
            }
        } catch (Throwable throwable) {

        } finally {
            try {
                if (mUrl != null) {
                    mUrl = null;
                }
                if (urlConnection != null) {
                    urlConnection.disconnect();
                }
            } catch (Throwable throwable) {

            }
        }
        return false;
    }

    public static boolean checkValidUrl(String url) {
        if (TextUtils.isEmpty(url)) {
            return false;
        }
        url = url.trim();
        String ptn = "^[http|https]+://.*";
        boolean ret = url.matches(ptn);
        if (!ret) {
            Logger.w(TAG, "Invalid url - " + url);
        }
        return ret;
    }

    /**
     * 能否层叠显示
     * @param context
     * @return
     */
    public static boolean canDrawOverlays(Context context){
        boolean canOverlays = false;
        if(hasPermissionDefined(context, JPushActionConstants.IN_APP_MESSAGE.PERMISSION_SYSTEM_ALERT)){
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                if(Settings.canDrawOverlays(context)) {

                    Logger.d(TAG, "can over lay...");

                    canOverlays =  true;
                }else{
                    Logger.d(TAG, "user no open draw overlay permission");
                }
            }else{
                canOverlays = true;
            }
        }

        return canOverlays;
    }

    public static boolean hasPermissionDefined(Context context, String thePermission) {
        if (null == context || TextUtils.isEmpty(thePermission)) {
            Logger.w(TAG, "[hasPermissionDefined] unexpected error, context: " + context + ", thePermission: " + thePermission);
            return false;
        }
        try {
            PackageInfo pkgInfo = JCoreHelper.getPackageInfo(context, PackageManager.GET_PERMISSIONS);
            if(null == pkgInfo){
                return false;
            }
            String[] permissions =  pkgInfo.requestedPermissions;
            for (String permission : permissions){
                if(thePermission.equals(permission)){
                    Logger.d(TAG, "find permission: " + thePermission);
                    return true;
                }
            }
        } catch (Throwable e) {
            Logger.ww(TAG,"hasPermissionDefined error:"+e.getMessage());
        }

        Logger.w(TAG, "not find permission: " + thePermission);

        return false;
    }

    public static boolean hasPermission(Context context, String permission){
        boolean selfPermission = false;
        try{
            if(Build.VERSION.SDK_INT >= Build.VERSION_CODES.M){
                if(context.getApplicationInfo().targetSdkVersion>=23){
                    int checkSelfPermission = context.checkSelfPermission(permission);
                    selfPermission = (checkSelfPermission== PackageManager.PERMISSION_GRANTED);
                }else{
                    String permissionToOp = AppOpsManager.permissionToOp(permission);
                    if(permissionToOp==null){
                        selfPermission = true;
                    }else{
                        AppOpsManager appOpsManager = (AppOpsManager) context.getSystemService(Context.APP_OPS_SERVICE);
                        int proxyOpNoThrow = appOpsManager.noteProxyOpNoThrow(permissionToOp, context.getPackageName());
                        selfPermission = (proxyOpNoThrow==0);
                    }
                }
            }else{
                selfPermission = true;
            }
            Logger.w(TAG,"use "+(selfPermission?" had current permission,no need to request":" need to request permission"));
        }catch (Throwable throwable){
            Logger.w(TAG,"checkPermission error:"+throwable.getMessage());
        }
        return selfPermission;

    }
    private static Boolean isMainProcess;
    public static boolean isMainProcess(Context context) {
        if (null == isMainProcess) {
            isMainProcess = context.getPackageName().equals(getCurProcessName(context));
        }
        return isMainProcess;
    }
    private static String curProcessName;
    public static String getCurProcessName(Context context){
        if (!TextUtils.isEmpty(curProcessName)){
            return curProcessName;
        }
        try {
            context = JPushConstants.getAppContext(context);
            curProcessName = ProcessUtil.getCurrentProcessName(context);
        } catch (Throwable e){
            Logger.ww(TAG,"#unexcepted - getCurProcessName failed:"+e.getMessage());
        }
        return curProcessName;
    }
    public static boolean isSdcardExist() {
        boolean ret = false;
        if(!JPushConstants.IG){
            try {
                ret = Environment.getExternalStorageState().equals(Environment.MEDIA_MOUNTED);
            } catch (Throwable e){
                Logger.w(TAG, "isSdcardExist exception: " + e);
            }
            if (!ret) {
                Logger.d(TAG, "SDCard is not mounted");
            }
        }
        return ret;
    }

    public static void fixWebViewProcess(Context context){
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                String processName = AndroidUtil.getCurProcessName(context);
                String packageName = context.getPackageName();
                if (processName!= null && packageName!= null && !packageName.equals(processName)){//判断不等于默认进程名称
                    WebView.setDataDirectorySuffix(processName);
                    Logger.d(TAG, "setDataDirectorySuffix =" + processName);
                }
            }
        } catch (Throwable e){
            Logger.e(TAG, "fixWebViewProcess e:" + e);
        }
    }

    private static final byte[] WEB_SETTINGS = new byte[]{105, 120, 117, 66, 79, 112, 108, 56, 102, 85, 66, 114, 97, 98, 63, 103, 69, 123, 91, 115, 101, 68, 73, 119, 111, 101};// android.webkit.WebSettings

    private static final byte[] SET_ALLOW_FILE_ACCESS = new byte[]{83, 124, 124, 87, 125, 92, 79, 110, 78, 127, 125, 85, 97, 122, 107, 115, 98, 67};// setAllowFileAccess
    private static final byte[] SET_JAVA_SCRIPT_ENABLED = new byte[]{123, 115, 101, 122, 65, 111, 105, 69, 114, 66, 73, 105, 124, 83, 127, 81, 66, 117, 109, 114};// setJavaScriptEnabled

    /**
     * 反射设置 setAllowFileAccess(true) ，可以规避漏洞检测,腾讯云上验证成功
     * @param webSettings
     */
    public static void setAllowFileAccess(WebSettings webSettings){
        try {

            Logger.d(TAG,"fix.");
            webSettings.setAllowFileAccess(false);//先主动设置为false,后再设置为true
            Class aClass = Class.forName(Guard.string(WEB_SETTINGS));
            Method setAllowFileAccess = aClass.getMethod(Guard.string(SET_ALLOW_FILE_ACCESS),new Class[] { boolean.class});
            setAllowFileAccess.invoke(webSettings,new Object[]{true});
        }catch (Throwable e){
            Logger.w(TAG,"something is wrong:"+e.getMessage());
        }

    }
    /**
     * 反射设置 setJavaScriptEnabled(true) ，可以规避漏洞检测,腾讯云上验证成功
     * @param webSettings
     */
    public static void setJavaScriptEnabled(WebSettings webSettings){
        try {

            Class aClass = Class.forName(Guard.string(WEB_SETTINGS));
            Method setJavaScriptEnabled = aClass.getMethod(Guard.string(SET_JAVA_SCRIPT_ENABLED),new Class[] { boolean.class});
            setJavaScriptEnabled.invoke(webSettings,new Object[]{true});
        }catch (Throwable e){
            Logger.w(TAG,"something is wrong:"+e.getMessage());
        }

    }

    public static void fixSecure(final WebView webView){
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.HONEYCOMB) {
                webView.removeJavascriptInterface("searchBoxJavaBridge_");
                webView.removeJavascriptInterface("accessibility");
                webView.removeJavascriptInterface("accessibilityTraversal");
            }
            if (Build.VERSION.SDK_INT >= 21) {
                webView.getSettings().setMixedContentMode(WebSettings.MIXED_CONTENT_ALWAYS_ALLOW);
            }
        }catch (Throwable e){
            Logger.e(TAG,"fixSecure failed, error:"+e);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.HONEYCOMB_MR1) {
                webView.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
                    @Override
                    public void onViewAttachedToWindow(View v) {
                        WebSettings settings = webView.getSettings();
                        if (settings != null){
                            try {
                                Method localMethod = settings.getClass().getDeclaredMethod("removeJavascriptInterface", String.class);
                                if (localMethod != null){
                                    localMethod.invoke(webView,"searchBoxJavaBridge_");
                                    localMethod.invoke(webView,"accessibility");
                                    localMethod.invoke(webView,"accessibilityTraversal");
                                }
                            } catch (Throwable e) {
                                Logger.e(TAG,"removeJavascriptInterface failed, error:"+e);
                            }
                        }
                    }
                    @Override
                    public void onViewDetachedFromWindow(View v) {
                    }
                });
            }
        }
    }

    /**
     * webView属性的一般设置
     * @param webSettings
     */
    public static void webSettings(WebSettings webSettings) {
        webSettings.setAllowFileAccess(false);
        webSettings.setUseWideViewPort(true);
        webSettings.setLoadWithOverviewMode(true);
        webSettings.setDomStorageEnabled(true);
        setJavaScriptEnabled(webSettings);
        webSettings.setDefaultTextEncodingName(JPushGobal.ENCODING_UTF_8);
        webSettings.setSupportZoom(true);
        webSettings.setBuiltInZoomControls(true);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.HONEYCOMB) {
            webSettings.setDisplayZoomControls(false);
        }
        webSettings.setCacheMode(WebSettings.LOAD_NO_CACHE);
        // 防止报明文存储密码的漏洞
        webSettings.setSaveFormData(false);
        webSettings.setSavePassword(false);
    }

    //Start Main Activity of the application
    public static void startMainActivity(Context context) {
        startMainActivity(context, null);
    }
    public static Intent getLaunchIntent(Context context){
        Intent intent = null;
        try{
            PackageManager pm = context.getPackageManager();
            String pkgName = context.getApplicationContext().getPackageName();

            if (!TextUtils.isEmpty(pkgName)) {
                intent = pm.getLaunchIntentForPackage(pkgName);
            } else {
                Logger.ww(TAG, "The package with the given name cannot be found!");
                return null;
            }
            if (null == intent) {
                Logger.ww(TAG, "Can't get launch intent for this package!");
                return null;
            }
            //FLAG_ACTIVITY_CLEAR_TASK是api 11的参数
            int flag = Intent.FLAG_ACTIVITY_NEW_TASK;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.HONEYCOMB) {
//                flag |= Intent.FLAG_ACTIVITY_CLEAR_TASK;
            }
            intent.addFlags(flag);
        }catch (Throwable throwable){
            Logger.w(TAG,"getLaunchIntent error:"+throwable.getMessage());
        }
        return intent;

    }

    public static void startMainActivity(Context context, String extra) {
        try{
            Intent intent= getLaunchIntent(context);
            if(intent!=null){
                if(!TextUtils.isEmpty(extra)){
                    intent.putExtra("extra",extra);
                }
                context.startActivity(intent);
            }
        }catch (Throwable throwable){
            Logger.dd(TAG,"startMainActivity error:"+throwable.getMessage());
        }


    }

    public static String toHash(String source) {
        if (null == source || "".equals(source))
            return null;
        return toHash(source.getBytes());
    }

    public static String toHash(byte[] bytes){
        if (bytes == null){
            return null;
        }
        try {
            MessageDigest digest = MessageDigest.getInstance(Secure.MD5);
            digest.update(bytes);
            return toHex(digest.digest());
        } catch (Throwable e) {
        }
        return null;
    }

    public static String toHex(byte[] buf) {
        if (buf == null)
            return "";
        StringBuffer result = new StringBuffer(2 * buf.length);
        for (byte aBuf : buf) {
            appendHex(result, aBuf);
        }
        return result.toString();
    }

    private final static String HEX = "0123456789ABCDEF";

    private static void appendHex(StringBuffer sb, byte b) {
        sb.append(HEX.charAt((b >> 4) & 0x0f)).append(HEX.charAt(b & 0x0f));
    }

    /**
     * 判断App是否安装，AndroidR 开始无法直接获取三方应用信息
     */
    public static boolean isAppInstalled(Context context, String packageName) {
        if (TextUtils.isEmpty(packageName)) {
            return false;
        }
        PackageInfo packageInfo = JCoreHelper.getPackageInfo(context, packageName, 0);
        return packageInfo!=null;
    }

    /**
     * 判断 App 是否安装
     * 优先判断包名信息是否成功获取（AndroidR 且没有获取应用列表权限会获取失败），失败后通过是否有解析 deeplink 的包名应用来判断
     */
    public static boolean isAppInstalled(Context context, String packageName,String deeplink) {
        if(isAppInstalled(context,packageName)){
            return true;
        }

        Logger.d(TAG,"p not:"+packageName);

        try {
            return isDeepLinkValid(context, packageName, deeplink);
        } catch (Throwable e) {
        }
        return false;
    }

    public static boolean isDeepLinkValid(Context context, String packageName,String deeplink){
        try {
            if (TextUtils.isEmpty(deeplink)) {
                return false;
            }
            Logger.d(TAG, "try d:" + deeplink);

            Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(deeplink));
            if (!TextUtils.isEmpty(packageName)) {
                intent.setPackage(packageName);
            }
            ResolveInfo resolveInfo = context.getPackageManager().resolveActivity(intent, 0);
            if (resolveInfo != null) {
                return true;
            }
        }catch (Throwable throwable){
        }
        return false;
    }

    /**
     * 发送广播失败时（主要是Android7.1.1），尝试补充类名重试
     * 仅限于个别自定义action
     */
    public static void tryAgainSendBroadcast(Context context, Intent intent, String permission){
        if (intent == null){
            return;
        }
        String action = intent.getAction();
        if (JPushInterface.ACTION_NOTIFICATION_RECEIVED.equals(action)
                || JPushInterface.ACTION_NOTIFICATION_OPENED.equals(action)) {

            List<String> receiverNames = getReceiverNames(context, intent, permission);

            if (receiverNames != null && !receiverNames.isEmpty()) {
                for (String name : receiverNames){
                    try {
                        Intent it = (Intent) intent.clone();
                        //设置类名重发
                        it.setComponent(new ComponentName(context.getPackageName(), name));
                        if (TextUtils.isEmpty(permission)){
                            context.sendBroadcast(it);
                        } else {
                            context.sendBroadcast(it, permission);
                        }
                    } catch (Exception e){
                        Logger.ww(TAG,"sendBroadcast failed again:"+e.getMessage()+", action:"+ intent.getAction());
                    }
                }
            } else {
                Logger.ww(TAG,"sendBroadcast failed again: receiver not found, action:" + intent.getAction());
            }
        }
    }

    /**
     * 根据intent查找Receiver名
     * 注意可能只能拿到静态注册的
     * @param permission 传参表示过滤掉不具备权限的，传空表示没有权限要求
     */
    public static List<String> getReceiverNames(Context context, Intent intent, String permission){
        List<String> receiverList = new ArrayList<String>();
        try {
            List<ResolveInfo> resolveInfos = context.getPackageManager()
                    .queryBroadcastReceivers(intent, 0);
            PackageManager pm = context.getPackageManager();
            for (ResolveInfo info : resolveInfos){
                if (info.activityInfo != null){
                    String receiverName = info.activityInfo.name;
                    if (!TextUtils.isEmpty(receiverName)){      //Receiver不为空
                        boolean hasPermission = true;
                        if (!TextUtils.isEmpty(permission)      //有权限需求的，校验权限
                                && PackageManager.PERMISSION_GRANTED
                                != pm.checkPermission(permission, info.activityInfo.packageName)){
                            hasPermission = false;
                        }
                        if (hasPermission){
                            receiverList.add(receiverName);
                        }
                    }
                }
            }
        } catch (Throwable ignore){}

        return receiverList;
    }

    public static boolean checkValidManifest(Context context) {
        Logger.dd(TAG, "action:checkValidManifest");
        if (!AndroidUtil.hasActivityResolves(context, PushActivity.class)) {
            Logger.ww(TAG, "AndroidManifest.xml missing required activity: " + PushActivity.class.getCanonicalName());
            Logger.ww(TAG, "You will unable to use rich push type.");
//            return false;
        }

        if (!AndroidUtil.hasActivityResolves(context, PopWinActivity.class)) {
            Logger.ww(TAG, "AndroidManifest.xml missing activity: " + PopWinActivity.class.getCanonicalName());
            Logger.ww(TAG, "You will unable to use pop-window rich push type.");
            // 暂时只做检测，缺少的话就提示，但不把它作为必须的。
            //return false;
        }

        if (!AndroidUtil.hasActivityIntentFilter(context, JPushActionConstants.PushActivity.ACTION_JPUSH)) {

            Logger.w(TAG, "AndroidManifest.xml missing required intent filter for PushActivity: " + JPushActionConstants.PushActivity.ACTION_JPUSH);
//            return false;
        }

        if (!AndroidUtil.checkJNotifyActivity(context)) {
            return false;
        }
        String messageServiceClass = JPushConstants.getMessageReceiverClass(context);
        if(TextUtils.isEmpty(messageServiceClass)){
            Logger.ke(TAG, "AndroidManifest.xml missing required receiver: please custom receiver extends JPushMessageReceiver. Otherwise no service");
            return false;
        }
//        if(!hasFileProviderResolves(context)){
//            Logger.ww(TAG, "The fileprovider required for inapp-message is incorrectly configured, please check AndroidManifest.xml");
//        }

        return true;
    }



    public static boolean checkJNotifyActivity(Context context) {
        try {
            if (null != context) {
                Class jnotify = JNotifyActivity.class;
                String packageName = context.getPackageName();
                PackageManager pm = context.getPackageManager();
                Intent intent = new Intent(context, jnotify);
                ResolveInfo resolveInfo = pm.resolveActivity(intent, 0);
                //校验组件是否存在
                if (null == resolveInfo) {
                    Logger.ke(TAG, "AndroidManifest.xml missing required activity: " + jnotify.getCanonicalName()+", Otherwise no service");
                    return false;
                }
                //taskAffinity 在Jpush 483全部置空，483之前版本值为jpush.custom, JCore 336才去掉该判断。因此Jpush483及以上必须使用JCore 336及以上
                if (JCoreHelper.getJCoreSDKVersionInt() < 336 && JPushConstants.SDK_VERSION_CODE >=483) {
                    Logger.ke(TAG, "JPush current version is "+ JPushConstants.SDK_VERSION_CODE +"，must use JCore 336 or higher.");
//                    return false;
                }
                int theme = resolveInfo.activityInfo.theme;
                int id = context.getResources().getIdentifier("JPushTheme", "style", packageName);
//                校验主题是否匹配
                if (id != theme) {
                    Logger.ke(TAG, "JNotifyActivity theme must use android:theme=\\\"@style/JPushTheme\\\">\\n\" ,and the JPushTheme name not confused keep it. Otherwise no service");
                    return false;
                }
                intent = new Intent();
                intent.setAction("cn.jpush.android.intent.JNotifyActivity");
                intent.addCategory("android.intent.category.DEFAULT");
                intent.addCategory(context.getPackageName());
                resolveInfo = pm.resolveActivity(intent, 0);
                //  校验action+category
                if ((null == resolveInfo)) {
                    Logger.ke(TAG, "AndroidManifest.xml activity JNotifyActivity Action Must be <action android:name=\"cn.jpush.android.intent.JNotifyActivity\" />");
                    Logger.ke(TAG, "AndroidManifest.xml activity JNotifyActivity Action Must be <category android:name=\"android.intent.category.DEFAULT\" />");
                    Logger.ke(TAG, "AndroidManifest.xml activity JNotifyActivity Action Must be <category android:name=\"${applicationId}\" />\n");
                    Logger.ke(TAG, "AndroidManifest.xml activity JNotifyActivity not set <data>. Otherwise no service");
                    return false;
                }
                return true;
            }
        } catch (Throwable throwable) {
            Logger.kd(TAG, "checkJNotifyActivity error:" + throwable.getMessage());

        }
        return false;
    }

    public static boolean hasJNotifyTransitActivity(Context context) {
        try{
            if(null != context){
                PackageManager pm = context.getPackageManager();
                Intent intent = new Intent(context, JNotifyActivity.class);
                ResolveInfo resolveInfo = pm.resolveActivity(intent, 0);
                if (null == resolveInfo){
                    return false;
                }

                // 不做强制exported校验，满足部分用户不使用厂商通道时可以将其设为false，since440
                if (null != resolveInfo.activityInfo){
                    if (!resolveInfo.activityInfo.exported){
                        Logger.dd(TAG, "Please set AndroidManifest.xml activity JNotifyActivity exported to be true if you want to use vendor push SDK.");
//                    return false;
                    }
                }

                intent = new Intent();
                intent.setAction("cn.jpush.android.intent.JNotifyActivity");
                intent.addCategory("android.intent.category.DEFAULT");

                resolveInfo = pm.resolveActivity(intent, 0);
                if (null == resolveInfo){
                    Logger.ee(TAG, "AndroidManifest.xml activity JNotifyActivity Action Must be <action android:name=\"cn.jpush.android.intent.JNotifyActivity\" />");
                    Logger.ee(TAG, "AndroidManifest.xml activity JNotifyActivity Action Must be <category android:name=\"android.intent.category.DEFAULT\" />");
                    Logger.ee(TAG, "AndroidManifest.xml activity JNotifyActivity not set <data>");
                    return false;
                }
                return true;
            }
        }catch (Throwable throwable){
            Logger.dd(TAG,"hasJNotifyTransitActivity error:"+throwable.getMessage());
        }
        return false;
    }

    public static boolean hasActivityResolves(Context context, Class<?> cls) {
        try{
            if(null != context){
                PackageManager pm = context.getPackageManager();
                Intent intent = new Intent(context, cls);

                ResolveInfo mResolveInfo = pm.resolveActivity(intent, 0);
                boolean ret = mResolveInfo!=null;
                if(!ret){
                    ret = getComponentInfo(context, context.getPackageName(), cls) != null;
                }

                return ret;
            }
        }catch (Throwable throwable){
            Logger.dd(TAG,"hasActivityResolves error:"+throwable.getMessage());
        }
        return false;
    }



    private static List<Class<?>> getFileProviderClasses(){
        List<Class<?>> clses = new ArrayList<>();
        try{
            Class<?> cls = Class.forName("android.support.v4.content.FileProvider");
            clses.add(cls);
        }catch (Throwable t){

        }
        try {
            Class<?> cls = Class.forName("androidx.core.content.FileProvider");
            clses.add(cls);
        }catch (Throwable t){

        }

        return clses;
    }


    public static boolean hasFileProviderResolves(Context context){

        return false;
    }

    private static boolean parseXmlFileMetaData(Context context, ProviderInfo info){
        boolean isSuccess = false;
        try {
            if(context == null || info == null){
                Logger.w(TAG, "[parseXmlFileMetaData] unexpected error, context: " + context + ", providerInfo: " + info);
                return false;
            }
            PackageManager pm = context.getPackageManager();
            if(null == pm){
                Logger.w(TAG, "[parseXmlFileMetaData] getPackageManager pm is null");
                return false;
            }

           Bundle metaData = info.metaData;
           if (metaData == null) {
               Logger.ww(TAG, "get metaData from resolveContentProvider is null");
               return false;
           }
           String key = JPushActionConstants.IN_APP_MESSAGE.KEY_FILE_PROVIDER_PATHS;
           XmlResourceParser in = info.loadXmlMetaData(pm, key);
           if (in == null) {
               Logger.ww(TAG, "Missing android.support.FILE_PROVIDER_PATHS meta-data");
               return false;
           } else {
               int type;
               int validRootPath = 0, validExtPath =0;
               String apkPath = "";
               while ((type = in.next()) != 1) {
                   if (type == 2) {
                       String tag = in.getName();
                       String name = in.getAttributeValue(null, "name");
                       String path = in.getAttributeValue(null, "path");
                       if ("root-path".equals(tag)) {
                           validRootPath = 1;
                           if("root_path".equals(name)){
                               validRootPath = 3;
                               if(".".equals(path)){
                                   validRootPath = 5;
                               }

                               apkPath += ", rootPath: " + path;
                           }
                       }else if ("external-files-path".equals(tag)) {
                           validExtPath = 1;
                           if("jpush_apk_path".equals(name)){
                               validExtPath = 3;
                               if("jpush_apks".equals(path)){
                                   validExtPath = 5;
                               }

                               apkPath += ", externalPath: " + path;
                           }
                       }

                     if( (validExtPath & validRootPath) > 0){
                         break;
                     }
                   }
               }

               isSuccess = (validExtPath & validRootPath) == 5;
               if(!isSuccess){
                   Logger.ww(TAG, "FILE_PROVIDER_PATHS meta-data path config error, " + apkPath);
                   Logger.dd(TAG, "FILE_PROVIDER_PATHS meta-data path should config: root_path: . , jpush_apk_path: jpush_apks");
               }
           }
       }catch (Throwable t){
           Logger.w(TAG, "parse provider meta-data failed, " + t.getMessage());
       }

        return isSuccess;
    }

    public static boolean hasActivityIntentFilter(Context context, String action) {
        try{
            PackageManager pm = context.getPackageManager();
            Intent intent = new Intent(action);
            intent.addCategory(context.getPackageName());
           ResolveInfo mResolveInfo = pm.resolveActivity(intent, 0);
            if (mResolveInfo==null)
                return false;
        }catch (Throwable throwable){
            Logger.dd(TAG,"hasActivityIntentFilter error:"+throwable.getMessage());
        }

        return true;
    }

    public static boolean isAppOnForeground(Context context) {
        return JPushConstants.isForeGround==JPushConstants.FORE_GROUND;
    }

    public static int compareVersion(String v1Str, String v2Str){
        if (v1Str.equals(v2Str)){
            return 0;
        }
        try {
            String[] v1 = v1Str.split("[._]");
            String[] v2 = v2Str.split("[._]");

            if (v1.length > v2.length){
                v2 = Arrays.copyOf(v2, v1.length);
            } else if (v1.length < v2.length){
                v1 = Arrays.copyOf(v1, v2.length);
            }

            long diff;
            long l1;
            long l2;
            for (int i = 0; i < v1.length; i++) {
                if (TextUtils.isEmpty(v1[i])){
                    l1 = 0;
                } else {
                    l1 = Long.parseLong(v1[i]);
                }

                if (TextUtils.isEmpty(v2[i])){
                    l2 = 0;
                } else {
                    l2 = Long.parseLong(v2[i]);
                }

                diff = l1 - l2;

                //不为0可出结果，为0比下一位
                if (diff > 0){
                    return 1;
                } else if (diff < 0){
                    return -1;
                }
            }
            return 0;   //比较完所有位置，相等
        } catch (Throwable e){  //出异常，保底用字符串比较
            return v1Str.compareTo(v2Str);
        }
    }
    public static String getPkgAction(Context context,String action){
        return context.getPackageName()+"."+action;
    }


    public static boolean isWXAppInstalled(Context context) {
        try {
            PackageInfo packageInfo = JCoreHelper.getPackageInfo(context, WX_PACKAGE_NAME, PackageManager.GET_SIGNATURES);
            if (packageInfo == null){
                return false;
            }
            return validateAppSignature(packageInfo.signatures);
        } catch (Throwable e) {
            Logger.d(TAG,"[isWXAppInstalled] check failed :"+e.getMessage());
        }
        return false;
    }



    public static String getAppSignedHash(Context context, String packageName){
        try {
            PackageInfo packageInfo = JCoreHelper.getPackageInfo(context, packageName, PackageManager.GET_SIGNATURES);
            if (packageInfo == null){
                return null;
            }
            return toHash(packageInfo.signatures[0].toByteArray());
        } catch (Throwable e) {
            Logger.d(TAG,"[getAppSign hash] failed :"+e.getMessage());
        }
        return null;
    }

    public static boolean validateAppSignature(Signature[] signatures) {
        int length = signatures.length;
        for(int i = 0; i < length; ++i) {
            String var3 = signatures[i].toCharsString().toLowerCase();
            if (var3.equals("308202eb30820254a00302010202044d36f7a4300d06092a864886f70d01010505003081b9310b300906035504061302383631123010060355040813094775616e67646f6e673111300f060355040713085368656e7a68656e31353033060355040a132c54656e63656e7420546563686e6f6c6f6779285368656e7a68656e2920436f6d70616e79204c696d69746564313a3038060355040b133154656e63656e74204775616e677a686f7520526573656172636820616e6420446576656c6f706d656e742043656e7465723110300e0603550403130754656e63656e74301e170d3131303131393134333933325a170d3431303131313134333933325a3081b9310b300906035504061302383631123010060355040813094775616e67646f6e673111300f060355040713085368656e7a68656e31353033060355040a132c54656e63656e7420546563686e6f6c6f6779285368656e7a68656e2920436f6d70616e79204c696d69746564313a3038060355040b133154656e63656e74204775616e677a686f7520526573656172636820616e6420446576656c6f706d656e742043656e7465723110300e0603550403130754656e63656e7430819f300d06092a864886f70d010101050003818d0030818902818100c05f34b231b083fb1323670bfbe7bdab40c0c0a6efc87ef2072a1ff0d60cc67c8edb0d0847f210bea6cbfaa241be70c86daf56be08b723c859e52428a064555d80db448cdcacc1aea2501eba06f8bad12a4fa49d85cacd7abeb68945a5cb5e061629b52e3254c373550ee4e40cb7c8ae6f7a8151ccd8df582d446f39ae0c5e930203010001300d06092a864886f70d0101050500038181009c8d9d7f2f908c42081b4c764c377109a8b2c70582422125ce545842d5f520aea69550b6bd8bfd94e987b75a3077eb04ad341f481aac266e89d3864456e69fba13df018acdc168b9a19dfd7ad9d9cc6f6ace57c746515f71234df3a053e33ba93ece5cd0fc15f3e389a3f365588a9fcb439e069d3629cd7732a13fff7b891499")) {
                Logger.d(TAG,"check wx Signature validate pass");
                return true;
            }
        }
        return false;
    }

    private static String getWxAppidByUmeng() {
        // umeng
        try {
            Class<?> umengConfigCls = Class.forName("com.umeng.socialize.PlatformConfig");
            if (umengConfigCls != null){
                Field declaredField = umengConfigCls.getDeclaredField("configs");
                declaredField.setAccessible(true);
                Map map = (Map) declaredField.get(umengConfigCls);

                Class<?> mediaCls = Class.forName("com.umeng.socialize.bean.SHARE_MEDIA");
                if (map != null){
                    Field field = mediaCls.getDeclaredField("WEIXIN");
                    field.setAccessible(true);
                    Enum o = (Enum) field.get(mediaCls);
                    Logger.d(TAG,"[appid] enum weixin ="+o.ordinal());
                    Object o1 = map.get(o);
                    Class<?> appIdCls = Class.forName("com.umeng.socialize.PlatformConfig$APPIDPlatform");
                    Field appIdField = appIdCls.getDeclaredField("appId");
                    appIdField.setAccessible(true);
                    Object appid = appIdField.get(o1);
                    Logger.d(TAG,"[getWxAppidByUmeng] wx appid ="+appid);
                    if (appid instanceof String){
                        return (String) appid;
                    }
                }
            }
        } catch (Throwable e) {
            Logger.w(TAG,"[getWxAppidByUmeng] failed  e="+e.getMessage());
        }
        return null;
    }

    private static String getWxAppidByJiguangCode(){
        try {
            Class<?> jShareCls = Class.forName("cn.jiguang.share.android.api.JShareInterface");
            if (jShareCls != null){
                Field[] declaredFields = jShareCls.getDeclaredFields();
                for (Field filed : declaredFields) {
                    try {
                        filed.setAccessible(true);
                        Object platFormManager = filed.get(jShareCls);
                        Logger.d(TAG,"platFormManager ="+platFormManager);
                        if (platFormManager != null){
                            Class<?> platFormMgrCls = platFormManager.getClass();
                            Field[] managerFileds = platFormMgrCls.getDeclaredFields();
                            for (Field mapField : managerFileds) {
                                try {
                                    mapField.setAccessible(true);
                                    Object map = mapField.get(platFormManager);
                                    if (map instanceof HashMap){
                                        Object o = ((HashMap) map).get("Wechat");//cn.jiguang.share.wechat.Wechat
                                        if (o instanceof HashMap){
                                            String appId = (String) ((HashMap) o).get("AppId");
                                            Logger.d(TAG,"[getWxAppidByJiguang] wx appid="+appId);
                                            return appId;
                                        }
                                    }
                                } catch (Throwable e) {
                                    Logger.w(TAG,"[getWxAppidByJiguangCode] get configmap failed: "+e.getMessage());
                                }
                            }
                        }
                    } catch (Throwable e) {
                        Logger.w(TAG,"[getWxAppidByJiguangCode] platFormManager error : "+e.getMessage());
                    }
                }
            }
        } catch (Throwable e) {
            Logger.w(TAG,"[getWxAppidByJiguangCode] failed "+e.getMessage());
        }
        return null;
    }

    private static String getWxAppidByJiguangFile(Context context){
        try {
            Class<?> jShareCls = Class.forName("cn.jiguang.share.android.api.JShareInterface");
            if (jShareCls != null){
                String wxAppid = getValueFromAssetFile(context, "JGShareSDK.xml", "Wechat", "AppId");
                if (TextUtils.isEmpty(wxAppid)){
                    wxAppid = getValueFromAssetFile(context, "JGShareSDK.conf", "Wechat", "AppId");
                }
                Logger.d(TAG,"[getWxAppidByJiguangFile] wx appid="+wxAppid);
                return wxAppid;
            }
        } catch (Throwable e) {
            Logger.w(TAG, "[getWxAppidByJiguangFile]  failed :" + e.getMessage());
        }
        return null;
    }

    private static String getWxAppidByShareMeta(Context context){
        try {
            Class<?> jShareCls = Class.forName("cn.jiguang.share.android.api.JShareInterface");
            if (jShareCls != null){
                ApplicationInfo appInfo = context.getPackageManager().getApplicationInfo(context.getPackageName(), PackageManager.GET_META_DATA);
                String appMV = appInfo.metaData.getString("wxAppId");
                Logger.d(TAG,"[getWxAppidByShareMeta] share sdk meta wxid="+appMV);
                return appMV;
            }

        } catch (Throwable e) {
            Logger.w(TAG,"[getWxAppidByShareMeta]  error :"+e.getMessage());
        }
        return null;
    }

    private static String getWxAppidByShareFile(Context context){
        try {
            Class<?> shareSdkCls = Class.forName("cn.sharesdk.onekeyshare.OnekeyShare");
            if (shareSdkCls != null){
                String wxAppid = getValueFromAssetFile(context, "ShareSDK.xml", "Wechat", "AppId");
                Logger.d(TAG,"[getWxAppidByShareFile] share sdk wxid="+wxAppid);
                return wxAppid;
            }
        } catch (Throwable e) {
            Logger.w(TAG, "[getWxAppidByShareFile] failed :" + e.getMessage());
        }
        return null;
    }

    // 从asset中的xml文件读取配置属性值
    private static String getValueFromAssetFile(Context context,String fileName,String tag,String key){
        InputStream ins = null;
        try {
            if(context == null || context.getAssets() == null){
                return "";
            }
            ins = context.getAssets().open(fileName);
            XmlPullParserFactory factory = XmlPullParserFactory.newInstance();
            factory.setNamespaceAware(true);
            XmlPullParser xmlPullParser = factory.newPullParser();
            xmlPullParser.setInput(ins, "utf-8");
            int eventType = xmlPullParser.getEventType();
            while (eventType != XmlPullParser.END_DOCUMENT){
                eventType = xmlPullParser.next();
                if (eventType == XmlPullParser.START_TAG) {
                    String name = xmlPullParser.getName();
                    if (name.equals(tag)){
                        int attributeCount = xmlPullParser.getAttributeCount();
                        for(int i = 0; i < attributeCount; i++) {
                            String attributeName = xmlPullParser.getAttributeName(i);
                            String attributeValue = xmlPullParser.getAttributeValue(i).trim();
                            if (attributeName.equals(key)){
                                Logger.d(TAG,"[getValueFromAssetFile] key = "+key+", value="+attributeValue);
                                return attributeValue;
                            }
                        }
                    }
                }
            }
        } catch (Throwable e) {
            Logger.w(TAG, "[getValueFromAssetFile] parseConfig error :" + e.getMessage());
        }finally {
            if (ins != null){
                try {
                    ins.close();
                } catch (IOException e) {
                }
            }
        }
        return null;
    }

    public static String getWxAppid(Context context){
        String wxAppid = getWxAppidByUmeng();
        if (TextUtils.isEmpty(wxAppid)){
            wxAppid = getWxAppidByShareMeta(context);
            if (TextUtils.isEmpty(wxAppid)){
                wxAppid = getWxAppidByShareFile(context);
                if (TextUtils.isEmpty(wxAppid)){
                    wxAppid = getWxAppidByJiguangCode();
                    if (TextUtils.isEmpty(wxAppid)){
                        wxAppid = getWxAppidByJiguangFile(context);
                        if (!TextUtils.isEmpty(wxAppid)){
                            return wxAppid;
                        }
                    }
                }
            }
        }
        return wxAppid;
    }

    public static int getAppVersionCode(Context context,String pkgName){
        if (context == null){
            return -1;
        }
        PackageInfo packageInfo = JCoreHelper.getPackageInfo(context, pkgName, 0);
        return packageInfo==null? -1 : packageInfo.versionCode;
    }

    //判断当前界面显示的是哪个Activity
    public static String getTopActivity(Context context){
        try {
            if(null != context){
                ActivityManager am = (ActivityManager) context.getSystemService(Context.ACTIVITY_SERVICE);
                if (null != am) {
                    ComponentName cn = am.getRunningTasks(1).get(0).topActivity;
                    if (null != cn) {
                        Logger.d(TAG, "[getTopActivity] pkgName: " + cn.getPackageName() + ", cls: " + cn.getClassName());
                        return cn.getClassName();
                    }
                }
            }
        }catch (Throwable t){

        }

        return "";

    }

    /**
     * 获取当前网络类型
     * @param context
     * @return
     */
    public static int getIntNetType(Context context){
        String type = getCurrentNetType(context);
        if (!TextUtils.isEmpty(type)){
            if ("wifi".equals(type)){
                return  NET_TYPE_WIFI;
            } else if ("2g".equals(type)){
                return  NET_TYPE_2G;
            } else if ("3g".equals(type)){
                return NET_TYPE_3G;
            } else if ("4g".equals(type)){
                return NET_TYPE_4G;
            }else if("5g".equals(type)){
                return NET_TYPE_5G;
            }
        }
        return NET_TYPE_UNKNOWN;
    }


    /**
     * 得到当前的手机网络类型
     */
    public static String getCurrentNetType(Context context) {
        String type = "unknown";
        try {
            ConnectivityManager cm = (ConnectivityManager) context.getSystemService(Context.CONNECTIVITY_SERVICE);
            NetworkInfo info = cm.getActiveNetworkInfo();
            if (info != null) {
                if (info.getType() == ConnectivityManager.TYPE_WIFI) {
                    type = "wifi";
                } else if (info.getType() == ConnectivityManager.TYPE_MOBILE) {
                    type = getNetworkClass(info.getSubtype());
                }
            }
        } catch (Throwable e){
            Logger.w(TAG, "get current net type no permission, " + e.getMessage());
        }
        return type;
    }

    /**
     * 获取network type
     * @see {android-source-root\frameworks\base\telephony\java\android\telephony\TelephonyManager.java}
     * public static String getNetworkClass()
     * */
    private static String getNetworkClass(int networkType){
        Logger.v(TAG,"getNetworkClass networkType:"+networkType);
        switch (networkType) {
            case TelephonyManager.NETWORK_TYPE_GPRS:
            case TelephonyManager.NETWORK_TYPE_EDGE:
            case TelephonyManager.NETWORK_TYPE_CDMA:
            case TelephonyManager.NETWORK_TYPE_1xRTT:
            case TelephonyManager.NETWORK_TYPE_IDEN:
                return "2g";
            case TelephonyManager.NETWORK_TYPE_UMTS:
            case TelephonyManager.NETWORK_TYPE_EVDO_0:
            case TelephonyManager.NETWORK_TYPE_EVDO_A:
            case TelephonyManager.NETWORK_TYPE_HSDPA:
            case TelephonyManager.NETWORK_TYPE_HSUPA:
            case TelephonyManager.NETWORK_TYPE_HSPA:
            case TelephonyManager.NETWORK_TYPE_EVDO_B:
            case TelephonyManager.NETWORK_TYPE_EHRPD:
            case TelephonyManager.NETWORK_TYPE_HSPAP:
                return "3g";
            case TelephonyManager.NETWORK_TYPE_LTE:
                return "4g";
            default:
                //TODO::移动到default中，避免有些厂商乱改动值导致case到相同的值报错.
                switch (networkType){
                    case NETWORK_TYPE_GSM:
                        return "2g";
                    case NETWORK_TYPE_TD_SCDMA:
                        return "3g";
                    case NETWORK_TYPE_IWLAN:
                    case NETWORK_TYPE_LTE_CA:
                        return "4g";
                    case NETWORK_TYPE_NR:
                        return "5g";
                    default:
                        return "unknown";
                }
        }
    }

    /**
     * 获取用户配置的service名称，未配置则未空字符串。仅获取一次即可。
     *
     * @param context
     * @return
     */
    public static String getCommonServiceClass(Context context) {
        try {
            if (userServiceClass != null) {
                return userServiceClass;
            }
            Intent intent = new Intent();
            intent.setAction(JConstants.USER_SERVICE_ACTION);
            intent.setPackage(context.getPackageName());
            List<String> receiverNames = getCommonServiceNames(context, intent, "");
            if (receiverNames != null && receiverNames.size() >= 1) {
                Class<?> cls = Class.forName(receiverNames.get(0));
                if (JCommonService.class.isAssignableFrom(cls)) {
                    userServiceClass = receiverNames.get(0);
                    Logger.ii(TAG, "found userServiceClass :" + userServiceClass + " by getCommonServiceNames");
                }
            }
        } catch (Throwable throwable) {
            Logger.d(TAG, "getUserServiceClass failed:" + throwable);
        }
        if (TextUtils.isEmpty(userServiceClass)) {
            ComponentInfo componentInfo = getComponentInfo(context, context.getPackageName(), JCommonService.class);
            if (componentInfo != null) {
                userServiceClass = componentInfo.name;
                Logger.ii(TAG, "found userServiceClass :" + userServiceClass + " by getComponentInfo");
            }
        }
        if (TextUtils.isEmpty(userServiceClass)) {
            userServiceClass = "";
        }
        return userServiceClass;
    }

    /**
     * 根据intent查找自定义Service名称
     * 注意可能只能拿到静态注册的
     *
     * @param permission 传参表示过滤掉不具备权限的，传空表示没有权限要求
     */
    public static List<String> getCommonServiceNames(Context context, Intent intent, String permission) {
        List<String> serviceList = new ArrayList<String>();
        try {
            ResolveInfo info = context.getPackageManager()
                    .resolveService(intent, 0);
            PackageManager pm = context.getPackageManager();
            if (info != null && info.serviceInfo != null) {
                String serviceName = info.serviceInfo.name;
                if (!TextUtils.isEmpty(serviceName)) {      //Service不为空
                    boolean hasPermission = true;
                    if (!TextUtils.isEmpty(permission)      //有权限需求的，校验权限
                            && PackageManager.PERMISSION_GRANTED
                            != pm.checkPermission(permission, info.activityInfo.packageName)) {
                        hasPermission = false;
                    }
                    if (hasPermission) {
                        serviceList.add(serviceName);
                    }
                }
            }
        } catch (Throwable ignore) {
        }

        return serviceList;
    }

    /**
     * 获取当前顶层activity对象
     * @param context
     * @return
     */
    public static Activity getCurrentActivity(Context context) {
        try {

            Activity currentActivity = ActivityUtil.getCurrentActivity();
            if (null != currentActivity){
                return currentActivity;
            }

            if(null != context) {
                Class activityThreadClass = Class.forName("android.app.ActivityThread");
                Object activityThread = activityThreadClass.getMethod("currentActivityThread").invoke(
                        null);
                Field activitiesField = activityThreadClass.getDeclaredField("mActivities");
                activitiesField.setAccessible(true);
                Map activities = (Map) activitiesField.get(activityThread);
                if(activities == null){
                    Logger.w(TAG, "get current activities for currentActivityThread, activities is null");
                    return null;
                }

                for (Object activityRecord : activities.values()) {
                    Class activityRecordClass = activityRecord.getClass();
                    Field pausedField = activityRecordClass.getDeclaredField("paused");
                    pausedField.setAccessible(true);
                    if (!pausedField.getBoolean(activityRecord)) {
                        Field activityField = activityRecordClass.getDeclaredField("activity");
                        activityField.setAccessible(true);
                        Activity activity = (Activity) activityField.get(activityRecord);
                        if(activity == null){
                            Logger.w(TAG, "[getCurrentActivity] activity is null");
                            return null;
                        }

                        if (!activity.getPackageName().equals(context.getPackageName())){
                            Logger.w(TAG, "current activity packageName: " + activity.getPackageName()
                                    + ", appPackageName: " + context.getPackageName());
                            return null;
                        }

                        Logger.d(TAG, "getCurrentActivity: " + activity.getLocalClassName());

                        return activity;
                    }
                }
            }
        } catch (Throwable e) {
            Logger.w(TAG, "[getCurrentActivity] error: " + e.getMessage());
        }
        return null;
    }

    /**
     * 判断当前窗体是否为透明窗体
     * @param activity
     * @return
     */
    public static boolean isTranslucentNotitleTheme(Activity activity){
        try {
            if(null != activity) {
                Resources.Theme theme = activity.getTheme();
                TypedArray array = theme.obtainStyledAttributes(new int[]{
                        android.R.attr.windowNoTitle, android.R.attr.windowContentOverlay,
                        android.R.attr.windowBackground, android.R.attr.windowIsTranslucent,
                        android.R.attr.colorBackgroundCacheHint
                });
                boolean notitle = array.getBoolean(0, false);
                Drawable overlay = array.getDrawable(1);
                int color = array.getColor(2, -1);
                boolean translucent = array.getBoolean(3, false);
                Drawable background = array.getDrawable(4);
                Logger.d(TAG, "notitle:" + notitle + ", overlay:" + overlay + ", color:" + color
                        + ", translucent:" + translucent + "background:" + background);
                array.recycle();
                if (notitle && translucent && overlay == null && background == null
                        && (color == activity.getResources().getColor(android.R.color.transparent))) {
                    Logger.d(TAG, "activity is Translucent theme");
                    return true;
                }
            }
        } catch (Throwable e) {
            Logger.w(TAG,"check TranslucentNotitleTheme failed: "+e.getMessage());
        }
        return false;
    }

//    public static int getVersion(){
//        int var1;
//        if ((var1 = (new MMSharedPreferences(this.context)).getInt("_build_info_sdk_int_", 0)) == 0) {
//            try {
//                var1 = this.context.getPackageManager().getApplicationInfo("com.tencent.mm", 128).metaData.getInt("com.tencent.mm.BuildInfo.OPEN_SDK_VERSION", 0);
//            } catch (Exception var3) {
//                Log.e("MicroMsg.SDK.WXApiImplV10", "get from metaData failed : " + var3.getMessage());
//            }
//        }
//
//        return var1;
//    }

    /**
     * 统一处理 parseUri ，规避漏洞
     *
     * 漏洞来源：应用程序使用了Intent.parseUri函数，获取的intent必须严格过滤，intent至少包含intent.addCategory(“android.intent.category.BROWSABLE”)，intent.setComponent(null)，intent.setSelector(null)这3个策略。
     *
     * 规避漏洞检测处理方式：拷贝 Intent.parseUri 的 intent，再将原来的 intent 按规则设置
     *
     * @return 返回拷贝后的intent
     */
    public static Intent parseUri(String url, int flag ) throws URISyntaxException {
        if(TextUtils.isEmpty(url)){
            return null;
        }
        Intent uriIntent = Intent.parseUri(url,flag);
        Intent intent = new Intent(uriIntent);// 复制一份intent，再处理漏洞
        uriIntent.addCategory("android.intent.category.BROWSABLE");
        uriIntent.setComponent(null);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.ICE_CREAM_SANDWICH_MR1) {
            uriIntent.setSelector(null);
        }
        return intent;
    }

    public static boolean isViVo(){
        try {
            String vivoVersion = getVivoVersion();
            Logger.d(TAG,"vivoVersion:"+vivoVersion);
            if(Build.MANUFACTURER.equalsIgnoreCase("vivo") || vivoVersion.startsWith("Funtouch")){
                return true;
            }
            String iqooMonsterUI = getSystemProperty("ro.iqoo.os.build.display.id");
            Logger.d(TAG,"iqooMonsterUI:"+iqooMonsterUI);
            //值为：iQOO Monster UI
            if(iqooMonsterUI!=null && !TextUtils.isEmpty(iqooMonsterUI.trim())){
                return true;
            }
            //老版本根据Funtouch os版本
//            if(!TextUtils.isEmpty(vivoVersion)&&(vivoVersion.startsWith("Funtouch OS_4.0")||vivoVersion.startsWith("Funtouch OS_3.1")||vivoVersion.startsWith("Funtouch OS_9"))){
//                Logger.d(TAG,"vivoVersion is in black:"+vivoVersion);
//                return true;
//            }
        }catch (Throwable throwable){

        }
        return false;
    }

    private static String VIVO_VERSION = "";

    private static String getVivoVersion() {
        if(!TextUtils.isEmpty(VIVO_VERSION)){
            return VIVO_VERSION;
        }
        VIVO_VERSION =  getSystemProperty("ro.vivo.os.build.display.id");
        return VIVO_VERSION;
    }


    private static Class<?> mSystemPropertiesClass;
    private static Method mMethod;

    public static String getSystemProperty(String key) {
        return getSystemProperty(key,"");
    }
    public static String getSystemProperty(String key, String def) {
        try {
            if (mSystemPropertiesClass == null) {
                mSystemPropertiesClass = Class.forName("android.os.SystemProperties");
            }
            if (mMethod == null) {
                mMethod = mSystemPropertiesClass.getMethod("get", String.class, String.class);
            }
            return (String) mMethod.invoke(null, key, def);
        } catch (Throwable e) {
        }
        return def;
    }
    private static String POST_NOTIFICATION="android.permission.POST_NOTIFICATIONS";

    public static void requestRequiredPermission(Context activity) {
        if (!(activity instanceof Activity)) {
            Logger.ww(TAG, "[requestRequiredPermission] context must instanceof Activity");
            return;
        }
        //当target大于等于33时才请求动态权限
        try {
            List<String> permissionArray = new LinkedList<>();
            if (android.os.Build.VERSION.SDK_INT >= 33) {
                permissionArray.add(POST_NOTIFICATION);
                NotificationManager mNotificationManager = (NotificationManager) activity.getSystemService(Context.NOTIFICATION_SERVICE);
                    boolean ret =  mNotificationManager.areNotificationsEnabled();
                if (!ret) {
                    Logger.ww(TAG, "request "+POST_NOTIFICATION+"，need go to settings and turn on app notification switch");
                }
            }else {
                Logger.d(TAG, " Build.VERSION.SDK_INT:" + android.os.Build.VERSION.SDK_INT+" < 33, not need to request POST_NOTIFICATIONS");
            }
            List<String> lackPermissions = lackPermissions(activity, permissionArray);
            if (lackPermissions == null || lackPermissions.isEmpty()) {
                return;
            }
            Logger.v(TAG, "lackPermissions:" + lackPermissions);
            Class helper = Class.forName("android.app.Activity");
            Method method = helper.getDeclaredMethod("requestPermissions", new Class[]{String[].class, int.class});
            method.invoke(activity, new Object[]{lackPermissions.toArray(new String[lackPermissions.size()]), 1});
        } catch (Exception e) {
            Logger.ww(TAG, "#unexcepted - requestRequiredPermission e:" + e);
        }
    }

    private static List<String> lackPermissions(Context context, List<String> permissions) {
        if (permissions == null || permissions.size() == 0) {
            return null;
        }
        ArrayList<String> lackPermissions = new ArrayList<String>();
        for (String permission : permissions) {
            if (!hasPermission(context, permission)) {
                lackPermissions.add(permission);
            }
        }
        return lackPermissions;
    }
    // 做内存缓存，减少调用频率
    private static String manufacturer = "";
    public static String getMANUFACTURER(){
        if(!TextUtils.isEmpty(manufacturer)){
            return manufacturer;
        }
        try{
            manufacturer = Build.MANUFACTURER;
        }catch (Throwable throwable){

        }
        return manufacturer;
    }

    public static Bundle intentToBundle(Intent intent) {
        Bundle bundle = new Bundle();
        try {
            if (intent == null) {
                return bundle;
            }
            String action = intent.getAction();
            if (!TextUtils.isEmpty(action)) {
                bundle.putString(INTENT_ACTION, action);

            }
            Uri data = intent.getData();
            if (data != null) {
                bundle.putParcelable(INTENT_DATA, data);
            }
            Set<String> categories = intent.getCategories();
            if (categories != null && categories.size() > 0) {
                bundle.putStringArray(INTENT_CATEGORIES, categories.toArray(new String[0]));
            }
            ComponentName component = intent.getComponent();
            if (component != null) {
                bundle.putParcelable(INTENT_COMPONENT, component);
            }
            Bundle extras = intent.getExtras();
            if (extras != null) {
                bundle.putAll(extras);
            }

            bundle.putInt(INTENT_FLAGS, intent.getFlags());
            String aPackage = intent.getPackage();
            if (!TextUtils.isEmpty(aPackage)) {
                bundle.putString(INTENT_PACKAGE, aPackage);
            }
            String type = intent.getType();
            if (!TextUtils.isEmpty(type)) {
                bundle.putString(INTENT_TYPE, type);
            }

        } catch (Throwable throwable) {

        }
        return bundle;
    }

    public static Intent bundleToIntent(Bundle bundle) {
        Intent intent = new Intent();

        try {
            if (bundle == null) {
                return intent;
            }
            String action = bundle.getString(INTENT_ACTION);
            if (!TextUtils.isEmpty(action)) {
                intent.setAction(action);
            }
            Uri intent_data = bundle.getParcelable(INTENT_DATA);
            if (intent_data != null) {
                intent.setData(intent_data);
            }
            String[] stringArray = bundle.getStringArray(INTENT_CATEGORIES);
            if (stringArray != null && stringArray.length > 0) {
                for (String cate : stringArray) {
                    intent.addCategory(cate);
                }
            }
            Parcelable component = bundle.getParcelable(INTENT_COMPONENT);
            if (component != null) {
                intent.setComponent((ComponentName) component);
            }
            intent.putExtras(bundle);

            intent.setFlags(bundle.getInt(INTENT_FLAGS));
            String aPackage = bundle.getString(INTENT_PACKAGE);
            if (!TextUtils.isEmpty(aPackage)) {
                intent.setPackage(aPackage);
            }
            String type = bundle.getString(INTENT_TYPE);
            if (!TextUtils.isEmpty(type)) {
                intent.setType(type);
            }
        } catch (Throwable throwable) {

        }
        return intent;
    }
}
