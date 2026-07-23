package cn.jpush.android.util;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;

import cn.jpush.android.helper.JCoreHelper;
import cn.jpush.android.helper.Logger;

public class HandlerDelayUtil {
    public static final int SEND_ACTION_RESUME = 1;


    public static void send(Context context, int what, long delayMillis, Runnable r) {
        Message obtain = Message.obtain();
        obtain.what = what;
        obtain.obj = r;
        MyHandler.getInstance(context).sendMessageDelayed(obtain, delayMillis);
    }

    public static void remove(Context context, int what) {
        MyHandler.getInstance(context).removeMessages(what);
    }

    public static boolean hasMessages(Context context, int what) {
        return MyHandler.getInstance(context).hasMessages(what);
    }

    private static class MyHandler extends Handler {
        private static volatile MyHandler handlerTool;
        private Context mContext;

        @Override
        public void handleMessage(Message msg) {
            super.handleMessage(msg);
            if (msg.obj instanceof Runnable) {
                Runnable runnable = (Runnable) msg.obj;
                JCoreHelper.futureExecutor(mContext, "HandlerDelay", new Runnable() {
                    @Override
                    public void run() {
                        runnable.run();
                    }
                });
            }
        }

        public MyHandler(Context context , Looper looper) {
            super(looper);
            mContext = context.getApplicationContext();
        }

        public static MyHandler getInstance(Context context) {
            if (null == handlerTool) {
                synchronized (HandlerDelayUtil.class) {
                    if (null == handlerTool) {
                        handlerTool = new MyHandler(context, Looper.getMainLooper());
                    }
                }
            }
            return handlerTool;
        }
    }

}