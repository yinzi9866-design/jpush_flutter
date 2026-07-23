package cn.jpush.android.proto;


public class JPushCommands {

	public interface PushMessage {
		int CMD = 3;
		int VERSION = 1;
	}

	public interface PushReceived {
		int CMD = 4;
		int VERSION = 3;
	}
	public interface TagAlias {
		int CMD = 10;
		int VERSION = 4;
	}
    public interface Pros {
		int CMD = 38;
		int VERSION = 0;
	}
	public interface PushStatus {
		int CMD = 40;
		int VERSION = 2;
	}
	public interface Tag{
		int CMD = 28;
		int VERSION = 1;
	}

	public interface Alias{
		int CMD = 29;
		int VERSION = 2;
	}

	public interface GetMessage {
		int CMD = 18;
		int VERSION = 1;
	}

	public interface RefreshPluginPlatformRegID {
		int CMD = 27;
		int VERSION = 2;
	}
	public interface UserCtrl {
		//duplicate  command with jcore
		int CMD = 26;
		int VERSION = 1;
		short PROPERTY_PHONENUMBER = 7;
	}
	public interface Ctrl {
		//duplicate  command with jcore
		int CMD = 25;
		int VERSION = 1;
	}

	public interface InAppMessageReq{
		int CMD = 34;//应用内消息请求命令
		int VERSION = 5;//jpush 添加模板模板类型 1~7; 4: 420; 5:446
	}

	//jpush 心跳命令字
	public interface Heartbeat {
		int CMD = 35;
		int VERSION = 6;//2:380,3:394;5:420;6:446
	}

	public interface GeoControl{
		int CMD = 36;//控制是否拉取地理围栏
		int VERSION = 1;
	}

	public interface GeoPull{
		int CMD = 37;//拉取回调型地理围栏列表请求
		int VERSION = 1;
	}

}
