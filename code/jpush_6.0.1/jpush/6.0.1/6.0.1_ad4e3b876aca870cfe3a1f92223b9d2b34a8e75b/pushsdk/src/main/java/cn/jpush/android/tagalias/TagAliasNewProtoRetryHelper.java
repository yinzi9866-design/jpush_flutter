package cn.jpush.android.tagalias;

import android.content.Context;
import android.content.Intent;
import android.text.TextUtils;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import cn.jpush.android.briage.JPushActionConstants;
import cn.jpush.android.api.JPushInterface;
import cn.jpush.android.cache.PushConfig;
import cn.jpush.android.helper.Logger;
import cn.jpush.android.service.TagAliasReceiver;

import static cn.jpush.android.briage.JPushActionConstants.TAGALIAS.ACTION_TYPE_GET;
import static cn.jpush.android.briage.JPushActionConstants.TAGALIAS.ACTION_TYPE_VALIDE;
import static cn.jpush.android.briage.JPushActionConstants.TAGALIAS.KEY;
import static cn.jpush.android.briage.JPushActionConstants.TAGALIAS.KEY_JSON_CURR_PAGE;
import static cn.jpush.android.briage.JPushActionConstants.TAGALIAS.KEY_JSON_TOTAL_PAGE;
import static cn.jpush.android.briage.JPushActionConstants.TAGALIAS.KEY_JSON_VALIDATED;
import static cn.jpush.android.briage.JPushActionConstants.TAGALIAS.PROTO_TYPE_ALIAS;
import static cn.jpush.android.briage.JPushActionConstants.TAGALIAS.PROTO_TYPE_DEFAULT;
import static cn.jpush.android.briage.JPushActionConstants.TAGALIAS.PROTO_TYPE_PROS;
import static cn.jpush.android.briage.JPushActionConstants.TAGALIAS.PROTO_TYPE_PUSH_STATUS;
import static cn.jpush.android.briage.JPushActionConstants.TAGALIAS.PROTO_TYPE_TAG;
import static cn.jpush.android.briage.JPushActionConstants.TAGALIAS.ERROR_CODE_APPKEY_NOT_AUTH_TO_SET_PROPERTY;
import static cn.jpush.android.briage.JPushActionConstants.TAGALIAS.SERVER_ERROR_CODE_BLACKLIST;
import static cn.jpush.android.briage.JPushActionConstants.TAGALIAS.SERVER_ERROR_CODE_INTERNAL_ERROR;
import static cn.jpush.android.briage.JPushActionConstants.TAGALIAS.SERVER_ERROR_CODE_INVALIDREQ;
import static cn.jpush.android.briage.JPushActionConstants.TAGALIAS.SERVER_ERROR_CODE_INVALIDUSER;
import static cn.jpush.android.briage.JPushActionConstants.TAGALIAS.SERVER_ERROR_CODE_INVALID_PAGE;
import static cn.jpush.android.briage.JPushActionConstants.TAGALIAS.SERVER_ERROR_CODE_PROPERTY_ERROR;
import static cn.jpush.android.briage.JPushActionConstants.TAGALIAS.SERVER_ERROR_CODE_REQUEST_EXPIRED;
import static cn.jpush.android.briage.JPushActionConstants.TAGALIAS.SERVER_ERROR_CODE_SERVER_INTERNAL_ERROR;
import static cn.jpush.android.briage.JPushActionConstants.TAGALIAS.SERVER_ERROR_CODE_SERVER_UNAVAILABLE;
import static cn.jpush.android.briage.JPushActionConstants.TAGALIAS.SERVER_ERROR_CODE_SUCCESS;
import static cn.jpush.android.briage.JPushActionConstants.TAGALIAS.SERVER_ERROR_CODE_TOO_BUSY;
import static cn.jpush.android.briage.JPushActionConstants.TAGALIAS.SERVER_ERROR_CODE_TOO_MANY_TAGS;
import static cn.jpush.android.briage.JPushActionConstants.TAGALIAS.STR_ACTION_TYPE_GET;
import static cn.jpush.android.briage.JPushActionConstants.TAGALIAS.TAG_ALIAS_MAX_REQUEST_COUNT;
import static cn.jpush.android.briage.JPushActionConstants.TAGALIAS.SERVER_ERROR_CODE_RET_EXCEED_ALIAS_MAX;


