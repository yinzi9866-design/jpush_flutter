package cn.jpush.android.scenarios.helper;

import android.content.Context;
import android.content.Intent;
import android.text.TextUtils;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;

import cn.jpush.android.api.JPushInterface;
import cn.jpush.android.api.JPushMessage;
import cn.jpush.android.data.JPushConfig;
import cn.jpush.android.helper.Logger;
import cn.jpush.android.scenarios.api.JScenarios;
import cn.jpush.android.scenarios.service.SmartFenceService;
import cn.jpush.android.scenarios.tool.AndoridTool;
import cn.jpush.android.scenarios.tool.HandlerHttpTool;
import cn.jpush.android.scenarios.tool.HandlerTool;
import cn.jpush.android.scenarios.tool.JCoreTool;
import cn.jpush.android.scenarios.tool.JPushTool;

public class JScenariosHelper {
    private static final String TAG = "JScenariosHelper";


    public static void init(Context context) {
        init(context, null);
    }

    public static void init(Context context, JPushConfig config) {
        JCoreTool.setInIt(context);
        if (checkAppId(context) && JCallBackHelper.GetJCallBack.check(context)) {
            JPushTool.addCallBack(context);
            if (config != null) {
                JPushInterface.init(context, config);
            } else {
                JPushInterface.init(context);
            }
            LabelHelper.setFenceSwitch(context, false);
        }
    }


    public static boolean checkAppId(Context context) {
        String appID = AndoridTool.getAppID(context);
        if (TextUtils.isEmpty(appID)) {
            Logger.e(TAG, "Configuration is not configured, please configure https://docs.jiguang.cn/jpush/client/Android/android_3rd_guide#华为通道集成指南");
            return false;
        }
        return true;
    }

//    public static void setCallBack(Context context, JScenarios.JCallBack jCallBack) {
//        Logger.dd(TAG, "setCallBack jCallBack:" + jCallBack);
//        JCallBackHelper.getInstance().setCallBack(context, jCallBack);
//    }

    public static void onTagOperatorResult(final Context context, final JPushMessage jPushMessage) {
        HandlerTool.post(new Runnable() {
            @Override
            public void run() {
                LabelHelper.onTagOperatorResult(context, jPushMessage);
            }
        });
    }

    public static void query(final Context context, final String fenceId, JScenarios.FenceIdInfoCallBack jCallBack) {
        HandlerHttpTool.post(new Runnable() {
            @Override
            public void run() {
                LabelHelper.query(context, fenceId, jCallBack);
            }
        });
    }


    //    public static class MessageTool {
//        public static JScenarios.JCallBack.Message getJson(String data) {
//            try {
//                JSONObject jsonObject = new JSONObject(data);
//                String fenceId = jsonObject.optString("fenceId", "");
//                String fenceName = jsonObject.optString("fenceName", "");
//                String cityName = jsonObject.optString("cityName", "");
//                String typesName = jsonObject.optString("typesName", "");
//                JScenarios.JCallBack.FenceIdInfo fenceIdInfo = new JScenarios.JCallBack.FenceIdInfo();
//                fenceIdInfo.setFenceId(fenceId);
//                fenceIdInfo.setFenceName(fenceName);
//                fenceIdInfo.setFenceCityName(cityName);
//                fenceIdInfo.setTypesName(typesName);
//                return fenceIdInfo;
//            } catch (Throwable e) {
//            }
//            return null;
//        }
//
//        public static boolean isEmpty(JScenarios.JCallBack.FenceIdInfo fenceInfo) {
//            String fenceName = fenceInfo.getFenceName();
//            if (null != fenceName) {
//                fenceName = fenceName.trim();
//            }
//            return TextUtils.isEmpty(fenceName);
//        }
//    }
    public static class FenceInfoTool {
        public static JScenarios.JCallBack.FenceIdInfo getJson(String data) {
            try {
                JSONObject jsonObject = new JSONObject(data);
                String fenceId = jsonObject.optString("fenceId", "");
                String fenceName = jsonObject.optString("fenceName", "");
                String cityName = jsonObject.optString("cityName", "");
                String typesName = jsonObject.optString("typesName", "");
                JScenarios.JCallBack.FenceIdInfo fenceIdInfo = new JScenarios.JCallBack.FenceIdInfo();
                fenceIdInfo.setFenceId(fenceId);
                fenceIdInfo.setFenceName(fenceName);
                fenceIdInfo.setFenceCityName(cityName);
                fenceIdInfo.setTypesName(typesName);
                return fenceIdInfo;
            } catch (Throwable e) {
            }
            return null;
        }

        public static boolean isEmpty(JScenarios.JCallBack.FenceIdInfo fenceInfo) {
            if (isEmpty(fenceInfo.getFenceName())) {
                return true;
            }
            if (isEmpty(fenceInfo.getFenceId())) {
                return true;
            }
            if (isEmpty(fenceInfo.getFenceCityName())) {
                return true;
            }
            if (isEmpty(fenceInfo.getTypesName())) {
                return true;
            }
            return false;
        }

        private static boolean isEmpty(String fenceName) {
            if (null != fenceName) {
                fenceName = fenceName.trim();
            }
            return TextUtils.isEmpty(fenceName);
        }

        public static void scenarios(final Context context, final Intent intent) {
            HandlerTool.post(new Runnable() {
                @Override
                public void run() {
                    scenariosImp(context, intent);
                }
            });
        }

