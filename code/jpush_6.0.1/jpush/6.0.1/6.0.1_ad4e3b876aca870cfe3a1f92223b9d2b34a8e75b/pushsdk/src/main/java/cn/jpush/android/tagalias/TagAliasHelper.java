package cn.jpush.android.tagalias;

import android.app.Application;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Date;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentLinkedQueue;

import cn.jpush.android.briage.JPushActionConstants;
import cn.jpush.android.briage.JPushGobal;
import cn.jpush.android.api.CallBackParams;
import cn.jpush.android.api.JPushInterface;
import cn.jpush.android.cache.PushConfig;
import cn.jpush.android.helper.JCoreHelper;
import cn.jpush.android.helper.JMessageReceiverHelper;
import cn.jpush.android.helper.Logger;
import cn.jpush.android.helper.RequestIdGenerator;
import cn.jpush.android.local.JPushConstants;
import cn.jpush.android.proto.JPushCommands;
import cn.jpush.android.proto.JPushPackageInfoUtils;
import cn.jpush.android.service.TagAliasReceiver;
import cn.jpush.android.util.Patterns;

import static cn.jpush.android.briage.JPushActionConstants.TAGALIAS.ACTION_TYPE_ADD;
import static cn.jpush.android.briage.JPushActionConstants.TAGALIAS.ACTION_TYPE_CLEAN;
import static cn.jpush.android.briage.JPushActionConstants.TAGALIAS.ACTION_TYPE_DEFAULT;
import static cn.jpush.android.briage.JPushActionConstants.TAGALIAS.ACTION_TYPE_DEL;
import static cn.jpush.android.briage.JPushActionConstants.TAGALIAS.ACTION_TYPE_GET;
import static cn.jpush.android.briage.JPushActionConstants.TAGALIAS.ACTION_TYPE_SET;
import static cn.jpush.android.briage.JPushActionConstants.TAGALIAS.ACTION_TYPE_VALIDE;
import static cn.jpush.android.briage.JPushActionConstants.TAGALIAS.DEFAULT_MAX_NEW_PROTO_TAGS_LENGTH;
import static cn.jpush.android.briage.JPushActionConstants.TAGALIAS.DEFAULT_MAX_TAGS_LENGTH;
import static cn.jpush.android.briage.JPushActionConstants.TAGALIAS.DEFAULT_MAX_TAGS_NUM;
import static cn.jpush.android.briage.JPushActionConstants.TAGALIAS.KEY;
import static cn.jpush.android.briage.JPushActionConstants.TAGALIAS.KEY_JSON_CURR_PAGE;
import static cn.jpush.android.briage.JPushActionConstants.TAGALIAS.PROTO_TYPE_ALIAS;
import static cn.jpush.android.briage.JPushActionConstants.TAGALIAS.PROTO_TYPE_DEFAULT;
import static cn.jpush.android.briage.JPushActionConstants.TAGALIAS.PROTO_TYPE_PROS;
import static cn.jpush.android.briage.JPushActionConstants.TAGALIAS.PROTO_TYPE_PUSH_STATUS;
import static cn.jpush.android.briage.JPushActionConstants.TAGALIAS.PROTO_TYPE_TAG;
import static cn.jpush.android.briage.JPushActionConstants.TAGALIAS.STR_ACTION_TYPE_ADD;
import static cn.jpush.android.briage.JPushActionConstants.TAGALIAS.STR_ACTION_TYPE_CLEAN;
import static cn.jpush.android.briage.JPushActionConstants.TAGALIAS.STR_ACTION_TYPE_DEL;
import static cn.jpush.android.briage.JPushActionConstants.TAGALIAS.STR_ACTION_TYPE_GET;
import static cn.jpush.android.briage.JPushActionConstants.TAGALIAS.STR_ACTION_TYPE_SET;
import static cn.jpush.android.briage.JPushActionConstants.TAGALIAS.STR_ACTION_TYPE_VALIDE;

/**
 * Tag Alias逻辑处理
 */
public class TagAliasHelper {
    private final static String TAG = "TagAliasHelper";

    private static ConcurrentLinkedQueue<Long> tagAliasSequence = new ConcurrentLinkedQueue<Long>();

    public static final int TIME_OUT = 20 * 1000;


