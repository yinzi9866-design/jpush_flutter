package cn.jpush.android.thirdpush;

import static cn.jpush.android.briage.JPushActionConstants.ACTION.SEND_PLATFORM;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.text.TextUtils;

import org.json.JSONObject;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import cn.jiguang.api.JCoreManager;
import cn.jpush.android.api.JPushInterface;
import cn.jpush.android.api.JThirdPlatFormInterface;
import cn.jpush.android.asus.AsusPushManager;
import cn.jpush.android.briage.JPushActionConstants;
import cn.jpush.android.briage.JPushGobal;
import cn.jpush.android.cache.Key;
import cn.jpush.android.cache.PushConfig;
import cn.jpush.android.cache.Sp;
import cn.jpush.android.data.JPushConfig;
import cn.jpush.android.data.JPushConfigEx;
import cn.jpush.android.helper.JCoreHelper;
import cn.jpush.android.helper.JMessageReceiverHelper;
import cn.jpush.android.helper.Logger;
import cn.jpush.android.local.ActionHelper;
import cn.jpush.android.local.JPushConstants;
import cn.jpush.android.notification.ChannelHelper;
import cn.jpush.android.notification.NotificationHelper;
import cn.jpush.android.util.AndroidUtil;
import cn.jpush.android.util.JRunnable;

/**
 * Created by cloud on 18/4/23.
 */

public class ThirdPushManager {
    private static final String TAG = "ThirdPushManager";
    private static final int REGISTER_TYPE_NORMAL = 0;
    private static final int REGISTER_TYPE_CACHE = 1;
    private static final int REGISTER_TYPE_SERVER_CONFIG = 2;
    //使用SDK 类型
    public static final byte PLATFORM_UNKNOW = 0;
    public static final byte PLATFORM_XIAOMI = 1;
    public static final byte PLATFORM_HUAWEI = 2;
    public static final byte PLATFORM_MEIZU = 3;
    public static final byte PLATFORM_OPPO = 4;
    private static final byte PLATFORM_VIVO = 5;
    private static final byte PLATFORM_ASUS = 6;
    public static final byte PLATFORM_FCM = 8;
    public static final byte PLATFORM_HONOR = 7;
    public static final byte PLATFORM_NIO = 16;
    private static String EXCEPTION_TYPE = "exception_type";
    private List<JThirdPlatFormInterface> platFormInterfaceList;
    private static Map<String, Byte> thirdClassNameMap = new HashMap<String, Byte>();
    private static Map<String, Bundle> cacheMap = new HashMap<String, Bundle>();
    private static Map<JThirdPlatFormInterface, Long> registerTimeMap = new HashMap<JThirdPlatFormInterface, Long>();
    private Bundle mBundle;

    private ThirdPushManager() {
        platFormInterfaceList = new ArrayList<JThirdPlatFormInterface>();
    }

    private boolean isInit = false;
    private static ThirdPushManager thirdPushManager;
    private static final Object lock = new Object();

    static {
        thirdClassNameMap.put("cn.jpush.android.thirdpush.meizu.MeizuPushManager", PLATFORM_MEIZU);
        thirdClassNameMap.put("cn.jpush.android.thirdpush.xiaomi.XMPushManager", PLATFORM_XIAOMI);
        thirdClassNameMap.put("cn.jpush.android.thirdpush.huawei.HWPushManager", PLATFORM_HUAWEI);
        thirdClassNameMap.put("cn.jpush.android.thirdpush.fcm.FCMPushManager", PLATFORM_FCM);
        thirdClassNameMap.put("cn.jpush.android.thridpush.oppo.OPushManager", PLATFORM_OPPO);
        thirdClassNameMap.put("cn.jpush.android.thirdpush.vivo.VivoPushManager", PLATFORM_VIVO);
        thirdClassNameMap.put("cn.jpush.android.thirdpush.honor.HonorPushManager", PLATFORM_HONOR);
        thirdClassNameMap.put("cn.jpush.android.thirdpush.nio.NioPushManager", PLATFORM_NIO);
        thirdClassNameMap.put(AsusPushManager.class.getName(), PLATFORM_ASUS);


    }

    private static final class SingleHolder {
        private static final ThirdPushManager single = new ThirdPushManager();
    }

    public static ThirdPushManager getInstance() {
        return SingleHolder.single;
    }

    public synchronized void initOnMainProcess(Context context) {
        if (isInit) {
            return;
        }
        if (context == null) {
            return;
        }
        Logger.d(TAG, "initOnMainProcess");
        // 谷歌版无动态加载
        if (!JPushConstants.IG) {
            try {
                Class.forName("cn.jpush.android.dy.JPushThirdDyManager").getDeclaredMethod("loadByJPush", Context.class).invoke(null, context);
            } catch (Throwable throwable) {

            }
        }
        isInit = loadThirdPush(context);
    }

    private boolean shouldThrowNotify(Throwable throwable) {
        return throwable instanceof RuntimeException
                && (throwable.getMessage() != null && throwable.getMessage().contains("Please check"))
                && JCoreManager.getDebugMode();
    }

