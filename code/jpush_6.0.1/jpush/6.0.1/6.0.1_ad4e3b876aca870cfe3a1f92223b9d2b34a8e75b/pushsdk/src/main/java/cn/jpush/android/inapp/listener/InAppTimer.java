package cn.jpush.android.inapp.listener;

import android.os.CountDownTimer;

public class InAppTimer {
    private CountDownTimer mCountDownTimer;

    public void start(final Callback c, long duration, long interval) {
        this.mCountDownTimer = (new CountDownTimer(duration, interval) {

            public void onTick(long l) {
            }

            public void onFinish() {
                if (c != null) {
                    c.onFinish();
                }
            }
        }).start();
    }

    public interface Callback {
        void onFinish();
    }

    public void cancel() {
        if (this.mCountDownTimer != null) {
            this.mCountDownTimer.cancel();
            this.mCountDownTimer = null;
        }
    }
}
