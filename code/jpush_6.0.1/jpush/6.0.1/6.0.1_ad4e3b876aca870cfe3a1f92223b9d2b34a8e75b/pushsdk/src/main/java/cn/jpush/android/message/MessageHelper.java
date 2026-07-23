package cn.jpush.android.message;

import android.content.Context;
import android.content.Intent;
import android.text.TextUtils;

import org.json.JSONObject;

import java.io.LineNumberReader;
import java.io.StringReader;
import java.util.Locale;

import cn.jpush.android.api.CustomMessage;
import cn.jpush.android.api.JPushInterface;
import cn.jpush.android.briage.JPushActionConstants;
import cn.jpush.android.briage.JPushGobal;
import cn.jpush.android.cache.PushConfig;
import cn.jpush.android.geo.Geofence;
import cn.jpush.android.geo.GeofenceManager;
import cn.jpush.android.helper.JCoreHelper;
import cn.jpush.android.helper.JMessageReceiverHelper;
import cn.jpush.android.helper.JPushReportHelper;
import cn.jpush.android.helper.Logger;
import cn.jpush.android.helper.ReportStateCode;
import cn.jpush.android.local.JPushConstants;
import cn.jpush.android.notification.NotificationHelper;
import cn.jpush.android.notification.NotificationRecords;
import cn.jpush.android.inapp.connect.InAppConnect;
import cn.jpush.android.proto.JPushCommands;
import cn.jpush.android.proto.JPushPackageInfoUtils;
import cn.jpush.android.proto.MessagePush;
import cn.jpush.android.tagalias.TagAliasHelper;
import cn.jpush.android.util.AndroidUtil;

import static cn.jpush.android.briage.JPushActionConstants.TAGALIAS.PROTO_TYPE_DEFAULT;

public class MessageHelper {
    private static final String TAG = "MessageHelper";
    public static final byte MSG_TYPE_MESSAGE = 0;
    public static final byte MSG_TYPE_JSON = 2;
    private static final byte MSG_TYPE_DEEP_LINK = 101;
    private static final byte MSG_TYPE_GEOFENCE = 100;
    public static final byte MSG_TYPE_NOTIFY_IN_APP_ONLY = 103;//通知转in app消息（仅有in app,通知走厂商）
    public static final byte MSG_TYPE_NOTIFY_IN_APP_BOTH = 104;//通知转in app消息（通知+in app）
    public static final byte MSG_TYPE_IN_APP = 115;//in app消息
    public static final int MSG_TYPE_TAGALIAS_RESPONSE = 20;

    public static final int MESSAGE_TYPE_NOTIFICATION = 0x01;
    private static final int MESSAGE_TYPE_MESSAGE = 0x02;
    private static final int MESSAGE_TYPE_BOTH = 0x03;
    private static final int NOTIFICATION = 1;
    private static final int NOTIFICATION_AND_MESSAGE = 3;
    private static final int NOTIFICATION_AND_INAPP = 5;
    private static final int INAPP = 32;

    //轻推送标识
    public static final String FLAG_SSP = "ssp";

