package cn.jpush.android.scenarios.tool;

import android.content.Context;
import android.text.TextUtils;

import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;

import cn.jpush.android.helper.Logger;
import cn.jpush.android.local.ActionHelper;
import cn.jpush.android.scenarios.helper.LabelHelper;

public class JPushTool {
    private static final String TAG = "JPushTool";
    private static final AtomicBoolean sCallBackAdded = new AtomicBoolean(false);

    public static void addCallBack(Context context) {
        if (sCallBackAdded.get()) {
            Logger.d(TAG, "addCallBack already added");
            return;
        }
        long uid = JCoreTool.getUid(context);
        if (uid > 0) {
            Logger.d(TAG, "addCallBack uid > 0");
            return;
        }
        if (sCallBackAdded.compareAndSet(false, true)) {
            Logger.d(TAG, "addCallBack addCallBack");
            ActionHelper.getInstance().addCallBack(context, CallBack.class);
        }
    }

    public static class CallBack extends ActionHelper.CallBack {

        @Override
        public void onData(Context context, String type, Object object) {
            Logger.d(TAG, "onData type: " + type + ", object: " + object);
            if (TYPE_ADD_CALLBACK_SUCCESS.equals(type)) {
                if (object instanceof Map) {
                    Map map = (Map) object;
                    Object register = map.get(TYPE_REGISTER);
                    if (null != register) {
                        setFenceSwitch(context, TYPE_REGISTER, register);
                    }
                    Object isConnected = map.get(TYPE_TCP_CONNECTED);
                    if (null != isConnected) {
                        setFenceSwitch(context, TYPE_TCP_CONNECTED, isConnected);
                    }
                }
            } else {
                setFenceSwitch(context, type, object);
            }
        }

        public void setFenceSwitch(Context context, String type, Object object) {
            if (LabelHelper.SUITCH_NOW == LabelHelper.SWITCH_OLD) {
                Logger.d(TAG, "is SWITCH_OLD now");
                return;
            }
            setFenceSwitchImp(context, type, object);
        }

        public void setFenceSwitchImp(Context context, String type, Object object) {
            if (TYPE_REGISTER.equals(type)) {
                if (object instanceof String) {
                    if (!TextUtils.isEmpty((String) object)) {//注册成功
                        LabelHelper.setFenceSwitch(context, true);
                    }
                }

            } else if (TYPE_TCP_CONNECTED.equals(type)) {
                if (object instanceof Boolean) {
                    if ((boolean) object) {//长连接成功
                        LabelHelper.setFenceSwitch(context, true);
                    }
                }

            }
        }
    }
}
