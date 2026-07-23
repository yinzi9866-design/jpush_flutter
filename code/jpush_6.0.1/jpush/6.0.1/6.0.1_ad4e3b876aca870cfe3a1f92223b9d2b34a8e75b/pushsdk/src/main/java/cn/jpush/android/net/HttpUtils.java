package cn.jpush.android.net;

import android.content.Context;
import android.os.AsyncTask;
import android.text.TextUtils;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.MalformedURLException;
import java.net.SocketTimeoutException;
import java.net.URL;
import java.net.URLEncoder;
import java.net.UnknownHostException;
import java.security.SecureRandom;
import java.util.Iterator;
import java.util.Map;

import javax.net.ssl.HttpsURLConnection;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLHandshakeException;
import javax.net.ssl.TrustManager;

import cn.jpush.android.helper.JCoreHelper;
import cn.jpush.android.helper.Logger;
import cn.jpush.android.util.DateUtils;
import cn.jpush.android.util.Guard;
import cn.jpush.android.util.Utils;


/**
 * HttpUtils
 * <ul>
 * <li>{@link #httpGet(Context, HttpRequest)} http get synchronous</li>
 * <li>{@link #httpGet(Context, HttpRequest, HttpListener)} http get asynchronous</li>
 * </ul>
 * <ul>
 * <strong>Http post</strong>
 * <li>{@link #httpPost(Context, HttpRequest)}</li>
 * </ul>
 * <ul>
 * <strong>Http params</strong>
 * <li>{@link #joinParas(Map)}</li>
 * <li>{@link #joinParasWithEncodedValue(Map)}</li>
 * </ul>
 *
 * @author <a href="http://www.trinea.cn" target="_blank">Trinea</a> 2013-5-12
 */
public class HttpUtils {

    public static final String EXPIRES       = "expires";
    public static final String CACHE_CONTROL = "cache-control";
    public static final int NET_ERROR_CODE=2998;//网络错误
    public static final int NET_TIMEOUT_CODE=3001;//网络超时
    public static final int NET_UNKNOW_HOST = 3003;//域名无效
    public static final int NET_MALTFORMED_ERROR = 3004;//Malformed异常
    public static final int NET_SSL_EXECPTION = 3005;//SSL失败
    public static final int UNKNOW_EXECPTION = 3006;//未知错误
    public static final int STACK_OVER_EXECPTION = 3007;//内存溢出(https可能会导致)
    private static final String TAG = "HttpUtils";
    public static final String ENCODING_UTF_8 = "UTF-8";
    // 10.0.0.172
    public static final String HTTP_DEFUALT_PROXY = Guard.string(new byte[]{32, 0, 14, 41, 38, 38, 63, 1, 23, 43});
    // TLS
    public static final String TLS_PROTOCOL = Guard.string(new byte[]{66, 93, 99});

    /**
     * url and para separator
     **/
    public static final String URL_AND_PARA_SEPARATOR = "?";
    /**
     * parameters separator
     **/
    public static final String PARAMETERS_SEPARATOR = "&";
    /**
     * paths separator
     **/
    public static final String PATHS_SEPARATOR = "/";
    /**
     * equal sign
     **/
    public static final String EQUAL_SIGN = "=";


    private static final String HTTPS_PRE = "https";

    /**
     * http get synchronous
     * <ul>
     * <li>use gzip compression default</li>
     * <li>use bufferedReader to improve the reading speed</li>
     * </ul>
     *
     * @param request
     * @return the response of the url, if null represents http error
     */
    public static HttpResponse httpGet(Context context, HttpRequest request) {
        return httpResponse(context,request,false);
    }


    /**
     * http get synchronous
     *
     * @param httpUrl
     * @return the response of the url, if null represents http error
     * @see HttpUtils#httpGet(Context, HttpRequest)
     */
    public static HttpResponse httpGet(Context context, String httpUrl) {
        return httpGet(context, new HttpRequest(httpUrl));
    }

