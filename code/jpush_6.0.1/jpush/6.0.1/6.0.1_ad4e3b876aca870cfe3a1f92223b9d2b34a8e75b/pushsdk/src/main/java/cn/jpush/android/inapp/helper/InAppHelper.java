package cn.jpush.android.inapp.helper;

import android.content.Context;
import android.content.Intent;
import android.content.res.Configuration;
import android.text.TextUtils;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.view.WindowManager;

import java.util.HashMap;

import cn.jpush.android.helper.Logger;
import cn.jpush.android.inapp.cache.InAppBridgeUnionSp;
import cn.jpush.android.inapp.listener.InAppLifeListener;
import cn.jpush.android.inapp.model.InAppLayoutConf;
import cn.jpush.android.inapp.warpper.BannerInAppWrapper;
import cn.jpush.android.inapp.warpper.BaseInAppWrapper;
import cn.jpush.android.message.PushEntity;
import cn.jpush.android.notification.NotificationHelper;
import cn.jpush.android.util.AndroidUtil;
import cn.jpush.android.util.Utils;

public class InAppHelper {
    private static final String TAG = "InAppHelper";

    public static final int DEFAULT_HEIGHT = 94;

    private static final int DISABLED_BG_FLAG = 327938;
    private static final int ENABLED_BG_FLAG = 65824;
    private static final String STATE_SPLIT = ",";

    private static HashMap<Integer, HashMap<Integer, InAppLayoutConf>> portLayoutConfMap = new HashMap<>();
    private static HashMap<Integer, HashMap<Integer, InAppLayoutConf>> landLayoutConfMap = new HashMap<>();

    /**
     * 消息是否过期
     *
     * @param message
     * @return
     */
    public static boolean isMessageExpire(PushEntity message) {
        if (null == message) {
            return true;
        }

        return System.currentTimeMillis() >= message.expired;
    }

    /**
     * 获取消息配置信息
     *
     * @param context
     * @return
     */
    public static InAppLayoutConf getLayoutConfig(Context context, int type) {
        int curOrientation = context.getResources().getConfiguration().orientation;
        Logger.d(TAG, "current orientation state: " + curOrientation + " type=" + type);

        if (curOrientation < 0) {
            Logger.d(TAG, "[getLayoutConfig] get screen orientation failed, curOrientation: " + curOrientation);
            return null;
        }
        HashMap<Integer, InAppLayoutConf> map = null;
        if (curOrientation == Configuration.ORIENTATION_LANDSCAPE) {
            map = landLayoutConfMap.get(type);
        } else if (curOrientation == Configuration.ORIENTATION_PORTRAIT) {
            map = portLayoutConfMap.get(type);
        }
        Logger.d(TAG, "current map: " + map + " type=" + type);
        if (map == null || map.size() == 0) {
            Logger.d(TAG, "current is null ");
            return null;
        }
        return map.get(curOrientation);
    }

    /**
     * 设置不同消息样式在横竖屏状态下的配置信息
     *
     * @param context
     * @param type
     */
    public static void setInAppLayoutConfig(Context context, PushEntity entity, int type) {
        portLayoutConfMap.clear();
        landLayoutConfMap.clear();
        InAppLayoutConf layoutConf = providePortraitLayoutConfig(context, entity, type);
        HashMap<Integer, InAppLayoutConf> portHash = new HashMap();
        portHash.put(Configuration.ORIENTATION_PORTRAIT, layoutConf);
        portLayoutConfMap.put(type, portHash);

        layoutConf = provideLandscapeLayoutConfig(context, entity, type);
        HashMap<Integer, InAppLayoutConf> landHash = new HashMap();
        landHash.put(Configuration.ORIENTATION_LANDSCAPE, layoutConf);
        landLayoutConfMap.put(type, landHash);

    }

    /**
     * 竖屏下配置信息
     *
     * @param entity
     * @param type
     * @return
     */
    private static InAppLayoutConf providePortraitLayoutConfig(Context context, PushEntity entity, int type) {
        boolean isBanner = BaseInAppWrapper.isBanner(type);
        if (BaseInAppWrapper.NOTIFICATION_TO_IN_APP == type || isBanner) {
            DisplayMetrics metrics = Utils.providesDisplayMetrics(context);
            int height = isBanner ? WindowManager.LayoutParams.WRAP_CONTENT : Utils.dpToPx(context, DEFAULT_HEIGHT);
            return new InAppLayoutConf()
                    .setMaxImageHeightWeight(0.3F)
                    .setMaxImageWidthWeight(0.3F)
                    .setMaxDialogHeightPx((int) (0.5F * metrics.heightPixels))
                    .setMaxDialogWidthPx((int) (0.9F * metrics.widthPixels))
                    .setWindowWidth(WindowManager.LayoutParams.MATCH_PARENT)
                    .setWindowHeight(height)
                    .setViewWindowGravity(entity.inAppMsgShowPos == 0 ? Gravity.TOP : Gravity.BOTTOM)
                    .setWindowFlag(ENABLED_BG_FLAG)
                    .setMaxDialogHeightPx((int) (0.5F * metrics.heightPixels))
                    .setMaxDialogWidthPx((int) (0.9F * metrics.widthPixels))
                    .setBackgroundEnabled(Boolean.TRUE)
                    .setAnimate(true)
                    .setAutoDismiss(true)
                    .setSwipeDismiss(true)
                    .setShowThresholdTime(entity.inAppMsgShowTime * 1000)
                    .setToShowThresholdTime(500)
                    .setToDismissThresholdTime(500);
        } else {
            return new InAppLayoutConf().setWindowWidth(WindowManager.LayoutParams.MATCH_PARENT)
                    .setWindowHeight(WindowManager.LayoutParams.MATCH_PARENT);
        }
    }

