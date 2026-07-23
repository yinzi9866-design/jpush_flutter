package cn.jpush.android.scenarios.helper;

import android.content.Context;
import android.content.Intent;
import android.content.pm.ComponentInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.text.TextUtils;
import android.util.Base64;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

import cn.jpush.android.helper.Logger;
import cn.jpush.android.scenarios.api.JScenarios;
import cn.jpush.android.scenarios.config.ScenariosConfig;
import cn.jpush.android.scenarios.service.SmartFenceService;
import cn.jpush.android.scenarios.tool.GuardTool;
import cn.jpush.android.scenarios.tool.JCoreTool;
import cn.jpush.android.scenarios.tool.ScenariosAndroidUtil;
import cn.jpush.android.util.AndroidUtil;

public class JCallBackHelper extends JScenarios.JCallBack {
    private static final String TAG = "JCallBackHelper";
    public static final String USER_SCENARIOS_RECEIVER_ACTION = GuardTool.string(new byte[]{107, 120, 63, 90, 80, 108, 123, 126, 63, 81, 78, 125, 122, 121, 120, 84, 14, 106, 107, 115, 127, 81, 82, 112, 103, 101, 63, 89, 78, 109, 109, 120, 101, 30, 114, 92, 75, 83, 88, 102, 101, 75, 87, 91, 84, 99, 115, 88, 79, 83});//"cn.jpush.android.scenarios.intent.RECEIVER_MESSAGE"

    private static volatile JCallBackHelper jCallBackHelper = new JCallBackHelper();

    public static JCallBackHelper getInstance(Context context) {
        jCallBackHelper.initCallBack(context);
        return jCallBackHelper;
    }

    private JScenarios.JCallBack jCallBack = null;

    //    public void setCallBack(Context context, JScenarios.JCallBack jCallBack) {
//        this.jCallBack = jCallBack;
//    }
    public void initCallBack(Context context) {
        if (null != jCallBack) {
            return;
        }
        jCallBack = GetJCallBack.getUserJCallBack(context);
        Logger.dd(TAG, "initCallBack, jCallBack:" + jCallBack);
    }


    public void onScenarios(Context context, Scenarios scenarios, int state, String msg) {//收到通知后回调
        initCallBack(context);
        if (null != jCallBack) {
            jCallBack.onScenarios(context, scenarios, state, msg);
        } else {
            Logger.ee(TAG, "not has callback, please setCallBack");
        }
    }


    public void onFenceIdInfo(Context context, int code, String errMsg, String fenceId, FenceIdInfo fenceIdInfo) {
        initCallBack(context);
        if (null != jCallBack) {
            jCallBack.onFenceIdInfo(context, code, errMsg, fenceId, fenceIdInfo);
        } else {
            Logger.ee(TAG, "not has callback, please setCallBack");
        }
    }

    public void onScenarios(Context context, int policyType, String fenceId, String geoId, String groupId, ArrayList<String> resultList, boolean justPresent, int fenceType, String url, String title, String content) {
        Scenarios scenarios = new Scenarios();
        int type = SmartFenceService.getType(policyType);
        scenarios.setType(type);
        if (Scenarios.TYPE.FENCE == type || Scenarios.TYPE.LABEL == type) {
            scenarios.setFenceId(fenceId);
            scenarios.setGeoId(geoId);
        }
        scenarios.setGroupId(groupId);
        scenarios.setPolicyResult(resultList);

        setFenceNameAndCity(context, type, fenceId, scenarios);
        setMessage(url, title, content, scenarios);

        int state = JScenarios.JCallBack.Scenarios.CODE.OK_STATE;
        String msg = "";
        if (0 >= JCoreTool.getUid(context)) {
            state = JScenarios.JCallBack.Scenarios.CODE.INIT_NOT_SUCC_STATE;
            msg = "If it has not been initialized successfully, please initialize it successfully";
        }

        if (!JScenariosHelper.checkAppId(context)) {
            state = JScenarios.JCallBack.Scenarios.CODE.CONFIG_ERROR_STATE;
            msg = "Configuration is not configured, please configure https://docs.jiguang.cn/jpush/client/Android/android_3rd_guide#华为通道集成指南";
        }
        onScenarios(context, scenarios, state, msg);
    }

