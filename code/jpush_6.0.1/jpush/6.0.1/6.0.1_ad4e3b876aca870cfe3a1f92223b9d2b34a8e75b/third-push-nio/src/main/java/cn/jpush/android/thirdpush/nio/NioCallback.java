package cn.jpush.android.thirdpush.nio;


import android.os.Bundle;
import android.text.TextUtils;

import com.skyui.push.sdk.IPushCallback;

import org.json.JSONObject;

import cn.jpush.android.helper.Logger;

public class NioCallback implements IPushCallback {
    public static final String TAG = "NioPushHelper";

    @Override
    public void onRegister(String rid) {
        Logger.ke(TAG, "onRegister rid=" + rid);
        NioPushHelper.sendException("0");
        NioPushHelper.sendToken(rid);
    }

    @Override
    public void onRegisterError(int code, String message) {
        Logger.ke(TAG, "onRegister code=" + code + " message=" + message);
        NioPushHelper.sendException(code + "");
    }

    @Override
    public void onUnRegister(String rid) {
        Logger.ke(TAG, "onUnRegister rid=" + rid);
    }

    @Override
    public void onUnRegisterError(int code, String message) {
        Logger.ke(TAG, "onUnRegisterError code=" + code + " message=" + message);
    }

    @Override
    public void onReceivePassThroughMessage(String msgId, String appData) {
        Logger.ke(TAG, "onReceivePassThroughMessage msgId=" + msgId + " appData=" + appData);
        if (!TextUtils.isEmpty(appData)) {
            try {
                JSONObject jsonObject = new JSONObject(appData);
                Bundle bundle = new Bundle();
                bundle.putString(APP_ID, jsonObject.getString(APP_ID));
                bundle.putString(SENDER_ID, jsonObject.getString(SENDER_ID));
                jsonObject.remove(APP_ID);
                jsonObject.remove(SENDER_ID);
                bundle.putString(JMESSAGE_EXTRA, jsonObject.toString());
                bundle.putByte(NioPushManager.KEY_PLATFORM, NioPushHelper.PLATFORM_NIO);
                NioPushManager.sendActionByJCore(NioPushHelper.mContext, bundle, NioPushManager.ACTION_PLUGIN_PALTFORM_ON_MESSAGING);
            } catch (Throwable e) {
                Logger.ke(TAG, "onNotificationMessageArrived Throwable=" + e);
            }
        }
    }

    private static final String APP_ID = "appId";
    private static final String SENDER_ID = "senderId";
    private static final String JMESSAGE_EXTRA = "JMessageExtra";

    @Override
    public void onNotificationMessageArrived(String msgId, String appData) {
        Logger.ke(TAG, "onNotificationMessageArrived msgId=" + msgId + " appData=" + appData);
        NioPushHelper.doAction(msgId,appData, NioPushManager.ACTION_NOTIFICATION_ARRIVED);
    }


    @Override
    public void onNotificationMessageClicked(int clickType, String msgId, String appData) {
        Logger.ke(TAG, "onNotificationMessageClicked msgId=" + msgId + " appData=" + appData + " clickType=" + clickType);
        NioPushHelper.doAction(msgId,appData, NioPushManager.ACTION_NOTIFICATION_CLCKED);
    }

    @Override
    public void onNotificationMessageCancel(String msgId, String appData) {
        Logger.ke(TAG, "onNotificationMessageCancel msgId=" + msgId + " appData=" + appData);
    }
}
