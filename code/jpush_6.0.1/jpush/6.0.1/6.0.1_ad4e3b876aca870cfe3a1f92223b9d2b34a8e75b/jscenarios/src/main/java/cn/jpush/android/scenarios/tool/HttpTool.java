package cn.jpush.android.scenarios.tool;

import android.content.Context;
import android.text.TextUtils;
import android.util.Base64;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.UnsupportedEncodingException;
import java.net.HttpURLConnection;
import java.net.MalformedURLException;
import java.net.SocketTimeoutException;
import java.net.URL;
import java.net.UnknownHostException;
import java.security.SecureRandom;
import java.util.Map;

import javax.net.ssl.HttpsURLConnection;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLHandshakeException;
import javax.net.ssl.TrustManager;

import cn.jpush.android.helper.Logger;
import cn.jpush.android.net.DefaultHostVerifier;
import cn.jpush.android.net.HttpRequest;
import cn.jpush.android.net.HttpResponse;
import cn.jpush.android.net.HttpUtils;
import cn.jpush.android.util.Guard;
import cn.jpush.android.util.Utils;

public class HttpTool {

    private static final String TAG = "HttpTool";
    public static final String xiMaYaLaShan_vi = Guard.string(new byte[]{33, 0, 16, 41, 56, 38, 33, 0, 16, 41, 56, 38, 33, 0, 16, 41});//"0000000000000000"

    public static final int DEFAULT_CONN_TIME_OUT = 1000 * 30;

    // use for common http connection
    public static final int DEFAULT_SOCKET_TIME_OUT = 1000 * 30;

    public static final String TYPE_IV_SIS = GuardTool.string(new byte[]{33, 1, 16, 43, 56, 37, 33, 4, 16, 44, 56, 32, 33, 7, 16, 33});//0102030405060708

    public static final int TYPE_REPORT = 1;
    public static final int TYPE_REPORT_SIS = 2;
    public static final int TYPE_SDK_BANNED_CONFIG = 3;
    public static final int TYPE_APP_LIST_PROBE_CONFIG = 4;//应用列表探针配置
    private static final String FILL_TYPE_OAEP = "1";

    public static Response postXiMaLaYaReport(String url, String upload, Context context, boolean deflate, int retryCount, int apiType) {

        try {
            Logger.d(TAG, "url :" + url);
            Logger.d(TAG, "upload :" + upload);
            byte[] content;
            try {
                content = upload.getBytes("UTF-8");
            } catch (UnsupportedEncodingException e) {
                return new Response(Response.FAILED, "Exception - " + e.getMessage());
            }

            HttpRequest httpRequest = new HttpRequest(url);

            configRequestXiMaLaYaReport(httpRequest, context, content, apiType);

            while (retryCount > 0) {
                retryCount--;
                HttpResponse httpResponse = httpPost(context, httpRequest);
                int statusCode = httpResponse.getResponseCode();
                Logger.dd(TAG, "status code:" + statusCode + " retry left:" + retryCount + " getResponseBody:"+ httpResponse.getResponseBody());

                switch (statusCode) {
                    case 3005://重试
                        break;
                    case 200:
                        return new Response(Response.OK, httpResponse.getResponseBody());
                    case 401:   //授权问题，需要清理历史
                        return new Response(Response.AUTH_ERROR, httpResponse.getResponseBody());
                    case 404:   //请求有问题，包裹新数据一样会遇到，所以放弃上传
                    case 410:
                    case 429:
                        return new Response(Response.ERROR, httpResponse.getResponseBody());
                    case 503:   //超时，或者其他错误，可以继续后面的数据
                        return new Response(Response.FAILED, httpResponse.getResponseBody());
                    case 3006:
                        return new Response(3006, httpResponse.getResponseBody());
                    default:
                        if (statusCode >= 500) {   //服务器错误，放弃后面的上传
                            return new Response(Response.ERROR, httpResponse.getResponseBody());
                        } else {            //其他错误，可以继续后面的数据
                            return new Response(Response.FAILED, httpResponse.getResponseBody());
                        }
                }
            }
        } catch (AssertionError t) {
            return new Response(Response.FAILED, "Catch AssertionError to avoid http close crash - " + t.getMessage());
        } catch (Exception e) {
            return new Response(Response.FAILED, "Exception - " + e.getMessage());
        } catch (Throwable e) {
            return new Response(Response.FAILED, "Exception - " + e.getMessage());
        }
        return new Response(Response.FAILED, "Failed - retry enough");
    }

