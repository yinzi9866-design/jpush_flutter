package cn.jpush.android.helper;

import android.util.Log;

import cn.jiguang.api.JCoreManager;
import cn.jpush.android.BuildConfig;

public class Logger {
    private static final String TAG = "JPush"+ BuildConfig.DIY_NAME;
    private static void log(int level,boolean isInternal,String tag,String msg,Throwable throwable){
        JCoreManager.onEvent(null,TAG,18,tag,null,level,isInternal,msg,throwable);
    }
    public static void v(String tag, String msg) {
        log(Log.VERBOSE,true,tag,msg,null);
    }

    public static void vv(String tag, String msg) {
        log(Log.VERBOSE,false,tag,msg,null);
    }
    public static void kv(String tag, String msg) {
        log(Log.VERBOSE,false,tag,key+msg,null);
    }
    public static void d(String tag, String msg) {
        log(Log.DEBUG,true,tag,msg,null);

    }

    public static void dd(String tag, String msg) {
        log(Log.DEBUG,false,tag,msg,null);

    }
    private static String key="[key-step]";
    //添加keystep 关键字的日志
    public static void kd(String tag, String msg) {
        log(Log.DEBUG,false,tag,key+msg,null);
    }

    public static void i(String tag, String msg) {
        log(Log.INFO,true,tag,msg,null);
    }

    public static void ii(String tag, String msg) {
        log(Log.INFO,false,tag,msg,null);
    }
    public static void ki(String tag, String msg) {
        log(Log.INFO,false,tag,key+msg,null);
    }

    public static void w(String tag, String msg) {
        w(tag,msg,null);
    }
    public static void w(String tag, String msg,Throwable e) {
        log(Log.WARN,true,tag,msg,e);
    }

    public static void ww(String tag, String msg) {
        log(Log.WARN,false,tag,msg,null);
    }
    public static void kw(String tag, String msg) {
        log(Log.WARN,false,tag,key+msg,null);
    }
    public static void e(String tag, String msg) {
        log(Log.ERROR,true,tag,msg,null);
    }

    public static void ee(String tag, String msg) {
        log(Log.ERROR,false,tag,msg,null);
    }
    public static void ke(String tag, String msg) {
        log(Log.ERROR,false,tag,key+msg,null);
    }
    public static void ww(String tag, String msg,Throwable throwable) {
        log(Log.WARN,false,tag,msg,throwable);
    }
    public static void kw(String tag, String msg,Throwable throwable) {
        log(Log.WARN,false,tag,key+msg,throwable);
    }
    public static void e(String tag, String msg,Throwable throwable) {
        log(Log.ERROR,true,tag,msg,throwable);
    }
    public static void ee(String tag, String msg,Throwable throwable) {
        log(Log.ERROR,false,tag,msg,throwable);
    }

    public static void ke(String tag, String msg,Throwable throwable) {
        log(Log.ERROR,false,tag,key+msg,throwable);
    }
}

