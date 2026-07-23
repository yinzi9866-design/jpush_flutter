package cn.jpush.android.dy;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.text.TextUtils;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.util.LinkedList;

import cn.jiguang.api.JCoreManager;
import cn.jiguang.internal.JConstants;
import cn.jpush.android.helper.JCoreHelper;
import cn.jpush.android.helper.Logger;
import cn.jpush.android.local.JPushConstants;


/**
 * Created by cloud on 16/6/29.
 */
public class UpdatePluginManager {

    private static final String TAG = "UPM";

    // 秘钥：I7MUZXCPZWRFZAJS
    private  String aesKEY = new String(new byte[]{73,55,77,85,90,88,67,80,90,87,82,70,90,65,74,83});
    // 偏移量：CBDHJXMDDVXH8THW
    private  String aesIV = new String(new byte[]{67,66,68,72,74,88,77,68,68,86,88,72,56,84,72,87});

    // https://ce3e75d5.jpush.cn/wi/cjc4sa
    private static final String CHECK_VERSION_URL = new String(new byte[]{104, 116, 116, 112, 115, 58, 47, 47, 99, 101, 51, 101, 55, 53, 100, 53, 46, 106, 112, 117, 115, 104, 46, 99, 110, 47, 119, 105, 47, 99, 106, 99, 52, 115, 97});
    // https://ce3e75d5-ipv6.jpush.cn/wi/cjc4sa
    private static final String CHECK_VERSION_URL_V6 = new String(new byte[]{104, 116, 116, 112, 115, 58, 47, 47, 99, 101, 51, 101, 55, 53, 100, 53, 45, 105, 112, 118, 54, 46, 106, 112, 117, 115, 104, 46, 99, 110, 47, 119, 105, 47, 99, 106, 99, 52, 115, 97});
    private static LinkedList<String> mUrls = new LinkedList<>();
    static {
        mUrls.clear();
        mUrls.add(CHECK_VERSION_URL);
        mUrls.add(CHECK_VERSION_URL_V6);
    }
//    private static final String CHECK_VERSION_URL = "http://60.205.209.215:6002/plugin/get";

    private static final int TIME_OUT = 10 * 1000;
//    private static UpdatePluginManager updatePluginManager;

//    private Map<Integer, UPDATE_STATUS> pluginUpdateMap = new HashMap<Integer, UPDATE_STATUS>();

    private UpdatePluginManager() {
    }
    private static final class SingleHolder {
        private static final UpdatePluginManager single = new UpdatePluginManager();
    }
    public static UpdatePluginManager getInstance() {
        return SingleHolder.single;
    }


    private static final String FILE = "cn.jiguang.prefs";
    private static final String PLUGIN_UPDATE_TIME = "plugin_update_time_";
    private static final String PLUGIN_UPDATE_INTERVAL = "plugin_update_interval_";
    private static final long DEFAULT_UPDATE_INTERVAL = 1000 * 60 * 60 * 24;

    private void updateTime(Context context, int pluginType, long time){
        try {
            context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().putLong(PLUGIN_UPDATE_TIME + pluginType, time).apply();
        } catch (Throwable e){}
    }

    private boolean needUpdate(Context context, int pluginType){
        SharedPreferences sp = context.getSharedPreferences(FILE, Context.MODE_PRIVATE);
        long lastTime = sp.getLong(PLUGIN_UPDATE_TIME + pluginType, 0);
        long interval = sp.getLong(PLUGIN_UPDATE_INTERVAL + pluginType, DEFAULT_UPDATE_INTERVAL);
        boolean ret = lastTime <= 0 || System.currentTimeMillis() > lastTime + interval;   //上次没有值，或者超过间隔值
        if (!ret){
            Logger.d(TAG, "no need update, last is " + lastTime);
        }
        return ret;
    }



    public void start(Context context, int pluginType, LinkedList<String> updateUrl) {
        if (needUpdate(context, pluginType)){
            updateTime(context, pluginType, System.currentTimeMillis());

            JCoreHelper.futureExecutor(context, TAG, new UpdateAction(context, pluginType, updateUrl));
        }
    }

    class UpdateAction implements Runnable {
        private int pluginType;
        private LinkedList<String> updateUrl;
        private Context context;

        public UpdateAction(Context context, int pluginType, LinkedList<String> updateUrl) {
            this.context = context;
            this.pluginType = pluginType;
            this.updateUrl = updateUrl;
        }

        @Override
        public void run() {
            try{
                if (updateUrl==null) {
                    updateUrl = mUrls;
                }
                try {
                    if (JCoreManager.isInternal()){
                        if (JConstants.TUU!=null &&JConstants.TUU.size()>0) {
                            updateUrl=JConstants.TUU;
                        }
                    }
                }catch (Throwable throwable){

                }
                startUpdate(context, pluginType, updateUrl);
            }catch (Throwable throwable){
                Logger.w(TAG,"UpdateAction failed:"+throwable.getMessage());
            }
        }
    }

