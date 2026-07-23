package cn.jpush.android.helper;

import static cn.jpush.android.briage.JPushActionConstants.MessageReceiver.KEY.MESSAGE_TYPE_ALIAS_RSP;
import static cn.jpush.android.briage.JPushActionConstants.MessageReceiver.KEY.MESSAGE_TYPE_PROS_RSP;
import static cn.jpush.android.briage.JPushActionConstants.MessageReceiver.KEY.MESSAGE_TYPE_TAG_RSP;

import android.app.Notification;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ComponentInfo;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.text.TextUtils;

import java.util.Locale;
import java.util.concurrent.LinkedBlockingDeque;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

import cn.jpush.android.api.CmdMessage;
import cn.jpush.android.api.CustomMessage;
import cn.jpush.android.api.JPushInterface;
import cn.jpush.android.api.JPushMessage;
import cn.jpush.android.api.NotificationCustomButton;
import cn.jpush.android.api.NotificationMessage;
import cn.jpush.android.briage.JPushActionConstants;
import cn.jpush.android.briage.JPushGobal;
import cn.jpush.android.cache.PushConfig;
import cn.jpush.android.local.JPushConstants;
import cn.jpush.android.message.MessageHelper;
import cn.jpush.android.message.PushEntity;
import cn.jpush.android.notification.NotificationHelper;
import cn.jpush.android.inapp.connect.InAppConnect;
import cn.jpush.android.service.JPushMessageReceiver;
import cn.jpush.android.tagalias.TagAliasOperator;
import cn.jpush.android.thirdpush.ThirdPushManager;
import cn.jpush.android.util.AndroidUtil;
import cn.jpush.android.util.FileUtils;
import cn.jpush.android.util.JRunnable;

public class JMessageReceiverHelper {
    private static final String TAG = "JMessageReceiverHelper";
    private static boolean onlyOne = false;
    private static JMessageReceiverHelper messageReceiverHelper;
    private Handler mainHandler;
    private ThreadPoolExecutor mThreadPoolExecutor;

    private JMessageReceiverHelper() {
        initThread();
        /*try {
            //message消息处理，HandlerThread -> Thread
            HandlerThread handlerThread = new HandlerThread("jg_thread_message_receiver");
            handlerThread.start();
            mainHandler = new Handler(handlerThread.getLooper());
        }catch (Throwable e){
            Logger.w(TAG,"create handler failed,error:"+e);
            mainHandler = new Handler();
        }*/
    }

    private void initThread() {
        mThreadPoolExecutor = new ThreadPoolExecutor(
                1, 1, 10L, TimeUnit.MILLISECONDS,
                new LinkedBlockingDeque<Runnable>());
        mThreadPoolExecutor.allowCoreThreadTimeOut(true);
    }

    private static final class SingleHolder {
        private static final JMessageReceiverHelper single = new JMessageReceiverHelper();
    }

    public static JMessageReceiverHelper getInstance() {
        return SingleHolder.single;
    }


    public void onReceive(Context context, JPushMessageReceiver jPushMessageReceiver, Intent intent) {
        //todo: 自定义消息 sendbroadcast, 主进程，线程中处理
        if (context == null) {
            return;
        }
        if (mThreadPoolExecutor == null || mThreadPoolExecutor.isShutdown()) {
            initThread();
        }
        mThreadPoolExecutor.execute(new MessageReceiverRunable(context.getApplicationContext(), jPushMessageReceiver, intent));
    }

