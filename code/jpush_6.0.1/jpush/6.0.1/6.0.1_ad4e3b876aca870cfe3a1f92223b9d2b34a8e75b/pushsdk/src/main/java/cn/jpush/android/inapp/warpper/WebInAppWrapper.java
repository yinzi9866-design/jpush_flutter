package cn.jpush.android.inapp.warpper;

import android.app.Activity;
import android.content.Context;
import android.os.Build;
import android.text.TextUtils;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewParent;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import cn.jpush.android.helper.Logger;
import cn.jpush.android.inapp.listener.InAppLifeListener;
import cn.jpush.android.inapp.model.InAppLayoutConf;
import cn.jpush.android.message.PushEntity;
import cn.jpush.android.notification.RichHelper;
import cn.jpush.android.util.AndroidUtil;
import cn.jpush.android.util.ReflectUtils;
import cn.jpush.android.webview.bridge.CustomChromeClient;
import cn.jpush.android.webview.bridge.HostJsScope;
import cn.jpush.android.webview.bridge.WebViewHelper;

public class WebInAppWrapper extends BaseInAppWrapper {

    private WebView mWebview;
    private WebViewHelper webViewHelper;
    public WebInAppWrapper(Context context, InAppLayoutConf config, PushEntity message, int type) {
       super(context,config,message,type);
    }

    @Override
    public View getDialogView() {
        return mWebview;
    }


    @Override
    public boolean inflate() {
        if (mContext == null || mPushEntity == null) {
            Logger.w(TAG, "unexpected error param is null");
            return false;
        }

        try {
            String url = mPushEntity.inAppWebPageUrl;
            if (TextUtils.isEmpty(url)) {
                Logger.w(TAG, "url is empty, wb inflate failed.");
                return false;
            }

            if (null == mWebview) {
                mWebview = new WebView(mContext);//Context对象要传Application
                mWebview.setBackgroundColor(mContext.getResources().getColor(android.R.color.transparent));
            }

            mWebview.setHorizontalScrollBarEnabled(false);//水平不显示
            mWebview.setVerticalScrollBarEnabled(false); //垂直不显示

            mWebview.setScrollbarFadingEnabled(true);
            mWebview.setScrollBarStyle(WebView.SCROLLBARS_OUTSIDE_OVERLAY);
            WebSettings webSettings = mWebview.getSettings();
            AndroidUtil.webSettings(webSettings);
            AndroidUtil.fixSecure(mWebview);
            AndroidUtil.setAllowFileAccess(webSettings);

            //设置与JS的交互。 //设置webViewHelper
            Activity activity = InAppLifeListener.getActivity(mContext);
            webViewHelper = new WebViewHelper(activity, mPushEntity);
            HostJsScope.setWebViewHelper(webViewHelper);

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.JELLY_BEAN_MR1) {
                Logger.d(TAG, "Android sdk version greater than or equal to 17, Java—Js interact by annotation!");
                reflectAddJsInterface();
            }
            mWebview.setWebViewClient(new WebViewClient());
            mWebview.setWebChromeClient(new CustomChromeClient(RichHelper.PARAM_JS_MODULE,
                    HostJsScope.class, null, null));

            mWebview.loadUrl(url);

            Logger.d(TAG, "wb inflate completed, url: " + url);

            return true;
        } catch (Throwable t) {
            Logger.w(TAG, "wb inflate failed, " + t.getMessage());
        }

        return false;
    }
    /**
     * 反射方式调用Js方法
     */
    private void reflectAddJsInterface() {
        Object[] args = new Object[2];
        Class[] argsClass = new Class[2];
        args[0] = webViewHelper;
        args[1] = RichHelper.PARAM_JS_MODULE;
        argsClass[0] = Object.class;
        argsClass[1] = String.class;
        try {
            ReflectUtils.invokeMethod(mWebview, "addJavascriptInterface", argsClass, args);
        } catch (Throwable e) {
            Logger.e(TAG, "addJavascriptInterface failed:" + e.toString());
        }
    }
    @Override
    public void release() {
        try {
            if (null != mWebview) {
                // 如果先调用destroy()方法，则会命中if (isDestroyed()) return;
                // 这一行代码，需要先onDetachedFromWindow()，再destory()
                ViewParent parent = mWebview.getParent();
                if (parent != null) {
                    try {
                        Logger.d(TAG, "wb parent view " + parent);
                        ((ViewGroup) parent).removeView(mWebview);
                    } catch (Throwable t) {
                        Logger.w(TAG, "release - parent not viewGroup");
                    }
                }

                // 退出时调用此方法，移除绑定的服务，否则某些特定系统会报错
                mWebview.getSettings().setJavaScriptEnabled(false);
                mWebview.clearCache(true);
                mWebview.clearHistory();
                mWebview.clearView();
                mWebview.removeAllViews();
                mWebview.clearSslPreferences();
                mWebview.destroy();

                mWebview = null;
            }

            cancelTimer();

            Logger.d(TAG, "wb release completed.");
        } catch (Throwable r) {
            Logger.w(TAG, "wb destroy failed. error: " + r.getMessage());
        }
    }

    @Override
    public void bindDataToView() {

    }

    @Override
    public void updateCountDownTime() {

    }

}
