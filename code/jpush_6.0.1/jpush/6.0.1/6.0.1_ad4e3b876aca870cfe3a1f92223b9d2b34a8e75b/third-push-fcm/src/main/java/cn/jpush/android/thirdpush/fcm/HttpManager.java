package cn.jpush.android.thirdpush.fcm;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;

import javax.net.ssl.SSLHandshakeException;
import javax.net.ssl.SSLPeerUnverifiedException;

import cn.jpush.android.helper.Logger;


public class HttpManager {
    private static final String TAG = "HttpManager";

    public static byte[] httpGet(String url, int retries, long interval, int moreRetries, int iconMaxSize) {
        byte[] bytz = null;
        for (int j = 0; j < moreRetries; j++) {
            bytz = httpGet(url, retries, interval, iconMaxSize);
            if (bytz != null) {
                break;
            }
        }
        return bytz;
    }

    //TODO too complex to analyze by data flow algorithm
    public static byte[] httpGet(String url, int retries, long interval, int iconMaxSize) {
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
                    if (result==null||contentLength == 0) {
                        Logger.d(TAG, "httpGet - Unexpected: downloaded bytes content length is 0");
                        return null;
                    }
                    if(contentLength>iconMaxSize){
                        Logger.d(TAG, "httpGet - Unexpected:icon  size too big,max size is"+iconMaxSize);
                        return null;
                    }
                    if (result.length < contentLength) {
                        Logger.d(TAG, "httpGet - Download bytes failed. Got bytes len < header content length.");
                        return null;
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
    /**
     * 从输入流中获取数据
     *
     * @param inStream 输入流
     * @return
     * @throws Exception
     */
    public static byte[] readInputStream(InputStream inStream) throws Exception {
        return read1024(inStream);
    }

    private static byte[] read1024(InputStream input) throws IOException{
        if (input == null){
            throw new IOException("InputStream is null");
        }
        ByteArrayOutputStream bos = null;
        try {
            bos = new ByteArrayOutputStream();
            byte[] buffer = new byte[1024];
            int length;
            while((length = input.read(buffer)) != -1){
                bos.write(buffer, 0, length);
            }
            return bos.toByteArray();
        } finally {
           FileUtils.closeQuietly(bos);
        }
    }
}
