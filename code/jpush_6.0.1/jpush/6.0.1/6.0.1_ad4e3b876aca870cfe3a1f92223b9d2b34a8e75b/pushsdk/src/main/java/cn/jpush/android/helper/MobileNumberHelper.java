package cn.jpush.android.helper;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;

import cn.jpush.android.briage.JPushActionConstants;
import cn.jpush.android.briage.JPushGobal;
import cn.jpush.android.api.JPushInterface;
import cn.jpush.android.api.JPushMessage;
import cn.jpush.android.cache.PushConfig;
import cn.jpush.android.local.JPushConstants;
import cn.jpush.android.proto.JPushCommands;
import cn.jpush.android.proto.JPushPackageInfoUtils;
import cn.jpush.android.util.Patterns;


/**
 * Created by lee on 17-11-9.
 * 设置手机号码辅助类
 */

public class MobileNumberHelper {
    private static final String TAG = "MobileNumberHelper";
    private static ConcurrentLinkedQueue<Long> mobileNubmerSequence = new ConcurrentLinkedQueue<Long>();
    //限制访问一段时间内接口调用的次数
    private static final int INVOKE_LIMIE_COUNT = 3;
    //固定时间间隔
    private static final int INVOKE_LIMIE_TIME = 10 * 1000;
    private static final int TIME_OUT = 20 * 1000;
    private ConcurrentHashMap<Long,MobileBean> sendList = new ConcurrentHashMap<Long, MobileBean>();
    private static final Object lock = new Object();

    private static MobileNumberHelper mInstance;

    public static synchronized MobileNumberHelper getInstance() {
        if (mInstance == null){
            synchronized (lock) {
                if (mInstance == null) {
                    mInstance = new MobileNumberHelper();
                }
            }
        }
        return mInstance;
    }

    /**
     * 设置手机号码
     */
    public void setMobileNubmer(Context context, int sequence, String mobileNumber) {
        Logger.dd(TAG,"action - setMobileNubmer, sequence:"+sequence+",mobileNumber:"+mobileNumber);
        Bundle bundle = new Bundle();
        bundle.putInt(JPushActionConstants.ACTION.KEY.SEQ,sequence);
        bundle.putString(JPushActionConstants.ACTION.KEY.MOBILE,mobileNumber);
        JCoreHelper.runActionWithService(context, JPushGobal.SDK_TYPE, JPushActionConstants.ACTION.ACTION_SET_MOBILE,bundle);
    }

    /**
     * PushServiceCore 中处理调用该方法
     */
    public void onPushServiceMobileNubmerAction(Context context, Bundle bundle) {
        if(bundle==null){
            Logger.ww(TAG,"[setMobileNum] bundle is bull");
            return;
        }
        int sequence = bundle.getInt(JPushActionConstants.ACTION.KEY.SEQ, 0);
        String mobileNumber = bundle.getString(JPushActionConstants.ACTION.KEY.MOBILE);
        String lastMobileNumber = PushConfig.getLastSaveMobileNumber(context);
        Logger.dd(TAG,"action:setMobileNum sequence:"+sequence+",mobileNumber:"+mobileNumber+",lastMobileNumber:"+lastMobileNumber);
        if(lastMobileNumber!=null && TextUtils.equals(mobileNumber,lastMobileNumber)){
            Logger.dd(TAG,"already set this mobile number");
            onResult(context, sequence, JPushInterface.ErrorCode.SUCCESS, mobileNumber);
            return;
        }
        if(PushConfig.getServiceStoppedFlag(context)==1){
            onResult(context, sequence, JPushInterface.ErrorCode.PUSH_STOPED, mobileNumber);
            return;
        }
        if(lastMobileNumber != null){
            PushConfig.setLastSaveMobileNumber(context,null);
        }
        //检测api调用频率
        int checkRet = isSetMobileNumberInValidTime(System.currentTimeMillis());
        if (checkRet != 0) {
            if (checkRet == 1) {
                Logger.w(TAG, "set mobile number too soon,over 3 times in 10s");
            } else {
                Logger.w(TAG, "set mobile number failed,time shaft error，please try again");
            }
            onResult(context, sequence, (checkRet == 1 ? JPushInterface.ErrorCode.INVOKE_TOO_SOON : JPushInterface.ErrorCode.INCORRECT_TIME), mobileNumber);
            return;
        }
        //字符检查
        int aliasCode = Patterns.checkMobileNumber(mobileNumber);
        if (aliasCode != 0) {
            Logger.dd(TAG, "Invalid mobile number: " + mobileNumber + ", will not set mobile number this time.");
            onResult(context, sequence, aliasCode, mobileNumber);
            return;
        }
        //invoke set request
        byte[] sendData = JPushPackageInfoUtils.packageMobileNumberInfo(mobileNumber);
        long requstId = RequestIdGenerator.generatorRequstId();
        sendList.put(requstId,new MobileBean(sequence,mobileNumber));
        JCoreHelper.sendRequest(context, JPushGobal.SDK_TYPE, JPushCommands.UserCtrl.CMD, JPushCommands.UserCtrl.VERSION,requstId,0,sendData);
    }