    /**
     * for user process
     **/
    public static void setAliasAndTags(Context context, String alias, Set<String> tags, CallBackParams callback) {
        long rid = RequestIdGenerator.generatorRequstId();
        if (null != callback) {
            TagAliasOperator.getInstance().putTagAliasCallbacks(context,rid, callback);
        }
        if (!(context instanceof Application)) {
            context = context.getApplicationContext();
        }
        if(callback != null && callback.protoType == PROTO_TYPE_DEFAULT) {
            TagAliasOperator.getInstance().registerBroadCast(context);
        }
        Bundle bundle = new Bundle();
        bundle.putString(KEY.ALIAS, alias);
        ArrayList<String> tempTag = null;
        if (tags != null) {
            tempTag = new ArrayList<String>(tags);
        }
        bundle.putStringArrayList(KEY.TAGS, tempTag);
        if (callback != null && ((callback.protoType == PROTO_TYPE_PROS && callback.pros != null) || (callback.protoType == PROTO_TYPE_PUSH_STATUS))) {
            bundle.putSerializable(KEY.CALLBACK, callback);
        }
        bundle.putLong(KEY.SEQ, rid);
        //TODO:: 换成string的原因是因为当发生异常时获取端可以通过null辨识出来
        bundle.putString(KEY.PROTO_TYPE, (callback!=null? callback.protoType:PROTO_TYPE_DEFAULT)+"");
        bundle.putString(KEY.ACTION_TYPE, (callback!=null? callback.action:ACTION_TYPE_DEFAULT)+"");
        Logger.d(TAG,"setAliasAndTags bundle="+bundle);
        JCoreHelper.runActionWithService(context, JPushGobal.SDK_TYPE, JPushActionConstants.ACTION.ACTION_TAGALIAS,bundle);
    }

    /**
     * Filter original tags to get valid tags recognized by JPush
     */
    public static Set<String> filterValidTags(Set<String> tags) {
        if (null == tags) return null;
        if (tags.isEmpty()) return tags; //empty set all delete all the tags

        Set<String> retTags = new LinkedHashSet<String>();
        int i = 0;
        for (String tag : tags) {
            if (!TextUtils.isEmpty(tag) && Patterns.isValidTagAndAlais(tag)) {
                retTags.add(tag);
                i++;
                if (i >= DEFAULT_MAX_TAGS_NUM) {
                    Logger.ww(TAG, "The lenght of tags maybe more than " + DEFAULT_MAX_TAGS_NUM + ".");
                    return retTags; // the max size of tag is 1000.
                }
            } else {
                Logger.ee(TAG, "Invalid tag : " + tag);
            }
        }
        return retTags;
    }

    public static String getStringTags(Set<String> tags) {
        if (null == tags) return null;
        if (tags.isEmpty()) return ""; //empty set all delete all the tags
        String stags = null;
        int i = 0;
        for (String tag : tags) {
            if (!TextUtils.isEmpty(tag) && Patterns.isValidTagAndAlais(tag)) {
                if (null == stags) {
                    stags = tag;
                } else {
                    stags = stags + "," + tag;
                }
                i++;
                if (i >= DEFAULT_MAX_TAGS_NUM)
                    return stags; // the max size of tag is 1000.
            } else {
                Logger.ee(TAG, "Invalid tag: " + tag);
            }
        }

        //if (null == stags) return "";      // server will delete all tags

        return stags;
    }

    /**
     * 老的tag、alias接口
     * @param context
     * @param alias
     * @param tags
     * @param callback
     * @param protoType
     * @param action
     */
//    public static void setAliasAndTagsWithCallBack(Context context, String alias, Set<String> tags, TagAliasCallback callback, int protoType, int action) {
//        if (null == context) throw new IllegalArgumentException("NULL context");//
//        setAliasAndTags(context, alias, tags, new CallBackParams(alias, tags, callback, System.currentTimeMillis(), protoType, action));
//    }
//
//    public static void setAliasWithCallBack(Context context, int sequence, String alias, int protoType, int action) {
//        if (null == context) throw new IllegalArgumentException("NULL context");//
//        setAliasAndTags(context, alias, null, new CallBackParams(sequence, alias, System.currentTimeMillis(), protoType, action));
//    }
//    public static void setTagsWithCallBack(Context context, int sequence, Set<String> tags, int protoType, int action) {
//        if (null == context) throw new IllegalArgumentException("NULL context");//
//        setAliasAndTags(context, null, tags, new CallBackParams(sequence, tags, System.currentTimeMillis(), protoType, action));
//    }

    /**
     * 该方法在pushservice进程调用，避免多进程导致DEFAULT_MAX_TAGS_LENGTH的值不一致的问题
     */
    private static boolean checkLengthOfTags(String tags, boolean isNewTagProto) {
        int length = 0;
        if (!TextUtils.isEmpty(tags)) length += tags.getBytes().length;
        Logger.v(TAG, "tags length:" + length);
        return (isNewTagProto? (length <= DEFAULT_MAX_NEW_PROTO_TAGS_LENGTH) : (length <= DEFAULT_MAX_TAGS_LENGTH));
    }

