package cn.jpush.android.scenarios.helper;

import android.content.Context;
import android.os.Bundle;
import android.os.SystemClock;


import cn.jpush.android.scenarios.tool.JCoreTool;

public class JScenariosToJCoreHelper {

    public static void startService(Context context) {
        sendScenariosStart(context);
    }

    private static void sendScenariosStart(Context context) {
        Bundle bundle = new Bundle();
        bundle.putLong("time_id", SystemClock.elapsedRealtime());
        bundle.putString("type", "start_service");
        JCoreTool.sendToJCore(context, "jpush_scenarios", bundle);
    }

}
