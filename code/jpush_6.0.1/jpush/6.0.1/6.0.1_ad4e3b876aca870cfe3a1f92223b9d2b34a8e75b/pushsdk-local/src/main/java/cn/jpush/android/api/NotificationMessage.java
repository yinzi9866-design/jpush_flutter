package cn.jpush.android.api;

import android.content.Context;

import org.json.JSONArray;

import cn.jpush.android.briage.JPushActionConstants;

import java.io.Serializable;
import java.util.ArrayList;

/**
 * Created by cloud on 17/12/29.
 */

public class NotificationMessage implements Serializable {

    public String appkey;
    public String msgId;
    public Context context;

    public String notificationContent;
    public int notificationAlertType;
    public String notificationTitle;
    public String notificationSmallIcon;
    public String notificationLargeIcon;
    public String notificationExtras;
    public int notificationStyle;
    public String notificationNormalSmallIcon;

    public int notificationBuilderId;
    public String notificationBigText;
    public String notificationBigPicPath;
    public String notificationInbox;

    public int notificationPriority;
    public int notificationImportance;
    public String notificationCategory;
    public int notificationId;
    public String developerArg0;
    public int platform = JPushActionConstants.ThirdPush.PLATFORM_UNKNOW;
    public String appId;
    public int notificationType;
    public String notificationChannelId;
    public String displayForeground;

    public String _webPagePath;
    public ArrayList<String> showResourceList = new ArrayList<String>();
    public boolean isRichPush;
    public int richType;

    public String deeplink;
    public int failedAction;
    public String failedLink;
    public String targetPkgName;

    // since 3.6.6 , 小程序配置
    public String sspWxAppId;
    public String sspWmOriginId;
    public int sspWmType;
    public boolean isWmDeepLink = false;

    //since 3.8.0 小程序配置
    public int inAppMsgType = 1;//消息样式类型（0全屏；1banner; 2 dialog)
    public int inAppMsgShowType = 2;//0纯图片；1纯文本；2 图文（左图右文）；3图文（左文右图）
    public int inAppMsgShowPos = 0; //显示位置，0顶部；1底部
    public String inAppMsgTitle = "";
    public String inAppMsgContentBody = "";

    //since 3.9.0
    public int inAppType;//消息类型，用于区分广告in app与通知in app：200广告in app; 201通知in app;

    public String inAppShowTarget;//展示目标页面
    public String inAppClickAction;//
    public String inAppExtras;
    public JSONArray notificationTargetEvent;

    // 自定义多按钮
    public JSONArray customButtons;

    @Override
    public String toString() {
        return "NotificationMessage{" +
                "notificationId=" + notificationId +
                ", msgId='" + msgId + '\'' +
                ", appkey='" + appkey + '\'' +
                ", notificationContent='" + notificationContent + '\'' +
                ", notificationAlertType=" + notificationAlertType +
                ", notificationTitle='" + notificationTitle + '\'' +
                ", notificationSmallIcon='" + notificationSmallIcon + '\'' +
                ", notificationLargeIcon='" + notificationLargeIcon + '\'' +
                ", notificationExtras='" + notificationExtras + '\'' +
                ", notificationStyle=" + notificationStyle +
                ", notificationBuilderId=" + notificationBuilderId +
                ", notificationBigText='" + notificationBigText + '\'' +
                ", notificationBigPicPath='" + notificationBigPicPath + '\'' +
                ", notificationInbox='" + notificationInbox + '\'' +
                ", notificationPriority=" + notificationPriority +
                ", notificationImportance=" + notificationImportance +
                ", notificationCategory='" + notificationCategory + '\'' +
                ", developerArg0='" + developerArg0 + '\'' +
                ", platform=" + platform +
                ", notificationChannelId='" + notificationChannelId + '\'' +
                ", displayForeground='" + displayForeground + '\'' +
                ", notificationType=" + notificationType + '\'' +
                ", inAppMsgType=" + inAppMsgType + '\'' +
                ", inAppMsgShowType=" + inAppMsgShowType + '\'' + //0纯图片；1纯文本；2 图文（左图右文）；3图文（左文右图）
                ", inAppMsgShowPos=" + inAppMsgShowPos + '\'' + //显示位置，0顶部；1底部
                ", inAppMsgTitle=" + inAppMsgTitle +//消息标题
                ", inAppMsgContentBody=" + inAppMsgContentBody +//消息内容
                ", inAppType=" + inAppType +
                ", inAppShowTarget=" + inAppShowTarget +
                ", inAppClickAction=" + inAppClickAction +
                ", inAppExtras=" + inAppExtras +
                ", customButtons=" + customButtons +
                '}';
    }
}
