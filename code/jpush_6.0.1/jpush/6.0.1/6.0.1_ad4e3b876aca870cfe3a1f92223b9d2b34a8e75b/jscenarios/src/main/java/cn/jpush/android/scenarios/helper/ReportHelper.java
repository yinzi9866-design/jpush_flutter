package cn.jpush.android.scenarios.helper;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Set;

import cn.jpush.android.helper.Logger;
import cn.jpush.android.scenarios.service.SmartFenceService;
import cn.jpush.android.scenarios.tool.JCoreTool;

public class ReportHelper {

    private static final String TAG = "ReportHelper";


//        {
//        "type":"scenarios_state",//情景感知本地状态
//            "hw_state":0,//0:没有设置，其他值为设置值
//            "hw_code":0,//0:设置成功；其他为错误码
//            "init":0,//0:调用过初始化，1：没有调用过初始化
//            "uid":0,//uid
//    }
    public static void reportScenariosState(Context context, int hw_state,int hw_code) {
        try {
            JSONObject jsonObject = new JSONObject();
            jsonObject.put("hw_state", hw_state);
            jsonObject.put("hw_code", hw_code);
            jsonObject.put("init", JCoreTool.isInIt(context) ? 0 : 1);
            jsonObject.put("uid", JCoreTool.getUidWithAssistInit(context));
            JCoreTool.report(context, "scenarios_state", jsonObject);
        } catch (Throwable e) {
            Logger.e(TAG, "reportScenariosState:" + e.getMessage(), e);
        }
    }

    public static void reportTags(Context context, int tcode, Set<String> tags) {
        try {
            JSONArray jsonArrayTags = new JSONArray();
            for (String tag: tags) {
                jsonArrayTags.put(tag);
            }
            JSONObject jsonObject = new JSONObject();
            jsonObject.put("tcode", tcode);
            jsonObject.put("tags", jsonArrayTags);
            JCoreTool.report(context, "scenarios_tags", jsonObject);
        } catch (Throwable e) {
            Logger.e(TAG, "reportTags:" + e.getMessage(), e);
        }
    }

    public static void reportMsg(Context context, int policyType, String fenceId, String geoId, String groupId,String groupName, ArrayList<String> resultList, boolean justPresent, int fenceType, String url, String title, String content) {
        try {
            JSONArray jsonArrayList = new JSONArray();
            for (String string: resultList) {
                jsonArrayList.put(string);
            }
            JSONObject jsonObject = new JSONObject();
            jsonObject.put("groupId", groupId);
            jsonObject.put("groupName", groupName);
            jsonObject.put("fenceId", fenceId);
            jsonObject.put("geoId", geoId);
            jsonObject.put("policyType", policyType);
            if (SmartFenceService.SCENARIOS_TYPE.WIFI == policyType) {
                jsonObject.put("wifi_name", jsonArrayList);
            } else if (SmartFenceService.SCENARIOS_TYPE.TAG == policyType) {
                jsonObject.put("tags", jsonArrayList);
            }
            jsonObject.put("justPresent", justPresent);
            jsonObject.put("fenceType", fenceType);

            JSONObject carry = new JSONObject();
            carry.put("title",title);
            carry.put("content",content);
            carry.put("url",url);
            jsonObject.put("carry", carry);
            JCoreTool.report(context, "scenarios_msg", jsonObject);
        } catch (Throwable e) {
            Logger.e(TAG, "reportTags:" + e.getMessage(), e);
        }
    }
}
