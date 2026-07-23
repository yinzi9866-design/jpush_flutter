package cn.jpush.android.proto;

import java.nio.ByteBuffer;

import cn.jpush.android.helper.Logger;
import cn.jpush.android.local.JPushResponse;

/**
 *  更新三方sdk regid的rsp
 * */
public class CommonResponse extends JPushResponse {
    private static final String TAG = "CommonResponse";
    private int code;

    public CommonResponse(int cmd, long rid, long reuqestId,ByteBuffer body) {
        super(cmd, rid, reuqestId,body);
        parseBody();
    }
    public CommonResponse(JPushResponse jPushResponse){
        this(jPushResponse.getCmd(),jPushResponse.getRid(),jPushResponse.rquestId,jPushResponse.getBody());
    }

    @Override
    protected void parseBody() {
        try{
            this.code = body.getShort();
        }catch (Throwable throwable){
            Logger.ww(TAG,"parse code failed :"+throwable.getMessage());
        }
    }

    public int getCode() {
        return code;
    }

    public void setCode(int code) {
        this.code = code;
    }

    @Override
    public String toString() {
        return "[CommonResponse] - " + code;
    }
}
