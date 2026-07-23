package cn.jpush.android.inapp.listener;

import android.app.Activity;
import android.content.Context;
import android.os.Bundle;
import android.text.TextUtils;

import java.lang.ref.WeakReference;
import java.util.concurrent.atomic.AtomicLong;

import cn.jpush.android.helper.Logger;
import cn.jpush.android.inapp.InAppManager;
import cn.jpush.android.local.JPushConstants;
import cn.jpush.android.util.AndroidUtil;

public class InAppLifeListener {
    private static final String TAG = "InAppLifeListener";

    private static int activityTaskCount = 0;
    private static WeakReference<Activity> mWeakActivity;
    private static String gLatestActivityName = "";
    private String mLastPkg;
    //最近一次进入前台的时间
    private static AtomicLong latestChangeToForeTime = new AtomicLong(System.currentTimeMillis());

    public static long getLatestChangeToForeTime() {
        return latestChangeToForeTime.get();
    }

    public static Activity getActivity(Context context) {
        return getActivityInternal(context);
    }

    private static Activity getActivityInternal(Context context) {

        try {
            //强引用释放，使用尝试使用弱引用Activity
            if (mWeakActivity != null) {
                Logger.d(TAG, "mActivity is null, try to user weakActivity: " + mWeakActivity);
                Activity activity = mWeakActivity.get();
                if (activity != null && !activity.isFinishing()) {
                    Logger.dd(TAG, "use weak activity, " + mWeakActivity.get().getLocalClassName());
                    return activity;
                }
            }

            //最后使用兜底方式activity，framework层获取，需要检测本地监听是否注册，
            // 未注册需要补注册监听，因为消息展示出来，页面切换停止消息需要依赖生命周期去释放资源
            Activity activity = AndroidUtil.getCurrentActivity(context);
            if (activity != null && !activity.isFinishing()) {
                Logger.dd(TAG, "use current stack activity, " + activity.getLocalClassName());
                //将获取到的Activity用弱引入保存，减少下次使用再重新获取。
                mWeakActivity = new WeakReference<>(activity);
            }

        } catch (Throwable t) {
            Logger.w(TAG, "getActivityInternal error, " + t.getMessage());
        }

        return null;
    }

    public void setActivity(Activity activity) {
        mWeakActivity = new WeakReference<>(activity);
    }

    public void onActivityCreated(Activity activity, Bundle savedInstanceState) {

    }

    public void onActivityStarted(Activity activity) {
        if (activity == null) {
            Logger.w(TAG, "onActivityStarted activity is null");
            return;
        }
        try {
            String currentActivity = activity.getClass().getName();
            Logger.d(TAG, "[onActivityStarted], gLatestActivityName: " + gLatestActivityName
                    + ", activityTaskCount: " + activityTaskCount + " currentActivity: " + currentActivity);

            setActivity(activity);

            Context context = JPushConstants.getAppContext(activity);
            String currentPkg = context.getPackageName();
            Logger.d(TAG, "mLastPkg=" + mLastPkg + " currentPkg=" + currentPkg);

            if (activityTaskCount == 0) {
                Logger.d(TAG, "is foreground, change foreground state");
                latestChangeToForeTime.set(System.currentTimeMillis());

                int userActiveType = 1;
//                if (AndroidUtil.isTranslucentNotitleTheme(activity)) {
//                    userActiveType = 2;
//                }
                InAppManager.getInstance().onTargetChange(context, userActiveType == 1, currentActivity);
                //当前页面不一致且包名一致,判定为用户打的是同一个应用新页面,则需要弹出应用内消息
            } else if (!TextUtils.equals(currentActivity, gLatestActivityName) && TextUtils.equals(currentPkg, mLastPkg)) {
                Logger.d(TAG, "use enter new activity,show inapp message");
                InAppManager.getInstance().onTargetChange(context, true, currentActivity);
            }
            gLatestActivityName = currentActivity;//记录最后一次activity类名
            mLastPkg = currentPkg;
            activityTaskCount++;
        } catch (Throwable t) {
            Logger.w(TAG, "onActivityStarted error, " + t.getMessage());
        }
    }

    public void onActivityResumed(Activity activity) {
        setActivity(activity);
        /*if(null != activity) {
            NotifyInAppManager.getInstance().onActivityResume(activity.getApplicationContext(),
            activity.getClass().getCanonicalName());
        }*/
    }

    public void onActivityPaused(Activity activity) {
        if (null == activity || (mWeakActivity != null && mWeakActivity.get() == null)) {
            Logger.w(TAG, "onActivityPaused activity is null");
            return;
        }
        try {
            if (mWeakActivity != null && mWeakActivity.get() == activity) {
                mWeakActivity = new WeakReference<>(null);
            }
        } catch (Throwable t) {
            Logger.w(TAG, " onActivityDestroyed error, " + t.getMessage());
        }
    }

    public void onActivityStopped(Activity activity) {
        if (null == activity) {
            Logger.w(TAG, "onActivityStopped activity is null");
            return;
        }
        try {
            String curClsName = activity.getClass().getName();
            Logger.d(TAG, "[onActivityStopped], curClzName: " + curClsName
                    + ", latestCurClzName: " + gLatestActivityName + ", activityTaskCount: " + activityTaskCount);
            InAppManager.getInstance().onActivityDestroy(activity.getApplicationContext(), curClsName);
            if (activityTaskCount > 0) {
                activityTaskCount--;
            }
            if (activityTaskCount == 0) {
                if (gLatestActivityName.equals(curClsName)) {
//                    Logger.d(TAG, "is not Foreground, change to foreground state");
//                    InAppManager.getInstance().onTargetChange(context, false, curClsName);
                } else {
                    //该情况为存在在未初始化生命周期前，已经有activity生成。此处为避免前后台误判，补回一个计数
                    activityTaskCount++;
                }
            }
        } catch (Throwable t) {
            Logger.w(TAG, "onActivityStopped error, " + t.getMessage());
        }
    }


    public void onActivityDestroyed(Activity activity) {
        Logger.d(TAG, "[onActivityDestroyed]");
        if (activity == null) {
            Logger.w(TAG, "onActivityDestroyed activity is null");
            return;
        }

        try {
            InAppManager.getInstance().onActivityDestroy(activity.getApplicationContext(),
                    activity.getClass().getCanonicalName());
        } catch (Throwable t) {
            Logger.w(TAG, "onActivityDestroyed error, " + t.getMessage());
        }
    }
}
