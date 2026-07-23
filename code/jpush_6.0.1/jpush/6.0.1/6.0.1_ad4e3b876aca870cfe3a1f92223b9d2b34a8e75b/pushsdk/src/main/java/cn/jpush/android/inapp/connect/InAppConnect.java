package cn.jpush.android.inapp.connect;

import android.content.Context;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.text.TextUtils;

import java.util.List;

import cn.jpush.android.briage.JPushActionConstants;
import cn.jpush.android.helper.JCoreHelper;
import cn.jpush.android.helper.JPushReportHelper;
import cn.jpush.android.helper.Logger;
import cn.jpush.android.helper.ReportStateCode;
import cn.jpush.android.inapp.InAppManager;
import cn.jpush.android.inapp.cache.InAppCacheMgr;
import cn.jpush.android.inapp.helper.InAppConstants;
import cn.jpush.android.inapp.helper.InAppHelper;
import cn.jpush.android.inapp.warpper.BaseInAppWrapper;
import cn.jpush.android.local.JPushConstants;
import cn.jpush.android.message.MessageHelper;
import cn.jpush.android.message.PushEntity;
import cn.jpush.android.notification.NotificationHelper;
import cn.jpush.android.util.AndroidUtil;
import cn.jpush.android.util.FileUtils;

public class InAppConnect {
    private static final String TAG = "InAppConnect";

    public static final int WHAT_INAPP_INFLATE = 1001;
    public static final int WHAT_INAPP_SHOW_DELAY = 1002;
    public static final int WHAT_INAPP_RELEASE = 1003;
    public static final int WHAT_INAPP_CANCEL = 1004;
    public static final int WHAT_COUNTDOWN = 1005;
    public static final int WAHT_CHECK_CAN_SHOW_MESSAGE = 1006;
    public static final int WAHT_HANDLE_MESSAGE_FAILED = 1007;

    private static volatile InAppConnect gInstance;

    private NotifyInAppHandler mMainHandler;

    public static InAppConnect getInstance() {
        if (null == gInstance) {
            synchronized (InAppConnect.class) {
                if (gInstance == null) {
                    gInstance = new InAppConnect();
                }
            }
        }

        return gInstance;
    }

    private synchronized Handler buildHandle() {
        if (mMainHandler == null) {
            try {
                mMainHandler = new NotifyInAppHandler(Looper.getMainLooper());
            } catch (Throwable t) {
                Logger.w(TAG, "build handle failed, " + t.getMessage());
                try {
                    mMainHandler = new NotifyInAppHandler(Looper.getMainLooper());
                } catch (Throwable ex) {
                }
            }
        }
        return mMainHandler;
    }


    /**
     * 接收从主进程同步到子进程的消息处理结果：message资源下载、渲染、显示
     *
     * @param context
     */
    public void receiveResultOnRemoteProcess(Context context, boolean isSuccess) {
        if (isSuccess) {
            FileUtils.deleteFile(context, mPushEntity.messageId);
            InAppCacheMgr.getInstance().cacheShowSuccessMessage(mPushEntity);
        }
        InAppCacheMgr.getInstance().deleteMessage(mPushEntity.messageId);
    }

    /**
     * 收到撤销命令
     *
     * @param context
     * @param cancelIds
     */
    public void receiveCancelCmd(Context context, String cancelIds) {
        InAppManager.getInstance().cancelNotifyInAppInRemoteProcess(context, cancelIds);
    }

    /**
     * 处理通知转inapp消息
     *
     * @param context
     * @param entity
     */
    public void processOnRemoteProcess(Context context, PushEntity entity, String msgId) {
        Logger.d(TAG, "processOnRemoteProcess mCurrentTarget=" + mCurrentTarget);
        if (entity == null) {
            Logger.d(TAG, "parsing json failed");
            JPushReportHelper.reportMsgResult(context, msgId, ReportStateCode.REPORT_CODE_PARSING_JSON_FAILED, JPushActionConstants.BUSINESS.INAPP);
            return;
        }
        if (BaseInAppWrapper.NOTIFICATION_TO_IN_APP != entity.inAppType) {
            JPushReportHelper.reportMsgResult(context, entity.messageId, ReportStateCode.REPORT_CODE_PARSING_JSON_SUCCESS, JPushActionConstants.BUSINESS.INAPP);
        }
        InAppCacheMgr.getInstance().saveMessage(entity);
        InAppConnect.getInstance().sendToMainProcess(context, entity, JPushActionConstants.NotifyInApp.Action.CHECK_CAN_SHOW_MESSAGE);
    }


