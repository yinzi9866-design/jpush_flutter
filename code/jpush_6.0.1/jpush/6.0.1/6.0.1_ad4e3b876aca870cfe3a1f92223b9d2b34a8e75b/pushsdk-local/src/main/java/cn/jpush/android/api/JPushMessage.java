package cn.jpush.android.api;

import java.io.Serializable;
import java.util.Map;
import java.util.Set;

/**
 * 极光message
 * */
public class JPushMessage implements Serializable {
    private static final String TAG = "JPushMessage";
    public int protoType = 0; //操作类型
    public int action = 0;//操作事件

    private static final long serialVersionUID = 1L;
    //alias
    private String alias;

    //tag
    private Set<String> tags;
    //pros
    private Map<String,Object> pros;

    //check tag bind state tag
    private String checkTag;

    //有请求操作时的返回码
    private int errorCode;

    //是否是查询tag绑定状态操作
    private boolean tagCheckStateResult;

    //查询tag与当前用户绑定状态的值
    private boolean isTagCheckOperator;

    private int sequence;

    //设置的手机号码
    private String mobileNumber;

    /**
     * 传的或者查询得到的alias
     * */
    public String getAlias() {
        return alias;
    }

    public void setAlias(String alias) {
        this.alias = alias;
    }
    /**
     * 传的或者查询得到的tags
     * */
    public Set<String> getTags() {
        return tags;
    }

    public void setTags(Set<String> tags) {
        this.tags = tags;
    }
    /**
     * 传的或者查询得到的pros
     * */
    public Map<String,Object> getPros() {
        return pros;
    }

    public void setPros(Map<String,Object> pros) {
        this.pros = pros;
    }
    /**
     * 操作的返回码
     * */
    public int getErrorCode() {
        return errorCode;
    }

    public void setErrorCode(int errorCode) {
        this.errorCode = errorCode;
    }
    /**
     * 调用接口时传入的sequence
     * */
    public int getSequence() {
        return sequence;
    }

    public void setSequence(int sequence) {
        this.sequence = sequence;
    }
    /**
     * 查询tag与当前用户绑定状态的tag
     * */
    public String getCheckTag() {
        return checkTag;
    }

    public void setCheckTag(String checkTag) {
        this.checkTag = checkTag;
    }
    /**
     * 被查询的tag与当前用户绑定的状态
     * */
    public boolean getTagCheckStateResult() {
        return tagCheckStateResult;
    }

    public void setTagCheckStateResult(boolean tagCheckStateResult) {
        this.tagCheckStateResult = tagCheckStateResult;
    }
    /**
     * 是否是查询tag与当前用户绑定状态的操作
     * */
    public boolean isTagCheckOperator() {
        return isTagCheckOperator;
    }

    public void setTagCheckOperator(boolean tagCheckOperator) {
        isTagCheckOperator = tagCheckOperator;
    }
    public String getMobileNumber() {
        return mobileNumber;
    }

    public void setMobileNumber(String mobileNumber) {
        this.mobileNumber = mobileNumber;
    }

    public int getProtoType() {
        return protoType;
    }

    public void setProtoType(int protoType) {
        this.protoType = protoType;
    }

    public int getAction() {
        return action;
    }

    public void setAction(int action) {
        this.action = action;
    }

    @Override
    public String toString() {
        return "JPushMessage{" +
                "alias='" + alias + '\'' +
                ", tags=" + tags +
                ", pros=" + pros +
                ", checkTag='" + checkTag + '\'' +
                ", errorCode=" + errorCode +
                ", tagCheckStateResult=" + tagCheckStateResult +
                ", isTagCheckOperator=" + isTagCheckOperator +
                ", sequence=" + sequence +
                ", mobileNumber=" + mobileNumber +
                '}';
    }
}
