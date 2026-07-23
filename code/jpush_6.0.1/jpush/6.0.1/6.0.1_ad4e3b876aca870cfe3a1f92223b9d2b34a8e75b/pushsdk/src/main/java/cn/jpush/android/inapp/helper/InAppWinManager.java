package cn.jpush.android.inapp.helper;

import android.app.Activity;
import android.content.Context;
import android.content.res.Resources;
import android.graphics.PixelFormat;
import android.text.TextUtils;
import android.view.View;
import android.view.WindowManager;

import cn.jpush.android.helper.Logger;
import cn.jpush.android.inapp.model.InAppLayoutConf;
import cn.jpush.android.inapp.warpper.BaseInAppWrapper;

public class InAppWinManager {

    private static final String TAG = "InAppWinManager";

    private boolean mIsDisplayed = false;
    private String mActivityName = "";
    private WindowManager mWindowManager;

    /**
     * 消息展示 window manager add view
     *
     * @param context 如果非系统alert这个context为Activity，系统alert为application Context
     * @param wrapper
     * @return
     */
    public boolean show(Context context, BaseInAppWrapper wrapper) {
        try {
            mActivityName = "";
            if (wrapper == null){
                Logger.w(TAG, "notify inapp show failed, wrapper is null");
                return false;
            }
            InAppLayoutConf config = wrapper.getInAppLayoutConf();
            View view = wrapper.getDialogView();
            if (view == null) {
                Logger.w(TAG, "notify inapp show failed, wbView is null");
                return false;
            }

            mWindowManager = getWindowManager(context);
            if (context instanceof Activity) {
                //这里获取ativity类型主要为了在Activity destroy时，对in app进行释放
                mActivityName = context.getClass().getCanonicalName();
                //消息构建展示完，立即将Activity context 转换为 application context
                context = context.getApplicationContext();
            }
            if (null == mWindowManager) {
                Logger.w(TAG, "notify inapp show failed, wm is null");
                return false;
            }

            WindowManager.LayoutParams params = getLayoutParams(context, config);
            if (params == null) {
                Logger.w(TAG, "notify inapp show failed, layout param is null");
                return false;
            }

            mWindowManager.addView(view, params);
            //添加动画
            wrapper.startViewAnimation();

            mIsDisplayed = true;//曝光成功

            return true;
        } catch (Throwable t) {
            Logger.w(TAG, "notify inapp show failed, " + t.getMessage());
        }

        return false;
    }

    /**
     * 非系统方式显示，并且展示in app页面释放时，则对in app进行释放
     * 是否与曝光所属同一个Activity
     *
     * @param activityName
     * @return
     */
    public boolean checkShouldDestroy(String activityName) {
        Logger.d(TAG, "[checkShouldDestroy], showActivityName: " + mActivityName + ", curActivityName: " + activityName);
        return TextUtils.equals(activityName, mActivityName);
    }

    /**
     * 消息是否已经展示
     *
     * @param wrapper
     * @return
     */
    public boolean isDisplayed(BaseInAppWrapper wrapper) {
        if (null != wrapper && wrapper.getDialogView() != null) {
            boolean isDisplayed = wrapper.getDialogView().isShown();
            Logger.d(TAG, "webview is displayed, status: " + isDisplayed + ", isDisplayed: " + mIsDisplayed);
            return isDisplayed && mIsDisplayed;
        }

        return false;
    }

    public boolean isInflated(BaseInAppWrapper wrapper) {
        return null != wrapper && wrapper.getDialogView() != null;
    }

    /**
     * 销毁消息对象
     *
     * @param context
     * @param wrapper
     */
    public void destroy(final Context context, BaseInAppWrapper wrapper) {
        try {
            if (null == wrapper || null == context) {
                Logger.w(TAG, "destroy param is null, wrapper: " + wrapper);
                return;
            }

            View webView = wrapper.getDialogView();
            if (webView != null) {
                if (null != mWindowManager && isDisplayed(wrapper)) {
                    mWindowManager.removeViewImmediate(webView);
                    mIsDisplayed = false;
                    Logger.d(TAG, "[destroy] - window manager removeViewImmediate view succeed.");
                }

                wrapper.release();
            }
            mActivityName = "";
        } catch (Throwable ex) {
            Logger.w(TAG, "notify inapp destroy failed, " + ex.getMessage());
        }
    }

    private WindowManager.LayoutParams getLayoutParams(Context context, InAppLayoutConf layoutConfig) {

        try {
            if (null != layoutConfig && null != context) {
                //FLAG_ALT_FOCUSABLE_IM 弹出浮动窗口，不影响输入法
                // FLAG_NOT_TOUCH_MODAL 不耽误其他事件，不设置会无法响应返回物理键
                int flags = layoutConfig.windowFlag()
                        | WindowManager.LayoutParams.FLAG_ALT_FOCUSABLE_IM
                        | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
                        | WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE;
                int type = WindowManager.LayoutParams.TYPE_APPLICATION_ATTACHED_DIALOG;
                WindowManager.LayoutParams layoutParams = new WindowManager.LayoutParams(
                        layoutConfig.windowWidth(),
                        layoutConfig.windowHeight(),
                        type,
                        flags, PixelFormat.TRANSLUCENT);

                layoutParams.x = 0;
                layoutParams.y = getStatusBarHeight(context);//距上边缘或下边缘高度

                layoutParams.dimAmount = 0.3F;
                layoutParams.gravity = layoutConfig.viewWindowGravity();
                layoutParams.windowAnimations = 0;

                return layoutParams;
            }
        } catch (Throwable ex) {
            Logger.w(TAG, "[getLayoutParams] error." + ex.getMessage());
        }
        return null;
    }

    private WindowManager getWindowManager(Context context) {
        if (null == context) {
            Logger.w(TAG, "getWindowManager context is null");
            return null;
        }

        return (WindowManager) context.getSystemService(Context.WINDOW_SERVICE);
    }

    /**
     * 获取状态栏高度
     *
     * @param context
     * @return
     */
    public static int getStatusBarHeight(Context context) {
        int height = 48;//保底默认状态栏高度
        try {
            if (context != null) {
                Resources resources = context.getResources();
                int resourceId = context.getResources().getIdentifier("status_bar_height", "dimen", "android");
                height = resources.getDimensionPixelSize(resourceId);
            }
        } catch (Throwable t) {
            Logger.w(TAG, "get status bar height error, " + t.getMessage());
        }

        Logger.d(TAG, "status bar height: " + height);

        return height;
    }
}