    /**
     * 横屏下配置信息
     *
     * @param entity
     * @param type
     * @return
     */
    private static InAppLayoutConf provideLandscapeLayoutConfig(Context context, PushEntity entity, int type) {
        boolean isBanner = BaseInAppWrapper.isBanner(type);
        if (BaseInAppWrapper.NOTIFICATION_TO_IN_APP == type || isBanner) {
            DisplayMetrics metrics = Utils.providesDisplayMetrics(context);
            //横屏模式下，以屏幕高度作为banner inapp的显示宽度，与竖屏模式下inapp宽度保持一致
            int width = metrics.heightPixels;
            int height = isBanner ? WindowManager.LayoutParams.WRAP_CONTENT : Utils.dpToPx(context, DEFAULT_HEIGHT);
            return new InAppLayoutConf()
                    .setMaxImageHeightWeight(0.3F)
                    .setMaxImageWidthWeight(0.3F)
                    .setMaxDialogHeightPx((int) (0.5F * metrics.heightPixels))
                    .setMaxDialogWidthPx((int) (0.9F * metrics.widthPixels))
                    .setViewWindowGravity(entity.inAppMsgShowPos == 0 ? Gravity.TOP : Gravity.BOTTOM)
                    .setWindowFlag(ENABLED_BG_FLAG)
                    .setWindowWidth(width)
                    .setWindowHeight(height)
                    .setBackgroundEnabled(Boolean.TRUE)
                    .setAnimate(true)
                    .setAutoDismiss(true)
                    .setSwipeDismiss(true)
                    .setShowThresholdTime(entity.inAppMsgShowTime * 1000)
                    .setToShowThresholdTime(500)
                    .setToDismissThresholdTime(500);
        } else {
            return new InAppLayoutConf().setWindowWidth(WindowManager.LayoutParams.MATCH_PARENT)
                    .setWindowHeight(WindowManager.LayoutParams.MATCH_PARENT);
        }

    }

    /**
     * 通知转inapp展示前，判断联盟上横幅广告是否在展示时间内
     *
     * @return
     */
    private static long checkUnionTopBannerDelayTime(Context context) {
        long delayTime = 0;
        try {
            String state = InAppBridgeUnionSp.getUnionTopBannerState(context);
            if (!TextUtils.isEmpty(state)) {
                String[] split = state.split(STATE_SPLIT);
                long latestExposureTime = Long.parseLong(split[0]);
                int svrExposureTime = Integer.parseInt(split[1]);
                Logger.d(TAG, "checkUnionTopBannerTime, topBanner exposureTime: "
                        + latestExposureTime + ", server exposureTime: " + svrExposureTime);

                //多加3秒延时时间，动画进入退出时间
                long leftTime = System.currentTimeMillis() - (latestExposureTime + 3000);
                leftTime = leftTime < 0 ? 0 : leftTime;
                //联盟上横幅广告曝光时间是否超过 上横幅inapp的服务设置曝光时长，超过该时间则直接曝光通知转inapp
                delayTime = leftTime >= svrExposureTime ? 0 : svrExposureTime - leftTime;
                Logger.d(TAG, "checkUnionTopBannerTime, should delay time: " + delayTime + ", leftTime: " + leftTime);

            }
        } catch (Throwable t) {
        }

        return delayTime;
    }

