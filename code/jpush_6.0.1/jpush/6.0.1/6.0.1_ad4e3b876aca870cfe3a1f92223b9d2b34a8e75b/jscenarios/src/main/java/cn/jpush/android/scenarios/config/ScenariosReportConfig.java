package cn.jpush.android.scenarios.config;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;


public class ScenariosReportConfig {
    private static final String TAG = "ScenariosTagsConfig";
    public static final String NAME = "cn.jpush.scenarios.rt.config";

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

    private static final String KEY_TAGS = "rt";

    private static JSONArray jsonArrayOld = null;

    private static synchronized JSONArray getJSONArray(Context context) {
        if (jsonArrayOld != null) {
            return jsonArrayOld;
        }
        String string = getString(context);
        if (null == string) {
            jsonArrayOld = new JSONArray();
        } else {
            try {
                jsonArrayOld = new JSONArray(string);
            } catch (JSONException e) {
                e.printStackTrace();
                jsonArrayOld = new JSONArray();
            }
        }
        return jsonArrayOld;
    }


    public static synchronized void addJSONArray(Context context, JSONObject values) {
        if (null == jsonArrayOld) {
            getJSONArray(context);
        }
        jsonArrayOld.put(values);

        setString(context);
    }

    public static synchronized JSONObject getJSONObject(Context context) {
        if (null == jsonArrayOld) {
            getJSONArray(context);
        }
        if (jsonArrayOld.length() > 0) {
            return jsonArrayOld.optJSONObject(0);
        }
        return null;
    }

    public static synchronized boolean remove(Context context, JSONObject jsonObject) {
        if (null == jsonArrayOld) {
            getJSONArray(context);
        }
        if (jsonArrayOld.length() > 0) {
            for (int i = 0; i < jsonArrayOld.length(); i++) {
                JSONObject objectOld = jsonArrayOld.optJSONObject(i);
                if (jsonObject == objectOld) {
                    jsonArrayOld.remove(i);
                    setString(context);
                    return true;
                }
            }
        }
        return false;
    }

    private static synchronized void clearJSONArray(Context context) {
        if (null != jsonArrayOld) {
            jsonArrayOld = new JSONArray();
        }
        getSp(context).edit().remove(KEY_TAGS).apply();
    }


    private static String getString(Context context) {
        String string = getSp(context).getString(KEY_TAGS, null);
        return string;
    }

    private static void setString(Context context) {
        String value = jsonArrayOld.toString();
        getSp(context).edit().putString(KEY_TAGS, value).apply();
    }
}
