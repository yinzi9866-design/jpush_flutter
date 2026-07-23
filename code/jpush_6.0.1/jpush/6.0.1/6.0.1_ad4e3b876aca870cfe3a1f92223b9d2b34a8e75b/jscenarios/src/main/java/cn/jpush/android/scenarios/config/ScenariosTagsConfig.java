package cn.jpush.android.scenarios.config;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.LinkedHashSet;
import java.util.Set;

public class ScenariosTagsConfig {
    private static final String TAG = "ScenariosTagsConfig";
    public static final String NAME = "cn.jpush.scenarios.ts.config";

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

    private static final String KEY_TAGS = "ts";

    public static Set<String> getTags(Context context) {
        return getSp(context).getStringSet(KEY_TAGS, new LinkedHashSet<String>());
    }

    public static void setTags(Context context, Set<String> values) {
        getSp(context).edit().putStringSet(KEY_TAGS, values).apply();
    }


    private static final String KEY_STATE = "se";

    public static int getState(Context context, int v) {
       return getSp(context).getInt(KEY_STATE, v);
    }

    public static void setState(Context context, int v) {
        getSp(context).edit().putInt(KEY_STATE, v).apply();
    }

    private static final String KEY_FENCE_COUNT = "fct";

    public static int getFenceCount(Context context, int v) {
       return getSp(context).getInt(KEY_FENCE_COUNT, v);
    }

    public static void setFenceCount(Context context, int v) {
        getSp(context).edit().putInt(KEY_FENCE_COUNT, v).apply();
    }

    private static final String KEY_FENCE_COUNT_APPID = "fcta";

    public static int getFenceCountAppid(Context context, int v) {
       return getSp(context).getInt(KEY_FENCE_COUNT_APPID, v);
    }

    public static void setFenceCountAppid(Context context, int v) {
        getSp(context).edit().putInt(KEY_FENCE_COUNT_APPID, v).apply();
    }
}