    public static void doMessage(Context context, MessagePush push) {
        String jData = PushEntity.getJDataFromMsg(push.getMsgContent());
        reportReceived(context, push.getMsgType(), push.getMsgId(), push.getRid(), jData);
        long msgId = push.getMsgId();
        int msgType = push.getMsgType();
        String msgContent = push.getMsgContent();
        Logger.d(TAG, "msgType = " + msgType + ", msgId = " + msgId + ", jdata = " + jData);
        Logger.v(TAG, "msgContent: \n" + msgContent);
        Logger.d(TAG, "msgContent size:" + msgContent.getBytes().length);

        // 在下发消息的第一行：AppKey。共享通道时可转发给相应的应用，接收的应用做校验。
        String senderId = null;

        // 在下发消息的第二行：Android Package name。共享通道时可用于转发到相应的应用去。
        String appId = null;

        // 暂时未校验，下发消息的 appKey/packageName 是否与当前应用匹配。

        LineNumberReader reader = new LineNumberReader(new StringReader(msgContent));
        String msgIdString = push.getMsgId() + "";
        try {
            appId = reader.readLine();
            senderId = reader.readLine();
            if (appId == null) {
                Logger.e(TAG, "NO appId");
                JPushReportHelper.reportMsgResult(msgIdString, ReportStateCode.RESULT_TYPE_PUSH_ERROR_APP_ID_NULL, context);
                return;
            }
            if (senderId == null) {
                Logger.e(TAG, "NO senderId");
                JPushReportHelper.reportMsgResult(msgIdString, ReportStateCode.RESULT_TYPE_PUSH_ERROR_SENDER_ID_NULL, context);
                return;
            }
            int priorSize = appId.length() + senderId.length() + 2;
            if (msgContent.length() > priorSize + 1) {
                msgContent = msgContent.substring(priorSize);
            } else {
                Logger.d(TAG, "No msgContent");
                JPushReportHelper.reportMsgResult(msgIdString, ReportStateCode.RESULT_TYPE_PUSH_ERROR_MSG_CONTENT_EMPTY, context);
                return;
            }
            if (!senderId.equals(JCoreHelper.getAppKey(context))) {
                Logger.e(TAG, "msg senderId is not mine appkey,senderId:" + senderId + ",appkey:" + JCoreHelper.getAppKey(context));
                JPushReportHelper.reportMsgResult(msgIdString, ReportStateCode.RESULT_TYPE_PUSH_ERROR_SENDER_ID_MISMATCH, context);
                return;
            }
            Logger.v(TAG, "Message Fields - appId:" + appId
                    + ", senderId:" + senderId + ", msgContent:" + msgContent
                    + ", contentLen: " + msgContent.length());

            switch (msgType) {
                case MSG_TYPE_MESSAGE:
                case MSG_TYPE_JSON:
                case MSG_TYPE_GEOFENCE:
                case MSG_TYPE_DEEP_LINK:
                case MSG_TYPE_NOTIFY_IN_APP_ONLY://通知转inapp
                case MSG_TYPE_NOTIFY_IN_APP_BOTH:
                case MSG_TYPE_IN_APP:
                    processMessage(context, msgType, msgContent, appId, senderId, msgId, JPushActionConstants.ThirdPush.PLATFORM_UNKNOW);
                    break;
                case MSG_TYPE_TAGALIAS_RESPONSE:
                    TagAliasHelper.onRecvTagAliasCallBack(context, msgContent, PROTO_TYPE_DEFAULT, -1, -1);
                    break;
                default:
                    Logger.d(TAG, "unknown msg type, type: " + msgType);
                    break;
            }
        } catch (Throwable e) {
            Logger.e(TAG, "Parse msgContent failed", e);
            JPushReportHelper.reportMsgResult(msgIdString, ReportStateCode.RESULT_TYPE_PUSH_ERROR_PARSE_MESSAGE_CONTENT_EXCEPTION, context);
        }
    }

    public static void processMessage(Context context,
                                      int msgType, String message, String app, String sender, long msgId, byte plateform) {
        if (!app.equals(context.getPackageName())) {
            Logger.e(TAG, "msg appId is not mine pkgname,appid:" + app + ",pkgname:" + context.getPackageName());
            JPushReportHelper.reportMsgResult(msgId+"", ReportStateCode.RESULT_TYPE_PUSH_ERROR_APP_ID_MISMATCH, context);
            return;
        }
        Logger.d(TAG, "action:receivedPushMessage msgId = " + msgId);
        PushEntity pushEntity = PushEntity.parseEntity(message, app, sender, msgId);
        if (null == pushEntity) {
            JPushReportHelper.reportMsgResult(msgId+"", ReportStateCode.RESULT_TYPE_PUSH_ERROR_PUSH_ENTITY_NULL, context);
            return;
        }
        pushEntity.msgType=msgType;
        //推送sdk不处理ssp通知
        if (isSspNotification(msgType, pushEntity)) {
            Logger.d(TAG, "ssp notification, msgType: " + msgType);
            JPushReportHelper.reportMsgResult(msgId+"", ReportStateCode.RESULT_TYPE_PUSH_ERROR_SSP_NOTIFICATION, context);
            return;
        }
        if (MsgQueueUtils.isDuplicatedMsg(context, pushEntity.getEntityKey())) {
            JPushReportHelper.reportMsgResult(msgId+"", ReportStateCode.RESULT_TYPE_PUSH_ERROR_DUPLICATED_MSG, context);
            return;
        }
        if (NotificationRecords.isAlreadyCancel(context, pushEntity.messageId, pushEntity.overrideMessageId,msgType)) {   //是否不久前撤销过
            JPushReportHelper.reportMsgResult(msgId+"", ReportStateCode.RESULT_TYPE_PUSH_ERROR_MSG_ALREADY_CANCELED, context);
            return;
        }
        if (plateform != JPushActionConstants.ThirdPush.PLATFORM_UNKNOW) {
            pushEntity.platform = plateform;
        }
        pushEntity.msgType = msgType;
        Geofence geofence = parseGeo(pushEntity);
        //是否是地理围栏消息
        if (geofence != null && !TextUtils.isEmpty(geofence.geofenceid)) {
            GeofenceManager.getInstance().recvGeofence(geofence);  //推送下来的是全量信息，可以创建新的
            return;
        }
            //特别处理inapp消息
        if (msgType == MSG_TYPE_IN_APP) {
            InAppConnect.getInstance().processOnRemoteProcess(context, PushEntity.parseInApp(pushEntity), pushEntity.messageId);
        } else {
            // 处理通知转inapp消息
            if (isNotifyInAppMessage(msgType)) {
                if (shouldProcessAsInApp(msgType, context)) {
                    processNotifyInAppMessage(context, pushEntity, msgType);
                    JPushReportHelper.reportMsgResult(msgId+"", ReportStateCode.RESULT_TYPE_PUSH_ERROR_NOTIFY_IN_APP_MESSAGE, context);
                    return;
                }
            }

            processPushEntity(context, pushEntity);
        }
    }

