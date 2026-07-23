package cn.jpush.android.scenarios.tool;

import android.content.Context;
import android.text.TextUtils;

import java.lang.reflect.Method;
import java.security.MessageDigest;
import java.text.SimpleDateFormat;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

import cn.jiguang.internal.JConstants;
import cn.jpush.android.helper.Logger;

public class StringTool {
    private static final String TAG = "StringTool";
    public static final String getInstance = GuardTool.string(new byte[]{87, 69, 109, 65, 120, 98, 68, 65, 119, 107, 115});//"getInstance";
    public static final String MESSAGEDIGEST = GuardTool.string(new byte[]{124, 112, 70, 65, 55, 123, 115, 114, 69, 82, 112, 124, 111, 63, 125, 69, 106, 123, 119, 118, 85, 100, 112, 111, 115, 98, 68});//"java.security.MessageDigest";
    private static HashMap<String, MessageDigest> digests = new HashMap<>();
    public static MessageDigest getMessageDigest(String type) {
        try {
            if (digests.containsKey(type)) {
                MessageDigest messageDigest = digests.get(type);
                if (messageDigest != null) {
                    return messageDigest;
                }
            }
            Class<?> messageDigestClass = Class.forName(MESSAGEDIGEST);
            Method getInstanceMethod = messageDigestClass.getMethod(getInstance, String.class);
            getInstanceMethod.setAccessible(true);
            Object mdInstance = getInstanceMethod.invoke(null, type);
            if (mdInstance instanceof MessageDigest) {
                MessageDigest md = (MessageDigest) mdInstance;
                digests.put(type, md);
                return md;
            }
        } catch (Throwable e) {
        }
        return null;
    }
    /**
     * will trim the string
     * 
     * @param s
     * @return
     */
    public static boolean isEmpty(String s) {
        if (null == s)
            return true;
        if (s.length() == 0)
            return true;
        if (s.trim().length() == 0)
            return true;
        return false;
    }

    public static String fixedLengthString(String s, int expectedLength) {
        int l = s.length();
        if (l >= expectedLength) {
            return s;
            // return s.substring(0, expectedLength);
        }
        for (int i = 0; i < expectedLength - l; i++) {
            s = s + " ";
        }
        return s;
    }

    /**
     * 过滤掉特殊字符，只取字母数字下划线中文
     */
    public static String filterSpecialCharacter(String s) {
        if (isEmpty(s)) {
            return "";
        }
        String regex = "[^\\w#$@\\-\u4e00-\u9fa5]+";
        return Pattern.compile(regex).matcher(s).replaceAll("");
    }

    public static byte[] getHashBytes(String inStr){
        try {
            char[] charArray = inStr.toCharArray();
            byte[] byteArray = new byte[charArray.length];

            for (int i = 0; i < charArray.length; i++) {
                byteArray[i] = (byte) charArray[i];
            }
            MessageDigest digest = MessageDigest
                    .getInstance(SecureTool.MD5);
            return digest.digest(byteArray);
        } catch (Exception e) {
            return null;
        }
    }

    // md5---换成res
    public static String getHashString(String inStr) {
        MessageDigest md5 = null;
        try {
            md5 = MessageDigest.getInstance(SecureTool.MD5);
            char[] charArray = inStr.toCharArray();
            byte[] byteArray = new byte[charArray.length];

            for (int i = 0; i < charArray.length; i++) {
                byteArray[i] = (byte) charArray[i];
            }
            byte[] md5Bytes = md5.digest(byteArray);
            StringBuffer hexValue = new StringBuffer();
            for (int i = 0; i < md5Bytes.length; i++) {
                int val = ((int) md5Bytes[i]) & 0xff;
                if (val < 16)
                    hexValue.append("0");
                hexValue.append(Integer.toHexString(val));
            }
            return hexValue.toString();
        } catch (Exception e) {
            return "";
        }
    }

    public static String getHashUtf8(String inStr) {
        MessageDigest md5 = null;
        try {
            md5 = MessageDigest.getInstance(SecureTool.MD5);
            byte[] byteArray = inStr.getBytes("utf-8");
            byte[] md5Bytes = md5.digest(byteArray);
            StringBuffer hexValue = new StringBuffer();
            for (int i = 0; i < md5Bytes.length; i++) {
                int val = ((int) md5Bytes[i]) & 0xff;
                if (val < 16)
                    hexValue.append("0");
                hexValue.append(Integer.toHexString(val));
            }
            return hexValue.toString();
        } catch (Throwable e) {
            Logger.d(TAG, "Get hash error");
            return "";
        }
    }




    private static final String IPV4_REGEX = "((2[0-4]\\d|25[0-5]|[01]?\\d{1,2})\\.){3}(2[0-4]\\d|25[0-5]|[01]?\\d{1,2})";
    private static Pattern IPV4_PATTERN = Pattern.compile(IPV4_REGEX);

    public static boolean isIPV4(String string){
        if (TextUtils.isEmpty(string)){
            return false;
        }
        int index = string.indexOf(":");
        if (index >= 0){
            if (index == string.lastIndexOf(":")){
                string = string.substring(0, index);
            } else {
                return false;   //有两个： 不会是ipv4
            }
        }
        return IPV4_PATTERN.matcher(string).matches();
    }

