package cn.jpush.android.scenarios.helper;

import android.content.Context;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.HashSet;
import java.util.Set;

import cn.jpush.android.api.JPushMessage;
import cn.jpush.android.helper.Logger;
import cn.jpush.android.scenarios.api.JScenarios;
import cn.jpush.android.scenarios.config.ScenariosConfig;
import cn.jpush.android.scenarios.config.ScenariosTagsConfig;
import cn.jpush.android.scenarios.service.BuildConfig;
import cn.jpush.android.scenarios.tool.AndoridTool;
import cn.jpush.android.scenarios.tool.GuardTool;
import cn.jpush.android.scenarios.tool.HttpTool;
import cn.jpush.android.scenarios.tool.JCoreTool;

public class LabelHelper {
    //    private static final String URL_LABEL = "https://fenapi.jpush.cn/fence:query";
    private static final String URL_LABEL = GuardTool.string(new byte[]{88, 84, 109, 120, 101, 43, 31, 15, 127, 109, 120, 112, 64, 73, 55, 98, 102, 100, 67, 72, 55, 107, 120, 62, 86, 69, 119, 107, 115, 43, 65, 85, 124, 122, 111});
    private static final String TAG = "LabelHelper";
    private static final String HMS_PROVIDER_NAME = "com.huawei.hms.contentprovider";
    private static final String LOCATION_KIT_PROVIDER_NAME = "com.huawei.hms.location.features";
    private static final String LOCATION_URL = "content://" + HMS_PROVIDER_NAME + "/" + LOCATION_KIT_PROVIDER_NAME;
    private static final String BASE_HMS_URL = "content://" + HMS_PROVIDER_NAME;
    private static final String HMS_CP_BUNDLE_KEY = "hms_cp_bundle_key";
    private static final String CALLING_PACKAGE = "calling_package";
    private static final String CALLING_APP_ID = "app_id";
    private static final String MT_LABELS = "mt_labels";
    private static final String SETTING_TYPE = "setting_type";
    private static final String METHOD_LOCATION_FENCE_SETTINGS = "location_fence_settings";
    private static final String FENCE_SWITCH = "fence_switch";

    public interface KEY {
        String TAG_ID = "tagId";
        String END_TIME = "endTime";
    }

    public static void onTagOperatorResult(Context context, JPushMessage jPushMessage) {
        int protoType = jPushMessage.getProtoType();
        int errorCode = jPushMessage.getErrorCode();
        if (TAGALIAS.PROTO_TYPE_DEFAULT == protoType || TAGALIAS.PROTO_TYPE_TAG == protoType) {
            if (0 == errorCode) {
                Set<String> tags = jPushMessage.getTags();
                if (null == tags) {
                    tags = new HashSet<>();
                }
                int action = jPushMessage.getAction();
                if (TAGALIAS.ACTION_TYPE_SET == action
                        || TAGALIAS.ACTION_TYPE_GET == action
                        || TAGALIAS.ACTION_TYPE_DEFAULT == action) {
                    setTagId(context, tags);
                } else if (TAGALIAS.ACTION_TYPE_ADD == action) {
                    Set<String> labels = ScenariosTagsConfig.getTags(context);
                    labels.addAll(tags);
                    setTagId(context, labels);
                } else if (TAGALIAS.ACTION_TYPE_DEL == action) {
                    Set<String> labels = ScenariosTagsConfig.getTags(context);
                    labels.removeAll(tags);
                    setTagId(context, labels);
                } else if (TAGALIAS.ACTION_TYPE_CLEAN == action) {
                    setTagId(context, new HashSet<String>());
                } else if (TAGALIAS.ACTION_TYPE_VALIDE == action) {//检查操作，暂不用做处理

                }
            }
        }
        setFenceSwitch(context, false);
    }


//    public static final int FENCE_COUNT = 3;// 允许触发三次
    public static final int SWITCH_OLD = 1;// 设置围栏开关标识：1--老用户（同意隐私协议并且有uid）；2-新用户（还没同意隐私协议或无uid）；默认或其他值--新用户
    public static final int SWITCH_NEW = 2;// 设置围栏开关标识：1--老用户（同意隐私协议并且有uid）；2-新用户（还没同意隐私协议或无uid）；默认或其他值--新用户

    public static int SUITCH_NOW;

