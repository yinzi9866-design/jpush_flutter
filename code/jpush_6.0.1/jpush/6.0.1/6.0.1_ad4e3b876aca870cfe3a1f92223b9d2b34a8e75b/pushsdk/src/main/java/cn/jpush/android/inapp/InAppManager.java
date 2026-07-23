package cn.jpush.android.inapp;

import android.app.Activity;
import android.content.Context;
import android.os.Bundle;
import android.os.Looper;
import android.text.TextUtils;
import android.view.View;

import java.util.ArrayList;
import java.util.List;

import cn.jpush.android.briage.JPushActionConstants;
import cn.jpush.android.helper.JPushReportHelper;
import cn.jpush.android.helper.Logger;
import cn.jpush.android.helper.ReportStateCode;
import cn.jpush.android.inapp.cache.InAppBridgeUnionSp;
import cn.jpush.android.inapp.cache.InAppCacheMgr;
import cn.jpush.android.inapp.connect.InAppConnect;
import cn.jpush.android.inapp.helper.InAppHelper;
import cn.jpush.android.inapp.helper.InAppTplHelper;
import cn.jpush.android.inapp.helper.InAppWinManager;
import cn.jpush.android.inapp.listener.InAppLifeListener;
import cn.jpush.android.inapp.listener.InAppTimer;
import cn.jpush.android.inapp.model.InAppLayoutConf;
import cn.jpush.android.inapp.warpper.BaseInAppWrapper;
import cn.jpush.android.message.MessageHelper;
import cn.jpush.android.message.PushEntity;
import cn.jpush.android.notification.NotificationHelper;
import cn.jpush.android.notification.NotificationRecords;
import cn.jpush.android.util.AndroidUtil;
import cn.jpush.android.util.JRunnable;
import cn.jpush.android.util.JumpManager;

public class InAppManager implements BaseInAppWrapper.WrapperCallbacks {
    private static final String TAG = "InAppManager";

    private static final int DEFAULT_TIME_OUT = 10 * 1000;//需要测试后给出一个合理值
    private static volatile InAppManager gInstance;

    private BaseInAppWrapper mBindingWrapper;
    private InAppWinManager mWindowManager = new InAppWinManager();
    private InAppTimer loadTimeoutTimer;//js回调超时监听

    public static InAppManager getInstance() {
        if (null == gInstance) {
            synchronized (InAppManager.class) {
                if (null == gInstance) {
                    gInstance = new InAppManager();
                }
            }
        }

        return gInstance;
    }

    /**
     * 消息渲染
     *
     * @param context
     * @param entity
     * @return
     */
    public void renderMessage(final Context context, final PushEntity entity) {
        Logger.dd(TAG, "notify inapp inflate start");
        if (context == null || entity == null) {
            Logger.w(TAG, "notify inapp inflate failed, param is null, context: " + context);
            return;
        }

        try {
            InAppHelper.setInAppLayoutConfig(context, entity, entity.inAppType);
            if (isMessageInflated()) {
                Logger.d(TAG, "notify inapp is showing now, return ");
                return;
            }
            InAppLayoutConf config = InAppHelper.getLayoutConfig(context, entity.inAppType);
            if (null == config) {
                handleShowFailed(context, entity);
                Logger.w(TAG, "notify inapp inflate failed, layout config is null");
                return;
            }
            mBindingWrapper = BaseInAppWrapper.buildWrapper(context, config, entity, entity.inAppType);
            //系统alert使用application context, 非系统alert使用activity
            if (mBindingWrapper.inflate()) {
                mBindingWrapper.setWrapperCallback(InAppManager.this);
                if (BaseInAppWrapper.NOTIFICATION_TO_IN_APP != entity.inAppType) {
                    Logger.dd(TAG, "inapp start to show native");
                    //应用从后台切换到前台，时长小于设置的延时展示时长，则延时展示
                    InAppConnect.getInstance().sendToMainHandler(context, entity, InAppConnect.WHAT_INAPP_SHOW_DELAY);
                } else {
                    Logger.dd(TAG, "inapp start to show js web");
                    starJsListenTimer(context, entity);
                }
                Logger.dd(TAG, "notify inapp inflate succeed");
                return;
            }
            handleShowFailed(context, entity);
            Logger.ww(TAG, "notify inapp inflate failed");
        } catch (Throwable t) {
            handleShowFailed(context, entity);
            Logger.w(TAG, "inflateNotifyInApp failed, " + t.getMessage());
        }
    }

