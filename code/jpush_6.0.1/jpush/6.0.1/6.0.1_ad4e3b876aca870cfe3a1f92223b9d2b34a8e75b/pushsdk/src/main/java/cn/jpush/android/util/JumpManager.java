package cn.jpush.android.util;


import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Base64;
import android.util.Log;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.Arrays;
import java.util.Set;

import cn.jpush.android.analytics.JAnalytics;
import cn.jpush.android.api.JThirdPlatFormInterface;
import cn.jpush.android.briage.JPushActionConstants;
import cn.jpush.android.cache.PushConfig;
import cn.jpush.android.helper.JCoreHelper;
import cn.jpush.android.helper.JPushReportHelper;
import cn.jpush.android.helper.Logger;
import cn.jpush.android.helper.ReportStateCode;
import cn.jpush.android.message.PushEntity;
import cn.jpush.android.notification.NotificationHelper;
import cn.jpush.android.thirdpush.ThirdPushManager;

/**
 * jiguang longc
 * 2021/12/10
 * Description:
 */
public class JumpManager {
    private Context mContext;
    private final String JUMP_KEY = "JPUSH_JUMP";
    private static String jumpConfig;
    private static final String TAG = "JumpManager";
    //MIGfMA0GCSqGSIb3DQEBAQUAA4GNADCBiQKBgQCrYeC3PdLsavLf8De9Fc477hMKgvVC4xTsnXXeMqHhYLCmyLDu7C6Q4Y10duv7KnZbr+gowYEd9S4M3IGo7gf0oqJnLLvFzHKzdRcqk5qznaooglCC04FhIjROXxvBVz8gAovafNYrlK6hbeDNNMMOoHJPGgiPdVkafbTdBSXjzwIDAQAB
    private static final byte[] sdkJumpEncriptKey = {84, 85, 108, 72, 90, 107, 49, 66, 77, 69, 100, 68, 85, 51, 70, 72, 85, 48, 108, 105, 77, 48, 82, 82, 82, 85, 74, 66, 85, 86, 86, 66, 81, 84, 82, 72, 84, 107, 70, 69, 81, 48, 74, 112, 85, 85, 116, 67, 90, 49, 70, 68, 99, 108, 108, 108, 81, 122, 78, 81, 90, 69, 120, 122, 89, 88, 90, 77, 90, 106, 104, 69, 90, 84, 108, 71, 89, 122, 81, 51, 78, 50, 104, 78, 83, 119, 112, 110, 100, 108, 90, 68, 78, 72, 104, 85, 99, 50, 53, 89, 87, 71, 86, 78, 99, 85, 104, 111, 87, 85, 120, 68, 98, 88, 108, 77, 82, 72, 85, 51, 81, 122, 90, 82, 78, 70, 107, 120, 77, 71, 82, 49, 100, 106, 100, 76, 98, 108, 112, 105, 99, 105, 116, 110, 98, 51, 100, 90, 82, 87, 81, 53, 85, 122, 82, 78, 77, 48, 108, 72, 98, 122, 100, 110, 90, 106, 66, 118, 99, 85, 112, 117, 67, 107, 120, 77, 100, 107, 90, 54, 83, 69, 116, 54, 90, 70, 74, 106, 99, 87, 115, 49, 99, 88, 112, 117, 89, 87, 57, 118, 90, 50, 120, 68, 81, 122, 65, 48, 82, 109, 104, 74, 97, 108, 74, 80, 87, 72, 104, 50, 81, 108, 90, 54, 79, 71, 100, 66, 98, 51, 90, 104, 90, 107, 53, 90, 99, 109, 120, 76, 78, 109, 104, 105, 90, 85, 82, 79, 84, 107, 49, 78, 84, 50, 57, 73, 83, 108, 65, 75, 82, 50, 100, 112, 85, 71, 82, 87, 97, 50, 70, 109, 89, 108, 82, 107, 81, 108, 78, 89, 97, 110, 112, 51, 83, 85, 82, 66, 85, 85, 70, 67};
    //    RSA/None/PKCS1Padding
    private static final String RSA_MODE = Guard.string(new byte[]{68, 66, 113, 15, 87, 103, 120, 116, 31, 112, 82, 75, 69, 32, 96, 65, 125, 108, 127, 127, 87});
    /**
     * 消息Id
     **/
    private final String KEY_MSGID = "msg_id";
    /**
     * 该通知的下发通道
     **/
    private final String KEY_WHICH_PUSH_SDK = "rom_type";
    /**
     * 通知标题
     **/
    private final String KEY_TITLE = "n_title";
    /**
     * 通知内容
     **/
    private final String KEY_CONTENT = "n_content";
    /**
     * 通知内容
     **/
    private final String KEY_M_CONTENT = "m_content";
    /**
     * 通知附加字段
     **/
    private final String KEY_EXTRAS = "n_extras";
    /**
     * intent 信息
     **/
    private final String KEY_N_INTENT = "n_intent";
    /**
     * intent 信息 url
     **/
    private final String KEY_N_INTENT_URL = "n_url";
    /**
     * intent 信息 SSL
     **/
    private final String KEY_N_SSL = "n_ssl";
    private final String KEY_FAILED_JUMP_TYPE = "n_fail_handle_type";
    private final String KEY_FAILED_JUMP_URL = "n_fail_handle_url";
    private final String KEY_TARGET_PKGNAME = "n_package_name";
    private final String KEY_NOTIFICATION_ID = "notification_id";
    private final String KEY_J_DATA = "_j_data_";
    /**
     * intent type
     * 1	intent地址	当n_type类型为1时, 按照之前的方式处理,同时也是默认类型
     * 2	deeplink类型地址	当n_type类型为2时, 低版本根据不同厂商的协议, 分别处理, 高版本同当前intent处理方式
     * 3	应用首页	当n_type类型为3时, sdk将忽略n_url值, 获取应用首页地址并跳转
     */
    private final String KEY_N_INTENT_TYPE = "n_type";
    private final int KEY_N_INTENT_TYPE_JUMP_INTENT = 1;
    private final int KEY_N_INTENT_TYPE_JUMP_DEEPLINK = 2;
    private final int KEY_N_INTENT_TYPE_JUMP_HOME = 3;
    private final int KEY_N_INTENT_TYPE_CLEAR_NOTIFICATION = 4;
    private final int DATA_FROM_HUAWEI = 1;
    private final int DATA_FROM_JMESSAGE_EXTRA = 2;
    private final int DATA_FROM_ASUS = 3;
    private final int DATA_FROM_CUSTOM_BUTTON = 4;
    private int DATA_FROM = 0;
    private static final String JMESSAGE_EXTRA_KEY = "JMessageExtra";
    private static final String JMESSAGE_EXTRA_BUTTON_KEY = "JMessageButtonExtra";
    private static final String ASUS_DATA_KEY = "asus_data";
    private static final String SDK_NAME_XIAOMI = "xiaomi";
    private static final String SDK_NAME_HUAWEI = "huawei";
    private static final String SDK_NAME_MEIZU = "meizu";
    private static final String SDK_NAME_OPPO = "oppo";
    private static final String SDK_NAME_VIVO = "vivo";
    private static final String SDK_NAME_ASUS = "asus";
    private static final String SDK_NAME_FCM = "fcm";
    private static final String SDK_NAME_NIO = "nio";
    private static final String SDK_NAME_JPUSH = "jpush";
    private static final String SDK_NAME_HONOR = "HONOR";

