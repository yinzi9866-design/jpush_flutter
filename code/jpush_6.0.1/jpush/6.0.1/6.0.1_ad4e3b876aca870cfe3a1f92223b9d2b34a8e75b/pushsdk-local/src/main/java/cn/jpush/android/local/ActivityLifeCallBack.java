package cn.jpush.android.local;

import android.annotation.TargetApi;
import android.app.Activity;
import android.app.Application;
import android.os.Build;
import android.os.Bundle;
import android.text.TextUtils;

import cn.jpush.android.helper.Logger;


@TargetApi(Build.VERSION_CODES.ICE_CREAM_SANDWICH)
public class ActivityLifeCallBack implements Application.ActivityLifecycleCallbacks {
    private static final String TAG = "ActivityLifeCallBack";
    public static int activityTaskCount = 0;
    private String lastActivity = "";
    @Override
    public void onActivityCreated(Activity activity, Bundle savedInstanceState) {
    }

    @Override
    public void onActivityStarted(Activity activity) {
        ActionHelper.getInstance().onActivityLifeCallback(activity, "started");
        if (activityTaskCount == 0) {
            Logger.d(TAG, "is Foreground");
            if (activity != null) {
                JPushConstants.changeForegroudStat(activity.getApplicationContext(), true);
            }
        }
        activityTaskCount++;
        lastActivity = activity.getClass().getCanonicalName();
    }

    @Override
    public void onActivityResumed(Activity activity) {
        ActionHelper.getInstance().onActivityLifeCallback(activity, "resumed");
    }

    @Override
    public void onActivityPaused(Activity activity) {
        ActionHelper.getInstance().onActivityLifeCallback(activity, "paused");
    }

    @Override
    public void onActivityStopped(Activity activity) {
        ActionHelper.getInstance().onActivityLifeCallback(activity, "stopped");
        if (activityTaskCount > 0) {
            activityTaskCount--;
        }
        if (activityTaskCount == 0 && activity != null) {
            if (TextUtils.equals(lastActivity, activity.getClass().getCanonicalName())) {
                Logger.d(TAG,"is not Foreground");
                JPushConstants.changeForegroudStat(activity.getApplicationContext(), false);
            } else {
                activityTaskCount++;
            }
        }
    }

    @Override
    public void onActivitySaveInstanceState(Activity activity, Bundle outState) {
    }


    @Override
    public void onActivityDestroyed(Activity activity) {
        ActionHelper.getInstance().onActivityLifeCallback(activity, "destroyed");
    }
    private static class SingletonHolder {
        private static final ActivityLifeCallBack INSTANCE = new ActivityLifeCallBack();
    }

    public static ActivityLifeCallBack getInstance() {
        return SingletonHolder.INSTANCE;
    }

    private ActivityLifeCallBack() {
    }
}