    /**
     * 通知转inapp消息消失（两种情况：用户滑动消失；10s倒计时到，自动消失）
     *
     * @param context
     * @param param1View
     * @param obj
     */
    @Override
    public void onDismiss(Context context, View param1View, Object obj) {
        Logger.dd(TAG, "notify inapp dismiss");
        //清理定时器
        InAppConnect.getInstance().removeHandler(InAppConnect.WHAT_COUNTDOWN);
        //记录本次消息销毁时间，用来获取其与下一条消息展示的间隔时间。在每次新页面时，重置为-1
        InAppBridgeUnionSp.setInAppShowTime(context, System.currentTimeMillis());
        //销毁当前对象
        dismissMessage(context);

        //触发下一轮消息展示
        handleNextCacheMessage(context);

    }

    /**
     * 消息滑出动画执行完，消息完整出现在屏幕上
     *
     * @param context
     * @param view
     */
    @Override
    public void onShowAnimateCompleted(Context context, View view) {
        //todo: 处理相应业务
    }

    /**
     * 页面关闭，将譔页面展示inapp销毁
     */
    public void onActivityDestroy(Context context, String activityName) {
        if (context == null || mWindowManager == null || null == mBindingWrapper) {
            return;
        }
        //非系统alert方式显示的in app，则受Activity生命周期影响
        if (mWindowManager.checkShouldDestroy(activityName) && mWindowManager.isDisplayed(mBindingWrapper)) {
            Logger.d(TAG, "[onActivityDestroy] dismiss showing notify inapp, activityName: " + activityName);
            dismissMessage(context);
        }
    }

    private String mCurrentActivity;

    public void onTargetChange(Context context, boolean isForeground, String target) {
        Logger.d(TAG, "onForegroundStateChange isForeground=" + isForeground + " currentActivity=" + target);
        hadShowMessage.clear();
        mCurrentActivity = target;
        InAppBridgeUnionSp.setInAppShowTime(context, -1);//切换新页面更新上一次展示时间
        //销毁当前对象
        releaseNotifyInApp(context);
        Bundle bundle = new Bundle();
        if (!TextUtils.isEmpty(target)) {
            bundle.putString(JPushActionConstants.ACTION.KEY.MESSAGE_TARGET, target);
        }
        InAppConnect.getInstance().sendToRemoteProcess(context, bundle, JPushActionConstants.NotifyInApp.Action.SYNC_TARGET);
        //后台切换到前台，如果未正在展示通知转InApp，则需查缓存是否存在待展示消息
        if (isForeground) {
            Logger.d(TAG, "change to foreground, deal cache notify inapp");
            //收到通知转inapp，如果当前为后台，会将消息缓存起来。 应用重启或后台切换到前台，检查消息缓存（消息缓存于remoteProcess）
            InAppConnect.getInstance().sendToRemoteProcess(context, null, JPushActionConstants.NotifyInApp.Action.HANDLE_CACHE_MESSAGE);
        }
    }
    public void onLoadSuccess(Context context, PushEntity entity, boolean isSuccess) {
        //js成功回调，取消超时监听器
        cancelJsListenTimer();
        if (context == null || entity == null || !isSuccess) {
            handleShowFailed(context, entity);
            Logger.w(TAG, "notify inapp  load failed");
            Logger.d(TAG, "onLoadFail state, context: " + context + ", isSuccess: " + isSuccess + ", entity: " + entity);
            return;
        }
        //模板加载成功
        Logger.dd(TAG, "notify inapp tpl load success will display");

        //应用从后台切换到前台，时长小于设置的延时展示时长，则延时展示
        InAppConnect.getInstance().sendToMainHandler(context, entity, InAppConnect.WHAT_INAPP_SHOW_DELAY);
    }

