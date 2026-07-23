package cn.jpush.android.scenarios.tool;

import android.content.Context;
import android.text.TextUtils;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import cn.jpush.android.helper.Logger;
import cn.jpush.android.local.JPushConstants;
import cn.jpush.android.scenarios.config.ScenariosReportConfig;
import cn.jpush.android.scenarios.service.BuildConfig;

public class ReportHttp {

    private static final String TAG = "ReportHttp";


    public static void report(Context context, String type, JSONObject jsonObject) {
        try {
            if (JCoreTool.getUid(context) <= 0) {
                saveReport(context, type, jsonObject);
            }
            reportOld(context);
        } catch (Throwable e) {
        }
    }


    private static void saveReport(Context context, String type, JSONObject content) {
        try {
            content.put("itime", System.currentTimeMillis());
            content.put("type", type);
        } catch (JSONException e) {
            e.printStackTrace();
        }
        Logger.d(TAG, "save report:" + content);
        ScenariosReportConfig.addJSONArray(context, content);
    }

    public static void reportOld(final Context context) {
        HandlerHttpTool.post(new Runnable() {
            @Override
            public void run() {
                if (JCoreTool.getUid(context) <= 0) {
                    reportHttp(context);
                } else {
                    reportJCore(context);
                }
            }
        });
    }

    private static void reportHttp(final Context context) {
        JSONObject jsonObject = ScenariosReportConfig.getJSONObject(context);
        while (null != jsonObject) {
            Logger.d(TAG, "report t:" + jsonObject);
            boolean reportHttp = reportHttp(context, jsonObject);
            Logger.d(TAG, "report t:" + reportHttp);
            if (reportHttp) {
                boolean remove = ScenariosReportConfig.remove(context, jsonObject);
                Logger.d(TAG, "remove t:" + remove);
                jsonObject = ScenariosReportConfig.getJSONObject(context);
            } else {
                HandlerHttpTool.remove(HandlerHttpTool.SEND_LOOP);
                HandlerHttpTool.send(HandlerHttpTool.SEND_LOOP, 1000 * 60, new Runnable() {
                    @Override
                    public void run() {
                        reportOld(context);
                    }
                });
                return;
            }
        }
    }

    private static void reportJCore(Context context) {
        JSONObject jsonObject = ScenariosReportConfig.getJSONObject(context);
        while (null != jsonObject) {
            Logger.d(TAG, "report j:" + jsonObject);
            JCoreTool.reportOperation(context, jsonObject);
            boolean remove = ScenariosReportConfig.remove(context, jsonObject);
            Logger.d(TAG, "remove j:" + remove);
            jsonObject = ScenariosReportConfig.getJSONObject(context);
        }
    }


//    {
//        "content": [
//        {
//            "msg_id": "45035996429384094",
//                "result": 1018,
//                "_j_data_": "{\"data_msgtype\":1,\"push_type\":1, \"is_vip\":0}",
//                "itime": 1724815951,
//                "type": "msg_status",
//                "account_id": ""
//        }
//    ],
//            "platform": "a", //ok
//            "uid": 8026427778,
//            "app_key": "c49e6439147c7829166c38c4", //ok
//            "core_sdk_ver": "4.7.3",
//            "sdk_ver": "5.4.0",//push 版本
//            "sdk_ver_local": "5.4.0",
//            "channel": "developer-default",
//            "app_version": "4.7.3",//app 版本?
//            "network_type": "unknown"
//    }

    private static String url = "https://ce3e75d5.jpush.cn/cz/event/simple-report";
    public static void setTestUrl(String testUrl){
        if (BuildConfig.INTERNAL_USE) {
            url = testUrl;
        }
    }

    private static boolean reportHttp(Context context, JSONObject data) {

        JSONObject jsonObject = getReportJSONObject(context, data);
        HttpTool.Response response = HttpTool.postXiMaLaYaReport(url, jsonObject.toString(), context, true, 3, 0);
        if (response.getCode() == 0) {
            String body = response.getBody();
            if (!TextUtils.isEmpty(body)) {
                try {
                    JSONObject rJsonO = new JSONObject(body);
                    if (rJsonO.has("code")) {
                        if (rJsonO.getInt("code") == 0) {
                            return true;
                        }
                    }
                } catch (Throwable e) {
                    Logger.e(TAG, "body err:" + response.getCode(), e);
                }
            }
            Logger.w(TAG, "response code:" + response.getCode());
            Logger.w(TAG, "response body:" + response.getBody());
            return false;
        } else {
            Logger.e(TAG, "response code:" + response.getCode());
            Logger.e(TAG, "response body:" + response.getBody());
            return false;
        }
    }

    private static JSONObject getReportJSONObject(Context context, JSONObject data) {

        try {
            JSONObject jsonObject = new JSONObject(data.toString());
            jsonObject.put("platform", "a");
            jsonObject.put("app_key", JCoreTool.getAppKey(context));
            jsonObject.put("sdk_ver", JPushConstants.SDK_VERSION_NAME);
            return jsonObject;
        } catch (Throwable e) {
        }
        return new JSONObject();
    }
}