    /**
     * 判断是否为通知转inapp消息类型
     *
     * @param msgType 消息类型
     * @return true if 是通知转inapp消息
     */
    private static boolean isNotifyInAppMessage(int msgType) {
        return msgType == MSG_TYPE_NOTIFY_IN_APP_BOTH || msgType == MSG_TYPE_NOTIFY_IN_APP_ONLY;
    }

    /**
     * 判断是否应该作为inapp消息处理
     *
     * @param msgType 消息类型
     * @param context 上下文
     * @return true if 应该作为inapp处理
     */
    private static boolean shouldProcessAsInApp(int msgType, Context context) {
        if (msgType == MSG_TYPE_NOTIFY_IN_APP_BOTH) {
            // BOTH类型需要检查通知是否开启，如果通知关闭则转为inapp
            return NotificationHelper.ON != NotificationHelper.isNotificationEnabled(context);
        } else if (msgType == MSG_TYPE_NOTIFY_IN_APP_ONLY) {
            // ONLY类型直接转为inapp
            return true;
        }
        return false;
    }

    /**
     * 处理通知转inapp消息
     *
     * @param context 上下文
     * @param pushEntity 推送实体
     * @param msgType 消息类型
     */
    private static void processNotifyInAppMessage(Context context, PushEntity pushEntity, int msgType) {
        PushEntity notifyInAppEntity = PushEntity.parseNotifyInApp(context, pushEntity);
        if (notifyInAppEntity != null) {
            Logger.dd(TAG, "msgType:" + msgType + " inapp message received");
            // 设置消息类型
            notifyInAppEntity.msgType = msgType;
            notifyInAppEntity.notifyInAppMsgType = msgType;
            
            // 处理inapp消息
            InAppConnect.getInstance().processOnRemoteProcess(context, pushEntity, pushEntity.messageId);
        } else {
            Logger.ee(TAG, "msgType:" + msgType + " inapp message pushEntity: "+ pushEntity);
        }
    }

    /**
     * 是否为轻推送通知，同时满足： msgType=0且source='ssp'
     *
     * @param entity
     * @return
     */
    public static boolean isSspNotification(int msgType, PushEntity entity) {
        if (null == entity) return false;
        if (msgType != MSG_TYPE_MESSAGE) return false;

        String source = "";
        try {
            JSONObject jsonObject = new JSONObject(entity.originalMessage);
            JSONObject secondJsonObject = jsonObject.optJSONObject(PushEntity.KEY_MESSAGE_BODY_CONTENT);
            if (secondJsonObject != null) {
                source = secondJsonObject.optString(PushEntity.KEY_SOURCE, "");
            }
        } catch (Throwable t) {
        }

        return TextUtils.equals(source, FLAG_SSP);
    }

    private static Geofence parseGeo(PushEntity pushEntity) {
        //解析地理围栏
        try {
            JSONObject jsonObject = new JSONObject(pushEntity.originalMessage);
            JSONObject geofenceJson = jsonObject.optJSONObject(Geofence.KEY_GEOFENCE);
            Geofence geofence = Geofence.parse(geofenceJson);
            if (geofence != null) {
                geofence.entity = pushEntity;
                return geofence;
            }
        } catch (Throwable throwable) {

        }
        return null;
    }

