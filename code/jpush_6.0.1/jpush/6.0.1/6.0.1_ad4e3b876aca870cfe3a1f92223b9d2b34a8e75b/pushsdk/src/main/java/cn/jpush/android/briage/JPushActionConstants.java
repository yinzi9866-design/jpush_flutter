package cn.jpush.android.briage;

public interface JPushActionConstants {
    interface UPS_ACTION{
        String ACTION_REGISTER = "ups.register";
        String ACTION_UN_REGISTER = "ups.unregister";
        String ACTION_TURN_ON = "ups.turnOn";
        String ACTION_TURN_OFF = "ups.turnOff";
    }

    interface ACTION{
        //normal
        String ACTION_INIT = "init";
        //目前的stop状态
        String ACTION_CHECK_STATE = "check_stop";
        //异步获取rid
        String ACTION_GET_REGISTION_ID = "get_rid";
        //获取连接状态
        String ACTION_GET_CONNECTED = "get_connection";

        String ACTION_GET_PUSH_STATUS = "get_push_status";
        String ACTION_STOP = "stop";
        String ACTION_RESUME = "resume";
        String ACTION_SET_PUST_TIME = "pushtime";
        String ACTION_DISABLE_PUSH= "disable_push";
        String ACTION_CHANGE_FORGROUND = "change_foreground";

        //厂商开关
        String ACTION_THIRD_ENABLE = "third_enable";
        String ACTION_THIRD_UNBIND = "third_unbind";
        //notification
        String ACTION_SET_SILENCE_TIME = "silenceTime";
        String ACTION_SET_MAX_NUM = "max_num";
        String ACTION_CLEAR_ALL_NOTIFY = "clear_all_notify";
        String ACTION_UPDATE_GEOFENCE_MAXNUM = "geo_fence_max_num";
        String ACTION_DELETE_GEOFENCE = "delete_geo_fence";
        String ACTION_SET_BADGE = "set_badge";
        String ACTION_ENABLE_LBS = "enable_lbs";
        String ACTION_ENABLE_NOTIFICATION_CALL_BACK = "enable_notification_callback";
        String ACTION_ENABLE_SMART_PUSH = "enable_smart_push";
        String ACTION_ENABLE_LINK_PUSH = "enable_link_push";
        String ACTION_ENABLE_GEO_PUSH = "enable_geo_push";
        String ACTION_ENABLE_DATA_INSIGHTS = "enable_data_insights";
        String ACTION_GEOFENCE_INTERVAL = "geo_interval";
        String ACTION_SET_MOBILE = "set_mobile";

        String ACTION_MSG = "msg";
        String ACTION_TIMEOUT = "msg_time_out";

        String ACTION_ON_EVENT = "jcore_on_event";
        String ACTION_HANDLE_MESSAGE = "handle_msg";
         String SEND_PLATFORM ="synce_platform";
        //tagalias
        String ACTION_TAGALIAS = "tagalis";

        //local notification
        String ACTION_ADD_LOCAL_NOTIFICATION = "add_local_notify";
        String ACTION_RM_LOCAL_NOTIFICATION = "rm_local_notify";
        String ACTION_CLEAR_LOCAL_NOTIFICATION = "clear_local_notify";
        String ACTION_SHOW_LOCAL_NOTIFICATION = "show_local_notify";

        //old custom notification builder
        String ACTION_SET_CUSTOM_NOTIFICATION = "set_custom_notify";

        //third push
        String ACTION_THIRD_PUSH_UPLOAD_REGID = "third_push_upload_regid";
        String ACTION_SEND_EXCEPTION_STATS = "send_exception_stats";

        //页面跳转
        String ACTION_START_PUSH_ACTIVITY = "start_push_activity";
        String ACTION_PUSH_SHOW_TITLE_BAR = "push_show_titlebar";

        //通知延时展示/取消
        String ACTION_DELAY_NOTIFY = "delay_notify";

        //主动拉取in-app广告
        String ACTION_IN_APP_REQ = "in_app_req";
        //in app 展示状态变化
        String ACTION_IN_APP_DISPLAY_STATE = "in_app_display_state";
        //in app消息展示处理
        String ACTION_IN_APP_MSG_HANDLE= "in_app_msg_handle";
        String ACTION_IN_APP_NOTIFY_MSG = "in_app_notify_msg";//通知转in app，处理通知消息
        //push直接start pushservice 在service执行任务
        String ACTION_ON_SERVICE = "a3";
        String ACTION_DOWNLOAD_TASK = "download_task";
        String ACTION_APK_DOWNLOAD = "apk_download";