    /**
     * check tag/alias的频率限制
     *
     * @param time 设置tag的时间
     * @return int [0: 有效时间, 1:太频繁 , 2: 传入比之前设置的时间更小的时间]
     */
    private static int isSetTagAliasInValidTime(long time) {
        if (tagAliasSequence.size() < 10) {
            tagAliasSequence.offer(time);
            return 0;
        }

        long oldestTime = tagAliasSequence.element();
        long tempTime = time - oldestTime;
        if (tempTime < 0) {
            tagAliasSequence.clear();
            return 2;
        }
        if (tempTime > 10000) {

            while (tagAliasSequence.size() >= 10) {
                tagAliasSequence.poll();
            }
            tagAliasSequence.offer(time);
            return 0;
        }
        return 1;
    }

    /**================================================================================*/
    /**================================================================================*/
    /**================================================================================*/

    /**
     * for pushservice process
     */
    public static void onPushServiceTagAliasAction(Context context, Bundle bundle) {

        String alias = bundle.getString(KEY.ALIAS);
        ArrayList<String> tag = bundle.getStringArrayList(KEY.TAGS);
        CallBackParams callback = (CallBackParams) bundle.getSerializable(KEY.CALLBACK);
        long seqId = bundle.getLong(KEY.SEQ, 0);
        int proto = PROTO_TYPE_DEFAULT;
        int action = ACTION_TYPE_DEFAULT;
        try {
            proto = Integer.parseInt(bundle.getString(KEY.PROTO_TYPE));
        } catch (Throwable e) {
            Logger.w(TAG, "load tag/alias proto type failed - error:" + e);
            NotifyTagAliasError(context, proto, JPushInterface.ErrorCode.UNKNOWN_ERROR, seqId);
        }
        try {
            action = Integer.parseInt(bundle.getString(KEY.ACTION_TYPE));
        } catch (Throwable e) {
            Logger.w(TAG, "load tag/alias action type failed - error:" + e);
            NotifyTagAliasError(context, proto, JPushInterface.ErrorCode.UNKNOWN_ERROR, seqId);
        }
        if (proto == PROTO_TYPE_PUSH_STATUS) {
            if (PushConfig.checkStoped(context, 0)) {
                JPushStatusUtils.dealCallBack(context, 1,action);
                return;
            }
        }
        if (PushConfig.isStoped(context)) {
            NotifyTagAliasError(context, proto, JPushInterface.ErrorCode.PUSH_STOPED, seqId,action);
            return;
        }
        int checkRet = isSetTagAliasInValidTime(System.currentTimeMillis());
        if (checkRet != 0) {
            if (checkRet == 1) {
                Logger.w(TAG, "set tags/alias too soon,over 10 times in 10s");
            } else {
                Logger.w(TAG, "set tags/alias failed,time shaft error，please try again");
            }
            NotifyTagAliasError(context,proto,
                    (checkRet == 1 ? JPushInterface.ErrorCode.INVOKE_TOO_SOON : JPushInterface.ErrorCode.INCORRECT_TIME),
                    seqId,action);
            return;
        }
        if (TagAliasNewProtoRetryHelper.getInstance().isTagAliasActionFreezed(context, proto, seqId,action)) {
            TagAliasHelper.NotifyTagAliasError(context, proto, JPushInterface.ErrorCode.ERROR_CODE_SERVER_UNAVAILABLE, seqId,action);
            return;
        }
        String tagaliasRequest = null;
        if (proto == PROTO_TYPE_DEFAULT) {
            Logger.d(TAG,"old tag/alias proto");
            tagaliasRequest = handleOldTagAndAliasProto(context,tag,alias,seqId);
        } else if(proto == PROTO_TYPE_TAG) {
            tagaliasRequest = handleNewTagProto(context,tag,seqId,action,-1,-1);
        } else if (proto == PROTO_TYPE_ALIAS) {
            tagaliasRequest = handleNewAliasProto(context,alias,seqId,action);
        } else if (proto == PROTO_TYPE_PROS) {
            tagaliasRequest = handlePropertyProto(context,callback.pros,seqId,action);
        }else if (proto == PROTO_TYPE_PUSH_STATUS) {

        }
        Logger.d(TAG,"onPushServiceTagAliasAction request="+tagaliasRequest);
        //新的ta/alias协议增加重试以及分包规则
        if(tagaliasRequest!=null && (proto == PROTO_TYPE_TAG || proto == PROTO_TYPE_ALIAS)){
            if(TagAliasNewProtoRetryHelper.getInstance().isProtoTypeOperatorAllow(proto)) {
                TagAliasNewProtoRetryHelper.getInstance().createNewCacheNode(proto, action, seqId, tag, alias,null);
            }else{
                //新的tagalias接口因为后台不能解决时序的问题,有sdk来处理,sdk策略是Tag或者alias操作不能并发设置了
                Logger.w(TAG,(proto == PROTO_TYPE_TAG ? "tag" : "alias")+" is operatoring, please wait last operator complete");
                TagAliasHelper.NotifyTagAliasError(context,
                                                    proto,
                                                    (proto == PROTO_TYPE_TAG ? JPushInterface.ErrorCode.ERROR_CODE_TAG_OPERATORING: JPushInterface.ErrorCode.ERROR_CODE_ALIAS_OPERATORING),
                                                    seqId);
                return;
            }
        }
        if(tagaliasRequest!=null && (proto==PROTO_TYPE_PROS)){
            if(TagAliasNewProtoRetryHelper.getInstance().isProtoTypeOperatorAllow(proto)) {
                TagAliasNewProtoRetryHelper.getInstance().createNewCacheNode(proto, action, seqId, tag, alias,callback.pros);
            }else{
                //新的tagalias接口因为后台不能解决时序的问题,有sdk来处理,sdk策略是Tag或者alias操作不能并发设置了
                Logger.w(TAG,"pros is operatoring, please wait last operator complete");
                TagAliasHelper.NotifyTagAliasError(context, proto,JPushInterface.ErrorCode.ERROR_CODE_PROPERTIES_OPERATORING,seqId);
                return;
            }
        }
        if ((proto == PROTO_TYPE_PUSH_STATUS)) {
            if (TagAliasNewProtoRetryHelper.getInstance().isProtoTypeOperatorAllow(proto)) {
                TagAliasNewProtoRetryHelper.getInstance().createNewCacheNode(proto, action, seqId, null, null, null);
            } else {
                //新的tagalias接口因为后台不能解决时序的问题,有sdk来处理,sdk策略是Tag或者alias操作不能并发设置了
                Logger.w(TAG, "push status is operatoring, please wait last operator complete");
                TagAliasHelper.NotifyTagAliasError(context, proto, JPushInterface.ErrorCode.ERROR_CODE_PROPERTIES_OPERATORING, seqId,action);
                return;
            }
        }
        if(proto == PROTO_TYPE_PROS){
            onProsRequest(context,seqId,tagaliasRequest,callback.action);
        } else if (proto == PROTO_TYPE_PUSH_STATUS) {
            onPushStatusRequest(context, seqId, callback.action);
        } else {
            onTagAliasRequest(context,proto,seqId,tagaliasRequest);
        }
    }
    protected static void onPushStatusRequest(Context context, long seqId, int protoType) {
        Logger.dd(TAG, " protoType=" + protoType);
        byte[] bytes = JPushPackageInfoUtils.packagePushStatus(protoType);
        JCoreHelper.sendRequest(context, JPushGobal.SDK_TYPE, JPushCommands.PushStatus.CMD, JPushCommands.PushStatus.VERSION, seqId, TIME_OUT, bytes);
    }