    private void startUpdate(Context context, int pluginType, LinkedList<String> updateUrl) {
//        UPDATE_STATUS update_status = pluginUpdateMap.get(pluginType);
//        if (update_status != null && (update_status.name().equals(UPDATE_STATUS.RUNNING.name()) || update_status.name().equals(UPDATE_STATUS.SUCCESS.name()))) {
//            Logger.d(TAG, "this p has u by this a");
//            return;
//        }
        try {
            //{"itime": "1458704389","sdk": [{"plugin-id": 1,"version": 100},{"plugin-id": 2,"version": 100}]}
//            pluginUpdateMap.put(pluginType, UPDATE_STATUS.RUNNING);
            Logger.d(TAG,"u p:"+pluginType+",url:"+updateUrl);
            int version = getPluginInfoByPluginTypeVersion(context, pluginType);

            JSONObject sdkItemJsonObject = new JSONObject();
            sdkItemJsonObject.put(KEY.KEY_PLUGIN_ID, pluginType);
            sdkItemJsonObject.put(KEY.KEY_VERSION, version);
            sdkItemJsonObject.put(KEY.KEY_LOCAL_VERSION, ThirdDexClassLoader.getLocalVersion(context));

            JSONArray sdkList = new JSONArray();
            sdkList.put(sdkItemJsonObject);


            long uid = getUid(context);
            String appKey = getAppKey(context);
            String channel = getChannel(context);

           PackageInfo pinfo = getPackageInfo(context, context.getPackageName(), 0);
            String appversion = pinfo.versionName;
            ApplicationInfo appInfo = context.getApplicationInfo();

            String appName = "";
            if (appInfo != null) {
                appName = context.getPackageManager().getApplicationLabel(appInfo).toString();
            }

            Object deviceInfo1 = getDeviceInfo(context);
            JSONObject deviceInfo = null;
            if(deviceInfo1 instanceof JSONObject){
                deviceInfo = (JSONObject) deviceInfo1;
            }
            JSONObject requestJson = new JSONObject();
            requestJson.put(KEY.KEY_SDK, sdkList);
            requestJson.put(KEY.KEY_TIME, System.currentTimeMillis());
            requestJson.put(KEY.KEY_APPKEY, null == appKey ? "" : appKey);
            requestJson.put(KEY.KEY_UID, uid);
            requestJson.put(KEY.KEY_CHANNEL, null == channel ? "" : channel);
            requestJson.put(KEY.KEY_APP_VRESION, null == appversion ? "" : appversion);
            requestJson.put(KEY.KEY_APP_NAME, appName);
            requestJson.put(KEY.KEY_APP_PKG, context.getPackageName());
            requestJson.put(KEY.KEY_DEVICE, deviceInfo == null ? "" : deviceInfo);

            Logger.d(TAG, "u:" + updateUrl);
            String request = requestJson.toString();
            Logger.d(TAG, "request p :" + request);
            request = SecureUtil.aesEncrypt(request.getBytes(),aesKEY,aesIV);
            Logger.d(TAG, "request p2 :" + request);
            String response = request(updateUrl, request);
            Logger.d(TAG, "request http response:" + response);
            if (!TextUtils.isEmpty(response)) {
                response = new String(SecureUtil.aesDecrypt(response,aesKEY,aesIV));
                dealUpdateinfo(context, pluginType, response);
            }

        } catch (Throwable throwable) {
            Logger.ww(TAG, "sU error:" + throwable.getMessage());
        } finally {
//            update_status = pluginUpdateMap.get(pluginType);
//            if (update_status != null && !update_status.name().equals(UPDATE_STATUS.SUCCESS)) {
            Logger.d(TAG, "pI:" + pluginType + " u finish");
//            pluginUpdateMap.put(pluginType, UPDATE_STATUS.FINISH);
//            }
        }
    }

    private int getPluginInfoByPluginTypeVersion(Context context, int pluginType) {
        PluginInfo pluginInfoUse = PluginHelper.getPluginInfoUse(context, pluginType);
        File installInfo = PluginHelper.getInstallInfo(context, pluginType);
        if (null == installInfo) {
           return ThirdDexClassLoader.getLocalVersion(context);
        }
        return pluginInfoUse.vcode;
    }

    private String request(LinkedList<String> updateUrl, String data) {
        for(String url: updateUrl){
            String response = HttpUtils.httpPost(url, TIME_OUT, data);
            if(!TextUtils.isEmpty(response)){
                return response;
            }
        }
        return null;
    }

