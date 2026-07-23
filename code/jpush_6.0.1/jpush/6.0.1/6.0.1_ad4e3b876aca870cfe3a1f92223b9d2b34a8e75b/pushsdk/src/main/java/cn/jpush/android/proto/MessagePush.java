package cn.jpush.android.proto;

import java.nio.ByteBuffer;

import cn.jpush.android.briage.JPushGobal;
import cn.jpush.android.helper.Logger;
import cn.jpush.android.local.JPushResponse;


/**
 * 与其他命令不同，这个命令的下行的 RID 是服务器端给定的；MessageReceived 返回时应给他返回回去。
 */
public class MessagePush extends JPushResponse {
	private static final String TAG = "MessagePush";
	int msgType;		//1B
	long msgId;			//8B
	String msgContent;	//TLV2

	public MessagePush(int cmd, long rid, long reuqestId,ByteBuffer body) {
		super(cmd, rid, reuqestId,body);
		parseBody();
	}
	public MessagePush(JPushResponse jPushResponse){
		this(jPushResponse.getCmd(),jPushResponse.getRid(),jPushResponse.rquestId,jPushResponse.getBody());
	}


	@Override
	protected void parseBody() {
		try {
			ByteBuffer body = ByteBuffer.wrap(this.body.array());
			this.msgType = body.get();
			this.msgId = body.getLong();
			short len = body.getShort();
			byte[] bytes = new byte[len];
			body.get(bytes);
			this.msgContent =new String(bytes, JPushGobal.ENCODING_UTF_8);
		} catch (Throwable e) {
			Logger.ww(TAG,"parse msg content failed, e: " + e.getMessage());
		}
	}

	public int getMsgType() {
		return this.msgType;
	}
	
	public long getMsgId() {
		return this.msgId;
	}
	
	public String getMsgContent() {
		return this.msgContent;
	}
	
	
	public String toString() {
		return "[MessagePush] - msgType:" + this.msgType
				+ ", msgId:" + this.msgId
				+ ", msgContent:" + this.msgContent
				+ " - " + super.toString();
	}
	
}
