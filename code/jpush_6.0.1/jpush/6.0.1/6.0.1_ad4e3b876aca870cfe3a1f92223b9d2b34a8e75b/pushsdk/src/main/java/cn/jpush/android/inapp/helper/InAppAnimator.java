package cn.jpush.android.inapp.helper;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.graphics.Point;
import android.view.View;

import cn.jpush.android.helper.Logger;


/**
 * 动画最低版本要求 12，sdk 9 -> 12
 */
public class InAppAnimator {

    private static final String TAG = "InAppAnimator";

    public static void slideOutOfView(View view, final Point end, final long outAniTime,
                                      final AnimationListener listener) {
        if (view == null) {
            Logger.w(TAG, "[slideOutOfView] view is null");
            return;
        }

        view.animate()
                .translationX(end.x)
                .translationY(end.y)
                .setDuration(outAniTime)
                .setListener(new AnimatorListenerAdapter() {
                    public void onAnimationEnd(Animator animation) {
                        super.onAnimationEnd(animation);
                        //自动消失
                        try {
                            if (null != listener) {
                                listener.onComplete();
                            }
                        } catch (Throwable t) {
                        }
                    }
                });
    }

    public static void slideIntoView(final View view,
                                     final Point start, final Point end, final long inAniTime,
                                     final AnimationListener listener) {
        if (null == view) {
            Logger.w(TAG, "[slideIntoView] view is null");
            return;
        }

        //该起始动画目的：为了使用目标控件到达动画起始位置（不可见）
        view.setAlpha(0.0F);
        view.animate()
                .translationX(start.x)
                .translationY(start.y)
                .setDuration(10)
                .setListener(
                        new AnimatorListenerAdapter() {
                            public void onAnimationEnd(Animator animation) {
                                super.onAnimationEnd(animation);

                                try {
                                    //真正inapp消息出现的动画效果
                                    view.animate()
                                            .translationX(end.x)
                                            .translationY(end.y)
                                            .alpha(1.0F)
                                            .setDuration(inAniTime)
                                            .setListener(null);

                                    //成功展示
                                    if (null != listener) {
                                        listener.onComplete();
                                    }
                                } catch (Throwable t) {
                                }
                            }
                        });
    }


    public interface AnimationListener {
        void onComplete();
    }
}
