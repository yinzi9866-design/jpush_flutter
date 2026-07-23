package cn.jpush.android.ui;

import android.app.Activity;
import android.content.Intent;
import android.content.res.Configuration;
import android.os.Build;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.KeyEvent;
import android.view.Menu;
import android.webkit.WebSettings;
import android.webkit.WebView;

import java.io.File;

import cn.jpush.android.analytics.JAnalytics;
import cn.jpush.android.briage.JPushActionConstants;
import cn.jpush.android.helper.JPushReportHelper;
import cn.jpush.android.helper.Logger;
import cn.jpush.android.helper.ReportStateCode;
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

public class PopWinActivityImpl extends ProxyActivityAction {
    private static final String TAG = "PopWinActivityImpl";
    private String msgId;
    private WebView mWebView;
    public static WebViewHelper webViewHelper = null;
    private PushEntity entity = null;
    @Override
    public boolean onCreateOptionsMenu(Activity activity, Menu menu) {
        return false;
    }

    @Override
    public void onConfigurationChanged(Activity activity, Configuration configuration) {

    }

    @Override
    public boolean onKeyDown(Activity activity, int code, KeyEvent keyEvent) {
        return false;
    }

    @Override
    public void onCreate(Activity activity, Bundle savedInstanceState) {
        AndroidUtil.fixWebViewProcess(activity);
        handleOpenClick(activity);
    }

    @Override
    public void onStart(Activity activity, Intent intent) {

    }

    @Override
    public void onNewIntent(Activity activity, Intent intent) {

    }

    @Override
    public void onRestart(Activity activity) {

    }