    private JumpManager() {
    }

    private static final class SingleHolder {
        private static final JumpManager single = new JumpManager();
    }

    public static JumpManager getInstance() {
        return SingleHolder.single;
    }

    public void init(Context context) {
        Logger.d(TAG, " init config");
        mContext = context;
        getJumpConfig(context);
    }

    public void handleNotificationDismiss(Context context, PushEntity pushEntity, Intent intent) {
        checkContext(context);
        try {
            Logger.d(TAG, "JG user dismiss notification");
            //本地通知。不上报状态码
            if (pushEntity.notificationType != 1) {
                if (pushEntity.platform == ThirdPushManager.PLATFORM_UNKNOW) {
                    JPushReportHelper.reportMsgResult(pushEntity.messageId, ReportStateCode.RESULT_TYPE_DISMISS, context);
                } else {
                    JPushReportHelper.reportNotificationDismiss(context, pushEntity.messageId, pushEntity.platform, null);
                }
            }
            NotificationHelper.sendToUserReceiver(context, intent.getAction(), pushEntity, intent);
        } catch (Throwable e) {
            Logger.w(TAG, "handleNotificationDismiss  error : " + e.getMessage());
        }
    }
    public void handleNotificationClick(Context context, PushEntity pushEntity, Intent intent) {
        checkContext(context);
        try {
            Logger.d(TAG, "JG user click notification");
            //本地通知。不上报状态码
            if (pushEntity.notificationType != 1) {
                if (pushEntity.platform == ThirdPushManager.PLATFORM_UNKNOW) {
                    JPushReportHelper.reportMsgResult(pushEntity.messageId, ReportStateCode.RESULT_TYPE_CLICK, context);
                } else {
                    JPushReportHelper.reportNotificationOpened(context, pushEntity.messageId, pushEntity.platform, null);
                }
            }
            JAnalytics.sendClickNotificationMessage(context, pushEntity);
            handleOriginalMessage(pushEntity, intent, false);
        } catch (Throwable e) {
            Logger.w(TAG, "handleNotificationClick  error : " + e.getMessage());
        }
    }