        //in app 心跳
        String ACTION_CHANGE_INSTALL_STATUS = "install_status";
        String ACTION_CHANGE_FORGROUND_DY = "change_foreground_dy";
        String ACTION_TCP_RTC = "tcp_rtc";
        String ACTION_TCP_SEND_RTC = "tcp_send_rtc";
        String ACTION_SPECIAL_RTC = "special_rtc";

        //保存banner展示信息，内容与时间
        String ACTION_SAVE_CONFIG = "save_config";

        //ssp 负反馈功能
        String ACTION_SSP_NEG_FB = "ssp_neg_fb";

        //检测SSP 或 in app集成情况（增值服务功能集成情况，VAS）
        String ACTION_CHECK_VAS_INTEGRATION = "check_vas_integrate";
        //关闭正在展示的in app消息
        String ACTION_STOP_DISPLAY_IN_APP = "stop_display_in_app";
        //用户设置当前进入的页面
        String ACTION_SYNC_FRAGMENT_LIEF = "sync_fragment_life";

        String ACTION_HANDLE_LIFE_RESUME = "handle_life_resume";
        String ACTION_SET_TEST_HOST = "si";
        //启用/禁用 inapp心跳
        String ACTION_SET_HB_PERIOD_ENABLE ="set_hb_period_enable";
        //事件触发inapp拉取
        String ACTION_TRIGGER_INAPP_BY_EVENT = "trigger_in_app_event";

         String ACTION_GO_TO_APP_NOTIFICATION_SETTINGS = "go_settings";
         String ACTION_IS_NOTIFICATION_ENABLE = "is_enable";
         String ACTION_ON_NOTIFICATION_SETTINGS_CHECK = "on_check";
         String ACTION_CLEAR_NOTIFICATION_BY_ID = "clear_by_id";
        // 设置厂商token
        String ACTION_SET_TTHIRD_TTOKEN ="set_tthird_ttoken";

        String ACTION_DY_REGISTER = "dy_register";
        String ACTION_ADD_CALLBACK = "add_callback";
        interface KEY{
            String CUSTOM_NOTIFY_BUILDER_ID = "buidler_id";
            String CUSTOM_NOTIFY_BUILDER_STRING = "buidler_string";
            String RID = "rid";
            String TYPE = "type";
            String CMD = "cmd";
            String CODE = "code";
            String MSG = "msg";
            String ACTION = "action";
            String PUSH_TIME = "time";
            String INTERVAL = "interval";
            String SEQ = "sequence";
            String AD_POSITION = "AdPositionKey";
            String NUM = "num";
            String ID = "id";
            String ENABLE = "enable";
            String MOBILE = "mobile";
            String START_HOUR = "startHour";
            String START_MINS = "startMins";
            String END_HOUR = "endHour";
            String END_MINS = "endtMins";
            String LOCAL_NOTIFY_BEAN = "local_notify";
            String LOCAL_NOTIFY_MESSAGE = "local_notify_msg";
            String LOCAL_NOTIFY_ID = "local_notify_ID";
            String PARAM_BODY = "body";
            String KEY_FOREGROUND_STAT = "foreground";
            String URL = "url";

            String INTERNAL = "internal_action";
            String DOWNLOAD = "download_action";
            String SDK_TYPE = "sdk_type";

            //download key
            String DOWNLOAD_ENTRY = "download_entry";
            String DOWNLOAD_MESSAGE_ID = "message_id";
            String DOWNLOAD_APP_NAME = "app_name";
            String DOWNLOAD_APP_ICON = "app_icon";
            String DOWNLOAD_APP_PKGNAME = "app_pkg_name";
            String DOWNLOAD_URL = "download_url";
            String DOWNLOAD_SWIPE_CANCEL = "swipe_cancel";
            String DOWNLOAD_USE_RANGE = "use_range"; //断点下载
            String DOWNLOAD_STATUS = "download_status";//下载状态

            //push 状态上报（心跳）
            String FORCE = "force";
            String DELAY_TIME = "delay_time";
            String USER_TYPE = "user_type";
            String INSTALL_STATUS = "install_status";

