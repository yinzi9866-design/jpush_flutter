/**
 * Summary: js脚本所能执行的函数空间
 * Version 1.0
 * Date: 13-11-20
 * Time: 下午4:40
 * Copyright: Copyright (c) 2013
 */

package cn.jpush.android.webview.bridge;

import android.webkit.WebView;

import cn.jpush.android.api.SystemAlertHelper;


//HostJsScope中需要被JS调用的函数，必须定义成public static，且必须包含WebView这个参数
public class HostJsScope {
	private static final String TAG = "HostJsScope";
	private static WebViewHelper mWebViewHelper;

	public static void setWebViewHelper(WebViewHelper webViewHelper){
		if(webViewHelper==null){
			return;
		}
		mWebViewHelper = webViewHelper;
	}
	
	public static void createShortcut(WebView webView, String name, String url, String iconId) {
		if(mWebViewHelper==null){
			return;
		}
		mWebViewHelper.createShortcut(name, url, iconId);
	}
	
	public static void click(WebView webView, String actionId, String shouldClose, String shouldCancelNotification){
		if(mWebViewHelper==null){
			return;
		}
		mWebViewHelper.click(actionId, shouldClose, shouldCancelNotification);		
	}

	public static void download(WebView webView, String actionId, String downladUrl, String msgType){
		if(mWebViewHelper==null){
			return;
		}
		mWebViewHelper.download(actionId, downladUrl, msgType);
	}
	
	public static void startActivityByName(WebView webView, String activityName, String params){
		if(mWebViewHelper==null){
			return;
		}
		mWebViewHelper.startActivityByName(activityName, params);
	}
	
	public static void startActivityByIntent(WebView webView, String intentName, String params){
		if(mWebViewHelper==null){
			return;
		}
		mWebViewHelper.startActivityByIntent(intentName, params);
	}
	
	public static void triggerNativeAction(WebView webView, String params){
		if(mWebViewHelper==null){
			return;
		}
		mWebViewHelper.triggerNativeAction(params);
	}
	
	public static void startMainActivity(WebView webView, String params){
		if(mWebViewHelper==null){
			return;
		}
		mWebViewHelper.startMainActivity(params);
	}
	
	public static void download(WebView webView, String actionId, String downladUrl){
		if(mWebViewHelper==null){
			return;
		}
		mWebViewHelper.download(actionId, downladUrl);
	}
	
	public static void download(WebView webView, String downladUrl){
		if(mWebViewHelper==null){
			return;
		}
		mWebViewHelper.download(downladUrl);
	}
	
	public static void close(WebView webView){
		if(mWebViewHelper==null){
			return;
		}
		mWebViewHelper.close();
	}
	
	public static void showToast(WebView webView, String toast){
		if(mWebViewHelper==null){
			return;
		}
		mWebViewHelper.showToast(toast);
	}
	
	public static void executeMsgMessage(WebView webView, String json){
		if(mWebViewHelper==null){
			return;
		}
		mWebViewHelper.executeMsgMessage(json);
	}
	
	public static void startActivityByNameWithSystemAlert(WebView webView, String activityName, String params){
		SystemAlertHelper.startActivityByName(webView,activityName, params);
	}

	//Landingpage状态下进行url跳转时需要调用该方法来显示titlebar和取消全屏
	public static void showTitleBar(WebView webView){
		if(mWebViewHelper!=null){
			mWebViewHelper.showTitleBar();
		}
	}
	//popwin状态下进行url跳转需要调用该方法并传入url来使用PushActivity来加载。
	public static void startPushActivity(WebView webView,String url){
		if(mWebViewHelper!=null){
			mWebViewHelper.startPushActivity(url);
		}
	}

	/********************** in-app interface Start ***************************/

	public static void inAppClick(WebView webView, String param){
		if(mWebViewHelper != null){
			mWebViewHelper.inAppClick(param);
		}
	}

	public static void onLoadCallback(WebView webView, String param){
		if(mWebViewHelper != null){
			mWebViewHelper.onLoadCallback(param);
		}
	}

	public static void reportData(WebView webView, String param){
		if(mWebViewHelper != null){
			mWebViewHelper.reportData(param);
		}
	}

	public static String getDevInfo(WebView webView){
		if(mWebViewHelper != null){
			return mWebViewHelper.getDevInfo();
		}

		return "";
	}
	public static String getNotificationInfo(WebView webView){
		if(mWebViewHelper != null){
			return mWebViewHelper.getNotificationInfo();
		}

		return "";
	}

	public static String getTplData(WebView webView){
		if(mWebViewHelper != null){
			return mWebViewHelper.getTplData();
		}

		return "";
	}

	public static String getTplExtraData(WebView webView){
		if(mWebViewHelper != null){
			return mWebViewHelper.getTplExtraData();
		}

		return "";
	}


	/********************** in-app interface End ***************************/
	
}