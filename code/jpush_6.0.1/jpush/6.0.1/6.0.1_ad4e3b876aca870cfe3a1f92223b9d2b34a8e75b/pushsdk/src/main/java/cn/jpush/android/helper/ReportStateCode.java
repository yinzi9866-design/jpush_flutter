package cn.jpush.android.helper;

import android.util.SparseArray;

import java.util.HashMap;

import cn.jpush.android.briage.JPushActionConstants;


/**
 * Created by cloud on 16/10/20.
 */

public class ReportStateCode {

    //ssp 设置小图标失败 --v3.3.4新增
    public static final long RESULT_TYPE_SSP_SET_SMALL_ICON_FAILED = 972;
    //ssp 设置大图标失败 --v3.3.4新增
    public static final long RESULT_TYPE_SSP_SET_LARGE_ICON_FAILED = 973;

    // deeplink跳转成功 --v3.3.0新增
    public static final long RESULT_TYPE_DEEPLINK_JUMPED = 976;
    // deeplink跳转失败--v3.3.0新增
    public static final long RESULT_TYPE_DEEPLINK_JUMP_FAILED = 977;


    //SSP 轻推送Code----start
    // fail deeplink跳转成功--v3.3.0新增
    public static final long RESULT_TYPE_FAIL_DEEPLINK_JUMPED = 978;
    //fail deeplink跳转失败--v3.3.0新增
    public static final long RESULT_TYPE_FAIL_DEEPLINK_JUMP_FAILED = 979;
    //点击通知后发现目标应用已卸载
    public static final long RESULT_TYPE_TARGET_APP_UNINSTALLED = 988;
    //SSP 轻推送Code----end


    //开发者设置了pushtime，通知在pushtime以外收到了
    public static final long RESULT_TYPE_PUSH_TIME_ERROR = 986;
    //目标应用未安装，找不到小图标
    public static final long RESULT_TYPE_APP_UNINSTALL_NOT_FOUND_SAMALLICON = 993;

    public static final long RESULT_TYPE_JSON_LOAD_SUC = 995;
    public static final long RESULT_TYPE_JSON_LOAD_FAIL = 996;
    public static final long RESULT_TYPE_CLICK = 1000;
    public static final long RESULT_TYPE_BTN_CANCEL = 1006;
    // failed to load webview page
    public static final long RESULT_TYPE_RESOURCE_REQUIRED_PRELOAD_FAILED = 1014;

    // failed to load image
    public static final long RESULT_TYPE_IMAGE_LOAD_FAIL = 1020;
    public static final long RESULT_TYPE_HTML_LOAD_FAIL = 1021;

    public static final long RESULT_TYPE_CLICK_CONTENT = 1016;
    public static final long RESULT_TYPE_NOTIFACTION_SHOW = 1018;//消息展示（通知展示、自定义消息送达）
    public static final long RESULT_TYPE_NOTIFACTION_OPENED = 1028;//自定义消息点击
    //通知开关关闭--3.5.0新增
    public static final long RESULT_TYPE_NOTI_OFF = 1036;
    // 通知的channel 关闭，3.6.9新增
    public static final long RESULT_TYPE_NOTI_CHANNEL_OFF = 1037;
    //通知已被取消--3.5.0新增
    public static final long RESULT_TYPE_MSG_ALREADY_CANCEL = 1032;
    //overide消息已被取消--3.5.0新增
    public static final long RESULT_TYPE_OVERIDE_MSG_ALREADY_CANCEL = 1033;

    //定时通知已过期--3.5.0新增
    public static final long RESULT_TYPE_MSG_ALREADY_END = 1034;
    //定时将通知展示--3.5.0新增
    public static final long RESULT_TYPE_MSG_DELAY_SHOW = 1035;
    // displayforeground为0，且当前为前台
    public static final long RESULT_TYPE_DISPLAY_BY_FOREGROUND = 1060;