    public boolean handleCustomButtonClick(Context context, Intent intent) {
        if (JPushActionConstants.Notification.ACTION_NOTIFICATION_OPENED_CUSTOM_BUTTON.equals(intent.getAction())) {
            Logger.d(TAG, "handleNotificationIntent: parsing custom button data");
            PushEntity.CustomButton customButton = NotificationHelper.parseCustomButtonFromIntent(context, intent);
            Logger.d(TAG, "handleNotificationIntent: customButton = " + (customButton != null ? customButton.toString() : "null"));
            if (null != customButton) {
                JumpManager.getInstance().handleCustomButtonClick(context, customButton, intent);
            }
            return true;
        }
        return handleThirdNotificationCustomButtonClick(context, intent);
    }

    public boolean handleThirdNotificationCustomButtonClick(Context context, Intent intent) {
        checkContext(context);
        Logger.d(TAG, "third user Custom Button click notification");
        try {
            String data = getThirdCustomButtonData(intent);
            Logger.d(TAG, "handleThirdNotificationCustomButtonClick data is= " + String.valueOf(data));
            if (TextUtils.isEmpty(data)) {
                return false;
            }
            PushEntity.CustomButton customButton = PushEntity.CustomButton.fromJSON(data);;
            Logger.d(TAG, "handleThirdNotificationCustomButtonClick: customButton = " + (customButton != null ? customButton.toString() : "null"));
            if (null != customButton) {
                JumpManager.getInstance().handleCustomButtonClick(context, customButton, intent);
            }
            return true;
        } catch (Throwable e) {
            Logger.w(TAG, "handleThirdNotificationCustomButtonClick  error : " + e.getMessage());
        }
        return false;
    }

    private void handleCustomButtonClick(Context context, PushEntity.CustomButton customButton, Intent intent) {
        checkContext(context);
        try {
            Logger.d(TAG, "Handle custom button click");
            // 从Intent中获取自定义按钮信息
            // 解析自定义按钮数据
            if (customButton == null) {
                Logger.w(TAG, "Parse custom button failed");
                return;
            }

            if (customButton.platform == ThirdPushManager.PLATFORM_UNKNOW) {
                JPushReportHelper.reportMsgResult(customButton.msgId, ReportStateCode.RESULT_TYPE_CLICK, context);
            } else {
                JPushReportHelper.reportNotificationOpened(context, customButton.msgId, customButton.platform, null);
            }

            Logger.d(TAG, "Custom button clicked: " + customButton.toString());

            if (customButton.platform == ThirdPushManager.PLATFORM_UNKNOW) {
                NotificationHelper.sendToUserReceiver(mContext, JPushActionConstants.Notification.ACTION_NOTIFICATION_OPENED_CUSTOM_BUTTON, null, intent);
            } else {
                doActionClickedCustomButton(context, customButton.toJSON(), customButton.platform);
            }

            // 安全检查
            if (!checkUserConfig(customButton.action, customButton.actionType)) {
                Logger.e(TAG, "illegal jump, so return");
                JPushReportHelper.reportMsgResult(customButton.msgId, ReportStateCode.RESULT_TYPE_CLICK_ILLEGAL_JUMP, context);
                return;
            }
            // 根据按钮的actionType执行相应操作
            boolean jumpSuccess = startJump(customButton.actionType, DATA_FROM_CUSTOM_BUTTON, customButton.action, customButton.toJSON().toString(), "");
            handleCustomButtonClearNotification(context, customButton);
        } catch (Exception e) {
            Logger.e(TAG, "Handle custom button click error: " + e.getMessage());
        }

    }

    public void handleNotificationToInAppClick(Context context, PushEntity pushEntity) {
        checkContext(context);
        try {
            Logger.d(TAG, "Notification to InApp click notification");
            JPushReportHelper.reportMsgResult(pushEntity.messageId, ReportStateCode.RESULT_TYPE_NOTIFY_IN_APP_CLICK, context);
            JAnalytics.sendClickNotificationMessage(context, pushEntity);
            NotificationHelper.sendToUserReceiver(mContext, JPushActionConstants.NotifyInApp.Action.ACTION_IN_APP_MSG_CLICK, pushEntity, null, null);
            boolean isJumpSucceed = handleOriginalMessage(pushEntity, null, true);
            long resultCode = isJumpSucceed ? ReportStateCode.RESULT_TYPE_NOTIFY_IN_APP_JUMP_SUCCESS : ReportStateCode.RESULT_TYPE_NOTIFY_IN_APP_JUMP_FAILED;
            JPushReportHelper.reportMsgResult(pushEntity.messageId, resultCode, context);
        } catch (Throwable e) {
            Logger.w(TAG, "handleNotificationToInAppClick  error : " + e.getMessage());
        }
    }



    /**
     * 处理自定义按钮清除通知
     */
    private void handleCustomButtonClearNotification(Context context, PushEntity.CustomButton customButton) {
        int notificationID = NotificationHelper.getNotificationID(customButton.msgId, customButton.platform);
        NotificationHelper.cancelNotification(context, notificationID);
    }

