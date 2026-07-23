package cn.jpush.android.dy;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Base64;

import cn.jpush.android.helper.Logger;


/**
 * Created by Ivanwu on 2017/10/31.
 */

public class JPushExtConfigs {
    private static final String TAG = "JC";
    private static final String CONFIG_NAME = ".push_extConfig";
    /**
     * 大数据插件信息缓存
     */
    private static final String KEY_EXTENSION = StringUtil.decodeBase64("ZXh0LQ==");//"ext-";

    private static SharedPreferences sharedPreferences;

    /**
     * @param type  类型，temp，last，local
     * @param value
     */
    public static void setExtensionConfig(Context cxt, int id, String type, String value) {
        if (sharedPreferences == null) {
            sharedPreferences = cxt.getSharedPreferences(CONFIG_NAME, Context.MODE_PRIVATE);
        }
        try {
            Logger.d(TAG,"s1:"+value);
            value = Base64.encodeToString(value.getBytes(),Base64.NO_WRAP);
            Logger.d(TAG,"s2:"+value);
        } catch (Exception e) {
//            e.printStackTrace();
        }
        SharedPreferences.Editor editor = sharedPreferences.edit();
        editor.putString(KEY_EXTENSION + type + "-" + id, value);
        editor.commit();
    }

    public static String getExtensionConfig(Context cxt, int id, String type) {
        if (sharedPreferences == null) {
            sharedPreferences = cxt.getSharedPreferences(CONFIG_NAME, Context.MODE_PRIVATE);
        }
        String preferencesString = sharedPreferences.getString(KEY_EXTENSION + type + "-" + id, "");
        Logger.d(TAG,"g1:"+preferencesString);
        if (!"".equals(preferencesString)) {
            try {
                preferencesString = new String(Base64.decode(preferencesString.getBytes(),Base64.NO_WRAP));
            } catch (Exception e) {
                Logger.d(TAG,"decrypt plugin failed");
            }
        }
        Logger.d(TAG,"g2:"+preferencesString);
        return preferencesString;
    }

}
