package cn.jpush.android.ui;


import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.net.Uri;
import android.net.http.SslError;
import android.os.Build;
import android.text.TextUtils;
import android.webkit.SslErrorHandler;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import org.json.JSONObject;

import java.util.Locale;
import java.util.PriorityQueue;
import java.util.Queue;

import cn.jpush.android.briage.JPushActionConstants;
import cn.jpush.android.helper.JPushReportHelper;
import cn.jpush.android.helper.Logger;
import cn.jpush.android.helper.ReportStateCode;
import cn.jpush.android.local.JPushConstants;
import cn.jpush.android.message.PushEntity;
import cn.jpush.android.util.AndroidUtil;

public class JPushWebViewClient extends WebViewClient {

	private static final String TAG = "JPushWebViewClient";

	private static final int ERROR_RECEIVED_HTTP = 101;
	private static final int ERROR_RECEIVED_HTTPS = 102;

	private static final String PARAM_DIRECT = "direct=";
	private static final String PARAM_TITLE = "title=";
	private final PushEntity entity;
	private final Context context;
	//证书错误时是否允许继续加载
	private boolean isAllowProceed = false;
	private String pageEndUrl = "";
	private Queue<String> reportQueue;
	private boolean isReportFlowCode = false;//是否对加载h5过程code上报，仅应用内打开h5才上报，用于分析uv折损

	public JPushWebViewClient(PushEntity entity,Context context) {
		this.entity = entity;
		this.context = context;
		reportQueue = new PriorityQueue<>();
	}

	public String getLatestUrl(){
		return pageEndUrl;
	}

	public void setIsReportFlowCode(boolean state){
		isReportFlowCode = state;
	}

	@Override
	public boolean shouldOverrideUrlLoading(WebView view, String url) {
		// URL安全验证
		if (url == null || url.trim().isEmpty()) {
			Logger.w(TAG, "Invalid URL: null or empty");
			return true;
		}
		
		// 使用Uri.parse()方法解析URL，进行安全检查
		try {
			Uri.parse(url);
		} catch (Exception e) {
			Logger.w(TAG, "Invalid URL format: " + url);
			return true;
		}
		
		Context context = view.getContext();
		Logger.i(TAG, "Url vaule is :" + url);
		try {
			view.getSettings().setSavePassword(false);
			AndroidUtil.fixSecure(view);
			String reportJson;
			try {
				JSONObject jsonObject = new JSONObject();
				jsonObject.put("url", url);
				reportJson = jsonObject.toString();
			} catch (Exception e) {
				Logger.e(TAG, "JSON error", e);
				reportJson = "{\"url\":\"\"}";
			}
			//code for mp3 and mp4
			if (url.endsWith(".mp3")) {
				Intent intent = new Intent(Intent.ACTION_VIEW);
				intent.setDataAndType(Uri.parse(url), "audio/*");
				view.getContext().startActivity(intent);
				return true;
			}
			if (url.endsWith(".mp4") || url.endsWith(".3gp")) {
				Intent intent = new Intent(Intent.ACTION_VIEW);
				intent.setDataAndType(Uri.parse(url), "video/*");
				view.getContext().startActivity(intent);
				return true;
			}
			if (url.endsWith(".apk")) {
				if(JPushConstants.IG){
					Logger.dd(TAG, "google play not allowed");
					return true;
				}
				//todo: 下载在本应用内进行，不使用系统浏览器

				//富媒体保持之前逻辑 todo: ???直接使用浏览器
				Intent intent = new Intent(Intent.ACTION_VIEW,Uri.parse(url));
				view.getContext().startActivity(intent);
				return true;
			}
			if (url.startsWith("http")) {
				//对于普通url交给浏览器自己处理，防止遇到重定向的页面无法返回，in-app与富媒体展示，点击区别code上报。

				if(entity.platform==JPushActionConstants.ThirdPush.PLATFORM_UNKNOW){
					JPushReportHelper.reportMsgActionResult(entity.messageId, ReportStateCode.RESULT_TYPE_CLICK_CONTENT, reportJson, this.context);
				}else {
					JPushReportHelper.reportThirdSDKMsgActionResult(entity.messageId,"",entity.platform,ReportStateCode.RESULT_TYPE_CLICK_CONTENT,this.context,null,reportJson);
				}
			} else if(url.startsWith("mailto")){
				int index = url.lastIndexOf(PARAM_DIRECT);
				if (index < 0 && !url.startsWith("mailto")){
					if (url.indexOf("?") > 0) {
						url += "&direct=false";
					} else {
						url += "?direct=false";
					}
					index = url.lastIndexOf(PARAM_DIRECT);
				}


				index = url.indexOf("?");
				String uri = url.substring(0, index);
				String queryString = url.substring(index);

				Logger.v(TAG, "Uri: " + uri);
				Logger.v(TAG, "QueryString: " + queryString);

				Intent intent = null;

				if (uri.startsWith("mailto")) {
					String[] temp = uri.split(":");
					if(temp != null && temp.length == 2 && queryString != null){
						final String param = "&content=";
						int fIndex = queryString.indexOf(PARAM_TITLE) + PARAM_TITLE.length();
						int lIndex = queryString.indexOf(param);
						String title = queryString.substring(fIndex, lIndex);
						String content = queryString.substring(lIndex + param.length());
						String[] emailReciver = new String[]{temp[1]};
						intent = new Intent(Intent.ACTION_SEND);
						intent.setType("plain/text");
						intent.putExtra(Intent.EXTRA_EMAIL, emailReciver);
						intent.putExtra(Intent.EXTRA_SUBJECT, title);
						intent.putExtra(Intent.EXTRA_TEXT, content);
					}
				}

				if(intent != null){
					context.startActivity(intent);
				}
				if(entity.platform==JPushActionConstants.ThirdPush.PLATFORM_UNKNOW){
					JPushReportHelper.reportMsgActionResult(entity.messageId, ReportStateCode.RESULT_TYPE_CLICK_CONTENT, reportJson, this.context);
				}else {
					JPushReportHelper.reportThirdSDKMsgActionResult(entity.messageId,"",entity.platform,ReportStateCode.RESULT_TYPE_CLICK_CONTENT,this.context,null,reportJson);
				}
				return true;
			}else{
				//deeplink
				return openDeepLink(url);
			}
			return false;
		} catch (Throwable e) {
			Logger.e(TAG, "Invalid url");
			return true;
		}
	}