        public static void scenariosImp(Context context, Intent intent) {
            try {
                Logger.dd(TAG, "scenariosImp:" + intent);
                // 智能围栏的基础信息：标识信息
                String fenceId = intent.getStringExtra(SmartFenceService.SCENARIOS_KEY.FENCE_ID);
                String geoId = intent.getStringExtra(SmartFenceService.SCENARIOS_KEY.GEO_ID);
                String groupId = intent.getStringExtra(SmartFenceService.SCENARIOS_KEY.GROUP_ID);
                String groupName = intent.getStringExtra(SmartFenceService.SCENARIOS_KEY.GROUP_NAME);
                boolean justPresent = intent.getBooleanExtra(SmartFenceService.SCENARIOS_KEY.JUST_PRESENT, false);
                int fenceType = intent.getIntExtra(SmartFenceService.SCENARIOS_KEY.FENCE_TYPE, 0);

                String url = intent.getStringExtra(SmartFenceService.SCENARIOS_KEY.MESSAGE_URL);
                String title = intent.getStringExtra(SmartFenceService.SCENARIOS_KEY.MESSAGE_TITLE);
                String content = intent.getStringExtra(SmartFenceService.SCENARIOS_KEY.MESSAGE_CONTENT);

                // 0:默认策略，1：标签策略，2：wifi策略
                int policyType = intent.getIntExtra(SmartFenceService.SCENARIOS_KEY.POLICY_TYPE, 0);
                String policyResult = intent.getStringExtra(SmartFenceService.SCENARIOS_KEY.POLICY_RESULT);
                ArrayList<String> resultList = new ArrayList<>();

                if (SmartFenceService.SCENARIOS_TYPE.WIFI == policyType) {
                    resultList = getWifiName(policyResult);
                } else if (SmartFenceService.SCENARIOS_TYPE.TAG == policyType) {
                    resultList = getTagName(policyResult);
                } else if (SmartFenceService.SCENARIOS_TYPE.FENCE == policyType) {
                } else {
                    Logger.e(TAG, "is not policy type:" + policyType);
                }
//                // 获取传递给 Intent 的 Extras
//                Bundle extras = intent.getExtras();
//                if (extras != null) {
//                    for (String key : extras.keySet()) {
//                        Object value = extras.get(key);
//                        Logger.d(TAG, "Key: " + key + ", Value: " + value);
//                    }
//                }

                ReportHelper.reportMsg(context, policyType, fenceId, geoId, groupId, groupName, resultList, justPresent, fenceType, url, title, content);

                JCallBackHelper.getInstance(context).onScenarios(context, policyType, fenceId, geoId, groupId, resultList, justPresent, fenceType, url, title, content);

            } catch (Throwable e) {
                Logger.e(TAG, "scenarios:" + e.getMessage(), e);
            } finally {
                LabelHelper.setFenceSwitch(context, false);
            }
        }

//        private static void sendScenariosLoop(Context context, String fenceId, String geoId, String groupId, boolean justPresent, int fenceType, String url, String title, String content, int policyType, ArrayList<String> resultList) {
//            HandlerTool.send(HandlerTool.SEND_SCENARIOS_OUT_TIME, 61 * 1000, new Runnable() {
//                @Override
//                public void run() {
//                    HandlerTool.remove(HandlerTool.SEND_SCENARIOS_OUT_TIME);
//                    HandlerTool.remove(HandlerTool.SEND_SCENARIOS_LOOP);
//                }
//            });
//            sendScenarios(context, fenceId, geoId, groupId, justPresent, fenceType, url, title, content, policyType, resultList);
//        }

//        private static void sendScenarios(final Context context, final String fenceId, final String geoId, final String groupId, final boolean justPresent, final int fenceType, final String url, final String title, final String content, final int policyType, final ArrayList<String> resultList) {
//            HandlerTool.send(HandlerTool.SEND_SCENARIOS_LOOP, 2 * 1000, new Runnable() {
//                @Override
//                public void run() {
//                    long uid = JCoreTool.getUid(context);
//                    if (0 >= uid) {
//                        sendScenarios(context, fenceId, geoId, groupId, justPresent, fenceType, url, title, content, policyType, resultList);
//                    } else {
//                        HandlerTool.remove(HandlerTool.SEND_SCENARIOS_OUT_TIME);
//                        HandlerTool.remove(HandlerTool.SEND_SCENARIOS_LOOP);
//                        JCallBackHelper.getInstance().onScenarios(context, policyType, fenceId, geoId, groupId, resultList, justPresent, fenceType, url, title, content);
//                    }
//                }
//            });
//        }

        private static ArrayList<String> getTagName(String policyResult) {
            ArrayList<String> resultList = new ArrayList<>();
            try {
                JSONArray jsonArray = new JSONArray(policyResult);
                for (int i = 0; i < jsonArray.length(); i++) {
                    JSONObject jsonObject = jsonArray.getJSONObject(i);
                    String tagId = jsonObject.optString("tagId");
                    resultList.add(tagId);
                }
            } catch (Throwable e) {
                Logger.e(TAG, "getTagName policyResult:" + policyResult, e);
                Logger.e(TAG, "getTagName:" + e.getMessage(), e);
            }
            return resultList;
        }

        private static ArrayList<String> getWifiName(String policyResult) {
            ArrayList<String> resultList = new ArrayList<>();
            try {
                JSONArray jsonArray = new JSONArray(policyResult);
                for (int i = 0; i < jsonArray.length(); i++) {
                    resultList.add(jsonArray.getString(i));
                }
            } catch (Throwable e) {
                Logger.e(TAG, "getWifiName policyResult:" + policyResult, e);
                Logger.e(TAG, "getWifiName:" + e.getMessage(), e);
            }

            return resultList;
        }
    }


}