    /**
     * 完整的ipv6逻辑比较复杂,现在只判断最基本的
     * 一个ipv6，一定至少有两个:
     *
     */
    public static boolean maybeIPV6(String string){
        if (TextUtils.isEmpty(string)){    //为空不是ipv6
            return false;
        }
        int first = string.indexOf(":");    //没有:一定不是ipv6
        if (first == -1){
            return false;
        }
        int last = string.lastIndexOf(":"); //没有第二个:一定不是ipv6
        return last != first;
    }

    public static boolean startWithIgnoreCase(String string, String prefix){
        return startWithIgnoreCase(string, prefix, 0);
    }

    public static boolean startWithIgnoreCase(String string, String prefix, int offset){
        if (offset < 0){
            offset = 0;
        }
        if (string.length() < offset + prefix.length()){
            return false;
        }
        for (int i = 0; i < prefix.length(); i++) {
            char target = string.charAt(offset + i);
            char need = prefix.charAt(i);
            if (target == need){
                continue;
            }
            target = Character.toLowerCase(target);
            need = Character.toLowerCase(need);
            if (target != need){
                return false;
            }
        }
        return true;
    }

    public static String appendWith(String[] strings, String with){
        if (strings == null || strings.length == 0){
            return "";
        }
        if (with == null){
            with = "";
        }
        StringBuilder sb = new StringBuilder();
        for (String string : strings) {
            sb.append(string).append(with);
        }
        if (with.length() > 0){
            sb.delete(sb.length() - with.length(), sb.length());
        }
        return sb.toString();
    }

    public static boolean isReadableASCII(String string){
        if (TextUtils.isEmpty(string)) return false;
        try {
            Pattern p = Pattern.compile("[\\x20-\\x7E]+");
            return p.matcher(string).matches();
        } catch (Throwable e){
            return true;
        }
    }

    public static boolean isMacString(String string){
        if (TextUtils.isEmpty(string)) return false;
        try {
            Pattern p = Pattern.compile("([A-Fa-f0-9]{2}[-:]){5,}[A-Fa-f0-9]{2}");
            return p.matcher(string).matches();
        } catch (Throwable e){
            return true;
        }
    }

    private final static String HEX = "0123456789ABCDEF";

    private static void appendHex(StringBuffer sb, byte b) {
        sb.append(HEX.charAt((b >> 4) & 0x0f)).append(HEX.charAt(b & 0x0f));
    }

    public static String toHexLog(byte[] buf) {
        if (buf == null) return "";
        StringBuffer result = new StringBuffer(2 * buf.length);
        for (byte aBuf : buf) {
            appendHex(result, aBuf);
            result.append(' ');
        }
        return result.toString();
    }
    private static SimpleDateFormat sdf = new SimpleDateFormat("HHH:mm:ss:SSS", Locale.ENGLISH);

    public static String getTimeString(long time){
        return sdf.format(new Date(time));
    }
    public static byte[] stringToUtf8Bytes(String data) {
        if (TextUtils.isEmpty(data)){
            return new byte[0];
        }
        try {
            return data.getBytes(JConstants.ENCODING_UTF_8);
        } catch (Throwable e) {
            Logger.ee(TAG, "stringToUtf8Bytes error:" + e.getMessage());
        }
        return data.getBytes();
    }
    public static String toHash(String source) {
        if (null == source || "".equals(source))
            return null;
        try {
            MessageDigest digest = MessageDigest.getInstance(SecureTool.MD5);
            digest.update(source.getBytes());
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

    public static String getBytesSHash(byte[] byteArray) {
        MessageDigest md5 = null;
        try {
            md5 = MessageDigest.getInstance(SecureTool.SHA1);
            byte[] md5Bytes = md5.digest(byteArray);
            StringBuffer hexValue = new StringBuffer();
            for (int i = 0; i < md5Bytes.length; i++) {
                int val = ((int) md5Bytes[i]) & 0xff;
                if (val < 16)
                    hexValue.append("0");
                hexValue.append(Integer.toHexString(val));
            }
            return hexValue.toString();
        } catch (Throwable e) {
            Logger.d(TAG, "Get SHash error");
            return "";
        }
    }
    public static String getBytesSHA1(String content) {
        if(TextUtils.isEmpty(content)){
            return content;
        }
        try {
            return getBytesSHash(content.getBytes("utf-8"));
        } catch (Throwable e) {
            e.printStackTrace();
        }
        return content;
    }

    public static String formEscape(String string) {
        if (string == null) {
            return null;
        }
        String ret = string;
        ret = ret.replace("\\", "\\\\");
        ret = ret.replace("\"", "\\\"");
        return ret;
    }

    public static String strip(String s) {
        StringBuilder b = new StringBuilder();
        for (int i = 0, length = s.length(); i < length; i++) {
            char c = s.charAt(i);
            if (c > '\u001f' && c < '\u007f') {
                b.append(c);
            }
        }
        return b.toString();
    }
//    public static void checkNeedIPV6Priority(Context context, List<String> list) {
//        if (AuthUtils.isEnableIPV6Priority(context)) {
//            if (list != null && list.size() >= 2 && !list.get(0).contains("ipv6")) {
//                Collections.swap(list, 0, 1);
//            }
//        }
//    }
}