    protected static void onProsRequest(Context context, long seqId, String tagaliasRequest, int protoType) {
        Logger.dd(TAG,"pros:"+tagaliasRequest+" protoType="+protoType);
        if(tagaliasRequest!=null){
            byte[] bytes = JPushPackageInfoUtils.packageProsInfo(protoType, tagaliasRequest);
            JCoreHelper.sendRequest(context, JPushGobal.SDK_TYPE,JPushCommands.Pros.CMD,JPushCommands.Pros.VERSION,seqId,TIME_OUT,bytes);
        }else{
            Logger.w(TAG,"prosRequest was null");
        }
    }

    /**
     * 处理tagAliasRequest的请求
     * */
    protected static void  onTagAliasRequest(Context context,int proto,long seq, String tagaliasRequest){
        Logger.dd(TAG,"tagalias:"+tagaliasRequest);
        if(tagaliasRequest!=null){
            int cmd = proto==PROTO_TYPE_DEFAULT? JPushCommands.TagAlias.CMD:(proto==PROTO_TYPE_TAG? JPushCommands.Tag.CMD: JPushCommands.Alias.CMD);
            int ver = proto==PROTO_TYPE_DEFAULT? JPushCommands.TagAlias.VERSION:(proto==PROTO_TYPE_TAG? JPushCommands.Tag.VERSION: JPushCommands.Alias.VERSION);
            byte[] bytes = JPushPackageInfoUtils.packageTagAliasInfo(JCoreHelper.getAppKey(context), cmd, tagaliasRequest);
            JCoreHelper.sendRequest(context, JPushGobal.SDK_TYPE,cmd,ver,seq,TIME_OUT,bytes);
        }else{
            Logger.w(TAG,"tagaliasRequest was null");
        }
    }