            //service进程保存in app信息
            String MESSAGE_CONTENT = "content";
            String MESSAGE_TARGET= "targert";
            String MESSAGE_ID= "message_id";
            String MESSAGE_SHOW_TIME= "message_show_time";
            String MESSAGE_DISPLAY_TIME = "display_time";

            //ssp fb action key
            String SSP_FB_ACTION_TYPE = "ssp_fb_action_type";

            //in app
            String IN_APP_DISPLAY_STATE = "display_state";
            String IN_APP_TYPE = "in_app_type";
            String IN_APP_DISPLAY_STYLE = "display_style";

            String ACTIVITY_NAME = "activity_name";
            String STATE = "state";
            String EVENT_NAME = "event_name";
            String IN_APP_PARAMS = "inapp_param";
            String THIRD_TTOKEN = "third_ttoken";

            String DEV_KEY = "dev_key";
            String PLATFORM = "platform";
        }
    }

    interface Notification{
        String ACTION_NOTIFICATION_OPENED_CUSTOM_BUTTON = "cn.jpush.android.intent.NOTIFICATION_OPENED_CUSTOM_BUTTON";
        String ACTION_NOTIFICATION_OPENED = "cn.jpush.android.intent.NOTIFICATION_OPENED";
        String ACTION_NOTIFICATION_DISMISS = "cn.jpush.android.intent.NOTIFICATION_DISMISS";
        String ACTION_NOTIFICATION_ARRIVED = "cn.jpush.android.intent.NOTIFICATION_ARRIVED";
        String ACTION_NOTIFICATION_UN_SHOW = "cn.jpush.android.intent.NOTIFICATION_UN_SHOW";

        int CMD_CUSTOM_NOTIFICATION_FAILED = 1000;//自定义通知展示失败
        int CMD_UPS_UN_REGISTER = 2000;//反注册结果
        int CMD_UPS_REGISTER = 2001;//注册结果
        int CMD_UPS_REGISTER_FAILED = 2002;//已经使用该appkey注册失败过了

        int CMD_CHECK_STOP_STATE = 2003;//push状态
        int CMD_CHECK_CONNECTION = 2004;//长连接状态
        int CMD_CHECK_REGISTION_ID = 2005;//rid
        int CMD_SET_STOP = 2007;//设置stop状态结果回调
        int CMD_SET_RESUME = 2006;//设置resume状态结果回调
        int CMD_LOGIN_CALLBACK_ONLY_ONCE = 2008;//回调首次登录成功状态，只回调一次
        int CMD_GET_APP_LIST = 2009;//回调采集应用列表
        int CMD_TCP_STATE = 2011;//tcp状态





        int CMD_SSP_JUMP = 100002;//sspdemo专用，点击通知后跳转结果
        int CMD_SSP_RECEIVER = 100001;//sspdemo专用，收到ssp消息
        int CMD_SSP_APP_NOT_INSTALL = 100003;//sspdemo专用，点击通知发现目标应用未安装
        int CMD_SSP_APP_NOT_INSTALL_RECEIVER = 100004;
        int CMD_SSP_BLACK_DEVICE = 100005;
        int CMD_CALL_BACK = 10000;


        int CMD_SDK_BANNED_STATUS_CHANGED = 20001;//SDK封禁状态变更

        interface KEY{
            String MESSAGE = "msg";
            String PLATFORM = "plat";
            String MSG_ID = "msgid";
            String RICH_LOCAL_PATH = "rich_local_path";
            String NOTIFICATIONID = "notifyId";
            String MSG_DATA = "msg_data";
            String MSG_CUSTOM_BUTTON = "custom_button";
        }
    }

    interface PushProperty{
        int ACTION_TYPE_SET = 0;
        int ACTION_TYPE_DEL = 1;
        int ACTION_TYPE_CLEAN = 2;
    }

    interface PushStatus {
        int STOP_STATUS = 0;
        int RESUME_STATUS = 1;
        int GET_PUSH_STATUS = 2;
    }

    interface ThirdPush{
        byte PLATFORM_UNKNOW = 0;
        byte PLATFORM_XIAOMI = 1;
        byte PLATFORM_HUAWEI = 2;
        byte PLATFORM_MEIZU = 3;
        byte PLATFORM_OPPO = 4;
        byte PLATFORM_FCM = 8;
        //三方调度
        String ACTION_THIRD_INIT = "third_init";
        String ACTION_THIRD_STOP = "third_stop";
        String ACTION_THIRD_RESUME = "third_resume";
        String ACTION_THIRD_ACTION = "third_action";
        String ACTION_CLEAR_ALL_NOTIFY = "third_all_notify";
        String ACTION_CLEAR_NOTIFICATION_BY_ID = "third_notify_by_id";