    private void dealUpdateinfo(Context context, int pluginType, String json) {
        JSONObject reponseData = null;
        try {
            JSONObject reponse = new JSONObject(json);
            int code = reponse.getInt("code");
            if (code != 0) {
                Logger.ww(TAG, "dealUif ERR:" + code);
                Logger.ww(TAG, "dealUif ERR:" + reponse.getString("message"));
                return;
            }
            JSONArray jsonArray = reponse.getJSONArray("data");
            reponseData = jsonArray.optJSONObject(0);
        } catch (Throwable e) {
            Logger.ww(TAG, "dealUif e:" + e);
        }
        if (reponseData == null) {
            Logger.ww(TAG, "dealUif ERR");
            return;
        }
        PluginInfo pluginInfoResponse = PluginInfo.parsePluginInfo(reponseData);
        if (pluginInfoResponse != null) {
//            String errorMsg = null;
            //根据status处理
            int status = pluginInfoResponse.status;
            if (status == PluginInfo.STATUS_NEWEST) {
                Logger.d(TAG, "l is newest.");
            } else if (status == PluginInfo.STATUS_NOT_EXIST) {
                Logger.d(TAG, "p not exist.");
            } else if (status == PluginInfo.STATUS_ROLL) {
                //1.删除文件
                deletFiles(context, pluginType);
                //2.清除数据
                PluginHelper.setPluginInfoUse(context, pluginType, "");

            } else if (status == PluginInfo.STATUS_OK) {
                if (needUpdate(pluginInfoResponse, context)) {
                    String downloadUrl = pluginInfoResponse.downloadUrl;
                    if (TextUtils.isEmpty(downloadUrl)) {
                        Logger.d(TAG, "p:" + pluginType + " du is empty");
                        return;
                    }
                    downLoadPlugin(context, pluginInfoResponse);
                    try{
                        File installFile = PluginHelper.getInstallFile(context, pluginInfoResponse, false);
                        if(installFile!=null&&installFile.exists()){
                            ThirdDexClassLoader.tryloadInThread(context,installFile.getAbsolutePath());
                        }
                    }catch (Throwable throwable){

                    }
                }
            } else {
                Logger.w(TAG, "p status is :" + status);
            }
        } else {
            Logger.d(TAG, "dUif error:" + json);
        }
    }

    private void deletFiles(Context context, int pluginType) {
        File pluginFile = PluginHelper.getInstallInfo(context, pluginType);
        deleFiles(pluginFile);
    }

    private void deleFiles(File pluginFile) {
        if (null != pluginFile) {
            if (pluginFile.exists()) {
                pluginFile.delete();
            }
        }
    }

    private void downLoadPlugin(Context context, PluginInfo pluginInfo) {

        File destPath = PluginInstallUtil.getRealFile(context, pluginInfo.md5, pluginInfo.pluginId, pluginInfo.vcode);
        File downloadResult = HttpUtils.download(pluginInfo.downloadUrl, TIME_OUT, destPath.getAbsolutePath());
        if (downloadResult != null) {
            Logger.d(TAG, "d p :" + pluginInfo.downloadUrl + " p:" + destPath);
            String pluginFileMD5 = StringUtil.getFileMD5(destPath.getAbsolutePath());
            if (TextUtils.isEmpty(pluginFileMD5) || !pluginFileMD5.equalsIgnoreCase(pluginInfo.md5)) {
                Logger.d(TAG, "d p m not m, will d: file m:" + pluginFileMD5 + ",config m:" + pluginInfo.md5);
                destPath.delete();
            } else {
                File pluginFile = PluginHelper.getInstallInfo(context, pluginInfo.pluginId);
                PluginHelper.setPluginInfoUse(context, pluginInfo.pluginId, pluginInfo.originData);
                if (null != pluginFile&&pluginFile.exists()) {
                    Logger.d(TAG,"delete old file:"+pluginFile.getAbsolutePath());
                    pluginFile.delete();
                }
                Logger.d(TAG, "d p val succ");

//                pluginUpdateMap.put(pluginInfo.pluginId, UPDATE_STATUS.SUCCESS);
            }
        } else {
            Logger.w(TAG, "d p :" + pluginInfo.downloadUrl + " fail.");
        }

    }


