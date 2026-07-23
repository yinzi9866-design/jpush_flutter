package cn.jpush.android.statistic;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;

import java.util.HashMap;
import java.util.Map;

/**
 * jiguang longc
 * 2021/9/6
 * Description:save api called count
 */
public class StatisticsSp {
    private SharedPreferences mSharedPreferences;
    private static final String SP_NAME = "cn.jpush.statistics";
    private SharedPreferences.Editor mEdit;
    public StatisticsSp(Context context) {
        mSharedPreferences = context.getSharedPreferences(SP_NAME, Context.MODE_PRIVATE);
        mEdit = mSharedPreferences.edit();
    }

    @SuppressLint("CommitPrefEdits")
    public void save(String key) {
        int mLastCount = mSharedPreferences.getInt(key, 0);
        mEdit.putInt(key, mLastCount + 1);
        mEdit.apply();
    }

    public Map<String, Integer> getAllStatistics() {
        return  (Map<String, Integer>)mSharedPreferences.getAll();
    }

    public void clearAllData() {
        mEdit.clear();
        mEdit.apply();
    }
}