        String KEY_ACTION = "third_key_action";
    }

    interface MessageReceiver{
        String INTENT_MESSAGE_RECEIVER = "cn.jpush.android.intent.RECEIVER_MESSAGE";
        String TAG_ALIAS_MESSAGE = "tag_alias_message";
        String CUSTOM_MESSAGE = "custom_msg";
        String ON_REGISTER = "on_register";
        String ON_CONNECTED = "on_connect";
        String CMD_MESSAGE = "cmd_msg";
        String NOTIFICATION_MESSAGE = "notify_msg";
        String MOBILE_RESULT = "mobile_result";
        String ON_NOTIFICATION_SETTINGS_CHECK = "on_noti_settings_check";
        String IN_APP_PULL_RESULT = "in_app_pull_result";//in app 拉取返回
        String SYNC_REG_LIFECYCLE = "sync_reg_lifecycle";

        interface KEY{
            String DATA = "data";
            String MSG_ID = "msgid";
            String MESSAGE = "message";
            String CODE = "code";
            String CMD = "cmd";
            String REGISTER_ID = "register_id";
            String CONNECTION = "connection";
            String KEY_PARAM_MESSAGE_TYPE = "message_type";
            String KEY_PARAM_MESSAGE_DES = "message_des";
            int MESSAGE_TYPE_TAG_RSP = 1;
            int MESSAGE_TYPE_ALIAS_RSP = 2;
            int MESSAGE_TYPE_PROS_RSP = 3;
            String APP_ID = "appId";
            String SENDER_ID = "senderId";
            String PLATFORM = "platform";//平台类型：0 jiguang, 1 xiaomi, 2 huawei, 3 meizu, 4 oppo, 8 fcm

            String IS_ON = "isOn";
            String SOURCE = "source";
        }
    }
    interface REPORT{
        interface JSONKEY{
            String MESSAGEID = "msg_id";
            String RESULT = "result";
            String DATA = "data";
            //三方sdk 下发的msgid
            String TMESSAGEID = "tmsg_id";
            //三方sdktype
            String SDKTYPE = "sdk_type";
            String TYPE = "type";
            // 透传字段
            String JDATA = "_j_data_";
            String JADPOSITION = "position";//广告位
            String JADPOSID = "position_id";//广告位ID
        }
        String TYPE_MSG_STATUS = "msg_status";
        String TYPE_THIRD_SDK_MSG = "third_msg_status";
        String TYPE_API_RECORD = "api_record";
        String TYPE_COLLECT_STATU = "collect_statu";

    }
    interface TAGALIAS{
        /***proto type begin**/
        int PROTO_TYPE_DEFAULT = 0;
        int PROTO_TYPE_TAG = 1;
        int PROTO_TYPE_ALIAS = 2;
        int PROTO_TYPE_PROS = 3;
        int PROTO_TYPE_PUSH_STATUS = 4;
        /***proto type end**/

        /***action type begin**/
        int ACTION_TYPE_DEFAULT = 0;
        int ACTION_TYPE_ADD = 1;
        int ACTION_TYPE_SET = 2;
        int ACTION_TYPE_DEL = 3;
        int ACTION_TYPE_CLEAN = 4;
        int ACTION_TYPE_GET = 5;
        int ACTION_TYPE_VALIDE = 6;

        /***action type end**/
        int TAG_ALIAS_MAX_REQUEST_COUNT = 200;

        //服务器返回100的错误码,会带上wait字段,表明freeze 的时间,单位为秒
        String KEY_JSON_FREEZE_TIME = "wait";
        String KEY_JSON_TOTAL_PAGE = "total";
        String KEY_JSON_VALIDATED = "validated";
        String KEY_JSON_CURR_PAGE = "curr";
        String STR_ACTION_TYPE_ADD = "add";
        String STR_ACTION_TYPE_SET = "set";
        String STR_ACTION_TYPE_DEL = "del";
        String STR_ACTION_TYPE_CLEAN = "clean";
        String STR_ACTION_TYPE_GET = "get";
        String STR_ACTION_TYPE_VALIDE = "valid";