    /**
     * 加载第三方信息，保存所有当前系统支持的实例
     *
     * @param context
     */
    private boolean loadThirdPush(Context context) {
        Logger.d(TAG, "[loadThirdPush]");
        if (!JCoreHelper.isAuth(context)) {
            Logger.w(TAG, "user don't auth, so return init");
            return false;
        }
        for (Map.Entry<String, Byte> classNameEntry : thirdClassNameMap.entrySet()) {
            try {
                Class<?> aClass = null;
                // 谷歌版无动态加载
                if (!JPushConstants.IG && classNameEntry.getValue() == PLATFORM_ASUS) {
                    aClass = ActionHelper.getInstance().getClassInPlugin(classNameEntry.getKey());
                    //动态加载未获取到，则直接使用本地实例
                }
                if (null == aClass) {
                    //使用Class.forName 代替 loadClass,防止被检测为动态加载，
//                    aClass = context.getClassLoader().loadClass(classNameEntry.getKey());
                    aClass = Class.forName(classNameEntry.getKey(), false, context.getClassLoader());
                }
                if (aClass != null) {
                    Object instance = aClass.newInstance();
                    if (instance != null && instance instanceof JThirdPlatFormInterface) {
                        ((JThirdPlatFormInterface) instance).init(context);
                        if (((JThirdPlatFormInterface) instance).isSupport(context)) {
                            platFormInterfaceList.add((JThirdPlatFormInterface) instance);
                        }
                    }
                }
            } catch (final Throwable throwable) {
                //集成失败或不集成，清除对应三方通道的token，防止集成-->不集成-->集成不上报token
                if (shouldThrowNotify(throwable)) {
                    //对于想使用三方通道，但是未导入三方sdk，在debugmode下直接使应用崩溃
                    if (JPushGobal.JCORE_SDK_VERSION_CODE >= JPushGobal.JCORE_NEW_THRD_CODE) {//238才支持线程优化调度方案
                        JCoreHelper.futureExecutor(context, new JRunnable("ThirdPushManager#loadThirdPush") {
                            @Override
                            public void JRun() {
                                throw new RuntimeException(throwable);
                            }
                        });
                    } else {
                        new Thread(new Runnable() {
                            @Override
                            public void run() {
                                throw new RuntimeException(throwable);
                            }
                        }).start();
                    }
                }

                Logger.w(TAG, "loadThirdPush error:" + throwable.getMessage());
            }
        }

        if (Build.VERSION.SDK_INT >= 26 && !platFormInterfaceList.isEmpty()) {
            ChannelHelper.prepareAllDefaultChannel(context);
        }
        sendPlatformsToServiceProcess(context, platFormInterfaceList);
        Logger.d(TAG, "third init success, add " + platFormInterfaceList.size() + " third push channel");
        return true;
    }

    private void sendPlatformsToServiceProcess(Context context, List<JThirdPlatFormInterface> list) {
        try {
            Bundle bundle = new Bundle();
            byte[] platforms = new byte[list.size()];
            for (int x = 0; x < list.size(); x++) {
                platforms[x] = list.get(x).getRomType(context);
            }
            bundle.putByteArray(JPushActionConstants.ACTION.KEY.PLATFORM, platforms);
            JCoreHelper.runActionWithService(context, JPushGobal.SDK_TYPE, SEND_PLATFORM, bundle);
        } catch (Throwable throwable) {

        }
    }

    /**
     * 使用开发者 DEVID 进行注册
     *
     * @param context
     * @param devKey
     * @param action
     */
    public void registerAndConfigureSDKOnMainProcess(Context context, String devKey, String action) {

        Logger.d(TAG, "registAndConfigureSDKOnMainProcess");
        //以devID生成Hex值作为缓存Key，用于支持多个DevID的动态注册。
        final String hashDevKey = AndroidUtil.toHash(devKey);
        final String cachePushAppKey = PushConfig.getJAppKey(context, hashDevKey);
        if (!TextUtils.isEmpty(cachePushAppKey)) {
            PushConfig.setRegisterType(context, REGISTER_TYPE_CACHE);
            Logger.d(TAG, "use cache config register");
            //已经缓存配置，则直接初始化SDK
            register(context, cachePushAppKey,
                    PushConfig.getMAppKey(context, hashDevKey),
                    PushConfig.getMAppId(context, hashDevKey),
                    PushConfig.getMAppSecret(context, hashDevKey));
        }

        PluginConfigureHelper.requestSDKConfig(context, devKey, new PluginConfigListener() {
            @Override
            public void onSuccess(Context context, String configDATA) {
                if (TextUtils.isEmpty(configDATA)) {
                    Logger.w(TAG, "plugin response config is empty");
                    return;
                }

                try {
                    JSONObject configJSON = new JSONObject(configDATA);
                    String jAppKey = configJSON.optString("j_key");//极光AppKey
                    String mAppKey = configJSON.optString("m_key");//非必填，厂商secrect
                    String mAppId = configJSON.optString("m_id");//非必填，厂商secrect
                    String mAppSecret = configJSON.optString("m_scrt");//非必填，厂商secrect

                    //更新缓存配置
                    PushConfig.setJAppKey(context, hashDevKey, jAppKey);
                    PushConfig.setMAppKey(context, hashDevKey, mAppKey);
                    PushConfig.setMAppId(context, hashDevKey, mAppId);
                    PushConfig.setMAppSecret(context, hashDevKey, mAppSecret);

                    if (TextUtils.isEmpty(cachePushAppKey)) {
                        Logger.d(TAG, "start register sdk, use appKey: " + jAppKey);
                        PushConfig.setRegisterType(context, REGISTER_TYPE_SERVER_CONFIG);
                        register(context, jAppKey, mAppKey, mAppId, mAppSecret);
                    } else if (!TextUtils.equals(jAppKey, cachePushAppKey)) {
                        // todo: appkey更新， 断开连接，重新注册
                        Logger.ww(TAG, "push appKey change, old: " + cachePushAppKey + ", new: " + jAppKey);
                    }
                } catch (Throwable throwable) {
                    Logger.w(TAG, "parsing plugin config failed, " + throwable.getMessage());
                }
            }

            @Override
            public void onFailed() {
                Logger.w(TAG, "plugin config request failed");
            }
        });
    }

    /**
     * SDK 注册
     *
     * @param context
     * @param jAppKey
     * @param mAppKey
     * @param mAppId
     * @param mAppSecret
     */
    private void register(Context context, String jAppKey, String mAppKey, String mAppId, String mAppSecret) {
        JPushConfigEx jpushConfig = new JPushConfigEx();
        jpushConfig.setjAppKey(jAppKey);

        int platform = getPlatformByManufacturer(context);
        switch (platform) {
            case PLATFORM_XIAOMI:
                jpushConfig.setXmAppKey(mAppKey);
                jpushConfig.setXmAppId(mAppId);
                break;
            case PLATFORM_HUAWEI:
                jpushConfig.setHwAppId(mAppId);
                break;
            case PLATFORM_MEIZU:
                jpushConfig.setMzAppKey(mAppKey);
                jpushConfig.setMzAppId(mAppId);
                break;
            case PLATFORM_OPPO:
                jpushConfig.setOppoAppKey(mAppKey);
                jpushConfig.setOppoAppId(mAppId);
                jpushConfig.setOppoAppSecret(mAppSecret);
                break;
            case PLATFORM_VIVO:
                jpushConfig.setVivoAppKey(mAppKey);
                jpushConfig.setVivoAppId(mAppId);
                break;
            case PLATFORM_ASUS:
            case PLATFORM_FCM:
            case PLATFORM_UNKNOW:
                break;
            case PLATFORM_HONOR:
                jpushConfig.setHonorAppId(mAppId);
                break;
        }
        JPushInterface.init(context, jpushConfig);
    }

