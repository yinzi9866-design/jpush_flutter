package cn.jpush.android.ui;

import android.app.Activity;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.WindowManager;
import android.webkit.WebSettings;
import android.webkit.WebView;

import java.io.File;

import cn.jpush.android.briage.JPushActionConstants;
import cn.jpush.android.helper.JPushReportHelper;
import cn.jpush.android.helper.Logger;
import cn.jpush.android.helper.ReportStateCode;
import cn.jpush.android.local.ActionHelper;
import cn.jpush.android.local.ProxyActivityAction;
import cn.jpush.android.message.PushEntity;
import cn.jpush.android.notification.NotificationHelper;
import cn.jpush.android.notification.RichHelper;
import cn.jpush.android.thirdpush.PluginPlatformsNotificationHelper;
import cn.jpush.android.util.AndroidUtil;
import cn.jpush.android.util.ReflectUtils;
import cn.jpush.android.webview.bridge.CustomChromeClient;
import cn.jpush.android.webview.bridge.HostJsScope;
import cn.jpush.android.webview.bridge.WebViewHelper;

/**
 * Created by wangmeng on 15/12/6.
 */
public class PopWinActivity extends Activity {

    private static final String TAG = "PopWinActivity";
    private ProxyActivityAction activityAction;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE);
        activityAction =  ActionHelper.getInstance().getPopWinActivity(this);
        if(activityAction!=null){
            activityAction.onCreate(this,savedInstanceState);
        }
    }

    @Override
    public void onBackPressed() {
        super.onBackPressed();
        if(activityAction!=null){
            activityAction.onBackPressed(this);
        }

    }

    @Override
    protected void onResume() {
        super.onResume();
        if(activityAction!=null){
            activityAction.onResume(this);
        }

    }

    @Override
    protected void onPause() {
        super.onPause();
        if(activityAction!=null){
            activityAction.onResume(this);
        }
    }


    @Override
    protected void onDestroy() {
        if(activityAction!=null){
            activityAction.onDestroy(this);
        }
        super.onDestroy();
    }
    public void startPushActivity(String url){
        if(activityAction!=null){
            Bundle bundle = new Bundle();
            bundle.putString(JPushActionConstants.ACTION.KEY.URL,url);
            activityAction.onEvent(this,JPushActionConstants.ACTION.ACTION_START_PUSH_ACTIVITY,bundle);
        }
    }

}





