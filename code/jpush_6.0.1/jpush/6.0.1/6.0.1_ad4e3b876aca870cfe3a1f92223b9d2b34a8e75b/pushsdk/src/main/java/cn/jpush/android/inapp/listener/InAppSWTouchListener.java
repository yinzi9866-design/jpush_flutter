package cn.jpush.android.inapp.listener;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.view.MotionEvent;
import android.view.VelocityTracker;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewGroup;

import cn.jpush.android.helper.Logger;
import cn.jpush.android.inapp.warpper.BaseInAppWrapper;

import static android.view.MotionEvent.ACTION_CANCEL;
import static android.view.MotionEvent.ACTION_DOWN;
import static android.view.MotionEvent.ACTION_MOVE;
import static android.view.MotionEvent.ACTION_UP;

public class InAppSWTouchListener implements View.OnTouchListener {

    private static final String TAG = "InAppSWTouchListener";

    private int mSlop;
    private int mMinFlingVelocity;
    private int mMaxFlingVelocity;
    private long mAnimationTime;
    private View mView;
    private DismissCallbacks mDismissCallbacks;
    private int mViewWidth = 1;
    private int mViewHeight = 1;

    private float mDownX;
    private float mDownY;

    private boolean mSwiping;
    private int mSwipingSlop;

    private Object mToken;

    private VelocityTracker mVelocityTracker;

    private float mTranslationX;
    private float mTranslationY;
    private int mShowPosition;

    public InAppSWTouchListener(BaseInAppWrapper wrapper, Object token,int showPosition, DismissCallbacks callbacks) {
        View view = wrapper.getDialogView();
        ViewConfiguration vc = ViewConfiguration.get(view.getContext());
        this.mSlop = vc.getScaledTouchSlop();//触发移动事件的最小距离
        this.mMinFlingVelocity = vc.getScaledMinimumFlingVelocity() * 16;
        this.mMaxFlingVelocity = vc.getScaledMaximumFlingVelocity();
        this.mAnimationTime = 500;
        this.mView = view;
        this.mShowPosition=showPosition;
        this.mToken = token;
        this.mDismissCallbacks = callbacks;
    }

    public boolean onTouch(View view, MotionEvent motionEvent) {
        boolean dismiss, dismissTop;
        float deltaY, deltaX;
        try {
            motionEvent.offsetLocation(0.0F, this.mTranslationY);
            if (this.mViewHeight < 2) {
                this.mViewHeight = this.mView.getHeight();
            }

            switch (motionEvent.getActionMasked()) {
                case ACTION_DOWN:
                    this.mDownX = motionEvent.getRawX();
                    this.mDownY = motionEvent.getRawY();

                    if (null != mDismissCallbacks) {
                        if (this.mDismissCallbacks.canDismiss(mToken)) {

                            this.mVelocityTracker = VelocityTracker.obtain();
                            this.mVelocityTracker.addMovement(motionEvent);
                        }
                    }
                    return false;
                case ACTION_UP:
                    if (this.mVelocityTracker == null) {
                        break;
                    }

                    deltaY = motionEvent.getRawY() - this.mDownX;

                    this.mVelocityTracker.addMovement(motionEvent);
                    this.mVelocityTracker.computeCurrentVelocity(1000);

                    dismiss = false;
                    dismissTop = false;

                    if (Math.abs(deltaY) > (this.mViewHeight / 2) && this.mSwiping) {
                        dismiss = true;
                        dismissTop = (deltaY < 0.0F);
                    }

                    if (dismiss) {
                        startDismissAnimationY(dismissTop);
                    } else if (this.mSwiping) {
                        startCancelAnimation();
                    }

                    if (this.mVelocityTracker != null) {
                        this.mVelocityTracker.recycle();
                    }
                    this.mVelocityTracker = null;
                    this.mTranslationX = 0.0F;
                    this.mTranslationY = 0.0F;
                    this.mDownX = 0.0F;
                    this.mDownY = 0.0F;
                    this.mSwiping = false;
                    break;

                case ACTION_CANCEL:
                    if (this.mVelocityTracker == null) {
                        break;
                    }

//                startCancelAnimation();
                    this.mVelocityTracker.recycle();
                    this.mVelocityTracker = null;
                    this.mTranslationX = 0.0F;
                    this.mTranslationY = 0.0F;
                    this.mDownX = 0.0F;
                    this.mDownY = 0.0F;
                    this.mSwiping = false;
                    break;

                case ACTION_MOVE:
                    if (this.mVelocityTracker == null) {
                        break;
                    }

                    this.mVelocityTracker.addMovement(motionEvent);
                    deltaX = motionEvent.getRawX() - this.mDownX;
                    deltaY = motionEvent.getRawY() - this.mDownY;

                    if (Math.abs(deltaY) > this.mSlop && Math.abs(deltaX) < Math.abs(deltaY) / 2.0F) {
                       if(mShowPosition==0){
                           if (deltaY > 0) break;//顶部展示，下滑无响应
                       }else if(mShowPosition==1){
                           if (deltaY < 0) break;//底部展示，上滑无响应
                       }

                        this.mSwiping = true;
                        this.mSwipingSlop = (deltaY > 0.0F) ? this.mSlop : -this.mSlop;
                        this.mView.getParent().requestDisallowInterceptTouchEvent(true);

                        MotionEvent cancelEvent = MotionEvent.obtain(motionEvent);
                        cancelEvent.setAction(0x3 | motionEvent.getActionIndex() << 8);
                        this.mView.onTouchEvent(cancelEvent);
                        cancelEvent.recycle();
                    }

                    if (this.mSwiping) {
                        this.mTranslationY = deltaY;
                        setTranslationY(deltaY - this.mSwipingSlop);
                        setAlpha(Math.max(0.0F, Math.min(1.0F, 1.0F - 2.0F * Math.abs(deltaY) / this.mViewHeight)));
                        return true;
                    }
                    break;
            }
        } catch (Throwable ex) {
            Logger.w(TAG, "onTouch error." + ex.getMessage());
        }

        return false;
    }

