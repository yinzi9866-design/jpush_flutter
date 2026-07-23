package cn.jpush.android.tagalias;


import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.text.TextUtils;

import org.json.JSONObject;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;

import cn.jpush.android.briage.JPushActionConstants;
import cn.jpush.android.api.CallBackParams;
import cn.jpush.android.api.JPushInterface;
import cn.jpush.android.api.JPushMessage;
import cn.jpush.android.helper.JMessageReceiverHelper;
import cn.jpush.android.helper.Logger;
import cn.jpush.android.local.JPushConstants;
import cn.jpush.android.service.TagAliasReceiver;
import cn.jpush.android.util.ReceiverUtils;

import static cn.jpush.android.briage.JPushActionConstants.MessageReceiver.KEY.KEY_PARAM_MESSAGE_DES;
import static cn.jpush.android.briage.JPushActionConstants.TAGALIAS.ACTION_TYPE_GET;
import static cn.jpush.android.briage.JPushActionConstants.TAGALIAS.ACTION_TYPE_VALIDE;
import static cn.jpush.android.briage.JPushActionConstants.TAGALIAS.KEY;
import static cn.jpush.android.briage.JPushActionConstants.TAGALIAS.PROTO_TYPE_ALIAS;
import static cn.jpush.android.briage.JPushActionConstants.TAGALIAS.PROTO_TYPE_DEFAULT;
import static cn.jpush.android.briage.JPushActionConstants.TAGALIAS.PROTO_TYPE_PROS;
import static cn.jpush.android.briage.JPushActionConstants.TAGALIAS.PROTO_TYPE_TAG;
import static cn.jpush.android.service.TagAliasReceiver.ACTION_TAG_ALIAS_TIMEOUT;
import static cn.jpush.android.service.TagAliasReceiver.KEY_TAGALIASOPERATOR_CALLBACKCODE;
import static cn.jpush.android.service.TagAliasReceiver.KEY_TAGALIASOPERATOR_SEQID;

public class TagAliasOperator {
    private static final String TAG = "TagAliasOperator";

    private static volatile TagAliasOperator instance;

    private TagAliasReceiver tagAliasReceiver;

    private ConcurrentHashMap<Long, CallBackParams> tagAliasCallbacks = new ConcurrentHashMap<Long, CallBackParams>();

    private static final Object lock = new Object();

    private AtomicBoolean isRegistered = new AtomicBoolean(false);

    public static TagAliasOperator getInstance() {
        if (instance == null){
            synchronized (lock) {
                if (instance == null) {
                    instance = new TagAliasOperator();
                }
            }
        }
        return instance;
    }

    private TagAliasOperator() {
    }

    public void putTagAliasCallbacks(Context context, Long i, CallBackParams c) {
        cleanTimeOutCallback(context);
        tagAliasCallbacks.put(i, c);
    }
    public CallBackParams getTagAliasCallback(long seqId) {
        return tagAliasCallbacks.get(seqId);
    }

    public ConcurrentHashMap<Long, CallBackParams> getTagAliasCallbacks(){
        return tagAliasCallbacks;
    }

    public void removeTagAliasCallback(long seqId) {
        tagAliasCallbacks.remove(seqId);
    }

    /**
     * 此方法用于清除已经超时的回调
     * 由于各方面原因可能出现回调响应不到的情况，而回调持有短生命周期的引用，长驻在静态类里就会引起内存泄漏
     */
    private void cleanTimeOutCallback(Context context){
        if (tagAliasCallbacks != null && !tagAliasCallbacks.isEmpty()) {
            ArrayList<Long> outIds = new ArrayList<Long>();
            for (Map.Entry<Long, CallBackParams> entry : tagAliasCallbacks.entrySet()){
                CallBackParams callBackParams = entry.getValue();
                if (callBackParams.isTimeOut(TagAliasHelper.TIME_OUT)){
                    outIds.add(entry.getKey());
                }
            }
            for (Long id : outIds){
                Logger.w(TAG, "cleanTimeOutCallback timeout rid:" + id);
                onTimeOut(context, JPushInterface.ErrorCode.TIMEOUT,id);
            }
        }
    }

