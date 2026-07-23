package cn.jpush.android.scenarios.tool;

import android.content.Context;
import android.os.Bundle;

import org.json.JSONObject;

import cn.jiguang.api.JCoreManager;
import cn.jiguang.internal.JConstants;
import cn.jpush.android.briage.JPushGobal;
import cn.jpush.android.helper.Logger;
import cn.jpush.android.scenarios.config.ScenariosConfig;

public class JCoreTool {

    private static final String TAG = "JCoreTool";

    private static Boolean isInIt = null;

    public static void setInIt(Context context) {
        isInIt = true;
        ScenariosConfig.setInIt(context, true);
        ReportHttp.reportOld(context);
    }

    public static boolean isInIt(Context context) {
        if (null == isInIt) {
            isInIt = ScenariosConfig.getInIt(context, false);
        }
        return isInIt;
    }


    public static void sendToJCore(Context context, String action, Bundle bundle) {
        if (JConstants.SDK_VERSION_INT < 530) {
            Logger.dd(TAG, "JConstants.SDK_VERSION_INT < 530, action: " + action + ", bundle: " + (bundle == null ? "null" : bundle.toString()));
            return;
        }
        String sdkType = JPushGobal.SDK_TYPE;
        int cmd = 134;
        JCoreManager.onEvent(context, sdkType, cmd, action, bundle, null);
    }

    /**
     * 返回appkey，如果没有初始化成功有可能为空
     */
    public static String getAppKey(Context context) {
        Object o = JCoreManager.onEvent(context, null, 7, null, null);
        if (o instanceof String) {
            return (String) o;
        }
        return "";
    }

    public static long getUid(Context context) {
        try {
            if (!isInIt(context)) {
                return 0;
            }
            return getUidWithAssistInit(context);
        } catch (Throwable e) {
        }
        return 0;
    }

    /**
     * 是否启用辅助初始化功能
     */
    public static boolean assistInit = true;

    public static long getUidWithAssistInit(Context context) {
        try {
            if (!assistInit) {
                if (!isInIt(context)) {
                    return 0;
                }
            }
            Object o = JCoreManager.onEvent(context, null, 20, null, null);
            if (o instanceof Long) {
                return (long) o;
            }
        } catch (Throwable e) {
        }
        return 0;
    }

    public static String getPwd(Context context) {
        try {
            if (!isInIt(context)) {
                return "";
            }
            Object o = JCoreManager.onEvent(context, null, 34, null, null);
            if (o instanceof Long) {
                return (String) o;
            }
        } catch (Throwable e) {
        }
        return "";
    }

    public static void report(Context context, String type, JSONObject jsonObject) {
        try {
            jsonObject.put("suid",SecureTool.getSUID(context));
            ReportHttp.report(context, type, jsonObject);//saveReport(context, type, jsonObject);
            if (getUid(context) <= 0) {
                return;
            }
            jsonObject = fillBase(context, jsonObject, type);
            Logger.d(TAG, "report:" + jsonObject);
            reportOperation(context, jsonObject);
        } catch (Throwable e) {
        }
    }


    private static JSONObject fillBase(Context context, JSONObject content, String type) {
        Object obj = JCoreManager.onEvent(context, JPushGobal.SDK_TYPE, 26, "", null, content, type);
        if (obj instanceof JSONObject) {
            return (JSONObject) obj;
        }
        return null;
    }

    public static void reportOperation(Context context, JSONObject jsonObject) {
        if (null == context) throw new IllegalArgumentException("NULL context");
        if (null != jsonObject && jsonObject.length() > 0) {
            Logger.d(TAG, "action:reportOperation - content:" + jsonObject.toString());
            JCoreManager.onEvent(context, JPushGobal.SDK_TYPE, 14, null, null, jsonObject);
        }
    }
}
