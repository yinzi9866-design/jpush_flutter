package cn.jpush.android.base;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;

import org.json.JSONObject;

import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import cn.jiguang.api.JCoreManager;
import cn.jiguang.internal.JConstants;
import cn.jpush.android.api.CallBackParams;
import cn.jpush.android.api.CustomMessage;
import cn.jpush.android.api.JPushInterface;
import cn.jpush.android.api.JThirdPlatFormInterface;
import cn.jpush.android.api.NotificationMessage;
import cn.jpush.android.briage.JPushActionConstants;
import cn.jpush.android.briage.JPushGobal;
import cn.jpush.android.cache.Key;
import cn.jpush.android.cache.PushConfig;
import cn.jpush.android.cache.Sp;
import cn.jpush.android.data.JPushLocalNotification;
import cn.jpush.android.geo.GeofenceManager;
import cn.jpush.android.geo.helper.GeoControl;
import cn.jpush.android.geo.helper.GeoPullResponse;
import cn.jpush.android.helper.AddCallBackHelper;
import cn.jpush.android.helper.JCoreHelper;
import cn.jpush.android.helper.JMessageReceiverHelper;
import cn.jpush.android.helper.JPushReportHelper;
import cn.jpush.android.helper.Logger;
import cn.jpush.android.helper.MobileNumberHelper;
import cn.jpush.android.helper.ReportStateCode;
import cn.jpush.android.inapp.InAppManager;
import cn.jpush.android.inapp.cache.InAppCacheMgr;
import cn.jpush.android.inapp.connect.InAppConnect;
import cn.jpush.android.inapp.listener.InAppLifeListener;
import cn.jpush.android.local.JPushAction;
import cn.jpush.android.local.JPushConstants;
import cn.jpush.android.local.JPushResponse;
import cn.jpush.android.local.ProxyActivityAction;
import cn.jpush.android.localnotify.JPushLocalNotificationCenter;
import cn.jpush.android.message.MessageHelper;
import cn.jpush.android.message.PushEntity;
import cn.jpush.android.notification.NotificationHelper;
import cn.jpush.android.notification.NotificationRecords;
import cn.jpush.android.notification.NotificationScheduler;
import cn.jpush.android.notification.QueueHelper;
import cn.jpush.android.proto.CommonResponse;
import cn.jpush.android.proto.JPushCommands;
import cn.jpush.android.proto.MessagePush;
import cn.jpush.android.proto.TagaliasResponse;
import cn.jpush.android.service.JPushMessageReceiver;
import cn.jpush.android.statistic.JPushApiStatistics;
import cn.jpush.android.tagalias.JPushStatusUtils;
import cn.jpush.android.tagalias.TagAliasHelper;
import cn.jpush.android.tagalias.TagAliasNewProtoRetryHelper;
import cn.jpush.android.tagalias.TagAliasOperator;
import cn.jpush.android.thirdpush.PluginPlatformRidUpdate;
import cn.jpush.android.thirdpush.ThirdPushManager;
import cn.jpush.android.ui.PopWinActivityImpl;
import cn.jpush.android.ui.PushActivityImpl;
import cn.jpush.android.ups.UPSPushHelper;
import cn.jpush.android.util.ActivityUtil;
import cn.jpush.android.util.AndroidUtil;
import cn.jpush.android.util.JumpManager;
import cn.jpush.android.util.Utils;

import static cn.jpush.android.briage.JPushActionConstants.TAGALIAS.PROTO_TYPE_ALIAS;
import static cn.jpush.android.briage.JPushActionConstants.TAGALIAS.PROTO_TYPE_PROS;
import static cn.jpush.android.briage.JPushActionConstants.TAGALIAS.PROTO_TYPE_PUSH_STATUS;
import static cn.jpush.android.briage.JPushActionConstants.TAGALIAS.PROTO_TYPE_TAG;

public class JPushActionImpl extends JPushAction {
    private static final String TAG = "JPushActionImpl";

    private Boolean isInit;
    private Boolean isServiceInit;

    private Context mApplicationContext;
    private InAppLifeListener lifecycleListener = new InAppLifeListener();

    private boolean init(Context context) {
        if (isInit != null) {
            return isInit;
        }
        if (context == null) {
            Logger.ww(TAG, "context is null");
            return false;
        }
        Logger.ki(TAG, "action:init - jpush, SdkVersion:" + JPushGobal.SDK_VERSION_NAME +
                ", build id:" + JPushGobal.BUILD_ID +
                ", build type:"+JPushGobal.BUILD_TYPE_NAME + ", hash:"+JPushGobal.GIT_COMMIT_HASH);


        mApplicationContext = context.getApplicationContext();
        isInit = AndroidUtil.checkValidManifest(context);


        return isInit;
    }


    @Override
    public void onActivityLifeCallback(final Activity activity, final String lifeType) {
        try {
            switch (lifeType) {
                case "started":
                    ActivityUtil.onActivityStarted(activity);
                    lifecycleListener.onActivityStarted(activity);
                    break;
                case "resumed":
                    ActivityUtil.onActivityResumed(activity);
                    lifecycleListener.onActivityResumed(activity);
                    break;
                case "paused":
                    ActivityUtil.onActivityPaused(activity);
                    lifecycleListener.onActivityPaused(activity);
                    break;
                case "stopped":
                    ActivityUtil.onActivityStopped(activity);
                    lifecycleListener.onActivityStopped(activity);
                    break;
                case "destroyed":
                    ActivityUtil.onActivityDestroyed(activity);
                    lifecycleListener.onActivityDestroyed(activity);
                    break;
            }
        } catch (Throwable t) {
            Logger.w(TAG, "onActivityLifeCallback failed. " + t.getMessage());
        }
    }

    private void serviceInit(Context context) {
        Logger.d(TAG, "serviceInit...");
        try {
            if (isServiceInit != null) {
                return;
            }
            isServiceInit = true;
            Utils.getAppContext(context);

            //启动检查
            NotificationHelper.checkNotificationSettings(context, NotificationHelper.FROM_INIT_CHECK, true);
            JumpManager.getInstance().init(context);
            updateThirdPush(context);
            Logger.d(TAG, "google:" + JPushConstants.IG);


        } catch (Throwable throwable) {
        }
    }

    private static boolean isDone;

    public static void onLogin(Context context) {
        if (isDone) {
            return;
        }
        isDone = true;
        if (JPushConstants.SUPPORT_DY && !JPushConstants.IG) {
            if (JConstants.SDK_VERSION_INT >= 220) {
                JCoreHelper.updateDy(context, 2);
            }
        }
        int custom = PushType.getCustomType();
        int dynamic = PushType.getDynamicType();
        Logger.d(TAG, "custom:" + custom + ",dynamic:" + dynamic);
        NotificationScheduler.getInstance().update(context, null);
        JCoreHelper.reportSdkType(context, "push", custom, dynamic, JPushGobal.SDK_VERSION_CODE);
        if (JPushConstants.canGetLbsInBackGround(context)) {
            GeofenceManager.getInstance().start();
        }
        InAppCacheMgr.getInstance().init(context);
    }


