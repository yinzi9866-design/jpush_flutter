package cn.jpush.android.service;

import android.content.Context;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;

import com.xiaomi.mipush.sdk.ErrorCode;
import com.xiaomi.mipush.sdk.MiPushClient;
import com.xiaomi.mipush.sdk.MiPushCommandMessage;
import com.xiaomi.mipush.sdk.MiPushMessage;
import com.xiaomi.mipush.sdk.PushMessageReceiver;

import org.json.JSONObject;

import java.io.UnsupportedEncodingException;
import java.net.URLDecoder;
import java.util.Map;
import java.util.Set;

import cn.jpush.android.helper.Logger;
import cn.jpush.android.thirdpush.xiaomi.XMPushHelper;
import cn.jpush.android.thirdpush.xiaomi.XMPushManager;


/**
 * 小米推送sdk的消息接受
 * */
public class PluginXiaomiPlatformsReceiver extends PushMessageReceiver {
    private static final String TAG = "XMPlatformsReceiver";

    @Override
    public void onReceivePassThroughMessage(final Context context, final MiPushMessage message) {
        Logger.dd(TAG,"onReceivePassThroughMessage is called. " + message);
        //Receive a passthrough message. Content is
        if(message == null){
            Logger.v(TAG, "message is null");
            return;
        }

        String content = message.getContent();
        if (content == null || content.isEmpty()) {
            Logger.d(TAG, "data is null");
            return;
        }

        try {
            Bundle bundle = new Bundle();
            //小点厂商通道下发数据会被ulr encode，所以取出数据时需要decode处理一下
            String decodeContent = URLDecoder.decode(message.getContent(), "UTF-8");
            JSONObject jsonContent = new JSONObject(decodeContent);
            String messageData = jsonContent.optString("JMessageExtra", "");
            Logger.d(TAG, "content: " + decodeContent + ", msgData: " + messageData);
            if(!TextUtils.isEmpty(messageData)) {
                bundle.putByte(XMPushManager.KEY_PLATFORM, XMPushHelper.PLATFORM_XIAOMI);
                bundle.putString("JMessageExtra", messageData);
                bundle.putString("appId", jsonContent.optString("appId", ""));
                bundle.putString("senderId", jsonContent.optString("senderId", ""));
                XMPushManager.sendActionByJCore(context, bundle, XMPushManager.ACTION_PLUGIN_PALTFORM_ON_MESSAGING);
            }
        } catch (Throwable e) {
            Logger.w(TAG, "parse content error: " + e.getMessage());
        }
    }

    /**
     * click will not callback
     * @param context
     * @param message
     */
    @Override
    public void onNotificationMessageClicked(Context context, MiPushMessage message) {
        Logger.dd(TAG,"onNotificationMessageClicked is called. " + message);
        if(message == null){
            Logger.v(TAG,"message was null");
            return;
        }
        //Clicked a notification message. Content is
        XMPushHelper.doMiPushMessage(context,message,XMPushManager.ACTION_NOTIFICATION_CLCKED);
    }

    @Override
    public void onNotificationMessageArrived(Context context, MiPushMessage message) {
        Logger.dd(TAG, "onNotificationMessageArrived is called. " + message);
        if(message == null){
            Logger.v(TAG,"message was null");
            return;
        }
        //Arrived a notification message. Content is
        XMPushHelper.doMiPushMessage(context,message,XMPushManager.ACTION_NOTIFICATION_ARRIVED);

    }

    @Override
    public void onCommandResult(Context context, MiPushCommandMessage message) {
        Logger.dd(TAG,"onCommandResult is called. " + message);
        if(message == null){
            Logger.v(TAG,"message was null");
            return;
        }
        try {
            String command = message.getCommand();
            if (MiPushClient.COMMAND_REGISTER.equals(command)) {
                String regId=null;
                if (message.getResultCode() == ErrorCode.SUCCESS) {
                    //JPush 接入xiaomi SDK
                    regId = MiPushClient.getRegId(context);
                }
                Bundle bundle = new Bundle();
                bundle.putString(XMPushManager.KEY_TTOKEN,regId);
                bundle.putByte(XMPushManager.KEY_PLATFORM,XMPushHelper.PLATFORM_XIAOMI);
                XMPushManager.doAction(context,XMPushManager.ACTION_RREGISTER_TTOKEN,bundle);
            }
        }catch (Throwable e){
            Logger.w(TAG,"#unexcepted - action onCommandResult error:"+e);
        }
    }

    @Override
    public void onReceiveRegisterResult(Context context, MiPushCommandMessage message) {
        if(message!=null){
            //小米成功code 已经为0，可以直接使用
            XMPushHelper.sendException(context,String.valueOf(message.getResultCode()));
            if(message.getResultCode() == ErrorCode.SUCCESS){
                Logger.kd(TAG,"xiao mi push register success");
            }else{
                Logger.ke(TAG,"xiao mi push register failed - errorCode:" + message.getResultCode() + ",reason:"+message.getReason());
            }
        }
    }
}