    /**
     * http get synchronous
     *
     * @param request
     * @return the content of the url, if null represents http error
     * @see HttpUtils#httpGet(Context, HttpRequest)
     */
    public static String httpGetString(Context context, HttpRequest request) {
        HttpResponse response = httpGet(context, request);
        return response == null ? null : response.getResponseBody();
    }

    /**
     * http get synchronous
     *
     * @param httpUrl
     * @return the content of the url, if null represents http error
     * @see HttpUtils#httpGet(Context, HttpRequest)
     */
    public static String httpGetString(Context context, String httpUrl) {
        HttpResponse response = httpGet(context, new HttpRequest(httpUrl));
        return response == null ? null : response.getResponseBody();
    }

    /**
     * http get asynchronous
     * <ul>
     * <li>It gets data from network asynchronous.</li>
     * <li>If you want get data synchronous, use {@link #httpGet(Context, HttpRequest)} or {@link #httpGetString(Context, HttpRequest)}</li>
     * </ul>
     *
     * @param url
     * @param listener listener which can do something before or after HttpGet. this can be null if you not want to do
     *                 something
     */
    public static void httpGet(Context context, String url, HttpListener listener) {
        new HttpStringAsyncTask(listener, context).execute(url);
    }

    /**
     * http get asynchronous
     * <ul>
     * <li>It gets data or network asynchronous.</li>
     * </ul>
     *
     * @param request
     * @param listener listener which can do something before or after HttpGet. this can be null if you not want to do
     *                 something
     */
    public static void httpGet(Context context, HttpRequest request, HttpListener listener) {
        new HttpRequestAsyncTask(context, listener).execute(request);
    }

    /**
     * http post
     * <ul>
     * <li>use gzip compression default</li>
     * <li>use bufferedReader to improve the reading speed</li>
     * </ul>
     *
     * @return the response of the url, if null represents http error
     */
    public static HttpResponse httpPost(Context context, HttpRequest request) {
        return httpResponse(context,request,true,false);
    }


