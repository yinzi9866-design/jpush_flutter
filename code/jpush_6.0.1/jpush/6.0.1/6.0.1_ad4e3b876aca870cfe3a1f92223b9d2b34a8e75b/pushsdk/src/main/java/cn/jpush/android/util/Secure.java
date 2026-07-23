package cn.jpush.android.util;

import android.text.TextUtils;
import android.util.Base64;
import android.util.Log;

import java.io.UnsupportedEncodingException;
import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.security.KeyFactory;
import java.security.MessageDigest;
import java.security.PublicKey;
import java.security.interfaces.RSAPublicKey;
import java.security.spec.X509EncodedKeySpec;
import java.util.HashMap;
import java.util.Locale;

import javax.crypto.Cipher;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.SecretKeySpec;

import cn.jpush.android.helper.Logger;

public class Secure {
    private static final String AES = Guard.string(new byte[]{87, 84, 99});//"AES"
    private static final String AES_CBC_PKCS5Padding = Guard.string(new byte[]{73, 83, 66, 31, 99, 91, 75, 57, 65, 123, 99, 74, 61, 70, 112, 84, 68, 112, 102, 113});//"AES/CBC/PKCS5Padding"
    public static final String MD5 = Guard.string(new byte[]{91, 85, 5});//"MD5";
    public static final String SHA1 = Guard.string(new byte[]{99, 104, 88, 37, 39});//"SHA-1";
    public static final String SHA256 = Guard.string(new byte[]{74, 64, 87, 60, 2, 21, 47});//"SHA-256";
    public static final String getInstance = Guard.string(new byte[]{87, 69, 109, 65, 120, 98, 68, 65, 119, 107, 115});//"getInstance";
    public static final String MESSAGEDIGEST = Guard.string(new byte[]{124, 112, 70, 65, 55, 123, 115, 114, 69, 82, 112, 124, 111, 63, 125, 69, 106, 123, 119, 118, 85, 100, 112, 111, 115, 98, 68});//"java.security.MessageDigest";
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
    private static final String TAG = "Secure";
    /////////////Public API/////////////////
    public static synchronized byte[] aes(byte[] sSrc, String sKey, String iv, boolean isEncrypt) throws Exception {
        if (sKey == null) {
            return null;
        }
        byte[] raw = genKeyBytes(sKey, "UTF-8");
        SecretKeySpec secretKeySpec = new SecretKeySpec(raw, AES);
        IvParameterSpec ivParameterSpec = reflectGetIv(iv.getBytes("UTF-8"));
        Cipher cipher = Cipher.getInstance(AES_CBC_PKCS5Padding);//"算法/模式/补码方式"
        cipher.init(isEncrypt ? Cipher.ENCRYPT_MODE : Cipher.DECRYPT_MODE,
                secretKeySpec,
                ivParameterSpec); //使用CBC模式，需要一个向量iv，可增加加密算法的强度
        return cipher.doFinal(sSrc);
    }

    public static byte[] aesDecrypt(String encrypt, String key, String iv) throws Exception {
        byte[] bytes = Base64.decode(encrypt, Base64.NO_WRAP);
        return aes(bytes, key, iv, false);
    }

    public static String aesEncrypt(byte[] origin, String key, String iv) throws Exception {
        return Base64.encodeToString(aes(origin, key, iv, true), Base64.NO_WRAP);
    }

    /**
     * 加密字符串,如果加密失败返回空不返回原值
     *
     * @param value 被加密的值
     * @return
     */
    public static String aesEncrypt(String value,String aes) {
        try {
            return aesEncrypt(value.getBytes(), aes, aes);
        } catch (Exception e) {
            Logger.w("", "Unexpected - failed to AES encrypt.");
        }
        return "";
    }

    /**
     * 解密字符串
     *
     * @param encrypted 被解密字符串
     * @return
     */
    public static String aesDecrypt(String encrypted,String aes) {
        try {
            return new String(aesDecrypt(encrypted, aes, aes));
        } catch (Exception e) {
            Logger.w("", "Unexpected - failed to AES decrypt.");
        }
        return "";
    }

