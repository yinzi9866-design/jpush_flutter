package cn.jpush.android.tagalias;

import android.content.Context;


import cn.jiguang.api.JCoreManager;
import cn.jpush.android.api.JPushInterface;
import cn.jpush.android.briage.JPushActionConstants;
import cn.jpush.android.briage.JPushGobal;
import cn.jpush.android.cache.PushConfig;
import cn.jpush.android.helper.Logger;
import cn.jpush.android.local.ActionHelper;
import cn.jpush.android.notification.NotificationHelper;
import cn.jpush.android.thirdpush.ThirdPushManager;
import cn.jpush.android.util.HandlerDelayUtil;

import static cn.jpush.android.briage.JPushActionConstants.TAGALIAS.PROTO_TYPE_PUSH_STATUS;

public class JPushStatusUtils {
    public static String TAG = "JPushStatusUtils";

    //    private static boolean isFromSync=false;
//    public static final long INTERVAL_TIME = 30 * 24 * 60 * 60 * 1000;//30天
    public static synchronized void dealCallBack(Context context, long rid, int code,int status) {
        Logger.d(TAG, "dealCallBack code=" + code);
        TagAliasNewProtoRetryHelper.TagAliasCacheNode tagAliasCacheNode = TagAliasNewProtoRetryHelper.getInstance().onPushStatusResponse(context, rid, code);
        int actionType = -1;
        if (tagAliasCacheNode != null) {
            actionType = tagAliasCacheNode.actionType;
        }
        dealCallBack(context, code, actionType, status);
    }

    public static synchronized void dealCallBack(Context context, int code, int actionType) {
        dealCallBack(context, code, actionType, -1000);
    }

    public static synchronized void dealCallBack(Context context, int code, int actionType, int status) {
        try {
            Logger.dd(TAG, "dealCallBack:" + code + ", actionType:" + actionType + ", status:" + status);
            if (code == 0) {
                if (JPushActionConstants.PushStatus.STOP_STATUS == actionType) {
                    stopLocal(context);
                    NotificationHelper.sendCmdMsgToUser(context, JPushActionConstants.Notification.CMD_SET_STOP, code, "set success");
                } else if (JPushActionConstants.PushStatus.RESUME_STATUS == actionType) {
                    PushConfig.setServiceStopedFlag(context, 0);
                    NotificationHelper.sendCmdMsgToUser(context, JPushActionConstants.Notification.CMD_SET_RESUME, code, "set success");
                    ThirdPushManager.getInstance().sendMessageMain(context, JPushActionConstants.ThirdPush.ACTION_THIRD_RESUME);
                } else if (JPushActionConstants.PushStatus.GET_PUSH_STATUS == actionType) {
                    boolean isStop = status == 1;
                    if (isStop){
                        stopLocal(context);
                    }
                    NotificationHelper.sendCmdMsgToUser(context, JPushActionConstants.Notification.CMD_CHECK_STOP_STATE, status, isStop ? "stopped" : "not stop");
                }
            } else {
                if (JPushActionConstants.PushStatus.STOP_STATUS == actionType) {
                    NotificationHelper.sendCmdMsgToUser(context, JPushActionConstants.Notification.CMD_SET_STOP, code, "set fail");
                } else if (JPushActionConstants.PushStatus.RESUME_STATUS == actionType) {
                    NotificationHelper.sendCmdMsgToUser(context, JPushActionConstants.Notification.CMD_SET_RESUME, code, "set fail");
                } else if (JPushActionConstants.PushStatus.GET_PUSH_STATUS == actionType) {
                    NotificationHelper.sendCmdMsgToUser(context, JPushActionConstants.Notification.CMD_CHECK_STOP_STATE, code, "get fail");
                }
            }
        } catch (Throwable e) {
            Logger.w(TAG, "dealCallBack:", e);
        } finally {
            isSend = false;
        }
    }

    private static void stopLocal(Context context) {
        PushConfig.setServiceStopedFlag(context, 1);
        JCoreManager.onEvent(context, JPushGobal.SDK_TYPE, 0, null, null);
        ThirdPushManager.getInstance().sendMessageMain(context, JPushActionConstants.ThirdPush.ACTION_THIRD_STOP);
    }

    private static boolean isSend = false;
    private static int ACTION ;