    //兼容旧版本发送广播给自定义的receiver
    public static void sendBroadCastToApp(Context context, NotificationMessage notificationMessage, String action) {
        if (context == null || notificationMessage == null || TextUtils.isEmpty(action)) {
            Logger.dd(TAG, "Send broad cast to app failed,the params are incorrect!");
            return;
        }
        Intent intent = new Intent(action);
//        try{
//            //未配置action则直接启动主页
//            if(action.equals(JPushInterface.ACTION_NOTIFICATION_OPENED)){
//                List<String> receiverNames = AndroidUtil.getReceiverNames(context, intent, notificationMessage.appId + JPushInterface.PUSH_MESSAGE_PERMISSION_POSTFIX);
//                if(receiverNames==null||receiverNames.isEmpty()){
//                    Logger.dd(TAG,"not found receiver by action:"+JPushInterface.ACTION_NOTIFICATION_OPENED+",will start main activity");
//                    AndroidUtil.startMainActivity(context);
//                    return;
//                }
//            }
//        }catch (Throwable throwable){
//
//        }

        try {
            // send push_received broadcast
            Logger.dd(TAG, "Send push received broadcast to developer defined receiver");
            Bundle extras = new Bundle();
            extras.putString(JPushInterface.EXTRA_MSG_ID, notificationMessage.msgId);
            extras.putInt(JPushInterface.EXTRA_NOTIFICATION_ID, notificationMessage.notificationId);
            extras.putString(JPushInterface.EXTRA_ALERT, notificationMessage.notificationContent);
            extras.putString(JPushInterface.EXTRA_ALERT_TYPE, notificationMessage.notificationAlertType + "");
            if (!TextUtils.isEmpty(notificationMessage.notificationTitle)) {
                extras.putString(JPushInterface.EXTRA_NOTIFICATION_TITLE, notificationMessage.notificationTitle);
            }
//            if (!TextUtils.isEmpty(notificationMessage.deeplink)) {
//                extras.put(JPushInterface.EXTRA_NOTIFICATION_URL, notificationMessage.deeplink);
//            }
            if (!TextUtils.isEmpty(notificationMessage.notificationExtras)) {
                extras.putString(JPushInterface.EXTRA_EXTRA, notificationMessage.notificationExtras);
            }
            if (notificationMessage.notificationStyle == PushEntity.NOTI_STYLE_BIG_TEXT && !TextUtils.isEmpty(notificationMessage.notificationBigText)) {
                extras.putString(JPushInterface.EXTRA_BIG_TEXT, notificationMessage.notificationBigText);
            } else if (notificationMessage.notificationStyle == PushEntity.NOTI_STYLE_INBOX && !TextUtils.isEmpty(notificationMessage.notificationInbox)) {
                extras.putString(JPushInterface.EXTRA_INBOX, notificationMessage.notificationInbox);
            } else if ((notificationMessage.notificationStyle == PushEntity.NOTI_STYLE_BIG_PICTURE) && !TextUtils.isEmpty(notificationMessage.notificationBigPicPath)) {
                extras.putString(JPushInterface.EXTRA_BIG_PIC_PATH, notificationMessage.notificationBigPicPath);
            } else {
                // default notification style.
            }
            if (!(notificationMessage.notificationPriority == Notification.PRIORITY_DEFAULT)) {
                extras.putString(JPushInterface.EXTRA_NOTI_PRIORITY, notificationMessage.notificationPriority + "");
            }
            if (!TextUtils.isEmpty(notificationMessage.notificationCategory)) {
                extras.putString(JPushInterface.EXTRA_NOTI_CATEGORY, notificationMessage.notificationCategory);
            }
            if (!TextUtils.isEmpty(notificationMessage.notificationSmallIcon)) {
                extras.putString(JPushInterface.EXTRA_NOTIFICATION_SMALL_ICON, notificationMessage.notificationSmallIcon);
            }
            if (!TextUtils.isEmpty(notificationMessage.notificationLargeIcon)) {
                extras.putString(JPushInterface.EXTRA_NOTIFICATION_LARGET_ICON, notificationMessage.notificationLargeIcon);
            }

            if (!TextUtils.isEmpty(notificationMessage.developerArg0)) {
                intent.putExtra(JPushInterface.EXTRA_NOTIFICATION_DEVELOPER_ARG0, notificationMessage.developerArg0);
            }
            if (notificationMessage.isRichPush) {
                if (notificationMessage.richType != PushEntity.RICH_TYPE_NONE && notificationMessage.richType != PushEntity.RICH_TYPE_URL) {
                    if (notificationMessage._webPagePath != null && notificationMessage._webPagePath.startsWith("file://")) {
                        notificationMessage._webPagePath = notificationMessage._webPagePath.replaceFirst("file://", "");
                        intent.putExtra(JPushInterface.EXTRA_RICHPUSH_HTML_PATH, notificationMessage._webPagePath);
                    }
                }
                if (null != notificationMessage.showResourceList && notificationMessage.showResourceList.size() > 0) {
                    StringBuilder htmlRes = new StringBuilder();
                    String resPath = FileUtils.getDirectoryRichPush(context, notificationMessage.msgId);
                    for (String s : notificationMessage.showResourceList) {
                        if (s.startsWith(JPushGobal.HTTP_PRE))
                            s = FileUtils.getFileNameFromUrl(s, false); // img is a url, it should be substring.
                        if (TextUtils.isEmpty(htmlRes.toString())) {
                            htmlRes.append(resPath).append(s);
                        } else {
                            htmlRes.append(",").append(resPath).append(s);
                        }

                    }
                    intent.putExtra(JPushInterface.EXTRA_RICHPUSH_HTML_RES, htmlRes.toString());
                }

            }

            intent.putExtras(extras);
            intent.addCategory(notificationMessage.appId);
            intent.setPackage(context.getPackageName());
            context.sendBroadcast(intent, notificationMessage.appId + JPushInterface.PUSH_MESSAGE_PERMISSION_POSTFIX);
        } catch (Throwable e) {
            Logger.ww(TAG, "sendNotificationReceivedBroadcast error:" + e.getMessage());
            AndroidUtil.tryAgainSendBroadcast(context, intent, notificationMessage.appId + JPushInterface.PUSH_MESSAGE_PERMISSION_POSTFIX);
        }


    }