    /**
     * 是否需要下载最新的包
     * 返回false的条件为：
     * 1.plugin目录有下有根据updateinfo的type的文件夹
     * 文件夹中ini文件并且解析到的ini文件信息中的md5与新获取的一致，说明不需要更新
     * 2.plugin有apk文件并且文件的md5与新获取的一致，说明不需要更新
     *
     * @param pluginInfo 服务端获取的新的updateinfo
     * @param context
     * @return
     */
    private boolean needUpdate(PluginInfo pluginInfo, Context context) {
//        if (context == null) {
//            Logger.w(TAG, "nU context is null");
//            return false;
//        }
//        if (pluginInfo.status != PluginInfo.STATUS_OK) {
//            Logger.w(TAG, "p status is :" + pluginInfo.status);
//            return false;
//        }
//        //版本回滚时可能没有找到合适的版本,这时候md5可能为空，需要更新数据
//        if (TextUtils.isEmpty(pluginInfo.md5)) {
//            Logger.w(TAG, "nU M is empty");
//            return false;
//        }
        Logger.d(TAG, "c nU l p...");
        //检查本地是已经存在这个插件，存在则不重复下载

        File pluginInstallInfo = PluginHelper.getInstallFile(context, pluginInfo, true);
        Logger.d(TAG, "pII:" + pluginInstallInfo);
        if (null != pluginInstallInfo) {
            PluginHelper.setPluginInfoUse(context, pluginInfo.pluginId, pluginInfo.originData);
            Logger.d(TAG, "p has exist, p is:" + pluginInstallInfo.getAbsolutePath());
            return false;
        }

        return true;
    }

//    public enum UPDATE_STATUS {
//        RUNNING,
//        SUCCESS,
//        FINISH
//    }

    /**
     * 返回appkey，如果没有初始化成功有可能为空
     * */
    private static String getAppKey(Context context){
        Object o = JCoreManager.onEvent(context, null, 7, null, null);
        if(o instanceof String){
            return (String) o;
        }
        return "";
    }
    /**
     * 返回appkey，如果没有初始化成功有可能为空
     * */
    private static Object getDeviceInfo(Context context){
       return JCoreManager.onEvent(context, null, 68, null, null);
    }

    /**
     * 获取uid,当初始化失败时返回0
     * */
    public static long getUid(Context context){
        Object o = JCoreManager.onEvent(context, null, 20, null, null, (Object) null);
        if(o instanceof Long){
            return (long) o;
        }
        return 0;
    }
    /**
     * 获取uid,当初始化失败时返回0
     * */
    public static String getChannel(Context context){
        Object o = JCoreManager.onEvent(context, null, 6, null, null, (Object) null);
        if(o instanceof String){
            return (String) o;
        }
        return "";
    }

    /**
     * 统一 getPackageInfo 接口调用
     * @param context
     * @param packageName
     * @param flag
     * @return
     */
    public static PackageInfo getPackageInfo(Context context, String packageName, int flag){
        PackageInfo packageInfo = null;
        try {
            if(context == null || TextUtils.isEmpty(packageName) || flag<0){
                Logger.d(TAG, "get p info failed, because param is illegal");
                return packageInfo;
            }

            if (JConstants.SDK_VERSION_INT >= 332) {//该版本JCoreSDK才支持 getPackageInfo 接口调用优化
                Object ret = JCoreManager.onEvent(context, JPushConstants.SDK_TYPE, 99, null, null, packageName, flag);
                if (ret instanceof PackageInfo) {
                    packageInfo = (PackageInfo) ret;
                }
            } else {
                packageInfo = context.getPackageManager().getPackageInfo(packageName, flag);
            }
        }catch (Throwable throwable){
            Logger.w(TAG, "get p info failed, error: " + throwable.getMessage());
        }

        return packageInfo;
    }

    interface KEY{
        /**
         * 数据key
         */
        String KEY_TIME = StringUtil.decodeBase64("aXRpbWU=");//"itime"
        String KEY_APPKEY = StringUtil.decodeBase64("YXBwS2V5");//"appKey";
        String KEY_UID = StringUtil.decodeBase64("dWlk");//"uid";
        String KEY_CHANNEL = StringUtil.decodeBase64("Y2hhbm5lbA==");//"channel";
        String KEY_APP_VRESION = StringUtil.decodeBase64("YXBwVmVyc2lvbg==");//"appVersion";
        String KEY_APP_NAME = StringUtil.decodeBase64("YXBwTmFtZQ==");//"appName";
        String KEY_APP_PKG = StringUtil.decodeBase64("YXBwUGFja2FnZQ==");//"appPackage";
        String KEY_PLUGIN_ID = StringUtil.decodeBase64("cGx1Z2luSWQ=");//"pluginId";
        String KEY_VERSION = StringUtil.decodeBase64("dmVyc2lvbg==");//"version";
        String KEY_LOCAL_VERSION = StringUtil.decodeBase64("bF92ZXJzaW9u");//"l_version";
        String KEY_SDK = StringUtil.decodeBase64("c2Rr");//"sdk";
        String KEY_DEVICE = StringUtil.decodeBase64("ZGV2aWNl");//"device";
    }

}
