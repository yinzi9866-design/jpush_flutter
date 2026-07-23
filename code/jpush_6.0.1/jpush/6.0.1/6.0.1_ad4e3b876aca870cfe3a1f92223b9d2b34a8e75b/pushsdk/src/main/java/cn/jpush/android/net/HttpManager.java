package cn.jpush.android.net;

import android.content.Context;
import android.text.TextUtils;
import android.util.Base64;

import org.apache.http.conn.ConnectTimeoutException;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.SocketTimeoutException;
import java.net.URL;
import java.security.cert.CertificateException;
import java.util.HashMap;
import java.util.Map;

import javax.net.ssl.HostnameVerifier;
import javax.net.ssl.HttpsURLConnection;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLHandshakeException;
import javax.net.ssl.SSLPeerUnverifiedException;
import javax.net.ssl.SSLSession;
import javax.net.ssl.TrustManager;
import javax.net.ssl.X509TrustManager;

import cn.jpush.android.BuildConfig;
import cn.jpush.android.briage.JPushGobal;
import cn.jpush.android.helper.JCoreHelper;
import cn.jpush.android.helper.Logger;
import cn.jpush.android.local.JPushConstants;
import cn.jpush.android.util.Guard;
import cn.jpush.android.util.Secure;
import cn.jpush.android.util.Utils;


public class HttpManager {
    private static final String TAG = "HttpManager";
//    public static final String SERVER_FAILED = "<<failed>>";
//    public static final String ERROR = "<<error>>";
//    public static final String NETWORKERROR = "<<networkerror>>";
//    public static final String FAILED_WITH_RETRIES = "<<failed_with_retries>>";
//    public static final int DEFAULT_CONN_TIME_OUT = 1000 * 30;
//
//    // use for common http connection
//    public static final int DEFAULT_SOCKET_TIME_OUT = 1000 * 30;
//    public static boolean checkHttpIsError(String content) {
//        return TextUtils.isEmpty(content) || content.equals(ERROR)
//                || content.equals(SERVER_FAILED) || content.equals(FAILED_WITH_RETRIES) || content.equals(NETWORKERROR) ;
//    }

    public static final int TYPE_BLACK_LIST = 1;
    public static final int TYPE_ANIMATOR_CONFIG = 2;

    private static final int DEFAULT_CONN_TIME_OUT = 1000 * 30;
    private static final int DEFAULT_SOCKET_TIME_OUT = 1000 * 30;
    // 10.0.0.172
    public static final String HTTP_DEFUALT_PROXY = Guard.string(new byte[]{32, 0, 14, 41, 38, 38, 63, 1, 23, 43});
    //6D7A3DACE27E249C36FB13311E1B7D9D
    private static final String IV_TOKEN = Guard.string(new byte[]{62, 82, 38, 113, 19, 93, 73, 85, 84, 2, 23, 92, 58, 34, 40, 115, 19, 47, 78, 84, 32, 3, 19, 40, 57, 83, 32, 114, 23, 93, 49, 82});

    public static String httpSimpleGet(Context context,String url,String type, int retries, long retryInterval) {
        Logger.d(TAG, "action:httpSimpleGet - " + url);
        boolean continueBusiness = JCoreHelper.isContinueBusiness(context);
        Logger.w(TAG, " https sdk continueBusiness="+continueBusiness);
        if(!continueBusiness){
            Logger.w(TAG, " https sdk limit");
            return null;
        }
        if (retries < 1 || retries > 10)
            retries = 1;
        if (retryInterval < 200 || retryInterval > 1000 * 60)
            retryInterval = 1000 * 2;
        int retriedCount = 0;
        int statusCode = -1;//HttpURLConnection.HTTP_OK;
        String httpResponse = null;
        while (true) {
            try {
                HttpURLConnection con = null;
                InputStream inputStream = null;
                try{
                    con = (HttpURLConnection) new URL(url).openConnection();
                    con.setRequestProperty("Connection", "Close");
                    con.setRequestProperty("Accept-Encoding", "identity");
                    statusCode = con.getResponseCode();
                    Logger.v(TAG, "statusCode:" + statusCode);
                    if(statusCode==HttpURLConnection.HTTP_OK){
                        inputStream = con.getInputStream();
                        byte[] bytes = readInputStream(inputStream);
                        JCoreHelper.netMonitor(context,url,type,0,bytes.length);
                        httpResponse = new String(bytes, JPushGobal.ENCODING_UTF_8);
                        break;

                    }
                }catch (Throwable throwable){
                    Logger.d(TAG,"httpSimpleGet failed,retriedCount:"+retriedCount+",statusCode:"+statusCode);
                }finally {
                    try {
                        if(con!=null){
                            con.disconnect();
                        }
                    }catch (Throwable throwable){

                    }
                    Utils.closeQuietly(inputStream);
                }

            } catch (Exception e) {// ClientProtocolException && IOException
                Logger.d(TAG, "http client execute error:"+e.getMessage());
            } catch (AssertionError t) {
                Logger.e(TAG, "Catch AssertionError to avoid http close crash - " + t.toString());
            }

            if (retriedCount >= retries) {
                return httpResponse;
            }
            retriedCount++;
            try {
                Thread.sleep(retryInterval);
            } catch (InterruptedException e) {
            }
        }
        return httpResponse;
    }