    public static void selectSendMethod(Context context, Intent intent) {
        try {
            if (context == null) {
                return;
            }
            String packageName = context.getPackageName();
            if (JPushConstants.isForeGround == JPushConstants.FORE_GROUND) {
                Logger.d(TAG, "foreground no need provider,use sendBroadcast");
                context.sendBroadcast(intent, packageName + JPushInterface.PUSH_MESSAGE_PERMISSION_POSTFIX);
            } else {
                if (isSupportProvider(context)) {
                    Logger.d(TAG, "send by provider intent=" + intent);
                    String authorities = packageName + ".jiguang.InitProvider";
                    String providerUriString = "content://" + authorities + "/";
                    context.getContentResolver().call(Uri.parse(providerUriString), "null", "null", AndroidUtil.intentToBundle(intent));
                } else {
                    Logger.d(TAG, "no support provider ,use sendBroadcast");
                    context.sendBroadcast(intent, packageName + JPushInterface.PUSH_MESSAGE_PERMISSION_POSTFIX);
                }
            }
        } catch (Throwable t) {
            Logger.d(TAG, "send Throwable: " + t);

        }
    }

    private static Boolean isSupportProvider;

    private static boolean isSupportProvider(Context context) {
        try {
            if (JPushGobal.JCORE_SDK_VERSION_CODE < 470) {
                Logger.d(TAG, "jcore < 470");
                return false;
            }
            if (isSupportProvider != null) {
                return isSupportProvider;
            }
            ComponentInfo componentInfo = AndroidUtil.getComponentInfo(context, context.getPackageName(), Class.forName("cn.jpush.android.service.InitProvider"));
            if (componentInfo != null) {
                isSupportProvider = context.getPackageName().equals(componentInfo.processName);
                Logger.d(TAG, "isSupportProvider info=" + isSupportProvider);
            } else {
                Logger.d(TAG, "ComponentInfo is null");
                isSupportProvider = false;
            }
        } catch (Throwable throwable) {
            isSupportProvider = false;
            Logger.d(TAG, "throwable=" + throwable);
        }
        return isSupportProvider;
    }

