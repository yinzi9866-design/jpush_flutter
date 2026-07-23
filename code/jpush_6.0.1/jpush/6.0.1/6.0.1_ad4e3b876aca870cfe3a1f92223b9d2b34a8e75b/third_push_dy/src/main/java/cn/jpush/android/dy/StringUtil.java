package cn.jpush.android.dy;


import android.util.Base64;

import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

import cn.jpush.android.helper.Logger;

/**
 * Created by Ivanwu on 2018/5/7.
 */

public class StringUtil {
    private static final String TAG = "SU";
    public static String decodeBase64(String strBase64){
        return new String(Base64.decode(strBase64.getBytes(), Base64.NO_WRAP));
    }
    //缓冲大小
    private static final int BUFFER_LENGTH = 8192;

    private static final char HEX_DIGITS[] = {'0', '1', '2', '3', '4', '5', '6', '7', '8', '9', 'A', 'B', 'C', 'D', 'E', 'F'};



    //md5转化为string类型的字符串
    public static String toHexString(byte[] b) {
        StringBuilder sb = new StringBuilder(b.length * 2);
        for (int i = 0; i < b.length; i++) {
            sb.append(HEX_DIGITS[(b[i] & 0xf0) >>> 4]);
            sb.append(HEX_DIGITS[b[i] & 0x0f]);
        }
        return sb.toString();
    }

    public static String toHash(String source) {
        if (null == source || "".equals(source))
            return null;
        try {
            MessageDigest digest = MessageDigest.getInstance(SecureUtil.MD5);
            digest.update(source.getBytes());
            return toHexString(digest.digest());
        } catch (Throwable e) {
        }
        return null;
    }


    /**
     * 获取文件的MD5值
     *
     * @param filePath
     * @return
     */
    public static String getFileMD5(final String filePath) {
        String sMD5 = "";
        InputStream inputStream = null;
        try {
            inputStream = new FileInputStream(filePath);
            MessageDigest md5 = MessageDigest.getInstance(SecureUtil.MD5);
            int len = 0;
            byte[] buffer = new byte[BUFFER_LENGTH];
            while ((len = inputStream.read(buffer)) != -1) {
                md5.update(buffer, 0, len);
            }

            inputStream.close();
            sMD5 = toHexString(md5.digest());
        } catch (Exception e) {
            //确保输入流关闭
            if (inputStream != null) {
                try {
                    inputStream.close();
                } catch (IOException e1) {
//                    e1.printStackTrace();
                }
            }
//            e.printStackTrace();
        }
        Logger.d(TAG, filePath + "---- m = " + sMD5);

        return sMD5;
    }

}