    /**
     * 计算延时展示时间： 从应用刚启动或从后台切换到前台开始计时To，下发延时时间：Tm，当前时间Tc，则in app
     * 展示真实延时时间为： T = Tm - (Tc-To), T > 0， 则为in app真实延时时间
     *
     * @param displayDelayTime
     * @return
     */
    public static long getDelayDisplayTime(Context context, long displayDelayTime, boolean isNotifyToInApp) {
        //处于前台时长
        long stayForegroundTime = Math.max((System.currentTimeMillis() - InAppLifeListener.getLatestChangeToForeTime()), 0);

        final long delayDisplayTime = Math.max(displayDelayTime, 0);//后台设置in app延时展示时间

        //联盟上横幅展示计算通知转inapp需要延时时间
        long unionDelayTime = checkUnionTopBannerDelayTime(context);
        long foregroundDelayTime = isNotifyToInApp ? (delayDisplayTime > stayForegroundTime ? delayDisplayTime - stayForegroundTime : 0) : delayDisplayTime;
        long realDelayTime = Math.max(unionDelayTime, foregroundDelayTime);

        Logger.d(TAG, "getDelayDisplayTime - stayForegroundTime: " + stayForegroundTime + ", delayDisTime: "
                + delayDisplayTime + ", unionDelayTime: " + unionDelayTime + ", foreDelayTime: " + foregroundDelayTime
                + ", realDelayTime: " + realDelayTime);

        //是否需要延时展示, 处于前台时长。 应用进入前台时间小于需要延时时间，则进入延时展示
        if (realDelayTime > 0) {
            Logger.d(TAG, "notify inapp should delay to show, delay time: "
                    + realDelayTime + ", server delay time: " + delayDisplayTime);
        } else {
            Logger.d(TAG, "notify inapp display directory, stay foreground time: "
                    + stayForegroundTime + ", server delay time: " + delayDisplayTime);
        }

        return realDelayTime;
    }


    /**
     * notify in app 点击跳转处理
     *
     * @param context
     * @param deepLink
     * @param targetPkgName
     * @return
     */
    public static boolean jump(Context context, String deepLink, String targetPkgName, int failedAction, String failedLink) {
        if (null == context || TextUtils.isEmpty(deepLink)) {
            Logger.d(TAG, "click to jump failed, param is null, deeplink: " + deepLink);
            return false;
        }
        try {
            Logger.d(TAG, "notify inapp jump start, targetPkg:" + targetPkgName + ", deeplink: " + deepLink);

            if (TextUtils.isEmpty(targetPkgName)) {
                return NotificationHelper.handleSSP(context, deepLink, targetPkgName);
            }

            if (AndroidUtil.isAppInstalled(context, targetPkgName, deepLink)) {
                return NotificationHelper.openDeeplink(context, deepLink, targetPkgName);
            } else {
                Logger.d(TAG, "app not installed, fail_handle_type:" + failedAction + ", fail_handle_url:" + failedLink);
                switch (failedAction) {
                    case 0: //跳本应用首页 todo: 是否要跳转到首页
                        Intent launchIntent = AndroidUtil.getLaunchIntent(context);
                        if (launchIntent != null) {
                            try {
                                context.startActivity(launchIntent);
                                return true;
                            } catch (Throwable throwable) {
                                Logger.d(TAG, "start main intent error:" + throwable.getMessage());
                            }
                        }
                        break;
                    case 1: //跳LinkUri,可能是web页面
                    case 2:
                        return NotificationHelper.handleSSP(context, failedLink);
                    default:
                }
            }
        } catch (Throwable throwable) {
            Logger.w(TAG, "jump failed:" + throwable.getMessage());
        }

        return false;
    }

    /**
     * 通知转inapp最近曝光信息缓存
     *
     * @param context
     * @param svrDisplayTime
     */
    public static void setNotifyInAppState(Context context, long svrDisplayTime) {
        //服务端设置的曝光时长单位为秒，后面都使用毫秒计算，此处乘以1000
        String content = System.currentTimeMillis() + "," + svrDisplayTime * 1000;
        InAppBridgeUnionSp.setNotifyInAppState(context, content);
    }
    public static long getIntervalTime(Context context, long intervalTime) {
        try {
            long lastShowMessageTime = InAppBridgeUnionSp.getInAppShowTime(context);//当前页面上一条展示的时间
            Logger.d(TAG,"getIntervalTime lastShowMessageTime="+lastShowMessageTime);

            if (lastShowMessageTime <= 0) {//没有上一条展示时间
                return intervalTime;
            }
            long currentTimeMillis = System.currentTimeMillis();
            long diff = Math.abs(currentTimeMillis - lastShowMessageTime);
            Logger.d(TAG,"getIntervalTime currentTimeMillis="+currentTimeMillis);
            Logger.d(TAG,"getIntervalTime diff="+diff);

            //差异时间大于间隔时间
            if (diff > intervalTime) {
                Logger.d(TAG,"getIntervalTime return value= 0");

                return 0;
            }else {
                Logger.d(TAG,"getIntervalTime return value= "+(intervalTime-diff));

                return intervalTime-diff;
            }
        } catch (Throwable throwable) {

        }
        Logger.d(TAG,"getIntervalTime return intervalTime= "+intervalTime);

        return intervalTime;
    }
}
