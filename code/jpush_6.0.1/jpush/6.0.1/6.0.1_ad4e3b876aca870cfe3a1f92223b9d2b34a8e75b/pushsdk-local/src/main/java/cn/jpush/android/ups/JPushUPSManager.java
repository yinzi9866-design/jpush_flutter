package cn.jpush.android.ups;

import android.content.Context;

import cn.jiguang.api.JCoreInterface;
import cn.jiguang.api.JCoreManager;
import cn.jiguang.internal.JConstants;
import cn.jpush.android.briage.JPushActionConstants;
import cn.jpush.android.helper.JCoreHelper;
import cn.jpush.android.helper.Logger;


public class JPushUPSManager {
    private static final String TAG = "JPushUPSManager";
    public static void registerToken (Context context, String appID,String appKey, String
            appSecret, UPSRegisterCallBack callback){
        try{
            int nextRid = UPSPushHelper.getNextRid();
            UPSPushHelper.createMapping(context,nextRid,callback);
            JCoreHelper.registerSdkType(context,appID);
//            ActionHelper.getInstance().doSingleAction(context,JPushActionConstants.ThirdPush.ACTION_THIRD_INIT,null);
        }catch (Throwable throwable){
            Logger.e(TAG,"[registerToken] failed:"+throwable.getMessage());
            if(callback!=null){
                callback.onResult(new TokenResult("",1000));
            }
        }

    }
    public static void unRegisterToken (Context context, UPSUnRegisterCallBack callback){
        try{
            int nextRid = UPSPushHelper.getNextRid();
            UPSPushHelper.createMapping(context,nextRid,callback);
            //老版本的jcore没有这个方法
          JCoreManager.unRegister(context);
        }catch (Throwable throwable){
            Logger.e(TAG,"[unRegisterToken] failed:"+throwable.getMessage());
            if(callback!=null){
                callback.onResult(new TokenResult("",1000));
            }
        }
    }
    public static void turnOnPush(Context context,UPSTurnCallBack callback){
        UPSPushHelper.callResult(context, JPushActionConstants.UPS_ACTION.ACTION_TURN_ON,null,callback);
    }

    public static void turnOffPush(Context context,UPSTurnCallBack callback){
        UPSPushHelper.callResult(context, JPushActionConstants.UPS_ACTION.ACTION_TURN_OFF,null,callback);
    }
}
