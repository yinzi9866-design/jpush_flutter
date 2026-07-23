package cn.jpush.android.util;


import android.os.Looper;

import cn.jiguang.api.JCoreManager;
import cn.jpush.android.BuildConfig;
import cn.jpush.android.helper.Logger;
import cn.jpush.android.local.JPushConstants;

public abstract  class JRunnable implements Runnable {
    private static final String TAG = "JPushRunnable";
    protected String mBussisType;
    protected String mName;

    private Thread.UncaughtExceptionHandler threadUncaughtExceptionHandler;
    public abstract void JRun();

    protected JRunnable(){
        threadUncaughtExceptionHandler = new Thread.UncaughtExceptionHandler() {
            @Override
            public void uncaughtException(Thread t, Throwable e) {
                JCoreManager.onEvent(null, JPushConstants.SDK_TYPE, 93, null, null, t, e);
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
                JCoreManager.onEvent(null, JPushConstants.SDK_TYPE, 93, null, null, t, e);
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
        if(BuildConfig.INTERNAL_USE) {
            Logger.d(TAG, "name:" + mName + ",thread:" + Thread.currentThread().getName()
                    + ":" + Thread.currentThread().getId() +  ", is main thread:" + (Looper.getMainLooper() == Looper.myLooper()));
        }
        this.JRun();
        Thread.currentThread().setUncaughtExceptionHandler(null);
    }
}