    public synchronized void registerBroadCast(Context context) {
        if (!isRegistered.get()) {
            try {
                IntentFilter intentFilter = new IntentFilter();
                intentFilter.addCategory(context.getPackageName());
                intentFilter.addAction(ACTION_TAG_ALIAS_TIMEOUT);
                intentFilter.addAction(TagAliasReceiver.ACTION_TAG_ALIAS_CALLBACK);
                if (tagAliasReceiver == null){
                    tagAliasReceiver = new TagAliasReceiver();
                }
                ReceiverUtils.registerReceiver(context,tagAliasReceiver, intentFilter,context.getPackageName() + JPushInterface.PUSH_MESSAGE_PERMISSION_POSTFIX,null);
                isRegistered.set(true);
            } catch (Exception e) {
                Logger.e(TAG, "setTagAndAlias e:" + e.getMessage());
            }
        } else {
            Logger.d(TAG, "tag alias callback register is called");
        }
    }

    public synchronized void unRegisterTagAliasCallback(Context context) {
        cleanTimeOutCallback(context);
        if (isRegistered.get() && null != tagAliasCallbacks && tagAliasCallbacks.isEmpty()) {
            try {
                if (tagAliasReceiver != null){
                    context.unregisterReceiver(tagAliasReceiver);
                    tagAliasReceiver = null;
                }
            } catch (IllegalArgumentException e) {
                Logger.ww(TAG, "Receiver not registered, cannot call unregisterReceiver", e);
            } catch (Exception e) {
                Logger.ww(TAG, "other exception", e);
            }
            isRegistered.set(false);
            Logger.v(TAG, "unRegister tag alias callback");
        } else {
            Logger.v(TAG, "tagAliasCallbacks is not empty");
        }
    }