    public Object getDataByCmd(Context context, int cmd) {
        if (30003 == cmd){
            return 2;
        } else if (30004 == cmd){
            int custom = PushType.getCustomType();
            return custom;
        } else if (30005 == cmd){
            int dynamic = PushType.getDynamicType();
            return dynamic;
        } else if (30006 == cmd){
            return JPushConstants.SDK_VERSION_CODE;
        }
        return null;
    }

    private void updateThirdPush(Context context) {
        try {
            Class.forName("cn.jpush.android.dy.JPushThirdDyManager").getDeclaredMethod("update", Context.class).invoke(null, context);
        } catch (Throwable throwable) {

        }
    }

    @Override
    public String getSdkVersion(String sdkType) {
        return JPushGobal.SDK_VERSION_NAME;
    }

    @Override
    public Object handleAction(Context context, String action, Object data) {
        Logger.d(TAG, "handleAction:" + action);
        try {
            if (!init(context)) {
                Logger.ke(TAG, "check config failed, will drop current action:" + action);
                return null;
            }
            if (context == null) {
                context = mApplicationContext;
            }
            if (TextUtils.isEmpty(action)) {
                Logger.w(TAG, "action is empty");
                return null;
            }
            JPushApiStatistics.getInstance().statistics(context, action);
            Bundle bundle = null;
            if (data instanceof Bundle) {
                bundle = (Bundle) data;
            }

            if (JPushActionConstants.ACTION.ACTION_ADD_CALLBACK.equals(action)){
                AddCallBackHelper.addCallBack(context, (String) data);
            }else if (action.equals(JPushActionConstants.ACTION.ACTION_INIT)) {
                serviceInit(context);
            } else if (action.equals(JPushActionConstants.ACTION.ACTION_RESUME)) {
                JPushStatusUtils.resume(context);
            } else if (action.equals(JPushActionConstants.ACTION.ACTION_STOP)) {
                JPushStatusUtils.stop(context);
            } else if (action.equals(JPushActionConstants.ACTION.ACTION_GET_PUSH_STATUS)) {
                JPushStatusUtils.getPushStatus(context);
            } else if (action.equals(JPushActionConstants.ACTION.ACTION_CHECK_STATE)) {
                JPushStatusUtils.checkState(context);
            } else if (action.equals(JPushActionConstants.ACTION.ACTION_SEND_EXCEPTION_STATS)) {
                JCoreManager.onEvent(context, JPushGobal.SDK_TYPE, 106, null, bundle);
            } else if (action.equals(JPushActionConstants.ACTION.ACTION_CLEAR_ALL_NOTIFY)) {
                NotificationHelper.cancelAllNotifications(context);
            } else if (action.equals(JPushActionConstants.ACTION.ACTION_DISABLE_PUSH)) {
                PushConfig.setNotificationEnabled(context, false);
            } else if (action.equals(JPushActionConstants.ACTION.ACTION_GEOFENCE_INTERVAL)) {
                if (bundle != null) {
                    long interval = bundle.getLong(JPushActionConstants.ACTION.KEY.INTERVAL, -1);
                    if (interval != -1) {
                        GeofenceManager.getInstance().setGeoScanInterval(interval);
                    }
                }
            } else if (action.equals(JPushActionConstants.ACTION.ACTION_SET_MAX_NUM)) {
                setMaxNotificationNum(context, bundle);
            } else if (action.equals(JPushActionConstants.ACTION.ACTION_SET_MOBILE)) {
                MobileNumberHelper.getInstance().onPushServiceMobileNubmerAction(context, bundle);
            } else if (action.equals(JPushActionConstants.ACTION.ACTION_SET_PUST_TIME)) {
                setPushTime(context, bundle);
            } else if (action.equals(JPushActionConstants.ACTION.ACTION_SET_SILENCE_TIME)) {
                setSilenceTime(context, bundle);
            } else if (action.equals(JPushActionConstants.ACTION.ACTION_UPDATE_GEOFENCE_MAXNUM)) {
                if (bundle != null) {
                    int num = bundle.getInt(JPushActionConstants.ACTION.KEY.NUM, -1);
                    if (num > 0) {
                        GeofenceManager.getInstance().setGeofenceNum(num);
                    }
                }
            } else if (action.equals(JPushActionConstants.ACTION.ACTION_ENABLE_LBS)) {
                if (bundle != null) {
                    boolean isEnable = bundle.getBoolean(JPushActionConstants.ACTION.KEY.ENABLE, true);
                    PushConfig.setGeofenceEnable(context, isEnable);
                    if (!isEnable) {
                        Logger.dd(TAG, "lbs is disabled,stop geo");
                        GeofenceManager.getInstance().stop();
                    } else {
                        Logger.dd(TAG, "lbs is enabled");
                        GeofenceManager.getInstance().start();
                    }
                }
            } else if (action.equals(JPushActionConstants.ACTION.ACTION_ENABLE_NOTIFICATION_CALL_BACK)) {
                if (bundle != null) {
                    boolean isEnable = bundle.getBoolean(JPushActionConstants.ACTION.KEY.ENABLE, false);
                    PushConfig.setNotificationCallBackEnable(context, isEnable);
                }
            } else if (action.equals(JPushActionConstants.ACTION.ACTION_ENABLE_SMART_PUSH)
                    || action.equals(JPushActionConstants.ACTION.ACTION_ENABLE_LINK_PUSH)
                    || action.equals(JPushActionConstants.ACTION.ACTION_ENABLE_DATA_INSIGHTS)
                    || action.equals(JPushActionConstants.ACTION.ACTION_ENABLE_GEO_PUSH)) {
                if (bundle != null) {
                    dealEnable(context, bundle, action);
                }
            } else if (action.equals(JPushActionConstants.ACTION.ACTION_THIRD_ENABLE)) {
                if (bundle != null) {
                    boolean isEnable = bundle.getBoolean(JPushActionConstants.ACTION.KEY.ENABLE, true);
                    boolean lastEnable = JPushGobal.isThirdEnable();
                    String curProcessName = AndroidUtil.getCurProcessName(context);
                    //多进程下才打印这个状态。单进程时已经在接口调用时设置状态了
                    if (!context.getPackageName().equals(curProcessName)) {
                        Logger.dd(TAG, "third enable:" + isEnable + ",last :" + lastEnable);
                    } else {
                        Logger.dd(TAG, "third enable:" + isEnable);
                    }
                    try {
                        JPushConstants.THIRD_ENABLE = isEnable;
                    } catch (Throwable t) {

                    }
                    if (isEnable) {
                        //触发三方的注册
                        ThirdPushManager.getInstance().triggerTokenUploadOnMainProcess(context, action, bundle);
                    } else {
                        //触发三方的解绑
                        ThirdPushManager.getInstance().unbindTokenOnMainProcess(context, action, bundle);
                    }
                }
            } else if (action.equals(JPushActionConstants.ACTION.ACTION_DELETE_GEOFENCE)) {
                if (bundle != null) {
                    String id = bundle.getString(JPushActionConstants.ACTION.KEY.ID);
                    if (!TextUtils.isEmpty(id)) {
                        GeofenceManager.getInstance().deleteGeofence(id);
                    }
                }
            } else if (action.equals(JPushActionConstants.ACTION.ACTION_SET_BADGE)) {
                if (bundle != null) {
                    int num = bundle.getInt(JPushActionConstants.ACTION.KEY.NUM);
                    Sp.set(context, Key.BadgeCurNum().set(num));
                    NotificationHelper.setBadgeNumber(context, null, num, num);
                }
            } else if (action.equals(JPushActionConstants.ACTION.ACTION_MSG)) {
                if (data instanceof JPushResponse) {
                    handleResponse(context, (JPushResponse) data);
                }
            } else if (action.equals(JPushActionConstants.ACTION.ACTION_TIMEOUT)) {
                if (bundle != null) {
                    int cmd = bundle.getInt(JPushActionConstants.ACTION.KEY.CMD, -1);
                    long rid = bundle.getLong(JPushActionConstants.ACTION.KEY.RID, -1);
                    handleTimeOut(context, cmd, rid);
                }
            } else if (action.equals(JPushActionConstants.ACTION.ACTION_TAGALIAS)) {
                TagAliasHelper.onPushServiceTagAliasAction(context, bundle);
            } else if (action.equals(JPushActionConstants.ACTION.ACTION_ADD_LOCAL_NOTIFICATION)) {
                if (bundle != null) {
                    JPushLocalNotification notification = (JPushLocalNotification) bundle.getSerializable(JPushActionConstants.ACTION.KEY.LOCAL_NOTIFY_BEAN);
                    JPushLocalNotificationCenter.getInstance(context).addInternal(context, notification);
                }
            } else if (action.equals(JPushActionConstants.ACTION.ACTION_RM_LOCAL_NOTIFICATION)) {
                if (bundle != null) {
                    long notifyId = bundle.getLong(JPushActionConstants.ACTION.KEY.LOCAL_NOTIFY_ID);
                    JPushLocalNotificationCenter.getInstance(context).remove(context, notifyId);
                }
            } else if (action.equals(JPushActionConstants.ACTION.ACTION_CLEAR_LOCAL_NOTIFICATION)) {
                JPushLocalNotificationCenter.getInstance(context).clear(context);
            } else if (action.equals(JPushActionConstants.ACTION.ACTION_SHOW_LOCAL_NOTIFICATION)) {
                if (PushConfig.isStoped(context)) {
                    Logger.dd(TAG, "push has stoped");
                } else {
                    if (bundle != null) {
                        String message = bundle.getString(JPushActionConstants.ACTION.KEY.LOCAL_NOTIFY_MESSAGE);
                        if (!TextUtils.isEmpty(message)) {
                            PushEntity pushEntity = PushEntity.parseEntity(message, context.getPackageName(), JCoreHelper.getAppKey(context), 0);
                            if (pushEntity != null) {
                                pushEntity.parseNotification(context);
                                NotificationHelper.processMessage(context, pushEntity);
                            }
                        } else {
                            Logger.d(TAG, "local message is empty");
                        }
                    }
                }

            } else if (action.equals(JPushActionConstants.ACTION.ACTION_SET_CUSTOM_NOTIFICATION)) {
                if (bundle != null) {
                    int builderId = bundle.getInt(JPushActionConstants.ACTION.KEY.CUSTOM_NOTIFY_BUILDER_ID, -1);
                    String buildString = bundle.getString(JPushActionConstants.ACTION.KEY.CUSTOM_NOTIFY_BUILDER_STRING);
                    Logger.d(TAG, "builderId:" + builderId + ",buildString:" + buildString);
                    if (builderId >= 0 && !TextUtils.isEmpty(buildString)) {
                        PushConfig.setCustomBuilder(context, builderId + "", buildString);
                    }
                }
            } else if (JPushActionConstants.ACTION.ACTION_THIRD_PUSH_UPLOAD_REGID.equals(action)) {
                if (bundle != null) {
                    ThirdPushManager.getInstance().uploadOnServiceProcess(context, bundle);
                }
            } else if (JThirdPlatFormInterface.ACTION_PLUGIN_PALTFORM_ON_MESSAGING.equals(action)) {
                String appId = bundle.getString("appId");
                String senderId = bundle.getString("senderId");
                String jMessageExtra = bundle.getString("JMessageExtra");

                byte romType = bundle.getByte(JThirdPlatFormInterface.KEY_PLATFORM);
                Logger.d(TAG, "appId:" + appId + ",senderId:" + senderId + ",JMessageExtra:" + jMessageExtra + ", romType: " + romType);
                if (TextUtils.isEmpty(jMessageExtra)) {
                    return null;
                }
                if (TextUtils.isEmpty(appId)) {
                    appId = context.getPackageName();
                }
                if (TextUtils.isEmpty(senderId)) {
                    senderId = JCoreHelper.getAppKey(context);
                }
                //TODO msgId
                MessageHelper.processMessage(context, MessageHelper.MSG_TYPE_JSON, jMessageExtra, appId, senderId, 0, romType);
            } else if (JPushActionConstants.ACTION.ACTION_CHANGE_FORGROUND.equals(action)) {
                if (bundle != null) {
                    boolean aBoolean = bundle.getBoolean(JPushActionConstants.ACTION.KEY.KEY_FOREGROUND_STAT);
                    //从未知切换到前台，需重新触发一次地理围栏.如果之前已经触发过。内部会拦截
                    if (JPushConstants.isForeGround == JPushConstants.FORE_GROUND_UNKNOWN && aBoolean) {
                        Logger.d(TAG, "first in foreground");
                        GeofenceManager.getInstance().start();
                    }
                    JPushConstants.isForeGround = aBoolean ? JPushConstants.FORE_GROUND : JPushConstants.FORE_GROUND_NO;
                    Logger.d(TAG, "change foregroud:" + JPushConstants.isForeGround);
                    if (aBoolean) {
                        NotificationHelper.checkNotificationSettings(context, NotificationHelper.FROM_CHANGE, false);
                    }
                }
            } else if (action.equals(JPushActionConstants.ACTION.ACTION_GET_CONNECTED)) {
                boolean tcpConnected = JPushConstants.isTcpConnected();
                NotificationHelper.sendCmdMsgToUser(context, JPushActionConstants.Notification.CMD_CHECK_CONNECTION, tcpConnected ? 0 : 1, tcpConnected ? "connected" : "not connect");
            } else if (action.equals(JPushActionConstants.ACTION.ACTION_GET_REGISTION_ID)) {
                String registrationID = JCoreHelper.getRegistrationID(context);
                NotificationHelper.sendCmdMsgToUser(context, JPushActionConstants.Notification.CMD_CHECK_REGISTION_ID, 0, registrationID);
            } else if (action.equals(JPushActionConstants.ACTION.SEND_PLATFORM)) {
                ThirdPushManager.getInstance().syncPlatformsOnServiceProcess(context, bundle);
            } else if (JPushActionConstants.ACTION.ACTION_ON_EVENT.equals(action)) {
                try {
                    if (bundle != null) {
                        int eventType = bundle.getInt(JPushActionConstants.ACTION.KEY.TYPE);
                        int code = bundle.getInt(JPushActionConstants.ACTION.KEY.CODE);
                        String msg = bundle.getString(JPushActionConstants.ACTION.KEY.MSG);
                        Logger.d(TAG, "eventType:" + eventType + ",code:" + code + ",msg:" + msg);
                        //-1 连接断开 0 注册 1 登录 2000 ups反注册
                        if (eventType == -1 || eventType == 0 || eventType == 1 || eventType == JPushActionConstants.Notification.CMD_UPS_UN_REGISTER || eventType == JPushActionConstants.Notification.CMD_UPS_REGISTER || eventType == JPushActionConstants.Notification.CMD_UPS_REGISTER_FAILED) {
                            if (eventType == JPushActionConstants.Notification.CMD_UPS_UN_REGISTER || eventType == JPushActionConstants.Notification.CMD_UPS_REGISTER || eventType == 0 || eventType == JPushActionConstants.Notification.CMD_UPS_REGISTER_FAILED) {
                                if (eventType == JPushActionConstants.Notification.CMD_UPS_UN_REGISTER) {
                                    //反注册
                                    Sp.set(context, Key.UPSRegister().set(false));
                                    UPSPushHelper.upsCallBack(context, 0, JPushActionConstants.UPS_ACTION.ACTION_UN_REGISTER, code, msg);
                                    return null;
                                }
                                Sp.set(context, Key.UPSRegister().set(true));
                                //已经注册过了，不做其他回调动作
                                if ((code != 1 && eventType == JPushActionConstants.Notification.CMD_UPS_REGISTER) || eventType == JPushActionConstants.Notification.CMD_UPS_REGISTER_FAILED) {
                                    //注册结果直接回调
                                    UPSPushHelper.upsCallBack(context, 0, JPushActionConstants.UPS_ACTION.ACTION_REGISTER, code, msg);
                                    return null;
                                }
                                if (eventType == 0) {
                                    UPSPushHelper.upsCallBack(context, 0, JPushActionConstants.UPS_ACTION.ACTION_REGISTER, code, msg);
                                }
                            }
                            NotificationHelper.sendCmdMsgToUser(context, eventType, code, msg);
                            if (eventType == 1) {//登录
                                JPushConstants.setTcpConnected(true);
                                JPushStatusUtils.setTcpConnected(context, true);
                                onLogin(context);
                                ThirdPushManager.getInstance().uploadRegIdAfterLoginOnServiceProcess(context);

                                GeofenceManager.getInstance().onLogin();
                                JPushApiStatistics.getInstance().reportApiStatistics();
                                TagAliasNewProtoRetryHelper.getInstance().sendCacheData(context);

                            } else if (eventType == -1) {//断开连接
                                JPushConstants.setTcpConnected(false);
                                JPushStatusUtils.setTcpConnected(context, false);

                                GeofenceManager.getInstance().onTcpDisconnected();
                            }
                        } else if (eventType == 19) {
                            JPushLocalNotificationCenter.getInstance(context).onHeartBeat(context);
                        } else if (eventType == 35) {
                            NotificationHelper.sendCmdMsgToUser(context, JPushActionConstants.Notification.CMD_GET_APP_LIST, 0, "");
                        } else if (eventType == JPushActionConstants.Notification.CMD_TCP_STATE) {
//                            NotificationHelper.sendCmdMsgToUser(context, eventType, code, msg, null);
                            Logger.d("debug_110","CMD_TCP_STATE code="+code);
                            boolean state = code == 0;
                            PushConfig.setTcpState(context, state);
                            JPushStatusUtils.setTcpState(context, state);
                        }
                    }
                } catch (Throwable throwable) {
                    Logger.w(TAG, "onEvent failed:" + throwable.getMessage());
                }
            } else if (JPushActionConstants.ACTION.ACTION_HANDLE_MESSAGE.equals(action)) {

            } else if (JPushActionConstants.ThirdPush.ACTION_THIRD_INIT.equals(action)) {
                ThirdPushManager.getInstance().registerOnMainProcess(context, bundle, action);
            } else if (JPushActionConstants.ThirdPush.ACTION_THIRD_RESUME.equals(action)) {
                ThirdPushManager.getInstance().resumePushOnMainProcess(context, action);
            } else if (JPushActionConstants.ThirdPush.ACTION_THIRD_STOP.equals(action)) {
                ThirdPushManager.getInstance().stopPushOnMainProcess(context, action);
            } else if (JPushActionConstants.ThirdPush.ACTION_CLEAR_ALL_NOTIFY.equals(action)) {
                ThirdPushManager.getInstance().clearAllNotificationOnMainProcess(context, action);
            } else if (JPushActionConstants.ACTION.ACTION_CLEAR_NOTIFICATION_BY_ID.equals(action)) {
                if (bundle != null) {
                    int notificationId = bundle.getInt(JPushActionConstants.ACTION.KEY.ID);
                    ThirdPushManager.getInstance().clearNotificationOnMainProcess(context, notificationId, action);
                }
            } else if (JPushActionConstants.ThirdPush.ACTION_THIRD_ACTION.equals(action)) {
                if (bundle != null) {
                    String thirdAction = bundle.getString(JPushActionConstants.ThirdPush.KEY_ACTION);
                    ThirdPushManager.getInstance().doActionOnMainProcess(context, thirdAction, bundle, action);
                }
            } else if (JPushActionConstants.ACTION.ACTION_SET_TTHIRD_TTOKEN.equals(action)) {
                if (null != bundle) {
                    String token = bundle.getString(JPushActionConstants.ACTION.KEY.THIRD_TTOKEN);
                    ThirdPushManager.getInstance().uploadThirdTokenFromUserOnMainProcess(context, token, action);
                }
            } else if (JPushActionConstants.ACTION.ACTION_DY_REGISTER.equals(action)) {
                ThirdPushManager.getInstance().registerAndConfigureSDKOnMainProcess(context, bundle.getString(JPushActionConstants.ACTION.KEY.DEV_KEY), action);
            } else if (JPushActionConstants.ACTION.ACTION_THIRD_UNBIND.equals(action)) {
                ThirdPushManager.getInstance().unbindOnServiceProcess(context, bundle);
            } else if (JPushActionConstants.ACTION.ACTION_SYNC_FRAGMENT_LIEF.equals(action)) {
                if (bundle != null) {
                    String target = bundle.getString(JPushActionConstants.ACTION.KEY.ACTIVITY_NAME);
                    boolean state = bundle.getBoolean(JPushActionConstants.ACTION.KEY.STATE);
                    try {
                        Activity activity = InAppLifeListener.getActivity(context);
//                        if (activity == null) {
//                            activity = AndroidUtil.getCurrentActivity(context);
//                        }
                        String activityClass = "";
                        if (activity != null) {
                            activityClass = activity.getClass().getCanonicalName();
                        }
                        if (state) {
                            target = activityClass + "&" + target;
                            InAppManager.getInstance().onTargetChange(context, true, target);
                        } else {
                            InAppManager.getInstance().onActivityDestroy(context, activityClass);
                        }
                    } catch (Throwable throwable) {

                    }
                }
            } else if (JPushActionConstants.ACTION.ACTION_DELAY_NOTIFY.equals(action)) {
                NotificationScheduler.getInstance().update(context, null);
            } else if (JPushActionConstants.UPS_ACTION.ACTION_TURN_ON.equals(action)) {
                if (bundle != null) {
                    int rid = bundle.getInt(UPSPushHelper.KEY_RID);
                    if (PushConfig.checkStoped(context, 1)) {
                        UPSPushHelper.upsCallBack(context, rid, JPushActionConstants.UPS_ACTION.ACTION_TURN_ON, 1, JCoreHelper.getRegistrationID(context));
                        return null;
                    }
                    UPSPushHelper.upsCallBack(context, rid, JPushActionConstants.UPS_ACTION.ACTION_TURN_ON, 0, JCoreHelper.getRegistrationID(context));
                }

                PushConfig.setUPSState(context, true);
                JCoreManager.onEvent(context, JPushGobal.SDK_TYPE, 1, null, null);
            } else if (JPushActionConstants.UPS_ACTION.ACTION_UN_REGISTER.equals(action)) {

            } else if (JPushActionConstants.UPS_ACTION.ACTION_TURN_OFF.equals(action)) {
                if (bundle != null) {
                    int rid = bundle.getInt(UPSPushHelper.KEY_RID);
                    if (PushConfig.checkStoped(context, 1)) {
                        UPSPushHelper.upsCallBack(context, rid, JPushActionConstants.UPS_ACTION.ACTION_TURN_OFF, 1, JCoreHelper.getRegistrationID(context));
                        return null;
                    }
                    UPSPushHelper.upsCallBack(context, rid, JPushActionConstants.UPS_ACTION.ACTION_TURN_OFF, 0, JCoreHelper.getRegistrationID(context));
                }
                PushConfig.setUPSState(context, false);
                JCoreManager.onEvent(context, JPushGobal.SDK_TYPE, 0, null, null);
            } else if (JPushActionConstants.NotifyInApp.Action.HANDLE_CACHE_MESSAGE.equals(action)) {
                InAppConnect.getInstance().checkCacheOnRemoteProcess(context);
            } else if (JPushActionConstants.NotifyInApp.Action.SYNC_TARGET.equals(action)) {
                if (bundle != null) {
                    String target = bundle.getString(JPushActionConstants.ACTION.KEY.MESSAGE_TARGET);
                    InAppConnect.getInstance().onTargetChangeOnRemoteProcess(context, target);
                }
            } else if (JPushActionConstants.NotifyInApp.Action.SYNC_RESULT.equals(action)) {
                if (bundle != null) {
                    InAppConnect.getInstance().receiveResultOnRemoteProcess(context, bundle.getBoolean(JPushActionConstants.NotifyInApp.Action.RESULT));
                }
            } else if (JPushActionConstants.NotifyInApp.Action.HANDLE_NOTIFY_MESSAGE.equals(action)) {
                //通知转Inapp，处理通知展示
                if (bundle != null) {
                    String msgData = bundle.getString(JPushActionConstants.ACTION.KEY.MESSAGE_CONTENT);
                    if (!TextUtils.isEmpty(msgData)) {
                        PushEntity entity = PushEntity.parseJSONString(msgData);
                        if (null != entity) {
                            InAppConnect.getInstance().processPushOnRemoteProcess(context, entity);
                        }
                    }
                }
                return null;
            }
        } catch (Throwable throwable) {
            Logger.e(TAG, "handleAction failed:" + throwable.getMessage());
        }
        return null;
    }