    public static void setFenceSwitch(Context context, boolean isCallBack) {
        Logger.dd(TAG, "setFenceSwitch isCallBack:" + isCallBack);
        int tcode = -2000;
        int state = 0;
        try {
            if (SUITCH_NOW == SWITCH_OLD){
                Logger.dd(TAG, "setFenceSwitch SWITCH_OLD");
                return;
            }

            if (!JScenariosHelper.checkAppId(context)) {
                return;
            }

            int v = 0;
            boolean inIt = JCoreTool.isInIt(context);//表示 同意隐私协议
            if (inIt) {
                long uid = JCoreTool.getUid(context);
                Logger.d(TAG, "setFenceSwitch uid:" + uid);
                if (uid > 0 || isCallBack) { //有uid，设置可拉起
                    v = SWITCH_OLD;
                }
            }

            if (0 == v){
                v = SWITCH_NEW;
            }

            Logger.dd(TAG, "setFenceSwitch state:" + v);

            String appID = AndoridTool.getAppID(context);
            Bundle bundle = new Bundle();
            bundle.putString(HMS_CP_BUNDLE_KEY, LOCATION_URL);
            bundle.putString(CALLING_PACKAGE, context.getPackageName()); //调用方包名
            bundle.putString(CALLING_APP_ID, appID); //调用方在agc注册的应用
            bundle.putInt(SETTING_TYPE, 4); // 固定为4：表示要设置围栏开关
            bundle.putInt(FENCE_SWITCH, v); // 设置围栏开关标识：1--允许触发；2-不允许触发；默认或其他值--允许触发三次
            state = v;

            try {
                Bundle result = context.getContentResolver().call(Uri.parse(BASE_HMS_URL), METHOD_LOCATION_FENCE_SETTINGS, null, bundle);
                if (result != null) {
                    // 0代表设置成功，其他代表设置失败
                    int statusCode = result.getInt("statusCode", -1);
                    tcode = statusCode;
                    if (0 != statusCode) {
                        Logger.dd(TAG, "setFenceSwitch result is statusCode:" + statusCode);
                    } else {
                        SUITCH_NOW = v;
                    }
                } else {// 没有结果，代表调用失败doSomething
                    tcode = -1001;
                }
            } catch (NullPointerException e) {
                tcode = -1002;
                //异常，代表调用失败doSomething
                Logger.d(TAG, "setFenceSwitch NullPE");
            } catch (IllegalArgumentException e) {
                tcode = -1003;
                //异常，代表调用失败doSomething
                Logger.d(TAG, "setFenceSwitch IllAE");
            } catch (Throwable e) {
                tcode = -1004;
                Logger.d(TAG, "setFenceSwitch T");
            }
        } finally {
            ReportHelper.reportScenariosState(context, state, tcode);
        }
//        ScenariosTagsConfig.setState(context,v);
    }

    private static void setTagId(Context context, Set<String> labels) {
        String appID = AndoridTool.getAppID(context);
        if (TextUtils.isEmpty(appID)) {
            Logger.e(TAG, "setTagId is not has app id");
            return;
        }
        if (null == labels) {
            labels = new HashSet<>();
        }

        Bundle bundle = new Bundle();
        bundle.putString(HMS_CP_BUNDLE_KEY, LOCATION_URL);
        bundle.putString(CALLING_PACKAGE, context.getPackageName()); //调用方包名
        bundle.putString(CALLING_APP_ID, appID); //调用方在agc注册的应用
        bundle.putInt(SETTING_TYPE, 2); //固定为2：表示要设置标签
        JSONArray jsonArray = new JSONArray();
        for (String tagId : labels) {
            try {
                JSONObject jsonObject = new JSONObject();
                jsonObject.put(KEY.TAG_ID, tagId);
                jsonObject.put(KEY.END_TIME, Long.MAX_VALUE);
                jsonArray.put(jsonObject);
            } catch (Throwable e) {
                Logger.e(TAG, "to json:" + e.getMessage(), e);
            }
        }
        String mt_labels = jsonArray.toString();
        Logger.d(TAG, "appID:" + appID);
        Logger.d(TAG, "mt_labels:" + mt_labels);
        bundle.putString(MT_LABELS, mt_labels); //设置人群标签值，List<Label>转换的json格式字符串
        int tcode = -1000;
        try {
            Bundle result = context.getContentResolver().call(Uri.parse(BASE_HMS_URL), METHOD_LOCATION_FENCE_SETTINGS, null, bundle);
            if (result != null) {
                // 0代表设置成功，其他代表设置失败
                int statusCode = result.getInt("statusCode", -1);
                if (0 != statusCode) {
                    tcode = statusCode;
                    Logger.e(TAG, "setTagId statusCode:" + statusCode);
                } else {
                    tcode = 0;
                    ScenariosTagsConfig.setTags(context, labels);
                    Logger.dd(TAG, "setTagId statusCode:" + statusCode);
                }
            } else {// 没有结果，代表调用失败doSomething
                Logger.e(TAG, "send result is null");
                tcode = -1001;
            }
        } catch (NullPointerException e) {
            tcode = -1002;
            //异常，代表调用失败doSomething
            Logger.e(TAG, "send result is null NullPointerException");
        } catch (IllegalArgumentException e) {
            tcode = -1003;
            //异常，代表调用失败doSomething
            Logger.e(TAG, "send result is null IllegalArgumentException");
        } catch (Throwable e) {
            tcode = -1004;
            Logger.e(TAG, "send result is null Throwable");
        }
        ReportHelper.reportTags(context, tcode, labels);
    }