    public static void NotifyTagAliasError(Context context, int protoType, int code, long rid,int actionType) {
        try {
            if (protoType == PROTO_TYPE_PUSH_STATUS) {
                JPushStatusUtils.dealCallBack(context,code,actionType);
                return;
            }
            Intent tagAliasIntent = new Intent();
            tagAliasIntent.addCategory(context.getPackageName());
            tagAliasIntent.setPackage(context.getPackageName());
            if (protoType == PROTO_TYPE_DEFAULT) {
                tagAliasIntent.setAction(TagAliasReceiver.ACTION_TAG_ALIAS_CALLBACK);
            } else {
                tagAliasIntent.setAction(JPushActionConstants.MessageReceiver.TAG_ALIAS_MESSAGE);
                String messageServiceClass = JPushConstants.getMessageReceiverClass(context);
                tagAliasIntent.setClass(context, Class.forName(messageServiceClass));
                if (protoType == PROTO_TYPE_TAG) {
                    tagAliasIntent.putExtra(JPushActionConstants.MessageReceiver.KEY.KEY_PARAM_MESSAGE_TYPE,
                            JPushActionConstants.MessageReceiver.KEY.MESSAGE_TYPE_TAG_RSP);
                } else if (protoType == PROTO_TYPE_PROS) {
                    tagAliasIntent.putExtra(JPushActionConstants.MessageReceiver.KEY.KEY_PARAM_MESSAGE_TYPE,
                            JPushActionConstants.MessageReceiver.KEY.MESSAGE_TYPE_PROS_RSP);
                } else {
                    tagAliasIntent.putExtra(JPushActionConstants.MessageReceiver.KEY.KEY_PARAM_MESSAGE_TYPE,
                            JPushActionConstants.MessageReceiver.KEY.MESSAGE_TYPE_ALIAS_RSP);
                }
            }
            tagAliasIntent.putExtra(TagAliasReceiver.KEY_TAGALIASOPERATOR_CALLBACKCODE, code);
            tagAliasIntent.putExtra(TagAliasReceiver.KEY_TAGALIASOPERATOR_SEQID, rid);
            JMessageReceiverHelper.selectSendMethod(context,tagAliasIntent);
//            context.sendBroadcast(tagAliasIntent, context.getPackageName() + JPushInterface.PUSH_MESSAGE_PERMISSION_POSTFIX);
//            context.startService(tagAliasIntent);
        } catch (Throwable e) {
            Logger.ww(TAG, "NotifyTagAliasError:" + e.getMessage());
        }
    }
    public static void NotifyTagAliasError(Context context, int protoType, int code, long rid) {
       NotifyTagAliasError(context,protoType,code,rid,-1);
    }
    /**
     * 判断alias是否全部是有效字符
     * */
    private static boolean checkAlias(Context context, int proto, String alias, long seqId){
        int aliasCode = Patterns.checkAlias(alias);
        if (aliasCode != 0) {
            Logger.dd(TAG, "Invalid alias: " + alias + ", will not set alias this time.");
            NotifyTagAliasError(context,proto,aliasCode, seqId);
            return false;
        }
        return true;
    }
    /**
     * 判断tags是否全部是有效字符
     * */
    private static boolean checkTags(Context context, int proto, Set<String> tags, long seqId){
        int tagsCode = Patterns.checkTags(tags);
        if (tagsCode != 0) {
            Logger.dd(TAG, "Invalid tags, " + "will not set tags this time.");
            NotifyTagAliasError(context, proto,tagsCode, seqId);
            return false;
        }
        return true;
    }
    /**
     * 判断所有tag大小是否在有效范围内
     * */
    private static boolean checkTagsSize(Context context, String stags, long seqId, int protoType){
        if (null != stags && !checkLengthOfTags(stags.replaceAll(",", ""),protoType!=PROTO_TYPE_DEFAULT)) {
            NotifyTagAliasError(context, protoType, JPushInterface.ErrorCode.TOO_LONG_TAGALIAS, seqId);
            Logger.ww(TAG, "The length of tags should be less than " + (protoType!=PROTO_TYPE_DEFAULT? DEFAULT_MAX_NEW_PROTO_TAGS_LENGTH : DEFAULT_MAX_TAGS_LENGTH) + " bytes.");
            return false;
        }
        return true;
    }
    /**
     * tag/alias 老的未分离的协议
     * */
    private static String handleOldTagAndAliasProto(Context context, List<String> tag, String alias, long seqId){
        Set<String> tags = null;
        if (tag != null) {
            tags = new HashSet<String>(tag);
        }
        if (null != alias && !checkAlias(context,PROTO_TYPE_DEFAULT,alias,seqId)){
            return null;
        }
        if (null != tags && !checkTags(context,PROTO_TYPE_DEFAULT,tags,seqId)) {
           return null;
        }

        String stags = getStringTags(tags);
        if (!checkTagsSize(context,stags,seqId,PROTO_TYPE_DEFAULT)) {
            return null;
        }
        if (null == stags && null == alias) {
            Logger.ee(TAG, "NULL alias and tags. Give up action.");
            NotifyTagAliasError(context, PROTO_TYPE_DEFAULT, JPushInterface.ErrorCode.NULL_TAGANDALIAS, seqId);
            return null;
        }
        Logger.dd(TAG, "action:setAliasAndTags - alias:" + alias + ", tags:" + stags);
        try {
            JSONObject jsonTagalias = new JSONObject();
            jsonTagalias.put("platform", "a");
            if (null != alias) {
                jsonTagalias.put("alias", alias);
            }
            if (null != tags) {
                jsonTagalias.put("tags", stags);
            }
            String tagalias = jsonTagalias.toString();
            Logger.d(TAG,"tagalias str:"+tagalias);
            if(!TextUtils.isEmpty(tagalias)) {
                return tagalias;
            }else{
                Logger.d(TAG,"tagalias request action was empty");
            }
        }catch (Throwable e){
            Logger.w(TAG, "tagalias exception:" + e);
            NotifyTagAliasError(context, PROTO_TYPE_DEFAULT, JPushInterface.ErrorCode.UNKNOWN_ERROR, seqId);
        }
        return  null;
    }
    /**
     * 新tag协议
     * */
    protected static String handleNewTagProto(Context context, List<String> tags, long seqId, int actionType, int totalPage, int currPage){
        if(actionType!=ACTION_TYPE_DEFAULT){
            try {
                JSONObject jsonObject = loadTagAliasBaseJSONObject(actionType);
                if (isNeedCheckTag(PROTO_TYPE_TAG, actionType)) {
                    if(null == tags || tags.isEmpty()){
                        Logger.ee(TAG, "tags was empty. Give up action.");
                        NotifyTagAliasError(context, PROTO_TYPE_TAG, JPushInterface.ErrorCode.NULL_TAGANDALIAS, seqId);
                        return null;
                    }
                    HashSet<String> tagSet = new HashSet<String>(tags);
                    //判断tags中是否全部是有效字符
                    if (!checkTags(context,PROTO_TYPE_TAG,tagSet,seqId)) {
                        return null;
                    }

                    String stags = getStringTags(tagSet);
                    //查看tags是否在有效大小范围内
                    if (!checkTagsSize(context,stags,seqId,PROTO_TYPE_TAG)) {
                        return null;
                    }
                    if(actionType == ACTION_TYPE_VALIDE) {
                        if(TextUtils.isEmpty(stags)){
                            Logger.ee(TAG, "stags was empty. Give up action.");
                            NotifyTagAliasError(context,PROTO_TYPE_TAG, JPushInterface.ErrorCode.NULL_TAGANDALIAS, seqId);
                            return null;
                        }else {
                            jsonObject.put("tags", stags);
                        }
                    }else{
                        JSONArray tagsJson = new JSONArray();
                        for (String tag : tags) {
                            tagsJson.put(tag);
                        }
                        jsonObject.put("tags", tagsJson);
                    }
                }
                if(actionType == ACTION_TYPE_GET){
                    jsonObject.put(KEY_JSON_CURR_PAGE, (currPage == -1 ? 1: currPage));
                }
                String tagalias = jsonObject.toString();
                Logger.d(TAG,"tag str:"+tagalias);
                if(!TextUtils.isEmpty(tagalias)) {
                    return tagalias;
                }else{
                    Logger.d(TAG,"tag request action was empty");
                }
            }catch (Throwable e){
                Logger.w(TAG, "tag exception:" + e);
                NotifyTagAliasError(context,PROTO_TYPE_TAG, JPushInterface.ErrorCode.UNKNOWN_ERROR, seqId);
            }
        }else{
            Logger.e(TAG,"unsupport tag action type");
            NotifyTagAliasError(context,PROTO_TYPE_TAG, JPushInterface.ErrorCode.UNKNOWN_ERROR, seqId);
        }
        return null;
    }
    /**
     * 新pros协议
     * */
    protected static String handlePropertyProto(Context context, Map<String,Object> pros, long seqId, int actionType){
        if(isValidePropertyAction(actionType)){
            try {
                JSONObject jsonObject = new JSONObject();
                JSONObject unsupport = new JSONObject();
                 //clean 所有property，直接返回空，不需要后续校验
                if(actionType==JPushActionConstants.PushProperty.ACTION_TYPE_CLEAN){
                    return jsonObject.toString();
                };
                if(pros.isEmpty()){
                    Logger.ee(TAG, "pros was empty. Give up action.");
                    NotifyTagAliasError(context,PROTO_TYPE_PROS, JPushInterface.ErrorCode.NULL_TAGANDALIAS, seqId);
                    return null;
                }
                for(Map.Entry entry: pros.entrySet()){
                    String key = (String) entry.getKey();
                    if(TextUtils.isEmpty(key)){
                        Logger.ee(TAG, "pros key was empty. Give up action.");
                        NotifyTagAliasError(context,PROTO_TYPE_PROS, JPushInterface.ErrorCode.NULL_TAGANDALIAS, seqId);
                        return null;
                    }
                    Object value = entry.getValue();
                    if(value instanceof Integer||value instanceof Boolean){
                        jsonObject.put(key, value+"");
                    }else if(value instanceof Date ){
                        jsonObject.put(key, ((Date) value).getTime()+"");
                    }else if(value instanceof String){
                        jsonObject.put(key, value);
                    }else {
                        unsupport.put(key,value);
                    }
                }
                String unString = unsupport.toString();
                if(!TextUtils.isEmpty(unString)&&!unString.equals("{}")){
                    onRecvTagAliasCallBack(context, unString,PROTO_TYPE_PROS,seqId,JPushInterface.ErrorCode.ERROR_CODE_PROPERTY_ERROR);
                    return null;
                }
                if(!TextUtils.isEmpty(jsonObject.toString())){
                    return jsonObject.toString();
                }
                Logger.d(TAG,"pros request action was empty");
            }catch (Throwable e){
                Logger.w(TAG, "pros exception:" + e);
                NotifyTagAliasError(context,PROTO_TYPE_PROS, JPushInterface.ErrorCode.UNKNOWN_ERROR, seqId);
            }
        }else{
            Logger.e(TAG,"unsupport pros action type");
            NotifyTagAliasError(context,PROTO_TYPE_PROS, JPushInterface.ErrorCode.UNKNOWN_ERROR, seqId);
        }
        return null;
    }
    /**
     * 新alis协议
     * */
    protected static String handleNewAliasProto(Context context, String alias, long seqId, int actionType){
        if(isValideAliasAction(actionType)){
            try {
                JSONObject jsonObject = loadTagAliasBaseJSONObject(actionType);
                if (isNeedCheckAlias(PROTO_TYPE_ALIAS, actionType)) {
                    if(TextUtils.isEmpty(alias)){
                        Logger.ee(TAG, "alias was empty. Give up action.");
                        NotifyTagAliasError(context,PROTO_TYPE_ALIAS, JPushInterface.ErrorCode.NULL_TAGANDALIAS, seqId);
                        return null;
                    }
                    //判断alias中是否全部是有效字符
                    if (!checkAlias(context,PROTO_TYPE_ALIAS,alias,seqId)) {
                        return null;
                    }
                    jsonObject.put("alias",alias);
                }
                String tagalias = jsonObject.toString();
                Logger.d(TAG,"alias str:"+tagalias);
                if(!TextUtils.isEmpty(tagalias)) {
                    return tagalias;
                }else{
                    Logger.d(TAG,"alias request action was empty");
                }
            }catch (Throwable e){
                Logger.w(TAG, "alias exception:" + e);
                NotifyTagAliasError(context,PROTO_TYPE_ALIAS, JPushInterface.ErrorCode.UNKNOWN_ERROR, seqId);
            }
        }else{
            Logger.e(TAG,"unsupport alias action type");
            NotifyTagAliasError(context,PROTO_TYPE_ALIAS, JPushInterface.ErrorCode.UNKNOWN_ERROR, seqId);
        }
        return null;
    }
    private static JSONObject loadTagAliasBaseJSONObject(int actionType) throws JSONException {
        JSONObject jsonObject = new JSONObject();
        jsonObject.put("platform", "a");
        jsonObject.put("op", getOPStrWithActionType(actionType));
        return jsonObject;
    }
    /**
     * 获取action对应的str
     * */
    private static String getOPStrWithActionType(int actionType) {
        switch (actionType) {
            case ACTION_TYPE_ADD:
                return STR_ACTION_TYPE_ADD;
            case ACTION_TYPE_SET:
                return STR_ACTION_TYPE_SET;
            case ACTION_TYPE_DEL:
                return STR_ACTION_TYPE_DEL;
            case ACTION_TYPE_CLEAN:
                return STR_ACTION_TYPE_CLEAN;
            case ACTION_TYPE_GET:
                return STR_ACTION_TYPE_GET;
            case ACTION_TYPE_VALIDE:
                return STR_ACTION_TYPE_VALIDE;
            default:
                return null;
        }
    }

