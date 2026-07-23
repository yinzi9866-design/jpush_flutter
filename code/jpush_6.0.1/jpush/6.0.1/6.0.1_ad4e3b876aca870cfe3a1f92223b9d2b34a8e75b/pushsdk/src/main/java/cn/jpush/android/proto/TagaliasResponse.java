package cn.jpush.android.proto;

import java.nio.ByteBuffer;

import cn.jpush.android.briage.JPushGobal;
import cn.jpush.android.helper.Logger;
import cn.jpush.android.local.JPushResponse;


public class TagaliasResponse extends JPushResponse {
	private static final String TAG = "TagaliasResponse";
    public 	int code;
    public 	int status;
	String action;			//TLV2
	public TagaliasResponse(int cmd, long rid, long reuqestId,ByteBuffer body) {
		super(cmd, rid, reuqestId,body);
		parseBody();
	}
	public TagaliasResponse(JPushResponse jPushResponse){
		this(jPushResponse.getCmd(),jPushResponse.getRid(),jPushResponse.rquestId,jPushResponse.getBody());
	}

    @Override
    protected void parseBody() {
        try {
            if (cmd == JPushCommands.TagAlias.CMD || cmd == JPushCommands.Pros.CMD || cmd == JPushCommands.PushStatus.CMD) {
                code = body.getShort();
            }

            if (cmd == JPushCommands.PushStatus.CMD){
                status = body.get();
                return;
            }
            //过滤掉Pros.CMD
            if (cmd != JPushCommands.Pros.CMD && this.code > 0) {
                Logger.e(TAG, "Response error - code:" + code);
                return;
            }
            short len = body.getShort();
            byte[] bytes = new byte[len];
            body.get(bytes);
            this.action = new String(bytes, JPushGobal.ENCODING_UTF_8);
        } catch (Throwable throwable) {
            Logger.ww(TAG, "parse failed:" + throwable.getMessage());
        }
    }

	public String getAction() {
		return this.action;
	}

    @Override
    public String toString() {
    	return "[TagaliasResponse] - action:" + this.action
    			+ " - " + super.toString();
    }
}