    /**
     * in app展示，UI主线程操作
     *
     * @param context
     * @param entity
     */
    public void showMessage(Context context, PushEntity entity) {
        try {
            if (context == null || null == entity) {
                Logger.w(TAG, "notify inapp not display, param is null, context: " + context);
                handleShowFailed(context, entity);
                return;
            }
            //后台不展示
            if (!AndroidUtil.isAppOnForeground(context)) {
                Logger.ww(TAG, "notify inapp not display in background");
                return;
            }
            //对于撤销消息不进行展示
            if (NotificationRecords.isAlreadyCancel(context, entity.messageId, "",entity.msgType)) {
                Logger.dd(TAG, "notify inapp is canceled already, not to show");
                handleCancelMessage(context, entity);
                return;
            }
            //系统alert使用application context, 非系统alert使用activity
            Activity displayActivity = InAppLifeListener.getActivity(context);
            try {
                //有值才需要判断。
                if (!TextUtils.isEmpty(entity.target)) {
                    if (!TextUtils.equals(entity.target, mCurrentActivity)) {
                        Logger.dd(TAG, "notify inapp not target activity,not to show");
                        return;
                    }
                }
            } catch (Throwable throwable) {

            }
            if (null != displayActivity && mWindowManager.show(displayActivity, mBindingWrapper)) {
                Logger.dd(TAG, "notify inapp message display success");
                handleShowSuccess(context, entity);
            } else {
                Logger.ww(TAG, "notify inapp message display failed");
                handleShowFailed(context, entity);
            }
        } catch (Throwable ex) {
            handleShowFailed(context, entity);
            Logger.ww(TAG, "notify inapp show failed" + ex.getMessage());
        }
    }

    private List<String> hadShowMessage = new ArrayList<>();

    public boolean currentActivityHadShowMessage() {
        Logger.d(TAG, "hadDeleteMessage size=" + (hadShowMessage.size() > 0));
        return hadShowMessage.size() > 0;
    }

    /**
     * 后台下发命令 59，撤回in app消息
     *
     * @param context
     * @param cancelIds
     */
    public void cancelNotifyInAppInRemoteProcess(Context context, String cancelIds) {
        if (context == null || TextUtils.isEmpty(cancelIds)) {
            Logger.w(TAG, "[cancelNotifyInApp] unexpected param is null, cancelIds: " + cancelIds);
            return;
        }

        // 与后台确认，撤回命令只会下发单个msgid，如果撤回的是overridemsgid，
        // 或者撤回的msgid有对应的overridemsgid，那么会下发两个id，顺序是{overridemsgid，msgid}
        String[] idArray = cancelIds.split(",");
        for (String id : idArray) {
            if (TextUtils.isEmpty(id)) {
                continue;
            }
            //删除缓存in app记录数据
            PushEntity entityCache = InAppCacheMgr.getInstance().getMessageById(id);
            boolean isCanceled = InAppCacheMgr.getInstance().deleteMessage(id);
            if (isCanceled) {//缓存删除，说明没展示，无需同步到主进程对展示的in app进行销毁
                String reportMsgId = id;
                if (idArray.length == 2) {
                    reportMsgId = idArray[1];
                }
                if(entityCache!=null){
                    if (BaseInAppWrapper.NOTIFICATION_TO_IN_APP==entityCache.inAppType) {
                        JPushReportHelper.reportMsgResult(reportMsgId, ReportStateCode.RESULT_TYPE_NOTIFY_IN_APP_CANCEL, context);
                    }else {
                        JPushReportHelper.reportMsgResult(context, reportMsgId, ReportStateCode.REPORT_CODE_CANCEL_MESSAGE_BY_CMD, JPushActionConstants.BUSINESS.INAPP);
                    }
                }else {
                    JPushReportHelper.reportMsgResult(reportMsgId, ReportStateCode.RESULT_TYPE_NOTIFY_IN_APP_CANCEL, context);
                }
            } else {
                //缓存不存在，同步到主进程，撤销正在展示的inapp消息
                PushEntity entity = new PushEntity();
                entity.messageId = id;//待取消消息messageId
                NotificationHelper.sendToUserReceiver(context, JPushActionConstants.NotifyInApp.Action.MESSAGE_CANCEL, entity, null);
            }
        }
    }