    public static void sendCustomMessageToApp(Context context, CustomMessage customMessage) {
        if (context == null || customMessage == null) {
            Logger.dd(TAG, "Send custom message to app failed, param is invalid!");
            return;
        }

        Logger.dd(TAG, "not found user push message,use old action to user");
        Intent msgIntent = new Intent(JPushInterface.ACTION_MESSAGE_RECEIVED);
        msgIntent.putExtra(JPushInterface.EXTRA_APP_KEY, customMessage.senderId);
        msgIntent.putExtra(JPushInterface.EXTRA_MESSAGE, customMessage.message);
        msgIntent.putExtra(JPushInterface.EXTRA_CONTENT_TYPE, customMessage.contentType);
        msgIntent.putExtra(JPushInterface.EXTRA_TITLE, customMessage.title);
        msgIntent.putExtra(JPushInterface.EXTRA_EXTRA, customMessage.extra);
        msgIntent.putExtra(JPushInterface.EXTRA_MSG_ID, customMessage.messageId);
        if (JPushConstants.SDK_VERSION_CODE >= 387) {
            //jpush 387 才有该平台类型字段
            msgIntent.putExtra(JPushInterface.EXTRA_TYPE_PLATFORM, customMessage.platform);
        }
        msgIntent.addCategory(customMessage.appId);
        msgIntent.setPackage(context.getPackageName());
        context.sendBroadcast(msgIntent, String.format(Locale.ENGLISH, "%s" + JPushInterface.PUSH_MESSAGE_PERMISSION_POSTFIX, customMessage.appId));
        Logger.i(TAG, "Send broadcast to app: " + String.format(Locale.ENGLISH, "%s" + JPushInterface.PUSH_MESSAGE_PERMISSION_POSTFIX, customMessage.appId));


    }

    public static void sendMultiActionToApp(Context context, Intent intent) {
        //兼容旧版本multiAction
        try {
            Logger.i(TAG, "Click notification action with extra: " +
                    intent.getExtras().getString(JPushInterface.EXTRA_NOTIFICATION_ACTION_EXTRA));
            Intent clickIntent = new Intent(JPushInterface.ACTION_NOTIFICATION_CLICK_ACTION);
            clickIntent.putExtras(intent.getExtras());
            clickIntent.addCategory(context.getPackageName());
            clickIntent.setPackage(context.getPackageName());
            context.sendBroadcast(clickIntent, context.getPackageName() + JPushInterface.PUSH_MESSAGE_PERMISSION_POSTFIX);
        } catch (Throwable e) {
            Logger.ww(TAG, "Click notification sendBroadcast :" + e.getMessage());
        }
    }

    private class MessageReceiverRunable extends JRunnable {
        private Context context;
        private JPushMessageReceiver jPushMessageReceiver;
        private Intent intent;

        public MessageReceiverRunable(Context context, JPushMessageReceiver jPushMessageReceiver, Intent intent) {
            this.context = context;
            this.jPushMessageReceiver = jPushMessageReceiver;
            this.intent = intent;
            this.mName = "JMessageReceiverHelper#MessageReceiverRunable";
        }

        @Override
        public void JRun() {
            dealMessage(context, jPushMessageReceiver, intent);
            ThirdPushManager.getInstance().dealMessage(context, intent);
        }
    }

