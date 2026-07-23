package cn.jpush.android.message;

import android.app.Notification;
import android.content.Context;
import android.os.Build;
import android.text.TextUtils;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.LineNumberReader;
import java.io.Serializable;
import java.io.StringReader;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import cn.jpush.android.api.NotificationMessage;
import cn.jpush.android.briage.JPushActionConstants;
import cn.jpush.android.helper.JPushReportHelper;
import cn.jpush.android.helper.Logger;
import cn.jpush.android.helper.ReportStateCode;
import cn.jpush.android.inapp.helper.InAppConstants;
import cn.jpush.android.inapp.warpper.BaseInAppWrapper;
import cn.jpush.android.local.JPushConstants;
import cn.jpush.android.notification.ChannelHelper;
import cn.jpush.android.util.AndroidUtil;
import cn.jpush.android.util.DateUtils;
import cn.jpush.android.util.Utils;

public class PushEntity implements Serializable {
    private static final String TAG = "PushEntity";

    public static final int RESOURCE_RETRY_TIMES = 5;
    public static final int RESOURCE_RETRY_INTERVAL = 1000 * 5;
    private static final long serialVersionUID = 8407025843324043625L;
    public int msgType = -1;//后台下发的类型

    public String appId;
    public String senderId;
    public String messageId;
    public int notificationId;
    public int messageType;
    public static final String KEY_MESSAGE_ID = "ad_id";
    public static final String KEY_MESSAGE_ID_V2 = "msg_id";
    /**后台上报透传字段 start**/
    public String jData;
    public static final String KEY_J_DATA = "_j_data_";
    /**后台上报透传字段 end**/
    //需要覆盖的id
    public String overrideMessageId;
    public static final String KEY_OVERRIDE_MESSAGE_ID = "override_msg_id";
    public String originalMessage;
    public int messageVersion;
    public static final String KEY_PROTOCOL_VERSION = "show_type";
    public static final int MESSAGE_V3 = 3;    // @since 0.0.8, add developer fields
    public static final int MESSAGE_V4 = 4; // 0.0.9
    /**
     * 用于开发者，其发送的消息，仅用来发 StatusBar 提示
     * 当设置为 true 时，开发者发过来的消息，也不会发送给开发者定义的 Receiver
     *
     * @since 0.0.8
     */
    public boolean notificationOnly;
    public static final String KEY_NOTIFICATION_ONLY = "n_only";
    public int notificationBuilderId;
    public static final String KEY_NOTIFICATION_ONLY_ID = "n_builder_id";
    /**
     * notificationType 1代表本地通知 other 为push通知
     */
    public int notificationType = 0;
    public static final String KEY_NOTIFICATION_TYPE = "notificaion_type";

    /**
     * 自定义消息key-value
     */
    // the message for developer
    public String message;
    public static final String KEY_MESSAGE = "message";
    // content-type for message
    public String contentType;
    public static final String KEY_CONTENT_TYPE = "content_type";
    // Maybe used for Rich Push
    public String title;
    public static final String KEY_TITLE = "title";
    // Developer defined customized fields
    public String extras;
    public static final String KEY_EXTRAS = "extras";

    /**
     * 通知消息key-value
     */
    public static final String KEY_MESSAGE_BODY_CONTENT = "m_content";
    public int type;
    public static final String KEY_MSG_TYPE = "ad_t";
    public boolean isFullScreen;    // default: 0->false
    public static final String KEY_FULL_SCREEN = "full_screen";

    public int notificationRemoveMode;
    public static final String KEY_NOTI_REMOVE_MODE = "n_flag";

    public String notificationBgColor;
    public static final String KEY_BG_COLOR = "n_bg_color";

    public String notificationTitle;
    public static final String KEY_NOTI_TITLE = "n_title";
    public JSONArray notificationTargetEvent;
    public static final String KEY_NOTI_TARGET_EVENT = "n_target_event";

    public String notificationAppName;
    public static final String KEY_NOTI_APP_NAME = "n_app_name";


    public String notificationContent;
    public static final String KEY_NOTI_CONTENT = "n_content";

    public int notificationStyle;
    public static final String KEY_NOTI_STYLE = "n_style";
    public static final int NOTI_STYLE_DEFAULT = 0;
    public static final int NOTI_STYLE_BIG_TEXT = 1;
    public static final int NOTI_STYLE_INBOX = 2;
    public static final int NOTI_STYLE_BIG_PICTURE = 3;

    public String notificationBigText;
    public static final String KEY_NOTI_BIG_TEXT = "n_big_text";

    public String notificationBigPicPath;
    public static final String KEY_NOTI_BIG_PIC_PATH = "n_big_pic_path";

    public String notificationInbox;
    public static final String KEY_NOTI_INBOX = "n_inbox";

    public int notificationPriority;
    public static final String KEY_NOTI_PRIORITY = "n_priority";
    public int notificationImportance;
    public static final String KEY_NOTI_IMPORTANCE = "n_importance";

    public String notificationCategory;
    public static final String KEY_NOTI_CATEGORY = "n_category";

    public String notificationExtra;
    public static final String KEY_NOTIFICATION_EXTRAS = "n_extras";
    //alert-type for message since 3.0.2
    public int notificationAlertType = Notification.DEFAULT_ALL;
    public static final String KEY_NOTI_ALERT_TYPE = "n_alert_type";

    public String notificationChannelId = "";
    public static final String KEY_NOTI_CHANNEL_ID = "n_channel_id";

    public String displayForeground;
    public static final String KEY_DISPLAY_FOREGROUND = "n_display_foreground";

    /**
     * deep link
     */
    public static final String KEY_SOURCE = "n_source";
    //消息来源，为空表示这条推送是开发者推的
    public String source;
    //大小图标
    private static final String KEY_SMALL_ICON = "n_small_icon";//Ssp小图标设置
    private static final String KEY_LARGE_ICON = "n_large_icon";
    private static final String KEY_NORMAL_SMALL_ICON = "n_small_icon_uri";//普通通知小图标设置
    public String smallIcon;
    public String largeIcon;
    public String normalSmallIcon;

    /**
     * deeplink
     */
    private static final String KEY_DEEP_LINK = "n_url";
    private static final String KEY_FAILED_LINK_ACTION = "n_fail_handle_type";
    private static final String KEY_FAILED_ACTION_LINK = "n_fail_handle_url";
    private static final String KEY_TARGET_PKGNAME = "n_package_name";
    public String deeplink;
    public int failedAction;
    public String failedLink;
    public String targetPkgName;

    // since 3.2.0
    private static final String KEY_DEEP_LINK_BUILDER_ID = "n_builder_id";
    // since 3.6.6,小程序相关
    private static final String KEY_SSP_WX_APP_ID = "wx_app_id";
    private static final String KEY_SSP_WX_MINI_ORIGIN_ID = "mini_originid";
    private static final String KEY_SSP_WX_MINI_TYPE = "mini_type";
    // since 3.6.7 轻推送样式
    public int sspStyle = 0;
    // since 3.2.0
    public int deeplinkBuilderId;
    // since 3.6.6 , 小程序配置
    public String sspWxAppId;
    public String sspWmOriginId;
    public int sspWmType;
    public boolean isWmDeepLink = false;
    /**
     * 富媒体
     */
    public static final String KEY_RICH_MSG_CONTENT = "ad_content";
    public boolean isRichPush = false;
    public String showUrl;
    public String showTitle;
    //资源下载成功后的本地路径
    public String _webPagePath;
    public static final String KEY_SHOW_URL = "e_url";
    public static final String KEY_SHOW_TITLE = "e_title";

    //原本准备用来标识landingPage定时跳转的模式，后来该功能在前端用JS做了，此字段保留。
    //现使用该KEY作为信息流和url的webView返回模式的判断.
    public int jumpMode;
    public static final String KEY_JUMP_MODE = "e_jump_mode";
    public static final int JUMP_MODE_DEFAULT = 0;
    public static final int JUMP_MODE_OPEN_MAIN = 1;

    public int richType = 0;
    public static final String KEY_RICH_TYPE = "e_rich_type";
    public static final int RICH_TYPE_NONE = 0;
    public static final int RICH_TYPE_LANDING_PAGE = 1;
    public static final int RICH_TYPE_POP_WINDOW = 2;
    public static final int RICH_TYPE_MSG_FLOW = 3;
    public static final int RICH_TYPE_URL = 4;

    public int showMode;
    public static final String KEY_SHOW_MODE = "e_show";

    public ArrayList<String> showResourceList = new ArrayList<String>();
    public static final String KEY_SHOW_RESOURCES = "e_eres";

    public static final String KEY_FROM_NUM = "from_num";
    public static final String KEY_TO_NUM = "to_num";
    public String fromNum = "";
    public String toNum = "";

    /**
     * 三方通知
     *
     * @return
     */
    public byte platform = JPushActionConstants.ThirdPush.PLATFORM_UNKNOW;
    public static final String KEY_PLATE_FROM = "rom_type";//3.0.9 , 区分不同通道下发下来的通知


    /**
     * 图标角标
     */
    public static final String KEY_BADGE_ADD_NUM = "n_badge_add_num";
    public Integer badgeAddNum;

    // 3.1.8 geofence  ~ 3.3.0   仅用于读取系列化信息
    public String geofenceid;
    public long radius;
    public String status;
    public boolean repeat;
    public boolean hasShow;
    public long expiration;
    public double longitude = 200;
    public double latitude = 200;
    public String lastGeoStatus;

    //老版本开发者自定义的额外参数
    public String developerArg0;

    public static final String KEY_SOUND = "n_sound";
    public String sound;

    public static final String KEY_SHOW_BEGIN_TIME = "n_show_begin_time";
    public String showBeginTime;

    public static final String KEY_SHOW_END_TIME = "n_show_end_time";
    public String showEndTime;

    //jpush 390 通知转in app
    public String notifyInAppEndTime;
    public int notifyInAppCacheNumb;
    public int notifyInAppMsgType;//通知in app消息类型： 103 通知+in app; 104 in app


    public String sequenceId = "";//SDK请求时上报的唯一请求id

    /*********** 应用内消息 start *****************************************************************/

    public static final String KEY_IN_APP_SEQ_ID = "sequence_id";//SDK请求时上报的唯一请求id  since446
    public static final String KEY_IN_APP_RENDER_TYPE = "render_type";//默认0 sdk渲染； 1为自渲染（目前仅自渲染才返回 contents多条物料数据）  since446

