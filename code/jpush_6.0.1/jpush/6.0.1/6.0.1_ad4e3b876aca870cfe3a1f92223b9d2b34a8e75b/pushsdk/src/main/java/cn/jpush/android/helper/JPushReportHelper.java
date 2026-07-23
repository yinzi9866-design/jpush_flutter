package cn.jpush.android.helper;

import android.content.Context;
import android.os.Bundle;
import android.text.TextUtils;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.Map;
import java.util.Map.Entry;

import cn.jiguang.api.JCoreManager;
import cn.jpush.android.briage.JPushActionConstants;
import cn.jpush.android.briage.JPushGobal;
import cn.jpush.android.message.PushEntity;

/**
 * Created by jpush on 2016/9/27.
 */

public class JPushReportHelper {
    private final static String TAG = "JPushReportHelper";

    public static void reportOperation(Context context, JSONObject jsonObject) {
        if (null == context) throw new IllegalArgumentException("NULL context");
        if (null != jsonObject && jsonObject.length() > 0) {
            Logger.d(TAG, "action:reportOperation - content:" + jsonObject.toString());

            JCoreManager.onEvent(context, JPushGobal.SDK_TYPE,14,null,null,jsonObject);
        }
    }

    public static void reportPushAnylysis(Context context, int code, String msg, JSONObject jsonExtra) {
        if (null == context) throw new IllegalArgumentException("NULL context");
        Logger.d(TAG, "reportPushAnylysis code:" + code + ", msg:" + msg + ", jsonExtra:" + jsonExtra);
        Bundle bundle = new Bundle();
        bundle.putInt("code", code);
        bundle.putString("msg", msg);
        JCoreManager.onEvent(context, "JPUSH", 87, null, bundle, jsonExtra);
    }

    public static void reportMsgResult(String msgId, long resultCode, Context context) {
        reportMsgActionResult(msgId, resultCode, null, context);
    }
    public static void reportMsgResult( Context context,String msgId, long resultCode,int businessType) {
        reportMsgActionResult(msgId, ReportStateCode.getJGReportCode(businessType,resultCode), null, context);
    }
    public static void reportMsgResult( Context context,String msgId, long resultCode,int businessType,byte romType) {
        reportMsgActionResult(msgId, ReportStateCode.getReportCode(romType,businessType,resultCode), null, context);
    }

    public static void reportMsgActionResult(String messageId, long resultCode, String jsonContent, Context context) {
        if (null == context) {
            Logger.d(TAG, "context did not init, return");
            return;
        }

        StringBuffer logMsg  = new StringBuffer();
        logMsg.append("action:reportActionResult - messageId: " + messageId + ", code: " + resultCode + "-" + ReportStateCode.getReportDesc(resultCode));
        if (!TextUtils.isEmpty(jsonContent)) logMsg.append("， report content: " + jsonContent);
        String jData = PushEntity.getJData(messageId);
        if (!TextUtils.isEmpty(jData)) logMsg.append("， report jData:"+jData);

        Logger.d(TAG, logMsg.toString());

        JSONObject jsonObject = new JSONObject();
        try {
            jsonObject.put(JPushActionConstants.REPORT.JSONKEY.MESSAGEID, messageId);
            jsonObject.put(JPushActionConstants.REPORT.JSONKEY.RESULT, resultCode);
            if (!TextUtils.isEmpty(jsonContent)) jsonObject.put(JPushActionConstants.REPORT.JSONKEY.DATA, jsonContent);
            if (!TextUtils.isEmpty(jData)) jsonObject.put(JPushActionConstants.REPORT.JSONKEY.JDATA, jData);//透传给后台字段
            jsonObject = JCoreHelper.fillBase(context,jsonObject,JPushActionConstants.REPORT.TYPE_MSG_STATUS);
            if(null == jsonObject){
                Logger.ww(TAG, "report msg json is null, code: " + resultCode);
                return;
            }
            jsonObject.put(JPushActionConstants.REPORT.JSONKEY.TYPE, JPushActionConstants.REPORT.TYPE_MSG_STATUS);
            reportOperation(context,jsonObject);
        } catch (Throwable e) {
        }
    }
    public static void reportThirdSDKMsgActionResult(String messageId, String tMessageId, byte sdkType, long resultCode, Context context) {
        reportThirdSDKMsgActionResult(messageId, tMessageId, sdkType, resultCode, context,null,null);
    }
    public static void reportThirdSDKMsgActionResult(String messageId, String tMessageId, byte sdkType, long resultCode, Context context,String msgData,String jsonContent) {

        if (null == context) {
            Logger.d(TAG, "context did not init, return");
            return;
        }
        StringBuffer logMsg  = new StringBuffer();
        logMsg.append("action:reportThirdSDKMsgActionResult - messageId: " + messageId + ", code: " + resultCode );
        if (!TextUtils.isEmpty(jsonContent)) logMsg.append("， report content: " + jsonContent);
        String jData = PushEntity.getJData(messageId);
        if (TextUtils.isEmpty(jData)&&!TextUtils.isEmpty(msgData)){
            try {
                JSONObject json = new JSONObject(msgData);
                jData = json.optString(PushEntity.KEY_J_DATA, "");
                Logger.d(TAG,"get jdata from third push msg:"+jData);
            }catch (Throwable e){
                Logger.d(TAG, "get jdata from third push msg error:"+e.getMessage());
            }
        }
        if (!TextUtils.isEmpty(jData)) logMsg.append("， report jData:"+jData);
        Logger.d(TAG, logMsg.toString());

        JSONObject jsonObject = new JSONObject();
        try {
            jsonObject.put(JPushActionConstants.REPORT.JSONKEY.MESSAGEID, messageId);
            jsonObject.put(JPushActionConstants.REPORT.JSONKEY.TMESSAGEID,tMessageId);
            if (!TextUtils.isEmpty(jsonContent)) jsonObject.put(JPushActionConstants.REPORT.JSONKEY.DATA, jsonContent);
            jsonObject.put(JPushActionConstants.REPORT.JSONKEY.RESULT, resultCode);
            jsonObject.put(JPushActionConstants.REPORT.JSONKEY.SDKTYPE,sdkType);
            if (!TextUtils.isEmpty(jData)) jsonObject.put(JPushActionConstants.REPORT.JSONKEY.JDATA, jData);//透传给后台字段

            jsonObject = JCoreHelper.fillBase(context,jsonObject,JPushActionConstants.REPORT.TYPE_THIRD_SDK_MSG);
            if(null == jsonObject){
                Logger.ww(TAG, "report third sdk msg json is null, code: " + resultCode);
                return;
            }
            jsonObject.put(JPushActionConstants.REPORT.JSONKEY.TYPE, JPushActionConstants.REPORT.TYPE_THIRD_SDK_MSG);
            reportOperation(context,jsonObject);
        } catch (Throwable e) {
        }
    }