    /**
     * 处理消息
     *
     * @param context
     * @param pushEntity
     */
    public static void processPushEntity(Context context, PushEntity pushEntity) {
        Logger.d(TAG, "processBasicEntity type:" + pushEntity.messageType);
        //消息是否包含自定义消息和通知消息
        int messageType = 0;
        if (pushEntity.notificationOnly) {
            messageType = MESSAGE_TYPE_NOTIFICATION;
            if (pushEntity.messageVersion == PushEntity.MESSAGE_V4) {
                messageType = MESSAGE_TYPE_BOTH;
            }
        } else {
            messageType = MESSAGE_TYPE_MESSAGE;
        }
        pushEntity.messageType = messageType;
        if ((MESSAGE_TYPE_MESSAGE & pushEntity.messageType) != 0) {
            // for user-defined message, send to custom receiver.
            Logger.d(TAG, "processBasicEntity user-defined message.");
            if (!TextUtils.isEmpty(pushEntity.message) || !TextUtils.isEmpty(pushEntity.extras)) {
                sendBroadcastToApp(context, pushEntity);
            } else {
                Logger.ww(TAG, "no message or extra send to user");
            }
        }

        if ((MESSAGE_TYPE_NOTIFICATION & pushEntity.messageType) != 0) {
            // for notification or richpush, send to PushReceiver to process.
            Logger.d(TAG, "processBasicEntity notification");
            if (PushConfig.isStoped(context)) {
                Logger.i(TAG, "Service is stoped, give up all the message");
                JPushReportHelper.reportMsgResult(pushEntity.messageId, ReportStateCode.RESULT_TYPE_PUSH_ERROR_SERVICE_STOPPED, context);
                return;
            }
            pushEntity.parseNotification(context);
            if (!NotificationHelper.isInValidPushTime(context)) {
                JPushReportHelper.reportMsgResult(pushEntity.messageId, ReportStateCode.RESULT_TYPE_PUSH_TIME_ERROR, context);
                Logger.ii(TAG, "push is invalidPushTime，Intercept the message");
                return;
            }
            NotificationRecords.saveNotiHistory(context, pushEntity.messageId);
            NotificationHelper.processMessage(context, pushEntity);
        }
    }


    private static void reportReceived(Context context, int msgType, long msgId, long rid, String jData) {
        byte[] sendBuf = JPushPackageInfoUtils.packageMsgResponseInfo(0, (byte) msgType, msgId, jData);
        // TODO: 2018/12/24 指定rid上报
        JCoreHelper.sendData(context, JPushGobal.SDK_TYPE, JPushCommands.PushReceived.CMD, JPushCommands.PushReceived.VERSION, rid, sendBuf);
        try {
            JSONObject jsonObject = new JSONObject(jData);
            int data_msgtype = jsonObject.optInt("data_msgtype");
            Logger.d(TAG, " data_msgtype=" + data_msgtype);
            if (NOTIFICATION == data_msgtype || NOTIFICATION_AND_MESSAGE == data_msgtype || NOTIFICATION_AND_INAPP == data_msgtype) {
                JPushReportHelper.reportMsgResult(msgId + "", ReportStateCode.RESULT_TYPE_NOTIFACTION_RECEIVER, context);
            } else if (INAPP == data_msgtype) {
                JPushReportHelper.reportMsgResult(context, msgId + "", ReportStateCode.REPORT_CODE_ARRIVE, JPushActionConstants.BUSINESS.INAPP);
            }
        } catch (Throwable throwable) {

        }
    }