    public void handleThirdNotificationClick(Context context, Intent intent) {
        checkContext(context);
        Logger.d(TAG, "third user click notification");
        try {
            String data = getThirdData(intent);
            Logger.d(TAG, "handleThirdNotificationClick msg content is= " + String.valueOf(data));
            if (TextUtils.isEmpty(data)) {
                NotificationHelper.sendToUserReceiver(context, intent.getAction(), null, intent);
                return;
            }
            JSONObject jsonObject = new JSONObject(data);
            if (jsonObject.has("o-l-l")) {
                Bundle bundle = new Bundle();
                bundle.putString("aes", jsonObject.optString("aes"));
                JCoreHelper.openLog(context, bundle);
                return;
            }
            String msgId = jsonObject.optString(KEY_MSGID);
            byte whichPushSDK = (byte) jsonObject.optInt(KEY_WHICH_PUSH_SDK);
            Logger.d(TAG, "通道：" + getPushSDKName(whichPushSDK));
            boolean hasMsgid = jsonObject.has(KEY_MSGID);
            boolean hasWhich = jsonObject.has(KEY_WHICH_PUSH_SDK);
            boolean hasTitle = jsonObject.has(KEY_TITLE);
            boolean hasContent = jsonObject.has(KEY_CONTENT);
            Logger.d(TAG, "hasMsgid:" + hasMsgid);
            Logger.d(TAG, "hasWhich:" + hasWhich);
            Logger.d(TAG, "hasTitle:" + hasTitle);
            Logger.d(TAG, "hasContent:" + hasContent);
            if (!(hasMsgid && hasWhich && hasTitle && hasContent)) {
                Logger.d(TAG, "参数缺失");
                return;
            }
            sendClickNotificationMessage(context, jsonObject);
            JPushReportHelper.reportNotificationOpened(context, msgId, whichPushSDK, data);//上报数据
            JSONObject n_intent = jsonObject.optJSONObject(KEY_N_INTENT);
            jsonObject.remove(KEY_N_INTENT);
            if (null == n_intent) {
                Logger.d(TAG, "handleThirdNotificationClick n_intent is null,sendToUserReceiver");
                doActionClicked(context, jsonObject, whichPushSDK);//没有跳转Activity，都有回调
                return;
            }
            String n_url = n_intent.optString(KEY_N_INTENT_URL, "");
            String n_ssl = n_intent.optString(KEY_N_SSL, "");
            int jumpType = n_intent.optInt(KEY_N_INTENT_TYPE, KEY_N_INTENT_TYPE_JUMP_INTENT);
            Logger.d(TAG, "n_url:" + n_url);
            Logger.d(TAG, "n_ssl:" + n_ssl);
            Logger.d(TAG, "n_type:" + jumpType);
            if (jumpType != KEY_N_INTENT_TYPE_JUMP_HOME && TextUtils.isEmpty(n_url)) {
                Logger.d(TAG, "handleThirdNotificationClick url is null,sendToUserReceiver");
                doActionClicked(context, jsonObject, whichPushSDK);//没有跳转Activity，都有回调
                return;
            }
            if (PushConfig.getNotificationCallBackEnable(mContext)) {
                Logger.d(TAG, "notification callback enable, sendToUserReceiver");
                doActionClicked(context, jsonObject, whichPushSDK);
            }
            String url_intent = new String(Base64.decode(n_url, Base64.DEFAULT));
            if (!TextUtils.isEmpty(n_url) && !checkConfig(context, n_url, n_ssl, jumpType)) {
                Logger.e(TAG, "illegal jump,so return url_intent=" + url_intent);
                JPushReportHelper.reportThirdSDKMsgActionResult(msgId, "", whichPushSDK, ReportStateCode.RESULT_TYPE_CLICK_ILLEGAL_JUMP, context, data, null);
                return;
            }
            Logger.d(TAG, "url_intent:" + url_intent);
            String extraData = jsonObject.toString();
            Logger.d(TAG, "extraData:" + extraData);
            startJump(jumpType, DATA_FROM, url_intent, extraData, "");
        } catch (Throwable e) {
            Logger.w(TAG, "handleThirdNotificationClick  error : " + e.getMessage());
        }
    }

