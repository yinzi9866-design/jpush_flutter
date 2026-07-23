package cn.jpush.android.scenarios.service;

import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.os.Binder;
import android.os.IBinder;

import cn.jpush.android.helper.Logger;
import cn.jpush.android.scenarios.api.JScenarios;
import cn.jpush.android.scenarios.helper.JScenariosHelper;
import cn.jpush.android.scenarios.helper.JScenariosToJCoreHelper;
import cn.jpush.android.scenarios.tool.JCoreTool;

public class SmartFenceService extends Service {
    private static final String TAG = "SmartFenceService";
    private static final String ACTION = "com.huawei.hms.location.action.common.geofence";
    private static final String ACTION_JG = "com.huawei.hms.location.action.jg.geofence";

    public interface SCENARIOS_TYPE {
        //"policyType":0, // 0:默认策略，1：标签策略，2：wifi策略
        int FENCE = 0;
        int TAG = 1;
        int WIFI = 2;
    }

    public interface SCENARIOS_KEY {

        String POLICY_TYPE = "policyType";
        String POLICY_RESULT = "policyResult";
        String FENCE_ID = "fenceId";
        String GEO_ID = "geoId";
        String GROUP_ID = "groupId";
        String GROUP_NAME = "groupName";
        String JUST_PRESENT = "justPresent";
        String FENCE_TYPE = "fenceType";
        String MESSAGE_URL = "url";
        String MESSAGE_TITLE = "title";
        String MESSAGE_CONTENT = "content";
    }

    public static int getType(int policyType) {
        int type = JScenarios.JCallBack.Scenarios.TYPE.FENCE;
        if (SmartFenceService.SCENARIOS_TYPE.FENCE == policyType) {
            type = JScenarios.JCallBack.Scenarios.TYPE.FENCE;
        } else if (SmartFenceService.SCENARIOS_TYPE.WIFI == policyType) {
            type = JScenarios.JCallBack.Scenarios.TYPE.WIFI;
        } else if (SmartFenceService.SCENARIOS_TYPE.TAG == policyType) {
            type = JScenarios.JCallBack.Scenarios.TYPE.LABEL;
        }
        return type;
    }

    // onBind 方法需要返回一个 Binder 对象，不为 null 即可
    @Override
    public final IBinder onBind(final Intent intent) {
        Logger.dd(TAG, "onBind:");
        if (intent != null) {
            String action = intent.getAction();
            Logger.dd(TAG, "onBind action:" + action);
            if (ACTION.equals(action) || ACTION_JG.equals(action)) {
                Context applicationContext = getApplicationContext();
                JScenariosToJCoreHelper.startService(applicationContext);
                JScenariosHelper.FenceInfoTool.scenarios(applicationContext, intent);
            }
        }
        return onScenariosBind(intent);
    }

    public IBinder onScenariosBind(Intent intent){
        return new Binder();
    }
}