    public static void sendBroadcastToApp(Context context, PushEntity entity) {
        try {
            String messageReceiverClass = JPushConstants.getMessageReceiverClass(context);
            if (!TextUtils.isEmpty(messageReceiverClass)) {
                Intent intent = new Intent(context, Class.forName(messageReceiverClass));
                intent.setAction(AndroidUtil.getPkgAction(context, JPushActionConstants.MessageReceiver.CUSTOM_MESSAGE));
                intent.putExtra(JPushActionConstants.MessageReceiver.KEY.DATA, entity.originalMessage);
                intent.putExtra(JPushActionConstants.MessageReceiver.KEY.MSG_ID, entity.messageId);
                intent.putExtra(JPushActionConstants.MessageReceiver.KEY.APP_ID, entity.appId);
                intent.putExtra(JPushActionConstants.MessageReceiver.KEY.SENDER_ID, entity.senderId);
                intent.putExtra(JPushActionConstants.MessageReceiver.KEY.PLATFORM, entity.platform);
                intent.putExtra(PushEntity.KEY_J_DATA, entity.jData);//since v4.0.2,后台透传字段
                if (JPushConstants.getPushMessageReceiver(context) != null) {
                    JPushConstants.getPushMessageReceiver(context).onMessage(context, MessageHelper.parseCustomMessage(intent));
                } else {
                    JMessageReceiverHelper.selectSendMethod(context,intent);
//                    context.sendBroadcast(intent);
//                    context.startService(intent);
                }
            } else {
                Logger.dd(TAG, "not found user push message,use old action to user");
                Intent msgIntent = new Intent(JPushInterface.ACTION_MESSAGE_RECEIVED);
                msgIntent.putExtra(JPushInterface.EXTRA_APP_KEY, entity.senderId);
                msgIntent.putExtra(JPushInterface.EXTRA_MESSAGE, entity.message);
                msgIntent.putExtra(JPushInterface.EXTRA_CONTENT_TYPE, entity.contentType);
                msgIntent.putExtra(JPushInterface.EXTRA_TITLE, entity.title);
                msgIntent.putExtra(JPushInterface.EXTRA_EXTRA, entity.extras);
                msgIntent.putExtra(JPushInterface.EXTRA_MSG_ID, entity.messageId);
                if (JPushConstants.SDK_VERSION_CODE >= 387) {
                    //jpush 387添加EXTRA_TYPE_PLATFORM字段
                    msgIntent.putExtra(JPushInterface.EXTRA_TYPE_PLATFORM, entity.platform);
                }
                msgIntent.addCategory(entity.appId);
                msgIntent.setPackage(context.getPackageName());
                context.sendBroadcast(msgIntent, String.format(Locale.ENGLISH, "%s" + JPushInterface.PUSH_MESSAGE_PERMISSION_POSTFIX, entity.appId));
                Logger.i(TAG, "Send broadcast to app: " + String.format(Locale.ENGLISH, "%s" + JPushInterface.PUSH_MESSAGE_PERMISSION_POSTFIX, entity.appId));
            }
            if (entity.platform != JPushActionConstants.ThirdPush.PLATFORM_UNKNOW) {
                //TODO tMessageId
                JPushReportHelper.reportThirdSDKMsgActionResult(entity.messageId, "", entity.platform, ReportStateCode.RESULT_TYPE_CUSTOM_MESSAGE_SHOW, context);
            } else {
                JPushReportHelper.reportMsgResult(entity.messageId, ReportStateCode.RESULT_TYPE_CUSTOM_MESSAGE_SHOW, context);
            }

        } catch (Throwable e) {
            Logger.e(TAG, "sendBroadcastToApp error:" + e.getMessage());
        }
    }

    public static CustomMessage parseCustomMessage(Intent intent) {
        CustomMessage customMessage = null;
        //解析
        try {
            String messageId = intent.getStringExtra(JPushActionConstants.MessageReceiver.KEY.MSG_ID);
            customMessage = new CustomMessage();
            customMessage.messageId = messageId;
            customMessage.appId = intent.getStringExtra(JPushActionConstants.MessageReceiver.KEY.APP_ID);
            customMessage.senderId = intent.getStringExtra(JPushActionConstants.MessageReceiver.KEY.SENDER_ID);
            String stringExtra = intent.getStringExtra(JPushActionConstants.MessageReceiver.KEY.DATA);
            if (null != stringExtra) {
                JSONObject topJsonObject = new JSONObject(stringExtra);
                //解析自定义消息
                customMessage.message = topJsonObject.optString(PushEntity.KEY_MESSAGE, "");
                customMessage.contentType = topJsonObject.optString(PushEntity.KEY_CONTENT_TYPE, "");
                customMessage.title = topJsonObject.optString(PushEntity.KEY_TITLE, "");
                customMessage.extra = topJsonObject.optString(PushEntity.KEY_EXTRAS, "");
            }
            if (JPushConstants.SDK_VERSION_CODE >= 387) {
                customMessage.platform = intent.getByteExtra(JPushActionConstants.MessageReceiver.KEY.PLATFORM, (byte) 0);
            }

            // since v4.0.2,后台透传字段，这里再保存一次，防止跨进程丢失数据
            PushEntity.addJData(messageId, intent.getStringExtra(PushEntity.KEY_J_DATA));

        } catch (Throwable throwable) {
            Logger.w(TAG, "processMessage failed:" + throwable.getMessage());
        }
        return customMessage;
    }
}