    public static final String KEY_MSG_INTENT = "n_intent";

    public String inAppIntent = "";
    public String inAppMsgContent = "";

    // VALUE
    public String inAppMsgTitle = "";//应用内消息标题
    public String inAppMsgContentBody = "";//应用内消息内容
    public int inAppMsgType = 1;//1 banner 2 modal 3 float
    public int inAppMsgShowType = 2;//0纯图片；1纯文本；2 图文（左图右文）；3图文（左文右图）
    public int inAppMsgShowPos = 0; //显示位置，0顶部；1底部  悬浮窗样式：0右边，1左边
    public int inAppMsgShowAniAction = 0;//消息展示动画类型：0从上往下或从下往上（顶部/底部）；1 从右往左；2 从左往右
    public int inAppMsgDismissAniAction = 0;//默认为0，消息消失动画类型：0从左往右或从右往左；1：从下往上或从上往下（顶部/底部）
    public int inAppMsgShowBackground = 0;//0仅在前台展示；1支持在后台展示
    public int inAppMsgAllowIntercept = 1;//消息是否允许被拦截，用户自定义拦截处理（提供回调给开发者在指定页面对消息拦截不展示，但有的消息不允许用户拦截）
    public int inAppMsgFilterMsg = 0;//是否需要过滤消息，0不过滤，1过滤。过滤消息是指收到应用内消息，需要判断之前是否收到相同文案（title+content）轻推送通知（注：轻推送通知是否也需要添加相同判断），存在相同文案通知，则将该收到消息进行丢弃
    public String inAppMsgPicPath = "";//图片路径
    public int inAppMsgCountLmt = 0;//5;//整数型，inappMessage一天最多展示数，值为0或者是没有该值均表示不限制
    public long inAppMsgGap = 0;//1800; //整数型，inappMessage两条消息之间的展示间隔,被限制的消息直接丢弃,单位秒,限制在一天之内的生效
    public int inAppMsgToUser = 0;//inappMessage消息是否需要回调用户，0不需要（默认值 ）；1需要
    public int inAppMsgDelayDisplayTime = 0;//延时展示（应用启动或后台切换到前台）
    public int inAppMsgPageDelayDisplayTime = 0;//页面延时时间
    public int inAppMsgReportPageName = 1;//默认上报页面
    public int inAppUseSysAlert = 1;//使用system alert进行展示，条件满足前提下

    //颜色
    public String inAppMsgBackgroundColor = "#FFFFFFFF";//#FFFFFFFF 消息背景颜色，默认白色
    public String inAppMsgTitleColor = "#FF000000";//标题颜色，默认黑色 #FF000000
    public String inAppMsgContentColor = "#FF000000";//内容颜色，默认黑色 #FF000000
    //字号
    public int inAppMsgTitleSize = 14;//标题字体大小，单位pixels
    public int inAppMsgContentSize = 14;//内容字体大小，单位pixels
    public int inAppMsgCircularSize = 9;//圆角大小，默认4无圆角
    //时间
    public int inAppMsgShowTime = 5;//展示时间，默认5秒，5s后自动消失
    public float inAppMsgShowElapseTime = 1.0f;//消息展示滑动时间 默认0.5秒
    public float inAppMsgDismissElapseTime = 1.0f;//消息消失滑动时间，默认0.5秒

    //二期新增信息
    // h5模板链接（http/https 或 本地链接）
    public String inAppWebPageUrl = "";
    public int inAppProtocolVer=2;
    public int inAppCheckIntent=2;//检测Intent参数类型：0不需要检测；1检测跳转小程序参数；2检测Deeplink参数, 3小程序与deeplink都检测
    public String inAppTplContent;//模板内容
    public String inAppTplId = "";//"1234567899" banner, "1234567897" modal, "1234567898" float
    public String inAppTplUrl ="";
    public float inAppMarginY = 0.6F;//悬浮样式距离上边距百分比（取值0~1），如0.6则表示距整个高度60%间隔距离
    public String inAppTplData = "";
    public String inAppIntentActions = "";
    public ArrayList<String> inAppShowResList = new ArrayList<>();//模板图片资源
    public int inAppPicCount = 0;//模板中图片资源数量
    public int inAppSSPGap = 180;//单位s
    public int inSupportNotifyAni = 0;//模板是否支持模拟横幅通知的动画，0 不支持； 1支持，since push4.1.0
    public int inSupportVibration = 0;//是否支持震动(仅针对模拟通知模板生效），0不支持； 1支持，默认为0，since4.1.0
    public String inAppIcon = "";//应用app icon 图片路径，since4.1.0

    //in app类型 200 ad inApp; 201 notify inApp add by llx 2020.11.16
    public int inAppType;
    public int inAppPriority; //in app优先级，1，2，3，4，5五个优先级，值越大优先级越高
    public boolean inAppIsDisplayDirect; //in app是否直接展示，直接展示可覆盖其它正在展示in app, 0非，1直接展示

    //since 391
    public boolean inAppFixed;//in app是否常驻
    public String inAppBlackConf;//黑名单配置信息，进程同步
    public String inAppAnimatorConf;//动画配置信息，进程同步 since 410

    //since 4.2.0
    public String inAppAdPosition="";//广告位名称，sdk上报直接透传
    public String inAppFragment;//指定广告展示页面
    public String inAppAdPosId="";//广告位ID，sdk广告位频控唯一字段，需上报后台 push430

    //since 4.2.1
    public ArrayList<Float> inAppShowCoordinate = new ArrayList<>();//消息展示坐标位置：[top,right,bottom,left]
    public int inAppCoordinateType;//位置坐标类型：0百分比类型；1 dp单位数值
    public int inAppWinWidth;//悬浮窗宽度
    public int inAppWinHeight;//悬浮窗高度

    //since 4.2.8
    public int inAppPosMsgCountLmt = 0;//广告代码位曝光次数频控, 0表示无限制
    public int inAppPosMsgGap = 0;//广告代码位曝光间隔频控, 0表示无限制
    //since 4.3.0
    public float inAppSizeRatio = -1;//消息模板比例，-1默认比例

    //since 4.5.3
    public String unionADExtras;
    public int swipeDismiss = 1;//inapp是否支持滑动取消
    public int adSspSvrVer = 1;
    public int inAppMsgStyle;
    public int inAppMsgStyleGap;


    //5.0.0
    public long msgTime;//接收消息时间
    public long expired;//消息过期时间
    public long delay;//消息延时展示时间
    public long interval;//消息间隔展示时间(同一个页面内)
    public String target;//展示目标页面
    public String image;//
    public String clickAction;//

    public JSONObject titleJSon;//
    public JSONObject contentJSon;//

    /**
     * 自定义多按钮
     */
    public static final String KEY_CUSTOM_BUTTONS = "custom_buttons";
    public JSONArray customButtons;

    /**
     * 自定义按钮数据结构
     */
    public static class CustomButton implements Serializable {
        private static final long serialVersionUID = 1L;
        public String msgId;         // 消息ID
        public byte platform;         // 厂商平台ID
        public String name;           // 按钮名称
        /**
         * actionType 说明：
         * 1：Intent跳转
         * 2：Deeplink跳转
         * 3：进入应用主页
         * 4：清除通知
         */
        public int actionType;        // 动作类型
        public String action;         // 动作内容
        public String data;           // 额外数据

        public static final String KEY_MSG_ID = "msg_id";
        public static final String KEY_ROM_TYPE = "rom_type";
        public static final String KEY_NAME = "name";
        public static final String KEY_ACTION_TYPE = "action_type";
        public static final String KEY_ACTION = "action";
        public static final String KEY_DATA = "data";

        public CustomButton() {}


        public static CustomButton fromJSON(String json) {
            if (TextUtils.isEmpty(json)) return null;
            try {
                return fromJSON(new JSONObject(json));
            } catch (Throwable e) {
                return null;
            }
        }
        public static CustomButton fromJSON(JSONObject json) {
            if (json == null) return null;
            
            CustomButton button = new CustomButton();
            button.msgId = json.optString(KEY_MSG_ID, "");
            button.platform = (byte) json.optInt(KEY_ROM_TYPE, 0);
            button.name = json.optString(KEY_NAME, "");
            button.actionType = json.optInt(KEY_ACTION_TYPE, 0);
            button.action = json.optString(KEY_ACTION, "");
            button.data = json.optString(KEY_DATA, "");
            return button;
        }
        
        public JSONObject toJSON() {
            JSONObject json = new JSONObject();
            try {
                json.put(KEY_MSG_ID, msgId);
                json.put(KEY_ROM_TYPE, platform);
                json.put(KEY_NAME, name);
                json.put(KEY_ACTION_TYPE, actionType);
                json.put(KEY_ACTION, action);
                json.put(KEY_DATA, data);
            } catch (Exception e) {
                Logger.e(TAG, "CustomButton toJSON error: " + e.getMessage());
            }
            return json;
        }
        
        @Override
        public String toString() {
            return "CustomButton{" +
                    "msgId='" + msgId + '\'' +
                    ", platform=" + platform +
                    ", name='" + name + '\'' +
                    ", actionType=" + actionType +
                    ", action='" + action + '\'' +
                    ", data='" + data + '\'' +
                    '}';
        }
    }

    /**
     * 获取自定义按钮列表
     * @return 自定义按钮列表
     */
    public ArrayList<CustomButton> getCustomButtons() {
        ArrayList<CustomButton> buttons = new ArrayList<>();
        if (customButtons != null) {
            try {
                for (int i = 0; i < customButtons.length(); i++) {
                    JSONObject buttonJson = customButtons.getJSONObject(i);
                    CustomButton button = CustomButton.fromJSON(buttonJson);
                    if (button != null) {
                        buttons.add(button);
                    }
                }
            } catch (Exception e) {
                Logger.e(TAG, "Parse custom buttons error: " + e.getMessage());
            }
        }
        return buttons;
    }

    /**
     * 设置自定义按钮列表
     * @param buttons 自定义按钮列表
     */
    public void setCustomButtons(List<CustomButton> buttons) {
        if (buttons != null && !buttons.isEmpty()) {
            try {
                customButtons = new JSONArray();
                for (CustomButton button : buttons) {
                    customButtons.put(button.toJSON());
                }
            } catch (Exception e) {
                Logger.e(TAG, "Set custom buttons error: " + e.getMessage());
            }
        } else {
            customButtons = null;
        }
    }