    public static Response post(String url, String upload, Context context, boolean deflate, int retryCount, int apiType) {

        try {
            byte[] content;
            try {
                content = upload.getBytes("UTF-8");
            } catch (UnsupportedEncodingException e) {
                return new Response(Response.FAILED, "Exception - " + e.getMessage());
            }

            if (deflate) {
                try {
                    content = UtilsTool.gzip(content);
                } catch (IOException e) {
                    return new Response(Response.FAILED, "zip err:" + e.getMessage());
                }
            }

            HttpRequest httpRequest = new HttpRequest(url);

            configRequest(httpRequest, context, content, apiType);

            while (retryCount > 0) {
                retryCount--;
                HttpResponse httpResponse = httpPost(context, httpRequest);
                int statusCode = httpResponse.getResponseCode();
                Logger.dd(TAG, "status code:" + statusCode + " retry left:" + retryCount);

                switch (statusCode) {
                    case 3005://重试
                        break;
                    case 200:
                        return new Response(Response.OK, httpResponse.getResponseBody());
                    case 401:   //授权问题，需要清理历史
                        return new Response(Response.AUTH_ERROR, httpResponse.getResponseBody());
                    case 404:   //请求有问题，包裹新数据一样会遇到，所以放弃上传
                    case 410:
                    case 429:
                        return new Response(Response.ERROR, httpResponse.getResponseBody());
                    case 503:   //超时，或者其他错误，可以继续后面的数据
                        return new Response(Response.FAILED, httpResponse.getResponseBody());
                    case 3006:
                        return new Response(3006, httpResponse.getResponseBody());
                    default:
                        if (statusCode >= 500) {   //服务器错误，放弃后面的上传
                            return new Response(Response.ERROR, httpResponse.getResponseBody());
                        } else {            //其他错误，可以继续后面的数据
                            return new Response(Response.FAILED, httpResponse.getResponseBody());
                        }
                }
            }
        } catch (AssertionError t) {
            return new Response(Response.FAILED, "Catch AssertionError to avoid http close crash - " + t.getMessage());
        } catch (Exception e) {
            return new Response(Response.FAILED, "Exception - " + e.getMessage());
        } catch (Throwable e) {
            return new Response(Response.FAILED, "Exception - " + e.getMessage());
        }
        return new Response(Response.FAILED, "Failed - retry enough");
    }


