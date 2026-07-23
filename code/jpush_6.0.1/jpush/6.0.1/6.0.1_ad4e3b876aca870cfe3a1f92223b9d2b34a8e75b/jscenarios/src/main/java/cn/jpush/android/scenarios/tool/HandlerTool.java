package cn.jpush.android.scenarios.tool;

import android.os.Handler;
import android.os.HandlerThread;
import android.os.Looper;
import android.os.Message;

public class HandlerTool {
    public static final int SEND_SCENARIOS_LOOP = 1;
    public static final int SEND_SCENARIOS_OUT_TIME = 2;

    public static void post(Runnable r) {
        MyHandler.getInstance().post(r);
    }

    public static void send(int what, long delayMillis, Runnable r) {
        Message obtain = Message.obtain();
        obtain.what = what;
        obtain.obj = r;
        MyHandler.getInstance().sendMessageDelayed(obtain, delayMillis);
    }

    public static void remove(int what) {
        MyHandler.getInstance().removeMessages(what);
    }

    private static class MyHandler extends Handler {
        private static volatile MyHandler handlerTool;

        @Override
        public void handleMessage(Message msg) {
            super.handleMessage(msg);
            if (msg.obj instanceof Runnable) {
                ((Runnable) msg.obj).run();
            }
        }

        public MyHandler(Looper looper) {
            super(looper);
        }

        public static MyHandler getInstance() {
            if (null == handlerTool) {
                synchronized (HandlerTool.class) {
                    if (null == handlerTool) {
                        HandlerThread handlerThread = new HandlerThread("scenarios");
                        handlerThread.start();
                        handlerTool = new MyHandler(handlerThread.getLooper());
                    }
                }
            }
            return handlerTool;
        }
    }

}