    private boolean handleOriginalMessage(PushEntity pushEntity, Intent intent, boolean isInAppNotification) {
        try {
            String originalMessage = pushEntity.originalMessage;
            Logger.d(TAG, "handleOriginalMessage msg content is= " + String.valueOf(originalMessage));
            if (TextUtils.isEmpty(originalMessage)) return false;
            JSONObject jsonObject = new JSONObject(originalMessage);
            JSONObject m_content = jsonObject.optJSONObject(KEY_M_CONTENT);
            JSONObject n_intent = m_content.optJSONObject(KEY_N_INTENT);
            Logger.d(TAG, "handleOriginalMessage n_intent=" + n_intent);
            if (null == n_intent && !isInAppNotification) {
                NotificationHelper.sendToUserReceiver(mContext, JPushActionConstants.Notification.ACTION_NOTIFICATION_OPENED, pushEntity, intent);
                Logger.d(TAG, "handleOriginalMessage n_intent is null, sendToUserReceiver");
                return false;
            }
            int jumpType = n_intent.optInt(KEY_N_INTENT_TYPE);
            String url = n_intent.optString(KEY_N_INTENT_URL);
            Logger.d(TAG, "handleOriginalMessage url=" + url);
            Logger.d(TAG, "handleOriginalMessage jumpType=" + jumpType);
            if (!checkUserConfig(url, jumpType)) {
                Logger.e(TAG, "illegal jump,so return");
                JPushReportHelper.reportMsgResult(pushEntity.messageId, ReportStateCode.RESULT_TYPE_CLICK_ILLEGAL_JUMP, mContext);
                return false;
            }
            //通知转inApp才会有这个字段，直接默认值为空，有值就传
            String targetPkgName = n_intent.optString(KEY_TARGET_PKGNAME, "");
            if (jumpType == 0) {
                if (!TextUtils.isEmpty(url)) {
                    if (url.startsWith("intent")) {
                        jumpType = KEY_N_INTENT_TYPE_JUMP_INTENT;
                    } else {
                        jumpType = KEY_N_INTENT_TYPE_JUMP_DEEPLINK;
                    }
                }
            }
            //排除首页
            if (jumpType != KEY_N_INTENT_TYPE_JUMP_HOME && TextUtils.isEmpty(url) && !isInAppNotification) {
                NotificationHelper.sendToUserReceiver(mContext, JPushActionConstants.Notification.ACTION_NOTIFICATION_OPENED, pushEntity, intent);
                Logger.d(TAG, "handleOriginalMessage url is null, sendToUserReceiver");
                return false;
            }
            if (PushConfig.getNotificationCallBackEnable(mContext) && !isInAppNotification) {
                NotificationHelper.sendToUserReceiver(mContext, JPushActionConstants.Notification.ACTION_NOTIFICATION_OPENED, pushEntity, intent);
                Logger.d(TAG, "notification callback enable, sendToUserReceiver");
            }
            Logger.d(TAG, "handleOriginalMessage targetPkgName=" + targetPkgName);
            m_content.put(KEY_MSGID, pushEntity.messageId);
            m_content.put(KEY_WHICH_PUSH_SDK, "0");
            m_content.put(KEY_NOTIFICATION_ID, NotificationHelper.getNotificationID(pushEntity));
            m_content.put(KEY_J_DATA, jsonObject.optString(KEY_J_DATA));
            m_content.remove(KEY_N_INTENT);
            String extraData = m_content.toString();
            Logger.d(TAG, "handleOriginalMessage extraData=" + extraData);
            boolean startJump = startJump(jumpType, DATA_FROM_JMESSAGE_EXTRA, url, extraData, targetPkgName);
            //跳转失败,且是通知转inApp类型，采用兜底方案再次尝试跳转
            if (!startJump && isInAppNotification) {
                int failedJumpType = n_intent.optInt(KEY_FAILED_JUMP_TYPE, KEY_N_INTENT_TYPE_JUMP_HOME);
                String failedJumpUrl = n_intent.optString(KEY_FAILED_JUMP_URL, "");
                if (failedJumpType == 0) {
                    failedJumpType = KEY_N_INTENT_TYPE_JUMP_HOME;
                } else if ((failedJumpType == 1) || (failedJumpType == 2)) {
                    failedJumpType = KEY_N_INTENT_TYPE_JUMP_DEEPLINK;
                }
                Logger.d(TAG, "handleOriginalMessage inapp jump  failed use failedJumpUrl= " + failedJumpUrl + " failedJumpType=" + failedJumpType);
                return startJump(failedJumpType, DATA_FROM_JMESSAGE_EXTRA, failedJumpUrl, extraData, targetPkgName);
            } else {
                Logger.d(TAG, "handleOriginalMessage jump " + (startJump ? "success" : "fail"));
                return startJump;
            }
        } catch (Throwable throwable) {
            Logger.d(TAG, "handleOriginalMessage throwable " + throwable);
        }
        return false;
    }


    private boolean startJump(int nType, int dataFrom, String url, String dataExtra, String targetPkgName) {
        switch (nType) {
            case KEY_N_INTENT_TYPE_JUMP_INTENT:
                if (url.contains("android.intent.action.MAIN")) {
                    return jumpHome(mContext, dataFrom, dataExtra);
                }
                return jumpIntent(mContext, dataFrom, url, dataExtra);
            case KEY_N_INTENT_TYPE_JUMP_DEEPLINK:
                return jumpDeepLink(mContext, dataFrom, url, targetPkgName, dataExtra);
            case KEY_N_INTENT_TYPE_JUMP_HOME:
                return jumpHome(mContext, dataFrom, dataExtra);
            default:
                return false;
        }
    }