    // 用户isNeedShowNotification返回值为false
    public static final long RESULT_TYPE_NEED_NOT_SHOW_NOTIFY = 1061;
    //通知撤销 --v3.6.4新增
    public static final long RESULT_TYPE_NOTIFACTION_CLEAR = 1068;
    //厂商通知撤销 --v3.6.4新增
    public static final long RESULT_TYPE_THIRD_NOTIFACTION_CLEAR = 1069;
    // ssp通知打开微信小程序,启动程序失败
    public static final long RESULT_TYPE_SSP_OPEN_MINI_FAILED = 1075;
    // 展示通知失败，未知异常
    public static final long RESULT_TYPE_SHOW_NOTIFICATION_UNKNOWN_ERROR = 1080;
    public static final long RESULT_TPPE_INVALID_PARAM = 1100;
    public static final long RESULT_TYPE_CUSTOM_MESSAGE_SHOW = 1106;//自定义消息展示，区分通知展示1018（jpush387）
    //460 版本新增加非法跳转code
    public static final long RESULT_TYPE_CLICK_ILLEGAL_JUMP = 1107;
    //460 版本新增通知到达Code
    public static final long RESULT_TYPE_NOTIFACTION_RECEIVER = 1108;
    //483 版本新增tcp 断开code
    public static final long RESULT_TYPE_TCP_DISCONNECT = 1109;
    //todo: Push普通通知后续新增code，可以直接从1106开始向后累加使用，ssp将使用新的code区间段上报，区分两者之间后续的事件上报。since453


    public static final long RESULT_TYPE_DISMISS = 1800;//通知消息被清除

    // MessageHelper.java 相关错误码
    public static final long RESULT_TYPE_PUSH_ERROR_APP_ID_NULL = 1700; // appId为null//解析 包名为null
    public static final long RESULT_TYPE_PUSH_ERROR_SENDER_ID_NULL = 1701; // senderId为null//解析 appKey为null
    public static final long RESULT_TYPE_PUSH_ERROR_MSG_CONTENT_EMPTY = 1702; // msgContent为空 //解析 内容为null
    public static final long RESULT_TYPE_PUSH_ERROR_SENDER_ID_MISMATCH = 1703; // senderId不匹配 //下发appKey和本地appKey不相同
    public static final long RESULT_TYPE_PUSH_ERROR_PARSE_MESSAGE_CONTENT_EXCEPTION = 1704; // 解析消息内容异常
    public static final long RESULT_TYPE_PUSH_ERROR_APP_ID_MISMATCH = 1706; // appId不匹配 // 下发包名和本地包名不相同
    public static final long RESULT_TYPE_PUSH_ERROR_PUSH_ENTITY_NULL = 1707; // pushEntity为null // pushEntity解析失败
    public static final long RESULT_TYPE_PUSH_ERROR_SSP_NOTIFICATION = 1708; // SSP通知 // 是轻推送，不再处理
    public static final long RESULT_TYPE_PUSH_ERROR_DUPLICATED_MSG = 1709; // 重复消息
    public static final long RESULT_TYPE_PUSH_ERROR_MSG_ALREADY_CANCELED = 1710; // 消息已取消
    public static final long RESULT_TYPE_PUSH_ERROR_SERVICE_STOPPED = 1711; // 服务已停止
    public static final long RESULT_TYPE_PUSH_ERROR_NOTIFY_IN_APP_MESSAGE = 1712; // 通知转inapp消息处理

    // NotificationHelper.java 相关错误码
    public static final long RESULT_TYPE_PUSH_ERROR_SHOW_MODE_INVALID = 1713; // showMode非0

    public static final long RESULT_TYPE_PUSH_ERROR_BEGIN_TIME_EQUALS_END_TIME = 1714; // 开始时间等于结束时间 -
    public static final long RESULT_TYPE_PUSH_ERROR_END_TIME_EARLIER_THAN_BEGIN_TIME = 1715; // 结束时间早于开始时间 -

    public static final long RESULT_TYPE_PUSH_ERROR_NOTIFICATION_CONTENT_EMPTY = 1716; // notificationContent为空 -
    public static final long RESULT_TYPE_PUSH_ERROR_NOTIFY_ACTION_EXCEPTION = 1717; // NotifyAction异常 -