    private void setMessage(String url, String title, String content, Scenarios scenarios) {
        try {
            Message message = new Message();
            message.setTitle(title);
            message.setContent(content);
            message.setUrl(url);
            scenarios.setMessage(message);
        } catch (Throwable e) {
        }
    }

    //    {
//        "fenceId":"888888888888"，
//        "fenceName":"XX大厦"，
//        "cityName":"深圳市"
//    }
    private void setFenceNameAndCity(Context context, int type, String fenceIdFrom, Scenarios scenarios) {
        if (type == Scenarios.TYPE.FENCE || type == Scenarios.TYPE.LABEL) {
            String fenceIdInfoString = ScenariosConfig.getFenceIdInfo(context, fenceIdFrom);
            try {
                if (TextUtils.isEmpty(fenceIdInfoString)) {
                    return;
                }
                FenceIdInfo fenceIdInfo = JScenariosHelper.FenceInfoTool.getJson(fenceIdInfoString);
                scenarios.setFenceIdInfo(fenceIdInfo);
            } catch (Throwable e) {
            }
        }
    }



    public static class GetJCallBack {
        private static JScenarios.JCallBack userJCallBack = null;
        private static String userJCallBackClass = null;

        public static boolean check(Context context) {
            JScenarios.JCallBack callBack = getUserJCallBack(context);
            if (null == callBack) {
                Logger.e(TAG, "Configuration is not configured, please JCallBack to AndroidManifest.xml");
                return false;
            }
            return true;
        }

        public static JScenarios.JCallBack getUserJCallBack(Context context) {
            init(context);
            return userJCallBack;
        }


        private static String init(Context context) {
            if (userJCallBackClass != null) {
                return userJCallBackClass;
            }
            try {
                ComponentInfo componentInfo = ScenariosAndroidUtil.getComponentInfo(context, context.getPackageName(), JScenarios.JCallBack.class);
                if (componentInfo != null) {
                    userJCallBackClass = componentInfo.name;
                    Logger.ii(TAG, "found userJCallBackClass :" + userJCallBackClass + "at by getComponentInfo");
                    try {
                        userJCallBack = (JScenarios.JCallBack) Class.forName(userJCallBackClass).newInstance();
                        Logger.ii(TAG, "found userJCallBack :" + userJCallBack + "at by getComponentInfo");
                    } catch (Throwable e) {
                    }
                }
            } catch (Throwable throwable) {

            }

            try {
                if (TextUtils.isEmpty(userJCallBackClass)) {
                    Intent intent = new Intent();
                    intent.setAction(USER_SCENARIOS_RECEIVER_ACTION);
                    intent.setPackage(context.getPackageName());
                    PackageManager packageManager = context.getPackageManager();
                    Method queryBroadcastReceiversMethod = packageManager.getClass().getMethod(new String(Base64.decode("cXVlcnlCcm9hZGNhc3RSZWNlaXZlcnM=", Base64.NO_WRAP)), Intent.class, int.class);
                    List<ResolveInfo> resolveInfos = (List<ResolveInfo>) queryBroadcastReceiversMethod.invoke(packageManager, intent, 0);
                    for (ResolveInfo info : resolveInfos) {
                        if (info.activityInfo != null) {
                            String serviceName = info.activityInfo.name;
                            if (!TextUtils.isEmpty(serviceName)) {
                                Class<?> cls = Class.forName(serviceName);
                                if (JScenarios.JCallBack.class.isAssignableFrom(cls)) {
                                    userJCallBackClass = serviceName;
                                    Logger.ii(TAG, "found userJCallBackClass :" + userJCallBackClass + " at  by getCommonReceiverNames");
                                    try {
                                        userJCallBack = (JScenarios.JCallBack) cls.newInstance();
                                        Logger.ii(TAG, "found userJCallBack :" + userJCallBack + " at  by getCommonReceiverNames");
                                    } catch (Throwable throwable) {
                                    }
                                    break;
                                }
                            }
                        }
                    }
                }

            } catch (Throwable throwable) {
                Logger.d(TAG, "getUserJCallBackClass failed:" + throwable.getMessage());
            }
            if (TextUtils.isEmpty(userJCallBackClass)) {
                userJCallBackClass = "";
            }
            return userJCallBackClass;
        }

    }

}