    @Override
    public void onResume(Activity activity) {
        if (null != mWebView) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.HONEYCOMB) {
                mWebView.onResume();
            }
            HostJsScope.setWebViewHelper(webViewHelper);
        }
    }

    @Override
    public void onPause(Activity activity) {
        if (null != mWebView) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.HONEYCOMB) {
                mWebView.onPause();
            }
        }
    }

    @Override
    public void onStop(Activity activity) {

    }

    @Override
    public void onDestroy(Activity activity) {
        if (null != mWebView) {
            mWebView.removeAllViews();
            mWebView.destroy();
            mWebView = null;
        }

    }

    @Override
    public void onBackPressed(Activity activity) {
        if(entity == null||entity.platform==JPushActionConstants.ThirdPush.PLATFORM_UNKNOW){
            JPushReportHelper.reportMsgResult(msgId, ReportStateCode.RESULT_TYPE_BTN_CANCEL, activity);
        }else {
            JPushReportHelper.reportThirdSDKMsgActionResult(msgId,"",entity.platform,ReportStateCode.RESULT_TYPE_BTN_CANCEL,activity);
        }
    }

    @Override
    public void onEvent(Activity activity, String action, Bundle bundle) {
        if(!TextUtils.isEmpty(action)&&action.equals(JPushActionConstants.ACTION.ACTION_START_PUSH_ACTIVITY)){
            if(entity!=null&&mWebView!=null){
                String url = bundle.getString(JPushActionConstants.ACTION.KEY.URL);
                if(!TextUtils.isEmpty(url)){
                    //跳转到PushActivity并改变url
                    entity.showUrl = url;
                    Intent intent = new Intent(activity,PushActivity.class);
                    intent.putExtra(JPushActionConstants.Notification.KEY.MSG_DATA,entity.toJSONString());
                    //传递给PushActivity，表明来自PopWin的跳转
                    intent.putExtra(PushActivity.FROM_OTHER_WAY, true);
                    intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
                    activity.startActivity(intent);
                }
                activity.finish();
            }
        }

    }

    private void handleOpenClick(Activity activity) {
        if (null != activity.getIntent()) {
            try {
                if (!NotificationHelper.checkData(activity,activity.getIntent())){
                    return;
                }
                entity =  parseEntity(activity,activity.getIntent());

                if (null != entity) {
                    msgId = entity.messageId;
                    initPopview(activity);
                    processEntity(activity);
                    JAnalytics.sendClickNotificationMessage(activity, entity);
                } else {
                    Logger.ww(TAG, "Warning，null message entity! Close PopWinActivity!");
                    activity.finish();
                }
            } catch (Throwable e) {
                Logger.ee(TAG, "Extra data is not serializable!"+e);
//                e.printStackTrace();
                activity.finish();
            }
        } else {
            Logger.ww(TAG, "PopWinActivity get NULL intent!");
            activity.finish();
        }
    }

    //处理华为和FCM直接打开activity
    private PushEntity parseEntity(Activity activity,Intent intent) {

        PushEntity entity = NotificationHelper.parsePushEntityFromIntent(activity.getApplicationContext(),activity.getIntent());

        if (null != entity) {
            return entity;
        }

        Logger.dd(TAG,"parse entity form plugin plateform");

        String content = null;
        if (intent.getData() != null) {
            content = intent.getData().toString();
        }

        if (TextUtils.isEmpty(content) && intent.getExtras() != null) {
            content = intent.getExtras().getString("JMessageExtra");
        }

        entity = PluginPlatformsNotificationHelper.parseContent(activity, content, "");
        return entity;
    }

    private void initPopview(Activity activity) {
        int popwinLayoutId = activity.getResources().getIdentifier("jpush_popwin_layout", "layout", activity.getPackageName());
        if (0 == popwinLayoutId) {
            Logger.ee(TAG, "Please add layout resource jpush_popwin_layout.xml to res/layout !");
            activity.finish();
            return;
        }
        activity.setContentView(popwinLayoutId);

        int popwinViewId = activity.getResources().getIdentifier("wvPopwin", "id", activity.getPackageName());
        if (0 == popwinViewId) {
            Logger.ee(TAG, "Please use default code in jpush_popwin_layout.xml!");
            activity.finish();
            return;
        }

        mWebView = (WebView) activity.findViewById(popwinViewId);
        if (null == mWebView) {
            Logger.ee(TAG, "Can not get webView in layout file!");
            activity.finish();
            return;
        }

        mWebView.setScrollbarFadingEnabled(true);
        mWebView.setScrollBarStyle(WebView.SCROLLBARS_OUTSIDE_OVERLAY);
        WebSettings webSettings = mWebView.getSettings();
//        webSettings.setAllowFileAccess(false);
        webSettings.setDomStorageEnabled(true);
        AndroidUtil.webSettings(webSettings);
        AndroidUtil.fixSecure(mWebView);
        AndroidUtil.setAllowFileAccess(webSettings);

        webSettings.setSavePassword(false);

        //背景为透明
        mWebView.setBackgroundColor(0);

        webViewHelper = new WebViewHelper(activity, entity);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.JELLY_BEAN_MR1) {
            Logger.dd(TAG,"Android sdk version greater than or equal to 17, Java—Js interact by annotation!");
//            mWebView.addJavascriptInterface(webViewHelper, JPushConstants.PARAM_JS_MODULE);
            reflectAddJsInterface();
        }
        mWebView.setWebChromeClient(new CustomChromeClient(RichHelper.PARAM_JS_MODULE, HostJsScope.class, null, null));
        mWebView.setWebViewClient(new JPushWebViewClient(entity,activity));
        //设置webViewHelper
        HostJsScope.setWebViewHelper(webViewHelper);
    }


    /**
     * 反射方式调用Js方法
     */
    private void reflectAddJsInterface(){
        Object[] args = new Object[2];
        Class[] argsClass = new Class[2];
        args[0] = webViewHelper;
        args[1] = RichHelper.PARAM_JS_MODULE;
        argsClass[0] = Object.class;
        argsClass[1] = String.class;
        try {
            ReflectUtils.invokeMethod(mWebView, "addJavascriptInterface", argsClass, args);
        } catch (Throwable e) {
//            e.printStackTrace();
            Logger.e(TAG, "addJavascriptInterface failed:" + e.toString());
        }
    }

    private void processEntity(Activity activity) {
        String savedPath = entity._webPagePath;
        String showUrl = entity.showUrl;
        Logger.d(TAG,"showUrl = "+showUrl);
        if (!TextUtils.isEmpty(savedPath) && new File(savedPath.replace("file://", "")).exists()) {
            mWebView.loadUrl(savedPath);
        } else {
            mWebView.loadUrl(showUrl);
        }
        if(entity.platform==JPushActionConstants.ThirdPush.PLATFORM_UNKNOW){
            JPushReportHelper.reportMsgResult(msgId, ReportStateCode.RESULT_TYPE_CLICK, activity);
        }else {
            JPushReportHelper.reportThirdSDKMsgActionResult(entity.messageId,"",entity.platform,ReportStateCode.RESULT_TYPE_CLICK,activity);
        }
    }
}