/**
 * tag/alias 协议分离之后
 * 1. 增加了sdk重试的机制
 * 2. getAllTag 因为协议导致单个包的限制,需要分包处理,也在此类中进行处理
 * */
public class TagAliasNewProtoRetryHelper {
    private static final String TAG = "TagAliasNewProtoRetryHelper";
    private static volatile TagAliasNewProtoRetryHelper instance;
    private static final Object lock = new Object();

    private ConcurrentHashMap<Long, TagAliasCacheNode> tagAliascaches = new ConcurrentHashMap<Long, TagAliasCacheNode>();

    public static TagAliasNewProtoRetryHelper getInstance() {
        if (instance == null){
            synchronized (lock) {
                if (instance == null) {
                    instance = new TagAliasNewProtoRetryHelper();
                }
            }
        }
        return instance;
    }

    /**
     * 开始新的缓存节点,老的节点会被删除
     * */
    public void createNewCacheNode(int protoType, int actionType, long seqID, ArrayList<String> tags, String alias, Map<String,Object> pros){
        TagAliasCacheNode tagAliasCacheNode = new TagAliasCacheNode(protoType,actionType,seqID,tags,pros,alias);
        Logger.d(TAG,"action - createNewCacheNode, tagAliasCacheNode:"+tagAliasCacheNode);
        tagAliascaches.put(seqID,tagAliasCacheNode);
    }
    public boolean isProtoTypeOperatorAllow(int protoType){
        if (tagAliascaches != null && !tagAliascaches.isEmpty()) {
            for (Map.Entry<Long, TagAliasCacheNode> entry : tagAliascaches.entrySet()){
                TagAliasCacheNode cacheNode = entry.getValue();
                if (cacheNode!=null&&cacheNode.protoType==protoType){
                    return false;
                }
            }
        }
        return true;
    }