    private static int GPS = 1000;
    private static int APP_LIST = 1001;
    private static int BLUE_TOOTH = 1014;

    private void dealEnable(Context context, Bundle bundle, String action) {
        boolean isUserEnable = bundle.getBoolean(JPushActionConstants.ACTION.KEY.ENABLE, true);
        ArrayList<Integer> enable = new ArrayList<>();
        ArrayList<Integer> disable = new ArrayList<>();
//        boolean isNeedReport = false;
//        String type = "";
        if (JPushActionConstants.ACTION.ACTION_ENABLE_SMART_PUSH.equals(action)) {
//            isNeedReport = isUserEnable ^ PushConfig.isSmartPushEnable(context);
//            type = JPushReportHelper.SMART;
            PushConfig.setSmartPushEnable(context, isUserEnable);
            boolean linkMergeEnable = PushConfig.isLinkMergeEnable(context);
            boolean geoPushEnable = PushConfig.isGeofenceEnable(context);
            boolean dataInsightsEnable = PushConfig.isDataInsightsEnable(context);
            Logger.d(TAG, "ACTION_ENABLE_SMART_PUSH");
            if (isUserEnable || linkMergeEnable || dataInsightsEnable) {
                enable.add(APP_LIST);
            } else {
                disable.add(APP_LIST);
            }
            if (isUserEnable || geoPushEnable || dataInsightsEnable) {
                enable.add(GPS);
                enable.add(BLUE_TOOTH);
            } else {
                disable.add(GPS);
                disable.add(BLUE_TOOTH);
            }
        } else if (JPushActionConstants.ACTION.ACTION_ENABLE_GEO_PUSH.equals(action)) {
//            isNeedReport = isUserEnable ^ PushConfig.isGeofenceEnable(context);
            PushConfig.setGeofenceEnable(context, isUserEnable);
//            type = JPushReportHelper.GEO;
            Logger.d(TAG, "ACTION_ENABLE_GEO_PUSH");
            boolean dataInsightsEnable = PushConfig.isDataInsightsEnable(context);
            boolean smartPushEnable = PushConfig.isSmartPushEnable(context);
            if (isUserEnable || smartPushEnable || dataInsightsEnable) {
                enable.add(GPS);
                enable.add(BLUE_TOOTH);
            } else {
                disable.add(GPS);
                disable.add(BLUE_TOOTH);
            }
        } else if (JPushActionConstants.ACTION.ACTION_ENABLE_LINK_PUSH.equals(action)) {
//            isNeedReport = isUserEnable ^ PushConfig.isLinkMergeEnable(context);
            PushConfig.setLinkMergeEnable(context, isUserEnable);
//            type = JPushReportHelper.LINK;
            Logger.d(TAG, "ACTION_ENABLE_LINK_PUSH");
            boolean dataInsightsEnable = PushConfig.isDataInsightsEnable(context);
            boolean smartPushEnable = PushConfig.isSmartPushEnable(context);
            if (isUserEnable || smartPushEnable || dataInsightsEnable) {
                enable.add(APP_LIST);
            } else {
                disable.add(APP_LIST);
            }
        } else if (JPushActionConstants.ACTION.ACTION_ENABLE_DATA_INSIGHTS.equals(action)) {
            PushConfig.setDataInsightsEnable(context, isUserEnable);
            boolean linkMergeEnable = PushConfig.isLinkMergeEnable(context);
            boolean geoPushEnable = PushConfig.isGeofenceEnable(context);
            boolean smartPushEnable = PushConfig.isSmartPushEnable(context);
            Logger.d(TAG, "ACTION_ENABLE_DATA_INSIGHTS ");
            if (isUserEnable || smartPushEnable || linkMergeEnable) {
                enable.add(APP_LIST);
            } else {
                disable.add(APP_LIST);
            }
            if (isUserEnable || smartPushEnable || geoPushEnable) {
                enable.add(GPS);
                enable.add(BLUE_TOOTH);
            } else {
                disable.add(GPS);
                disable.add(BLUE_TOOTH);
            }
       }
        Logger.d(TAG, "enable=" + enable);
        Logger.d(TAG, "disable=" + disable);
        if (enable.size() != 0 || disable.size() != 0) {
            bundle.putIntegerArrayList("enable_c_c", enable);
            bundle.putIntegerArrayList("disable_c_c", disable);
            JCoreManager.onEvent(context, JPushGobal.SDK_TYPE, 111, null, bundle);
        }
    }

