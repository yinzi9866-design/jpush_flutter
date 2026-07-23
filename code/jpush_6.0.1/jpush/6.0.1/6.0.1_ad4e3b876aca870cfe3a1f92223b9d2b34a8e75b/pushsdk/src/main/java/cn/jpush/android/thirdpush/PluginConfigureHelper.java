package cn.jpush.android.thirdpush;

import android.content.Context;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Base64;

import org.json.JSONObject;

import java.util.LinkedList;


import cn.jiguang.internal.JConstants;
import cn.jpush.android.cache.PushConfig;
import cn.jpush.android.helper.JCoreHelper;
import cn.jpush.android.helper.Logger;
import cn.jpush.android.local.JPushConstants;
import cn.jpush.android.net.HttpRequest;
import cn.jpush.android.net.HttpResponse;
import cn.jpush.android.net.HttpUtils;
import cn.jpush.android.util.AndroidUtil;
import cn.jpush.android.util.Guard;
import cn.jpush.android.util.JRunnable;
import cn.jpush.android.util.Secure;
import cn.jpush.android.util.Utils;

public class PluginConfigureHelper {


    // 秘钥：I7MUZXCPZWRFZAJS
    private static final String aesKEY = new String(new byte[]{73,55,77,85,90,88,67,80,90,87,82,70,90,65,74,83});
    // 偏移量：CBDHJXMDDVXH8THW
    private static final String aesIV = new String(new byte[]{67,66,68,72,74,88,77,68,68,86,88,72,56,84,72,87});

    //https://ce3e75d5.jpush.cn/wi/cnl
    private static final String HTTP_CONFIG_URL = Guard.string(new byte[]{96, 98, 101, 64, 83, 35, 39, 57, 114, 85, 19, 124, 63, 35, 117, 5, 14, 115, 120, 99, 98, 88, 14, 122, 102, 57, 102, 89, 15, 122, 102, 122});
    //https://ce3e75d5-ipv6.jpush.cn/wi/cnl
    private static final String HTTP_CONFIG_URL_V6 = Guard.string(new byte[]{113, 124, 98, 97, 67, 26, 54, 39, 117, 116, 3, 69, 46, 61, 114, 36, 29, 73, 105, 126, 32, 63, 90, 80, 108, 123, 126, 63, 83, 78, 54, 127, 127, 62, 83, 78, 117});

    private static final int REQUEST_TIME_OUT = 10*1000;
    private static final int CONFIG_REQ_TIME_INTERVAL = 24*60*60*1000;//一天请求一次

    private static final String KEY_TEST_PCONFIG_URL = "test_key_config_url";

    private static LinkedList<String> mUrls = new LinkedList<>();

    static {
        mUrls.clear();
        mUrls.add(HTTP_CONFIG_URL);
        mUrls.add(HTTP_CONFIG_URL_V6);
    }

    public static void requestSDKConfig(Context context, String devKey, PluginConfigListener listener){
        JCoreHelper.normalExecutor(context, null, new JPConfigRunnable(context, devKey, listener));
    }

    private static class JPConfigRunnable extends JRunnable {

        private static final String TAG = "JPConfig";
        private Context context;
        private String developerKey;
        private PluginConfigListener pluginListener;


        public JPConfigRunnable(Context ctx, String devKey, PluginConfigListener listener){
            this.context = ctx;
            this.mName = TAG;
            this.pluginListener = listener;
            this.developerKey = devKey;
        }

        @Override
        public void JRun(){

            try {
                if(System.currentTimeMillis()-PushConfig.getPConfigLastTime(context) < CONFIG_REQ_TIME_INTERVAL){
                    Logger.d(TAG, "it not sdk config request business time");
                    return;
                }

                int platRomType = ThirdPushManager.getInstance().getPlatformByManufacturer(context);

                JSONObject requestDATA = new JSONObject();
                requestDATA.put("dev_key", developerKey);
                requestDATA.put("p_name", context.getPackageName());
                requestDATA.put("rom_type", platRomType);

                String pwd = AndroidUtil.toHash(requestDATA.toString()).toUpperCase();
                String authToken = AndroidUtil.toHash(developerKey + pwd).toUpperCase();
                if (TextUtils.isEmpty(authToken)){
                    Logger.w(TAG, "authToken is null");
                    return ;
                }
                String authorization = developerKey + ":" + authToken;
                authorization = Base64.encodeToString(authorization.getBytes(), Base64.URL_SAFE | Base64.NO_WRAP);
                if (TextUtils.isEmpty(authorization)){
                    Logger.w(TAG, "authorization is null");
                    return ;
                }

                String request = requestDATA.toString();
                request = Secure.aesEncrypt(request.getBytes(), aesKEY, aesIV);

//                Logger.d(TAG, "request data p2 - " + request + ", auth: " + authorization);

                checkUseTestUrl();
                Utils.checkNeedIPV6Priority(context, mUrls);
                for (String url : mUrls) {
                    HttpRequest httpRequest = new HttpRequest(url);
                    httpRequest.setType("init_config");
                    httpRequest.setRequestProperty("Content-Type", "application/json");
                    httpRequest.setRequestProperty("Accept", "application/json");
                    httpRequest.setRequestProperty("X-Http-Platform", "android");

                    httpRequest.setRequestProperty("Authorization", "Basic " + authorization);
                    httpRequest.setRequestProperty("Charset", JPushConstants.ENCODING_UTF_8);

                    httpRequest.setBody(request);

                    Logger.d(TAG, "url: " + url + ", request param: " + requestDATA.toString());

                    HttpResponse httpResponse = HttpUtils.httpPost(context, httpRequest);
                    int responseCode = httpResponse.getResponseCode();
                    Logger.d(TAG, "responseCode:" + responseCode);
                    if (200 != responseCode) {
                        continue;
                    }

                    String responseBody = httpResponse.getResponseBody();

                    Logger.d(TAG, "responseBody:" + responseBody);
                    if (!TextUtils.isEmpty(responseBody)) {
                        try {
                            responseBody = new String(Secure.aesDecrypt(responseBody, aesKEY, aesIV));
                        }catch (Throwable throwable){
                            responseBody = "";
                            Logger.w(TAG, "decode response failed, " + throwable.getMessage());
                        }
                        if (null != pluginListener && !TextUtils.isEmpty(responseBody)) {
                            Logger.d(TAG, "request response - p2:" + responseBody);
                            JSONObject resultJSON = new JSONObject(responseBody);
                            if(resultJSON.optInt("code") == 2000) {
                                //更新下次请求时间
                                PushConfig.setPConfigLastTime(context, System.currentTimeMillis());
                                pluginListener.onSuccess(context, resultJSON.optJSONObject("data").toString());
                                return;
                            }
                        }
                    }
                }

                if(null!=pluginListener){
                    pluginListener.onFailed();
                }
            }catch (Throwable t){
                Logger.w(TAG, "request JP config failed, " + t.getMessage());
            }
        }

        private void checkUseTestUrl(){
            Bundle configBundle = JPushConstants.getBundle();
            if(JConstants.isTestEnv() && null!=configBundle){
                String testUrls = configBundle.getString(KEY_TEST_PCONFIG_URL);
                if(!TextUtils.isEmpty(testUrls) && Utils.getUrls(testUrls)!=null){
                    mUrls.clear();
                    mUrls.addAll(Utils.getUrls(testUrls));
                    Logger.d(TAG, "test env and use the test urls " + mUrls);
                }
            }
        }
    }
}