    /**
     * 处理通知转inapp消息中的通知消息
     *
     * @param context
     * @param entity
     */
    public void processPushOnRemoteProcess(Context context, PushEntity entity) {
        if (context != null && entity != null) {
            Logger.d(TAG, "start to process notify message");
            MessageHelper.processPushEntity(context, entity);
        }
    }

    private String mCurrentTarget;
    private PushEntity mPushEntity;

    /**
     * 检查缓存是否存在待处理消息
     *
     * @param context
     */
    public void checkCacheOnRemoteProcess(Context context) {
        if (InAppCacheMgr.getInstance().getCacheSize() <= 0) {
            Logger.d(TAG, "no notify inapp cache to deal");
            return;
        }
        showNotificationForBothType(context);
        Logger.d(TAG, "checkCacheOnRemoteProcess target=" + mCurrentTarget);

        mPushEntity = InAppCacheMgr.getInstance().getMessage(mCurrentTarget);

        if (null != mPushEntity) {
            Logger.d(TAG, "start to deal cache notify inapp message");
            JCoreHelper.majorExecutor(context, TAG, new InAppManager.RemoteInAppAction(context, mPushEntity));
        }else{
            Logger.d(TAG, "no find  message match target");
        }
    }

    private void showNotificationForBothType(Context context) {
        List<PushEntity> notifyInApp = InAppCacheMgr.getInstance().getNotifyInApp(MessageHelper.MSG_TYPE_NOTIFY_IN_APP_BOTH);
        if (null != notifyInApp &&
                !notifyInApp.isEmpty() &&
                NotificationHelper.ON == NotificationHelper.isNotificationEnabled(context)) {
            Logger.d(TAG, "is Notification Enabled ON");
            for (PushEntity pushEntity: notifyInApp) {
                Logger.d(TAG, "is show:" + pushEntity.messageId);
                processPushOnRemoteProcess(context, pushEntity);
            }
            InAppCacheMgr.getInstance().deleteNotifyInAppList(notifyInApp);
        }
    }


    public void onTargetChangeOnRemoteProcess(Context context, String target) {
        Logger.d(TAG, "onTargetChange localTarget=" + mCurrentTarget + " newTarget=" + target);
        mCurrentTarget = target;
        InAppCacheMgr.getInstance().updateShowMessage();
    }

    /**
     * 消息同步到主进程
     *
     * @param context
     * @param entity
     * @param what
     */
    public void receiveOnMainProcess(final Context context, final PushEntity entity, int what) {
        sendToMainHandler(context, entity, what);
    }

    /**
     * inapp消息在service进程收到，展示需要同步到主进程
     *
     * @param context
     * @param entity
     */
    public void sendToMainProcess(Context context, PushEntity entity, String action) {
        NotificationHelper.sendToUserReceiver(context, action, entity, null);
    }

    /**
     * 同步到service进程
     *
     * @param context
     * @param action
     */
    public void sendToRemoteProcess(Context context, Bundle bundle, String action) {
        if (context != null) {
            if (bundle == null) {
                bundle = new Bundle();
            }
            JCoreHelper.runActionWithService(context, JPushConstants.SDK_TYPE, action, bundle);
        }
    }

    public void removeHandler(int what) {
        if (buildHandle().hasMessages(what)) {
            Logger.d(TAG, "removeHandler remove waht=" + what);
            buildHandle().removeMessages(what);
        }
    }