    /**
     * 回调结果给开发者
     */
    public void onResult(Context context, int sequence, int code, String mobileNumber) {
        try {
            Logger.d(TAG, "Action - onResult,sequence:"+sequence+",code:"+code+",mobileNumber:"+mobileNumber);

            String messageServiceClass = JPushConstants.getMessageReceiverClass(context);
            Intent mobileNumberIntent = new Intent();
            if (!TextUtils.isEmpty(messageServiceClass)) {
                mobileNumberIntent = new Intent(context,Class.forName(messageServiceClass));
                mobileNumberIntent.setAction(JPushActionConstants.MessageReceiver.MOBILE_RESULT);
                mobileNumberIntent.putExtra(JPushActionConstants.ACTION.KEY.SEQ, sequence);
                mobileNumberIntent.putExtra(JPushActionConstants.ACTION.KEY.CODE, code);
                mobileNumberIntent.putExtra(JPushActionConstants.ACTION.KEY.MOBILE, mobileNumber);
            }else{
                Logger.d(TAG,"not found messageReceiver");
            }
            JMessageReceiverHelper.selectSendMethod(context,mobileNumberIntent);
//            context.sendBroadcast(mobileNumberIntent,context.getPackageName() + JPushInterface.PUSH_MESSAGE_PERMISSION_POSTFIX);
//            context.startService(mobileNumberIntent);
        } catch (Throwable e) {
            Logger.ww(TAG, "onResult error:" + e);
        }
    }

    private static int isSetMobileNumberInValidTime(long time) {
        if (mobileNubmerSequence.size() < INVOKE_LIMIE_COUNT) {
            mobileNubmerSequence.offer(time);
            return 0;
        }

        long oldestTime = mobileNubmerSequence.element();
        long tempTime = time - oldestTime;
        if (tempTime < 0) {
            mobileNubmerSequence.clear();
            return 2;
        }
        if (tempTime > INVOKE_LIMIE_TIME) {

            while (mobileNubmerSequence.size() >= INVOKE_LIMIE_COUNT) {
                mobileNubmerSequence.poll();
            }
            mobileNubmerSequence.offer(time);
            return 0;
        }
        return 1;
    }

    public void onMobilenumberResponse(Context context, long rid, int code){
        if(sendList.size() !=0) {
            MobileBean mobileBean = sendList.remove(rid);
            Logger.d(TAG, "mobileBean:" + mobileBean);
            if (mobileBean != null) {
                if (code == 0) {
                    //缓存已经设置的手机号码,下次再设置同样的手机号码时直接返回成功
                    PushConfig.setLastSaveMobileNumber(context, mobileBean.mobileNumber);
                }else if (code == 11) {
                    //后台存储错误
                    code = JPushInterface.ErrorCode.ERROR_CODE_INTERNEL_SERVER_ERROR;
                }else if(code == 10){
                    //后台检测发现手机号码非法
                    code = JPushInterface.ErrorCode.ERROR_CODE_INVALID_MOBILENUMBER;
                }
                onResult(context, mobileBean.sequence, code, mobileBean.mobileNumber);
            } else {
                Logger.d(TAG, "#unexcepted, do not find mobile number request cache");
            }
        }
    }
    /**
     * 将jpush的intent转化为JPushMessage
     * */
    public JPushMessage parseMobileNumberResponse2JPushMessage(Context context, Intent intent){
        JPushMessage jPushMessage = null;
        if(intent!=null) {
            try {
                int sequence = intent.getIntExtra(JPushActionConstants.ACTION.KEY.SEQ,-1);
                int code = intent.getIntExtra(JPushActionConstants.ACTION.KEY.CODE, -1);
                String mobileNumber = intent.getStringExtra(JPushActionConstants.ACTION.KEY.MOBILE);
                jPushMessage = new JPushMessage();
                jPushMessage.setSequence(sequence);
                jPushMessage.setErrorCode(code);
                jPushMessage.setMobileNumber(mobileNumber);
            }catch (Throwable e){
                Logger.w(TAG,"parese mobile number response to JPushMessage failed, error:"+e);
            }
        }
        return jPushMessage;
    }
    private class MobileBean{
        public int sequence;
        public String mobileNumber;
        public MobileBean(int sequence,String mobileNumber){
            this.sequence = sequence;
            this.mobileNumber = mobileNumber;
        }

        @Override
        public String toString() {
            return "MobileBean{" +
                    "sequence=" + sequence +
                    ", mobileNumber='" + mobileNumber + '\'' +
                    '}';
        }
    }

}

