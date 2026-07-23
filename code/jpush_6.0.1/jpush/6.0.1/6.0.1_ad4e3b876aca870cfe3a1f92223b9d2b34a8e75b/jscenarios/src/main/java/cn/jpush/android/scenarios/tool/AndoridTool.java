package cn.jpush.android.scenarios.tool;

import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.text.TextUtils;

import cn.jpush.android.helper.Logger;

public class AndoridTool {
    private static final String TAG = "AndoridTool";
    private static String APP_ID = null;
    public static final String KEY_APP_ID = "com.huawei.hms.client.appid";

    public static String getAppID(Context context) {
        //调用方在agc注册的应用
//        <meta-data
//        android:name="com.huawei.hms.client.appid"
//        android:value="appid=108041217" />
        if (TextUtils.isEmpty(APP_ID)) {
            try {
                if (context != null) {
                    ApplicationInfo ai = context.getPackageManager()
                            .getApplicationInfo(context.getPackageName(), PackageManager.GET_META_DATA);
                    if (ai != null && ai.metaData != null) {
                        APP_ID = getBundleString(ai.metaData, KEY_APP_ID);
                        if (!TextUtils.isEmpty(APP_ID)) {
                            APP_ID = APP_ID.replace("appid=", "");
                        }
                    }
                    Logger.dd(TAG, "manifest:APP_ID - " + APP_ID);
                }
            } catch (Throwable e) {
            }
        }
        return APP_ID;
    }

    public static String getBundleString(Bundle bundle, String key) {
        if (bundle == null) {
            return null;
        }
        Object obj = bundle.get(key);
        if (obj == null) {
            return null;
        } else {
            return obj.toString();
        }
    }

}