    /**
     * 触发当前系统所有支持的三方注册
     *
     * @param context
     * @param action
     */
    public void registerOnMainProcess(Context context, Bundle bundle, String action) {

        Logger.d(TAG, "registerOnMainProcess");

        if (!JPushGobal.isThirdEnable()) {
            return;
        }
        if (!JCoreHelper.isAuth(context)) {
            Logger.e(TAG, "register user don't auth, so return init");
            return;
        }
        initOnMainProcess(context);
        if (!PushConfig.isStoped(context.getApplicationContext())) {
            try {
                if (bundle != null) {
                    Object configObj = bundle.getSerializable("config");
                    JPushConfigEx config = null;
                    if (configObj instanceof JPushConfigEx) {
                        config = (JPushConfigEx) configObj;
                    } else if (configObj instanceof JPushConfig) {
                        config = new JPushConfigEx((JPushConfig) configObj);
                    }
                    if (null != config) {
                        bundle.putString("MEIZU_APPID", config.getMzAppId());
                        bundle.putString("MEIZU_APPKEY", config.getMzAppKey());
                        bundle.putString("OPPO_APPKEY", config.getOppoAppKey());
                        bundle.putString("OPPO_APPID", config.getOppoAppId());
                        bundle.putString("OPPO_APPSECRET", config.getOppoAppSecret());
                        bundle.putString("XIAOMI_APPID", config.getXmAppId());
                        bundle.putString("XIAOMI_APPKEY", config.getXmAppKey());
                        bundle.putString("VIVO_APPKEY", config.getVivoAppKey());
                        bundle.putString("VIVO_APPID", config.getVivoAppId());
                        bundle.putString("HW_APPID", config.getHwAppId());
                        bundle.putString("HONOR_APPID", config.getHonorAppId());
                    }
                }
                mBundle = bundle;
            } catch (Throwable e) {

            }
            for (JThirdPlatFormInterface platImpl : platFormInterfaceList) {
                try {
                    if (TextUtils.equals(AndroidUtil.getCurProcessName(context), context.getPackageName())) {
                        tryToRegister(context, platImpl);
                    }
                    if (PushConfig.getRegisterType(context) == REGISTER_TYPE_SERVER_CONFIG) {
                        //这里再尝试一次Token上报触发原因，因为在动态下发appid时间，Huawei 、HONOR 、VIVO等厂商，
                        // 可能在SDK登录触发的TOKEN上报，因APPID未下发，而造成TOKEN上报失败。
                        // 所以，这里需要在APPID下发完成后，再补一次TOKEN上报（若之前正常上报过，则不再需要上报）
                        uploadRegIdOnMainProcess(context, platImpl.getRomType(context), platImpl.getToken(context));
                    }
                } catch (Throwable throwable) {
                    //集成失败或不集成，清除对应三方通道的token，防止集成-->不集成-->集成不上报token
                    if (shouldThrowNotify(throwable)) {
                        //对于想使用三方通道，但是未导入三方sdk，在debugmode下直接使应用崩溃
                        if (JPushGobal.JCORE_SDK_VERSION_CODE >= JPushGobal.JCORE_NEW_THRD_CODE) {//238才支持线程优化调度方案
                            JCoreHelper.futureExecutor(context, new JRunnable("ThirdPushManager#loadThirdPush") {
                                @Override
                                public void JRun() {
                                    throw new RuntimeException(throwable);
                                }
                            });
                        } else {
                            new Thread(new Runnable() {
                                @Override
                                public void run() {
                                    throw new RuntimeException(throwable);
                                }
                            }).start();
                        }
                    }

                    Logger.ww(TAG, "Third push register failed#", throwable);
                }
            }
        } else {
            Logger.d(TAG, "push has close");
        }
    }

    /**
     * 开启当前系统所有支持的三方推送功能，有些三方不支持该功能
     *
     * @param context
     * @param action
     */
    public void resumePushOnMainProcess(Context context, String action) {

        Logger.d(TAG, "resumePushOnMainProcess");

        if (!JPushGobal.isThirdEnable()) {
            return;
        }
        initOnMainProcess(context);
        for (JThirdPlatFormInterface platImpl : platFormInterfaceList) {
            platImpl.resumePush(context);
        }
    }

    /**
     * 根据Id清理通知
     *
     * @param context
     * @param action
     */
    public void clearNotificationOnMainProcess(Context context, int notificationID, String action) {

        Logger.d(TAG, "clearNotificationOnMainProcess");

        if (!JPushGobal.isThirdEnable()) {
            return;
        }
        initOnMainProcess(context);
        for (JThirdPlatFormInterface platImpl : platFormInterfaceList) {
            platImpl.clearNotification(context, notificationID);
        }
    }

    /**
     * 清理所有通知
     *
     * @param context
     * @param action
     */
    public void clearAllNotificationOnMainProcess(Context context, String action) {

        Logger.d(TAG, "clearAllNotificationOnMainProcess");

        if (!JPushGobal.isThirdEnable()) {
            return;
        }
        initOnMainProcess(context);
        for (JThirdPlatFormInterface platImpl : platFormInterfaceList) {
            platImpl.clearAllNotification(context);
        }
    }

    /**
     * 关闭当前系统所有支持的三方推送功能，有些三方不支持该功能
     *
     * @param context
     * @param action
     */
    public void stopPushOnMainProcess(Context context, String action) {

        Logger.d(TAG, "stopPushOnMainProcess");

        if (!JPushGobal.isThirdEnable()) {
            return;
        }
        initOnMainProcess(context);
        for (JThirdPlatFormInterface platImpl : platFormInterfaceList) {
            platImpl.stopPush(context);
        }
    }
    // 撤回厂商通知，返回厂商type