    private boolean jumpIntent(Context context, int dataFrom, String url, String dataExtra) {
        try {
            Intent intentSend = getIntent(url);
            intentSend.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            intentSend.setPackage(context.getPackageName());
            putData(dataFrom, dataExtra, intentSend);
            context.startActivity(intentSend);
            return true;
        } catch (Throwable e) {
            Logger.ww(TAG, "jumpIntent Throwable:" + e.getMessage());
        }
        return false;
    }


    private boolean jumpHome(Context context, int dataFrom, String dataExtra) {
        Intent launchIntent = AndroidUtil.getLaunchIntent(context);
        if (launchIntent != null) {
            try {
                putData(dataFrom, dataExtra, launchIntent);
                context.startActivity(launchIntent);
                return true;
            } catch (Throwable throwable) {
                Logger.ww(TAG, "start main intent error:" + throwable.getMessage());
            }
        }
        return false;
    }

    public boolean jumpDeepLink(Context context, int dataFrom, String url, String packageName, String dataExtra) {
        if (TextUtils.isEmpty(url)) {
            Logger.d(TAG, "jumpDeepLink link uri is empty");
            return false;
        }
        boolean openSuccess = true;
        try {
            Logger.d(TAG, "jumpDeepLink url:" + url);
            if (url.startsWith("http")) {
                openSuccess = jumpWebUrl(context, dataFrom, url, dataExtra);
            } else {
                Logger.d(TAG, "jumpDeepLink intent:" + url);
                openSuccess = jumpDeepLinkUrl(context, dataFrom, url, packageName, dataExtra);
            }
        } catch (Throwable e1) {
            Logger.d(TAG, "jumpDeepLink start fail uri error:" + e1.getMessage());
            openSuccess = false;
        }
        return openSuccess;
    }


    // 使用系统浏览器打开url，如果调用系统浏览器失败，则由系统决定怎样打开链接。
    private boolean jumpWebUrl(Context context, int dataFrom, String url, String dataExtra) {
        if (TextUtils.isEmpty(url)) {
            Logger.d(TAG, "jumpWebUrl link uri is empty");
            return false;
        }
        Logger.d(TAG, "jumpWebUrl:" + url);
        try {
            Intent intent = null;
            if (AndroidUtil.isAppInstalled(context, "com.android.browser")) {//AndroidR 系统应用可以直接获取
                Logger.d(TAG, "start android default browser ");
                intent = new Intent();
                intent.setAction("android.intent.action.VIEW");
                Uri content_url = Uri.parse(url);
                intent.setData(content_url);
                intent.setClassName("com.android.browser", "com.android.browser.BrowserActivity");
            } else {
                Logger.d(TAG, "start browser by android ");
                intent = AndroidUtil.parseUri(url, 0);
            }
            webJumpIntent(context, intent, dataFrom, dataExtra);
            return true;
        } catch (ActivityNotFoundException e) {
            try {
                Intent intent = AndroidUtil.parseUri(url, 0);
                webJumpIntent(context, intent, dataFrom, dataExtra);
                return true;
            } catch (Throwable throwable) {
                Logger.d(TAG, "start ActivityNotFoundException  fail=" + e);
            }
        } catch (Throwable e) {

            Logger.d(TAG, "start uri fail=" + e);
        }
        return false;
    }

    private void webJumpIntent(Context context, Intent intent, int dataFrom, String dataExtra) throws Throwable {
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        if (dataFrom == DATA_FROM_HUAWEI) {
            dataFrom = DATA_FROM_JMESSAGE_EXTRA;
        }
        if (dataFrom != -1 && !TextUtils.isEmpty(dataExtra)) {
            putData(dataFrom, dataExtra, intent);
        }
        hookIntent(context, intent);
        context.startActivity(intent);
    }

    private boolean jumpDeepLinkUrl(Context context, int dataFrom, String url, String packageName, String dataExtra) {
        try {
            Intent intent = getIntent(url);    //重新生成intent
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            if (!TextUtils.isEmpty(packageName)) {
                intent.setPackage(packageName);
            }
            ResolveInfo resolveInfo = context.getPackageManager().resolveActivity(intent, 0);
            if (resolveInfo == null) {
                Logger.d(TAG, "deeplink is wrong, " + url);
                return false;
            }
            //deeplink 中传额外数据只能放到Bundle中，由于华为是setData,会造成deeplink中传参被覆盖，从而跳转失败
            // 因此这里写死DATA_FROM_JMESSAGE_EXTRA
            if (dataFrom == DATA_FROM_HUAWEI) {
                dataFrom = DATA_FROM_JMESSAGE_EXTRA;
            }
            if (dataFrom != -1 && !TextUtils.isEmpty(dataExtra)) {
                putData(dataFrom, dataExtra, intent);
            }
            hookIntent(context, intent);
            context.startActivity(intent);
            return true;
        } catch (Throwable t) {

        }
        return false;
    }

