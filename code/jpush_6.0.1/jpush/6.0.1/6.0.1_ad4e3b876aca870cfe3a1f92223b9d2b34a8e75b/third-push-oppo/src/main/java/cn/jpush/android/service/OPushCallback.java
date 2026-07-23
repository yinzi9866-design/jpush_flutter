package cn.jpush.android.service;

import android.os.Bundle;


import com.heytap.msp.push.callback.ICallBackResultService;
import com.heytap.msp.push.mode.ErrorCode;
import com.heytap.msp.push.HeytapPushManager;
import cn.jpush.android.helper.Logger;
import cn.jpush.android.thridpush.oppo.OPushHelper;
import cn.jpush.android.thridpush.oppo.OPushManager;

public class OPushCallback implements ICallBackResultService {

    private static final String TAG = "OPushCallback";

    @Override
    public void onRegister(int responseCode, String registerID, String packageName, String s1) {
        Logger.kd(TAG,"OPush registerID= :" + registerID+" packageName="+packageName+" s1="+s1);
        if(responseCode != ErrorCode.SUCCESS){
            Logger.kd(TAG,"OPush register failed:" + registerID);
            OPushHelper.sendException(OPushHelper.mContext,String.valueOf(responseCode));
            return;
        }
        OPushHelper.sendException(OPushHelper.mContext,"0");
        Logger.kd(TAG, "OPush registerID is " + registerID);
        Bundle bundle = new Bundle();
        bundle.putString(OPushManager.KEY_TTOKEN, registerID);
        bundle.putByte(OPushManager.KEY_PLATFORM, OPushHelper.PLATFORM_OPPO);
        OPushManager.doAction(OPushHelper.mContext, OPushManager.ACTION_RREGISTER_TTOKEN, bundle);
    }

    @Override
    public void onUnRegister(int i, String s, String s1) {
        Logger.dd(TAG,"onUnRegister is called");
    }

    @Override
    public void onGetPushStatus(int i, int status) {
        Logger.dd(TAG, "onGetPushStatus is called status="+status);
        try {
            //只要客户没有主动调用停止Push，每次初始化后，主动resume Push
            //PUSH_STATUS_START = 0,PUSH_STATUS_PAUSE = 1,PUSH_STATUS_STOP = 2
            if (0 != status && !OPushHelper.isPushStopped(OPushHelper.mContext)) {
                OPushHelper.sendException(OPushHelper.mContext, OPushManager.KEY_VENDOR_PUSH_STATUS_EXCEPTION);
                HeytapPushManager.resumePush();
            }
        } catch (Throwable throwable) {

        }

    }

    @Override
    public void onSetPushTime(int i, String s) {
        Logger.dd(TAG,"onSetPushTime is called");
    }

    @Override
    public void onGetNotificationStatus(int i, int i1) {
        Logger.dd(TAG,"onGetNotificationStatus is called");
    }
    @Override
    public void onError(int i, String s, String s1, String s2) {
        Logger.dd(TAG,"onError code="+i+" string="+s+" s1="+s1+" s2="+s2);
    }
}