    /**
     * 三方插件统一调度入口。
     * 处理通知送达、通知点击以及通知展示(魅族)功能
     *
     * @param context
     * @param action
     * @param bundle
     * @param s
     */
    public void doActionOnMainProcess(final Context context, final String action, final Bundle bundle, String s) {
        try {

            Logger.d(TAG, "doAction,action:" + action + ",bundle:" + bundle + ",enable:" + JPushGobal.isThirdEnable());
            if (!JPushGobal.isThirdEnable()) {
                return;
            }
            dealThirdAction(context,action,bundle);
        } catch (Throwable throwable) {
            Logger.ww(TAG, "doAction failed:" + throwable.getMessage());
        }
    }
    private void dealThirdAction(Context context,String action,Bundle bundle){
        try {
            JCoreHelper.majorExecutor(context, TAG, new JRunnable("ThirdPushManager#doAction") {
                @Override
                public void JRun() {
                    try {
                        if (!TextUtils.isEmpty(action)) {
                            if (action.equals(JThirdPlatFormInterface.ACTION_NOTIFICATION_ARRIVED)) {
                                ThirdMessage thirdMessage = parseMessage(bundle);
                                if (thirdMessage != null) {
                                    PluginPlatformsNotificationHelper.handleNotification(context, thirdMessage.content, thirdMessage.msgid, thirdMessage.notiId,
                                            thirdMessage.platform, PluginPlatformsNotificationHelper.HANDLE_TYPE_ARRIVED);
                                }
                            } else if (action.equals(JThirdPlatFormInterface.ACTION_NOTIFICATION_CLCKED)) {
                                ThirdMessage thirdMessage = parseMessage(bundle);
                                if (thirdMessage != null) {
                                    PluginPlatformsNotificationHelper.handleNotification(context, thirdMessage.content, thirdMessage.msgid, thirdMessage.notiId,
                                            thirdMessage.platform, PluginPlatformsNotificationHelper.HANDLE_TYPE_CLICKED);
                                }
                            }  else if (action.equals(JThirdPlatFormInterface.ACTION_NOTIFICATION_CUSTOM_BUTTON_CLCKED)) {
                                ThirdMessage thirdMessage = parseMessage(bundle);
                                if (thirdMessage != null) {
                                    PluginPlatformsNotificationHelper.handleNotificationCustomButton(context, thirdMessage.content, thirdMessage.msgid, thirdMessage.notiId,
                                            thirdMessage.platform, PluginPlatformsNotificationHelper.HANDLE_TYPE_CUSTOM_BUTTON_CLICKED);
                                }
                            } else if (action.equals(JThirdPlatFormInterface.ACTION_NOTIFICATION_UN_SHOW)) {
                                ThirdMessage thirdMessage = parseMessage(bundle);
                                if (thirdMessage != null) {
                                    PluginPlatformsNotificationHelper.handleNotification(context, thirdMessage.content, thirdMessage.msgid, thirdMessage.notiId,
                                            thirdMessage.platform, PluginPlatformsNotificationHelper.HANDLE_TYPE_UNSHOW);
                                }
                            } else if (action.equals(JThirdPlatFormInterface.ACTION_NOTIFICATION_SHOW)) {

                            } else if (action.equals(JThirdPlatFormInterface.ACTION_RREGISTER_TTOKEN)) {
                                if (!isInit) {
                                    Logger.d(TAG, "is not init cache action:" + action + ",bundle:" + bundle);
                                    cacheMap.put(action, bundle);
                                    return;
                                }
                                if (bundle != null) {
                                    String token = bundle.getString(JThirdPlatFormInterface.KEY_TTOKEN);
                                    byte platform = bundle.getByte(JThirdPlatFormInterface.KEY_PLATFORM, (byte) -1);
                                    uploadRegIdOnMainProcess(context, platform, token);
                                }
                            } else if (action.equals(JThirdPlatFormInterface.ACTION_SEND_EXCEPTION)) {
                                if (!isInit) {
                                    Logger.d(TAG, "is not init cache action:" + action + ",bundle:" + bundle);
                                    cacheMap.put(action, bundle);
                                    return;
                                }
                                if (bundle != null) {
                                    sendException(context, bundle);
                                }
                            }

                        }
                    } catch (Throwable throwable) {
                        Logger.ww(TAG, "doAction failed internal:" + throwable.getMessage());
                    }
                }
            });
        } catch (Throwable throwable) {
            Logger.ww(TAG, "doAction failed:" + throwable.getMessage());
        }
    }


    private void sendException(Context context, Bundle bundle) {
        try {
            if (!JPushGobal.isThirdEnable()) {
                return;
            }
            if (context == null) {
                context = JPushConstants.mApplicationContext;
            }
            if (context == null) {
                Logger.e(TAG, "context was null");
                return;
            }
            initOnMainProcess(context);
            bundle.putString(EXCEPTION_TYPE, "1");//添加异常类型
            JCoreHelper.runActionWithService(context, JPushGobal.SDK_TYPE, JPushActionConstants.ACTION.ACTION_SEND_EXCEPTION_STATS, bundle);
        } catch (Throwable throwable) {

        }
    }

    public void callBackTokenToUser(Context context, int platform, String token) {
        try {
            Logger.dd(TAG, "[callBackTokenToUser] platform:" + platform + ",token:" + token);
            Bundle bundle = new Bundle();
            bundle.putInt(JThirdPlatFormInterface.KEY_PLATFORM, platform);
            bundle.putString(JThirdPlatFormInterface.KEY_TTOKEN, token);
            bundle.putString("ttoken", token);
            NotificationHelper.sendCmdMsgToUser(context, JThirdPlatFormInterface.CMD_CALL_BACK, 0, "", bundle);
        } catch (Throwable throwable) {
            Logger.ww(TAG, "callBackTokenToUser failed:" + throwable.getMessage());
        }
    }


    public void unbindTokenOnMainProcess(Context context, String action, Bundle bundle) {
        try {
            JCoreHelper.runActionWithService(context, JPushGobal.SDK_TYPE, JPushActionConstants.ACTION.ACTION_THIRD_UNBIND, bundle);
        } catch (Throwable throwable) {

        }
    }