    public static void dealMessage(Context context, JPushMessageReceiver jPushMessageReceiver, Intent intent) {
        try {
            if (intent == null) {
                Logger.w(TAG, "intent  was null");
                return;
            }
            if (jPushMessageReceiver == null) {
                jPushMessageReceiver = JPushConstants.getPushMessageReceiver(context);
                if (jPushMessageReceiver == null) {
                    Logger.w(TAG, "jPushMessageReceiver  was null");
                    return;
                }
            }
            String action = intent.getAction();
            Logger.d(TAG, "do receiver action :" + action);
            if (action == null) {
                Logger.w(TAG, "Unexpected error, action is null");
                return;
            }
            if (action.equals(JPushActionConstants.MessageReceiver.TAG_ALIAS_MESSAGE)) {
                int messageType = intent.getIntExtra(JPushActionConstants.MessageReceiver.KEY.KEY_PARAM_MESSAGE_TYPE, -1);
                JPushMessage jPushMessage = null;
                if (MESSAGE_TYPE_TAG_RSP == messageType || MESSAGE_TYPE_ALIAS_RSP == messageType || MESSAGE_TYPE_PROS_RSP == messageType) {
                    jPushMessage = TagAliasOperator.getInstance().parseTagAliasResponse2JPushMessage(context, intent);
                }
                Logger.d(TAG, "messageType:" + messageType + ",jPushMessage:" + jPushMessage);
                if (jPushMessage == null) {
                    Logger.w(TAG, "parse tagalias message failed");
                    return;
                }
                if (messageType == MESSAGE_TYPE_TAG_RSP) {
                    if (jPushMessage.isTagCheckOperator()) {
                        jPushMessageReceiver.onCheckTagOperatorResult(context, jPushMessage);
                    } else {
                        jPushMessageReceiver.onTagOperatorResult(context, jPushMessage);
                    }
                } else if (messageType == JPushActionConstants.MessageReceiver.KEY.MESSAGE_TYPE_ALIAS_RSP) {
                    jPushMessageReceiver.onAliasOperatorResult(context, jPushMessage);
                } else if (messageType == MESSAGE_TYPE_PROS_RSP) {
                    jPushMessageReceiver.onPropertyOperatorResult(context, jPushMessage);
                } else {
                    Logger.w(TAG, "unsupport message type");
                }
            } else if (action.equals(JPushActionConstants.MessageReceiver.MOBILE_RESULT)) {
                JPushMessage jPushMessage = MobileNumberHelper.getInstance().parseMobileNumberResponse2JPushMessage(context, intent);
                jPushMessageReceiver.onMobileNumberOperatorResult(context, jPushMessage);
            } else if (action.equals(AndroidUtil.getPkgAction(context, JPushActionConstants.MessageReceiver.CUSTOM_MESSAGE))) {
                CustomMessage customMessage = MessageHelper.parseCustomMessage(intent);
                jPushMessageReceiver.onMessage(context, customMessage);
            } else if (action.equals(AndroidUtil.getPkgAction(context, JPushActionConstants.MessageReceiver.CMD_MESSAGE))) {
                callCmdMessage(jPushMessageReceiver, context, intent);
            } else if (action.equals(JPushActionConstants.Notification.ACTION_NOTIFICATION_ARRIVED)) {
                NotificationMessage notificationMessage = NotificationHelper.parseMessageFromIntent(context, intent);
                jPushMessageReceiver.onNotifyMessageArrived(context, notificationMessage);

            } else if (action.equals(JPushActionConstants.Notification.ACTION_NOTIFICATION_UN_SHOW)) {
                try {
                    //358新增的action。老版本如果收到此action
                    NotificationMessage notificationMessage = NotificationHelper.parseMessageFromIntent(context, intent);
                    jPushMessageReceiver.onNotifyMessageUnShow(context, notificationMessage);
                } catch (Throwable throwable) {

                }

            } else if (action.equals(JPushActionConstants.Notification.ACTION_NOTIFICATION_OPENED)) {
                NotificationMessage notificationMessage = NotificationHelper.parseMessageFromIntent(context, intent);
                jPushMessageReceiver.onNotifyMessageOpened(context, notificationMessage);

            } else if (action.equals(JPushActionConstants.Notification.ACTION_NOTIFICATION_OPENED_CUSTOM_BUTTON)) {
                // 从Intent中获取自定义按钮数据
                PushEntity.CustomButton customButton = NotificationHelper.parseCustomButtonFromIntent(context, intent);
                if (customButton != null) {
                    // 使用构造方法创建NotificationCustomButton
                    NotificationCustomButton notificationCustomButton = new NotificationCustomButton(customButton.msgId, customButton.platform, customButton.name, customButton.actionType, customButton.action, customButton.data);
                    jPushMessageReceiver.onNotifyButtonClick(context, notificationCustomButton);
                } else {
                    Logger.ee(TAG, "CustomButton is null");
                }

            } else if (action.equals(JPushActionConstants.Notification.ACTION_NOTIFICATION_DISMISS)) {
                NotificationMessage notificationMessage = NotificationHelper.parseMessageFromIntent(context, intent);
                jPushMessageReceiver.onNotifyMessageDismiss(context, notificationMessage);

            } else if (action.equals(JPushActionConstants.NotifyInApp.Action.ACTION_IN_APP_MSG_SHOW)) {
                NotificationMessage notificationMessage = NotificationHelper.parseMessageFromIntent(context, intent);
                jPushMessageReceiver.onInAppMessageShow(context, notificationMessage);
            } else if (action.equals(JPushActionConstants.NotifyInApp.Action.ACTION_IN_APP_MSG_CLICK)) {
                NotificationMessage notificationMessage = NotificationHelper.parseMessageFromIntent(context, intent);
                jPushMessageReceiver.onInAppMessageClick(context, notificationMessage);

            } else if (JPushInterface.ACTION_NOTIFICATION_CLICK_ACTION_PROXY.equals(intent.getAction())) {
                Intent clickIntent = new Intent(JPushInterface.ACTION_NOTIFICATION_CLICK_ACTION);
                if (intent.getExtras() != null) {
                    clickIntent.putExtras(intent.getExtras());
                }
                jPushMessageReceiver.onMultiActionClicked(context, clickIntent);
            } else if (JPushActionConstants.MessageReceiver.ON_NOTIFICATION_SETTINGS_CHECK.equals(action)) {
                boolean isOn = intent.getBooleanExtra(JPushActionConstants.MessageReceiver.KEY.IS_ON, false);
                int source = intent.getIntExtra(JPushActionConstants.MessageReceiver.KEY.SOURCE, 0);
                jPushMessageReceiver.onNotificationSettingsCheck(context, isOn, source);
            } else if (JPushActionConstants.GEO_MESSAGE.ACTION_GEO_RECEIVED.equals(action)) {
                String geos = intent.getStringExtra(JPushActionConstants.GEO_MESSAGE.KEY.GEO);
                if (TextUtils.isEmpty(geos)) {
                    geos = "";//空字符串也回调，表示不再支持回调类型围栏
                }
                jPushMessageReceiver.onGeofenceReceived(context, geos);
            } else if (JPushActionConstants.GEO_MESSAGE.ACTION_GEO_REGION.equals(action)) {
                String geo = intent.getStringExtra(JPushActionConstants.GEO_MESSAGE.KEY.GEO);
                double lat = intent.getDoubleExtra(JPushActionConstants.GEO_MESSAGE.KEY.LAT, 200);
                double lng = intent.getDoubleExtra(JPushActionConstants.GEO_MESSAGE.KEY.LNG, 200);
                jPushMessageReceiver.onGeofenceRegion(context, geo, lng, lat);
            } else if (JPushActionConstants.NotifyInApp.Action.MESSAGE_ARRIVED.equals(action)) {
                //通知转inapp消息同步到主进程
                PushEntity entity = NotificationHelper.parsePushEntityFromIntent(context, intent);
                Logger.d(TAG, "notify inapp received by receiver");
                if (null != entity) {
                    InAppConnect.getInstance().receiveOnMainProcess(context, entity, InAppConnect.WHAT_INAPP_INFLATE);
                }
            } else if (JPushActionConstants.NotifyInApp.Action.CHECK_CAN_SHOW_MESSAGE.equals(action)) {
                PushEntity entity = NotificationHelper.parsePushEntityFromIntent(context, intent);
                if (null != entity) {
                    InAppConnect.getInstance().receiveOnMainProcess(context, entity, InAppConnect.WAHT_CHECK_CAN_SHOW_MESSAGE);
                }
            } else if (JPushActionConstants.NotifyInApp.Action.HANDLE_MESSAGE_FAILED.equals(action)) {
                PushEntity entity = NotificationHelper.parsePushEntityFromIntent(context, intent);
                if (null != entity) {
                    InAppConnect.getInstance().receiveOnMainProcess(context, entity, InAppConnect.WAHT_HANDLE_MESSAGE_FAILED);
                }
            } else if (JPushActionConstants.NotifyInApp.Action.MESSAGE_CANCEL.equals(action)) {
                //收到通知转inapp消息撤销命令
                PushEntity entity = NotificationHelper.parsePushEntityFromIntent(context, intent);
                if (null != entity) {
                    InAppConnect.getInstance().receiveOnMainProcess(context, entity, InAppConnect.WHAT_INAPP_CANCEL);
                }
                Logger.dd(TAG, "notify inapp cancel cmd, cancel messageId: " + (entity == null ? "" : entity.messageId));
            } else {
                Logger.d(TAG, "unsupport action type, action: " + action);
            }
        } catch (Throwable throwable) {
            Logger.ww(TAG, "MessageReceiver run failed:" + throwable.getMessage());
        }
    }

