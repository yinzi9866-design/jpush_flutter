package cn.jpush.android.service;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;

import com.huawei.hms.push.HmsMessageService;
import com.huawei.hms.push.RemoteMessage;

import java.lang.ref.WeakReference;
import java.net.URISyntaxException;
import java.util.Arrays;
import java.util.Map;
import java.util.Set;

import javax.xml.transform.sax.TransformerHandler;

import cn.jpush.android.helper.Logger;
import cn.jpush.android.thirdpush.huawei.HWPushHelper;
import cn.jpush.android.thirdpush.huawei.HWPushManager;

public class PluginHuaweiPlatformsService extends HmsMessageService {

    private static final String TAG = "PluginHuaweiPlatformsService";

    private static WeakReference<Context> gContext;

    public void setContext(Context context){
        if(gContext == null){
            gContext = new WeakReference<>(context);
        }
    }

    @Override
    public void onNewToken(String token) {
        //APP调用getToken接口向服务端申请token，如果服务端当次没有返回token值，后续服务端返回token通过此接口返回。
        //开发者继承HmsMessageService类并重写onNewToken方法来保存返回的token。
        //请在10s内完成onNewToken方法回调处理，超过10s开发者自己起线程处理。
        super.onNewToken(token);
        Logger.ii(TAG,"onNewToken:"+token);
        Context context = this;
        if(gContext != null && gContext.get() != null){
            context = gContext.get();
        }
        HWPushHelper.sendToken(context,token);
    }

    @Override
    public void onMessageReceived(RemoteMessage remoteMessage) {
        //APP调用此接口可用于接收透传消息。
        //开发者如果订阅了主题消息或者接收下行设备组消息抑或是APP服务器推送透传消息到客户端APP，客户端APP要接收消息需要创建服务子类继承HmsMessageService
        //开发者需在10s内完成onMessageReceived方法回调处理，超过10s开发者自己起线程处理。
        super.onMessageReceived(remoteMessage);
        try{
            Logger.dd(TAG,"onMessageReceived:"+remoteMessage);
            if(remoteMessage == null){
                Logger.dd(TAG,"remoteMessage was null");
                return;
            }

            Context context = this;
            if(gContext != null && gContext.get() != null){
                context = gContext.get();
            }
            if(remoteMessage.getDataOfMap() != null){
                //收到自定义消息 key-val: getDataOfMap ; 自定义val: getData remoteMessage.getData() != null
                Map<String, String> data = remoteMessage.getDataOfMap();
                if (data == null || data.isEmpty()) {
                    Logger.d(TAG, "data is null");
                }

                Bundle bundle = new Bundle();
                Set<Map.Entry<String, String>> entries = data.entrySet();
                for (Map.Entry<String, String> entry : entries) {
                    String key = entry.getKey();
                    String value = entry.getValue();
                    bundle.putString(key, value);
                }
                bundle.putByte(HWPushManager.KEY_PLATFORM, HWPushHelper.PLATFORM_HUAWEI);
                HWPushManager.sendActionByJCore(context, bundle, HWPushManager.ACTION_PLUGIN_PALTFORM_ON_MESSAGING);
            }
            RemoteMessage.Notification notification = remoteMessage.getNotification();
            if(notification == null){
                Logger.dd(TAG,"remoteMessage notification was null");
                return;
            }
            if(TextUtils.isEmpty(notification.getIntentUri())){
                Logger.dd(TAG,"notification intentUri is empty");
                return;
            }
            // notification intentUri 都不为空代表当前为通知不展示消息
            HWPushHelper.doHWPushMessage(context,notification, HWPushManager.ACTION_NOTIFICATION_UN_SHOW);
        } catch (Throwable ex){
            Logger.w(TAG, "[onMessageReceived] error." + ex.getMessage());
        }
    }

    @Override
    public void onMessageSent(String msgId) {
        //APP调用此接口可获取上行消息或设备组消息发送结果。
        //APP调用send接口发送上行消息后，APP继承HmsMessageService类并重写onMessageSent方法接收发送结果，如果回调到本方法，代表消息发送成功。
        //开发者需在10s内完成onMessageSent方法回调处理，超过10s开发者自己起线程处理。
        super.onMessageSent(msgId);
    }

    @Override
    public void onSendError(String msgId, Exception exception) {
        //APP调用此接口可获取上行消息或设备组消息发送结果。
        //APP调用send接口发送上行消息后，APP继承HmsMessageService重写onSendError方法接收发送结果。
        //开发者需在10s内完成onSendError方法回调处理，超过10s开发者自己起线程处理。
        super.onSendError(msgId, exception);
    }

    @Override
    public void onDeletedMessages() {
        //本接口实现为空，APP无需调用
        super.onDeletedMessages();
    }

}
