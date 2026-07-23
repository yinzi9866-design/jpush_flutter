package cn.jpush.android.inapp.model;

import org.json.JSONObject;

import cn.jpush.android.helper.Logger;

/**
 * 应用内消息模板信息
 */
public class InAppTemplate {

    private static final String TAG = "InAppTemplate";

    private static final String JSON_TPL_ID = "tpl_id";
    private static final String JSON_TPL_FILE_NAME = "tpl_file_name";
    private static final String JSON_TPL_RECENT_USE_TIME = "tpl_recent_use_time";

    public String templateId;
    public String templateFileName; //模板缓存本地完整路径
    public long recentUseTime;//最近使用时间 ms

    public static InAppTemplate toInAppTemplate(String tplId, String tplFileName, long recentTime) {
        InAppTemplate template = new InAppTemplate();
        template.templateId = tplId;
        template.templateFileName = tplFileName;
        template.recentUseTime = recentTime;

        return template;
    }

    public static InAppTemplate toInAppTemplate(JSONObject json) {
        if (null != json) {
            InAppTemplate template = new InAppTemplate();
            template.templateId = json.optString(JSON_TPL_ID);
            template.templateFileName = json.optString(JSON_TPL_FILE_NAME);
            template.recentUseTime = json.optLong(JSON_TPL_RECENT_USE_TIME);
            return template;
        }

        return null;
    }

    public JSONObject toJSON() {
        try {
            JSONObject json = new JSONObject();
            json.put(JSON_TPL_ID, templateId);
            json.put(JSON_TPL_FILE_NAME, templateFileName);
            json.put(JSON_TPL_RECENT_USE_TIME, recentUseTime);
            return json;
        } catch (Throwable e) {
            Logger.w(TAG, "notify inapp toJSON failed. " + e.getMessage());
        }
        return null;
    }
}