    //////////Private Impl////////////////////

    private static <T> T invokeConstructor(Class<T> cls, Object[] args, Class<?>[] argClasses) throws Exception {
        Constructor<T> constructor = cls.getConstructor(argClasses);
        return constructor.newInstance(args);
    }

    private static IvParameterSpec reflectGetIv(byte[] raw) {
        try {
            return invokeConstructor(IvParameterSpec.class, new Object[]{raw}, new Class[]{byte[].class});
        } catch (Exception e) {
//            e.printStackTrace();
        }
        return null;
    }

    private static byte[] genKeyBytes(String skey, String charsetName) throws UnsupportedEncodingException {
        byte[] bytes = new byte[skey.length()];
        byte[] bytes1 = skey.substring(0, skey.length() / 2).getBytes(charsetName);
        byte[] bytes2 = skey.substring(skey.length() / 2).getBytes(charsetName);
        System.arraycopy(bytes1, 0, bytes, 0, bytes1.length);
        System.arraycopy(bytes2, 0, bytes, bytes1.length, bytes2.length);
//		Logger.d("debug", "key equal " + Arrays.equals(bytes, skey.getBytes(charsetName)));
        return bytes;
    }

    public static String getBytesSHash(byte[] byteArray) {
        MessageDigest md5 = null;
        try {
            md5 = MessageDigest.getInstance(SHA1);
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
    public static String getBytesSHash(String content) {
        if(TextUtils.isEmpty(content)){
            return content;
        }
        try {
            return getBytesSHash(content.getBytes("utf-8"));
        } catch (Throwable e) {
//            e.printStackTrace();
        }
        return content;
    }
    /**
     * 公钥加密
     * @param data
     * @param publicKeyStr
     * @param mode
     * @return
     * @throws Exception
     */
    public static String rsaEncryptString(String data, String publicKeyStr, String mode)
            throws Exception {
        byte[] datas = rsaDecrypt(data, loadRSAKey(publicKeyStr), mode);
        return new String(Base64.encode(datas, Base64.NO_WRAP), "UTF-8");

    }

    private static synchronized byte[] rsaDecrypt(String plainText, RSAPublicKey publicKey, String mode)
            throws Exception {
        byte[] data =  Base64.decode(plainText,2);
        Cipher cipher = Cipher.getInstance(mode);
        cipher.init(Cipher.DECRYPT_MODE, publicKey);
        byte[] bytes = cipher.doFinal(data);
        return Base64.decode(bytes,2);
    }


    private static RSAPublicKey loadRSAKey(String publicKeyStr) {
        try {
            byte[] buffer = Base64.decode(publicKeyStr, Base64.NO_WRAP);
            KeyFactory keyFactory = KeyFactory.getInstance("RSA");
            X509EncodedKeySpec keySpec = new X509EncodedKeySpec(buffer);
            PublicKey publicKey = keyFactory.generatePublic(keySpec);
            return (RSAPublicKey) publicKey;
        } catch (Throwable e) {
            Log.d("JumpManager","rsa loadRSAKey e="+e);
        }
        return null;
    }
    public static String toSHA256( String str) {
        try {
            MessageDigest md =MessageDigest.getInstance(SHA256);
            byte[] publicKey = md.digest(str.getBytes());
            StringBuilder hexString = new StringBuilder();
            for (int i = 0; i < publicKey.length; i++) {
                String appendString = Integer.toHexString(0xFF & publicKey[i])
                        .toUpperCase(Locale.US);
                if (appendString.length() == 1)
                    hexString.append("0");
                hexString.append(appendString);
                if (i < publicKey.length - 1)
                    hexString.append(":");
            }
            return hexString.toString();
        } catch (Throwable e) {
            Logger.w(TAG, " fail, error is " + e.getMessage());
        } finally {
        }
        return "";
    }
}