    /**
     * 配置Request属性和头部
     */
    private static void configRequest(HttpRequest httpRequest, Context context, byte[] compressDatas, int apiType) throws Exception {
        httpRequest.setConnectTimeout(DEFAULT_CONN_TIME_OUT);
        httpRequest.setReadTimeout(DEFAULT_SOCKET_TIME_OUT);
        httpRequest.setDoOutPut(true);
        httpRequest.setDoInPut(true);
        httpRequest.setUseCaches(false);

        //获取密码
        String key = SecureTool.generateAESKey(SecureTool.generateSeed());
        //加密body数据
        String iv = TYPE_IV_SIS;
//        if (apiType == TYPE_REPORT_SIS || apiType == TYPE_SDK_BANNED_CONFIG){
//            iv = TYPE_IV_SIS;
//        } else {
//            iv = TYPE_IV_REPORT;
//        }
        byte[] body = SecureTool.aes(compressDatas, key, iv, true);

        httpRequest.setBody(body);
        httpRequest.setRequestProperty("Content-Length", String.valueOf(body.length));
        httpRequest.setNeedRetryIfHttpsFailed(true);
//        if(sslTrustManager==null){
//            String cerTificate = "";
//            try{
//                cerTificate = CERTIFICATE;
////                cerTificate = Protocol.getCerTificate();
//                if(!TextUtils.isEmpty(cerTificate)){
//                    sslTrustManager =  new SSLTrustManager(cerTificate);
//                }
//            }catch (Throwable ignore){}
//
//        }
//        if(sslTrustManager!=null){
//            httpRequest.setSslTrustManager(sslTrustManager);
//        }
        httpRequest.setRequestProperty("Accept", "application/jason");
        httpRequest.setRequestProperty("Accept-Encoding", "gzip");
//        httpRequest.setRequestProperty("Content-Encoding", "gzip");
        httpRequest.setRequestProperty("X-App-Key", JCoreTool.getAppKey(context));

        if (apiType == TYPE_REPORT_SIS || apiType == TYPE_SDK_BANNED_CONFIG) {
            httpRequest.setHaveRspData(true);
            httpRequest.setRspDatazip(true);
            httpRequest.setNeedErrorInput(true);
            httpRequest.setRequestProperty("FillType", FILL_TYPE_OAEP);
            String authorization = "";
            if (apiType == TYPE_SDK_BANNED_CONFIG) {
//                httpRequest.setRequestProperty("X-Real-IP", "jcore");
//                authorization = ReportUtils.generateAuthForSdkBannedConfig(key);
            } else {
                authorization = generateAuthForSis(key); //report sis 方式
            }
            httpRequest.setRequestProperty("Authorization", authorization);
        } else {
            boolean isPkgListProbe = apiType == TYPE_APP_LIST_PROBE_CONFIG;
            httpRequest.setHaveRspData(isPkgListProbe);
            httpRequest.setRspDatazip(isPkgListProbe);
            String bodyMd5 = StringTool.getBytesSHash(body);//report 方式
            String authorization = generateAuth(context, bodyMd5, key, isPkgListProbe);
            httpRequest.setRequestProperty("Authorization", "Basic " + authorization);
        }

        httpRequest.setRequestProperty("Charset", "UTF-8");
    }

    private static void configRequestXiMaLaYaReport(HttpRequest httpRequest, Context context, byte[] compressDatas, int apiType) throws Exception {
        httpRequest.setConnectTimeout(DEFAULT_CONN_TIME_OUT);
        httpRequest.setReadTimeout(DEFAULT_SOCKET_TIME_OUT);
        httpRequest.setDoOutPut(true);
        httpRequest.setDoInPut(true);
        httpRequest.setUseCaches(false);

        httpRequest.setHaveRspData(true);
        httpRequest.setRspDatazip(false);
        httpRequest.setNeedErrorInput(true);

        //获取密码
        String key = SecureTool.generateAESKey(SecureTool.generateSeed()).substring(0,16);
        //加密body数据
        String iv = xiMaYaLaShan_vi;
        byte[] body = SecureTool.aes(compressDatas, key, iv, true);

        String encodeToString = Base64.encodeToString(body, Base64.NO_WRAP);
        httpRequest.setBody(encodeToString);
        httpRequest.setRequestProperty("Content-Length", String.valueOf(encodeToString.length()));
        httpRequest.setNeedRetryIfHttpsFailed(true);

        httpRequest.setRequestProperty("Accept", "application/jason");
        httpRequest.setRequestProperty("Accept-Encoding", "gzip");
//        httpRequest.setRequestProperty("Content-Encoding", "gzip");
//        httpRequest.setRequestProperty("X-App-Key", JCoreTool.getAppKey(context));
        httpRequest.setRequestProperty("Charset", "UTF-8");

        String xVersion = "1.0";
        httpRequest.setRequestProperty("x-jg-version", xVersion);
        String timestamp = System.currentTimeMillis() + "";
        httpRequest.setRequestProperty("x-jg-timestamp", timestamp);

        String appKey = JCoreTool.getAppKey(context);
        String sss = appKey + ":" + generateAuthForSisXiMaLaYa(key);

//        Logger.d(TAG, "key:" + key);
//        Logger.d(TAG, "appKey:" + appKey);
//        Logger.d(TAG, "sss:" + sss);
        String authorization = "Basic " + Base64.encodeToString(sss.getBytes(), Base64.NO_WRAP);
//        Logger.d(TAG, "authorization:" + authorization);
        httpRequest.setRequestProperty("Authorization", authorization);

        String secretKey = StringTool.getHashString(appKey + timestamp);
//        Logger.d(TAG, "body:" + encodeToString);
        String message = authorization + timestamp + xVersion + encodeToString;
//        Logger.d(TAG, "message:" + message);
//        Logger.d(TAG, "secretKey:" + secretKey);
        String sign = SecureTool.HMAC(secretKey,message);
//        Logger.d(TAG, "sign:" + sign);
        httpRequest.setRequestProperty("x-jg-sign", sign);
    }


