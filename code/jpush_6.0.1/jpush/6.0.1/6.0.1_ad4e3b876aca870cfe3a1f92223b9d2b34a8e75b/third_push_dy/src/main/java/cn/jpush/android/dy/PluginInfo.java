package cn.jpush.android.dy;

import android.text.TextUtils;

import org.json.JSONException;
import org.json.JSONObject;

import cn.jpush.android.helper.Logger;


/**
 * Created by Ivanwu on 2017/9/8.
 */

public class PluginInfo {
    private static final String TAG = "pif";

    public static final String KEY_PLUGIN_ID = StringUtil.decodeBase64("cGx1Z2luSWQ=");// "pluginId";
    public static final String KEY_PLUGIN_NAME = StringUtil.decodeBase64("cGx1Z2luTmFtZQ==");// "pluginName";
    public static final String KEY_VERSION = StringUtil.decodeBase64("dmVyc2lvbg==");// "version";
    public static final String KEY_VERSION_NAME = StringUtil.decodeBase64("dmVyc2lvbk5hbWU=");// "versionName";

    public static final String KEY_MD5 = StringUtil.decodeBase64("bWQ1");// "md5";
    public static final String KEY_DOWNLOAD_URL = StringUtil.decodeBase64("ZG93bmxvYWRVcmw=");// "downloadUrl";
    public static final String KEY_FILE_NAME = StringUtil.decodeBase64("ZmlsZU5hbWU=");// "fileName";
    public static final String KEY_FILE_SIZE = StringUtil.decodeBase64("ZmlsZVNpemU=");// "fileSize";
    public static final String KEY_DESC = StringUtil.decodeBase64("ZGVzYw==");// "desc";
    public static final String KEY_STATUS = StringUtil.decodeBase64("c3RhdHVz");// "status";


    public static final int STATUS_OK = 0;
    public static final int STATUS_NOT_EXIST = 1;
    public static final int STATUS_NEWEST = 2;
    public static final int STATUS_ROLL = 3;

    public int pluginId = 0;
    public String pluginName = "";
    public int vcode;
    public String vname = "";
    public int status;
    public String downloadUrl = "";
    public String md5 = "";
    public String desc = "";
    public String fileName = "";
    public int fileSize;
    public String pkgname = "";
    public String originData = "";

    public PluginInfo(String data) {
        this.originData = data;
    }


    public static PluginInfo parsePluginInfo(String info) {
        if (TextUtils.isEmpty(info)) {
            Logger.w(TAG, "p i is empty.");
            return null;
        }

        try {
            JSONObject jsonObject = new JSONObject(info);
            return parsePluginInfo(jsonObject);
        } catch (JSONException e) {
            e.printStackTrace();
        }
        return null;

    }

    public static PluginInfo parsePluginInfo(JSONObject jsonObject) {
        if (jsonObject == null) {
            Logger.e(TAG, "p j i is empty.");
            return null;
        }

        PluginInfo pluginInfo = new PluginInfo(jsonObject.toString());
        pluginInfo.pluginId = jsonObject.optInt(KEY_PLUGIN_ID);
        pluginInfo.pluginName = jsonObject.optString(KEY_PLUGIN_NAME);
        pluginInfo.fileName = jsonObject.optString(KEY_FILE_NAME);

        pluginInfo.md5 = jsonObject.optString(KEY_MD5);
        pluginInfo.vcode = jsonObject.optInt(KEY_VERSION, 0);
        pluginInfo.vname = jsonObject.optString(KEY_VERSION_NAME, "");

        pluginInfo.status = jsonObject.optInt(KEY_STATUS);
        pluginInfo.downloadUrl = jsonObject.optString(KEY_DOWNLOAD_URL);
        pluginInfo.desc = jsonObject.optString(KEY_DESC);
        pluginInfo.fileSize = jsonObject.optInt(KEY_FILE_SIZE);

        return pluginInfo;

    }

    @Override
    public String toString() {
        return "P{" +
                "pid=" + pluginId +
                ", pName='" + pluginName + '\'' +
                ", vcode=" + vcode +
                ", vname='" + vname + '\'' +
                ", status=" + status +
                ", dU='" + downloadUrl + '\'' +
                ", m='" + md5 + '\'' +
                ", desc='" + desc + '\'' +
                ", fileName='" + fileName + '\'' +
                ", fileSize=" + fileSize +
                ", pkgname='" + pkgname + '\'' +
                '}';
    }
}
