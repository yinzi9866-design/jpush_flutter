package cn.jpush.android.api;

import org.json.JSONObject;

/**
 * 自定义通知按钮实体类
 */
public class NotificationCustomButton {
    public String msgId;         // 消息ID
    public int platform;          // 厂商平台ID
    public String name;          // 按钮名称
    public int actionType;       // 动作类型
    public String action;        // 动作内容
    public String data; // 附加数据

    public NotificationCustomButton() {
    }

    public NotificationCustomButton(String msgId, int platform, String name, int actionType, String action, String data) {
        this.msgId = msgId;
        this.platform = platform;
        this.name = name;
        this.actionType = actionType;
        this.action = action;
        this.data = data;
    }

    @Override
    public String toString() {
        return "NotificationCustomButton{" +
                "msgId='" + msgId + '\'' +
                ", platform=" + platform +
                ", name='" + name + '\'' +
                ", actionType=" + actionType +
                ", action='" + action + '\'' +
                ", data=" + data +
                '}';
    }
}