    /**
     * 撤销正在展示的通知转inapp消息
     *
     * @param context
     * @param entity
     */
    public void cancelNotifyInAppInMainProcess(Context context, PushEntity entity) {
        if (context == null || entity == null) {
            return;
        }

        String cancelMsgId = entity.messageId;
        if (isMessageInflated() && null != mBindingWrapper) {//inflate状态包括， display状态
            PushEntity showEntity = mBindingWrapper.getMessage();
            if (null == showEntity) {
                return;
            }

            Logger.d(TAG, "notify inapp cancel, cancel_messageId: " + cancelMsgId + ", msgId: " + showEntity.messageId);

            if (TextUtils.equals(cancelMsgId, showEntity.messageId)) {
                InAppConnect.getInstance().sendToMainHandler(context, showEntity, InAppConnect.WHAT_INAPP_RELEASE);
                JPushReportHelper.reportMsgResult(cancelMsgId, ReportStateCode.RESULT_TYPE_NOTIFY_IN_APP_CANCEL, context);
                handleNextCacheMessage(context);
                //记录本次消息销毁时间，用来获取其与下一条消息展示的间隔时间。在每次新页面时，重置为-1
                InAppBridgeUnionSp.setInAppShowTime(context, System.currentTimeMillis());
            }
        }
    }

    /**
     * 同步到主线程，完成资源释放处理
     *
     * @param context
     */
    public void releaseNotifyInApp(Context context) {
        if (context != null) {
            destroy(context);
        }
        InAppConnect.getInstance().removeHandler(InAppConnect.WHAT_COUNTDOWN);
    }

    /**
     * h5模板点击事件回调
     *
     * @param context
     * @param entity
     */
    public void onH5Click(Context context, PushEntity entity) {
        Logger.dd(TAG, "notify inapp click");
        if (entity != null) {
            //通知转inapp, 点击事件回调
            JumpManager.getInstance().handleNotificationToInAppClick(context, entity);
        }
        //记录本次消息销毁时间，用来获取其与下一条消息展示的间隔时间。在每次新页面时，重置为-1
        InAppBridgeUnionSp.setInAppShowTime(context, System.currentTimeMillis());
        dismissMessage(context);
        handleNextCacheMessage(context);
    }



    public void sendResult(Context context, boolean isSuccess) {
        Bundle bundle = new Bundle();
        bundle.putBoolean(JPushActionConstants.NotifyInApp.Action.RESULT, isSuccess);
        InAppConnect.getInstance().sendToRemoteProcess(context, bundle, JPushActionConstants.NotifyInApp.Action.SYNC_RESULT);
    }

    /**
     * 开启模板数据加载定时器监听 10s
     *
     * @param context
     */
    private void starJsListenTimer(final Context context, final PushEntity entity) {
        Logger.d(TAG, "start h5 load timeout timer listener");

        // 进行模板数据加载，设置定时器监听数据加载，超时直接放弃展示
        cancelJsListenTimer();
        loadTimeoutTimer = new InAppTimer();//创建js加载超时监听器
        loadTimeoutTimer.start(new InAppTimer.Callback() {
            @Override
            public void onFinish() {
                Logger.ww(TAG, "js load callback timeout");
                handleShowFailed(context, entity);
            }
        }, DEFAULT_TIME_OUT, 1000L);
    }

    /**
     * 取消监听定时器
     */
    private void cancelJsListenTimer() {
        if (null != loadTimeoutTimer) {
            Logger.d(TAG, "cancel js load timer");
            loadTimeoutTimer.cancel();
        }
    }

    /**
     * 是否存在正在展示inapp 消息
     *
     * @return
     */
    public boolean isMessageInflated() {
        return null != mWindowManager && mWindowManager.isInflated(mBindingWrapper);
    }


    private void handleCancelMessage(Context context, PushEntity entity) {
        try {
            Logger.d(TAG, "handleCancelMessage  msgId=" + entity.messageId);
            if (BaseInAppWrapper.NOTIFICATION_TO_IN_APP == entity.inAppType) {
                JPushReportHelper.reportMsgResult(entity.messageId, ReportStateCode.RESULT_TYPE_NOTIFY_IN_APP_CANCEL, context);
            } else {
                JPushReportHelper.reportMsgResult(context,entity.messageId, ReportStateCode.REPORT_CODE_CANCEL, JPushActionConstants.BUSINESS.INAPP);
            }
        } catch (Throwable throwable) {
            Logger.d(TAG, "handleCancelMessage  throwable=" + throwable);

        }
    }