    /**
     * 上报三方厂商的regId,依赖三方厂商回调触发
     *
     * @param context
     * @param regId
     */
    public void uploadRegIdOnMainProcess(Context context, byte platform, String regId) {

        Logger.d(TAG, "uploadRegIdOnMainProcess");
        if (!JPushGobal.isThirdEnable()) {
            return;
        }
        if (context == null) {
            context = JPushConstants.mApplicationContext;
        }
        if (context == null) {
            Logger.e(TAG, "context was null");
            return;
        }
        Logger.ii(TAG, "uploadRegID regid:" + regId);
        initOnMainProcess(context);
        Bundle bundle = new Bundle();
        bundle.putString(JThirdPlatFormInterface.KEY_TTOKEN, regId);
        bundle.putByte(JThirdPlatFormInterface.KEY_PLATFORM, platform);
        JCoreHelper.runActionWithService(context, JPushGobal.SDK_TYPE, JPushActionConstants.ACTION.ACTION_THIRD_PUSH_UPLOAD_REGID, bundle);
    }


    class ThirdMessage {
        String msgid;
        int notiId;
        String content;
        byte platform;

        @Override
        public String toString() {
            return "ThirdMessage{" +
                    "msgid='" + msgid + '\'' +
                    ", notiId=" + notiId +
                    ", content='" + content + '\'' +
                    ", platform=" + platform +
                    '}';
        }
    }

    private ThirdMessage parseMessage(Bundle bundle) {
        ThirdMessage thirdMessage = null;
        if (bundle != null) {
            thirdMessage = new ThirdMessage();
            thirdMessage.content = bundle.getString(JThirdPlatFormInterface.KEY_DATA);
            thirdMessage.msgid = bundle.getString(JThirdPlatFormInterface.KEY_MSG_ID);
            thirdMessage.notiId = bundle.getInt(JThirdPlatFormInterface.KEY_NOTI_ID, 0);
            thirdMessage.platform = bundle.getByte(JThirdPlatFormInterface.KEY_PLATFORM, (byte) -1);
        }
        Logger.d(TAG, "parse third messgae:" + thirdMessage);
        return thirdMessage;

    }

    /**
     * 上报用户传进来的三方token
     *
     * @param context
     * @param token
     * @param action
     */
    public void uploadThirdTokenFromUserOnMainProcess(Context context, String token, String action) {

        Logger.d(TAG, "uploadThirdTokenFromUserOnMainProcess");
        byte platform = getPlatformByManufacturer(context);
        if (platform != PLATFORM_UNKNOW) {
            if (TextUtils.isEmpty(token)) {
                sendUpdateRegIDRequest(context, platform, null, true);
            } else {
                Logger.d(TAG, "uploadThirdTokenFromUser platform：" + platform);
                uploadRegIdOnMainProcess(context, platform, token);
            }
        }
    }


    /**
     * 主动触发token的刷新上报。
     *
     * @param context
     * @param bundle
     * @param action
     */
    public void triggerTokenUploadOnMainProcess(Context context, String action, Bundle bundle) {
        Logger.d(TAG, "triggerTokenUploadOnMainProcess bundle=" + bundle + " isThirdEnable=" + JPushGobal.isThirdEnable());
        try {

            if (!JPushGobal.isThirdEnable()) {
                return;
            }
            Logger.d(TAG, "triggerTokenUploadOnMainProcess start on main");
            initOnMainProcess(context);
            Logger.d(TAG, "[triggerTokenUploadOnMainProcess] " + ", platFormInterfaceList size: " + platFormInterfaceList.size());
            for (JThirdPlatFormInterface thirdPlatFormImpl : platFormInterfaceList) {
                byte romType = thirdPlatFormImpl.getRomType(context);
                String token = thirdPlatFormImpl.getToken(context);
                Logger.d(TAG, "triggerTokenUploadOnMainProcess token=" + token + " romType=" + romType);
                if (!TextUtils.isEmpty(token)) {
                    uploadRegIdOnMainProcess(context, romType, token);
                } else {
                    if (!JCoreHelper.isAuth(context)) {
                        Logger.w(TAG, "user don't auth, so return init");
                        return;
                    }
                    tryToRegister(context, thirdPlatFormImpl);
                }
            }
        } catch (Throwable throwable) {
            //集成失败或不集成，清除对应三方通道的token，防止集成-->不集成-->集成不上报token
            if (shouldThrowNotify(throwable)) {
                //对于想使用三方通道，但是未导入三方sdk，在debugmode下直接使应用崩溃
                if (JPushGobal.JCORE_SDK_VERSION_CODE >= JPushGobal.JCORE_NEW_THRD_CODE) {//238才支持线程优化调度方案
                    JCoreHelper.futureExecutor(context, new JRunnable("ThirdPushManager#loadThirdPush") {
                        @Override
                        public void JRun() {
                            throw new RuntimeException(throwable);
                        }
                    });
                } else {
                    new Thread(new Runnable() {
                        @Override
                        public void run() {
                            throw new RuntimeException(throwable);
                        }
                    }).start();
                }
            }

            Logger.d(TAG, "triggerTokenUploadOnMainProcess on main process throwable=" + throwable);
        }

    }

    private long intervalRegisterTime = 50;

    private void tryToRegister(Context context, JThirdPlatFormInterface formInterface) {
        try {
            if (formInterface == null) {
                return;
            }
            if (registerTimeMap.containsKey(formInterface)) {
                Long lastRegisterTime = registerTimeMap.get(formInterface);
                if (Math.abs(System.currentTimeMillis() - lastRegisterTime) > intervalRegisterTime) {
                    Logger.d(TAG, "start register > " + intervalRegisterTime + " mills. platImpl=" + formInterface);
                    formInterface.register(context, mBundle);
                    registerTimeMap.put(formInterface, System.currentTimeMillis());
                } else {
                    Logger.d(TAG, "is registering,no need to register again < " + intervalRegisterTime + " mills");
                }
            } else {
                Logger.d(TAG, "start register platImpl=" + formInterface);
                formInterface.register(context, mBundle);
                registerTimeMap.put(formInterface, System.currentTimeMillis());
            }
        } catch (Throwable throwable) {

        }
    }
    public void sendMessageMain(Context context, String action) {
        JCoreHelper.futureExecutor(context, TAG, new JRunnable(TAG) {
            @Override
            public void JRun() {
                sendMessage(context, action, new Bundle());
            }
        });
    }