    /**
     * 处理tag/alias的请求
     * @return  返回的intent如果为空则代表此处已经有触发新的流程,如果不为空上一层继续流程
     * */
    public Intent onTagAliasResponse(Context context, long seqID, int errorCode, JSONObject responseJson, Intent intent){
        Logger.d(TAG,"action - onTagAliasResponse, seqID:"+seqID+",errorCode:"+errorCode+",intent:"+intent);
        TagAliasCacheNode tagAliasCacheNode = tagAliascaches.get(seqID);
        Logger.d(TAG,"tagAliasCacheNode:"+tagAliasCacheNode);
        tagAliascaches.remove(seqID);

        if(responseJson == null){
            Logger.w(TAG,"responseJson was null");
            return intent;
        }
        /**
         * 1. 判断是否需要重试
         * 2. 判断上一次操作是否成功
         * 3. 判断是否需要获取下一页
         * */
        if(tagAliasCacheNode == null){
            Logger.w(TAG,"tagAliasCacheNode was null");
            return intent;
        }
        //1. 判断是否需要重试
        if(CheckAndSendAgain(context,errorCode,tagAliasCacheNode)){
            Logger.d(TAG,"retry action was sended");
            return null;
        }
        //2. 判断上一次操作是否成功
        if(errorCode!= JPushActionConstants.TAGALIAS.SERVER_ERROR_CODE_SUCCESS){
            //如果服务器返回100的错误,则本地需要获取对应的冻结时间别在该时间段内不允许tag/alias的操作
            if(errorCode == JPushActionConstants.TAGALIAS.SERVER_ERROR_CODE_SERVER_UNAVAILABLE){
                long freezeTime = responseJson.optLong(JPushActionConstants.TAGALIAS.KEY_JSON_FREEZE_TIME,-1);
                Logger.ww(TAG,"set tag/alias action will freeze "+freezeTime +" seconds");
                if(freezeTime>0){
                    PushConfig.setTagAliasFreezeEndTime(context,freezeTime);
                }
            }
            errorCode = getTagAliasErrorCode(tagAliasCacheNode.protoType,errorCode);
            intent.putExtra(TagAliasReceiver.KEY_TAGALIASOPERATOR_CALLBACKCODE, errorCode);
            Logger.d(TAG,"mapped errorCode:"+errorCode);
            return intent;
        }else {
            //因为请求成功将重试次数还原,避免分页情况下只有请求返回1时第一次才能重试重试成功后
            tagAliasCacheNode.retryCount = 0;
            //更新本地缓存
            if (tagAliasCacheNode.actionType == ACTION_TYPE_GET) {
                tagAliasCacheNode.totalPage = responseJson.optInt(KEY_JSON_TOTAL_PAGE, -1);
                tagAliasCacheNode.currPage = responseJson.optInt(KEY_JSON_CURR_PAGE, -1);
                onUpdateCacheNode(responseJson,tagAliasCacheNode);
            }
            //3. 判断是否需要获取下一页
            if (isNeedLoadNextPage(context, tagAliasCacheNode)) {
                tagAliasCacheNode.currPage++;
                Logger.d(TAG, "load next page, currpage:" + tagAliasCacheNode.currPage + ",totalPage:" + tagAliasCacheNode.totalPage);
                if(isTagAliasActionFreezed(context,tagAliasCacheNode.protoType,tagAliasCacheNode.seqID,tagAliasCacheNode.actionType)){
                    return null;
                }
                if (onSendAgain(context, tagAliasCacheNode)) {
                    Logger.d(TAG,"get next page request was sended");
                    return null;
                }
            }
        }
        if(tagAliasCacheNode.actionType == ACTION_TYPE_GET){
            if(tagAliasCacheNode.protoType == PROTO_TYPE_TAG){
                if(tagAliasCacheNode.tags.size()>0){
                   intent.putStringArrayListExtra(KEY.TAGS,tagAliasCacheNode.tags);
                }
            }else if(tagAliasCacheNode.protoType == PROTO_TYPE_ALIAS){
                if(tagAliasCacheNode.alias!=null) {
                   intent.putExtra(KEY.ALIAS, tagAliasCacheNode.alias);
                }
            }
        }else if(tagAliasCacheNode.actionType == ACTION_TYPE_VALIDE){
                if(tagAliasCacheNode.protoType == PROTO_TYPE_TAG){
                    intent.putExtra(KEY.VALIDATED, responseJson.optBoolean(KEY_JSON_VALIDATED,false));
                }else {
                    Logger.w(TAG,"unsupport  proto type");
                }
        }
        return intent;
    }
    /**
     * 处理tag/alias的请求
     * @return  返回的intent如果为空则代表此处已经有触发新的流程,如果不为空上一层继续流程
     * */
    public Intent onProsResponse(Context context, long seqID, int errorCode, Intent intent){
        Logger.d(TAG,"action - onProsResponse, seqID:"+seqID+",errorCode:"+errorCode+",intent:"+intent);
        TagAliasCacheNode tagAliasCacheNode = tagAliascaches.get(seqID);
        Logger.d(TAG,"tagAliasCacheNode:"+tagAliasCacheNode);
        tagAliascaches.remove(seqID);

        /**
         * 1. 判断是否需要重试
         * 2. 判断上一次操作是否成功
         * 3. 判断是否需要获取下一页
         * */
        if(tagAliasCacheNode == null){
            Logger.w(TAG,"tagAliasCacheNode was null");
            return intent;
        }
        //1. 判断是否需要重试
        if(CheckAndSendAgain(context,errorCode,tagAliasCacheNode)){
            Logger.d(TAG,"retry action was sended");
            return null;
        }
        if(errorCode!= JPushActionConstants.TAGALIAS.SERVER_ERROR_CODE_SUCCESS){
            errorCode = getTagAliasErrorCode(tagAliasCacheNode.protoType,errorCode);
            intent.putExtra(TagAliasReceiver.KEY_TAGALIASOPERATOR_CALLBACKCODE, errorCode);
            Logger.d(TAG,"mapped errorCode:"+errorCode);
            return intent;
        }
        return intent;
    }