    private void handleShowSuccess(Context context, PushEntity entity) {
        try {
            Logger.d(TAG, "handleShowSuccess  msgId=" + entity.messageId);
            NotificationHelper.sendToUserReceiver(context, JPushActionConstants.NotifyInApp.Action.ACTION_IN_APP_MSG_SHOW, entity, null);

            //判断是否是通知+inapp类型，需要转到通知
            checkIsNeedSeedToNotification(context, entity);
            if (BaseInAppWrapper.NOTIFICATION_TO_IN_APP != entity.inAppType) {
                mBindingWrapper.bindDataToView();//通知view 绑定数据
                if (BaseInAppWrapper.FULL_COUNTDOWN == entity.inAppType) {
                    InAppConnect.getInstance().receiveOnMainProcess(context, entity, InAppConnect.WHAT_COUNTDOWN);
                }
            }
            reportSuccessCode(context,entity);
            //记录已经展示的messageId;
            hadShowMessage.add(entity.messageId);
            sendResult(context, true);
            //记录通知转inapp当前曝光时间
            InAppHelper.setNotifyInAppState(context, entity.inAppMsgShowTime);
        } catch (Throwable throwable) {
            Logger.d(TAG, "handleCancelMessage  throwable=" + throwable);

        }
    }
    private void reportSuccessCode(Context context,PushEntity entity){
        if (BaseInAppWrapper.NOTIFICATION_TO_IN_APP == entity.inAppType) {
            JPushReportHelper.reportMsgResult(entity.messageId, ReportStateCode.RESULT_TYPE_NOTIFY_IN_APP_SHOW, context);
        } else {
            JPushReportHelper.reportMsgResult(context, entity.messageId, ReportStateCode.REPORT_CODE_DISPLAY_SUCCESS, JPushActionConstants.BUSINESS.INAPP);
        }
    }

    //消息处理失败
    public void handleMessageFailed(Context context, PushEntity entity) {
        try {
            Logger.d(TAG, "handleMessageFailed  msgId=" + entity.messageId);
            //判断是否是通知+inapp类型，需要转到通知
            checkIsNeedSeedToNotification(context, entity);
            //上报展示失败结果
            reportFailedCode(context, entity);
            //触发展示下一条消息
            handleNextCacheMessage(context);
        } catch (Throwable throwable) {
            Logger.d(TAG, "handleMessageFailed  throwable=" + throwable);

        }
    }

    public void handleShowFailed(Context context, PushEntity entity) {
        try {
            Logger.d(TAG, "handleShowFailed  msgId=" + entity.messageId);
            //展示失败，回调展示失败结果
            sendResult(context, false);
            //判断是否是通知+inapp类型，需要转到通知
            checkIsNeedSeedToNotification(context, entity);
            //销毁当前Message对象
            dismissMessage(context);
            //上报展示失败结果
            reportFailedCode(context, entity);
            //触发展示下一条消息
            handleNextCacheMessage(context);
        } catch (Throwable throwable) {
            Logger.d(TAG, "handleShowFailed  throwable=" + throwable);

        }

    }

    private void reportFailedCode(Context context, PushEntity entity) {
        if (BaseInAppWrapper.NOTIFICATION_TO_IN_APP == entity.inAppType) {
            JPushReportHelper.reportMsgResult(entity.messageId, ReportStateCode.RESULT_TYPE_NOTIFY_IN_APP_SHOW_FAILED, context);
        } else {
            JPushReportHelper.reportMsgResult(context, entity.messageId, ReportStateCode.REPORT_CODE_DISPLAY_FAILED, JPushActionConstants.BUSINESS.INAPP);
        }
    }

    private void handleNextCacheMessage(Context context) {
        try {
            if (context == null) {
                Logger.w(TAG, "dealNextCacheMessage param is null, context: " + context);
                return;
            }
            //当前为前台状态，继续处理缓存待处理消息
            if (AndroidUtil.isAppOnForeground(context) && !isMessageInflated()) {
                InAppConnect.getInstance().sendToRemoteProcess(context, null, JPushActionConstants.NotifyInApp.Action.HANDLE_CACHE_MESSAGE);
            }
        } catch (Throwable throwable) {
            Logger.d(TAG, "handleNextCacheMessage  throwable=" + throwable);

        }
    }