	@Override
	public void onPageStarted(WebView view, String url, Bitmap favicon) {
		super.onPageStarted(view, url, favicon);
	}

	@Override
	public void onPageFinished(WebView view, String url) {
		super.onPageFinished(view, url);
		pageEndUrl = url;
//		view.loadUrl("javascript:document.body.style.paddingLeft=\"2%\"; document.body.style.paddingRight=\"2%\";void 0");
	}

	@Override
	public void onLoadResource(WebView view, String url) {
		super.onLoadResource(view, url);
	}

	@Override
	public void onReceivedError(WebView view, int errorCode, String description, String failingUrl) {
		super.onReceivedError(view, errorCode, description, failingUrl);
	}

	@Override
	public void onReceivedError(WebView view, WebResourceRequest request, WebResourceError error) {
		super.onReceivedError(view, request, error);

	}

	@Override
	public void onReceivedHttpError(WebView view, WebResourceRequest request, WebResourceResponse errorResponse) {
		super.onReceivedHttpError(view, request, errorResponse);

	}

	@Override
	public void onReceivedSslError(WebView view, final SslErrorHandler handler, SslError error) {


		// 给提示会被检测成漏洞，直接关闭不合法连接显示
		Logger.ww(TAG,"onReceivedSslError stop show:"+view.getUrl());
		handler.cancel();
	}

	private boolean openDeepLink(String url){
		/***此处的判断不应该为else if (url.startWith("intent")),
		 这样的话不能响应自定义的协议头（大部分的app是使用自己定义的scheme头,把自定义的类型并入flag是URI_INTENT_SCHEME）*/
		Intent intent = null;
		boolean openSuccess = true;
		// perform generic parsing of the URI to turn it into an Intent.
		try {
			if (url.startsWith("android-app://")){
				if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP_MR1) {
					intent = AndroidUtil.parseUri(url,Intent.URI_ANDROID_APP_SCHEME);
				}
			}else { //
				intent = AndroidUtil.parseUri(url, Intent.URI_INTENT_SCHEME);
			}
			// check whether the intent can be resolved. If not, we will see
			// whether we can download it from the Market.
			// 如果本地没装能响应特殊协议的应用则return
			if(context != null && null != intent){
				PackageManager pm = context.getPackageManager();
				if(pm != null && (pm.resolveActivity(intent, 0) == null)){
					//不一定是打开deeplink，所以此处解析非deeplink直接返回，不进行上报处理。
					Logger.w(TAG, "open deeplink intent can be not resolved, url: " + url);
					return true;
				}else{
					// sanitize the Intent, ensuring web pages can not bypass browser
					// security (only access to BROWSABLE activities).
					intent.addCategory(Intent.CATEGORY_BROWSABLE);
					if (!url.startsWith("android-app://")) {
						intent.setComponent(null);
					}
					intent = AndroidUtil.parseUri(url, 0);    //重新生成intent
					intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);

					context.startActivity(intent);

					Logger.d(TAG, "h5 open deeplink success, url: " + url);
				}
			}
		} catch (Throwable ex) {
			Logger.w(TAG, "[openDeeplink] Bad URI " + url + ": " + ex.getMessage());

			openSuccess = false;
		}

		long clickCode = openSuccess?ReportStateCode.RESULT_TYPE_DEEPLINK_JUMPED:ReportStateCode.RESULT_TYPE_DEEPLINK_JUMP_FAILED;

		if(entity.platform==JPushActionConstants.ThirdPush.PLATFORM_UNKNOW){
			JPushReportHelper.reportMsgResult(entity.messageId, clickCode,  context);
		}else {
			JPushReportHelper.reportThirdSDKMsgActionResult(entity.messageId,"",entity.platform,clickCode,this.context);
		}

		return openSuccess;
	}
}