    /**
     * 处理tag/alias的请求
     *
     * @return 返回的intent如果为空则代表此处已经有触发新的流程, 如果不为空上一层继续流程
     */
    public TagAliasCacheNode onPushStatusResponse(Context context, long seqID, int errorCode) {
        Logger.d(TAG, "action - onPushStatusResponse, seqID:" + seqID + ",errorCode:" + errorCode);
        TagAliasCacheNode tagAliasCacheNode = tagAliascaches.get(seqID);
        Logger.d(TAG, "tagAliasCacheNode:" + tagAliasCacheNode);
        tagAliascaches.remove(seqID);

        /**
         * 1. 判断是否需要重试
         * 2. 判断上一次操作是否成功
         * 3. 判断是否需要获取下一页
         * */
        if (tagAliasCacheNode == null) {
            Logger.w(TAG, "tagAliasCacheNode was null");
            return tagAliasCacheNode;
        }
        //1. 判断是否需要重试
        if (CheckAndSendAgain(context, errorCode, tagAliasCacheNode)) {
            Logger.d(TAG, "retry action was sended");
            return null;
        }
        return tagAliasCacheNode;
    }
    /**
     * 更新获取下来的tagalias
     * @param responseJson  返回回来的tagalias
     * @param tagAliasCacheNode 被缓存的tagAlias结点
     * */
    private TagAliasCacheNode onUpdateCacheNode(JSONObject responseJson, TagAliasCacheNode tagAliasCacheNode){
        Logger.d(TAG,"action - onUpdateCacheNode,responseJson:"+responseJson + ",tagAliasCacheNode:"+tagAliasCacheNode);
        if(tagAliasCacheNode == null){
            Logger.w(TAG,"tagAliasCacheNode was null");
            return null;
        }
        String opStr = responseJson.optString("op");
        if (TextUtils.equals(opStr, STR_ACTION_TYPE_GET)) {
            if(tagAliasCacheNode.protoType == PROTO_TYPE_TAG){
                try {
                    JSONArray tags = responseJson.optJSONArray("tags");
                    if (tags != null &&tags.length()!=0) {
                        ArrayList<String> getTagsList = new ArrayList<String>();
                        for (int index = 0; index < tags.length(); index++) {
                            getTagsList.add(tags.getString(index));
                        }
                        if(getTagsList.size()>0) {
                            tagAliasCacheNode.tags.addAll(getTagsList);
                        }
                    }
                }catch (Throwable e){
                    Logger.e(TAG,"parse tag list failed - error:"+e);
                }
            }else{
                String alias = responseJson.optString("alias");
                if(alias!=null) {
                    tagAliasCacheNode.alias = alias;
                }
            }
        }
        return tagAliasCacheNode;
    }

    /**
     * 在timeout时需要移除缓存队列
     * */
    public TagAliasCacheNode onTagAliasTimeOut(long reqID){
        Logger.d(TAG,"action - onTagAliasTimeOut :"+reqID);
        TagAliasCacheNode tagAliasCacheNode = tagAliascaches.remove(reqID);
        Logger.d(TAG,"onTagAliasTimeOut,removed cachenode:"+tagAliasCacheNode);
        return tagAliasCacheNode;
    }

    private boolean isNeedLoadNextPage(Context context, TagAliasCacheNode tagAliasCacheNode){
        if(tagAliasCacheNode == null){
            Logger.d(TAG,"tagAlias cache was null");
            return false;
        }
        Logger.d(TAG,"action - onTagAliasResponse, tagAliasCacheNode:"+tagAliasCacheNode);
        if(tagAliasCacheNode.currPage >= tagAliasCacheNode.totalPage){
            Logger.d(TAG,"all tags info was loaded");
            return false;
        }
        return true;
    }
    /**
     * 根据errorCode 判断是否需要再重试一次
     * */
    private boolean CheckAndSendAgain(Context context, int errorCode, TagAliasCacheNode tagAliasCacheNode){
        Logger.d(TAG,"action - CheckAndSendAgain, errorCode:"+errorCode+",tagAliasCacheNode:"+tagAliasCacheNode);
        if(errorCode == SERVER_ERROR_CODE_INTERNAL_ERROR &&
                tagAliasCacheNode.retryCount ==0){
            tagAliasCacheNode.retryCount++;
            if (isTagAliasActionFreezed(context, tagAliasCacheNode.protoType, tagAliasCacheNode.seqID, tagAliasCacheNode.actionType)) {
                return true;
            }
            return onSendAgain(context, tagAliasCacheNode);
        }
        return false;
    }