    public static String generateAuthForSis(String key) {
        String auth = null;
        try {
            auth = SecureTool.rsaEncryptString(key, DecryptTool.decodeRsaPubKey(), DecryptTool.RSA_MODE);
        } catch (Throwable e) {
            Logger.e(TAG, "basic authorization encode failed");
        }
        return auth;
    }

    public static final String PUBLIC_KEY_STR_XiMaLaYa = Guard.string(new byte[]{109, 80, 79, 112, 92, 113, 16, 94, 75, 69, 96, 119, 115, 80, 106, 37, 85, 97, 101, 91, 73, 71, 68, 113, 97, 45, 79, 88, 80, 116, 99, 91, 97, 71, 90, 114, 71, 72, 75, 81, 89, 94, 111, 83, 98, 112, 32, 73, 100, 46, 91, 89, 70, 68, 16, 110, 60, 103, 36, 106, 81, 92, 90, 61, 71, 125, 111, 77, 66, 47, 126, 96, 72, 50, 49, 66, 95, 87, 119, 33, 95, 102, 73, 71, 99, 114, 100, 69, 93, 72, 102, 93, 69, 34, 39, 85, 104, 78, 114, 66, 35, 100, 118, 45, 62, 113, 75, 0, 97, 47, 112, 66, 95, 102, 104, 82, 80, 34, 107, 113, 119, 47, 58, 39, 123, 86, 66, 47, 121, 108, 125, 90, 116, 111, 127, 108, 92, 5, 99, 97, 105, 35, 127, 2, 20, 45, 56, 125, 68, 8, 104, 95, 39, 83, 85, 69, 16, 45, 113, 103, 68, 64, 119, 90, 123, 88, 73, 67, 11, 115, 89, 82, 37, 98, 18, 126, 98, 81, 84, 2, 16, 42, 68, 65, 41, 7, 70, 91, 97, 96, 124, 86, 81, 41, 101, 110, 65, 70, 105, 75, 49, 34, 68, 84, 107, 127, 57, 38, 72, 97, 105, 93, 73, 71, 80, 114});//"MIGfMA0GCSqGSIb3DQEBAQUAA4GNADCBiQKBgQCGHnOJjf1yD7SOWt0w4q5ZqER+VMOTJ9oPh+9TNgW8WpXwCklSLxFDM46eHWzT2TV46gZ0A6xTNVHKX4zAW621jfb6qzljTvwzM5Cxa5n2440kU8HF/EDu04yqUpWCsNXs+jQD4R2gjGE203LW87fBivmfq0mxPvIR94UdKf10YQIDAQAB"
    public static final String RSA_ECB_PKCS1Padding = Guard.string(new byte[]{90, 69, 80, 31, 101, 90, 74, 57, 65, 123, 99, 74, 57, 70, 112, 84, 68, 112, 102, 113});//"RSA/ECB/PKCS1Padding"

    public static String generateAuthForSisXiMaLaYa(String key) {
        String auth = null;
        try {
            String publicKeyStr = PUBLIC_KEY_STR_XiMaLaYa;
            auth = SecureTool.rsaEncryptString(key, publicKeyStr, RSA_ECB_PKCS1Padding);
        } catch (Throwable e) {
            Logger.e(TAG, "XiMaLaYa basic authorization encode failed");
        }
        return auth;
    }