    private void hookIntent(Context context, Intent intent) {
        //美图秀秀需要加上这个字段才可跳转
        if ("com.mt.mtxx.mtxx".equals(context.getPackageName())) {
            intent.putExtra("infoProvider", "JPush");
        }
    }

    private void sendClickNotificationMessage(Context context, JSONObject jsonObject) {
        try {
            String msgId = jsonObject.optString(KEY_MSGID);
            String title = jsonObject.optString(KEY_TITLE);
            String content = jsonObject.optString(KEY_CONTENT);
            String extras = jsonObject.optString(KEY_EXTRAS);
            JSONArray target = jsonObject.optJSONArray(PushEntity.KEY_NOTI_TARGET_EVENT);
            PushEntity pushEntity = new PushEntity();
            pushEntity.notificationTitle = title;
            pushEntity.messageId = msgId;
            pushEntity.notificationContent = content;
            pushEntity.notificationExtra = extras;
            pushEntity.notificationTargetEvent = target;
            JAnalytics.sendClickNotificationMessage(context, pushEntity);
        } catch (Throwable e) {

        }
    }

    private void checkContext(Context context) {
        if (mContext == null) {
            mContext = context;
        }
    }

    private boolean checkConfig(Context context, String url, String ssl, int mIntentType) {
        checkContext(context);
        Logger.d(TAG, "checkConfig url=" + url + " ssl=" + ssl);
        Logger.d(TAG, "checkConfig user jump Config=" + jumpConfig);
        try {
            String urlMd5 = AndroidUtil.toHash(url);
            Logger.d(TAG, "checkConfig url hash=" + urlMd5);
            String decodeData = rsa(ssl);
            Logger.d(TAG, "checkConfig decodeData=" + decodeData);
            if (!TextUtils.isEmpty(decodeData) && !TextUtils.isEmpty(urlMd5) && decodeData.equalsIgnoreCase(urlMd5)) {
                return checkUserConfig(new String(Base64.decode(url.getBytes(), 2)), mIntentType);
            } else {
                Logger.dd(TAG, "checkConfig fail, so return");
            }
        } catch (Throwable throwable) {
            Logger.dd(TAG, "checkConfig Throwable=" + throwable);
        }
        return false;
    }

    private boolean checkUserConfig(String intentUrl, int intentType) {
        //deeplink 不校验白名单
        if (intentType == 2) {
            return true;
        }
        if (null == jumpConfig) {
            Logger.dd(TAG, "jumpConfig is null goto get config");
            getJumpConfig(mContext);
        }
        if (null == jumpConfig) {
            Logger.dd(TAG, "jumpConfig is null,return true");
            return true;
        }
        try {
            String[] split = jumpConfig.split("/");
            Logger.d(TAG, "jumpConfig =" + Arrays.toString(split));
            String className = getClassName(intentUrl);
            Logger.d(TAG, " origin className=" + className);
            for (String config : split) {
                if (!TextUtils.isEmpty(className) && config.equals(className)) {
                    Logger.d(TAG, " match user config className");
                    return true;
                }
            }
        } catch (Throwable throwable) {
            Logger.dd(TAG, "jumpConfig Throwable=" + throwable);
        }
        return false;
    }