    public void sendCacheData(Context context) {
        try {
            if (tagAliascaches != null && tagAliascaches.size() > 0) {
                for(Map.Entry<Long, TagAliasCacheNode> cacheNode: tagAliascaches.entrySet()){
                    TagAliasCacheNode value = cacheNode.getValue();
                    onSendAgain(context,value);
                }
            }
        } catch (Throwable throwable) {

        }
    }

    /**
     * @param context
     * @param tagAliasCacheNode 缓存的tagAlias 节点
     * @return 判断是否发送了
     * */
    private boolean onSendAgain(Context context, TagAliasCacheNode tagAliasCacheNode){
        Logger.d(TAG,"action - onSendAgain, tagAliasCacheNode:"+tagAliasCacheNode);
        if(tagAliasCacheNode == null){
            Logger.w(TAG,"onSendAgain - tagAliasCacheNode was null");
            return false;
        }
        String tagaliasRequest = null;
        if(tagAliasCacheNode.protoType == PROTO_TYPE_TAG){
            tagaliasRequest = TagAliasHelper.handleNewTagProto(context,tagAliasCacheNode.tags,tagAliasCacheNode.seqID,
                    tagAliasCacheNode.actionType,tagAliasCacheNode.totalPage,tagAliasCacheNode.currPage);
        }else if(tagAliasCacheNode.protoType == PROTO_TYPE_ALIAS){
            tagaliasRequest = TagAliasHelper.handleNewAliasProto(context,tagAliasCacheNode.alias,tagAliasCacheNode.seqID,tagAliasCacheNode.protoType);
        }else if(tagAliasCacheNode.protoType == PROTO_TYPE_PROS){
            tagaliasRequest = TagAliasHelper.handlePropertyProto(context,null,tagAliasCacheNode.seqID,tagAliasCacheNode.actionType);
        }else if (tagAliasCacheNode.protoType == PROTO_TYPE_PUSH_STATUS) {
            tagaliasRequest = "PROTO_TYPE_PUSH_STATUS";
        } else {
            Logger.d(TAG,"unsupport proto type");
            return false;
        }
        if(tagaliasRequest!=null) {
            if(tagAliasCacheNode.retryCount>TAG_ALIAS_MAX_REQUEST_COUNT){
                tagAliascaches.remove(tagAliasCacheNode.seqID);
                TagAliasHelper.NotifyTagAliasError(context, tagAliasCacheNode.protoType, JPushInterface.ErrorCode.ERROR_CODE_TOO_BUSY, tagAliasCacheNode.seqID, tagAliasCacheNode.actionType);
                Logger.d(TAG, "same tag/alias request times greate than " + TAG_ALIAS_MAX_REQUEST_COUNT);
            } else {
                if (tagAliasCacheNode.protoType == PROTO_TYPE_PROS) {
                    TagAliasHelper.onProsRequest(context, tagAliasCacheNode.seqID, tagaliasRequest, tagAliasCacheNode.actionType);
                } else if (tagAliasCacheNode.protoType == PROTO_TYPE_PUSH_STATUS) {
                    TagAliasHelper.onPushStatusRequest(context, tagAliasCacheNode.seqID, tagAliasCacheNode.actionType);
                } else {
                    TagAliasHelper.onTagAliasRequest(context, tagAliasCacheNode.protoType, tagAliasCacheNode.seqID, tagaliasRequest);
                }
                tagAliasCacheNode.retryCount++;
                tagAliascaches.put(tagAliasCacheNode.seqID, tagAliasCacheNode);
                Logger.d(TAG, "send request success");
            }
            return true;
        }
        return false;
    }