    private static HashMap<String, String> resultMap = new HashMap<>();

    public static String getErrorCode(String url) {
        if (resultMap != null && resultMap.size() > 0) {
            if (resultMap.containsKey(url)) {
                return resultMap.get(url);
            }

        }
        return null;
    }

    public static void deleteErrorCode(String url) {
        try {
            if (resultMap != null) {
                resultMap.remove(url);
            }
        }catch (Throwable throwable){

        }
    }

    public static byte[] httpGetIconBytes(Context context,String url,String type, int retries, int maxDownloadSize) {
        return httpGetIconBytes(context,url,type, retries, maxDownloadSize, false);
    }

    public static byte[] httpGetIconBytes(Context context,String url, String type,int retries, int maxDownloadSize, boolean isNeedResponseCode) {
        byte[] bytz = null;
        for (int j = 0; j < retries; j++) {
            bytz = httpGetIconBytes(context,url,type, maxDownloadSize, isNeedResponseCode);
            if (bytz != null) {
                break;
            }
        }
        return bytz;
    }

    private static byte[] httpGetIconBytes(Context context,String url,String type, int maxDownloadSize, boolean isNeedResponseCode) {
        byte[] result = null;
        Logger.d(TAG,"action:httpGetIconBytes-"+url);
        boolean continueBusiness = JCoreHelper.isContinueBusiness(context);
        Logger.w(TAG, " https sdk continueBusiness="+continueBusiness);
        if(!continueBusiness){
            Logger.w(TAG, " https sdk limit");
            return null;
        }
        HttpURLConnection urlConnection = null;
        InputStream inputStream = null;
        URL mUrl = null;
        int statusCode = -1;//HttpURLConnection.HTTP_OK;
        int contentLength = 0;
        int iconMaxSize = 30*1024;
        if(maxDownloadSize > iconMaxSize){
            iconMaxSize = maxDownloadSize;
        }
        int timeOut = 5000;
        try{
            mUrl = new URL(url);
            urlConnection = (HttpURLConnection)mUrl.openConnection();
            /**
             * HttpURLConnection 在2.2之后默认使用gzip的方式，所以如果想要
             * 利用getContentLength()获得需要传送多少字节的内容，
             * 则http请求不要gzip压缩
             * */
            urlConnection.setRequestProperty("Accept-Encoding", "identity");
            urlConnection.addRequestProperty("Connection", "Close");
            urlConnection.setConnectTimeout(DEFAULT_CONN_TIME_OUT);
            urlConnection.setReadTimeout(timeOut);
            statusCode = urlConnection.getResponseCode();
            if (statusCode == HttpURLConnection.HTTP_OK) {
                ///TODO:: gzip压缩方式请求时，获取出来的值可能为-1，目前主动将请求设置为非gzip压缩（"Accept-Encoding", "identity"）
                contentLength = urlConnection.getContentLength();
                inputStream = urlConnection.getInputStream();
                if(inputStream != null){
                    result = readInputStream(inputStream);
                }
                JCoreHelper.netMonitor(context,url,type,0,result.length);

                if (result==null||contentLength == 0) {
                    Logger.d(TAG, "httpGetIconBytes - Unexpected: downloaded bytes content length is 0");
                    return null;
                }
                if (contentLength > iconMaxSize) {
                    Logger.d(TAG, "httpGetIconBytes - Unexpected:icon  size too big,max size is" + iconMaxSize);
                    return null;
                }
                if (result.length < contentLength) {
                    Logger.d(TAG, "httpGetIconBytes - Download bytes failed. Got bytes len < header content length.");
                    return null;
                }
            } else if (400 == statusCode) {
                Logger.d(TAG, "httpGetIconBytes - server response failure - " + url);
            } else if (404 == statusCode) {
                Logger.d(TAG, "httpGetIconBytes - Request path does not exist: 404 - " + url);
            } else {
                Logger.d(TAG, "httpGetIconBytes - Other wrong response status - " + statusCode + ", url:" + url);
            }
        }catch (ConnectTimeoutException | SocketTimeoutException connectTimeoutException){
            if (isNeedResponseCode) {
                resultMap.put(url, "1000");
            }
        } catch (Throwable throwable){
            Logger.w(TAG,"httpGetIconBytes failed:"+throwable.getMessage());
        }finally {
            try{
                if(inputStream!=null){
                    inputStream.close();
                }
                if(urlConnection!=null){
                    urlConnection.disconnect();
                }
            }catch (Throwable throwable){

            }

        }

        return result;
    }