    /**
     * 发送待展示inapp消息到handler 消息展示队列，对于需要作延时展示处理的消息，由handler来执行延时
     *
     * @param entity
     */
    public void sendToMainHandler(Context context, PushEntity entity, int what) {
        try {
            //移除正处延时状态消息
            if ((what == WHAT_INAPP_RELEASE || what == WHAT_INAPP_SHOW_DELAY)) {
                removeHandler(WHAT_INAPP_SHOW_DELAY);
            }
            long delayTime;
            if (InAppConstants.PRIORITY_NOTIFY_TO_IN_APP == entity.inAppPriority) {
                final long displayDelayTime = entity == null ? 0 : entity.inAppMsgDelayDisplayTime;
                delayTime = what != WHAT_INAPP_SHOW_DELAY ? 0 : InAppHelper.getDelayDisplayTime(context, displayDelayTime, true);
            } else if (InAppConstants.PRIORITY_FULL == entity.inAppPriority) {
                final long displayDelayTime = entity == null ? 0 : InAppManager.getInstance().currentActivityHadShowMessage() ? InAppHelper.getIntervalTime(context, entity.interval) : 0;
                delayTime = what != WHAT_INAPP_SHOW_DELAY ? 0 : InAppHelper.getDelayDisplayTime(context, displayDelayTime, false);
            } else {
                final long displayDelayTime = entity == null ? 0 : InAppManager.getInstance().currentActivityHadShowMessage() ? InAppHelper.getIntervalTime(context, entity.interval) : entity.delay;
                delayTime = what != WHAT_INAPP_SHOW_DELAY ? 0 : InAppHelper.getDelayDisplayTime(context, displayDelayTime, false);
            }
            if (what == WHAT_COUNTDOWN) {
                delayTime = 1000;
            }

            Bundle bundle = new Bundle();
            bundle.putString(PushEntity.KEY_NOTI_CONTENT, entity != null ? entity.toJSONString() : "");
            Message msg = new Message();
            msg.what = what;
            msg.arg1 = (int) delayTime;
            msg.setData(bundle);
            buildHandle().sendMessageDelayed(msg, delayTime);

            Logger.dd(TAG, "notify inapp send to handler succeed, delayTime: " + delayTime + ", what: " + what);
        } catch (Throwable t) {
            Logger.w(TAG, "sendToMainHandler failed, " + t.getMessage());
        }
    }

    static class NotifyInAppHandler extends Handler {

        public NotifyInAppHandler(Looper looper) {
            super(looper);
        }

        @Override
        public void handleMessage(Message msg) {
            super.handleMessage(msg);

            PushEntity message = null;

            try {
                Logger.d(TAG, "send message to handle, what: " + msg.what);

                Bundle bundle = msg.getData();
                if (null != bundle) {
                    String msgData = bundle.getString(PushEntity.KEY_NOTI_CONTENT);
                    if (!TextUtils.isEmpty(msgData)) {
                        message = PushEntity.parseJSONString(msgData);
                    }
                }

                Context context = JPushConstants.mApplicationContext;
                switch (msg.what) {
                    case WHAT_INAPP_INFLATE:
                        //inapp消息进行渲染操作
                        InAppManager.getInstance().renderMessage(context, message);
                        break;
                    case WHAT_INAPP_SHOW_DELAY:
                        //消息完成延时，进行展示
                        InAppManager.getInstance().showMessage(context, message);
                        break;
                    case WHAT_INAPP_RELEASE:
                        //销毁inapp相关资源
                        InAppManager.getInstance().releaseNotifyInApp(context);
                        break;
                    case WHAT_INAPP_CANCEL:
                        //撤销正在展示的通知转inapp消息
                        InAppManager.getInstance().cancelNotifyInAppInMainProcess(context, message);
                        break;
                    case WHAT_COUNTDOWN:
                        InAppManager.getInstance().updateCountDownView(context, message);
                        break;
                    case WAHT_CHECK_CAN_SHOW_MESSAGE:
                        if (AndroidUtil.isAppOnForeground(context)) {
                            boolean isShow = InAppManager.getInstance().isMessageInflated();
                            if (!isShow) {
                                Logger.d(TAG, "no message is showing,start to handle cache message");
                                InAppConnect.getInstance().sendToRemoteProcess(context, null, JPushActionConstants.NotifyInApp.Action.HANDLE_CACHE_MESSAGE);
                            } else {
                                Logger.d(TAG, "inapp message is showing,do nothing ");
                            }
                        } else {
                            Logger.d(TAG, " inapp message do not show in background,do nothing");
                        }

                        break;
                    case WAHT_HANDLE_MESSAGE_FAILED:
                        InAppManager.getInstance().handleMessageFailed(context, message);
                        break;
                    default:
                        break;
                }
            } catch (Throwable t) {
                Logger.w(TAG, "handleMessage failed, " + t.getMessage());
            }
        }
    }


}