    /******************************************* 轻推送专用 Start ************************************/
    /**
     * 说明： 以下code为轻推送消息上报专用，普通通知上报目前仅使用上述code，后面联盟轻推送新增code上报，使用
     * 另外一个code段上报，避免与push普通通知code重复
     */
    // 黑名单机型设备 --v3.3.0新增
    public static final int RESULT_TYPE_SSP_BLACK_DEVICE = 974;
    // source不为空但是值非 ssp --v3.3.0新增
    public static final int RESULT_TYPE_SOURCE_ERROR = 975;
    // ssp拉活广告通知展示(目标应用不存在时)--v3.3.0新增
    public static final int RESULT_TYPE_SSP_DEEPLINK_SHOW = 980;
    // ssp拉活广告通知不展示(目标应用不存在时)--v3.3.0新增
    public static final int RESULT_TYPE_SSP_DEEPLINK_NOT_SHOW = 981;
    //ssp拉活广告通知次数限制不展示--v3.5.3新增
    public static final int RESULT_TYPE_SSP_COUNT_LIMIT_NOT_SHOW = 1052;
    //ssp拉活广告通知间隔限制不展示--v3.5.3新增
    public static final int RESULT_TYPE_SSP_INTERVAL_LIMIT__NOT_SHOW = 1053;
    //ssp谷歌版本不展示--v4.4.0新增
    public static final int RESULT_TYPE_SSP_GOOGLE__NOT_SHOW = 1054;
    // 自定义布局文件异常
    public static final int RESULT_TYPE_DIY_LAYOUT_NOT_FOUND = 983;

    // 暗黑模式不兼容（缺少暗黑模式的通知资源文件）导致未展示  since 3.6.3
    public static final int RESULT_TYPE_UNSUPPORT_NIGTH_MODE = 984;
    //source不为空，targetpkgname为空。且deeplink不为http开头
    public static final int RESULT_TYPE_TARGET_PKGNAME_EMPTY = 985;

    public static final int RESULT_TYPE_A_FOUND_NOT_RECEIVED = 997;
    public static final int RESULT_TYPE_A_FOUND_RECEIVED = 998;

    public static final int RESULT_TYPE_DOWN_SUCCEED = 1001;
    public static final int REPORT_RECEIVED_SUCCEED = 1002;
    public static final int RESULT_TYPE_AUTO_DOWN_SUCCEED = 1003;
    public static final int RESULT_TYPE_VIDEO_DOWN_SUCEED = 1004;
    public static final int RESULT_TYPE_VIDEO_CLICK = 1005;

    public static final int RESULT_TYPE_BTN_OK = 1007;
    public static final int RESULT_TYPE_VIDEO_CLICK_CLOSE = 1008;

    public static final int RESULT_TYPE_DOWN_FAIL = 1011;
    public static final int RESULT_TYPE_DOWN_AGAIN = 1012;

    // --------------------- 0.0.8 new added
    public static final int RESULT_TYPE_DOWN_EXIST = 1013;

    public static final int RESULT_TYPE_A_LOAD_FAIL = 1022;

    public static final int RESULT_TYPE_NOTIFICATION_INSTALL_CLICKED = 1015;

    public static final int RESULT_TYPE_CLICK_CALL = 1017;

    public static final int RESULT_TYPE_CLCIK_APPLIST = 1019;

    public static final int RESULT_TYPE_DISCARD_TIME_CLOSED = 1030;

    public static final int RESULT_TYPE_STOP_PUSH = 1031;

    public static final int RESULT_TYPE_RESUME_PUSH = 1032;

    // ssp通知的buildid不是1001 --v3.5.2新增
    public static final int RESULT_TYPE_SSP_BUILDID_ERROR = 1050;
    // ssp通知的但是没有content(alert)参数 --v3.5.2新增
    public static final int RESULT_TYPE_SSP_NO_ALERT = 1051;

