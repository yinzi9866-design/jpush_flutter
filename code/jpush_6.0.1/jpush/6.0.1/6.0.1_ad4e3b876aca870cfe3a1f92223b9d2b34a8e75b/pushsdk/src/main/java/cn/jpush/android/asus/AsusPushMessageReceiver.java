package cn.jpush.android.asus;

import android.content.Context;

import cn.jiguang.push.asus.PushMessageReceiver;
import cn.jiguang.push.asus.api.CmdMessage;
import cn.jpush.android.thirdpush.ThirdPushManager;

public class AsusPushMessageReceiver extends PushMessageReceiver {
    @Override
    public void onRegister(Context context, String s) {
        ThirdPushManager.getInstance().uploadRegIdOnMainProcess(context,AsusPushHelper.PLATFORM_ASUS,s);
    }

    @Override
    public void onCommandResult(Context context, CmdMessage cmdMessage) {
        if (cmdMessage != null) {
            AsusPushHelper.sendException(context, cmdMessage.getErrorCode());
        }
    }
}