    /**
     * 根据actionType来判断是否需要check tag
     */
    private static boolean isNeedCheckTag(int proto, int actionType) {
        return proto == PROTO_TYPE_TAG &&
                (actionType == ACTION_TYPE_ADD ||
                        actionType == ACTION_TYPE_SET ||
                        actionType == ACTION_TYPE_DEL ||
                        actionType == ACTION_TYPE_VALIDE);
    }
    /**
     * 是否需要check alias
     * */
    private static boolean isNeedCheckAlias(int proto, int actionType) {
        return proto == PROTO_TYPE_ALIAS && actionType == ACTION_TYPE_SET;
    }
    /**
     * 是否是有效的alias的action
     * */
    private static boolean isValideAliasAction(int actionType){
        return actionType == ACTION_TYPE_SET || actionType == ACTION_TYPE_DEL || actionType == ACTION_TYPE_GET;
    }
    /**
     * 是否是有效的pros的action
     * */
    private static boolean isValidePropertyAction(int actionType){
        return actionType == JPushActionConstants.PushProperty.ACTION_TYPE_SET
                || actionType == JPushActionConstants.PushProperty.ACTION_TYPE_DEL
                || actionType ==JPushActionConstants.PushProperty. ACTION_TYPE_CLEAN;
    }
    /**
     * @param context
     * @param msgContent tag/alias接收到的json
     * @param protoType tag/alias 的协议类型
     * @param rid  reques id,老版本会在json中返回,新协议则在header中返回
     * @return TODO::老的协议rid会从json中返回,tag/alias协议分离后rid从response中的header中返回
     * */
    public static long onRecvTagAliasCallBack(Context context, String msgContent, int protoType, long rid,int code) {
        return onRecvTagAliasCallBack(context, msgContent, protoType, rid, code, -1000);
    }

