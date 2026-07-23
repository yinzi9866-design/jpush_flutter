package cn.jpush.android.webview.bridge;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.text.TextUtils;
import android.webkit.JavascriptInterface;
import android.widget.Toast;

import org.json.JSONException;
import org.json.JSONObject;

import java.lang.ref.WeakReference;

import cn.jpush.android.api.JPushInterface;
import cn.jpush.android.helper.JPushReportHelper;
import cn.jpush.android.helper.Logger;
import cn.jpush.android.helper.ReportStateCode;
import cn.jpush.android.local.JPushConstants;
import cn.jpush.android.message.PushEntity;
import cn.jpush.android.notification.NotificationHelper;
import cn.jpush.android.inapp.InAppManager;
import cn.jpush.android.ui.PopWinActivity;
import cn.jpush.android.ui.PushActivity;
import cn.jpush.android.util.AndroidUtil;

public class WebViewHelper {
    private static final String TAG = "WebViewHelper";
    private final WeakReference<Activity> mActivity;
    private final PushEntity mEntity;
    private boolean mIsJsCallback = false;
    private static String mLanguage = null;

    public WebViewHelper(Context context, PushEntity entity) {
        this.mActivity = new WeakReference<>((Activity) context);
        this.mEntity = entity;
        mIsJsCallback = false;
    }


    @JavascriptInterface
    public void createShortcut(String name, String url, String iconId) {

    }

    @JavascriptInterface
    public void click(String actionId, String shouldClose, String shouldCancelNotification) {

        Logger.d(TAG, "Web callback:click - actionId:" + actionId
                + ", shouldClose:" + shouldClose
                + ", shouldCancelNotification:" + shouldCancelNotification);
        try {
            userClick(actionId);

            boolean needClose = false;
            boolean needCancel = false;

            needClose = Boolean.parseBoolean(shouldClose);
            needCancel = Boolean.parseBoolean(shouldCancelNotification);

            if (needCancel) {
                NotificationHelper.cancelNotification(JPushConstants.mApplicationContext, mEntity);
            }
            if (needClose && null != mActivity.get()) {
                mActivity.get().finish();
            }

        } catch (Throwable e) {
        }

    }

    private void userClick(String param) {
        try {
            long actionId = ReportStateCode.RESULT_TPPE_INVALID_PARAM;
            try {
                actionId = Long.parseLong(param);
            } catch (Exception e) {
                Logger.e(TAG, "Invalid actionId from Web - " + param);
            }
            JPushReportHelper.reportMsgResult(mEntity.messageId, actionId, JPushConstants.mApplicationContext);
        } catch (Throwable t) {

        }
    }

    @JavascriptInterface
    public void download(String actionId, String downladUrl, String msgType) {
        Logger.v(TAG, "msgType from web: " + msgType);
        download(actionId, downladUrl);
    }

    @JavascriptInterface
    public void startActivityByName(String activityName, String params) {
        Logger.d(TAG, "activityName = " + activityName);
        try {
            if (TextUtils.isEmpty(activityName)) {
                Logger.ee(TAG, "The activity name is null or empty, Give up..");
            }
            Context context = JPushConstants.mApplicationContext;
            if (null == context) return;
            Class activityClass;
            try {
                activityClass = Class.forName(activityName);
            } catch (Exception e) {
                Logger.ee(TAG, "The activity name is invalid, Give up..");
                return;
            }

            Intent intent = new Intent(context, activityClass);
            intent.putExtra(JPushInterface.EXTRA_ACTIVITY_PARAM, params);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            context.startActivity(intent);
        } catch (Throwable t) {

        }
    }

    @JavascriptInterface
    public void startActivityByIntent(String intentName, String params) {
        Context context = JPushConstants.mApplicationContext;
        if (null == context) return;
        try {
            Intent intent = new Intent(intentName);
            intent.addCategory(context.getPackageName());
            intent.putExtra(JPushInterface.EXTRA_EXTRA, params);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            context.startActivity(intent);
        } catch (Throwable e) {
            Logger.ee(TAG, "Unhandle intent : " + intentName);
        }
    }

    @JavascriptInterface
    public void triggerNativeAction(String params) {
        Context context = mActivity.get();
        if (null == context) return;
//        AndroidUtil.sendBroadcast(context, JPushInterface.ACTION_RICHPUSH_CALLBACK, params);
    }

    @JavascriptInterface
    public void startMainActivity(String params) {

        Context context = mActivity.get();
        if (null == context) return;
        try {
            //先finish在start，防止PushActivity在被拉起的情况下无法展示
            ((Activity) context).finish();
            AndroidUtil.startMainActivity(context, params);
        } catch (Exception e) {
            Logger.ee(TAG, "startMainActivity failed");
        }
    }

    @JavascriptInterface
    public void download(String actionId, String downladUrl) {
        if (null == mActivity.get()) return;

        userClick(actionId);

        download(downladUrl);

        NotificationHelper.cancelNotification(JPushConstants.mApplicationContext, mEntity);
        mActivity.get().finish();
    }