    // ssp通知打开微信小程序，验证wx失败（非官方或者未安装wx）
    public static final int RESULT_TYPE_SSP_BAD_WX = 1070;
    // ssp通知打开微信小程序，下发的APP签名与本应用不符
    public static final int RESULT_TYPE_SSP_SIGN_NOT_MATCH = 1071;
    // ssp通知打开微信小程序，下发的 wx 的 appid 与本应用检测到的不符
    public static final int RESULT_TYPE_SSP_APPID_NOT_MATCH = 1072;
    // ssp通知打开微信小程序，wx版本过低，不支持小程序
    public static final int RESULT_TYPE_SSP_WX_NOT_SUPPORT = 1073;
    // ssp通知打开微信小程序，下发的 拉起wx小程序 的 参数有误
    public static final int RESULT_TYPE_SSP_PARAM_ERROR = 1074;

    public static final int RESULT_TYPE_SSP_NOTIFICATION_NO_LIKE_01 = 1090;
    public static final int RESULT_TYPE_SSP_NOTIFICATION_NO_LIKE_02 = 1091;
    public static final int RESULT_TYPE_SSP_NOTIFICATION_NO_LIKE_03 = 1092;
    public static final int RESULT_TYPE_SSP_NOTIFICATION_NO_LIKE_04 = 1093;
    public static final int RESULT_TYPE_SSP_NOTIFICATION_SHOW_NO_LIKE = 1094;

    public static final int RESULT_TYPE_DIY_LAYOUT_NOT_SUPPORT = 1096;
    //banner in-app消息最近已经展示，则ssp通知则不进行展示 了--3.6.8新增
    public static final int RESULT_TYPE_SAME_IN_APP_MSG_DISPLAY_RECENTLY = 1097;
    //最近有不同内容in-app展示过，spp延时三分钟再展示--3.6.8新增
    public static final int RESULT_TYPE_MSG_DELAY_SHOW_FOR_IN_APP_MSG_DISPLAY = 1098;

    // since 370  其他布局文件异常，无法展示通知
    public static final long RESULT_TYPE_DIY_MIDDLE_LAYOUT_NOT_SUPPORT = 1100;
    public static final long RESULT_TYPE_DIY_LARGE_LAYOUT_NOT_SUPPORT = 1101;
    public static final long RESULT_TYPE_DEVICE_IS_NOT_SUPPORT_LARGE = 1102;
    public static final long RESULT_TYPE_NOT_SHOW_SSP_NOTIFICATION_BY_USER = 1105;

    /********************************* 通知 in app消息  start *******************************/
    //通知 in app相关 jpush390
    public static final long RESULT_TYPE_NOTIFY_IN_APP_SHOW = 1600;
    public static final long RESULT_TYPE_NOTIFY_IN_APP_CLICK = 1601;
    public static final long RESULT_TYPE_NOTIFY_IN_APP_CANCEL = 1602;
    public static final long RESULT_TYPE_NOTIFY_IN_APP_EXPIRED = 1603;
    public static final long RESULT_TYPE_NOTIFY_IN_APP_SHOW_FAILED = 1604;//展示失败
    public static final long RESULT_TYPE_NOTIFY_IN_APP_JUMP_SUCCESS = 1605;//deeplink跳转成功
    public static final long RESULT_TYPE_NOTIFY_IN_APP_JUMP_FAILED = 1606;//跳转失败

    /********************************* 通知 in app消息  start *******************************/

    //智能运营 4.0.0
    public static final long NOTIFICATION_MESSAGE_CLICK = 2025;
    public static final long NOTIFICATION_MESSAGE_REMOVE = 2026;
    public static final long NOTIFICATION_MESSAGE_PERMISSIONS_ON = 2027;
    public static final long NOTIFICATION_MESSAGE_PERMISSIONS_OFF = 2028;
    public static final long APP_BROWSING_PAGE = 2029;
    //智能运营 4.0.0


    private static final HashMap<Long,String> reportCodeMap = new HashMap<>();