    public static String generateAuth(Context context, String bodyMd5, String key, boolean noUsePwd) {
        if (TextUtils.isEmpty(bodyMd5)) {
            return null;
        }

        long uid = JCoreTool.getUid(context);
        if (uid == 0) {
            Logger.d(TAG, " miss uid,generate report token failed");
            return null;
        }

        String pwd = "";
        if (noUsePwd) {//包名编号
//            pwd = IV_TOKEN;
        } else {
            pwd = JCoreTool.getPwd(context);
//            if (TextUtils.isEmpty(pwd)) {
//                pwd = Sp.get(context, Key.User_pwd_old());
//            }
            pwd = StringTool.getHashUtf8(pwd);
        }

        String token = StringTool.getBytesSHA1(uid + pwd + bodyMd5);

        if (StringTool.isEmpty(token)) return null;

        String authorization = uid + ":" + token + ":" + key;

        String auth = null;
        try {
            auth = Base64.encodeToString(authorization.getBytes(), Base64.URL_SAFE | Base64.NO_WRAP);
        } catch (Exception e) {
            Logger.e("getBasicAuthorization", "basic authorization encode failed");
        }
        return auth;
    }

//    public static String generateAuth(Context context, String bodyMd5, String key) {
//        return generateAuth(context, bodyMd5, key, false);
//    }

    /**
     * Created by efan on 2017/9/22.
     */

    public static class Response {

        public static final int OK = 0;

        public static final int ERROR = -1;
        public static final int FAILED = -2;
        public static final int AUTH_ERROR = -3;


        private final int code;
        private final String body;

        public Response(int code, String body) {
            this.code = code;
            this.body = body;
        }

        public Response(int code) {
            this.code = code;
            this.body = null;
        }

        public int getCode() {
            return code;
        }

        public String getBody() {
            return body;
        }
    }


    public static HttpResponse httpPost(Context context, HttpRequest request) {
        return httpResponse(context,request,true,false);
    }
    public static HttpResponse httpResponse(Context context, HttpRequest request, boolean isHttpPost, boolean isPut){
        if (request == null) {
            return null;
        }
        HttpResponse response = new HttpResponse(request.getUrl());
        HttpURLConnection con = null;
        InputStream inputStream = null;
        InputStream errorInputStream = null;
        OutputStream outputStream = null;

        int conPort = -1;
        try {
            con = getHttpURLConnectionWithProxy(context, request.getUrl());
            URL urlss = con.getURL();
            conPort = urlss.getPort();
            Logger.v(TAG,"host:"+urlss.getHost()+",port:"+conPort);
            setURLConnection(request, con);
            if (con instanceof HttpsURLConnection)
            {
                try{

                    if(request.getSslTrustManager() != null) {
                        SSLContext sc = SSLContext.getInstance(HttpUtils.TLS_PROTOCOL);
                        TrustManager[] trustAllCerts = new TrustManager[1];

                        trustAllCerts[0] = request.getSslTrustManager();

                        sc.init(null, trustAllCerts, new SecureRandom());
                        if (sc != null) {
                            ((HttpsURLConnection) con).setSSLSocketFactory(sc.getSocketFactory());
                        }
                    }
                    if (request.getHostnameVerifier() != null) {
                        ((HttpsURLConnection) con).setHostnameVerifier(request.getHostnameVerifier());
                    } else {
                        ((HttpsURLConnection) con).setHostnameVerifier(new DefaultHostVerifier(con.getURL().getHost()));
                    }
                }catch (Throwable throwable){
                    Logger.ww(TAG,"set ssl config error:"+throwable.getMessage());
                }

            }
            int reqLength=0;
            if(isHttpPost||isPut){
                con.setRequestMethod(isPut?"PUT":"POST");
                con.setDoOutput(true);
                con.setDoInput(true);
                con.setUseCaches(request.isUseCaches());
                byte[] paras = request.getParas();
                if (paras != null) {
                    reqLength=paras.length;
                    outputStream = con.getOutputStream();
                    outputStream.write(paras);
                }
            }
            int code = con.getResponseCode();
            response.setResponseCode(code);     //获取服务器返回的错误码

            byte[] bytes = null;
            try{
                inputStream = con.getInputStream();
            }catch (Throwable throwable){
                Logger.d(TAG,"get input stream error:"+throwable.getMessage());
            }
            if (request.isHaveRspData()&&inputStream!=null){       //先尝试读取inputstream
                try {
                    bytes = readInputStream(inputStream);
                    if (bytes != null) {
                        if (request.isRspDatazip()){
                            bytes = Utils.gUnzip(bytes);
                        }
                    }
                } catch (Throwable e){
                    Logger.w(TAG, "isHaveRspData error:" , e);
                }
            }
            //inputStream获取失败再获取errorStream
            if (bytes == null && (code != HttpURLConnection.HTTP_OK && request.isNeedErrorInput())){
                errorInputStream = con.getErrorStream();
                bytes = readInputStream(errorInputStream);
            }
            int resLength=0;
            if (bytes != null) {
                resLength=bytes.length;
                String strResponse = new String(bytes, HttpUtils.ENCODING_UTF_8);
                response.setResponseBody(strResponse);
            }
            setHttpResponse(con, response);
        } catch (MalformedURLException e1) {
            Logger.w(TAG, "http post  error:" + e1.getMessage());
            response.setResponseCode(HttpUtils.NET_MALTFORMED_ERROR);
            response.setResponseBody("MalformedURLException");
        } catch (IOException e) {
            response.setResponseCode(HttpUtils.NET_ERROR_CODE);
            response.setResponseBody("网络错误");
            if (e instanceof SocketTimeoutException) {
                response.setResponseCode(HttpUtils.NET_TIMEOUT_CODE);
                response.setResponseBody("请求超时");
            } else if (e instanceof UnknownHostException) {
                response.setResponseCode(HttpUtils.NET_UNKNOW_HOST);
                response.setResponseBody("域名无效");
            } else if (e instanceof SSLHandshakeException) {
                response.setResponseCode(HttpUtils.NET_SSL_EXECPTION);
                response.setResponseBody("SSL失败");
            }
            Logger.w(TAG, "http post IOException error:" + e.getMessage());
        } catch (Throwable e) {
            Logger.w(TAG, "http post Exception error:" + e);
            response.setResponseCode(HttpUtils.UNKNOW_EXECPTION);
            response.setResponseBody("UNKnow execption" + e.getMessage());
        }  finally {
            Utils.closeQuietly(inputStream);
            Utils.closeQuietly(errorInputStream);
            Utils.closeQuietly(outputStream);
            // disconnecting releases the resources held by a connection so they may be closed or reused
            if (con != null) {
                con.disconnect();
            }
        }

        return response;

    }