    @Override
    public Object beforLogin(Context context, String s, int loginVer, String filedName) {
        init(context);
        if (context == null) {
            Logger.e(TAG, "context was null");
            return null;
        }
        if (TextUtils.isEmpty(filedName)) {
            Logger.e(TAG, " filed name was empty");
            return null;
        }
        if ("platformtype".equals(filedName)) {
            if (loginVer >= 16) { //登录协议版本号16才开始增加此字段
                return ThirdPushManager.getInstance().getPlatformsOnServiceProcess(context);
            }
        } else if ("platformregid".equals(filedName)) {
            return ThirdPushManager.getInstance().getThirdTokenOnServiceProcess(context);
        }
        return null;
    }

    @Override
    public void handleNotificationIntent(Context context, Intent intent) {
        Logger.d(TAG, "handleNotificationIntent: intent:"+intent);
        if (!NotificationHelper.checkData(context, intent)) {
            return;
        }
        if (JumpManager.getInstance().handleCustomButtonClick(context,intent)) {
            Logger.d(TAG, "handleCustomButtonClick: ok");
            return;
        }

        PushEntity pushEntity = NotificationHelper.parsePushEntityFromIntent(context, intent);
        Logger.i(TAG, "handleNotificationIntent:" + pushEntity);
        if (null == pushEntity) {
            JumpManager.getInstance().handleThirdNotificationClick(context, intent);
            Logger.i(TAG, "handleNotificationIntent handleOpenClick");
            return;
        }

        if (JPushActionConstants.Notification.ACTION_NOTIFICATION_OPENED.equals(intent.getAction())) {
            JumpManager.getInstance().handleNotificationClick(context, pushEntity, intent);
        } else if (JPushActionConstants.Notification.ACTION_NOTIFICATION_DISMISS.equals(intent.getAction())){
            JumpManager.getInstance().handleNotificationDismiss(context, pushEntity, intent);
        }else {
            NotificationHelper.sendToUserReceiver(context, intent.getAction(), pushEntity, intent);
        }
    }

