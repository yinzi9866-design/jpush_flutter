package cn.jpush.android.net;

import android.text.TextUtils;

import java.net.URLConnection;
import java.util.HashMap;
import java.util.Map;

import javax.net.ssl.HostnameVerifier;
import javax.net.ssl.X509TrustManager;


/**
 * <strong>HttpRequest</strong><br/>
 * <ul>
 * <strong>Constructor</strong>
 * <li>{@link HttpRequest#HttpRequest(String)}</li>
 * <li>{@link HttpRequest#HttpRequest(String, Map)}</li>
 * </ul>
 * <ul>
 * <strong>Setting</strong>
 * <li>{@link #setConnectTimeout(int)}</li>
 * <li>{@link #setReadTimeout(int)}</li>
 * <li>{@link #setParasMap(Map)}</li>
 * <li>{@link #setUserAgent(String)}</li>
 * <li>{@link #setRequestProperty(String, String)}</li>
 * <li>{@link #setRequestProperties(Map)}</li>
 * </ul>
 * 
 * @author <a href="http://www.trinea.cn" target="_blank">Trinea</a> 2013-5-12
 */
public class HttpRequest {

    private String url;
    private String type;
    private int                 connectTimeout;
    private int                 readTimeout;
    private Map<String, String> parasMap;
    private Map<String, String> requestProperties;
    private Object body;
    private boolean doOutPut;
    private boolean doInPut;
    private boolean UseCaches;
    private boolean haveRspData = true;
    private boolean rspDatazip = false;
    private boolean needErrorInput = false;
    private X509TrustManager sslTrustManager;
    private boolean needRetryIfHttpsFailed;
    private HostnameVerifier hostnameVerifier;

    public HttpRequest(String url) {
        this.url = url;
        this.connectTimeout = -1;
        this.readTimeout = -1;
        requestProperties = new HashMap<String, String>();
    }

    public HttpRequest(String url, Map<String, String> parasMap) {
        this.url = url;
        this.parasMap = parasMap;
        this.connectTimeout = -1;
        this.readTimeout = -1;
        requestProperties = new HashMap<String, String>();
    }

    public String getUrl() {
        return url;
    }

    /**
     * @return
     * @see URLConnection#getConnectTimeout()
     */
    public int getConnectTimeout() {
        return connectTimeout;
    }

    /**
     * @param timeoutMillis
     * @see URLConnection#setConnectTimeout(int)
     */
    public void setConnectTimeout(int timeoutMillis) {
        if (timeoutMillis < 0) {
            throw new IllegalArgumentException("timeout can not be negative");
        }
        connectTimeout = timeoutMillis;
    }

    /**
     * @return
     * @see URLConnection#getReadTimeout()
     */
    public int getReadTimeout() {
        return readTimeout;
    }

    /**
     * @param timeoutMillis
     * @see URLConnection#setReadTimeout(int)
     */
    public void setReadTimeout(int timeoutMillis) {
        if (timeoutMillis < 0) {
            throw new IllegalArgumentException("timeout can not be negative");
        }
        readTimeout = timeoutMillis;
    }

    public void setUrl(String url) {
        this.url = url;
    }

    public Object getBody() {
        return body;
    }

    public void setBody(Object body) {
        this.body = body;
    }


    public boolean isDoOutPut() {
        return doOutPut;
    }

    public void setDoOutPut(boolean doOutPut) {
        this.doOutPut = doOutPut;
    }

    public boolean isDoInPut() {
        return doInPut;
    }

    public void setDoInPut(boolean doInPut) {
        this.doInPut = doInPut;
    }

    public boolean isUseCaches() {
        return UseCaches;
    }

    public void setUseCaches(boolean useCaches) {
        UseCaches = useCaches;
    }

    public boolean isNeedErrorInput() {
        return needErrorInput;
    }

    public void setNeedErrorInput(boolean needErrorInput) {
        this.needErrorInput = needErrorInput;
    }

    public X509TrustManager getSslTrustManager() {
        return sslTrustManager;
    }

    public void setSslTrustManager(X509TrustManager sslTrustManager) {
        this.sslTrustManager = sslTrustManager;
    }

    public boolean isNeedRetryIfHttpsFailed() {
        return needRetryIfHttpsFailed;
    }

    public void setNeedRetryIfHttpsFailed(boolean needRetryIfHttpsFailed) {
        this.needRetryIfHttpsFailed = needRetryIfHttpsFailed;
    }

    public HostnameVerifier getHostnameVerifier() {
        return hostnameVerifier;
    }

    public void setHostnameVerifier(HostnameVerifier hostnameVerifier) {
        this.hostnameVerifier = hostnameVerifier;
    }

    /**
     * get paras map
     * 
     * @return
     */
    public Map<String, String> getParasMap() {
        return parasMap;
    }

    /**
     * set paras map
     * 
     * @param parasMap
     */
    public void setParasMap(Map<String, String> parasMap) {
        this.parasMap = parasMap;
    }

    /**
     * @return paras as string
     */
    public byte[] getParas() {
        if(body!=null){
            if(body instanceof String){
                if (!TextUtils.isEmpty((CharSequence) body)) {
                    return ((String) body).getBytes();
                }
            }else if(body instanceof byte[]){
                return (byte[]) body;
            }
        }
        String value = HttpUtils.joinParasWithEncodedValue(parasMap);
        if(!TextUtils.isEmpty(value)){
            return value.getBytes();
        }
        return null;
    }

    /**
     * @param field
     * @param newValue
     * @see URLConnection#setRequestProperty(String, String)
     */
    public void setRequestProperty(String field, String newValue) {
        requestProperties.put(field, newValue);
    }

    /**
     * @param field
     * @see URLConnection#getRequestProperty(String)
     */
    public String getRequestProperty(String field) {
        return requestProperties.get(field);
    }

    /**
     * same to {@link #setRequestProperty(String, String)} filed is User-Agent
     * 
     * @param value
     * @see URLConnection#setRequestProperty(String, String)
     */
    public void setUserAgent(String value) {
        requestProperties.put("User-Agent", value);
    }

    /**
     * @return
     */
    public Map<String, String> getRequestProperties() {
        return requestProperties;
    }

    /**
     * @param requestProperties
     */
    public void setRequestProperties(Map<String, String> requestProperties) {
        this.requestProperties = requestProperties;
    }

    public boolean isHaveRspData() {
        return haveRspData;
    }

    public void setHaveRspData(boolean haveRspData) {
        this.haveRspData = haveRspData;
    }

    public boolean isRspDatazip() {
        return rspDatazip;
    }

    public void setRspDatazip(boolean rspDatazip) {
        this.rspDatazip = rspDatazip;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }
}