    public static void callCmdMessage(JPushMessageReceiver jPushMessageReceiver, Context context, Intent intent) {
        try {
            int code = intent.getIntExtra(JPushActionConstants.MessageReceiver.KEY.CODE, -2);
            int cmd = intent.getIntExtra(JPushActionConstants.MessageReceiver.KEY.CMD, -2);
            String message = intent.getStringExtra(JPushActionConstants.MessageReceiver.KEY.MESSAGE);
            Logger.d(TAG, "[callCmdMessage] code:" + code + ",cmd:" + cmd + ",message:" + message);
            Bundle bundle = intent.getExtras();
            if (cmd == -1) {
                AddCallBackHelper.onConnected(context, false);
                jPushMessageReceiver.onConnected(context, false);
            } else if (cmd == 0) {
                if (code == 0) {
                    AddCallBackHelper.onRegister(context, message);
                    jPushMessageReceiver.onRegister(context, message);
                } else {
                    AddCallBackHelper.onRegister(context, "");
                    CmdMessage cmdMessage = new CmdMessage(cmd, code, message, bundle);
                    jPushMessageReceiver.onCommandResult(context, cmdMessage);
                }
            } else if (cmd == 1) {
                AddCallBackHelper.onConnected(context, true);
                jPushMessageReceiver.onConnected(context, true);
                if (!onlyOne) {
                    onlyOne = true;
                    Bundle onlyOneBundle = new Bundle();
                    onlyOneBundle.putInt(JPushActionConstants.MessageReceiver.KEY.CMD, JPushActionConstants.Notification.CMD_LOGIN_CALLBACK_ONLY_ONCE);
                    onlyOneBundle.putInt(JPushActionConstants.MessageReceiver.KEY.CODE, 0);
                    onlyOneBundle.putString(JPushActionConstants.MessageReceiver.KEY.MESSAGE, "success");
                    CmdMessage cmdMessage = new CmdMessage(JPushActionConstants.Notification.CMD_LOGIN_CALLBACK_ONLY_ONCE, 0, message, onlyOneBundle);
                    jPushMessageReceiver.onCommandResult(context, cmdMessage);
                }
            } else {
                switch (cmd) {
                    case JPushActionConstants.Notification.CMD_SSP_APP_NOT_INSTALL_RECEIVER:
                    case JPushActionConstants.Notification.CMD_SSP_BLACK_DEVICE:
                    case JPushActionConstants.Notification.CMD_CALL_BACK:
                    case JPushActionConstants.Notification.CMD_SSP_JUMP:
                    case JPushActionConstants.Notification.CMD_SSP_RECEIVER:
                    case JPushActionConstants.Notification.CMD_SSP_APP_NOT_INSTALL:
                    case JPushActionConstants.Notification.CMD_CHECK_CONNECTION:
                    case JPushActionConstants.Notification.CMD_CHECK_REGISTION_ID:
                    case JPushActionConstants.Notification.CMD_CHECK_STOP_STATE:
                    case JPushActionConstants.Notification.CMD_SET_RESUME:
                    case JPushActionConstants.Notification.CMD_SET_STOP:
                    case JPushActionConstants.Notification.CMD_GET_APP_LIST:
                        CmdMessage cmdMessage = new CmdMessage(cmd, code, message, bundle);
                        jPushMessageReceiver.onCommandResult(context, cmdMessage);
                        break;
                    case JPushActionConstants.Notification.CMD_UPS_REGISTER:
                        break;
//                    case JPushActionConstants.Notification.CMD_TCP_STATE:
//                        Logger.d("debug_110","CMD_TCP_STATE code="+code);
//                        boolean state = code == 0;
//                        PushConfig.setTcpState(context, state);
//                        JPushStatusUtils.setTcpState(context, state);
//                        break;
                    default:
                        Logger.dd(TAG, "unkown cmd:" + cmd);
                        break;
                }
            }
        } catch (Throwable throwable) {
            Logger.e(TAG, "callCmdMessage failed:" + throwable.getMessage());
        }
    }
}