    @Override
    public void onJPushMessageReceive(Context context, JPushMessageReceiver jPushMessageReceiver, Intent intent) {
        JMessageReceiverHelper.getInstance().onReceive(context, jPushMessageReceiver, intent);
    }

    @Override
    public void onJPushMessageReceive(Context context, String method, String arg, Bundle bundle) {
        if (bundle == null) {
            return;
        }
        try {
            Intent intent = AndroidUtil.bundleToIntent(bundle);
            JMessageReceiverHelper.getInstance().onReceive(context, JPushConstants.getPushMessageReceiver(context), intent);
        } catch (Throwable throwable) {
        }

    }


    @Override
    public void onMessage(Context context, CustomMessage customMessage) {
        JMessageReceiverHelper.sendCustomMessageToApp(context, customMessage);
    }

    @Override
    public void onNotifyMessageOpened(Context context, NotificationMessage message) {
        JMessageReceiverHelper.sendBroadCastToApp(context, message, JPushInterface.ACTION_NOTIFICATION_OPENED);
    }

    @Override
    public void onNotifyMessageArrived(Context context, NotificationMessage message) {
        JMessageReceiverHelper.sendBroadCastToApp(context, message, JPushInterface.ACTION_NOTIFICATION_RECEIVED);
    }

    @Override
    public void onMultiAction(Context context, Intent intent) {
        JMessageReceiverHelper.sendMultiActionToApp(context, intent);
    }