    /*********** 应用内消息 end ************************************************************************************/
    public void setClickAction(String action){
        clickAction=action;
    }
    public static PushEntity parseInApp(PushEntity entity) {
        try {
            //通知 添加字段标识为通知转 in app消息
            JSONObject json = new JSONObject(entity.originalMessage);
            if (null == json) {
                return null;
            }
            int type = json.getInt(InAppConstants.TYPE);
            if (!isSupportType(type))  {
                Logger.ke(TAG, "parseInApp not support type="+type );

                return null;
            }
            if (json.has(InAppConstants.TARGET)) {
                JSONArray targets = json.optJSONArray(InAppConstants.TARGET);
                if (targets.length() > 0) {
                    entity.target = targets.optString(0);
                }
            }
            entity.msgTime = System.currentTimeMillis();
            entity.delay = json.getInt(InAppConstants.DELAY);
            entity.expired = Long.parseLong(json.getString(InAppConstants.EXPIRED));
            entity.interval = json.getInt(InAppConstants.INTERVAL);
            entity.inAppPriority = getPriority(type);
            entity.inAppType = type;
            entity.extras=json.optString(InAppConstants.EXTRAS);
            entity.notificationTargetEvent=json.optJSONArray(InAppConstants.TARGET_EVENT);
            if (json.has(InAppConstants.BANNER)) {
                JSONObject banner = json.getJSONObject(InAppConstants.BANNER);

                if(BaseInAppWrapper.BANNER_ALL==type){
                    //title content
                    entity.titleJSon=banner.getJSONObject(InAppConstants.TITLE);
                    entity.contentJSon=banner.getJSONObject(InAppConstants.CONTENT);
                    entity.inAppMsgTitle=entity.titleJSon.optString(InAppConstants.TEXT);
                    entity.inAppMsgContentBody=entity.contentJSon.optString(InAppConstants.TEXT);
                }
                if(BaseInAppWrapper.BANNER_IMAGE_ONLY==type){
                    String imagePath = json.getString(InAppConstants.IMAGE);
                    if(TextUtils.isEmpty(imagePath)){
                        Logger.ke(TAG, "parseInApp image value is null" );
                        return null;
                    }
                    entity.image=imagePath;

                }

                if (banner != null && banner.has(InAppConstants.DURATION)) {
                    entity.inAppMsgShowTime = banner.getInt(InAppConstants.DURATION) / 1000;
                }
                if (banner != null && banner.has(InAppConstants.LOCATION)) {
                    entity.inAppMsgShowPos = banner.getInt(InAppConstants.LOCATION);
                }
            }
            if (json.has(InAppConstants.FULL)) {
                //image
                String imagePath = json.getString(InAppConstants.IMAGE);
                if(TextUtils.isEmpty(imagePath)){
                    Logger.ke(TAG, "parseInApp image value is null" );

                    return null;
                }
                entity.image=imagePath;
                JSONObject full = json.getJSONObject(InAppConstants.FULL);
                if (full != null && full.has(InAppConstants.DURATION)) {
                    entity.inAppMsgShowTime = full.getInt(InAppConstants.DURATION) / 1000;
                }
            }
            if (json.has(InAppConstants.INTERSTITIAL)) {
                if(BaseInAppWrapper.INTERSTITIAL_IMAGE_ONLY==type){
                    //image
                    String imagePath = json.getString(InAppConstants.IMAGE);
                    if(TextUtils.isEmpty(imagePath)){
                        Logger.ke(TAG, "parseInApp image value is null" );

                        return null;
                    }
                    entity.image=imagePath;
                }
                JSONObject interstitial = json.optJSONObject(InAppConstants.INTERSTITIAL);
                JSONObject title = interstitial.optJSONObject(InAppConstants.TITLE);
                if(title!=null){
                    entity.inAppMsgTitle= title.optString(InAppConstants.TEXT);
                }
                JSONObject content = interstitial.optJSONObject(InAppConstants.CONTENT);
                if(content!=null){
                    entity.inAppMsgContentBody= content.optString(InAppConstants.TEXT);
                }
            }

            return entity;
        } catch (Throwable ex) {
            Logger.ke(TAG, "parseInApp Throwable=" + ex);
        }
        return null;
    }

    private static boolean isSupportType(int type){
        if(BaseInAppWrapper.BANNER_ALL==type||BaseInAppWrapper.BANNER_IMAGE_ONLY==type
                ||BaseInAppWrapper.INTERSTITIAL==type||BaseInAppWrapper.INTERSTITIAL_IMAGE_ONLY==type
                ||BaseInAppWrapper.FULL_CLOSE==type||BaseInAppWrapper.FULL_COUNTDOWN==type){
            return true;
        }
        return false;
    }

    private static int getPriority(int anInt) {
        String type = String.valueOf(anInt);
        if (type.startsWith("1")) {
            return InAppConstants.PRIORITY_BANNER;
        } else if (type.startsWith("2")) {
            return InAppConstants.PRIORITY_INTERSTITIAL;
        } else if (type.startsWith("3")) {
            return InAppConstants.PRIORITY_FULL;
        }
        return -1;
    }

    public void parseNotification(Context context) {
        try {
            JSONObject jsonObject = new JSONObject(originalMessage);
            JSONObject secondJsonObject = jsonObject.optJSONObject(KEY_MESSAGE_BODY_CONTENT);
            int msgType = secondJsonObject.optInt(KEY_MSG_TYPE, 0);
            this.type = msgType;
            if (msgType != 0) {
                return;
            }
            this.isFullScreen = (secondJsonObject.optInt(KEY_FULL_SCREEN, 0) >= 1);
            this.notificationRemoveMode = secondJsonObject.optInt(KEY_NOTI_REMOVE_MODE, 1);
            this.notificationTitle = secondJsonObject.optString(KEY_NOTI_TITLE, "");
            this.notificationBgColor = secondJsonObject.optString(KEY_BG_COLOR, "");
            this.notificationAppName = secondJsonObject.optString(KEY_NOTI_APP_NAME, "");

            this.notificationContent = secondJsonObject.optString(KEY_NOTI_CONTENT, "");
            this.notificationStyle = secondJsonObject.optInt(KEY_NOTI_STYLE, NOTI_STYLE_DEFAULT);
            this.notificationBigText = secondJsonObject.optString(KEY_NOTI_BIG_TEXT, "");
            this.notificationBigPicPath = secondJsonObject.optString(KEY_NOTI_BIG_PIC_PATH, "");
            this.notificationInbox = secondJsonObject.optString(KEY_NOTI_INBOX, "");
            this.notificationExtra = secondJsonObject.optString(KEY_NOTIFICATION_EXTRAS, "");
            this.notificationPriority = ImportanceT.getPriority(secondJsonObject);//secondJsonObject.optInt(KEY_NOTI_PRIORITY, 0);
            this.notificationImportance = ImportanceT.getNotificationImportance(secondJsonObject);
            this.notificationCategory = secondJsonObject.optString(KEY_NOTI_CATEGORY, "");
            this.notificationAlertType = secondJsonObject.optInt(KEY_NOTI_ALERT_TYPE, Notification.DEFAULT_ALL);
            this.notificationChannelId = secondJsonObject.optString(KEY_NOTI_CHANNEL_ID);
            this.displayForeground = secondJsonObject.optString(KEY_DISPLAY_FOREGROUND);


            this.smallIcon = secondJsonObject.optString(KEY_SMALL_ICON, "");
            this.largeIcon = secondJsonObject.optString(KEY_LARGE_ICON, "");
            this.source = secondJsonObject.optString(KEY_SOURCE, "");
            this.normalSmallIcon = secondJsonObject.optString(KEY_NORMAL_SMALL_ICON, "");

            this.inAppIntent = secondJsonObject.optString(KEY_MSG_INTENT);
            JSONObject intentJSONObject = secondJsonObject.optJSONObject(KEY_MSG_INTENT);
            if (intentJSONObject != null) {
                this.deeplink = intentJSONObject.optString(KEY_DEEP_LINK, "");
                this.failedAction = intentJSONObject.optInt(KEY_FAILED_LINK_ACTION, 0);
                this.failedLink = intentJSONObject.optString(KEY_FAILED_ACTION_LINK, "");
                this.targetPkgName = intentJSONObject.optString(KEY_TARGET_PKGNAME, "");
                this.deeplinkBuilderId = intentJSONObject.optInt(KEY_DEEP_LINK_BUILDER_ID,0);
                this.sspWxAppId = intentJSONObject.optString(KEY_SSP_WX_APP_ID, "");
                this.sspWmOriginId = intentJSONObject.optString(KEY_SSP_WX_MINI_ORIGIN_ID, "");
                this.sspWmType = intentJSONObject.optInt(KEY_SSP_WX_MINI_TYPE, 0);
            }
            if (TextUtils.isEmpty(notificationTitle)) {
                Logger.dd(TAG, "Not found notificaiton title for developer mode. Use the application name.");
                notificationTitle = AndroidUtil.getAppName(context);
            }
            JSONObject richObjecy = secondJsonObject.optJSONObject(KEY_RICH_MSG_CONTENT);

            boolean aNull = secondJsonObject.isNull(KEY_RICH_MSG_CONTENT);
            if (!aNull && richObjecy != null) {
               parseRichType(richObjecy);
            }
            if (secondJsonObject.has(KEY_BADGE_ADD_NUM)){
                badgeAddNum = secondJsonObject.optInt(KEY_BADGE_ADD_NUM);
            } else {
                badgeAddNum = null;
            }

            sound = secondJsonObject.optString(KEY_SOUND);

            showBeginTime = secondJsonObject.optString(KEY_SHOW_BEGIN_TIME);
            showEndTime = secondJsonObject.optString(KEY_SHOW_END_TIME);
            notificationTargetEvent = secondJsonObject.optJSONArray(KEY_NOTI_TARGET_EVENT);
            
            // 解析自定义按钮
            customButtons = jsonObject.optJSONArray(KEY_CUSTOM_BUTTONS);

        } catch (Throwable throwable) {
            Logger.ww(TAG, "parse notification failed:" + throwable.getMessage());
        }
    }

