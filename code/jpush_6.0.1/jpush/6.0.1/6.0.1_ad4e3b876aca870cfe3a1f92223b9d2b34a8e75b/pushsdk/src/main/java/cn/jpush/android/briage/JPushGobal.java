package cn.jpush.android.briage;


import cn.jiguang.internal.JConstants;
import cn.jpush.android.BuildConfig;
import cn.jpush.android.local.JPushConstants;

public class JPushGobal {
    private static final String TAG = "JPushGobal";
    public static int SDK_VERSION_CODE = BuildConfig.VERSION_CODE;
    public static String SDK_VERSION_NAME = BuildConfig.VERSION_NAME;
    public static String BUILD_TYPE_NAME = BuildConfig.BUILD_TYPE_NAME;
    public static String GIT_COMMIT_HASH = BuildConfig.GIT_COMMIT_HASH;
    public static final int BUILD_ID = BuildConfig.Build_ID;
    public static final String SDK_TYPE = "JPUSH";
    public static final String ENCODING_UTF_8 = "UTF-8";
    public static final String HTTP_PRE = "http://";
    public static final String HTTPS_PRE = "https://";

    public static final int JCORE_NEW_THRD_CODE = 238;
    public static final int JCORE_SDK_VERSION_CODE = JConstants.SDK_VERSION_INT;

    public static boolean IN_APP_MSG_TO_USER = false;//in-app msg 点击Deeplink信息是否回调给用户

    /**
     * 允许设置最多的tag数量
     */
    public static final int DEFAULT_MAX_TAGS_NUM = 1000;
    /**
     * 允许设置tag的最大长度(byte)
     */
    public static final int DEFAULT_MAX_TAGS_LENGTH = 7000;

    public static boolean isThirdEnable(){
        try {
            return JPushConstants.THIRD_ENABLE;
        }catch (Throwable t){

        }
        return true;
    }

}