    @Override
    public void onTagAliasResponse(Context context, long rid, int errorCode, Intent intent) {
        TagAliasOperator.getInstance().onTagAliasResponse(context.getApplicationContext(), rid, errorCode, intent);
    }

    @Override
    public ProxyActivityAction getPopWinActivity(Context context) {
        return new PopWinActivityImpl();
    }

    @Override
    public ProxyActivityAction getPushActivity(Context context) {
        return new PushActivityImpl();
        //联盟广告使用自身pushActivity实现
       /* Object pushActivity = JPush2JUnionAdBridge.getPushActivity();
        if(pushActivity instanceof ProxyActivityAction){
            return (ProxyActivityAction)pushActivity;
        }

        return null;*/
    }

    @Override
    public void setAliasAndTags(Context context, String alias, Set<String> tags, CallBackParams callback) {
        TagAliasHelper.setAliasAndTags(context, alias, tags, callback);
    }

    public void onInAppMessageShow(Context context, NotificationMessage message) {
        JMessageReceiverHelper.sendBroadCastToApp(context, message, JPushInterface.ACTION_IN_APP_MSG_SHOW);
    }

    public void onInAppMessageClick(Context context, NotificationMessage message) {
        JMessageReceiverHelper.sendBroadCastToApp(context, message, JPushInterface.ACTION_IN_APP_MSG_CLICK);
    }