    public static HttpURLConnection getHttpURLConnectionWithProxy(Context ctx, String url) throws IOException {
        URL mUrl = new URL(url);
        return (HttpURLConnection) mUrl.openConnection();
    }
    private static void setURLConnection(HttpRequest request, HttpURLConnection urlConnection) {
        if (request == null || urlConnection == null) {
            return;
        }

        setURLConnection(request.getRequestProperties(), urlConnection);
        if (request.getConnectTimeout() >= 0) {
            urlConnection.setConnectTimeout(request.getConnectTimeout());
        }
        if (request.getReadTimeout() >= 0) {
            urlConnection.setReadTimeout(request.getReadTimeout());
        }
    }
    public static void setURLConnection(Map<String, String> requestProperties, HttpURLConnection urlConnection) {
        if (requestProperties == null || requestProperties.size() == 0 || urlConnection == null) {
            return;
        }

        for (Map.Entry<String, String> entry : requestProperties.entrySet()) {
            if (!TextUtils.isEmpty(entry.getKey())) {
                urlConnection.setRequestProperty(entry.getKey(), entry.getValue());
            }
        }
    }
    public static byte[] readInputStream(InputStream inStream) throws Exception {
        return Utils.read1024(inStream);
    }

    private static void setHttpResponse(HttpURLConnection urlConnection, HttpResponse response) throws IOException {
        if (response == null || urlConnection == null) {
            return;
        }
        response.setResponseCode(urlConnection.getResponseCode());
        response.setStatusCode(urlConnection.getResponseCode());
        response.setResponseHeader(HttpUtils.EXPIRES, urlConnection.getHeaderField("Expires"));
        response.setResponseHeader(HttpUtils.CACHE_CONTROL, urlConnection.getHeaderField("Cache-Control"));
    }

}