    private void sendMessage(Context context, String action) {
        sendMessage(context, action, new Bundle());
    }

    private void sendMessage(Context context, String action, Bundle bundle) {
        try {
            if (AndroidUtil.isMainProcess(context)) {
                Logger.d(TAG, "process is main, do dealMessage action=" + action + " bundle=" + bundle);
                dealMessage(context, action, bundle);
            } else {
                String messageServiceClass = JPushConstants.getMessageReceiverClass(context);
                if (!TextUtils.isEmpty(messageServiceClass)) {
                    Intent intent = new Intent(context, Class.forName(messageServiceClass));
                    intent.setAction(action);
                    if (bundle == null) {
                        bundle = new Bundle();
                    }
                    intent.putExtras(bundle);
                    intent.setPackage(context.getPackageName());
                    Logger.ww(TAG, "send intent=" + intent);
                    JMessageReceiverHelper.selectSendMethod(context, intent);
                }
            }

        } catch (Throwable e) {
            Logger.ww(TAG, "send " + action + " failed:" + e);
        }
    }

    public void dealMessage(Context context, Intent intent) {
        if (intent == null) {
            Logger.ww(TAG, "dealMessage  intent is null");
            return;
        }
        String maction = intent.getAction();
        Bundle extras = intent.getExtras();
        if (TextUtils.isEmpty(maction)) {
            Logger.w(TAG, "dealMessage  maction is null");
            return;
        }
        if (maction.equals(AndroidUtil.getPkgAction(context, JPushActionConstants.MessageReceiver.CMD_MESSAGE))) {
            int code = intent.getIntExtra(JPushActionConstants.MessageReceiver.KEY.CODE, -2);
            int cmd = intent.getIntExtra(JPushActionConstants.MessageReceiver.KEY.CMD, -2);
            String message = intent.getStringExtra(JPushActionConstants.MessageReceiver.KEY.MESSAGE);
            Logger.d(TAG, "registerOnMainProcess :" + code + ",cmd:" + cmd + ",message:" + message);
            if (cmd == 1 && !onlyonce) {
                onlyonce = true;
                registerOnMainProcess(context, extras, maction);
                Logger.d(TAG, "start to send cache map=" + cacheMap);
                for (Map.Entry<String, Bundle> data : cacheMap.entrySet()) {
                    dealThirdAction(context, data.getKey(), data.getValue());
                }
                cacheMap.clear();
                Logger.d(TAG, " cache map send finish map=" + cacheMap);
            }
        } else {
            dealMessage(context, maction, extras);
        }
    }

    public void dealMessage(Context context, String action, Bundle bundle) {
        Logger.d(TAG, "dealMessage action=" + action + " bundle=" + bundle);
        if (JThirdPlatFormInterface.ACTION_PLUGIN_PALTFORM_REFRESSH_REGID.equals(action)) {
            triggerTokenUploadOnMainProcess(context, action, bundle);
        } else if (JPushActionConstants.ThirdPush.ACTION_THIRD_RESUME.equals(action)) {
            resumePushOnMainProcess(context, action);
        } else if (JPushActionConstants.ThirdPush.ACTION_THIRD_STOP.equals(action)) {
            stopPushOnMainProcess(context, action);
        } else if (JPushActionConstants.ThirdPush.ACTION_CLEAR_ALL_NOTIFY.equals(action)) {
            clearAllNotificationOnMainProcess(context, action);
        } else if (JPushActionConstants.ACTION.ACTION_CLEAR_NOTIFICATION_BY_ID.equals(action)) {
            if (bundle != null) {
                int notificationId = bundle.getInt(JPushActionConstants.ACTION.KEY.ID);
                clearNotificationOnMainProcess(context, notificationId, action);
            }
        } else if (JPushActionConstants.ACTION.ACTION_SET_TTHIRD_TTOKEN.equals(action)) {
            if (null != bundle) {
                String token = bundle.getString(JPushActionConstants.ACTION.KEY.THIRD_TTOKEN);
                uploadThirdTokenFromUserOnMainProcess(context, token, action);
            }
        } else if (JPushActionConstants.ACTION.ACTION_DY_REGISTER.equals(action)) {
            registerAndConfigureSDKOnMainProcess(context, bundle.getString(JPushActionConstants.ACTION.KEY.DEV_KEY), action);
        } else if (JPushActionConstants.ACTION.ACTION_THIRD_ENABLE.equals(action)) {
            boolean isEnable = bundle.getBoolean(JPushActionConstants.ACTION.KEY.ENABLE, true);
            try {
                JPushConstants.THIRD_ENABLE = isEnable;
            } catch (Throwable t) {

            }
            if (isEnable) {
                triggerTokenUploadOnMainProcess(context, action, bundle);
            }
        } else if (JThirdPlatFormInterface.ACTION_NOTIFICATION_ARRIVED.equals(action)
                || JThirdPlatFormInterface.ACTION_NOTIFICATION_CLCKED.equals(action)
                || JThirdPlatFormInterface.ACTION_NOTIFICATION_UN_SHOW.equals(action)
                || JThirdPlatFormInterface.ACTION_NOTIFICATION_SHOW.equals(action)
                || JThirdPlatFormInterface.ACTION_RREGISTER_TTOKEN.equals(action)
                || JThirdPlatFormInterface.ACTION_SEND_EXCEPTION.equals(action)
        ) {
            doActionOnMainProcess(context, action, bundle, "");

        }
    }

    private boolean onlyonce;

    private byte[] mPlatforms;

    public void syncPlatformsOnServiceProcess(Context context, Bundle bundle) {
        try {
            Logger.i(TAG, "syncPlatformsOnServiceProcess bundle=" + bundle);
            mPlatforms = bundle.getByteArray(JPushActionConstants.ACTION.KEY.PLATFORM);
        } catch (Throwable throwable) {

        }
    }

    public byte clearThirdNotificaitonOnServiceProcess(Context context, String msgId) {
        Logger.d(TAG, "clearThirdNotificaitonOnServiceProcess");
        Bundle bundle = new Bundle();
        if (getPlatformByManufacturer(context) == PLATFORM_XIAOMI) {
            bundle.putInt(JPushActionConstants.ACTION.KEY.ID, NotificationHelper.getNotificationID(msgId, PLATFORM_XIAOMI));
            sendMessage(context, JPushActionConstants.ACTION.ACTION_CLEAR_NOTIFICATION_BY_ID, bundle);
            return PLATFORM_XIAOMI;
        }
        return -1;
    }