    static {
        reportCodeMap.put(RESULT_TYPE_DISPLAY_BY_FOREGROUND, "need not show notification by foreground");
        reportCodeMap.put(RESULT_TYPE_NEED_NOT_SHOW_NOTIFY, "need not show notification by isNeedShowNotification return false");

        reportCodeMap.put(RESULT_TYPE_MSG_ALREADY_CANCEL, "MSG already cancle");

        reportCodeMap.put(RESULT_TYPE_OVERIDE_MSG_ALREADY_CANCEL, "overide msg already cancle");
        reportCodeMap.put(RESULT_TYPE_MSG_ALREADY_END, "MSG already end");
        reportCodeMap.put(RESULT_TYPE_MSG_DELAY_SHOW, "msg delay show");

        reportCodeMap.put(RESULT_TYPE_NOTI_OFF, "notification disabled");
        reportCodeMap.put(RESULT_TYPE_NOTI_CHANNEL_OFF, "notification channel disabled");

        reportCodeMap.put(RESULT_TYPE_SSP_SET_SMALL_ICON_FAILED, "Deep link set small icon failed");
        reportCodeMap.put(RESULT_TYPE_SSP_SET_LARGE_ICON_FAILED, "Deep link set large icon failed");

        reportCodeMap.put(RESULT_TYPE_DEEPLINK_JUMPED, "Deep link jump success");
        reportCodeMap.put(RESULT_TYPE_DEEPLINK_JUMP_FAILED, "Deep link jump failed");
        reportCodeMap.put(RESULT_TYPE_FAIL_DEEPLINK_JUMPED, "Fail Deep link jump success");
        reportCodeMap.put(RESULT_TYPE_FAIL_DEEPLINK_JUMP_FAILED, "Fail Deep link jump failed");
        reportCodeMap.put(RESULT_TYPE_APP_UNINSTALL_NOT_FOUND_SAMALLICON, "target app uninstall,not found target app small icon");
        reportCodeMap.put(RESULT_TYPE_PUSH_TIME_ERROR, "Message is not in push time");
        reportCodeMap.put(RESULT_TYPE_TARGET_APP_UNINSTALLED, "Deep link target app uninstalled");

        reportCodeMap.put(RESULT_TYPE_JSON_LOAD_SUC, "Message JSON parsing succeed");
        reportCodeMap.put(RESULT_TYPE_JSON_LOAD_FAIL, "Message JSON parsing failed");

        reportCodeMap.put(RESULT_TYPE_CLICK, "User clicked and opened the Message");
        reportCodeMap.put(RESULT_TYPE_NOTIFACTION_OPENED, "User clicked and opened the Message from JPushInterface.reportNotificationOpened");
        reportCodeMap.put(RESULT_TYPE_NOTIFACTION_CLEAR, "User clear the JPush Notification from JPushReportHelper.reportMsgResult");
        reportCodeMap.put(RESULT_TYPE_THIRD_NOTIFACTION_CLEAR, "User clear the OS Push Notification from JPushReportHelper.reportThirdSDKMsgActionResult");

        reportCodeMap.put(RESULT_TYPE_BTN_CANCEL, "User clicked 'Cancel'");
        reportCodeMap.put(RESULT_TPPE_INVALID_PARAM, "Invalid param or unexpected result.");

        reportCodeMap.put(RESULT_TYPE_RESOURCE_REQUIRED_PRELOAD_FAILED, "Failed to preload required resource");
        reportCodeMap.put(RESULT_TYPE_CLICK_CONTENT, "User clicked the webview's url");
        reportCodeMap.put(RESULT_TYPE_NOTIFACTION_SHOW, "The Message show in the status bar");
        reportCodeMap.put(RESULT_TYPE_IMAGE_LOAD_FAIL, "Down image failed");
        reportCodeMap.put(RESULT_TYPE_HTML_LOAD_FAIL, "Down html failed");
        reportCodeMap.put(RESULT_TYPE_SSP_OPEN_MINI_FAILED, "Open WX miniprogram failed");

        reportCodeMap.put(RESULT_TYPE_SHOW_NOTIFICATION_UNKNOWN_ERROR, "show notification make unknown error");
        reportCodeMap.put(RESULT_TYPE_CUSTOM_MESSAGE_SHOW, "the custom message show");

//        reportCodeMap.put(RESULT_TYPE_NOTIFY_IN_APP_SHOW, "notify in app message show");
//        reportCodeMap.put(RESULT_TYPE_NOTIFY_IN_APP_CLICK, "notify in app message click");
//        reportCodeMap.put(RESULT_TYPE_NOTIFY_IN_APP_CANCEL, "notify in app message cancel");
//        reportCodeMap.put(RESULT_TYPE_NOTIFY_IN_APP_EXPIRED, "notify in app message is expired");
//        reportCodeMap.put(RESULT_TYPE_NOTIFY_IN_APP_SHOW_FAILED, "notify in app message display failed");
//        reportCodeMap.put(RESULT_TYPE_NOTIFY_IN_APP_JUMP_SUCCESS, "notify in app message deeplink jump succeed");
//        reportCodeMap.put(RESULT_TYPE_NOTIFY_IN_APP_JUMP_FAILED, "notify in app message deeplink jump failed");
    }

