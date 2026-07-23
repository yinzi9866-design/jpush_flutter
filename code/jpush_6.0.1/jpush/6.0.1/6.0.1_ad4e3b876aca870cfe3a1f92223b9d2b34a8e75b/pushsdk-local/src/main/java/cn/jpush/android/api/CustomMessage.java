package cn.jpush.android.api;

public class CustomMessage {
    public String messageId;
    public String extra;
    public String message;
    public String contentType;
    public String title;
    public String senderId;
    public String appId;
    public byte platform;

    @Override
    public String toString() {
        return "CustomMessage{" +
                "messageId='" + messageId + '\'' +
                ", extra='" + extra + '\'' +
                ", message='" + message + '\'' +
                ", contentType='" + contentType + '\'' +
                ", title='" + title + '\'' +
                ", senderId='" + senderId + '\'' +
                ", appId='" + appId + '\'' +
                ", platform='" + platform + '\'' +
                '}';
    }
}