    /**
     * 解析通知转in app消息
     * @param entity
     * @return
     */
    public static PushEntity parseNotifyInApp(Context context, PushEntity entity){
        try{
            //通知 添加字段标识为通知转 in app消息
            JSONObject jsonObject = new JSONObject(entity.originalMessage);
            JSONObject inappJson = jsonObject.optJSONObject("inapp");
            if(null == inappJson){
                return null;
            }

            entity.parseNotification(context);
            entity.inAppMsgTitle = entity.notificationTitle;
            entity.inAppMsgContentBody = entity.notificationContent;
            entity.inAppMsgDelayDisplayTime = inappJson.optInt("inapp_delay_display_time", 10) * 1000;//默认10，后台到前台
            entity.inAppTplUrl = inappJson.optString("inapp_h5_tpl_url", "");
            entity.inAppPriority = InAppConstants.PRIORITY_NOTIFY_TO_IN_APP;
            entity.inAppIsDisplayDirect = inappJson.optInt("inapp_display_direct", 0) == 1;//是否直接展示，1直接展示
            entity.inAppMsgShowPos = inappJson.optInt("inapp_show_pos", 0);//消息展示位置，默认0顶部；1底部
            entity.inAppMsgShowTime = inappJson.optInt("inapp_show_threshold_time", 5);//banner展示停留时间
            String picPath = entity.largeIcon;
            if(!TextUtils.isEmpty(picPath)){
                entity.inAppShowResList.add(picPath);//大图标 n_large_icon 仅支持网络图片
            }
            entity.msgTime = System.currentTimeMillis();
            entity.expired = DateUtils.getTime(inappJson.optString("inapp_end_time", ""));//通知in app失效时间
            entity.notifyInAppCacheNumb = inappJson.optInt("inapp_max_cache_numb", 10);//通知in app缓存数目
            entity.inAppMsgToUser = inappJson.optInt("inapp_msg_to_user", 1);// 默认消息回调用户，此参数后台暂不支持,push390
            entity.inAppType = 40;//默认通知转Inapp消息为40
            //构建in app模板数据
            JSONObject tplData= new JSONObject();
            tplData.put("in_title", entity.inAppMsgTitle);
            tplData.put("in_body_content", entity.inAppMsgContentBody);
            tplData.put("in_pic_path1", picPath);
            entity.inAppTplData = tplData.toString();

            return entity;
        }catch (Throwable ex){

        }

        return null;
    }

    private void parseRichType(JSONObject richObjecy) {
        isRichPush = true;
        showUrl = richObjecy.optString(KEY_SHOW_URL, "").trim();
        showTitle = richObjecy.optString(KEY_SHOW_TITLE, "").trim();
        if (!TextUtils.isEmpty(showUrl) && !AndroidUtil.checkValidUrl(showUrl)) {
            showUrl = "https://" + showUrl;
            Logger.i(TAG, "Add http to non-prefix url: " + showUrl);
        }
        richType = richObjecy.optInt(KEY_RICH_TYPE, 0);
        jumpMode = richObjecy.optInt(KEY_JUMP_MODE, 0);
        showMode = richObjecy.optInt(KEY_SHOW_MODE, 0);

        if ((RICH_TYPE_MSG_FLOW == richType) || (RICH_TYPE_POP_WINDOW == richType)
                || (RICH_TYPE_LANDING_PAGE == richType)) {
            showResourceList = Utils.jsonArray2StringList(richObjecy.optJSONArray(KEY_SHOW_RESOURCES));
        }
        fromNum = richObjecy.optString(KEY_FROM_NUM, "");
        toNum = richObjecy.optString(KEY_TO_NUM, "");
    }


    /**
     * 三方通道通知解析
     * @param context
     * @param content
     * @param tMessageId
     * @return
     */
    public static PushEntity parseThirdNotification(Context context, String content, String tMessageId) {
        PushEntity pushEntity = new PushEntity();
        try {
            JSONObject jsonObject = new JSONObject(content);
            pushEntity.messageId = jsonObject.optString("_jmsgid_");
            if(pushEntity.messageId.isEmpty()){
                //兼容FCM
                pushEntity.messageId = jsonObject.optString("msg_id");
            }
            // 透传字段
            pushEntity.jData = parseJData(pushEntity.messageId,jsonObject);

            pushEntity.platform = (byte) jsonObject.optInt(KEY_PLATE_FROM);
            int showType = jsonObject.optInt("show_type",-1);
            //m_content
            JSONObject mContentJsonObject = jsonObject.optJSONObject("m_content");
            if(mContentJsonObject!=null) {
                pushEntity.notificationContent = mContentJsonObject.optString("n_content");
                pushEntity.notificationTitle = mContentJsonObject.optString("n_title");
                pushEntity.notificationBgColor = mContentJsonObject.optString(KEY_BG_COLOR);
                pushEntity.notificationExtra = mContentJsonObject.optString("n_extras");
                pushEntity.notificationChannelId = mContentJsonObject.optString(KEY_NOTI_CHANNEL_ID);
                pushEntity.displayForeground = mContentJsonObject.optString(KEY_DISPLAY_FOREGROUND);
                pushEntity.notificationAlertType = mContentJsonObject.optInt(KEY_NOTI_ALERT_TYPE);
                pushEntity.notificationPriority = ImportanceT.getPriority(mContentJsonObject);//mContentJsonObject.optInt(KEY_NOTI_PRIORITY);
                pushEntity.notificationImportance = ImportanceT.getNotificationImportance(mContentJsonObject);
                pushEntity.displayForeground = mContentJsonObject.optString(KEY_DISPLAY_FOREGROUND);
                pushEntity.sound = mContentJsonObject.optString(KEY_SOUND);
                pushEntity.notificationRemoveMode = mContentJsonObject.optInt(KEY_NOTI_REMOVE_MODE,1);
                pushEntity.notificationTargetEvent = mContentJsonObject.optJSONArray(KEY_NOTI_TARGET_EVENT);
                
                // 解析自定义按钮
                pushEntity.customButtons = mContentJsonObject.optJSONArray(KEY_CUSTOM_BUTTONS);
                //rich_content
                JSONObject richContentJsonObject = mContentJsonObject.optJSONObject("rich_content");
                if (richContentJsonObject != null) {
                    pushEntity.isRichPush = true;
                    pushEntity.parseRichType(richContentJsonObject);
                    pushEntity.messageVersion = 3;
                } else {
                    pushEntity.messageVersion = 4;
                    //用来区分是不是富媒体
                    pushEntity.richType = -1;
                }
            }else{
                //兼容FCM
                pushEntity.notificationContent = jsonObject.optString("n_content");
                pushEntity.notificationTitle = jsonObject.optString("n_title");
                pushEntity.notificationBgColor = jsonObject.optString(KEY_BG_COLOR);
                pushEntity.notificationTargetEvent = jsonObject.optJSONArray(KEY_NOTI_TARGET_EVENT);
                pushEntity.notificationExtra = jsonObject.optString("n_extras");
                pushEntity.notificationChannelId = jsonObject.optString(KEY_NOTI_CHANNEL_ID);
                pushEntity.displayForeground = jsonObject.optString(KEY_DISPLAY_FOREGROUND);
                pushEntity.notificationAlertType = jsonObject.optInt(KEY_NOTI_ALERT_TYPE);
                pushEntity.notificationPriority = ImportanceT.getPriority(jsonObject);//jsonObject.optInt(KEY_NOTI_PRIORITY);
                pushEntity.notificationImportance = ImportanceT.getNotificationImportance(jsonObject);
                pushEntity.displayForeground = jsonObject.optString(KEY_DISPLAY_FOREGROUND);
                pushEntity.platform = (byte) jsonObject.optInt("rom_type");
                pushEntity.overrideMessageId =  jsonObject.optString("override_msg_id");
                pushEntity.sound = jsonObject.optString(KEY_SOUND);
                
                // 解析自定义按钮（兼容FCM）
                pushEntity.customButtons = jsonObject.optJSONArray(KEY_CUSTOM_BUTTONS);
            }
            if(showType!=-1){
                pushEntity.messageVersion = showType;
            }
            pushEntity.type = 0;
            //当前是固定值--> "full_screen": 1
            pushEntity.isFullScreen = true;
            pushEntity.appId = context.getPackageName();
        } catch (Throwable e) {
            Logger.e(TAG,"parseContent error:"+e);
            //TODO:: 解析失败如果能获取到message id是否要添加上报
            String messageid = "NO MSGID";
            byte plateform = 0;
            if(!TextUtils.isEmpty(pushEntity.messageId)){
                messageid = pushEntity.messageId;
                plateform = pushEntity.platform;
            }
            JPushReportHelper.reportThirdSDKMsgActionResult(messageid, tMessageId,
                    plateform, ReportStateCode.RESULT_TYPE_JSON_LOAD_FAIL, context);
            return null;
        }
        return pushEntity;
    }


    public EntityKey getEntityKey() {
        return new EntityKey(this);
    }

