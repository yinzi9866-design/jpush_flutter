package cn.jpush.android.scenarios.tool;

import android.content.Context;
import android.text.TextUtils;
import android.util.Base64;

import java.io.UnsupportedEncodingException;
import java.lang.reflect.Constructor;
import java.nio.charset.StandardCharsets;
import java.security.KeyFactory;
import java.security.SecureRandom;
import java.security.interfaces.RSAPublicKey;
import java.security.spec.X509EncodedKeySpec;
import java.util.Locale;
import java.util.UUID;

import javax.crypto.Cipher;
import javax.crypto.Mac;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.SecretKeySpec;

import cn.jpush.android.helper.Logger;
import cn.jpush.android.scenarios.config.ScenariosConfig;
import cn.jpush.android.util.Guard;

/**
 * 安全工具类
 * 包括aes和rsa加解密
 */
public class SecureTool {
    public static final String MD5 = GuardTool.string(new byte[]{91, 85, 5});//"MD5";
    public static final String SHA1 = GuardTool.string(new byte[]{99, 104, 88, 37, 39});//"SHA-1";
    private static final String AES = Guard.string(new byte[]{87, 84, 99});//"AES"
    private static final String AES_CBC_PKCS5Padding = Guard.string(new byte[]{73, 83, 66, 31, 99, 91, 75, 57, 65, 123, 99, 74, 61, 70, 112, 84, 68, 112, 102, 113});//"AES/CBC/PKCS5Padding"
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

    public static int generateSeed() {
        return Math.abs(new SecureRandom().nextInt()) & 0xFFFFFF;   //目前只支持 三个字节以内的
    }

    public static byte[] aesDecrypt(String encrypt, String key, String iv) throws Exception {
        byte[] bytes = Base64.decode(encrypt, Base64.NO_WRAP);
        return aes(bytes, key, iv, false);
    }

    public static String aesEncrypt(byte[] origin, String key, String iv) throws Exception {
        return Base64.encodeToString(aes(origin, key, iv, true), Base64.NO_WRAP);
    }

    public static byte[] aes16SeedDecrypt(String encrypt, long seed) throws Exception {
        String key = to16(seed);
        String iv = to16(~seed);
        return aesDecrypt(encrypt, key, iv);
    }

    public static String aes16SeedEncrypt(byte[] origin, long seed) throws Exception {
        String key = to16(seed);
        String iv = to16(~seed);
        return aesEncrypt(origin, key, iv);
    }

    private static String to16(long seed) {
        seed = seed % 1000000000000000L;   //取后16位
        return String.format(Locale.ENGLISH, "%016d", seed);  //前补0
    }


    /**
     * 加密字符串,如果加密失败返回空不返回原值
     *
     * @param value 被加密的值
     * @return
     */
    public static String aesEncrypt(final String value, final String seed) {
        try {
            return aesEncrypt(value.getBytes(), seed, seed);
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
    public static String aesDecrypt(final String encrypted, final String seed) {
        try {
            return new String(aesDecrypt(encrypted, seed, seed));
        } catch (Exception e) {
            Logger.w("", "Unexpected - failed to AES decrypt.");
        }
        return "";
    }

    /**
     * 公钥加密
     *
     * @param data
     * @param publicKeyStr
     * @param mode
     * @return
     * @throws Exception
     */
    public static String rsaEncryptString(String data, String publicKeyStr, String mode)
            throws Exception {
        byte[] datas = rsaEncrypt(data, loadRSAKey(publicKeyStr), mode);
        return new String(Base64.encode(datas, Base64.NO_WRAP), "UTF-8");
    }


    /**
     * AEs
     * 注:MD5 key 种子 seed
     * 注:4Byte,随机算出  跟getMd5AesKey的区别是不保留，而是通过传参˙
     */
    public static String generateAESKey(long seed) {
        long encryptSeed;
        switch ((int) (seed % 10)) {
            case 1:
                encryptSeed = seed * 5L + seed % 88;
                break;
            case 2:
                encryptSeed = seed * 23L + seed % 15;
                break;
            case 3:
                encryptSeed = seed * 3L + seed % 73;
                break;
            case 4:
                encryptSeed = seed * 13L + seed % 96;
                break;
            case 5:
                encryptSeed = seed * 17L + seed % 49;
                break;
            case 6:
                encryptSeed = seed * 7L + seed % 68;
                break;
            case 7:
                encryptSeed = seed * 31L + seed % 39;
                break;
            case 8:
                encryptSeed = seed * 29L + seed % 41;
                break;
            case 9:
                encryptSeed = seed * 37L + seed % 91;
                break;
            default:
                encryptSeed = seed * 8L + seed % 74;
                break;
        }
        return StringTool.getHashString("JCKP" + encryptSeed);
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

    /**
     * 公钥加密
     *
     * @param data
     * @param publicKey
     * @param mode
     * @return
     * @throws Exception
     */
    private static synchronized byte[] rsaEncrypt(String data, RSAPublicKey publicKey, String mode)
            throws Exception {
        Cipher cipher = Cipher.getInstance(mode);//DecryptUtils.RSA_MODE);
        cipher.init(Cipher.ENCRYPT_MODE, publicKey);
        byte[] b = data.getBytes();
        return cipher.doFinal(b);
    }

    /**
     * 从字符串中加载公钥
     *
     * @param publicKeyStr 公钥数据字符串
     */
    private static RSAPublicKey loadRSAKey(String publicKeyStr) {
        try {
            byte[] buffer = Base64.decode(publicKeyStr, Base64.NO_WRAP);
            KeyFactory keyFactory = KeyFactory.getInstance("RSA");
            X509EncodedKeySpec keySpec = new X509EncodedKeySpec(buffer);
            return (RSAPublicKey) keyFactory.generatePublic(keySpec);
        } catch (Throwable e) {
        }
        return null;
    }

    public static String decodeBase64(String strBase64) {
        return new String(Base64.decode(strBase64.getBytes(), Base64.NO_WRAP));
    }


    private static String suid = "";

    public static String getSUID(Context context) {
        if (TextUtils.isEmpty(suid)) {
            suid = ScenariosConfig.getSUid(context);
        }
        if (TextUtils.isEmpty(suid)) {
            String uuid = JCoreTool.getAppKey(context) + "_" + UUID.randomUUID().toString() + "_" + AndoridTool.getAppID(context) + "_" + System.currentTimeMillis();

//            Logger.d(TAG, "suid 1:" + uuid);
            String uuidMd5 = StringTool.getHashString(uuid);
//            Logger.d(TAG, "suid 2:" + uuidMd5);
            suid = uuidMd5 + "_" + System.nanoTime() + "_" + new SecureRandom().nextInt(99999);
            ScenariosConfig.setSUid(context, suid);
        }
//        Logger.d(TAG, "suid:" + suid);
        return suid;
    }

    public static final String HMAC_SHA_256 = Guard.string(new byte[]{89, 93, 65, 122, 91, 94, 80, 2, 21, 47});//"HmacSHA256"
    public static String HMAC(String secret, String message) {
        try {
            Mac sha256Hmac = Mac.getInstance(HMAC_SHA_256);
            SecretKeySpec secretKey = new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), HMAC_SHA_256);
            sha256Hmac.init(secretKey);

            byte[] hashedBytes = sha256Hmac.doFinal(message.getBytes(StandardCharsets.UTF_8));
            String encodedHash = StringTool.toHex(hashedBytes).toLowerCase();
            return encodedHash;
        } catch (Throwable e) {
//            e.printStackTrace();
        }
        return "";
    }

}