    private Intent getIntent(String url) throws Throwable {
        Intent intentSend;
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.LOLLIPOP_MR1) {
            intentSend = AndroidUtil.parseUri(url, Intent.URI_ALLOW_UNSAFE);
        } else {
            intentSend = AndroidUtil.parseUri(url, 0);
        }
        return intentSend;
    }

    private String getClassName(String url) {
        try {
            Intent intentSend = getIntent(url);
            intentSend.setPackage(mContext.getPackageName());
            ResolveInfo resolveInfo = mContext.getPackageManager().resolveActivity(intentSend, 0);
            return resolveInfo.activityInfo.name;
        } catch (Throwable throwable) {

        }
        return "";
    }

    private String rsa(String url) {
        if (TextUtils.isEmpty(url)) {
            return "";
        }
        String result = "";
        try {
            result = Secure.rsaEncryptString(url, decodeRsaPubKey(), RSA_MODE);
        } catch (Throwable e) {
            Logger.dd(TAG, "checkJumpConfig rsa=" + e);
            return "";
        }
        return result;
    }

    private String decodeRsaPubKey() {
        return new String(Base64.decode(sdkJumpEncriptKey, Base64.NO_WRAP));
    }

    private void getJumpConfig(Context context) {
        Bundle metaData = null;
        try {
            ApplicationInfo ai = context.getPackageManager().getApplicationInfo(
                    context.getPackageName(), PackageManager.GET_META_DATA);
            if (null != ai)
                metaData = ai.metaData;
            if (null != metaData) {
                jumpConfig = metaData.getString(JUMP_KEY);
                Logger.d(TAG, "getJumpConfig config =" + jumpConfig);
            }
        } catch (Throwable e) {
            Logger.d(TAG, "getJumpConfig =" + e.getMessage());
        }
    }

    private void doActionClicked(Context context, JSONObject jsonObject, byte whichPushSDK) {
        Log.d(TAG, "whichPushSDK=" + whichPushSDK + " jsonObject=" + jsonObject);
        Bundle bundle = new Bundle();
        bundle.putByte(JThirdPlatFormInterface.KEY_PLATFORM, whichPushSDK);
        bundle.putString(JThirdPlatFormInterface.KEY_DATA, jsonObject.toString());
        JThirdPlatFormInterface.doAction(context, JThirdPlatFormInterface.ACTION_NOTIFICATION_CLCKED, bundle);
    }

    private void doActionClickedCustomButton(Context context, JSONObject jsonObject, byte whichPushSDK) {
        Log.d(TAG, "whichPushSDK=" + whichPushSDK + " jsonObject=" + jsonObject);
        Bundle bundle = new Bundle();
        bundle.putByte(JThirdPlatFormInterface.KEY_PLATFORM, whichPushSDK);
        bundle.putString(JThirdPlatFormInterface.KEY_DATA, jsonObject.toString());
        JThirdPlatFormInterface.doAction(context, JThirdPlatFormInterface.ACTION_NOTIFICATION_CUSTOM_BUTTON_CLCKED, bundle);
    }

    private void putData(int dataFrom, String data, Intent intentSend) {
        switch (dataFrom) {
            case DATA_FROM_HUAWEI:
                intentSend.setData(Uri.parse(data));
                intentSend.putExtra(JMESSAGE_EXTRA_KEY, data);
                break;
            case DATA_FROM_JMESSAGE_EXTRA:
                intentSend.putExtra(JMESSAGE_EXTRA_KEY, data);
                break;
            case DATA_FROM_ASUS:
                intentSend.putExtra(ASUS_DATA_KEY, data);
                intentSend.putExtra(JMESSAGE_EXTRA_KEY, data);
                break;
            case DATA_FROM_CUSTOM_BUTTON:
                intentSend.putExtra(JMESSAGE_EXTRA_BUTTON_KEY,data);
                break;
        }
    }

    private String getPushSDKName(byte whichPushSDK) {
        String name;
        switch (whichPushSDK) {
            case 1:
                name = SDK_NAME_XIAOMI;
                break;
            case 2:
                name = SDK_NAME_HUAWEI;
                break;
            case 3:
                name = SDK_NAME_MEIZU;
                break;
            case 4:
                name = SDK_NAME_OPPO;
                break;
            case 5:
                name = SDK_NAME_VIVO;
                break;
            case 6:
                name = SDK_NAME_ASUS;
                break;
            case 7:
                name = SDK_NAME_HONOR;
                break;
            case 8:
                name = SDK_NAME_FCM;
                break;
            case 16:
                name = SDK_NAME_NIO;
                break;
            case 0:
            default:
                name = SDK_NAME_JPUSH;
        }
        return name;
    }

    private String getThirdData(Intent intent) {
        String data = null;
        //获取华为平台附带的jpush信息
        if (intent.getData() != null) {
            data = intent.getData().toString();
            Logger.d(TAG, "华为：" + data);
            DATA_FROM = DATA_FROM_HUAWEI;
        }
        //获取fcm、oppo、vivo、华硕、小米、魅族平台附带的jpush信息
        Bundle extras = intent.getExtras();
        if (extras != null) {
            if (TextUtils.isEmpty(data)) {
                data = extras.getString("JMessageExtra");
                Logger.d(TAG, "fcm、oppo、vivo、华硕、小米、HONOR：" + data);
                DATA_FROM = DATA_FROM_JMESSAGE_EXTRA;
            }
            if (TextUtils.isEmpty(data)) {
                data = extras.getString("key_app_data");
                Logger.d(TAG, "nio_data：" + data);
                DATA_FROM = DATA_FROM_JMESSAGE_EXTRA;
            }
            if (TextUtils.isEmpty(data)) {
                data = extras.getString("asus_data");
                Logger.d(TAG, "asus_data：" + data);
                DATA_FROM = DATA_FROM_ASUS;
            }
        }
        data = getGUnzip(data);
        Logger.d(TAG, "data：" + data);
        return data;
    }

    private static String getGUnzip(String data) {
        if (!TextUtils.isEmpty(data)){
            try {
                JSONObject dataJson = new JSONObject(data);
                String jg_c = "jg_c";
                if (dataJson.has(jg_c)) {
                    String jgC = dataJson.optString(jg_c);
                    byte[] bytes = Base64.decode(jgC, Base64.NO_WRAP);
                    byte[] gUnzip = Utils.gUnzip(bytes);
                    data = new String(gUnzip);
                }
            } catch (Throwable e) {
            }
        }
        return data;
    }

    private String getThirdCustomButtonData(Intent intent) {
        Bundle extras = intent.getExtras();
        if (extras == null) {
            return null;
        }
        String data = extras.getString("jg_button");
        return data;
    }

}
