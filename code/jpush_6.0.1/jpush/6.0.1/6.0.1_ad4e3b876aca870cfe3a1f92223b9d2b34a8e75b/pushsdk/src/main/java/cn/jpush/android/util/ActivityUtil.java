package cn.jpush.android.util;

import android.app.Activity;
import android.os.Bundle;

import java.lang.ref.WeakReference;


public class ActivityUtil {
    private static final String TAG = "ActivityUtil";
    private static WeakReference<Activity> mCurrentActivity;
    public static void onActivityCreated(Activity activity, Bundle savedInstanceState) {
    }

    public static void onActivityStarted(Activity activity) {
    }

    public static void onActivityResumed(Activity activity) {
        if (activity == null) {
            return;
        }
        mCurrentActivity = new WeakReference<>(activity);
    }

    public static void onActivityPaused(Activity activity) {
        if (activity == null) {
            return;
        }
        if (mCurrentActivity != null && mCurrentActivity.get() == activity) {
            mCurrentActivity.clear();
        }
    }

    public static void onActivityStopped(Activity activity) {
    }

    public static void onActivitySaveInstanceState(Activity activity, Bundle outState) {
    }

    public static void onActivityDestroyed(Activity activity) {
    }

    public static Activity getCurrentActivity() {
        return mCurrentActivity != null ? mCurrentActivity.get() : null;
    }
}