    public static long onRecvTagAliasCallBack(Context context, String msgContent, int protoType, long rid,int code,int status) {
        Logger.d(TAG, "action - onRecvTagAliasCallBack");
        try {
            if (protoType == PROTO_TYPE_PUSH_STATUS) {
                JPushStatusUtils.dealCallBack(context, rid, code, status);
                return rid;
            }
            JSONObject tagAliasRspJsonObject=null;
            if(protoType!=PROTO_TYPE_PROS){
                 tagAliasRspJsonObject = new JSONObject(msgContent);
                 code = tagAliasRspJsonObject.optInt("code", JPushInterface.ErrorCode.UNKNOWN_ERROR);
                if(protoType == PROTO_TYPE_DEFAULT) {
                    rid = tagAliasRspJsonObject.optLong("sequence");
                }
            }
            Intent tagAliasIntent = new Intent();
            /**
             * JPushInterface.ACTION_NOTIFICATION_RECEIVED_PROXY
             * 设置此action是为了避免更新用户使用文档
             * */
            if(protoType == PROTO_TYPE_DEFAULT) {
                tagAliasIntent.setAction(TagAliasReceiver.ACTION_TAG_ALIAS_CALLBACK);
            }else{
                String messageServiceClass = JPushConstants.getMessageReceiverClass(context);
                if(!TextUtils.isEmpty(messageServiceClass)){
                    tagAliasIntent = new Intent(context,Class.forName(messageServiceClass));
                }
                tagAliasIntent.setAction(JPushActionConstants.MessageReceiver.TAG_ALIAS_MESSAGE);
                if(protoType == PROTO_TYPE_TAG) {
                    tagAliasIntent.putExtra(JPushActionConstants.MessageReceiver.KEY.KEY_PARAM_MESSAGE_TYPE,
                            JPushActionConstants.MessageReceiver.KEY.MESSAGE_TYPE_TAG_RSP);
                }else if(protoType == PROTO_TYPE_PROS){
                    tagAliasIntent.putExtra(JPushActionConstants.MessageReceiver.KEY.KEY_PARAM_MESSAGE_TYPE,
                            JPushActionConstants.MessageReceiver.KEY.MESSAGE_TYPE_PROS_RSP);
                    tagAliasIntent.putExtra(JPushActionConstants.MessageReceiver.KEY.KEY_PARAM_MESSAGE_DES,
                            msgContent);
                }else{
                    tagAliasIntent.putExtra(JPushActionConstants.MessageReceiver.KEY.KEY_PARAM_MESSAGE_TYPE,
                            JPushActionConstants.MessageReceiver.KEY.MESSAGE_TYPE_ALIAS_RSP);
                }
            }
            tagAliasIntent.addCategory(context.getPackageName());
            tagAliasIntent.putExtra(KEY.PROTO_TYPE, protoType);
            tagAliasIntent.setPackage(context.getPackageName());
            tagAliasIntent.putExtra(TagAliasReceiver.KEY_TAGALIASOPERATOR_CALLBACKCODE, code);
            tagAliasIntent.putExtra(TagAliasReceiver.KEY_TAGALIASOPERATOR_SEQID, rid);
            //给新协议处理,如果返回的intent不为空,则代表此处流程不需要继续
            Intent intent = (protoType != PROTO_TYPE_PROS)?
                    TagAliasNewProtoRetryHelper.getInstance().onTagAliasResponse(context,rid,code,tagAliasRspJsonObject,tagAliasIntent)
                    :TagAliasNewProtoRetryHelper.getInstance().onProsResponse(context,rid,code,tagAliasIntent);
            if(intent != null) {
                JMessageReceiverHelper.selectSendMethod(context,intent);

//                context.sendBroadcast(intent,context.getPackageName() + JPushInterface.PUSH_MESSAGE_PERMISSION_POSTFIX);
//                context.startService(intent);
            }
            return rid;
        } catch (Throwable e) {
            Logger.w(TAG, "tagalias msgContent:" + msgContent);
        }
        return -1;
    }


}