    public void onTagAliasResponse(Context context, long rid, int errorCode, Intent intent){
        Logger.v(TAG, "action - onTagAliasResponse rid:" + rid + " tagAliasCallbacks :" +
                TagAliasOperator.getInstance().getTagAliasCallbacks());
        if (ACTION_TAG_ALIAS_TIMEOUT.equals(intent.getAction())) {
            onTimeOut(context,errorCode,rid);
        } else {
            onFinish(context,errorCode, rid,intent);
        }
        unRegisterTagAliasCallback(context);
    }
    /**
     * 将jpush的intent转化为JPushMessage
     * */
    public JPushMessage parseTagAliasResponse2JPushMessage(Context context, Intent intent){
        long rid = intent.getLongExtra(KEY_TAGALIASOPERATOR_SEQID, -1);
        int errorCode = intent.getIntExtra(KEY_TAGALIASOPERATOR_CALLBACKCODE, 0);
        Logger.v(TAG, "parseTagAliasResponse2JPushMessage, errorCode:" + errorCode + " rid:" + rid);
        CallBackParams callBack = getTagAliasCallback(rid);
        if (callBack == null) {
            Logger.w(TAG, "tagalias callback is null; rid=" + rid);
            return null;
        }
        TagAliasOperator.getInstance().removeTagAliasCallback(rid);
        boolean checkBinderStateResult = false;
        try {
            if(errorCode == 0) {
                if (callBack.action == ACTION_TYPE_GET) {
//                protoType = intent.getIntExtra(KEY.PROTOTYPE,PROTO_TYPE_DEFAULT);
                    if (callBack.protoType == PROTO_TYPE_TAG) {
                        //TODO:: 此处tag可以达到1000*40 字节
                        List<String> tags = intent.getStringArrayListExtra(KEY.TAGS);
                        if (tags != null) {
                            callBack.tags = new HashSet<String>(tags);
                            Logger.d(TAG, "all tags was loaded, value:" + callBack.tags);
                        }
                    } else if (callBack.protoType == PROTO_TYPE_ALIAS) {
                        callBack.alias = intent.getStringExtra(KEY.ALIAS);
                        Logger.d(TAG, "alias was loaded, value:" + callBack.tags);
                    } else {
                    }
                } else if(callBack.action == ACTION_TYPE_VALIDE){
                    checkBinderStateResult = intent.getBooleanExtra(KEY.VALIDATED,false);
                }
            }
        }catch (Throwable e){
            Logger.d(TAG,"get tag or alias failed - error:"+e);
        }
        JPushMessage jPushMessage = new JPushMessage();
        jPushMessage.setProtoType(callBack.protoType);
        jPushMessage.setAction(callBack.action);
        jPushMessage.setErrorCode(errorCode);
        jPushMessage.setSequence(callBack.sequence);
        if(callBack.protoType == PROTO_TYPE_TAG){
            if(callBack.action == ACTION_TYPE_VALIDE){
                jPushMessage.setCheckTag(getOriginCheckTag(callBack));
                jPushMessage.setTagCheckStateResult(checkBinderStateResult);
                jPushMessage.setTagCheckOperator(true);
            }else{
                jPushMessage.setTags(callBack.tags);
            }
        }else if(callBack.protoType == PROTO_TYPE_PROS){
            try {
                String des = intent.getStringExtra(KEY_PARAM_MESSAGE_DES);
                if(!TextUtils.isEmpty(des)){
                    HashMap<String,Object> map=new HashMap();
                    JSONObject object=new JSONObject(des);
                    Iterator<String> iterator = object.keys();
                    while(iterator.hasNext()){
                        String key = (String)iterator.next();
                        map.put(key, object.get(key));
                    }
                    jPushMessage.setPros(map);
                }else {
                    jPushMessage.setPros(callBack.pros);
                }
            }catch (Throwable throwable){
                Logger.d(TAG,"pros des  failed - error:"+throwable);
                jPushMessage.setPros(callBack.pros);
            }

        }else{
            jPushMessage.setAlias(callBack.alias);
        }
        return jPushMessage;
    }
    /**
     * TagAliasOperator is time out
     */
    private void onTimeOut(Context context, int errorCode, long rid) {
        if(errorCode == JPushInterface.ErrorCode.TIMEOUT) {
            Logger.v(TAG, "action - onTimeout rid:" + rid);
        }else{
            Logger.v(TAG, "action - on send data over limit");
        }
        CallBackParams callBack = getTagAliasCallback(rid);
        if (callBack == null) {
            Logger.w(TAG, "tagalias callback is null; rid=" + rid);
            return;
        }
        removeTagAliasCallback(rid);
        invokeUserCallback(context,callBack, errorCode,false);
    }

    /**
     * TagAliasOperator is Finish
     */
    private void onFinish(Context context, int errorCode, long rid, Intent intent) {
        Logger.v(TAG, "SetAliasAndTags finish : errorCode:" + errorCode + " rid:" + rid);
        CallBackParams callBack = getTagAliasCallback(rid);
        if (callBack == null) {
            Logger.w(TAG, "tagalias callback is null; rid=" + rid);
            return;
        }
        TagAliasOperator.getInstance().removeTagAliasCallback(rid);
        boolean checkBinderState = false;
        try {
            if(intent!=null) {
                if (callBack.action == ACTION_TYPE_GET) {
//                protoType = intent.getIntExtra(KEY.PROTOTYPE,PROTO_TYPE_DEFAULT);
                    if (callBack.protoType == PROTO_TYPE_TAG) {
                        //TODO:: 此处tag可以达到1000*40 字节
                        List<String> tags = intent.getStringArrayListExtra(KEY.TAGS);
                        if (tags != null) {
                            callBack.tags = new HashSet<String>(tags);
                            Logger.d(TAG, "all tags was loaded, value:" + callBack.tags);
                        }
                    } else if (callBack.protoType == PROTO_TYPE_ALIAS) {
                        callBack.alias = intent.getStringExtra(KEY.ALIAS);
                        Logger.d(TAG, "alias was loaded, value:" + callBack.tags);
                    } else {
                    }
                } else if(callBack.action == ACTION_TYPE_VALIDE){
                    checkBinderState = intent.getBooleanExtra(KEY.VALIDATED,false);
                }
            }
        }catch (Throwable e){
            Logger.d(TAG,"get tag or alias failed - error:"+e);
        }
        invokeUserCallback(context,callBack, errorCode,checkBinderState);
    }