    public int getTagAliasErrorCode(int proto,int errorCode){
        if(proto == PROTO_TYPE_DEFAULT){
            return errorCode;
        }
        switch (errorCode){
            case SERVER_ERROR_CODE_SUCCESS:
                return errorCode;
            case SERVER_ERROR_CODE_INTERNAL_ERROR:
            case SERVER_ERROR_CODE_TOO_BUSY:
                return JPushInterface.ErrorCode.ERROR_CODE_TOO_BUSY;
            case SERVER_ERROR_CODE_BLACKLIST:
                return JPushInterface.ErrorCode.ERROR_CODE_BLACKLIST;
            case SERVER_ERROR_CODE_INVALIDUSER:
                return JPushInterface.ErrorCode.ERROR_CODE_INVALIDUSER;
            case SERVER_ERROR_CODE_INVALIDREQ:
                return JPushInterface.ErrorCode.ERROR_CODE_INVALIDREQ;
            case SERVER_ERROR_CODE_SERVER_INTERNAL_ERROR://服务器内部错误
                return JPushInterface.ErrorCode.ERROR_CODE_INTERNEL_SERVER_ERROR;
            case SERVER_ERROR_CODE_INVALID_PAGE:
            case SERVER_ERROR_CODE_REQUEST_EXPIRED:
                return JPushInterface.ErrorCode.ERROR_CODE_GET_FAILED;
            case SERVER_ERROR_CODE_TOO_MANY_TAGS:
                return JPushInterface.ErrorCode.ERROR_CODE_TOO_MANY_TAGS;
            case SERVER_ERROR_CODE_RET_EXCEED_ALIAS_MAX:
                try{
                    return JPushInterface.ErrorCode.ERROR_CODE_ALIAS_LIMIT;
                }catch (Throwable throwable){
                    return JPushInterface.ErrorCode.ERROR_CODE_INVALIDREQ;
                }
            case SERVER_ERROR_CODE_SERVER_UNAVAILABLE:
                return JPushInterface.ErrorCode.ERROR_CODE_SERVER_UNAVAILABLE;
            case ERROR_CODE_APPKEY_NOT_AUTH_TO_SET_PROPERTY:
                return JPushInterface.ErrorCode.ERROR_CODE_APPKEY_NOT_AUTH_TO_SET_PROPERTY;
            case SERVER_ERROR_CODE_PROPERTY_ERROR:
                return JPushInterface.ErrorCode.ERROR_CODE_PROPERTY_ERROR;
        }
        return errorCode;
    }

    protected boolean isTagAliasActionFreezed(Context context, int proto, long seqId, int actionType) {
        if ((proto == PROTO_TYPE_TAG || proto == PROTO_TYPE_ALIAS || proto == PROTO_TYPE_PROS || proto == PROTO_TYPE_PUSH_STATUS) && PushConfig.isTagAliasActionFreezed(context)) {
            Logger.w(TAG, "tag/alias action was freezed");
            TagAliasHelper.NotifyTagAliasError(context, proto, JPushInterface.ErrorCode.ERROR_CODE_SERVER_UNAVAILABLE, seqId, actionType);
            return true;
        }
        return false;
    }

    public class TagAliasCacheNode{
        /**协议类型*/
        public int protoType;
        /**操作类型*/
        public int actionType;
        /**请求id*/
        public long seqID;
        /**请求的tag,如果需要更新tag或者查询tag时*/
        public ArrayList<String> tags;
        public  Map<String,Object> pros;
        /**被操作的alias,如果protoType 为alias协议*/
        public String alias;
        /**tag查询时需要分页获取,此代表所有的页数*/
        public int totalPage = -1;
        /**tag查询时需要分页获取,此代表当前的页数的页数*/
        public int currPage = -1;
        /**重试次数*/
        public int retryCount = 0;
        /**本地增加请求次数限制*/
        public int requestCount = 0;

        public TagAliasCacheNode(int protoType, int actionType, long seqID,
                                 ArrayList<String> tags,  Map<String,Object> pros,String alias){
            this.protoType = protoType;
            this.actionType = actionType;
            this.seqID = seqID;
            this.tags = tags;
            if(protoType == PROTO_TYPE_TAG && this.tags == null){
                this.tags = new ArrayList<String>();
            }
            this.pros = pros;
            if(protoType == PROTO_TYPE_PROS && this.pros == null){
                this.pros = new HashMap<>();
            }
            this.alias = alias;
            requestCount = 1;
        }

        @Override
        public String toString() {
            return "TagAliasCacheBean{" +
                    "protoType=" + protoType +
                    ", actionType=" + actionType +
                    ", seqID=" + seqID +
                    ", tags=" + tags +
                    ", pros=" + pros +
                    ", alias='" + alias + '\'' +
                    ", totalPage=" + totalPage +
                    ", currPage=" + currPage +
                    ", retryCount=" + retryCount +
                    '}';
        }
    }
}
