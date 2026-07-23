package cn.jpush.android.api;

/**
 * Created by shikk on 2020-03-17 .
 */

import android.app.Activity;
import android.content.Context;
import android.content.Intent;

import cn.jpush.android.helper.Logger;
import cn.jpush.android.thirdpush.huawei.HWPushHelper;
import cn.jpush.android.thirdpush.huawei.PluginHuaweiPushInterface;

public class JPluginPlatformInterface {
    private static final String TAG = "JPluginPlatformInterface";

    public static final int JPLUGIN_REQUEST_CODE = 10001;

    private PluginHuaweiPushInterface pHuaweiPushInterface;

    public JPluginPlatformInterface(Context context){
        try {
            if(HWPushHelper.isSupport(context)) {
                pHuaweiPushInterface = new PluginHuaweiPushInterface(context);
            }
        }catch (Throwable e){
            Logger.ww(TAG,"new JPluginPlatformInterface failed:"+e);
        }
    }
    public void onStart(Activity activity){
        if(pHuaweiPushInterface!=null){
            pHuaweiPushInterface.onStart(activity);
        }
    }
    public void onStop(Activity activity){
        if(pHuaweiPushInterface!=null){
            pHuaweiPushInterface.onStop(activity);
        }
    }
    public void onActivityResult(Activity activity,int requestCode, int resultCode, Intent data) {
//        if(pHuaweiPushInterface!=null){
//            pHuaweiPushInterface.onActivityResult(activity,requestCode,resultCode,data);
//        }
    }
}