    public static String getReportDesc(long code) {
        if (reportCodeMap.get(code) == null) {
            Logger.d("StatusCode", "Unknown report code - " + code);
            return "";
        }
        return reportCodeMap.get(code);
    }

    //通道基础code
    public static final long BASE_JG = 10000000;
    public static final long BASE_XIAOMI = 11000000;
    public static final long BASE_HUAWEI = 12000000;
    public static final long BASE_MEIZU = 13000000;
    public static final long BASE_OPPO = 14000000;
    public static final long BASE_VIVO = 15000000;
    public static final long BASE_ASUS = 16000000;
    public static final long BASE_HONOR = 17000000;
    public static final long BASE_FCM = 18000000;

    //消息类型code
    public static final long BUSINESS_NOTIFICATION = 100000;
    public static final long BUSINESS_NOTIFICATION_TO_INAPP = 110000;
    public static final long BUSINESS_CUSTOM_MESSAGE = 120000;
    public static final long BUSINESS_INAPP = 130000;

    //具体业务code
    //----------------公共code---------
    public static final long REPORT_CODE_ARRIVE = 1000;//送达
    public static final long REPORT_CODE_DISPLAY_SUCCESS = 3000;//展示成功
    public static final long REPORT_CODE_CLICK = 4000;//点击

    //----------------解析阶段code---------
    public static final long REPORT_CODE_CANCEL = 2000;//取消
    public static final long REPORT_CODE_OVERRIDE_NOTIFICATION_CANCELED = 2001;    //    overide消息已经被取消
    public static final long REPORT_CODE_EXPIRED = 2002;//过期
    public static final long REPORT_CODE_RECEIVE_NOTIFICATION_OUTSIDE_ALLOTTED_TIME = 2003;    //用户设置pushTime，但通知在pushTime时间外收到了消息
    public static final long REPORT_CODE_PARSING_JSON_FAILED = 2004; //解析json失败
    public static final long REPORT_CODE_PARSING_JSON_SUCCESS = 2005;    //解析json成功
    public static final long REPORT_CODE_SCHEDULED_NOTIFICATION_DISPLAY = 2006;    //定时消息展示
    public static final long REPORT_CODE_MESSAGE_COUNT_OVER_MAX_VALUE = 2007;//本地缓存消息超多最大值

    //---------------构建展示阶段code---------
    public static final long REPORT_CODE_NOTIFICATION_DISPLAY_BY_FOREGROUND = 3001;    // displayforeground为0且当前应用处于前台
    public static final long REPORT_CODE_USER_SET_NOT_SHOW_NOTIFICATION_ = 3002;    //    用户通过isNeedShowNotification 设置通知不展示
    public static final long REPORT_CODE_APP_UNINSTALL_NOT_FOUND_SMALL_ICON = 3003;    //极光通道通知，在构建通知小图标时，判断目标应用未安装，找不到小图标
    public static final long REPORT_CODE_SET_SMALL_ICON_FAILED = 3004;    //构建通知时，设置小图标失败
    public static final long REPORT_CODE_DOWNLOAD_HTML_FAILED = 3005;    //极光通道富媒体html资源下载失败
    public static final long REPORT_CODE_SET_BIG_ICON_FAILED = 3006;    //构建通知时，设置大图标失败
    public static final long REPORT_CODE_CACHE_HTML_FAILED = 3007;    //极光通道富媒体消息缓存失败
    public static final long REPORT_CODE_RICH_IMAGE_DISPLAY_FAILED = 3008;    //极光通道富媒体图片展示失败
    public static final long REPORT_CODE_NOTIFICATION_SWITCH_CLOSED = 3009;    //通知开关关闭
    public static final long REPORT_CODE_NOTIFICATION_CHANNEL_CLOSED = 3010;    //通知channel关闭
    public static final long REPORT_CODE_UNKNOWN_EXCEPTION = 3011;    //构建通知发生未知异常
    public static final long REPORT_CODE_DISPLAY_FAILED = 3012;    //展示失败
    public static final long REPORT_CODE__LAYOUT_XML_NOT_EXIST = 3013;    //布局文件不存在
    public static final long REPORT_CODE_VIEW_ID_NOT_FOUND = 3014;    //控件id找不到