    /**
     * 调用开发者设置的回调方法
     * */
    private void invokeUserCallback(Context context, CallBackParams callBack, int errorCode, boolean checkTagBinderState){
        Logger.d(TAG,"action - invokeUserCallback, errorCode:"+errorCode+",callBack:"+callBack);
        if(callBack.protoType == PROTO_TYPE_DEFAULT){
            if (callBack.tagAliasCallBack != null) {
                callBack.tagAliasCallBack.gotResult(errorCode, callBack.alias, callBack.tags);
            }
        }else{
            Logger.w(TAG,"new proto type do not call user callback");
        }
    }

    private String getOriginCheckTag(CallBackParams callBack){
        if(callBack == null){
            Logger.w(TAG,"callBack was null");
            return null;
        }
        try {
            if(callBack.tags !=null && callBack.tags.size()>0){
                return (String) callBack.tags.toArray()[0];
            }
        }catch (Throwable e){
            Logger.d(TAG,"get origin check tag failed, error:"+e);
        }
        return null;
    }
    public void onError(Context context, int responseCode, long rid, CallBackParams callback) {
        if (callback != null){
            if(callback.protoType == PROTO_TYPE_DEFAULT) {
                if (null != callback.tagAliasCallBack) {
                    removeTagAliasCallback(rid);
                    callback.tagAliasCallBack.gotResult(responseCode, callback.alias, callback.tags);
                }
            }else {
                try {
                    Logger.d(TAG, "Action - onTagaliasTimeout");

                    Intent tagAliasIntent = new Intent();
                    String messageServiceClass = JPushConstants.getMessageReceiverClass(context);
                    if(!TextUtils.isEmpty(messageServiceClass)){
                        tagAliasIntent = new Intent(context,Class.forName(messageServiceClass));
                    }
                    tagAliasIntent.addCategory(context.getPackageName());
                    tagAliasIntent.setAction(JPushActionConstants.MessageReceiver.TAG_ALIAS_MESSAGE);
                    tagAliasIntent.setPackage(context.getPackageName());
                    if (callback.protoType == PROTO_TYPE_TAG) {
                        tagAliasIntent.putExtra(JPushActionConstants.MessageReceiver.KEY.KEY_PARAM_MESSAGE_TYPE,
                                JPushActionConstants.MessageReceiver.KEY.MESSAGE_TYPE_TAG_RSP);
                    } else {
                        tagAliasIntent.putExtra(JPushActionConstants.MessageReceiver.KEY.KEY_PARAM_MESSAGE_TYPE,
                                JPushActionConstants.MessageReceiver.KEY.MESSAGE_TYPE_ALIAS_RSP);
                    }
                    tagAliasIntent.putExtra(TagAliasReceiver.KEY_TAGALIASOPERATOR_CALLBACKCODE, responseCode);
                    tagAliasIntent.putExtra(TagAliasReceiver.KEY_TAGALIASOPERATOR_SEQID, rid);
                    JMessageReceiverHelper.selectSendMethod(context,tagAliasIntent);
//                    context.sendBroadcast(tagAliasIntent,context.getPackageName() + JPushInterface.PUSH_MESSAGE_PERMISSION_POSTFIX);
//                    context.startService(tagAliasIntent);
                } catch (Throwable e) {
                    Logger.ww(TAG, "onTagaliasTimeout error:" + e.getMessage());
                }
            }
        }
    }
}