    private static void handleTimeOut(Context context, int cmd, long rid) {
        Logger.dd(TAG, "handleTimeOut cmd=" + cmd + ", rid="+rid);
        switch (cmd) {
            case JPushCommands.PushStatus.CMD:
            case JPushCommands.TagAlias.CMD:
            case JPushCommands.Tag.CMD:
            case JPushCommands.Alias.CMD:
            case JPushCommands.Pros.CMD:
                TagAliasNewProtoRetryHelper.TagAliasCacheNode tagAliasCacheNode = TagAliasNewProtoRetryHelper.getInstance().onTagAliasTimeOut(rid);
                int protoType = JPushActionConstants.TAGALIAS.PROTO_TYPE_DEFAULT;
                if (null != tagAliasCacheNode){
                    protoType = tagAliasCacheNode.protoType;
                    int actionType = tagAliasCacheNode.actionType;
                    TagAliasHelper.NotifyTagAliasError(context, protoType, JPushInterface.ErrorCode.TIMEOUT, rid, actionType);
                } else {
                    TagAliasHelper.NotifyTagAliasError(context, protoType, JPushInterface.ErrorCode.TIMEOUT, rid);
                }
                break;
            case JPushCommands.RefreshPluginPlatformRegID.CMD:
                PluginPlatformRidUpdate.getInstance().onUpdateRidTimeout(context, rid);
                break;
            case JPushCommands.UserCtrl.CMD:
                MobileNumberHelper.getInstance().onMobilenumberResponse(context, rid, JPushInterface.ErrorCode.TIMEOUT);
                break;
            case JPushCommands.GeoPull.CMD:
                GeofenceManager.getInstance().onPullResponse(rid, JPushInterface.ErrorCode.TIMEOUT, null);
                break;
        }
    }

    private static void handleResponse(Context context, JPushResponse jPushResponse) {
        Logger.dd(TAG, "action:handleMsg:" + jPushResponse);
        if (null == jPushResponse) return;

        switch (jPushResponse.getCmd()) {
            case JPushCommands.TagAlias.CMD:
            case JPushCommands.Tag.CMD:
            case JPushCommands.Alias.CMD:
            case JPushCommands.Pros.CMD:
            case JPushCommands.PushStatus.CMD:
                TagaliasResponse tagaliasResponse = new TagaliasResponse(jPushResponse);
                int protoType;
                switch (jPushResponse.getCmd()) {
                    case JPushCommands.Tag.CMD:
                        protoType = PROTO_TYPE_TAG;
                        break;
                    case JPushCommands.Pros.CMD:
                        protoType = PROTO_TYPE_PROS;
                        break;
                    case JPushCommands.PushStatus.CMD:
                        protoType = PROTO_TYPE_PUSH_STATUS;
                        break;
                    default:
                        protoType = PROTO_TYPE_ALIAS;
                        break;
                }
                TagAliasHelper.onRecvTagAliasCallBack(context, tagaliasResponse.getAction(), protoType, jPushResponse.getRquestId(), tagaliasResponse.code, tagaliasResponse.status);
                break;
            case JPushCommands.PushMessage.CMD:
                MessagePush messagePush = new MessagePush(jPushResponse);
                if (PushConfig.isStoped(context)) {  //stop状态下，非tag alias response都不做处理
                    Logger.d(TAG, "JPush was stoped");
                    if (messagePush.getMsgType() != MessageHelper.MSG_TYPE_TAGALIAS_RESPONSE) {
                        return;
                    }
                }
                MessageHelper.doMessage(context, messagePush);
                break;
            case JPushCommands.RefreshPluginPlatformRegID.CMD:
                CommonResponse refreshRidResponse = new CommonResponse(jPushResponse);
                if (refreshRidResponse.getCode() == 0) {
                    PluginPlatformRidUpdate.getInstance().onUpdateRidSuccess(context, jPushResponse.getRquestId());
                } else {
                    PluginPlatformRidUpdate.getInstance().onUpdateRidFailed(context, jPushResponse.getRquestId(), refreshRidResponse.getCode());
                }
                break;
            case JPushCommands.UserCtrl.CMD:
                CommonResponse commonResponse = new CommonResponse(jPushResponse);
                MobileNumberHelper.getInstance().onMobilenumberResponse(context, commonResponse.getRquestId(), commonResponse.getCode());
                break;
            case JPushCommands.GeoControl.CMD:
                GeoControl geoControl = new GeoControl(jPushResponse);
                GeofenceManager.getInstance().geoControl(geoControl);
                break;
            case JPushCommands.GeoPull.CMD:
                GeoPullResponse geoPullResponse = new GeoPullResponse(jPushResponse);
                GeofenceManager.getInstance().onPullResponse(jPushResponse.getRquestId(), 0, geoPullResponse);
                break;
            case JPushCommands.Ctrl.CMD:
                JSONObject ctrlJson = parseBundle2Json(jPushResponse.getBody());
                if (ctrlJson != null) {
                    int cmd = ctrlJson.optInt("cmd");
                    switch (cmd) {
                        case 56:
                            GeofenceManager.getInstance().dealCtrl(ctrlJson);
                            break;
                        case 57:
                            if (!JPushConstants.IG) {
                            }
                            break;
                        case 59:
                            dealCancelNotification(context, ctrlJson);
                            break;
                        case 60:
                            NotificationHelper.checkNotificationSettings(context, NotificationHelper.FROM_CTRL, true);
                            break;
                        default:
                            Logger.d(TAG, "Unknown command for ctrl");
                            break;
                    }
                }
                break;
            default:
                // SimpleLog.warn("Unknown command for parsing inbound.");
                Logger.w(TAG, "Unknown command for parsing inbound. Union AD cmd: " + jPushResponse.getCmd());
        }
    }

