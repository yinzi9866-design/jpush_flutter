package cn.jpush.android.service;

import android.content.Context;
import android.os.Bundle;
import android.text.TextUtils;

import com.hihonor.push.sdk.HonorMessageService;
import com.hihonor.push.sdk.HonorPushDataMsg;


import org.json.JSONObject;

import java.lang.ref.WeakReference;

import cn.jpush.android.helper.Logger;
import cn.jpush.android.thirdpush.honor.HonorPushHelper;
import cn.jpush.android.thirdpush.honor.HonorPushManager;

public class JHonorService extends HonorMessageService {
    private static final String TAG = "HonorPushHelper";
    private static WeakReference<Context> gContext;
    private static final String APP_ID = "appId";
    private static final String SENDER_ID = "senderId";
    private static final String JMESSAGE_EXTRA = "JMessageExtra";

    public void setContext(Context context) {
        if (gContext == null) {
            gContext = new WeakReference<>(context);
        }
    }

    @Override
    public void onMessageReceived(HonorPushDataMsg dataMessage) {
//        super.onMessageReceived(dataMessage);
        Logger.d(TAG, "onMessageReceived:" + dataMessage);
        if (dataMessage == null) {
            Logger.dd(TAG, "remoteMessage was null");
            return;
        }

        Context context = this;
        if (gContext != null && gContext.get() != null) {
            context = gContext.get();
        }
        String content = dataMessage.getData();
        if (content != null) {
            try {
                JSONObject jsonObject = new JSONObject(content);
                Bundle bundle = new Bundle();
                bundle.putString(APP_ID, jsonObject.getString(APP_ID));
                bundle.putString(SENDER_ID, jsonObject.getString(SENDER_ID));
                bundle.putString(JMESSAGE_EXTRA, jsonObject.getString(JMESSAGE_EXTRA));
                bundle.putByte(HonorPushManager.KEY_PLATFORM, HonorPushHelper.PLATFORM_HONOR);
                HonorPushManager.sendActionByJCore(context, bundle, HonorPushManager.ACTION_PLUGIN_PALTFORM_ON_MESSAGING);
            } catch (Throwable e) {

            }
        }

    }

    @Override
    public void onNewToken(String token) {
        super.onNewToken(token);
        Logger.ki(TAG, "onNewToken:" + token);
        if(!TextUtils.isEmpty(token)){
            HonorPushHelper.sendToken(getApplication().getApplicationContext(), token);
        }
    }
}