    protected void setTranslationX(float translationX) {
        this.mView.setTranslationX(translationX);
    }

    protected float getTranslationX() {
        return this.mView.getTranslationX();
    }

    protected void setTranslationY(float translationY) {
        this.mView.setTranslationY(translationY);
    }

    protected float getTranslationY() {
        return this.mView.getTranslationY();
    }

    protected void setAlpha(float alpha) {
        this.mView.setAlpha(alpha);
    }

    protected void startDismissAnimationY(boolean dismissTop) {
        float endTranslation = dismissTop ? -this.mViewHeight : this.mViewHeight;

        Logger.d(TAG, "[startDismissAnimationY] dismissTop: " + dismissTop + ", viewHeight: "
                + this.mViewHeight);

        animateTo(endTranslation, 0.0F, new AnimatorListenerAdapter() {
            public void onAnimationEnd(Animator animation) {
                performDismiss();
            }
        });
    }

    protected void startDismissAnimation(boolean dismissRight) {
        float endTranslation = dismissRight ? this.mViewWidth : -this.mViewWidth;

        animateTo(endTranslation, 0.0F, new AnimatorListenerAdapter() {
            public void onAnimationEnd(Animator animation) {
                performDismiss();
            }
        });
    }

    protected void startCancelAnimation() {
        animateTo(0.0F, 1.0F, null);
    }

    private void animateTo(float endTranslation, float alpha, AnimatorListenerAdapter listener) {
        try {
            final float beginTranslation = getTranslationY();
            final float translationDiff = endTranslation - beginTranslation;

            final float beginAlpha = this.mView.getAlpha();
            final float alphaDiff = alpha - beginAlpha;

            Logger.i(TAG, "animateTo, beginTranslation: " + beginTranslation + ", translationDiff: " + translationDiff
                    + ", beginAlpha: " + ", alphaDiff: " + alphaDiff);
            ValueAnimator animator = ValueAnimator.ofFloat(0.0F, 1.0F);
            if (null != animator) {
                animator.setDuration(this.mAnimationTime);

                animator.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {

                    public void onAnimationUpdate(ValueAnimator valueAnimator) {
                        float aniFract = valueAnimator.getAnimatedFraction();
                        float translation = beginTranslation + aniFract * translationDiff;
                        float alpha = beginAlpha + valueAnimator.getAnimatedFraction() * alphaDiff;
                        setTranslationY(translation);
                        InAppSWTouchListener.this.setAlpha(alpha);
                    }
                });

                if (listener != null) {
                    animator.addListener(listener);
                }

                animator.start();
            }
        } catch (Throwable ex) {
            Logger.w(TAG, "[animateTo] failed" + ex.getMessage());
        }
    }


    private void performDismiss() {
        try {
            if (null != mView) {
                final ViewGroup.LayoutParams lp = mView.getLayoutParams();

                final int originalHeight = mView.getHeight();
                final int originalWidth = mView.getWidth();
                ValueAnimator animator = ValueAnimator
                        .ofInt(originalWidth, 1)
                        .setDuration(this.mAnimationTime);

                animator.addListener(new AnimatorListenerAdapter() {
                    public void onAnimationEnd(Animator animation) {
                        Logger.d(TAG, "[onAnimationEnd] ...");

                        if (null != mDismissCallbacks) {
                            mDismissCallbacks.onDismiss(InAppSWTouchListener.this.mView, mToken);
                        }

                        mView.setAlpha(1.0F);

                        mView.setTranslationY(0.0F);
                        lp.width = originalWidth;

                        mView.setLayoutParams(lp);
                    }
                });

                animator.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
                    public void onAnimationUpdate(ValueAnimator valueAnimator) {
                        lp.width = (Integer) valueAnimator.getAnimatedValue();

                        mView.setLayoutParams(lp);
                    }
                });

                animator.start();
            }
        } catch (Throwable ex) {
            Logger.w(TAG, "[performDismiss] failed." + ex.getMessage());
        }
    }

    public interface DismissCallbacks {
        boolean canDismiss(Object param1Object);

        void onDismiss(View param1View, Object param1Object);
    }
}
