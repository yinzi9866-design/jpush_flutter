package cn.jpush.android.thirdpush.huawei;

import cn.jpush.android.helper.Logger;

public abstract  class JRunnable implements Runnable {
    private static final String TAG = "JHWRunnable";
    protected String mBussisType;
    protected String mName;

    private Thread.UncaughtExceptionHandler threadUncaughtExceptionHandler;
    public abstract void JRun();

    protected JRunnable(){
        threadUncaughtExceptionHandler = new Thread.UncaughtExceptionHandler() {
            @Override
            public void uncaughtException(Thread t, Throwable e) {
                HWPushManager.onEvent(t,e);
                Logger.e(TAG,"name: " + mName + ", thread id:"+(t!=null?t.getName():"")+"-"+(t!=null?t.getId():"")+"\n e:"+e);
            }
        };
    }

    protected JRunnable(String name){
        this.mName = name;

        threadUncaughtExceptionHandler = new Thread.UncaughtExceptionHandler() {
            @Override
            public void uncaughtException(Thread t, Throwable e) {
//                e.printStackTrace();
                HWPushManager.onEvent(t,e);
                Logger.e(TAG,"name: " + mName + ", thread id: "+(t!=null?t.getName():"")+"-"
                        +(t!=null?t.getId():"")+"\n e:"+e );
            }
        };
    }

    protected JRunnable(Object param, Object param1, Object param2){
        JRun();
    }
    protected JRunnable(Object param, Object param1){
        JRun();
    }
    protected JRunnable(Object param){
        JRun();
    }
    @Override
    public void run() {
        Thread.currentThread().setUncaughtExceptionHandler(threadUncaughtExceptionHandler);
        this.JRun();
        Thread.currentThread().setUncaughtExceptionHandler(null);
    }
}