        /**
         * server rsp error code
         * */
        int SERVER_ERROR_CODE_SUCCESS = 0;
        //retry,sdk重试一次,再次重试后还是得到此错误码,将错误码换成too_busy,返回给开发者
        int SERVER_ERROR_CODE_INTERNAL_ERROR = 1;
        //retry later,直接返回给开发者,让开发者重试
        int SERVER_ERROR_CODE_TOO_BUSY = 2;
        //the appkey was set blacklist, the request is not successs until it is erase from blacklist!  don't retry.
        int SERVER_ERROR_CODE_BLACKLIST = 3;
        //uid is not match with appkey or platform, don't need retry, or json is invalid
        int SERVER_ERROR_CODE_INVALIDUSER = 4;
        // request is invalid for example cmd don't match json, 'op' is invalid, or 'op' don't match args, don't need retry.
        int SERVER_ERROR_CODE_INVALIDREQ = 5;
        //服务器内部错误
        int SERVER_ERROR_CODE_SERVER_INTERNAL_ERROR = 6;
        //表求请求的页数无效如超过总页数
        int SERVER_ERROR_CODE_INVALID_PAGE = 7;
        //表示查询请求已过期，后端会缓存分页请求，但有过期时间，如果后续请求是分页的，但分页数据已过期，会返回此错误。
        int SERVER_ERROR_CODE_REQUEST_EXPIRED = 8;
        //后台在设置的时候检测到tag总数超过了1000个了
        int SERVER_ERROR_CODE_TOO_MANY_TAGS = 9;
        //表示设置alias受到限制。
        int SERVER_ERROR_CODE_RET_EXCEED_ALIAS_MAX = 17;
        //如果服务端下发 server_unavailable 错误，会在回复的json中附带一个字段，表示服务端多长时间内不可用，字段名为"wait"，值为秒
        int SERVER_ERROR_CODE_SERVER_UNAVAILABLE = 100;
        //appkey的属性开关权限未开，需要在Portal端打开权限
        int ERROR_CODE_APPKEY_NOT_AUTH_TO_SET_PROPERTY = 1013;
        //推送文案属性key值错误未在Portal上创建/ value 值长度超过50 / 不支持的类型
        int SERVER_ERROR_CODE_PROPERTY_ERROR = 1014;

        /**
         * 允许设置最多的tag数量
         * */
        int DEFAULT_MAX_TAGS_NUM = 1000;
        /**
         * 允许设置tag的最大长度(byte)
         * */
        int DEFAULT_MAX_TAGS_LENGTH = 7000;
        /**
         * 新的tag协议目前仅仅支持单词操作5000字节的tag
         * */
        int DEFAULT_MAX_NEW_PROTO_TAGS_LENGTH = 5000;

        interface KEY{
            String SEQ = "seq";
            String TAGS = "tags";
            String ALIAS = "alias";
            String PROS = "pros";
            String CALLBACK = "callback";
            String PROTO_TYPE = "proto_type";
            String ACTION_TYPE = "action_type";
            String VALIDATED = "validated";
        }
    }

    interface PushActivity {
        String ACTION_JPUSH = "cn.jpush.android.ui.PushActivity";
    }

    interface SysIntentAction{
        String ACTION_PACKAGE_ADDED = "android.intent.action.PACKAGE_ADDED";
        String ACTION_NETWORK_ETHERNET_STATE_CHANGED = "android.net.ethernet.ETHERNET_STATE_CHANGED";
		String ACTION_NETWORK_ETHERNET_STATE_CHANGE = "android.net.ethernet.STATE_CHANGE";
		String ACTION_NETWORK_CONNECTIVITY_CHANGE = "android.net.conn.CONNECTIVITY_CHANGE";
		String ACTION_NETWORK_WIFI_STATE_CHANGED = "android.net.wifi.WIFI_STATE_CHANGED";
		String ACTION_NETWORK_WIFI_STATE_CHANGE = "android.net.wifi.STATE_CHANGE";
    }

