package cn.jpush.android.inapp.warpper;

import android.content.Context;
import android.graphics.Point;
import android.view.View;

import cn.jpush.android.helper.Logger;
import cn.jpush.android.inapp.helper.InAppAnimator;
import cn.jpush.android.inapp.helper.InAppHelper;
import cn.jpush.android.inapp.listener.InAppSWTouchListener;
import cn.jpush.android.inapp.listener.InAppTimer;
import cn.jpush.android.inapp.model.InAppLayoutConf;
import cn.jpush.android.message.PushEntity;
import cn.jpush.android.util.Utils;

public abstract class BaseInAppWrapper {
    protected static final String TAG = "BaseInAppWrapper";
    protected WrapperCallbacks mCallback;
    private InAppTimer mAutoDismissTimer;
    protected PushEntity mPushEntity;
    protected InAppLayoutConf mInAppLayoutConf;
    protected Context mContext;
    //10横幅：标题+内容+图片，11横幅-纯图片,20-插屏，21插屏-纯图片，30-全屏：按钮倒计时+图片，31-全屏：关闭按钮+图片
    public static final int BANNER_ALL = 10;
    public static final int BANNER_IMAGE_ONLY = 11;
    public static final int INTERSTITIAL = 20;
    public static final int INTERSTITIAL_IMAGE_ONLY = 21;
    public static final int FULL_COUNTDOWN = 30;
    public static final int FULL_CLOSE = 31;
    public static final int NOTIFICATION_TO_IN_APP = 40;//通知轉inapp

    public static BaseInAppWrapper buildWrapper(Context context, InAppLayoutConf config, PushEntity entity, int type) {
        switch (type) {
            case FULL_CLOSE:
            case FULL_COUNTDOWN:
                return new FullInAppWrapper(context, config, entity, type);
            case INTERSTITIAL:
            case INTERSTITIAL_IMAGE_ONLY:
                return new InterstitialInAppWrapper(context, config, entity, type);
            case BANNER_ALL:
            case BANNER_IMAGE_ONLY:
                return new BannerInAppWrapper(context, config, entity, type);
            case NOTIFICATION_TO_IN_APP:
                return new WebInAppWrapper(context, config, entity, type);
        }
        return null;
    }

    protected int mType;

    public BaseInAppWrapper(Context context, InAppLayoutConf mInAppLayoutConf, PushEntity entity, int type) {
        this.mInAppLayoutConf = mInAppLayoutConf;
        this.mPushEntity = entity;
        this.mContext = context;
        this.mType = type;
    }


    public abstract View getDialogView();

    public abstract boolean inflate();

    public abstract void release();

    public abstract void bindDataToView();

    public abstract void updateCountDownTime();

    public void startViewAnimation() {
        try {
            final View view = getDialogView();
            final InAppLayoutConf config = getInAppLayoutConf();
            if (null == config || view == null) {
                Logger.w(TAG, "startViewAnimation param is null, view:" + view + "config:" + config);
                return;
            }
            configAutoShow(view);
            if (BANNER_ALL == mType || BANNER_IMAGE_ONLY == mType || NOTIFICATION_TO_IN_APP == mType) {
                configSwipeDismiss(view);
                configAutoDismiss(view);
            }
        } catch (Throwable e) {
            Logger.w(TAG, "start in-app with animation error. " + e.getMessage());
        }
    }

    private void configAutoShow(final View view) {
        int height = Utils.dpToPx(mContext, InAppHelper.DEFAULT_HEIGHT);
        //从上往下动画
        Point startPoint = new Point(0, -height);
        Point endPoint = new Point(0, 0);
        long showThresholdTime = (long) mInAppLayoutConf.getToShowThresholdTime();
        Logger.d(TAG, "slideIntoView startPoint: " + startPoint + ", endPoint: " + endPoint + ", toShowTime: " + showThresholdTime);
        InAppAnimator.slideIntoView(view, startPoint, endPoint, showThresholdTime,
                new InAppAnimator.AnimationListener() {
                    @Override
                    public void onComplete() {
                        Logger.d(TAG, "notify inapp show animation end");

                        if (null != mCallback) {
                            mCallback.onShowAnimateCompleted(mContext, view);
                        }
                    }
                });
    }

    private void configAutoDismiss(final View view) {
        if (mAutoDismissTimer == null) {
            mAutoDismissTimer = new InAppTimer();
        }

        //自动销毁动画时间为从进入动画完成后开始，即总倒计时为曝光时长+动画进入时长
        long autoTickTime = (long) (mInAppLayoutConf.getShowThresholdTime() + mInAppLayoutConf.getToShowThresholdTime());
        Logger.d(TAG, "configAutoDismiss autoTickTime: " + autoTickTime);
        mAutoDismissTimer.start(new InAppTimer.Callback() {
            public void onFinish() {
                try {
                    Logger.d(TAG, "dismiss timer reach, dismiss notify inapp message");

                    int height = Utils.dpToPx(mContext, InAppHelper.DEFAULT_HEIGHT);
                    Point endPoint = new Point(0, -height);
                    long dismissTime = (long) mInAppLayoutConf.getToDismissThresholdTime();

                    InAppAnimator.slideOutOfView(view, endPoint, dismissTime,
                            new InAppAnimator.AnimationListener() {
                                @Override
                                public void onComplete() {
                                    if (null != mCallback) {
                                        mCallback.onDismiss(mContext, view, mPushEntity);
                                    }
                                }
                            });
                } catch (Throwable e) {
                    Logger.w(TAG, "in-app slide to dismiss error." + e.getMessage());
                }
            }
        }, autoTickTime, 1000L);
    }

    private void configSwipeDismiss(View view) {
        InAppSWTouchListener listener = new InAppSWTouchListener(this, null,mPushEntity.inAppMsgShowPos,
                new InAppSWTouchListener.DismissCallbacks() {
                    public boolean canDismiss(Object token) {
                        return true;
                    }

                    public void onDismiss(View view, Object token) {
                        if (null != mCallback) {
                            mCallback.onDismiss(mContext, view, mPushEntity);
                        }
                    }
                });
        view.setOnTouchListener(listener);
    }

    protected void cancelTimer() {
        if (null != mAutoDismissTimer) {
            this.mAutoDismissTimer.cancel();
        }
    }

    public interface WrapperCallbacks {
        void onDismiss(Context context, View param1View, Object obj);

        void onShowAnimateCompleted(Context context, View view);
    }

    public PushEntity getMessage() {
        return mPushEntity;
    }

    public InAppLayoutConf getInAppLayoutConf() {
        return this.mInAppLayoutConf;
    }

    public void setWrapperCallback(WrapperCallbacks callback) {
        mCallback = callback;
    }

    public int getWidth(int viewWidth) {
        return Utils.getWidth(mContext,viewWidth);
    }

    public int getHeight(int viewHeight) {
        return Utils.getHeight(mContext,viewHeight);
    }
    public static boolean isBanner(int type){
        return BANNER_ALL == type || BANNER_IMAGE_ONLY == type;
    }
}