    public static PushEntity parseEntity(String json, String appId, String appkey, long msgid) {
        PushEntity pushEntity = null;
        //解析
        try {
            JSONObject topJsonObject = new JSONObject(json);
            pushEntity = new PushEntity();
            String tempMsg = topJsonObject.optString(KEY_MESSAGE_ID_V2, "");
            if (TextUtils.isEmpty(tempMsg)) tempMsg = topJsonObject.optString(KEY_MESSAGE_ID, "");
            if (TextUtils.isEmpty(tempMsg)) {
                tempMsg = topJsonObject.optString("_jmsgid_", "");
            }
            if (TextUtils.isEmpty(tempMsg)) {
                tempMsg = msgid + "";
            }
            Logger.d(TAG, "preParseOriginalMsgMessage msgId = " + tempMsg);
            pushEntity.messageId = tempMsg;
            pushEntity.appId = appId;
            pushEntity.senderId = appkey;

            // 透传字段
            pushEntity.jData = parseJData(pushEntity.messageId,topJsonObject);
            //SDK请求时上报的唯一请求id, ssp
            String sequenceId = topJsonObject.optString("sequence_id", "");
            pushEntity.sequenceId = sequenceId;
            setSequenceId(tempMsg, sequenceId);

            boolean notificationOnly = topJsonObject.optInt(KEY_NOTIFICATION_ONLY, 0) == 1;
            int notificationOnlyId = 0;
            if (notificationOnly) {
                notificationOnlyId = topJsonObject.optInt(KEY_NOTIFICATION_ONLY_ID, 0);
            }
            pushEntity.notificationOnly = notificationOnly;
            pushEntity.notificationBuilderId = notificationOnlyId;
            pushEntity.originalMessage = json;
            pushEntity.messageVersion = topJsonObject.optInt(KEY_PROTOCOL_VERSION, MESSAGE_V3);
            pushEntity.platform = (byte) topJsonObject.optInt(KEY_PLATE_FROM);
            pushEntity.notificationType = topJsonObject.optInt(KEY_NOTIFICATION_TYPE, 0);
            pushEntity.overrideMessageId = topJsonObject.optString(KEY_OVERRIDE_MESSAGE_ID, "");

            //解析自定义消息
            pushEntity.message = topJsonObject.optString(KEY_MESSAGE, "");
            pushEntity.contentType = topJsonObject.optString(KEY_CONTENT_TYPE, "");
            pushEntity.title = topJsonObject.optString(KEY_TITLE, "");
            pushEntity.extras = topJsonObject.optString(KEY_EXTRAS, "");
            
            // 解析自定义按钮
//            pushEntity.customButtons = topJsonObject.optJSONArray(KEY_CUSTOM_BUTTONS);
        } catch (Throwable throwable) {
            Logger.w(TAG, "processMessage failed:" + throwable.getMessage());
        }
        return pushEntity;
    }

    public NotificationMessage toNotificationMessage() {
        NotificationMessage notificationMessage = new NotificationMessage();

        notificationMessage.appkey = senderId;
        notificationMessage.msgId = messageId;
        notificationMessage.notificationAlertType = notificationAlertType;
        notificationMessage.notificationBigPicPath = notificationBigPicPath;
        notificationMessage.notificationBigText = notificationBigText;
        notificationMessage.notificationBuilderId = notificationBuilderId;
        notificationMessage.notificationCategory = notificationCategory;
        notificationMessage.notificationContent = notificationContent;
        notificationMessage.notificationExtras = notificationExtra;
        notificationMessage.notificationId = notificationId;
        notificationMessage.notificationInbox = notificationInbox;
        notificationMessage.notificationLargeIcon = largeIcon;
        notificationMessage.notificationPriority = notificationPriority;
        notificationMessage.notificationImportance = notificationImportance;
        notificationMessage.notificationSmallIcon = smallIcon;
        notificationMessage.notificationStyle = notificationStyle;
        notificationMessage.notificationTitle = notificationTitle;
        notificationMessage.notificationTargetEvent = notificationTargetEvent;
        notificationMessage.appId = appId;
        notificationMessage.notificationType = notificationType;
        notificationMessage.developerArg0 = developerArg0;
        notificationMessage.notificationChannelId = notificationChannelId;

        notificationMessage.isRichPush = isRichPush;
        notificationMessage.richType = richType;
        notificationMessage._webPagePath = _webPagePath;
        notificationMessage.showResourceList = showResourceList;
        notificationMessage.platform = platform;

        try{
            //deeplink 需要放try catch里，360之前版本动态加载，会出现通知无法展示
            //showNotification toNotificationMessage, 无法找到deeplink字段异常 add by llx 2020.07.15
            notificationMessage.deeplink = deeplink;
            notificationMessage.failedAction = failedAction;
            notificationMessage.failedLink = failedLink;
            notificationMessage.targetPkgName = targetPkgName;

            //jpush 358新增的参数。动态加载358以上版本时，可能出现赋值错误问题
            notificationMessage.displayForeground = displayForeground;

            notificationMessage.sspWxAppId = sspWxAppId;
            notificationMessage.sspWmOriginId = sspWmOriginId;
            notificationMessage.sspWmType = sspWmType;
            notificationMessage.isWmDeepLink = isWmDeepLink;

            notificationMessage.inAppMsgTitle = inAppMsgTitle;
            notificationMessage.inAppMsgContentBody = inAppMsgContentBody;
            notificationMessage.inAppMsgType = inAppMsgType;
            notificationMessage.inAppMsgShowType = inAppMsgShowType;//0纯图片；1纯文本；2 图文（左图右文）；3图文（左文右图）
            notificationMessage.inAppMsgShowPos = inAppMsgShowPos; //显示位置，0顶部；1底部

            notificationMessage.inAppShowTarget = target;
            notificationMessage.inAppExtras = extras;
            notificationMessage.inAppClickAction = clickAction;

            if(JPushConstants.SDK_VERSION_CODE>=408) {
                notificationMessage.notificationNormalSmallIcon = normalSmallIcon;
            }

        }catch (Throwable throwable){
            Logger.w(TAG, "pushEntry toNotificationMessage error" + throwable.getMessage());
        }

        try {
            if(JPushConstants.SDK_VERSION_CODE > 590) {//todo weiry 这个版本号对不对
                // 传递自定义按钮信息
                notificationMessage.customButtons = customButtons;
            }
        } catch (Throwable e) {
        }
        return notificationMessage;
    }

    @Override
    public String toString() {
        return "PushEntity{" +
                "appId='" + appId + '\'' +
                ", senderId='" + senderId + '\'' +
                ", messageId='" + messageId + '\'' +
                ", jData='" + jData + '\'' +
                ", notificationId=" + notificationId +
                ", messageType=" + messageType +
                ", overrideMessageId='" + overrideMessageId + '\'' +
                ", originalMessage='" + originalMessage + '\'' +
                ", messageVersion=" + messageVersion +
                ", notificationOnly=" + notificationOnly +
                ", notificationBuilderId=" + notificationBuilderId +
                ", notificationType=" + notificationType +
                ", message='" + message + '\'' +
                ", contentType='" + contentType + '\'' +
                ", title='" + title + '\'' +
                ", extras='" + extras + '\'' +
                ", type=" + type +
                ", isFullScreen=" + isFullScreen +
                ", notificationRemoveMode=" + notificationRemoveMode +
                ", notificationTitle='" + notificationTitle + '\'' +
                ", notificationBgColor='" + notificationBgColor + '\'' +
                ", notificationAppName='" + notificationAppName + '\'' +
                ", notificationContent='" + notificationContent + '\'' +
                ", notificationStyle=" + notificationStyle +
                ", notificationBigText='" + notificationBigText + '\'' +
                ", notificationBigPicPath='" + notificationBigPicPath + '\'' +
                ", notificationInbox='" + notificationInbox + '\'' +
                ", notificationPriority=" + notificationPriority +
                ", notificationImportance=" + notificationImportance +
                ", notificationCategory='" + notificationCategory + '\'' +
                ", notificationExtra='" + notificationExtra + '\'' +
                ", notificationAlertType=" + notificationAlertType +
                ", notificationChannelId='" + notificationChannelId + '\'' +
                ", displayForeground='" + displayForeground + '\'' +
                ", source='" + source + '\'' +
                ", smallIcon='" + smallIcon + '\'' +
                ", largeIcon='" + largeIcon + '\'' +
                ", normalSmallIcon='" + normalSmallIcon + '\'' +
                ", deeplink='" + deeplink + '\'' +
                ", failedAction=" + failedAction +
                ", failedLink='" + failedLink + '\'' +
                ", targetPkgName='" + targetPkgName + '\'' +
                ", deeplinkBuilderId=" + deeplinkBuilderId +
                ", isRichPush=" + isRichPush +
                ", showUrl='" + showUrl + '\'' +
                ", showTitle='" + showTitle + '\'' +
                ", _webPagePath='" + _webPagePath + '\'' +
                ", jumpMode=" + jumpMode +
                ", richType=" + richType +
                ", showMode=" + showMode +
                ", showResourceList=" + showResourceList +
                ", fromNum='" + fromNum + '\'' +
                ", toNum='" + toNum + '\'' +
                ", platform=" + platform +
                ", badgeAddNum=" + badgeAddNum +
                ", geofenceid='" + geofenceid + '\'' +
                ", radius=" + radius +
                ", status='" + status + '\'' +
                ", repeat=" + repeat +
                ", hasShow=" + hasShow +
                ", expiration=" + expiration +
                ", longitude=" + longitude +
                ", latitude=" + latitude +
                ", lastGeoStatus='" + lastGeoStatus + '\'' +
                ", developerArg0='" + developerArg0 + '\'' +
                ", sound='" + sound + '\'' +
                ", showBeginTime='" + showBeginTime + '\'' +
                ", showEndTime='" + showEndTime + '\'' +
                ", inAppMsgContent='" + inAppMsgContent +'\'' +
                ", inAppIntent='" + inAppIntent +
                ", inAppWebPageUrl = '" + inAppWebPageUrl + '\'' +
                ", inAppProtocolVer = '" + inAppProtocolVer + '\'' +
                ", inAppSSPGap = '" + inAppSSPGap + '\'' +
                ", inAppCheckIntent = '" + inAppCheckIntent + '\'' +
                ", inAppTplContent = '" + inAppTplContent+ '\'' +
                ", inAppTplId = '" + inAppTplId+ '\'' +
                ", inAppTplUrl = '" + inAppTplUrl+ '\'' +
                ", inAppMarginY  = '" + inAppMarginY+ '\'' +
                ", inAppTplData = '" + inAppTplData + '\'' +
                ", inAppIntentActions = '" + inAppIntentActions+ '\'' +
                ", inAppType= '" + inAppType + '\'' +
                ", notifyInAppEndTime= '" + notifyInAppEndTime + '\'' +
                ", notifyInAppEndTime= '" + notifyInAppCacheNumb + '\'' +
                ", notifyInAppMsgType= '" + notifyInAppMsgType + '\'' +
                ", inAppPriority= '" + inAppPriority + '\'' +
                ", msgTime= '" + msgTime + '\'' +
                ", inAppIsDisplayDirect= '" + inAppIsDisplayDirect + '\'' +
                ", inAppFixed= '" + inAppFixed + '\'' +
                ", inAppBlackConf= '" + inAppBlackConf + '\'' +
                ", inAppAnimatorConf= '" + inAppAnimatorConf + '\'' +
                ", inAppAdPosition= '" + inAppAdPosition + '\'' +
                ", inAppAdPosId= '" + inAppAdPosId + '\'' +
                ", inAppFragment= '" + inAppFragment + '\'' +
                ", inAppShowCoordinate= '" + inAppShowCoordinate + '\'' +
                ", inAppCoordinateType= '" + inAppCoordinateType + '\'' +
                ", inAppWinWidth= '" + inAppWinWidth + '\'' +
                ", inAppWinHeight= '" + inAppWinHeight + '\'' +
                ", sequenceId= '" + sequenceId + '\'' +
                ", swipeDismiss= '" + swipeDismiss + '\'' +
                ", customButtons= '" + customButtons + '\'' +
                '}';
    }

