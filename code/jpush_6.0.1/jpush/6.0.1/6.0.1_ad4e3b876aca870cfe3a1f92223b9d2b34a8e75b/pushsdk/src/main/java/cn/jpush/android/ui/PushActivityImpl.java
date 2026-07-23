package cn.jpush.android.ui;

import android.app.Activity;
import android.app.ActivityManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.content.res.Configuration;
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.KeyEvent;
import android.view.Menu;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewParent;
import android.view.WindowManager;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.RelativeLayout;
import android.widget.TextView;

import org.json.JSONObject;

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
import cn.jpush.android.util.JRunnable;
import cn.jpush.android.util.ReflectUtils;
import cn.jpush.android.util.Utils;
import cn.jpush.android.webview.bridge.CustomChromeClient;
import cn.jpush.android.webview.bridge.HostJsScope;
import cn.jpush.android.webview.bridge.WebViewHelper;

public class PushActivityImpl extends ProxyActivityAction {
    private static final String TAG = "PushActivityImpl";
    //PushActiviy的返回模式。
    private int jumpMode = 0;
    private PushEntity entity;

    //是否从popwin跳转过来的
    private boolean fromOtherway = false;
    private String msgId;
    private boolean isFromInApp = false;//是否来自in-app打开

    public static WebViewHelper webViewHelper = null;
    private WebView mWebView;
    private RelativeLayout rlTitleBar;
    private TextView tvTitle;
    private ImageButton imgBtnBack;
    private ProgressBar pushPrograssBar;
    private JPushWebViewClient mWebViewClient;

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
        activity.setIntent(intent);
        handleOpenClick(activity);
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
//            mWebView.loadDataWithBaseURL(null, "", "text/html",
//                    "utf-8", null);
            ViewParent parent = mWebView.getParent();
            if (parent != null) {
                Logger.d(TAG, "webview parent view " + parent.toString());
                ((ViewGroup) parent).removeView(mWebView);
            }

//            mWebView.stopLoading();
            // 退出时调用此方法，移除绑定的服务，否则某些特定系统会报错
            mWebView.getSettings().setJavaScriptEnabled(false);
            mWebView.clearCache(true);
            mWebView.clearHistory();
            mWebView.clearView();
            mWebView.removeAllViews();
            mWebView.clearSslPreferences();
            mWebView.destroy();
            mWebView = null;
        }
    }

    @Override
    public void onBackPressed(Activity activity) {
        if (null != mWebView && mWebView.canGoBack()) {
            mWebView.goBack();
        } else {

            if(entity == null||entity.platform==JPushActionConstants.ThirdPush.PLATFORM_UNKNOW){
                JPushReportHelper.reportMsgResult(msgId, ReportStateCode.RESULT_TYPE_BTN_CANCEL, activity);
            }else {
                JPushReportHelper.reportThirdSDKMsgActionResult(msgId,"",entity.platform,ReportStateCode.RESULT_TYPE_BTN_CANCEL,activity);
            }
            quitRichPushActivity(activity);
        }
    }

    @Override
    public void onEvent(Activity activity, String action, Bundle bundle) {
        if(!TextUtils.isEmpty(action)&&action.equals(JPushActionConstants.ACTION.ACTION_PUSH_SHOW_TITLE_BAR)){
            //防止子线程更新ui造成的点击无效
            activity.runOnUiThread(new JRunnable("PushActivityImpl#onEvent") {
                @Override
                public void JRun() {
                    showTitleBar();
                }
            });
        }
    }

    public void quitRichPushActivity(Activity activity) {

        activity.finish();

        if (PushEntity.JUMP_MODE_OPEN_MAIN == jumpMode) {
            //获得当前tasks中的activity，经本地测试，当baseactivity和topActivity一致的话(都是PushActivity)
            //说明这个activity是在别的app中跳转过来的。这时候才需要进入主页。否则直接finish。
            //ActivityManager有可能出现权限等rom相关问题
            try {
                ActivityManager am = (ActivityManager) activity.getSystemService(Context.ACTIVITY_SERVICE);
                ComponentName baseActivity = am.getRunningTasks(1).get(0).baseActivity;
                ComponentName topActivity = am.getRunningTasks(1).get(0).topActivity;
                Logger.d(TAG, "baseActivity  = " + baseActivity.toString());
                Logger.d(TAG, "topActivity  = " + topActivity.toString());
                if (baseActivity != null && topActivity != null && topActivity.toString().equals(baseActivity.toString())) {
                    AndroidUtil.startMainActivity(activity);
                }
            } catch (Throwable e) {
                Logger.ww(TAG, "Get running tasks failed.");
                AndroidUtil.startMainActivity(activity);
            }

        } else {
        }
    }

    private void handleOpenClick(Activity activity){
        if (null != activity.getIntent()) {
            try {
                if (!NotificationHelper.checkData(activity,activity.getIntent())){
                    return;
                }
                fromOtherway = activity.getIntent().getBooleanExtra(PushActivity.FROM_OTHER_WAY, false);
                 entity = parseEntity(activity,activity.getIntent());
                if (null != entity) {
                    msgId = entity.messageId;
                    isFromInApp = !TextUtils.isEmpty(entity.inAppTplContent);//存在模板内容，来自应用内消息打开
                    processEntity(activity,entity);
                    JAnalytics.sendClickNotificationMessage(activity, entity);
                    //in app webview加载h5 onCreate节点事件上报

                } else {
                    Logger.ww(TAG, "Warning，null message entity! Close PushActivity!");
                    activity.finish();
                }
            } catch (Throwable e) {
                Logger.ee(TAG, "Extra data is not serializable!"+e);
//                e.printStackTrace();
                activity.finish();
            }

        } else {
            Logger.ww(TAG, "PushActivity get NULL intent!");
            activity.finish();
        }
    }

    //处理华为和FCM直接打开activity
    private PushEntity parseEntity(Activity activity,Intent intent) {

        PushEntity entity = NotificationHelper.parsePushEntityFromIntent(activity,activity.getIntent());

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
        Logger.d(TAG,"content:"+content);
        entity = PluginPlatformsNotificationHelper.parseContent(activity, content, "");
        return entity;
    }


    private void processEntity(Activity activity,PushEntity entity) {

        if (entity != null) {
            switch (entity.type) {

                case 0:
                    activity.setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT);
                    processShow(activity,entity);
                    break;
                default:
                    Logger.w(TAG, "Invalid msg type to show - " + entity.type);
                    NotificationHelper.cancelNotification(activity,entity);
                    activity.finish();
                    break;
            }
        } else {
            Logger.ww(TAG, "Null message entity! Close PushActivity!");
            activity.finish();
        }

    }

    private void processShow(Activity activity,PushEntity showEntity) {
        Logger.i(TAG, "Action: processShow");

        if (null == showEntity) {
            Logger.ww(TAG, "Null message entity! Close PushActivity!");
            activity.finish();
            return;
        }
        if (showEntity.showMode == 0) {    // webivew

            jumpMode = showEntity.jumpMode;

            //load webViwe的布局.
            int webviewLayoutId = activity.getResources().getIdentifier("jpush_webview_layout", "layout", activity.getPackageName());
            if (0 == webviewLayoutId) {
                Logger.ee(TAG, "Please add layout resource jpush_webview_layout.xml to res/layout !");
                activity.finish();
                return;
            }
            activity.setContentView(webviewLayoutId);

            final String showUrl = showEntity.showUrl;
            if (!AndroidUtil.checkValidUrl(showUrl)) {
                NotificationHelper.cancelNotification(activity, showEntity);
                activity.finish();
                return;
            }

            String savedPath = showEntity._webPagePath;
            if (showEntity.isFullScreen) { //这个值目前是固定的，不用判断。
                int titleViewId = activity.getResources().getIdentifier("actionbarLayoutId", "id", activity.getPackageName());
                if (0 == titleViewId) {
                    Logger.ee(TAG, "Please use default code in jpush_webview_layout.xml!");
                    activity.finish();
                    return;
                }

                View fullScreenView = activity.findViewById(titleViewId);
                if (null != fullScreenView) {
                    initModule(activity, fullScreenView, showEntity);

                    if (!TextUtils.isEmpty(savedPath) && new File(savedPath.replace("file://", "")).exists() && !fromOtherway) {
                        mWebView.loadUrl(savedPath);
                    } else {
                        mWebView.loadUrl(showUrl);
                    }
                }

            } else {

            }
            //Popwin已经上报过一次统计了。
            if (!fromOtherway && !isFromInApp) {
                if(showEntity.platform==JPushActionConstants.ThirdPush.PLATFORM_UNKNOW){
                    JPushReportHelper.reportMsgResult(msgId, ReportStateCode.RESULT_TYPE_CLICK, activity);
                }else {
                    JPushReportHelper.reportThirdSDKMsgActionResult(showEntity.messageId,"",showEntity.platform,ReportStateCode.RESULT_TYPE_CLICK,activity);
                }
            } else {
//			ServiceInterface.reportMsgResult(msgId,StatusCode.RESULT_TYPE_CLICK,this);
//			Uri uri = Uri.parse(showUrl);
//			Intent i = new Intent(Intent.ACTION_VIEW,uri);
//			i.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
//			startActivity(i);
//			finish();
            }

            if (PushEntity.RICH_TYPE_LANDING_PAGE == showEntity.richType) {
                //方便测试，取消延时关闭，另暂不确定延时关闭功能是由js调用还是android层直接处理
//            Message msg = new Message();
//            msg.what = MSG_FINISH_ACTIVITY;
//            Logger.d(TAG, "jump_mode = " + showEntity.jumpMode);
//            if(showEntity.jumpMode==ShowEntity.JUMP_MODE_ONE){
//                mHandler.sendEmptyMessageDelayed(msg.what, 5000);
//            }else if(showEntity.jumpMode==ShowEntity.JUMP_MODE_TWO){
//                mHandler.sendEmptyMessageDelayed(msg.what, 3000);
//            }else {
//                mHandler.sendEmptyMessageDelayed(msg.what, 4000);
//            }
            } else {
                //do nothing.
            }
        }
    }
    public void initModule(Activity activity,  View fullScreenView ,PushEntity showEntity) {

        try{
            String showTitle = showEntity.showTitle;

            fullScreenView.setFocusable(true);

//        mWebView = (WebView)activity.findViewById(
//                activity.getResources().getIdentifier("fullWebView", "id", activity.getPackageName()));
            int webViewId = activity.getResources().getIdentifier("fullWebView", "id", activity.getPackageName());
            if(webViewId > 0){//对于老版本更新sdk未更新相应layoute用户处理
                ((LinearLayout)fullScreenView).removeView(activity.findViewById(webViewId));
            }
            //动态创建Webview
            mWebView = new WebView(activity.getApplicationContext());
            mWebView.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            mWebView.setBackgroundColor(Color.parseColor("#000000"));
            ((LinearLayout)fullScreenView).addView(mWebView);

            rlTitleBar = (RelativeLayout)activity.findViewById(activity.getResources().getIdentifier("rlRichpushTitleBar", "id", activity.getPackageName()));
            tvTitle = (TextView)activity.findViewById(activity.getResources().getIdentifier("tvRichpushTitle", "id", activity.getPackageName()));
            imgBtnBack = (ImageButton) activity.findViewById(activity.getResources().getIdentifier("imgRichpushBtnBack", "id", activity.getPackageName()));
            pushPrograssBar = (ProgressBar) activity.findViewById(activity.getResources().getIdentifier("pushPrograssBar", "id", activity.getPackageName()));

            if ((null == mWebView) || (null == rlTitleBar) || (null == tvTitle) || (null == imgBtnBack)) {
                Logger.ee(TAG, "Please use default code in jpush_webview_layout.xml!");
                activity.finish();
            }

            if (PushEntity.RICH_TYPE_LANDING_PAGE == showEntity.richType) {
                rlTitleBar.setVisibility(View.GONE);
                activity.getWindow().setFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN, WindowManager.LayoutParams.FLAG_FULLSCREEN);
            } else {
                tvTitle.setText(showTitle);
                imgBtnBack.setOnClickListener(btnBackClickListener);
                Utils.setViewMargin(activity.getApplicationContext(), imgBtnBack, true, 10, 6, 10, 6);
            }

            //设置webView的属性。
            mWebView.setScrollbarFadingEnabled(true);
            mWebView.setScrollBarStyle(WebView.SCROLLBARS_OUTSIDE_OVERLAY);
            WebSettings webSettings = mWebView.getSettings();
//            webSettings.setAllowFileAccess(false);
            AndroidUtil.webSettings(webSettings);
            AndroidUtil.fixSecure(mWebView);
            AndroidUtil.setAllowFileAccess(webSettings);


            webSettings.setSavePassword(false);

            //设置与JS的交互。
            webViewHelper = new WebViewHelper(activity, showEntity);
            if(Build.VERSION.SDK_INT >= Build.VERSION_CODES.JELLY_BEAN_MR1){
                Logger.dd(TAG,"Android sdk version greater than or equal to 17, Java—Js interact by annotation!");
                Logger.d(TAG,"Android sdk version greater than or equal to 17, Java—Js interact by annotation!");
//            mWebView.addJavascriptInterface(webViewHelper,JPushConstants.PARAM_JS_MODULE);
                reflectAddJsInterface();
            }
            mWebView.setWebChromeClient(new CustomChromeClient(RichHelper.PARAM_JS_MODULE, HostJsScope.class, pushPrograssBar, tvTitle));
            mWebViewClient = new JPushWebViewClient(showEntity, activity);
            mWebViewClient.setIsReportFlowCode(isFromInApp);
            mWebView.setWebViewClient(mWebViewClient);

            HostJsScope.setWebViewHelper(webViewHelper);
        }catch (Throwable t){

        }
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

    private View.OnClickListener btnBackClickListener = new View.OnClickListener() {

        @Override
        public void onClick(View v) {
            try{
                if (null != v &&v.getContext()!= null && (v.getContext() instanceof Activity)) {
                    ((Activity) v.getContext()).onBackPressed();
                }
            }catch (Throwable throwable){

            }

        }
    };
    public void showTitleBar(){
        try{
            if(rlTitleBar!=null&&rlTitleBar.getVisibility()==View.GONE){
                rlTitleBar.setVisibility(View.VISIBLE);
                quitFullScreen((Activity) rlTitleBar.getContext());
                imgBtnBack.setOnClickListener(btnBackClickListener);
                //1秒后清除历史以便返回时不再回到初始页面
                if(mWebView!=null){
                    mWebView.postDelayed(new JRunnable("PushActivityImpl#showTitleBar") {
                        @Override
                        public void JRun() {
                            try{
                                if(mWebView!=null) {
                                    mWebView.clearHistory();
                                }
                            }catch (Throwable throwable){

                            }

                        }
                    },1000);
                }
            }
        }catch (Throwable throwable){

        }

    }

    private void quitFullScreen(Activity activity){
        try{
            //是否会出现兼容或权限问题。
            WindowManager.LayoutParams attrs = activity.getWindow().getAttributes();
            attrs.flags &= (~WindowManager.LayoutParams.FLAG_FULLSCREEN);
            activity.getWindow().setAttributes(attrs);
            activity.getWindow().clearFlags(WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS);
        }catch (Throwable e){
            Logger.w(TAG,"quitFullScreen errno");
        }
    }

}

