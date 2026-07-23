package cn.jpush.android.dy;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.text.SimpleDateFormat;
import java.util.Locale;

import cn.jpush.android.helper.Logger;


/**
 * Created by Ivanwu on 2017/9/8.
 */
public class HttpUtils {
    private static final String TAG = "HttpUtils";
    public static final String ENCODING_UTF_8 = "UTF-8";


    public static String httpPost(String url, int timeout, String data) {
        try {
//            URL mUrl = new URL(url);
//            HttpURLConnection con = (HttpURLConnection) mUrl.openConnection();
            HttpURLConnection con = getHttpURLConnectionWithProxy(url);
            con.setRequestProperty("Content-Type", "application/json");
            con.setConnectTimeout(timeout);
            con.setReadTimeout(timeout);
            con.setRequestMethod("POST");
            con.setDoOutput(true);
            con.setDoInput(true);

            byte[] paras = data.getBytes();
            con.getOutputStream().write(paras);
            int responseCode = con.getResponseCode();
            Logger.w(TAG, "httpPost:" + url + " responseCode:" + responseCode);
            if (200 != responseCode) {
                return null;
            }
            String strResponse = null;
            byte[] bytes = readInputStream(con.getInputStream());
            if (bytes != null) {
                strResponse = new String(bytes, ENCODING_UTF_8);
            }
            return strResponse;
        } catch (Throwable e) {
            Logger.w(TAG, "httpPost:" + url + " fail."+ e.getMessage());
        }
        return null;
    }

    public static File download(String url, int timeout, String destPath) {
        try {
//            URL mUrl = new URL(url);
//            HttpURLConnection con = (HttpURLConnection) mUrl.openConnection();
            HttpURLConnection con = getHttpURLConnectionWithProxy(url);
            con.setConnectTimeout(timeout);
            con.setReadTimeout(timeout);
            int responseCode = con.getResponseCode();
            Logger.w(TAG, "download:" + url + " responseCode:" + responseCode);
            if (200 != responseCode) {
                return null;
            }
            File destFile = saveFile(destPath, con.getInputStream());
            return destFile;
        } catch (Throwable e) {
            Logger.w(TAG, "download:" + url + " fail."+ e.getMessage());

        }
        return null;
    }

    private static File saveFile(String destPath, InputStream inputStream) throws IOException {
        File destFile = new File(destPath);
        if (!destFile.getParentFile().exists()) {
            destFile.getParentFile().mkdirs();
        }

        if (destFile.exists()) {
            destFile.delete();
        }
        destFile.createNewFile();
        try (OutputStream fos = new FileOutputStream(destFile)) {
            byte[] buffer = new byte[8 * 1024];
            int len;
            while ((len = inputStream.read(buffer)) > 0) {
                fos.write(buffer, 0, len);
            }
            fos.flush();
        } finally {
            if (inputStream != null) {
                inputStream.close();
            }
        }
        return destFile;
    }



    public static HttpURLConnection getHttpURLConnectionWithProxy(String url) throws IOException {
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
        ByteArrayOutputStream outStream = new ByteArrayOutputStream();
        byte[] buffer = new byte[1024];
        int len = 0;
        while ((len = inStream.read(buffer)) != -1) {
            outStream.write(buffer, 0, len);
        }
        inStream.close();
        return outStream.toByteArray();
    }

    /**
     * parse gmt time to long
     *
     * @param gmtTime likes Thu, 11 Apr 2013 10:20:30 GMT
     * @return -1 represents exception otherwise time in milliseconds
     */
    public static long parseGmtTime(String gmtTime) {
        try {
            return GMT_FORMAT.parse(gmtTime).getTime();
        } catch (Exception e) {
//            e.printStackTrace();
        }
        return -1;
    }

    private static final SimpleDateFormat GMT_FORMAT = new SimpleDateFormat("EEE, d MMM yyyy HH:mm:ss z",
            Locale.ENGLISH);

}