    private static void dealCancelNotification(Context context, JSONObject ctrlJson) {
        try {
            JSONObject contentJson = ctrlJson.getJSONObject("content");
            String ids = contentJson.optString("ids");
            if (TextUtils.isEmpty(ids)) {
                return;
            }
            Logger.d(TAG, "dealCancelNotification ids=" + ids);
            String[] idArray = ids.split(",");
            List<String> idList = new LinkedList<>();
            // 与后台确认，撤回命令只会下发单个msgid，如果撤回的是overridemsgid，或者撤回的msgid有对应的overridemsgid，那么会下发两个id，顺序是{overridemsgid，msgid}
            for (String id : idArray) {
                if (!TextUtils.isEmpty(id)) {
                    // 只要在本地缓存（缓存70条）找到了同样的msg_id 则认为是通过极光通道下来的通知或者消息
                    // 没有找到的话，可能是从缓存被清理了，或者是厂商通道来的，如果清除通知记录里也没有，暂且统计为厂商的msg id
                    if (NotificationRecords.isInHistory(context, id)) {
                        int notificationID = NotificationHelper.getNotificationID(id, ThirdPushManager.PLATFORM_UNKNOW);
                        Logger.d(TAG, "message id:" + id + " is in local history ,try cancel notificationID : " + notificationID);
                        boolean isShow = NotificationHelper.checkNotficationShow(context, notificationID);
                        if (isShow) {
                            NotificationHelper.cancelNotification(context, notificationID);
                            String reportMsgId = id;
                            if (idArray.length == 2) {
                                reportMsgId = idArray[1];
                            }
                            JPushReportHelper.reportMsgResult(reportMsgId, ReportStateCode.RESULT_TYPE_NOTIFACTION_CLEAR, context);
                        }
                    } else if (!NotificationRecords.isAlreadyCancel(context, id, null, MessageHelper.MESSAGE_TYPE_NOTIFICATION)) {
                        byte sdkType = ThirdPushManager.getInstance().clearThirdNotificaitonOnServiceProcess(context, id);
                        Logger.d(TAG, "message id:" + id + " may be ospush channel,try cancel by sdkType: " + sdkType);
                        if (sdkType != -1) {
                            JPushReportHelper.reportThirdSDKMsgActionResult(id, "", sdkType, ReportStateCode.RESULT_TYPE_THIRD_NOTIFACTION_CLEAR, context);
                        }
                    } else {
                        Logger.d(TAG, "dealCancelNotification , do nothing ");
                    }
                    idList.add(id);
                }
            }

            InAppConnect.getInstance().receiveCancelCmd(context, ids);

            NotificationRecords.saveCancelIds(context, idList, -1);
        } catch (Throwable e) {
            Logger.w(TAG, "dealCancelNotification e:" + e);
        }
    }


    //解析命令下发的Json
    private static JSONObject parseBundle2Json(ByteBuffer byteBuffer) {
        try {
            ByteBuffer body = ByteBuffer.wrap(byteBuffer.array());
            body.getLong();
            short len = body.getShort();
            byte[] bytes = new byte[len];
            body.get(bytes);
            String content = new String(bytes, JPushGobal.ENCODING_UTF_8);
            Logger.d(TAG, "parseBundle2Json content: " + content);
            return new JSONObject(content);
        } catch (Exception e) {
            Logger.w(TAG, "parseBundle2Json exception:" + e.getMessage());
        }
        return null;
    }

    private static void setMaxNotificationNum(Context context, Bundle bundle) {
        if (bundle == null) {
            Logger.w(TAG, "[setMaxNotificationNum] bundle is bull");
            return;
        }
        int num = bundle.getInt(JPushActionConstants.ACTION.KEY.NUM);
        Logger.dd(TAG, "action:setMaxNotificationNum :" + num);
        int numInQueue = QueueHelper.queueSize();
        Logger.v(TAG, "number in queue: " + numInQueue);
        if (num < numInQueue) {
            int numToDes = numInQueue - num;
            Logger.v(TAG, "decreaseNotification:" + numToDes);
            NotificationHelper.decreaseNotificationQueue(context, numToDes);
        }
        PushConfig.setNotificationMaxNum(context, num);
    }

    private static void setSilenceTime(Context context, Bundle bundle) {
        if (bundle == null) {
            Logger.w(TAG, "[setSilenceTime] bundle is bull");
            return;
        }
        String pushTimes = bundle.getString(JPushActionConstants.ACTION.KEY.PUSH_TIME);
        Logger.dd(TAG, "action:setSilenceTime pushTime:" + pushTimes);
        PushConfig.setSilencePushTime(context, pushTimes);
    }

    private static void setPushTime(Context context, Bundle bundle) {
        if (bundle == null) {
            Logger.w(TAG, "[setPushTime] bundle is bull");
            return;
        }
        PushConfig.setNotificationEnabled(context, true);
        String pushTimes = bundle.getString(JPushActionConstants.ACTION.KEY.PUSH_TIME);
        String timeSliceReg = "([0-9]|1[0-9]|2[0-3])\\^([0-9]|1[0-9]|2[0-3])";
        String matchReg = "([0-6]{0,7})_((" + timeSliceReg + ")|(" + timeSliceReg + "-)+(" + timeSliceReg + "))";
        Pattern pattern = Pattern.compile(matchReg);
        Matcher matcher = pattern.matcher(pushTimes);
        if (matcher.matches()) {
            String preTimes = PushConfig.getPushTime(context);
            if (pushTimes.equals(preTimes)) {
                Logger.dd(TAG, "Already SetPushTime, give up - " + preTimes);
                return;
            }
            Logger.dd(TAG, "action:setPushTime pushTime:" + pushTimes);
            PushConfig.setPushTime(context, pushTimes);
        } else {
            Logger.ee(TAG, "Invalid time format - " + pushTimes);
        }
    }

    /**
     * Push SDK 类型常量及判断
     */
    public static class PushType {
        /**
         * SDK包类型常量
         * 0：通用版本
         * 1：Google Play版本/ios noidfa版本
         * 2：其它定制SDK版本
         */
        public static final int CUSTOM_TYPE_NORMAL = 0;
        public static final int CUSTOM_TYPE_GOOGLE_PLAY = 1;
        public static final int CUSTOM_TYPE_CUSTOM = 2;

        /**
         * SDK支持动态加载情况常量
         * 0：本地不支持动态加载
         * 1：本地支持动态加载
         * 2：从云端下载的动态加载sdk
         */
        public static final int DYNAMIC_TYPE_NONE = 0;
        public static final int DYNAMIC_TYPE_LOCAL = 1;
        public static final int DYNAMIC_TYPE_CLOUD = 2;

        /**
         * 获取 Push SDK 自定义类型值
         * @return int 自定义类型值
         */
        public static int getCustomType() {
            if (JPushConstants.IG) {
                return CUSTOM_TYPE_GOOGLE_PLAY;
            } else if (!TextUtils.isEmpty(JPushConstants.SDK_NAME)) {
                return CUSTOM_TYPE_CUSTOM;
            }
            return CUSTOM_TYPE_NORMAL;
        }

        /**
         * 获取 Push SDK 动态类型值
         * @return int 动态类型值
         */
        public static int getDynamicType() {
            if (JConstants.SUPPORT_DY && !JPushConstants.IG && JConstants.SDK_VERSION_INT >= 220) {
                return DYNAMIC_TYPE_LOCAL;
            }
            if (JPushGobal.SDK_VERSION_CODE != JPushConstants.SDK_VERSION_CODE) {
                return DYNAMIC_TYPE_CLOUD;
            }
            return DYNAMIC_TYPE_NONE;
        }
    }
}