    interface NotifyInApp{
        interface Action{
            String MESSAGE_ARRIVED = "cn.jpush.android.intent.NOTIFY_INAPP_MESSAGE_ARRIVED";
            String MESSAGE_CANCEL = "cn.jpush.android.intent.NOTIFY_INAPP_MESSAGE_CANCEL";
            String ACTION_IN_APP_MSG_SHOW = "cn.jpush.android.intent.IN_APP_MSG_SHOW";
            String ACTION_IN_APP_MSG_CLICK = "cn.jpush.android.intent.IN_APP_MSG_CLICK";

            String HANDLE_CACHE_MESSAGE = "handle_cache_message";
            String HANDLE_NOTIFY_MESSAGE = "handle_notify_inapp_message";
            String SYNC_TARGET = "sync_target";
            String CHECK_CAN_SHOW_MESSAGE = "check_can_show_message";
            String SYNC_RESULT = "sync_view_show_success";
            String RESULT="result";
            String HANDLE_MESSAGE_FAILED="handle_message_failed";
        }
    }

    /**
     * 应用内消息
     * create by llx
     * 2020/06/29
     */
    interface IN_APP_MESSAGE {
        String ACTION_INAPP_MESSAGE_ARRIVED = "cn.jpush.android.intent.INAPP_MESSAGE_ARRIVED";

        String ACTION_IN_APP_MSG_ARRIVED_INTERVAL = "cn.jpush.android.intent.IN_APP_MSG_ARRIVED_INTERVAL";
        String ACTION_IN_APP_MSG_CLICK_INTERVAL = "cn.jpush.android.intent.IN_APP_MSG_CLICK_INTERVAL";
        String ACTION_IN_APP_MSG_DISMISS_INTERVAL = "cn.jpush.android.intent.IN_APP_MSG_DISMISS_INTERVAL";
        String ACTION_IN_APP_MSG_UN_SHOW_INTERVAL = "cn.jpush.android.intent.IN_APP_MSG_UN_SHOW_INTERVAL";

        String ACTION_NOTIFY_IN_APP_CANCEL = "cn.jpush.android.intent.NOTIFY_INAPP_CANCEL";
        //同步到主进程，进行监听计数同步
        String ACTION_SYNC_ACTIVITY_TASK_CNT = "cn.jpush.android.intent.ACTION_SYNC_ACTIVITY_TASK_CNT";
        String ACTION_IN_APP_SYNC_BLACK_LIST = "cn.jpush.android.intent.SYNC_BLACK_LIST";
        String ACTION_IN_APP_SYNC_ANI_CONFIG = "cn.jpush.android.intent.SYNC_ANI_CONFIG";//同步动画配置文件信息
        String ACTION_IN_APP_DISPLAYED_STOP = "cn.jpush.android.intent.DISPLAYED_STOP";//关闭正在展示的指定位置inapp消息

        //apk安装相关FileProvider配置
        String ACTION_FILE_PROVIDER_INTENT = "cn.jpush.android.intent.FileProvider";
        String AUTHORITY_FILE_PROVIDER_FIX = ".jpush.file.provider";
        String KEY_FILE_PROVIDER_PATHS = "android.support.FILE_PROVIDER_PATHS";
        //安装权限
        String PERMISSION_INSTALL_PACKAGES = "android.permission.REQUEST_INSTALL_PACKAGES";
        String PERMISSION_SYSTEM_ALERT = "android.permission.SYSTEM_ALERT_WINDOW";

        interface KEY{
            String DOWNLOAD_ADD = "download_add";
            String DOWNLOAD_PAUSE = "download_pause";
            String DOWNLOAD_RESUME = "download_resume";
            String DOWNLOAD_CANCEL = "download_cancel";

            String CONFIG_IN_APP_STATE = "config_state";
            String CONFIG_IN_APP_INFO = "config_info";
            String CONFIG_IN_APP_PKG_INFO = "config_pkg_info";
        }
    }

    interface BUSINESS {
        int NOTIFICATION=1;
        int NOTIFICATION_TO_INAPP=2;
        int CUSTOM_MESSAGE=3;
        int INAPP=4;
    }
    /**
     * 地理围栏消息
     */
    interface GEO_MESSAGE {
        // 收到地理围栏数据
        String ACTION_GEO_RECEIVED = "cn.jpush.android.intent.GEO_RECEIVED";
        // 触发地理围栏
        String ACTION_GEO_REGION = "cn.jpush.android.intent.GEO_REGION";

        interface KEY{
            String GEO = "geo";
            String LAT = "geoLat";
            String LNG = "geoLng";
        }
    }

}