    public static HttpResponse httpResponse(Context context, HttpRequest request, boolean isHttpPost){
        return httpResponse(context,request,isHttpPost,false);

    }
    public static HttpResponse httpResponse(Context context, HttpRequest request, boolean isHttpPost, boolean isPut){
        if (request == null) {
            return null;
        }
        HttpResponse response = new HttpResponse(request.getUrl());
        if(!JCoreHelper.isAuth(context)){
            response.setResponseCode(UNKNOW_EXECPTION);
            response.setResponseBody("user not auth!!!" );
            return response;
        }
        boolean continueBusiness = JCoreHelper.isContinueBusiness(context);
        Logger.w(TAG, " https sdk continueBusiness="+continueBusiness);
        if(!continueBusiness){
            Logger.w(TAG, " https sdk limit");
            response.setResponseCode(UNKNOW_EXECPTION);
            response.setResponseBody("https sdk limit" );
            return response;
        }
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
                        SSLContext sc = SSLContext.getInstance(TLS_PROTOCOL);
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
                } catch (Throwable e){}
            }
            //inputStream获取失败再获取errorStream
            if (bytes == null && (code != HttpURLConnection.HTTP_OK && request.isNeedErrorInput())){
                errorInputStream = con.getErrorStream();
                bytes = readInputStream(errorInputStream);
            }
            int resLength=0;
            if (bytes != null) {
                resLength=bytes.length;
                String strResponse = new String(bytes, ENCODING_UTF_8);
                response.setResponseBody(strResponse);
            }
            JCoreHelper.netMonitor(context,request.getUrl(),request.getType(),reqLength,resLength);
            setHttpResponse(con, response);
        } catch (MalformedURLException e1) {
            Logger.w(TAG, "http post  error:" + e1.getMessage());
            response.setResponseCode(NET_MALTFORMED_ERROR);
            response.setResponseBody("MalformedURLException");
        } catch (IOException e) {
            response.setResponseCode(NET_ERROR_CODE);
            response.setResponseBody("网络错误");
            if (e instanceof SocketTimeoutException) {
                response.setResponseCode(NET_TIMEOUT_CODE);
                response.setResponseBody("请求超时");
            } else if (e instanceof UnknownHostException) {
                response.setResponseCode(NET_UNKNOW_HOST);
                response.setResponseBody("域名无效");
            } else if (e instanceof SSLHandshakeException) {
                response.setResponseCode(NET_SSL_EXECPTION);
                response.setResponseBody("SSL失败");
            }
            Logger.w(TAG, "http post IOException error:" + e.getMessage());
        } catch (Throwable e) {
            Logger.w(TAG, "http post Exception error:" + e);
            response.setResponseCode(UNKNOW_EXECPTION);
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

    /**
     * http post
     *
     * @param httpUrl
     * @return the response of the url, if null represents http error
     * @see HttpUtils#httpPost(Context, HttpRequest)
     */
    public static HttpResponse httpPost(Context context, String httpUrl) {
        return httpPost(context, new HttpRequest(httpUrl));
    }

    /**
     * http post
     *
     * @param httpUrl
     * @return the content of the url, if null represents http error
     * @see HttpUtils#httpPost(Context, HttpRequest)
     */
    public static String httpPostString(Context context, String httpUrl) {
        HttpResponse response = httpPost(context, new HttpRequest(httpUrl));
        return response == null ? null : response.getResponseBody();
    }

    /**
     * http post
     *
     * @param httpUrl
     * @param parasMap paras map, key is para name, value is para value. will be transfrom to String by
     *                 {@link HttpUtils#joinParas(Map)}
     * @return the content of the url, if null represents http error
     * @see HttpUtils#httpPost(Context, HttpRequest)
     */
    public static String httpPostString(Context context, String httpUrl, Map<String, String> parasMap) {
        HttpResponse response = httpPost(context, new HttpRequest(httpUrl, parasMap));
        return response == null ? null : response.getResponseBody();
    }

    /**
     * join url and paras
     * <p>
     * <pre>
     * getUrlWithParas(null, {(a, b)})                        =   "?a=b";
     * getUrlWithParas("baidu.com", {})                       =   "baidu.com";
     * getUrlWithParas("baidu.com", {(a, b), (i, j)})         =   "baidu.com?a=b&i=j";
     * getUrlWithParas("baidu.com", {(a, b), (i, j), (c, d)}) =   "baidu.com?a=b&i=j&c=d";
     * </pre>
     *
     * @param url      url
     * @param parasMap paras map, key is para name, value is para value
     * @return if url is null, process it as empty string
     */
    public static String getUrlWithParas(String url, Map<String, String> parasMap) {
        StringBuilder urlWithParas = new StringBuilder(TextUtils.isEmpty(url) ? "" : url);
        String paras = joinParas(parasMap);
        if (!TextUtils.isEmpty(paras)) {
            urlWithParas.append(URL_AND_PARA_SEPARATOR).append(paras);
        }
        return urlWithParas.toString();
    }

    /**
     * join url and encoded paras
     *
     * @param url
     * @param parasMap
     * @return
     * @see TextUtils utf8Encode(String)
     */
    public static String getUrlWithValueEncodeParas(String url, Map<String, String> parasMap) {
        StringBuilder urlWithParas = new StringBuilder(TextUtils.isEmpty(url) ? "" : url);
        String paras = joinParasWithEncodedValue(parasMap);
        if (!TextUtils.isEmpty(paras)) {
            urlWithParas.append(URL_AND_PARA_SEPARATOR).append(paras);
        }
        return urlWithParas.toString();
    }

    /**
     * join paras
     *
     * @param parasMap paras map, key is para name, value is para value
     * @return join key and value with {@link #EQUAL_SIGN}, join keys with {@link #PARAMETERS_SEPARATOR}
     */
    public static String joinParas(Map<String, String> parasMap) {
        if (parasMap == null || parasMap.size() == 0) {
            return null;
        }

        StringBuilder paras = new StringBuilder();
        Iterator<Map.Entry<String, String>> ite = parasMap.entrySet().iterator();
        while (ite.hasNext()) {
            Map.Entry<String, String> entry = ite.next();
            paras.append(entry.getKey()).append(EQUAL_SIGN).append(entry.getValue());
            if (ite.hasNext()) {
                paras.append(PARAMETERS_SEPARATOR);
            }
        }
        return paras.toString();
    }

    /**
     * join paras with encoded value
     *
     * @param parasMap
     * @return
     * @see #joinParas(Map)
     * @see TextUtils utf8Encode(String)
     */
    public static String joinParasWithEncodedValue(Map<String, String> parasMap) {
        StringBuilder paras = new StringBuilder("");
        if (parasMap != null && parasMap.size() > 0) {
            Iterator<Map.Entry<String, String>> ite = parasMap.entrySet().iterator();
            try {
                while (ite.hasNext()) {
                    Map.Entry<String, String> entry = ite.next();
                    paras.append(entry.getKey()).append(EQUAL_SIGN).append(URLEncoder.encode(entry.getValue(), "UTF-8"));
                    if (ite.hasNext()) {
                        paras.append(PARAMETERS_SEPARATOR);
                    }
                }
            } catch (Exception e) {
            }
        }
        return paras.toString();
    }

    /**
     * append a key and value pair to url
     *
     * @param url
     * @param paraKey
     * @param paraValue
     * @return
     */
    public static String appendParaToUrl(String url, String paraKey, String paraValue) {
        if (TextUtils.isEmpty(url)) {
            return url;
        }

        StringBuilder sb = new StringBuilder(url);
        if (!url.contains(URL_AND_PARA_SEPARATOR)) {
            sb.append(URL_AND_PARA_SEPARATOR);
        } else {
            sb.append(PARAMETERS_SEPARATOR);
        }
        return sb.append(paraKey).append(EQUAL_SIGN).append(paraValue).toString();
    }


    /**
     * parse gmt time to long
     *
     * @param gmtTime likes Thu, 11 Apr 2013 10:20:30 GMT
     * @return -1 represents exception otherwise time in milliseconds
     */
    public static long parseGmtTime(String gmtTime) {
        try {
            return DateUtils.getSdf("EEE, d MMM yyyy HH:mm:ss z").parse(gmtTime).getTime();
        } catch (Exception e) {
        }
        return -1;
    }

    /**
     * set HttpRequest to HttpURLConnection
     *
     * @param request       source request
     * @param urlConnection destin url connection
     */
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

    /**
     * set HttpURLConnection property
     *
     * @param requestProperties
     * @param urlConnection
     */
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

    /**
     * set HttpURLConnection to HttpResponse
     *
     * @param urlConnection source url connection
     * @param response      destin response
     */
    private static void setHttpResponse(HttpURLConnection urlConnection, HttpResponse response) throws IOException {
        if (response == null || urlConnection == null) {
            return;
        }
        response.setResponseCode(urlConnection.getResponseCode());
        response.setStatusCode(urlConnection.getResponseCode());
        response.setResponseHeader(EXPIRES, urlConnection.getHeaderField("Expires"));
        response.setResponseHeader(CACHE_CONTROL, urlConnection.getHeaderField("Cache-Control"));
    }

    /**
     * AsyncTask to get data by String url
     *
     * @author <a href="http://www.trinea.cn" target="_blank">Trinea</a> 2013-11-15
     */
    private static class HttpStringAsyncTask extends AsyncTask<String, Void, HttpResponse> {

        private HttpListener listener;
        private Context context;

        public HttpStringAsyncTask(HttpListener listener, Context context) {
            this.listener = listener;
            this.context = context;
        }

        protected HttpResponse doInBackground(String... url) {
            if (url == null || url.length == 0) {
                return null;
            }
            return httpGet(context, url[0]);
        }

        protected void onPreExecute() {
            if (listener != null) {
                listener.onPreGet();
            }
        }

        protected void onPostExecute(HttpResponse httpResponse) {
            if (listener != null) {
                listener.onPostGet(httpResponse);
            }
        }
    }

    /**
     * AsyncTask to get data by HttpRequest
     *
     * @author <a href="http://www.trinea.cn" target="_blank">Trinea</a> 2013-11-15
     */
    private static class HttpRequestAsyncTask extends AsyncTask<HttpRequest, Void, HttpResponse> {

        private HttpListener listener;
        private Context context;

        public HttpRequestAsyncTask(Context context, HttpListener listener) {
            this.listener = listener;
            this.context = context;
        }

        protected HttpResponse doInBackground(HttpRequest... httpRequest) {
            if (httpRequest == null || httpRequest.length == 0) {
                return null;
            }
            return httpGet(context, httpRequest[0]);
        }

        protected void onPreExecute() {
            if (listener != null) {
                listener.onPreGet();
            }
        }

        protected void onPostExecute(HttpResponse httpResponse) {
            if (listener != null) {
                listener.onPostGet(httpResponse);
            }
        }
    }

    private static String fiflerHttpsToHttp(String url) {
        if (TextUtils.isEmpty(url)) {
            return url;
        }
        try {
            if (url.startsWith("https")) {
                url = "http" + url.substring("https".length());
            }
        } catch (Exception e) {
            Logger.dd(TAG, "fiflerHttpsToHttp error:" + e.getMessage());
        }
        return url;
    }

    public static HttpURLConnection getHttpURLConnectionWithProxy(Context ctx, String url) throws IOException {
        URL mUrl = new URL(url);
        /**try {
         * // HTTP_DEFUALT_PROXY： 10.0.0.172，该代理服务已经下线且 getExtraInfo 调用有合规问题，所以这里直接交以下代码注释掉。
            if (ctx != null && 0 == ctx.getPackageManager().checkPermission("android.permission.ACCESS_NETWORK_STATE", ctx.getPackageName())) {
                NetworkInfo netInfo = ((ConnectivityManager) ctx.getSystemService(Context.CONNECTIVITY_SERVICE)).getActiveNetworkInfo();
                if (netInfo != null && netInfo.getType() != 1) {
                    String netType = netInfo.getExtraInfo();
                    if (netType != null && ((netType.equals("cmwap")) || (netType.equals("3gwap")) || (netType.equals("uniwap")))) {
//                  String host=android.net.Proxy.getDefaultHost();//通过andorid.net.Proxy可以获取默认的代理地址
//                  int port =android.net.Proxy.getDefaultPort();//通过andorid.net.Proxy可以获取默认的代理端口
                        SocketAddress sa = new InetSocketAddress(HTTP_DEFUALT_PROXY, 80);//定义代理，此处的Proxy是源自java.net
                        Proxy proxy = new Proxy(Proxy.Type.HTTP, sa);
                        return (HttpURLConnection) mUrl.openConnection(proxy);
                    }
                }
            }
        } catch (Throwable throwable) {

        }*/

        return (HttpURLConnection) mUrl.openConnection();
    }

    /**
     * 从输入流中获取数据
     *
     * @param inStream 输入流
     * @return
     * @throws
     */
    public static byte[] readInputStream(InputStream inStream) throws Exception {
        return Utils.read1024(inStream);
    }

    /**
     * HttpListener, can do something before or after HttpGet
     *
     * @author <a href="http://www.trinea.cn" target="_blank">Trinea</a> 2013-11-15
     */
    public static abstract class HttpListener {

        /**
         * Runs on the UI thread before httpGet.<br/>
         * <ul>
         * <li>this can be null if you not want to do something</li>
         * </ul>
         */
        protected void onPreGet() {
        }

        /**
         * Runs on the UI thread after httpGet. The httpResponse is returned by httpGet.
         * <ul>
         * <li>this can be null if you not want to do something</li>
         * </ul>
         *
         * @param httpResponse get by the url
         */
        protected void onPostGet(HttpResponse httpResponse) {
        }
    }
}