    //通知转应用内消息，需要在处理完应用内消息展示逻辑完成后(无论失败、成功)，再次判断一下是否需要展示通知
    private void checkIsNeedSeedToNotification(Context context, PushEntity entity) {
        try {
            if (context == null || entity == null) {
                Logger.w(TAG, "checkIsNeedSeedToNotification  context: " + context);
                return;
            }
            int msgType = entity.notifyInAppMsgType;
            if (msgType == MessageHelper.MSG_TYPE_NOTIFY_IN_APP_BOTH) {
                Logger.d(TAG, "start process notify message, msgType: " + entity.notifyInAppMsgType
                        + ", processName: " + AndroidUtil.getCurProcessName(context));
                Bundle bundle = new Bundle();
                bundle.putString(JPushActionConstants.ACTION.KEY.MESSAGE_CONTENT, entity != null ? entity.toJSONString() : "");
                InAppConnect.getInstance().sendToRemoteProcess(context, bundle, JPushActionConstants.NotifyInApp.Action.HANDLE_NOTIFY_MESSAGE);
            }
        } catch (Throwable throwable) {
            Logger.d(TAG, "checkIsNeedSeedToNotification  throwable=" + throwable);
        }

    }

    /**
     * 销毁in app
     *
     * @param context
     */
    private void dismissMessage(final Context context) {
        try {
            cancelJsListenTimer();
            if (Looper.getMainLooper().getThread() == Thread.currentThread()) {
                destroy(context);
            } else {
                //主线程展示释放也需要在同进程操作\
                InAppConnect.getInstance().sendToMainHandler(context, mBindingWrapper.getMessage(), InAppConnect.WHAT_INAPP_RELEASE);
            }
        } catch (Throwable ex) {
            Logger.w(TAG, "notify inapp dismiss failed, " + ex.getMessage());
        }
    }

    private void destroy(Context context) {
        if (null == mWindowManager || mBindingWrapper==null) {
            Logger.d(TAG, "notify inapp destroy wm is null");
            return;
        }

        try {
            if (Looper.getMainLooper().getThread() == Thread.currentThread()) {
                mWindowManager.destroy(context, mBindingWrapper);
                mBindingWrapper.setWrapperCallback(null);
                mBindingWrapper = null;
            } else {
                //主线程展示释放也需要在同进程操作\
                InAppConnect.getInstance().sendToMainHandler(context, mBindingWrapper.getMessage(), InAppConnect.WHAT_INAPP_RELEASE);
            }
            Logger.d(TAG, "notify inapp release completed");
        } catch (Throwable t) {
            Logger.w(TAG, "notify inapp release failed, " + t.getMessage());
        }
    }


    public void updateCountDownView(Context context, PushEntity entity) {
        try {
            if (mBindingWrapper != null) {
                mBindingWrapper.updateCountDownTime();
                InAppConnect.getInstance().receiveOnMainProcess(context, entity, InAppConnect.WHAT_COUNTDOWN);
            }
        } catch (Throwable throwable) {
            Logger.d(TAG, "handleCancelMessage  throwable=" + throwable);

        }


    }

    public static class RemoteInAppAction extends JRunnable {

        Context context;
        PushEntity pushEntity;

        public RemoteInAppAction(Context context, PushEntity entity) {
            this.context = context;
            this.pushEntity = entity;
        }

        @Override
        public void JRun() {
            try {
                if (downloadMessageResource(context, pushEntity)) {
                    InAppConnect.getInstance().sendToMainProcess(context, pushEntity,
                            JPushActionConstants.NotifyInApp.Action.MESSAGE_ARRIVED);
                    return;
                }
                //已经在子进程，同步处理失败结果
                InAppConnect.getInstance().receiveResultOnRemoteProcess(context, false);
                //把结果同步到主进程
                InAppConnect.getInstance().sendToMainProcess(context, pushEntity, JPushActionConstants.NotifyInApp.Action.HANDLE_MESSAGE_FAILED);
            } catch (Throwable t) {
                Logger.ww(TAG, "notify inapp handle failed, " + t.getMessage());
            }
        }
    }

    private static boolean downloadMessageResource(Context context, PushEntity entity) {
        if (context == null || entity == null) {
            Logger.w(TAG, "notify inapp handle param is null");
            return false;
        }
        //下载消息模板
        PushEntity resultEntity;
        if (BaseInAppWrapper.NOTIFICATION_TO_IN_APP == entity.inAppType) {
            resultEntity = InAppTplHelper.handleNotifyTemplate(context, entity);
        } else {
            resultEntity = InAppTplHelper.handleImage(context, entity);
        }
        if (null == resultEntity) {
            Logger.ww(TAG, "notify inapp tpl dl failed");
            return false;
        }
        return true;
    }

}