    @JavascriptInterface
    public void download(String downladUrl) {
        if (null == mActivity.get()) return;

        Logger.d(TAG, "Web callback:download - " + downladUrl);
//		Context context = mActivity.get();

//		Entity entity = mEntity;
//		if (entity.isMsgTypeAAndUpdate()) {
//			PkEntity pkEntity = (PkEntity) entity;
//			if (TextUtils.isEmpty(pkEntity.aDownloadUrl)) {
//				pkEntity.aDownloadUrl = downladUrl;
//			}
//    		if (!TextUtils.isEmpty(pkEntity._aSavedPath)) {
//    			AndroidUtil.installPackage(context, pkEntity._aSavedPath);
//            	NotificationHelper.cancelNotification(context, pkEntity,
//            			NotificationHelper.TYPE_MESSAGE_SHOW);
//            	NotificationHelper.cancelNotification(context, pkEntity,
//            			NotificationHelper.TYPE_MESSAGE_DOWNLOADED);
//    			return;
//    		}
//
//		} else if (entity.isMsgTypeVideo()) {
//			VideoEntity videoEntity = (VideoEntity) entity;
//			if (TextUtils.isEmpty(videoEntity.videoPlayUrl)) {
//				videoEntity.videoPlayUrl = downladUrl;
//			}
//    		if (!TextUtils.isEmpty(videoEntity._videoSavedPath)) {
//                context.startActivity(AndroidUtil.getIntentForStartPushActivity(context, entity, false));
//    			return;
//    		}
//
//		} else {
//			Logger.w(TAG, "Invalid messageType for download - " + entity.type);
//			return;
//		}
//
//		ServiceInterface.executeDownload(context, entity);
    }

    @JavascriptInterface
    public void close() {
        if (null != mActivity.get()) {
            Logger.d(TAG, "Web callback:close");
            mActivity.get().finish();
        }
    }

    @JavascriptInterface
    public void showToast(String toast) {
        if (null != mActivity.get()) {
            Logger.d(TAG, "Web callback:showToast - " + toast);
            Toast.makeText(mActivity.get(), toast, Toast.LENGTH_LONG).show();
        }
    }

    @JavascriptInterface
    public void executeMsgMessage(String json) {
//        if (JCoreManager.getDebugMode()) {
//            Logger.d(TAG, "Web callback:executeMsgMessage - " + json);
//            if (mActivity.get() == null) return;
//
//            ProtocolHelper.parseOriginalMsgMessage(mActivity.get(), json);
//        }
    }


    @JavascriptInterface
    public void showTitleBar() {
        try {
            if (null != mActivity.get()) {
                if (mActivity.get() instanceof PushActivity) {
                    ((PushActivity) mActivity.get()).showTitleBar();
                }
            }
        } catch (Throwable throwable) {

        }

    }

    @JavascriptInterface
    public void startPushActivity(String url) {
        try {
            Logger.d(TAG, "[startPushActivity]:" + url + ",activity:" + mActivity.get());
            if (null != mActivity.get()) {
                if (mActivity.get() instanceof PopWinActivity) {
                    ((PopWinActivity) mActivity.get()).startPushActivity(url);
                }
            }
        } catch (Throwable throwable) {

        }
    }

    /********************** in-app interface Start ***************************/
    /**
     * 应用内消息点击事件  actionTye 点击事件类型 0 关闭in-app窗口；1跳转 2 跳转并关闭窗口
     *
     * @param param
     */
    @JavascriptInterface
    public void inAppClick(String param) {
        try {
            JSONObject jsonObject = new JSONObject(param);
            int actionTye = jsonObject.optInt("actionType");
            String actionKey = jsonObject.optString("param");

            Logger.d(TAG, "h5 click, actionType: " + actionTye + ", actionKey: " + actionKey + ", param: " + param);

            InAppManager.getInstance().onH5Click(JPushConstants.mApplicationContext, mEntity);
        } catch (Throwable e) {
            Logger.w(TAG, "h5 click failed, " + e.getMessage());
        }
    }

    /**
     * js完成加载状态回调 statusCode 0 成功加载，1加载失败(文本、图片为空）；2图片问题（图片错误或加载超时） msg 加载描述
     *
     * @param param
     */
    @JavascriptInterface
    public void onLoadCallback(String param) {
        try {
            Logger.d(TAG, "onLoadCallback : " + param);
            if (mIsJsCallback) {//js可能出现多次回调，sdk仅处理第一次回调
                Logger.d(TAG, "js callback already, param: " + param);
                return;
            }
            mIsJsCallback = true;
            Context context = JPushConstants.mApplicationContext;
            if (null == context && mActivity.get() != null) {
                context = mActivity.get().getApplicationContext();
            }

            JSONObject jsonObject = new JSONObject(param);
            int statusCode = jsonObject.optInt("statusCode");
            String msg = jsonObject.optString("msg");

            if (statusCode != 0) {//js数据加载失败
                Logger.ww(TAG, "msg tpl load failed, code: " + statusCode + ", errMsg: " + msg);
            }
            InAppManager.getInstance().onLoadSuccess(context, mEntity, statusCode==0);
        } catch (Throwable t) {
            Logger.w(TAG, "[onLoadCallback] parse param error. " + t.getMessage());
        }
    }

    /**
     * js获取模板数据
     *
     * @return
     */
    @JavascriptInterface
    public String getTplData() {
        if(null == mEntity){
            Logger.w(TAG, "[getTplData] entity is null");
            return "";
        }

        Logger.d(TAG, "[getTplData] js get template data: " + mEntity.inAppTplData);

        return mEntity.inAppTplData;
    }

    /**
     * 数据上报
     *
     * @param param
     */
    @JavascriptInterface
    public void reportData(String param) {
    }

    @JavascriptInterface
    public String getDevInfo() {
        return "";
    }

    @JavascriptInterface
    public String getNotificationInfo() {
        return "";
    }

    private JSONObject getDeviceJson(Context context) throws JSONException {
        //通过该接口获取设备信息，数据采集可以受后台动态控制
        return new JSONObject();
    }

    @JavascriptInterface
    public String getTplExtraData(){
        return "";
    }


    /********************** in-app interface End ***************************/
}