    /**
     * 获取非fcm的token
     *
     * @param context
     * @return
     */
    public String getThirdTokenOnServiceProcess(Context context) {
        Logger.i(TAG, "getThirdTokenOnServiceProcess");
        try {
            mPlatforms = getPlatforms(context);
            for (byte platform : mPlatforms) {
                if (platform != PLATFORM_FCM) {
                    return Sp.get(context, Key.ThirdPush_RegID(platform));
                }
            }
        } catch (Throwable throwable) {

        }
        return "";
    }

    public void updatePlatformsOnServiceProcess(Context context, byte platform) {
        try {
            mPlatforms = getPlatforms(context);
            if (mPlatforms == null) {
                mPlatforms = new byte[1];
                mPlatforms[0] = platform;
            } else {
                boolean containsValue = false;
                for (byte b : mPlatforms) {
                    if (b == platform) {
                        containsValue = true;
                        break;
                    }
                }
                if (!containsValue) {
                    byte[] newArray = new byte[mPlatforms.length + 1];
                    System.arraycopy(mPlatforms, 0, newArray, 0, mPlatforms.length);
                    newArray[mPlatforms.length] = platform;
                    mPlatforms = newArray;
                }
            }
        } catch (Throwable throwable) {

        }
    }

    public void unbindOnServiceProcess(Context context, Bundle bundle) {
        try {
            mPlatforms = getPlatforms(context);
            Logger.i(TAG, "unbindOnServiceProcess platforms=" + Arrays.toString(mPlatforms));
            for (byte platform : mPlatforms) {
                Sp.set(context, Key.ThirdPush_RegUpload(platform).set(false));
                Sp.set(context, Key.ThirdPush_RegID(platform).set(null));
                sendUpdateRegIDRequest(context, platform, null, true);
            }
        } catch (Throwable throwable) {

        }
    }

    /**
     * 登录成功后检测上报缓存的regId
     *
     * @param context
     */
    public void uploadRegIdAfterLoginOnServiceProcess(Context context) {
        PluginPlatformRidUpdate.getInstance().reUploadToken(context);
        Logger.i(TAG, "uploadRegIdAfterLoginOnServiceProcess, then send broadcast action=" + JThirdPlatFormInterface.ACTION_PLUGIN_PALTFORM_REFRESSH_REGID);
        sendMessage(context, JThirdPlatFormInterface.ACTION_PLUGIN_PALTFORM_REFRESSH_REGID);
    }

    /**
     * 在service进程触发上报token
     *
     * @param context
     * @param bundle
     */
    public void uploadOnServiceProcess(Context context, Bundle bundle) {
        Logger.i(TAG, "uploadOnServiceProcess bundle=" + bundle);
        if (context == null) {
            context = JPushConstants.mApplicationContext;
        }
        if (context == null) {
            Logger.e(TAG, "context was null");
            return;
        }
        if (bundle == null) {
            Logger.ww(TAG, "bundle is null");
            return;
        }
        byte platform = bundle.getByte(JThirdPlatFormInterface.KEY_PLATFORM, ThirdPushManager.PLATFORM_UNKNOW);
        String regId = bundle.getString(JThirdPlatFormInterface.KEY_TTOKEN);
        sendUpdateRegIDRequest(context, platform, regId, false);
    }


    /**
     * 发送请求让真正请求的代码跑在PushService 进程
     */
    private void sendUpdateRegIDRequest(Context context, byte pluginWhichPlatform, String regID, boolean unBindToken) {
        Logger.d(TAG, "sendUpdateRegIDRequest, WhichPlatform:" + pluginWhichPlatform + ",regID:" + regID);
        PluginPlatformRidUpdate.getInstance().handleUpdateRegIdRequest(context, pluginWhichPlatform, regID, unBindToken);
    }


    /**
     * 获取登录协议中的
     * 这里需要对华为及fcm做额外处理。
     * 破坏了结构.
     *
     * @param context
     * @return
     */
    public byte getPlatformsOnServiceProcess(Context context) {
        mPlatforms = getPlatforms(context);
        byte platforms = 0;
        try {
            if (mPlatforms == null) {
                Logger.i(TAG, " mPlatforms is null return platforms=0");
                return platforms;
            }
            Logger.i(TAG, " romType all mPlatforms =" + mPlatforms);

            for (byte platform : mPlatforms) {
                platforms = (byte) (platforms | platform);
                String token = Sp.get(context, Key.ThirdPush_RegID((byte) platform));
                boolean regUploaded = Sp.get(context, Key.ThirdPush_RegUpload((byte) platform));
                Logger.i(TAG, " romType first =" + platform);
                Logger.i(TAG, " romType with 0 =" + platforms);
                Logger.i(TAG, " token =" + token);
                Logger.i(TAG, " regUploaded =" + regUploaded);

                if (platform == PLATFORM_FCM) {
                    platforms = (byte) (platforms | 0x08);
                    if (regUploaded && !TextUtils.isEmpty(token)) {
                        platforms = (byte) (platforms | 0x20);
                    }
                } else {
                    if (platform == PLATFORM_HUAWEI) {
                        platforms = (byte) (platforms | 0x40);
                    }
                    if (!regUploaded || TextUtils.isEmpty(token)) {
                        /**
                         * 第7位表示rom绑定
                         * 0：绑定成功（兼容之前版本）
                         * 1：绑定失败或者解绑
                         * */
                        Logger.i(TAG, " romType before 0x80  =" + platforms);
                        platforms = (byte) (platforms | 0x80);
                        Logger.i(TAG, " romType with 0x80  =" + platforms);

                    }
                }
            }
        } catch (Throwable throwable) {

        }
        Logger.i(TAG, "getPlatformsOnServiceProcess final platforms=" + platforms);
        return platforms;
    }

    private byte[] getPlatforms(Context context) {
        if (mPlatforms == null || mPlatforms.length == 0) {
            mPlatforms = getSupportPlatformsByManufacturer(context);
        }
        return mPlatforms;
    }