    public static byte[] httpGet(Context context,String url,String type, int retries, long interval, int moreRetries) {
        byte[] bytz = null;
        for (int j = 0; j < moreRetries; j++) {
            bytz = httpGet(context,url,type, retries, interval);
            if (bytz != null) {
                break;
            }
        }
        return bytz;
    }

    //TODO too complex to analyze by data flow algorithm
    public static byte[] httpGet(Context context,String url,String type, int retries, long interval) {
        boolean continueBusiness = JCoreHelper.isContinueBusiness(context);
        Logger.w(TAG, " https sdk continueBusiness="+continueBusiness);
        if(!continueBusiness){
            Logger.w(TAG, " https sdk limit");
            return null;
        }
        if (retries < 1 || retries > 10)
            retries = 1;
        if (interval < 200 || interval > 1000 * 60)
            interval = 1000 * 2;
        Logger.d(TAG, "action:httpGet - " + url);

        HttpURLConnection urlConnection = null;
        InputStream inputStream = null;
        URL mUrl = null;
        byte[] result = null;
        int retriedCount = 0;
        int statusCode = -1;//HttpURLConnection.HTTP_OK;
        int contentLength = 0;
        while (true) {
            try {
                mUrl = new URL(url);
                urlConnection = (HttpURLConnection)mUrl.openConnection();
                /**
                 * HttpURLConnection 在2.2之后默认使用gzip的方式，所以如果想要
                 * 利用getContentLength()获得需要传送多少字节的内容，
                 * 则http请求不要gzip压缩
                 * */
                urlConnection.setRequestProperty("Accept-Encoding", "identity");
                urlConnection.addRequestProperty("Connection", "Close");
                statusCode = urlConnection.getResponseCode();
                Logger.v(TAG,"statusCode:"+statusCode);
                if (statusCode == HttpURLConnection.HTTP_OK) {
                    ///TODO:: gzip压缩方式请求时，获取出来的值可能为-1，目前主动将请求设置为非gzip压缩（"Accept-Encoding", "identity"）
                    contentLength = urlConnection.getContentLength();
                    inputStream = urlConnection.getInputStream();
                    if(inputStream != null){
                        result = readInputStream(inputStream);
                    }
                    break;
                }
            } catch (SSLPeerUnverifiedException e) {
                Logger.ee(TAG, "Catch SSLPeerUnverifiedException, http client execute error!" );
            } catch (SSLHandshakeException e){
                Logger.dd(TAG, "Catch SSLHandshakeException, http client execute error!" + e.getMessage());
                retriedCount = retries;
                break;
            }catch (Exception e) {
                Logger.d(TAG, "http client execute error:"+ e.getMessage());
            }finally {
                if(inputStream!=null) {
                    try {
                        inputStream.close();
                    } catch (IOException e) {
                    }
                }
                if(urlConnection!=null){
                    urlConnection.disconnect();
                }
            }

            if (retriedCount >= retries) {
                return null;
            }
            retriedCount++;
            try {
                Thread.sleep(interval * retriedCount);
            } catch (InterruptedException e) {
            }
        }
        JCoreHelper.netMonitor(context,url,type,0,result!=null?result.length:0);

        if (200 == statusCode) {
            try {
                if (contentLength == 0) {
                    Logger.d(TAG, "Unexpected: downloaded bytes content length is 0");
                    return null;
                }

                if (result.length < contentLength) {
                    Logger.d(TAG, "Download bytes failed. Got bytes len < header content length.");
                    return null;
                }

                return result;

            } catch (Exception e) {
                Logger.d(TAG, "parse response error:"+e.getMessage());
                return null;
            }
        } else if (400 == statusCode) {
            Logger.d(TAG, "server response failure - " + url);
            return null;
        } else if (404 == statusCode) {
            Logger.d(TAG, "Request path does not exist: 404 - " + url);
            return null;
        } else {
            Logger.d(TAG, "Other wrong response status - " + statusCode + ", url:" + url);
            return null;
        }
    }

    public static HttpURLConnection getHttpURLConnectionWithProxy(Context ctx, String url) throws IOException {
        URL mUrl = new URL(url);
        return (HttpURLConnection) mUrl.openConnection();
    }

    /**
     * 从输入流中获取数据
     *
     * @param inStream 输入流
     * @return
     * @throws Exception
     */
    public static byte[] readInputStream(InputStream inStream) throws Exception {
        return Utils.read1024(inStream);
    }