    public static PushEntity parseJSONString(String string){
        try {

            JSONObject json = new JSONObject(string);
            PushEntity entity = new PushEntity();
            entity.msgType = json.optInt("msgType",-1);
            entity.appId = json.optString("appId");
            entity.senderId = json.optString("senderId");
            entity.messageId = json.optString("messageId");
            entity.jData = parseJData(entity.messageId,json);
            entity.notificationId = json.optInt("notificationId");
            entity.messageType = json.optInt("messageType");
            entity.overrideMessageId = json.optString("overrideMessageId");
            entity.originalMessage = json.optString("originalMessage");
            entity.messageVersion = json.optInt("messageVersion");
            entity.notificationOnly = json.optBoolean("notificationOnly");
            entity.notificationBuilderId = json.optInt("notificationBuilderId");
            entity.notificationType = json.optInt("notificationType");
            entity.message = json.optString("message");
            entity.contentType = json.optString("contentType");
            entity.title = json.optString("title");
            entity.extras = json.optString("extras");
            entity.type = json.optInt("type");
            entity.isFullScreen = json.optBoolean("isFullScreen");
            entity.notificationRemoveMode = json.optInt("notificationRemoveMode");
            entity.notificationTitle = json.optString("notificationTitle");
            entity.notificationBgColor = json.optString("notificationBgColor");
            entity.notificationTargetEvent = json.optJSONArray("notificationTargetEvent");
            entity.notificationAppName = json.optString("notificationAppName");
            entity.notificationContent = json.optString("notificationContent");
            entity.notificationStyle = json.optInt("notificationStyle");
            entity.notificationBigText = json.optString("notificationBigText");
            entity.notificationBigPicPath = json.optString("notificationBigPicPath");
            entity.notificationInbox = json.optString("notificationInbox");
            entity.notificationPriority = json.optInt("notificationPriority");
            entity.notificationImportance = json.optInt("notificationImportance");
            entity.notificationCategory = json.optString("notificationCategory");
            entity.notificationExtra = json.optString("notificationExtra");
            entity.notificationAlertType = json.optInt("notificationAlertType");
            entity.notificationChannelId = json.optString("notificationChannelId");
            entity.displayForeground = json.optString("displayForeground");
            entity.source = json.optString("source");
            entity.smallIcon = json.optString("smallIcon");
            entity.largeIcon = json.optString("largeIcon");
            entity.normalSmallIcon = json.optString("normalSmallIcon");
            entity.deeplink = json.optString("deeplink");
            entity.failedAction = json.optInt("failedAction");
            entity.failedLink = json.optString("failedLink");
            entity.targetPkgName = json.optString("targetPkgName");
            entity.deeplinkBuilderId = json.optInt("deeplinkBuilderId");
            entity.isRichPush = json.optBoolean("isRichPush");
            entity.showUrl = json.optString("showUrl");
            entity.showTitle = json.optString("showTitle");
            entity._webPagePath = json.optString("_webPagePath");
            entity.jumpMode = json.optInt("jumpMode");
            entity.richType = json.optInt("richType");
            entity.showMode = json.optInt("showMode");
            try {
                String list = json.optString("showResourceList");
                if (!TextUtils.isEmpty(list)){
                    String[] strings = list.split(",");
                    entity.showResourceList = new ArrayList<>(Arrays.asList(strings));
                }
            }catch (Throwable e){
                Logger.e(TAG, "showResourceList e:" + e);
            }
            entity.fromNum = json.optString("fromNum");
            entity.toNum = json.optString("toNum");
            entity.platform = (byte) json.optInt("platform");
            if (json.has("badgeAddNum")){
                entity.badgeAddNum = json.optInt("badgeAddNum");
            }
            entity.geofenceid = json.optString("geofenceid");
            entity.radius = json.optLong("radius");
            entity.status = json.optString("status");
            entity.repeat = json.optBoolean("repeat");
            entity.hasShow = json.optBoolean("hasShow");
            entity.expiration = json.optLong("expiration");
            entity.longitude = json.optDouble("longitude");
            entity.latitude = json.optDouble("latitude");
            entity.lastGeoStatus = json.optString("lastGeoStatus");
            entity.developerArg0 = json.optString("developerArg0");
            entity.sound = json.optString("sound");
            entity.showBeginTime = json.optString("showBeginTime");
            entity.showEndTime = json.optString("showEndTime");
            entity.isWmDeepLink = json.optBoolean("isWmDeepLink");
            entity.sspWxAppId = json.optString("wxAppId");
            entity.sspWmOriginId = json.optString("miniOriginid");
            entity.sspWmType = json.optInt("miniType");
            entity.inAppMsgContent = json.optString("inAppMsgContent");
            entity.inAppIntent = json.optString("inAppIntent");
            entity.inAppMsgTitle = json.optString("inAppMsgTitle");
            entity.inAppMsgContentBody = json.optString("inAppMsgContentBody");
            entity.target = json.optString("target");
            entity.clickAction = json.optString("clickAction");
            entity.extras = json.optString("extras");
            entity.inAppMsgType = json.optInt("inAppMsgType");
            entity.inAppMsgShowType = json.optInt("inAppMsgShowType");//0纯图片；1纯文本；2 图文（左图右文）；3图文（左文右图）
            entity.inAppMsgShowPos = json.optInt("inAppMsgShowPos"); //显示位置，0顶部；1底部
            entity.inAppMsgShowAniAction = json.optInt("inAppMsgShowAniAction");//消息展示动画类型：0从上往下或从下往上（顶部/底部）；1 从右往左；2 从左往右
            entity.inSupportNotifyAni = json.optInt("inSupportNotifyAni");//模板是否支持模拟横幅通知的动画，0 不支持； 1支持，since push4.1.0
            entity.inSupportVibration = json.optInt("inSupportVibration");//是否支持震动(仅针对模拟通知模板生效），0不支持； 1支持，默认为0，since4.1.0
            entity.inAppIcon = json.optString("inAppIcon");//应用app icon 图片路径，since4.1.0
            entity.inAppMsgDismissAniAction = json.optInt("inAppMsgDismissAniAction");//默认为0，消息消失动画类型：0从左往右或从右往左；1：从下往上或从上往下（顶部/底部）
            entity.inAppMsgShowBackground = json.optInt("inAppMsgShowBackground");//0仅在前台展示；1支持在后台展示
            entity.inAppMsgAllowIntercept = json.optInt("inAppMsgAllowIntercept");//消息是否允许被拦截，用户自定义拦截处理（提供回调给开发者在指定页面对消息拦截不展示，但有的消息不允许用户拦截）
            entity.inAppMsgFilterMsg = json.optInt("inAppMsgFilterMsg");//是否需要过滤消息，0不过滤，1过滤。过滤消息是指收到应用内消息，需要判断之前是否收到相同文案（title+content）轻推送通知（注：轻推送通知是否也需要添加相同判断），存在相同文案通知，则将该收到消息进行丢弃
            entity.inAppMsgPicPath = json.optString("inAppMsgPicPath");//图片路径
            entity.inAppMsgCountLmt = json.optInt("inAppMsgCountLmt");//整数型，inappMessage一天最多展示数，值为0或者是没有该值均表示不限制
            entity.inAppMsgGap = json.optInt("inAppMsgGap"); //整数型，inappMessage两条消息之间的展示间隔,被限制的消息直接丢弃,单位秒,限制在一天之内的生效
            entity.inAppMsgToUser = json.optInt("inAppMsgToUser");//inappMessage消息是否需要回调用户，0不需要（默认值 ）；1需要
            entity.inAppMsgDelayDisplayTime = json.optInt("inAppMsgDelayDisplayTime");
            entity.inAppMsgPageDelayDisplayTime = json.optInt("inAppMsgPageDelayDisplayTime");
            entity.inAppMsgReportPageName = json.optInt("inAppMsgReportPageName");
            entity.inAppUseSysAlert = json.optInt("inAppUseSysAlert");
            entity.inAppMsgBackgroundColor = json.optString("inAppMsgBackgroundColor");//#FFFFFFFF 消息背景颜色，默认白色
            entity.inAppMsgTitleColor = json.optString("inAppMsgTitleColor");//标题颜色，默认黑色 #FF000000
            entity.inAppMsgContentColor = json.optString("inAppMsgContentColor");//内容颜色，默认黑色 #FF000000
            //字号
            entity.inAppMsgTitleSize = json.optInt("inAppMsgTitleSize");//标题字体大小，单位pixels
            entity.inAppMsgContentSize = json.optInt("inAppMsgContentSize");//内容字体大小，单位pixels
            entity.inAppMsgCircularSize = json.optInt("inAppMsgCircularSize");//圆角大小，默认0无圆角
            //时间
            entity.inAppMsgShowTime = json.optInt("inAppMsgShowTime");//展示时间，默认5秒，5s后自动消失
            entity.inAppMsgShowElapseTime = (float)json.optDouble("inAppMsgShowElapseTime");//消息展示滑动时间 默认0.5秒
            entity.inAppMsgDismissElapseTime = (float)json.optDouble("inAppMsgDismissElapseTime");//消息消失滑动时间，默认0.5秒

            //第二期新增
            entity.inAppWebPageUrl = json.optString("inAppWebPageUrl"); //h5模板链接（http/https 或 本地链接）
            entity.inAppProtocolVer = json.optInt("inAppProtocolVer");
            entity.inAppSSPGap = json.optInt("inAppSSPGap");
            entity.inAppCheckIntent = json.optInt("inAppCheckIntent");//检测Intent参数类型：0不需要检测；1检测跳转小程序参数；2检测Deeplink参数
            entity.inAppTplContent = json.optString("inAppTplContent");
            entity.inAppTplId = json.optString("inAppTplId");
            entity.inAppTplUrl = json.optString("inAppTplUrl");//后台下发模板地址
            entity.inAppMarginY  = (float) json.optDouble("inAppMarginY");//悬浮样式距离上边距或下边距大小
            entity.inAppTplData = json.optString("inAppTplData");
            entity.inAppIntentActions = json.optString("inAppIntentActions");

            //jpush390
            entity.inAppType = json.optInt("inAppType");
            entity.expired = json.optLong("expired");
            entity.notifyInAppCacheNumb = json.optInt("notifyInAppCacheNumb");
            entity.notifyInAppMsgType = json.optInt("notifyInAppMsgType");
            entity.inAppPriority = json.optInt("inAppPriority");
            entity.inAppIsDisplayDirect = json.optBoolean("inAppIsDisplayDirect");
            //since405
            entity.inAppBlackConf = json.optString("inAppBlackConf");
            entity.inAppAnimatorConf = json.optString("inAppAnimatorConf");
            //since 4.2.0
            entity.inAppAdPosition = json.optString("inAppAdPosition");
            entity.inAppFragment = json.optString("inAppFragment");
            entity.inAppAdPosId = json.optString("inAppAdPosId");
            //since 4.2.1
            entity.inAppCoordinateType = json.optInt("inAppCoordinateType");
            entity.inAppWinWidth = json.optInt("inAppWinWidth");
            entity.inAppWinHeight = json.optInt("inAppWinHeight");
            JSONArray jsonArray = json.optJSONArray("inAppShowCoordinate");
            entity.inAppShowCoordinate = new ArrayList<>();
            if(null != jsonArray) {
                for (int i = 0; i < jsonArray.length(); i++) {
                    float val = (float) jsonArray.getDouble(i);
                    entity.inAppShowCoordinate.add(val);
                }
            }
            //since428
            entity.inAppPosMsgCountLmt = json.optInt("inAppPosMsgCountLmt");
            entity.inAppPosMsgGap = json.optInt("inAppPosMsgGap");

            entity.inAppSizeRatio = (float) json.optDouble("inAppSizeRatio");
            //446
            entity.sequenceId = json.optString("sequenceId");

            //since 391
            entity.inAppFixed = json.optBoolean("inAppFixed");
            try {
                String list = json.optString("inAppShowResList");
                if (!TextUtils.isEmpty(list)){
                    String[] strings = list.split(",");
                    entity.inAppShowResList = new ArrayList<>(Arrays.asList(strings));//模板图片资源
                }
            }catch (Throwable e){
                Logger.e(TAG, "inAppShowResList e:" + e);
            }

            //since 453
            entity.unionADExtras =json.optString("unionADExtras");
            entity.swipeDismiss = json.optInt("swipeDismiss");
            entity.adSspSvrVer = json.optInt("adSspSvrVer");
            entity.inAppMsgStyle = json.optInt("inAppMsgStyle");
            entity.inAppMsgStyleGap = json.optInt("inAppMsgStyleGap");
            
            // 解析自定义按钮
            entity.customButtons = json.optJSONArray("customButtons");


            //5.0.0
            entity.target = json.optString("target");
            entity.msgTime = json.optLong("msgTime");
            entity.delay = json.optInt("delay");
            entity.interval = json.optInt("interval");
            return entity;
        } catch (Throwable e) {
            Logger.w(TAG, "parseJSONString e:" + e);
//            e.printStackTrace();
        }
        return null;
    }