    //---------------展示之后阶段code---------
    public static final long REPORT_CODE_JUMP_FAILED = 4001;//跳转失败
    public static final long REPORT_CODE_JUMP_SUCCESS = 4002;//跳转成功
    public static final long REPORT_CODE_URL_JUMP_FAILED = 4003;//URL跳转失败
    public static final long REPORT_CODE_URL_JUMP_SUCCESS = 4004;//URL跳转成功
    public static final long REPORT_CODE_CANCEL_MESSAGE_BY_CMD = 4005;//后台下发59 命令 取消消息
    public static final long REPORT_CODE_WEB_PARAMS_UNAVAILABLE = 4006;//web页面上不可用的参数
    public static final long REPORT_CODE_URL_PARAMS_ILLEGAL = 4007;//厂商通道通知，点击通知时：url地址非法(RSA校验不通过)
    public static final long REPORT_CODE_TCP_DISCONNECT = 4008;//极光通道：厂商token 上报流程中判断tcp 断开上报code
    public static final long REPORT_CODE_CLICK_RETURN_BACK_BTN = 4009;//极光、厂商：通道富媒体消息，点击了回退按钮
    public static final long REPORT_CODE_WEB_CONTENT_CLICK = 4010;//Web页面内容点击上报
    public static final long REPORT_CODE_CLICK_CLOSE_BTN = 4011;//点击关闭按钮
    public static final long REPORT_CODE_CLICK_COUNT_DOWN_BTN = 4012;//点击跳过按钮
    public static final long REPORT_CODE_CLICK_MAIN_BTN = 4013;//点击主要按钮
    public static final long REPORT_CODE_CLICK_SECOND_BTN = 4014;//点击次要按钮

    //上报code=基础code+业务类型code+具体业务code
    public static long getJGReportCode(int businessType, long code) {
        return getReportCode((byte) 0, businessType, code);
    }

    public static long getReportCode(byte romType, int businessType, long code) {
        return getBaseCode(romType) + getBusinessCode(businessType) + code;
    }

    private static long getBusinessCode(int businessType) {
        switch (businessType) {
            case JPushActionConstants.BUSINESS.NOTIFICATION:
                return BUSINESS_NOTIFICATION;
            case JPushActionConstants.BUSINESS.NOTIFICATION_TO_INAPP:
                return BUSINESS_NOTIFICATION_TO_INAPP;
            case JPushActionConstants.BUSINESS.CUSTOM_MESSAGE:
                return BUSINESS_CUSTOM_MESSAGE;
            case JPushActionConstants.BUSINESS.INAPP:
                return BUSINESS_INAPP;
        }
        return -1;
    }

    private static long getBaseCode(byte romType) {
        long base;
        switch (romType) {
            case 1:
                base = BASE_XIAOMI;
                break;
            case 2:
                base = BASE_HUAWEI;
                break;
            case 3:
                base = BASE_MEIZU;
                break;
            case 4:
                base = BASE_OPPO;
                break;
            case 5:
                base = BASE_VIVO;
                break;
            case 6:
                base = BASE_ASUS;
                break;
            case 7:
                base = BASE_HONOR;
                break;
            case 8:
                base = BASE_FCM;
                break;
            case 0:
            default:
                base = BASE_JG;
        }
        return base;
    }

}