    public static void reportNotificationOpened(Context context, String msgId, byte whichPushSDK, String data) {
        if (TextUtils.isEmpty(msgId)) {
            Logger.ee(TAG, "The msgId is not valid - " + msgId);
        } else {
            JPushReportHelper.reportThirdSDKMsgActionResult(msgId, "", whichPushSDK, ReportStateCode.RESULT_TYPE_CLICK, context, data,null);
        }
    }
    public static void reportNotificationDismiss(Context context, String msgId, byte whichPushSDK, String data) {
        if (TextUtils.isEmpty(msgId)) {
            Logger.ee(TAG, "The msgId is not valid - " + msgId);
        } else {
            JPushReportHelper.reportThirdSDKMsgActionResult(msgId, "", whichPushSDK, ReportStateCode.RESULT_TYPE_DISMISS, context, data,null);
        }
    }

    public static boolean reportApiStatistics(Context context, Map<String, Integer> map) {
        try {
            JSONObject mAll = new JSONObject();
            JCoreHelper.fillBase(context, mAll, JPushActionConstants.REPORT.TYPE_API_RECORD);
            JSONArray mArray=new JSONArray();
            for (Entry  mEntry : map.entrySet()) {
                Object value = mEntry.getValue();
                if (!(value instanceof Integer)){
                    continue;
                }
                if ((int)value == 0) {
                    continue;
                }
                JSONObject mObject = new JSONObject();
                mObject.put("method", mEntry.getKey());
                mObject.put("count", value);
                mArray.put(mObject);
            }
            mAll.put("record_list", mArray);
            reportOperation(context,mAll);
            return true;
        } catch (Throwable e) {
            return false;
        }
    }
    public static final String SMART="smartp";
    public static final String GEO="geo";
    public static final String LINK="link";
    public static void reportSmartPushEnable(Context context, boolean enable,String type) {
        try {
            Logger.d(TAG, "report smartp :" + enable);
            JSONObject jsonObject = new JSONObject();
            JSONObject data = new JSONObject();
            data.put("type",type);
            data.put("status",enable?1:2);
            jsonObject.put("data",data);
            JCoreHelper.fillBase(context, jsonObject,  JPushActionConstants.REPORT.TYPE_COLLECT_STATU);
            reportOperation(context,jsonObject);
        } catch (Throwable e) {
            Logger.w(TAG, "report smartp_statu failed, error:" + e.getMessage());
        }

    }
}