    public String toJSONString(){
        try{
            JSONObject json = new JSONObject();
            json.put("msgType", msgType);
            json.put("appId", appId);
            json.put("senderId", senderId);
            json.put("messageId", messageId);
            json.put(KEY_J_DATA, jData);
            json.put("notificationId", notificationId);
            json.put("messageType", messageType);
            json.put("overrideMessageId", overrideMessageId);
            json.put("messageVersion", messageVersion);
            json.put("notificationOnly", notificationOnly);
            json.put("notificationBuilderId", notificationBuilderId);
            json.put("notificationType", notificationType);
            json.put("message", message);
            json.put("originalMessage", originalMessage);
            json.put("contentType", contentType);
            json.put("title", title);
            json.put("extras", extras);
            json.put("type", type);
            json.put("isFullScreen", isFullScreen);
            json.put("notificationRemoveMode", notificationRemoveMode);
            json.put("notificationTitle", notificationTitle);
            json.put("notificationBgColor", notificationBgColor);
            json.put("notificationTargetEvent", notificationTargetEvent);
            json.put("notificationAppName", notificationAppName);
            json.put("notificationContent", notificationContent);
            json.put("notificationStyle", notificationStyle);
            json.put("notificationBigText", notificationBigText);
            json.put("notificationBigPicPath", notificationBigPicPath);
            json.put("notificationInbox", notificationInbox);
            json.put("notificationPriority", notificationPriority);
            json.put("notificationImportance", notificationImportance);
            json.put("notificationCategory", notificationCategory);
            json.put("notificationExtra", notificationExtra);
            json.put("notificationAlertType", notificationAlertType);
            json.put("notificationChannelId", notificationChannelId);
            json.put("displayForeground", displayForeground);
            json.put("source", source);
            json.put("smallIcon", smallIcon);
            json.put("largeIcon", largeIcon);
            json.put("normalSmallIcon", normalSmallIcon);
            json.put("deeplink", deeplink);
            json.put("failedAction", failedAction);
            json.put("failedLink", failedLink);
            json.put("targetPkgName", targetPkgName);
            json.put("deeplinkBuilderId", deeplinkBuilderId);
            json.put("isRichPush", isRichPush);
            json.put("showUrl", showUrl);
            json.put("showTitle", showTitle);
            json.put("_webPagePath", _webPagePath);
            json.put("jumpMode", jumpMode);
            json.put("richType", richType);
            json.put("showMode", showMode);
            json.put("showResourceList", Utils.listToString(showResourceList, ","));
            json.put("fromNum", fromNum);
            json.put("toNum", toNum);
            json.put("platform", platform);
            json.put("badgeAddNum", badgeAddNum);
            json.put("geofenceid", geofenceid);
            json.put("radius", radius);
            json.put("status", status);
            json.put("repeat", repeat);
            json.put("hasShow", hasShow);
            json.put("expiration", expiration);
            json.put("longitude", longitude);
            json.put("latitude", latitude);
            json.put("lastGeoStatus", lastGeoStatus);
            json.put("developerArg0", developerArg0);
            json.put("sound", sound);
            json.put("showBeginTime", showBeginTime);
            json.put("showEndTime", showEndTime);
            json.put("isWmDeepLink",isWmDeepLink);
            json.put("wxAppId",sspWxAppId);
            json.put("miniOriginid",sspWmOriginId);
            json.put("miniType",sspWmType);
            json.put("inAppMsgContent", inAppMsgContent);
            json.put("inAppIntent", inAppIntent);

            json.put("inAppMsgTitle", inAppMsgTitle);
            json.put("inAppMsgContentBody", inAppMsgContentBody);
            json.put("target", target);
            json.put("clickAction", clickAction);
            json.put("extras", extras);
            json.put("inAppMsgType", inAppMsgType);
            json.put("inAppMsgShowType", inAppMsgShowType);//0纯图片；1纯文本；2 图文（左图右文）；3图文（左文右图）
            json.put("inAppMsgShowPos", inAppMsgShowPos); //显示位置，0顶部；1底部
            json.put("inAppMsgShowAniAction", inAppMsgShowAniAction);//消息展示动画类型：0从上往下或从下往上（顶部/底部）；1 从右往左；2 从左往右
            json.put("inSupportNotifyAni", inSupportNotifyAni);//模板是否支持模拟横幅通知的动画，0 不支持； 1支持，since push4.1.0
            json.put("inSupportVibration", inSupportVibration);//是否支持震动(仅针对模拟通知模板生效），0不支持； 1支持，默认为0，since4.1.0
            json.put("inAppIcon", inAppIcon);//应用app icon 图片路径，since4.1.0
            json.put("inAppMsgDismissAniAction", inAppMsgDismissAniAction);//默认为0，消息消失动画类型：0从左往右或从右往左；1：从下往上或从上往下（顶部/底部）
            json.put("inAppMsgShowBackground", inAppMsgShowBackground);//0仅在前台展示；1支持在后台展示
            json.put("inAppMsgAllowIntercept", inAppMsgAllowIntercept);//消息是否允许被拦截，用户自定义拦截处理（提供回调给开发者在指定页面对消息拦截不展示，但有的消息不允许用户拦截）
            json.put("inAppMsgFilterMsg", inAppMsgFilterMsg);//是否需要过滤消息，0不过滤，1过滤。过滤消息是指收到应用内消息，需要判断之前是否收到相同文案（title+content）轻推送通知（注：轻推送通知是否也需要添加相同判断），存在相同文案通知，则将该收到消息进行丢弃
            json.put("inAppMsgPicPath", inAppMsgPicPath);//图片路径
            json.put("inAppMsgCountLmt", inAppMsgCountLmt);//整数型，inappMessage一天最多展示数，值为0或者是没有该值均表示不限制
            json.put("inAppMsgGap", inAppMsgGap); //整数型，inappMessage两条消息之间的展示间隔,被限制的消息直接丢弃,单位秒,限制在一天之内的生效
            json.put("inAppMsgToUser", inAppMsgToUser);//inappMessage消息是否需要回调用户，0不需要（默认值 ）；1需要
            json.put("inAppMsgDelayDisplayTime", inAppMsgDelayDisplayTime);
            json.put("inAppMsgPageDelayDisplayTime", inAppMsgPageDelayDisplayTime);
            json.put("inAppMsgReportPageName", inAppMsgReportPageName);
            json.put("inAppUseSysAlert", inAppUseSysAlert);
            json.put("inAppMsgBackgroundColor",inAppMsgBackgroundColor);//#FFFFFFFF 消息背景颜色，默认白色
            json.put("inAppMsgTitleColor", inAppMsgTitleColor);//标题颜色，默认黑色 #FF000000
            json.put("inAppMsgContentColor", inAppMsgContentColor);//内容颜色，默认黑色 #FF000000
            //字号
            json.put("inAppMsgTitleSize", inAppMsgTitleSize);//标题字体大小，单位pixels
            json.put("inAppMsgContentSize", inAppMsgContentSize);//内容字体大小，单位pixels
            json.put("inAppMsgCircularSize", inAppMsgCircularSize);//圆角大小，默认0无圆角
            //时间
            json.put("inAppMsgShowTime", inAppMsgShowTime);//展示时间，默认5秒，5s后自动消失
            json.put("inAppMsgShowElapseTime", inAppMsgShowElapseTime);//消息展示滑动时间 默认0.5秒
            json.put("inAppMsgDismissElapseTime", inAppMsgDismissElapseTime);//消息消失滑动时间，默认0.5秒

            //二期新增
            json.put("inAppWebPageUrl", inAppWebPageUrl); //h5模板链接（http/https 或 本地链接）
            json.put("inAppProtocolVer", inAppProtocolVer);
            json.put("inAppSSPGap", inAppSSPGap);
            json.put("inAppCheckIntent", inAppCheckIntent);//检测Intent参数类型：0不需要检测；1检测跳转小程序参数；2检测Deeplink参数
            json.put("inAppTplContent", inAppTplContent);
            json.put("inAppTplId", inAppTplId);
            json.put("inAppTplUrl", inAppTplUrl);//后台下发模板地址
            json.put("inAppMarginY", inAppMarginY);//悬浮样式距离上边距或下边距大小
            json.put("inAppTplData", inAppTplData);
            json.put("inAppIntentActions", inAppIntentActions);
            json.put("inAppShowResList", Utils.listToString(inAppShowResList, ","));//模板图片资源
            //jpush 390
            json.put("inAppType", inAppType);
            json.put("expired", expired);
            json.put("notifyInAppCacheNumb", notifyInAppCacheNumb);
            json.put("notifyInAppMsgType", notifyInAppMsgType);
            json.put("inAppPriority", inAppPriority);
            json.put("inAppIsDisplayDirect", inAppIsDisplayDirect);
            json.put("inAppFixed", inAppFixed);
            json.put("inAppBlackConf", inAppBlackConf);
            json.put("inAppAnimatorConf", inAppAnimatorConf);
            //jpush 4.2.0
            json.put("inAppAdPosition", inAppAdPosition);
            json.put("inAppFragment", inAppFragment);
            json.put("inAppAdPosId", inAppAdPosId);
            //jpush 4.2.1
            json.put("inAppCoordinateType", inAppCoordinateType);
            json.put("inAppWinWidth", inAppWinWidth);
            json.put("inAppWinHeight", inAppWinHeight);
            JSONArray array = new JSONArray();
            for (float pos : inAppShowCoordinate){
                array.put(pos);
            }
            json.put("inAppShowCoordinate", array);

            json.put("inAppPosMsgCountLmt", inAppPosMsgCountLmt);
            json.put("inAppPosMsgGap", inAppPosMsgGap);

            json.put("inAppSizeRatio", inAppSizeRatio);
            json.put("sequenceId", sequenceId);

            json.put("unionADExtras", unionADExtras);
            json.put("swipeDismiss", swipeDismiss);
            json.put("adSspSvrVer", adSspSvrVer);
            json.put("inAppMsgStyle", inAppMsgStyle);
            json.put("inAppMsgStyleGap", inAppMsgStyleGap);
            
            // 序列化自定义按钮
            json.put("customButtons", customButtons);

            //5.0.0
            json.put("target", target);
            json.put("msgTime", msgTime);
            json.put("delay", delay);
            json.put("interval", interval);
            json.put("inAppPriority", inAppPriority);
            return json.toString();
        } catch (Throwable e){
            return "";
        }
    }

