package cn.jpush.android.ups;

import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Bundle;
import android.text.TextUtils;

import java.lang.ref.WeakReference;
import java.util.Iterator;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

import cn.jpush.android.briage.JPushActionConstants;
import cn.jpush.android.briage.JPushGobal;
import cn.jpush.android.helper.JCoreHelper;
import cn.jpush.android.helper.Logger;
import cn.jpush.android.util.ReceiverUtils;

public class UPSPushHelper {
    private static final String TAG = "UPSPushHelper";
    public static final String ACTION_UPS = ".ups.receiver";
    public static final String KEY_RID = "ups.rid";
    public static final String KEY_CODE = "ups.code";
    public static final String KEY_TTOKEN = "ups.ttoken";
    public static final String KEY_ACTION = "ups.action";

    private static Map<Long, Object> cacheMap = new ConcurrentHashMap<>();
    private static AtomicInteger rid = new AtomicInteger(0);
    private static UPSReceiver upsReceiver;
    public static void init(Context context){
        if(upsReceiver==null){
            upsReceiver = new UPSReceiver();
            IntentFilter intentFilter = new IntentFilter();
            intentFilter.addAction(context.getPackageName()+ACTION_UPS);
            ReceiverUtils.registerReceiver(context,upsReceiver,intentFilter,getReceiverPermission(context),null);
        }
    }
    public static String getReceiverPermission(Context context){
        return context.getPackageName()+".permission.JPUSH_MESSAGE";
    }

    public static void callResult(Context context, String action, Bundle bundle,ICallbackResult callbackResult){
        int nextRid = getNextRid();
        createMapping(context,nextRid,callbackResult);
        if(bundle==null){
            bundle = new Bundle();
        }
        bundle.putInt(KEY_RID,nextRid);
        JCoreHelper.runActionWithService(context, JPushGobal.SDK_TYPE,action,bundle);

    }

    public static void createMapping(Context context,long rid, ICallbackResult requestParams){
        init(context);
        if(requestParams == null){
            Logger.e(TAG, "requestParams is null");
            return;
        }
        if(cacheMap.containsKey(rid)){
            Logger.v(TAG, "rid " + rid + " has exist.");
            return;
        }
        if(requestParams instanceof Activity){
            WeakReference weakReference = new WeakReference<ICallbackResult>(requestParams);
            cacheMap.put(rid, weakReference);
        }else{
            cacheMap.put(rid, requestParams);
        }
    }

    public static ICallbackResult removeMapping(long rid){
        return objectToCallBack(cacheMap.remove(rid));
    }


    private static ICallbackResult objectToCallBack(Object remove){
        if(remove!=null){
            if(remove instanceof WeakReference){
                return (ICallbackResult) ((WeakReference) remove).get();
            }else if(remove instanceof ICallbackResult){
                return (ICallbackResult) remove;
            }
        }
        return null;
    }


    public static int getNextRid() {
        int nextRid = rid.incrementAndGet();
        if (nextRid == Integer.MAX_VALUE) {
            rid.set(0);
        }
        return nextRid;
    }
    static class UPSReceiver extends BroadcastReceiver{

        @Override
        public void onReceive(Context context, Intent intent) {
            try{
                String action = intent.getAction();
                if(action.equals(context.getPackageName()+ACTION_UPS)){
                    int rid = intent.getIntExtra(KEY_RID, 0);
                    int code = intent.getIntExtra(KEY_CODE, -1);
                    String token = intent.getStringExtra(KEY_TTOKEN);
                    String intenalAction = intent.getStringExtra(KEY_ACTION);
                    Logger.dd(TAG,"intenalAction:"+intenalAction+",rid:"+rid+",code:"+code+",token:"+token);
                    if(rid>0){
                        ICallbackResult iCallbackResult = removeMapping(rid);
                        if(iCallbackResult!=null){
                            iCallbackResult.onResult(new TokenResult(token,code,intenalAction));
                        }
                    }else{
                        //注册回调和反注册回调需要直接判断callback类型
                        if(!TextUtils.isEmpty(intenalAction)){
                            if (intenalAction.equals(JPushActionConstants.UPS_ACTION.ACTION_REGISTER)||intenalAction.equals(JPushActionConstants.UPS_ACTION.ACTION_UN_REGISTER)) {
                                Iterator<Object> iterator = cacheMap.values().iterator();
                                while(iterator.hasNext()){
                                    Object next = iterator.next();
                                    ICallbackResult callbackResult = objectToCallBack(next);
                                    if(callbackResult==null){
                                        continue;
                                    }
                                    if((next instanceof UPSRegisterCallBack)&&intenalAction.equals(JPushActionConstants.UPS_ACTION.ACTION_REGISTER)){
                                        iterator.remove();
                                        callbackResult.onResult(new TokenResult(token,code,intenalAction));
                                    }else if((next instanceof UPSUnRegisterCallBack)&&intenalAction.equals(JPushActionConstants.UPS_ACTION.ACTION_UN_REGISTER)){
                                        iterator.remove();
                                        callbackResult.onResult(new TokenResult(token,code,intenalAction));
                                    }
                                }
                            }
                        }
                    }
                }
            }catch (Throwable throwable){
//                throwable.printStackTrace();
            }
        }
    }


    public static void upsCallBack(Context context,int rid,String action,int code,String token){
        try{
            Intent intent = new Intent();
            intent.setAction(context.getPackageName()+UPSPushHelper.ACTION_UPS);
            intent.setPackage(context.getPackageName());
            intent.putExtra(UPSPushHelper.KEY_RID,rid);
            intent.putExtra(UPSPushHelper.KEY_CODE,code);
            intent.putExtra(UPSPushHelper.KEY_TTOKEN,token);
            intent.putExtra(UPSPushHelper.KEY_ACTION,action);
            context.sendBroadcast(intent,UPSPushHelper.getReceiverPermission(context));
        }catch (Throwable throwable){
            Logger.ee(TAG,"[upsCallBack] failed:"+throwable.getMessage());
        }
    }
}