    private byte[] getSupportPlatformsByManufacturer(Context context) {
        byte[] platforms = null;
        try {
            byte platform = getPlatformByManufacturer(context);
            boolean supportFcm = isSupportFcm(context);
            if (supportFcm) {
                if (platform != PLATFORM_UNKNOW) {
                    platforms = new byte[2];
                    platforms[0] = PLATFORM_FCM;
                    platforms[1] = platform;
                } else {
                    platforms = new byte[1];
                    platforms[0] = PLATFORM_FCM;
                }
            } else {
                if (platform != PLATFORM_UNKNOW) {
                    platforms = new byte[1];
                    platforms[0] = platform;
                }
            }
        } catch (Throwable throwable) {
        }
        return platforms;
    }

    public byte getPlatformByManufacturer(Context context) {
        try {
            String s = AndroidUtil.getMANUFACTURER().toLowerCase();
            if (s.contains("xiaomi") || s.contains("blackshark")) {
                return PLATFORM_XIAOMI;
            } else if (s.contains("huawei")) {
                return PLATFORM_HUAWEI;
            } else if (s.contains("meizu")) {
                return PLATFORM_MEIZU;
            } else if (s.contains("oppo") || s.contains("realme") || s.contains("oneplus")) {
                return PLATFORM_OPPO;
            } else if (s.contains("vivo")) {
                return PLATFORM_VIVO;
            } else if (s.contains("honor")) {
                if (!isSupportHonorPush(context) && isHonorOldDevice()) {
                    return PLATFORM_HUAWEI;
                }
                return PLATFORM_HONOR;
            } else if (s.contains("nio")) {
                return PLATFORM_NIO;
            } else if (s.contains("asus")){
                return PLATFORM_ASUS;
            }
        } catch (Throwable throwable) {
        }
        return PLATFORM_UNKNOW;
    }

    private Boolean mIsSupportHonorPush;
    private Boolean mIsSupportFcm;
    private Boolean mIsHonorOldDevice;

    private boolean isSupportHonorPush(Context context) {
        if (mIsSupportHonorPush == null) {
            mIsSupportHonorPush = isSupportHonorPushInternal(context);
        }
        return mIsSupportHonorPush;
    }

    private boolean isSupportHonorPushInternal(Context context) {
        try {
            Class<?> honorPushClientClass = Class.forName("com.hihonor.push.sdk.HonorPushClient");
            Method getInstanceMethod = honorPushClientClass.getMethod("getInstance");
            Object honorPushClientInstance = getInstanceMethod.invoke(null);

            Class<?>[] parameterTypes = {Context.class};
            Method checkSupportHonorPushMethod = honorPushClientClass.getMethod("checkSupportHonorPush", parameterTypes);
            boolean isSupport = (boolean) checkSupportHonorPushMethod.invoke(honorPushClientInstance, context);
            Logger.d(TAG, "isSupportHonorPush =" + isSupport);
            return isSupport;
        } catch (Throwable e) {
            Logger.e(TAG, " isSupportHonorPush error:" + e);
        }
        return false;
    }

    private boolean isHonorOldDevice() {
        if (mIsHonorOldDevice == null) {
            mIsHonorOldDevice = isHonorOldDeviceInternal();
        }
        return mIsHonorOldDevice;
    }

    private boolean isHonorOldDeviceInternal() {
        String isEmotionOs = getSystemProperty("ro.build.version.emui");
        Logger.kd(TAG, "isEmotionOs name:" + isEmotionOs);
        if (!TextUtils.isEmpty(isEmotionOs)) {
            String lowerCase = isEmotionOs.toLowerCase();
            if (lowerCase.contains("magicui") || lowerCase.contains("magicos")) {
                Logger.kd(TAG, "isEmotionOs true");
                return true;
            }
        }
        return false;
    }

    public static String getSystemProperty(String key) {
        try {
            Class<?>[] clsArray = new Class<?>[]{String.class};
            Object[] objArray = new Object[]{key};
            Class<?> SystemPropertiesClass = Class
                    .forName("android.os.SystemProperties");
            Method get = SystemPropertiesClass.getDeclaredMethod("get",
                    clsArray);
            String version = (String) get.invoke(SystemPropertiesClass,
                    objArray);
            Logger.d(TAG, "get " + key + " version is:" + version);
            return version;
        } catch (Throwable throwable) {
            Logger.e(TAG, " get " + key + "wrong error:" + throwable.getMessage());
        }
        return "";
    }

    private boolean isSupportFcm(Context context) {
        if (mIsSupportFcm == null) {
            mIsSupportFcm = isSupportFcmInternal(context);
        }
        return mIsSupportFcm;
    }

    private static boolean hasService(Context context, String compoentName) {
        try {
            PackageManager pm = context.getPackageManager();
            ComponentName service = new ComponentName(context.getPackageName(), compoentName);
            pm.getServiceInfo(service, PackageManager.GET_META_DATA);
            return true;
        } catch (Throwable e) {
        }
        return false;
    }

    private boolean isSupportFcmInternal(Context context) {
        try {
            if (hasService(context, "cn.jpush.android.service.PluginFCMMessagingService")) {
                if (Build.VERSION.SDK_INT < 14) {
                    return false;
                }
                try {
                    boolean importFCM = isImportFCM();
                    Class<?> googleApiAvailabilityLightClass = Class.forName("com.google.android.gms.common.GoogleApiAvailabilityLight");
                    Method getInstanceMethod = googleApiAvailabilityLightClass.getMethod("getInstance");
                    Object googleApiAvailabilityLightInstance = getInstanceMethod.invoke(null);
                    Method isGooglePlayServicesAvailableMethod = googleApiAvailabilityLightClass.getMethod("isGooglePlayServicesAvailable", Context.class);
                    int googlePlayServicesAvailable = (int) isGooglePlayServicesAvailableMethod.invoke(googleApiAvailabilityLightInstance, context);
                    if (importFCM && 0 == googlePlayServicesAvailable) {
                        return true;
                    }
                } catch (Throwable e) {
                }
            }
        } catch (Throwable e) {
        }
        return false;
    }

    private static boolean isImportFCM() throws ClassNotFoundException {
        Class<?> aClass = Class.forName("com.google.firebase.messaging.FirebaseMessaging");
        return true;
    }
}