    private static HashMap<String,String> jDataMap = new HashMap<>();

    /**
     * 保存透传字段与 msgid 对应关系
     */
    public static  String parseJData(String messageId,JSONObject json){
        if(TextUtils.isEmpty(messageId)|| json==null){
            return null;
        }
        // 上报透传给后台字段
        try {
            String tempJData = json.optString(KEY_J_DATA, "");
            Logger.d(TAG,"parse jdata:"+tempJData);
            addJData(messageId,tempJData);
            return  tempJData;
        }catch (Throwable e){

        }
        return null;
    }
    public static void addJData(String messageId,String jData){
        if(jDataMap == null || TextUtils.isEmpty(messageId) || TextUtils.isEmpty(jData)) {
            return;
        }
        jDataMap.put(messageId, jData);
    }

    public static String getJData(String messgeid){
        if(jDataMap!=null){
            String jdata = jDataMap.get(messgeid);
            return jdata;
        }
        return "";
    }

    //todo: 性能问题，不过目前一个uid一天上限40条消息下发，这个map所占空间在接受范围，广告位存储同样情况
    private static Map<String, String> jAdSequenceIds = new HashMap<>();
    public static void setSequenceId(String messageId, String sequenceId){
        if(!TextUtils.isEmpty(messageId) && !TextUtils.isEmpty(sequenceId)) {
            jAdSequenceIds.put(messageId, sequenceId);
        }
    }

    public static String getSequenceId(String messageId){
        if(!TextUtils.isEmpty(messageId)){
            return jAdSequenceIds.get(messageId);
        }

        return "";
    }

    /**
     * 缓存广告位数据
     * @param messageId
     * @param adPosInfo adPosId&adPosition（广告位ID&广告位名称）
     */
    private static HashMap<String,String> jAdPosMap = new HashMap<>();
    public static void addAdPosData(String messageId, String adPosInfo){
        if(jAdPosMap == null || TextUtils.isEmpty(messageId)) {
            return;
        }

        jAdPosMap.put(messageId, adPosInfo);
    }

    public static String getAdPosData(String messgeid){
        if(jAdPosMap!=null){
            return jAdPosMap.get(messgeid);
        }
        return "";
    }

    /**
     * 从推送原始数据中解析出后台透传字段
     * @param msgContent
     * @return
     */
    public static String getJDataFromMsg(String msgContent){
        if(!TextUtils.isEmpty(msgContent)){

            try{
                String backMsgContent = msgContent;
                LineNumberReader reader = new LineNumberReader(new StringReader(backMsgContent));
                String appId = reader.readLine();
                String senderId = reader.readLine();
                if (appId==null) {
                    Logger.e(TAG, "NO appId");
                    return null;
                }
                if (senderId==null) {
                    Logger.e(TAG, "NO senderId");
                    return null;
                }
                int priorSize = appId.length() + senderId.length() + 2;
                if (backMsgContent.length() > priorSize + 1) {
                    backMsgContent = backMsgContent.substring(priorSize);
                } else {
                    Logger.d(TAG, "No msgContent");
                    return null;
                }

                JSONObject json = new JSONObject(backMsgContent);
                // 透传字段
                String jData = json.optString(PushEntity.KEY_J_DATA, "");
                Logger.d(TAG,"get jdata from push msg:"+jData);
                return  jData;
            }catch (Throwable e){
                Logger.d(TAG,"get jdata from push msg error:"+e.getMessage());
//                e.printStackTrace();
            }
        }
        return null;
    }

    private static class ImportanceT {
        private static final int NOT_IMPORTANCE = -1;
        private static final Map<String,String> IMPORTANCE_MAP = new HashMap<>();
        private interface Manufacturer {
            String XIAOMI = "xiaomi";
            String BLACKSHARK = "blackshark";

            String HUAWEI = "huawei";
            String HONOR = "honor";

            String MEIZU = "meizu";

            String OPPO = "oppo";
            String REALME = "realme";
            String ONEPLUS = "oneplus";

            String VIVO = "vivo";

            String GOOGLE = "google";
        }
        static {
//        "n_importance":{//android 系统支持的//jpush 5.0.7
//                    "hw":3,//huawei厂商有限制时匹配n_category值映射，没有限制请不要携带下发
//                    "fc":3,//fcm厂商有限制时匹配n_category值映射，没有限制请不要携带下发
//                    "hn":3,//honor厂商有限制时匹配n_category值映射，没有限制请不要携带下发
//                    "mz":3,//meizu厂商有限制时匹配n_category值映射，没有限制请不要携带下发
//                    "op":3,//oppo厂商有限制时匹配n_category值映射，没有限制请不要携带下发
//                    "vi":3,//vivo厂商有限制时匹配n_category值映射，没有限制请不要携带下发
//                    "xm":3,//xiaomi厂商有限制时匹配n_category值映射，没有限制请不要携带下发
//        }
            IMPORTANCE_MAP.put(Manufacturer.GOOGLE,"fc");
            IMPORTANCE_MAP.put(Manufacturer.HUAWEI,"hw");
            IMPORTANCE_MAP.put(Manufacturer.HONOR,"hn");
            IMPORTANCE_MAP.put(Manufacturer.MEIZU,"mz");
            IMPORTANCE_MAP.put(Manufacturer.VIVO,"vi");

            IMPORTANCE_MAP.put(Manufacturer.OPPO,"op");
            IMPORTANCE_MAP.put(Manufacturer.REALME,"op");
            IMPORTANCE_MAP.put(Manufacturer.ONEPLUS,"op");

            IMPORTANCE_MAP.put(Manufacturer.XIAOMI,"xm");
            IMPORTANCE_MAP.put(Manufacturer.BLACKSHARK,"xm");
        }

        public static int getPriority(JSONObject jsonObject) {
            int priority = jsonObject.optInt(KEY_NOTI_PRIORITY, 0);
            int notificationImportance = getNotificationImportance(jsonObject);
            if (NOT_IMPORTANCE == notificationImportance) {
                return priority;
            } else {
                int priorityImpor = ChannelHelper.getPriority(notificationImportance);
                if (priority > priorityImpor) {
                    return priorityImpor;
                } else {
                    return priority;
                }
            }
        }

        private static int getNotificationImportance(JSONObject jsonObject) {
            JSONObject optJSONObject = jsonObject.optJSONObject(KEY_NOTI_IMPORTANCE);
            if (null != optJSONObject) {
                String manufacturer = Build.MANUFACTURER;
                if (null == manufacturer) {
                    return NOT_IMPORTANCE;
                }
                manufacturer = manufacturer.toLowerCase();
                String key = IMPORTANCE_MAP.get(manufacturer);
                if (null != key) {
                    int im_v = optJSONObject.optInt(key, NOT_IMPORTANCE);
                    Logger.d(TAG, "im_v:" + im_v);
                    return im_v;
                }
            }
            return NOT_IMPORTANCE;
        }

    }

}
