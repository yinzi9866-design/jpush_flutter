package cn.jpush.android.scenarios.config;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.LinkedHashSet;
import java.util.Set;

public class ScenariosConfig {
    private static final String TAG = "ScenariosConfig";
    public static final String NAME = "cn.jpush.scenarios.config";

    private static SharedPreferences sharedPreferences;

    private static void init(Context context) {
        sharedPreferences = context.getSharedPreferences(NAME, Context.MODE_PRIVATE);
    }

    private static SharedPreferences getSp(Context context) {
        if (sharedPreferences == null) {
            init(context);
        }
        return sharedPreferences;
    }

    private static final String KEY_FENCE_INFO = "fi_";

    public static String getFenceIdInfo(Context context, String fenceId) {
        return getSp(context).getString(KEY_FENCE_INFO + fenceId, "{}");
    }

    public static void setFenceIdInfo(Context context, String fenceId, String info) {
        getSp(context).edit().putString(KEY_FENCE_INFO + fenceId, info).apply();
    }


    private static final String KEY_INIT = "it_";

    public static boolean getInIt(Context context, boolean v) {
        return getSp(context).getBoolean(KEY_INIT, v);
    }

    public static void setInIt(Context context, boolean v) {
        getSp(context).edit().putBoolean(KEY_INIT, v).apply();
    }



    private static final String KEY_SUID = "s_i";

    public static String getSUid(Context context) {
        return getSp(context).getString(KEY_SUID, "");
    }

    public static void setSUid(Context context, String suid) {
        getSp(context).edit().putString(KEY_SUID, suid).apply();
    }

}
