package cn.jpush.android.api;

import java.io.Serializable;
import java.util.Map;
import java.util.Set;

import cn.jpush.android.briage.JPushActionConstants;
import cn.jpush.android.helper.RequestIdGenerator;

public class CallBackParams implements Serializable {

	//记录发送时间，用于比对是否超时
	private long sendTime;
	public String alias;
	public Set<String> tags;
	public Map<String,Object> pros;
	public TagAliasCallback tagAliasCallBack;

	public int sequence;
	/**
	 * 使用协议版本:
	 * 老的tag/alias协议(tag与alias协议在一掐):0
	 * tag协议:1
	 * alias协议:2
	 * */
	public int protoType = JPushActionConstants.TAGALIAS.PROTO_TYPE_DEFAULT;

	public int action = JPushActionConstants.TAGALIAS.ACTION_TYPE_DEFAULT;

	public CallBackParams(String alias, Set<String> tags,
                          TagAliasCallback callBack, long sendTime, int protoType, int action) {
		this.alias = alias;
		this.tags = tags;
		this.tagAliasCallBack = callBack;
		this.sendTime = sendTime;
		this.protoType = protoType;
		this.action = action;
		this.sequence = (int) RequestIdGenerator.generatorRequstId();
	}
	public CallBackParams(int sequence, Set<String> tags, long sendTime, int protoType, int action) {
		this.sequence = sequence;
		this.tags = tags;
		this.sendTime = sendTime;
		this.protoType = protoType;
		this.action = action;
	}
	public CallBackParams(int sequence, Map<String,Object> pros, long sendTime, int protoType, int action) {
		this.sequence = sequence;
		this.pros = pros;
		this.sendTime = sendTime;
		this.protoType = protoType;
		this.action = action;
	}

	public CallBackParams(int sequence, String alias, long sendTime, int protoType, int action) {
		this.sequence = sequence;
		this.alias = alias;
		this.sendTime = sendTime;
		this.protoType = protoType;
		this.action = action;
	}
	public CallBackParams(int sequence ,long sendTime, int protoType, int action) {
		this.sequence = sequence;
		this.sendTime = sendTime;
		this.protoType = protoType;
		this.action = action;
	}

	public boolean isTimeOut(long timeOut){
		if(protoType == JPushActionConstants.TAGALIAS.PROTO_TYPE_DEFAULT) {
			return System.currentTimeMillis() - sendTime > (timeOut + 10 * 1000);    // 增加10秒冗余时间，因为sendTime比真实请求时间要早些
		}else{
			return false;
			//考虑到get操作是分页处理,此处需要针对最大分析次数时发生情况添加超时时间处理
//			if(protoType == PROTO_TYPE_TAG && action == ACTION_TYPE_GET) {
//				return System.currentTimeMillis() - sendTime > (10 * timeOut + 10 * 1000);    // 增加10秒冗余时间，因为sendTime比真实请求时间要早些
//			}else{
//				return System.currentTimeMillis() - sendTime > (3 * timeOut + 10 * 1000);  //sdk内部有重试机制,超时时间放宽
//			}
		}
	}


	@Override
	public String toString() {
		return "CallBackParams{" +
				"sendTime=" + sendTime +
				", alias='" + alias + '\'' +
				", pros='" + pros + '\'' +
				", tags=" + tags +
				", tagAliasCallBack=" + tagAliasCallBack +
				", sequence=" + sequence +
				", protoType=" + protoType +
				", action=" + action +
				'}';
	}
}