    public static synchronized void resume(Context context) {
        if (PushConfig.checkStoped(context, 0)) {
            Logger.dd(TAG, "set resume status stoped");
            NotificationHelper.sendCmdMsgToUser(context, JPushActionConstants.Notification.CMD_SET_RESUME, 1, "set failed");
            return;
        }
        if (isSend) {
            Logger.dd(TAG, "set resume status isSend true");
            dealCallBack(context, JPushInterface.ErrorCode.ERROR_CODE_PROPERTIES_OPERATORING, JPushActionConstants.PushStatus.RESUME_STATUS);
            return;
        }
        ACTION = JPushActionConstants.PushStatus.RESUME_STATUS;
        isSend = true;
        Logger.dd(TAG, "set resume status");
        PushConfig.setServiceStopedFlag(context, 0);
        JCoreManager.onEvent(context, JPushGobal.SDK_TYPE, 1, null, null);
        HandlerDelayUtil.remove(context, HandlerDelayUtil.SEND_ACTION_RESUME);
        HandlerDelayUtil.send(context, HandlerDelayUtil.SEND_ACTION_RESUME, 20 * 1000, new Runnable() {
            @Override
            public void run() {
                Logger.dd(TAG, "resume status timeout");
                dealCallBack(context, JPushInterface.ErrorCode.TIMEOUT, JPushActionConstants.PushStatus.RESUME_STATUS);
            }
        });
    }

    private static synchronized void resumeCache(Context context) {
        Logger.d(TAG, "resumeCache " + isSend + "," + tcpConnected + "," + ACTION);
        if (isSend) {
            if (tcpConnected) {
                if (JPushActionConstants.PushStatus.RESUME_STATUS == ACTION) {
                    HandlerDelayUtil.remove(context, HandlerDelayUtil.SEND_ACTION_RESUME);
                    Logger.dd(TAG, "set resume status ");
                    ActionHelper.getInstance().setPushStatusWithCallBack(context, PROTO_TYPE_PUSH_STATUS, JPushActionConstants.PushStatus.RESUME_STATUS);
                }
            }
        }
    }


    private static boolean tcpState = false;

    public static synchronized void setTcpState(Context context, boolean state) {
        Logger.d(TAG, "setTcpState " + state);
        tcpState = state;
        if (!state) {
            resumeCache(context);
        }
    }

    private static boolean tcpConnected = false;

    public static synchronized void setTcpConnected(Context context, boolean b) {
        Logger.d(TAG, "setTcpConnected " + b);
        tcpConnected = b;
        if (b) {
            resumeCache(context);
        }
    }

    public static synchronized void stop(Context context) {
        if (PushConfig.checkStoped(context, 0)) {
            Logger.dd(TAG, "set stop status stoped");
            NotificationHelper.sendCmdMsgToUser(context, JPushActionConstants.Notification.CMD_SET_STOP, 1, "set failed");
            return;
        }
        if (isSend) {
            Logger.dd(TAG, "set stop status isSend true");
            dealCallBack(context, JPushInterface.ErrorCode.ERROR_CODE_PROPERTIES_OPERATORING, JPushActionConstants.PushStatus.STOP_STATUS);
            return;
        }
        ACTION = JPushActionConstants.PushStatus.STOP_STATUS;
        isSend = true;
        Logger.dd(TAG, "set stop status ");
        ActionHelper.getInstance().setPushStatusWithCallBack(context, PROTO_TYPE_PUSH_STATUS, JPushActionConstants.PushStatus.STOP_STATUS);
    }

    public static synchronized void getPushStatus(Context context) {
        boolean stoped = PushConfig.isStoped(context);
        if (stoped) {
            Logger.dd(TAG, "getPushStatus status stoped");
            NotificationHelper.sendCmdMsgToUser(context, JPushActionConstants.Notification.CMD_CHECK_STOP_STATE, stoped ? 1 : 0, stoped ? "stopped" : "not stop");
            return;
        }
        if (isSend) {
            Logger.dd(TAG, "getPushStatus status isSend true");
            dealCallBack(context, JPushInterface.ErrorCode.ERROR_CODE_PROPERTIES_OPERATORING, JPushActionConstants.PushStatus.GET_PUSH_STATUS);
            return;
        }
        ACTION = JPushActionConstants.PushStatus.GET_PUSH_STATUS;
        isSend = true;
        Logger.dd(TAG, "getPushStatus status ");
        ActionHelper.getInstance().setPushStatusWithCallBack(context, PROTO_TYPE_PUSH_STATUS, JPushActionConstants.PushStatus.GET_PUSH_STATUS);
    }

    public static synchronized void checkState(Context context) {
        boolean stoped = PushConfig.isStoped(context);
        NotificationHelper.sendCmdMsgToUser(context, JPushActionConstants.Notification.CMD_CHECK_STOP_STATE, stoped ? 1 : 0, stoped ? "stopped" : "not stop");
    }
}