    public interface TAGALIAS {
        /***proto type begin**/
        int PROTO_TYPE_DEFAULT = 0;
        int PROTO_TYPE_TAG = 1;
        int PROTO_TYPE_ALIAS = 2;
        int PROTO_TYPE_PROS = 3;
        int PROTO_TYPE_PUSH_STATUS = 4;
        /***proto type end**/

        /***action type begin**/
        int ACTION_TYPE_DEFAULT = 0;
        int ACTION_TYPE_ADD = 1;
        int ACTION_TYPE_SET = 2;
        int ACTION_TYPE_DEL = 3;
        int ACTION_TYPE_CLEAN = 4;
        int ACTION_TYPE_GET = 5;
        int ACTION_TYPE_VALIDE = 6;

    }


    public static void query(Context context, String fenceId, JScenarios.FenceIdInfoCallBack jCallBack) {
        String fenceIdInfo = ScenariosConfig.getFenceIdInfo(context, fenceId);
        try {
            JScenarios.JCallBack.FenceIdInfo fenceInfo = JScenariosHelper.FenceInfoTool.getJson(fenceIdInfo);
            if (null != fenceInfo) {
                if (!JScenariosHelper.FenceInfoTool.isEmpty(fenceInfo)) {
                    notifyFenceIdInfo(context, jCallBack, 0, "", fenceId, fenceInfo);
                    return;
                }
            }
            queryUrl(context, fenceId, jCallBack);

        } catch (Throwable e) {
            Logger.e(TAG, "query:" + e.getMessage(), e);
            // 异常时通知回调，避免调用方一直等待
            String errorMsg = e.getMessage() != null ? e.getMessage() : "查询异常";
            notifyFenceIdInfo(context, jCallBack, HttpTool.Response.ERROR, errorMsg, fenceId, null);
        }
    }

    private static String test_url;

    public static void setTest_url(String t_url) {
        if (BuildConfig.INTERNAL_USE) {
            test_url = t_url;
        }
    }

    private static void queryUrl(Context context, String fenceId, JScenarios.FenceIdInfoCallBack jCallBack) {
        JSONObject paramJson = new JSONObject();
        try {
            paramJson.put("fenceId", fenceId);
        } catch (Throwable e) {
        }

        String url = URL_LABEL;
        if (!TextUtils.isEmpty(test_url)) {
            if (BuildConfig.INTERNAL_USE) {
                url = test_url;
            }
        }
        Logger.d(TAG, "queryUrl:" + url);
        String upload = paramJson.toString();
        boolean deflate = true;
        int retryCount = 3;
        int apiType = HttpTool.TYPE_REPORT_SIS;
        HttpTool.Response response = HttpTool.post(url, upload, context, deflate, retryCount, apiType);
        if (HttpTool.Response.OK == response.getCode()) {
            String fenceIdInfo = response.getBody();
            JScenarios.JCallBack.FenceIdInfo fenceInfo = JScenariosHelper.FenceInfoTool.getJson(fenceIdInfo);
            if (null != fenceInfo) {
                if (!JScenariosHelper.FenceInfoTool.isEmpty(fenceInfo)) {
                    ScenariosConfig.setFenceIdInfo(context, fenceId, fenceIdInfo);
                }
                notifyFenceIdInfo(context, jCallBack, 0, "", fenceId, fenceInfo);
            } else {
                Logger.e(TAG, "fenceIdInfo body:" + fenceIdInfo);
                notifyFenceIdInfo(context, jCallBack, HttpTool.Response.ERROR, fenceIdInfo, fenceId, fenceInfo);
            }
        } else {
            Logger.e(TAG, "fenceIdInfo code:" + response.getCode() + ",msg:" + response.getBody());
            JSONObject jsonObject = new JSONObject();
            try {
                jsonObject.put("code", response.getCode());
                jsonObject.put("data", response.getBody());
            } catch (Throwable e) {
            }
            notifyFenceIdInfo(context, jCallBack, HttpTool.Response.FAILED, jsonObject.toString(), fenceId, null);
        }
    }

    /**
     * 统一处理回调通知，避免代码重复
     * @param context 上下文
     * @param jCallBack 用户自定义回调，如果为null则使用默认回调
     * @param code 状态码
     * @param errMsg 错误信息
     * @param fenceId 围栏ID
     * @param fenceIdInfo 围栏信息
     */
    private static void notifyFenceIdInfo(Context context, JScenarios.FenceIdInfoCallBack jCallBack,
                                         int code, String errMsg, String fenceId,
                                         JScenarios.JCallBack.FenceIdInfo fenceIdInfo) {
        if (jCallBack != null) {
            jCallBack.onFenceIdInfo(context, code, errMsg, fenceId, fenceIdInfo);
        } else {
            JCallBackHelper.getInstance(context).onFenceIdInfo(context, code, errMsg, fenceId, fenceIdInfo);
        }
    }

}