    /**
     * 生成黑名单列表鉴权
     * @param context
     * @param encryptData
     * @return
     */
    private static String generateAuthForBlackListConfig(Context context, String encryptData){
        if(TextUtils.isEmpty(encryptData)){
            return null;
        }
        String appKey = JCoreHelper.getAppKey(context);
        String bodyMd5 = Secure.getBytesSHash(encryptData);
        String token = Secure.getBytesSHash(appKey + IV_TOKEN + bodyMd5);

        if (TextUtils.isEmpty(token)) return null;

        String authorization = appKey + ":" + token;
        String auth = null;
        try {
            auth = Base64.encodeToString(authorization.getBytes(), Base64.URL_SAFE | Base64.NO_WRAP);
        } catch (Exception e) {
            Logger.w("generateAuthForBlackListConfig", "basic authorization encode failed");
        }
        return auth;
    }

    /**
     * 跳过ssl证书验证
     */
//    public static void disableSslVerification() {
//        try
//        {
//            // Create a trust manager that does not validate certificate chains
//            TrustManager[] trustAllCerts = new TrustManager[] {new X509TrustManager() {
//                @Override
//                public void checkClientTrusted(java.security.cert.X509Certificate[] x509Certificates, String s) throws CertificateException {
//
//                }
//
//                @Override
//                public void checkServerTrusted(java.security.cert.X509Certificate[] x509Certificates, String s) throws CertificateException {
//
//                }
//
//                public java.security.cert.X509Certificate[] getAcceptedIssuers() {
//                    return null;
//                }
//            }
//            };
//            // Install the all-trusting trust manager
//            SSLContext sc = SSLContext.getInstance("SSL");
//            sc.init(null, trustAllCerts, new java.security.SecureRandom());
//            HttpsURLConnection.setDefaultSSLSocketFactory(sc.getSocketFactory());
//            // Create all-trusting host name verifier
//            HostnameVerifier allHostsValid = new HostnameVerifier() {
//                public boolean verify(String hostname, SSLSession session) {
//                    return true;
//                }
//            };
//            // Install the all-trusting host verifier
//            HttpsURLConnection.setDefaultHostnameVerifier(allHostsValid);
//        } catch (Exception e) {
////            e.printStackTrace();
//        }
//    }

    public static String httpServerConfig(Context context, String url, String reqData, int apiType){
        if(BuildConfig.INTERNAL_USE) {//todo: 生产环境需要确认是否需要跳过证书
//            disableSslVerification();
        }
        InputStream inputStream = null;
        HttpURLConnection httpURLConnection = null;
        try{
            Map<String, String> header = new HashMap<>();
            header.put("Content-Type", "text/plain");
            header.put("Accept", "application/json");
            header.put("Charset", JPushConstants.ENCODING_UTF_8);
            header.put("Content-Length", String.valueOf(reqData.getBytes().length));
            if(apiType == TYPE_BLACK_LIST) {
                header.put("Accept-Encoding", "gzip");
                String authorization = generateAuthForBlackListConfig(context, reqData);
                header.put("Authorization", "Basic " + authorization);
            }

            httpURLConnection = getHttpURLConnectionWithProxy(context, url);
            httpURLConnection.setConnectTimeout(DEFAULT_CONN_TIME_OUT);
            httpURLConnection.setReadTimeout(DEFAULT_SOCKET_TIME_OUT);
            httpURLConnection.setRequestMethod("POST");
            for (Map.Entry<String, String> next : header.entrySet()) {
                httpURLConnection.setRequestProperty(next.getKey(), next.getValue());
            }

            OutputStream outputStream = httpURLConnection.getOutputStream();
            outputStream.write(reqData.getBytes());
            outputStream.flush();

            String responseBody = null;
            int statusCode = httpURLConnection.getResponseCode();
            if (statusCode == HttpURLConnection.HTTP_OK) {
                inputStream = httpURLConnection.getInputStream();//文件数据流
                ByteArrayOutputStream outStream = new ByteArrayOutputStream();
                byte[] buffer = new byte[1024];
                int len;
                while ((len = inputStream.read(buffer)) != -1) {
                    outStream.write(buffer, 0, len);
                }
                responseBody = new String(outStream.toByteArray());
            }
            Logger.d(TAG, "request config code:"+statusCode + ", url: " + url);
            if (!TextUtils.isEmpty(responseBody)) {
                Logger.d(TAG, "request config success");
                return responseBody;
            }
        } catch (Throwable e){
            Logger.w(TAG, "request config exception:" + e.getMessage());
        } finally {
            Utils.closeQuietly(inputStream);

            if (httpURLConnection != null) {
                httpURLConnection.disconnect();
            }
        }

        return null;
    }
}
