package cn.jpush.android.api;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.Intent;
import android.content.res.AssetManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.view.View;
import android.view.View.OnClickListener;
import android.view.WindowManager;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.widget.ImageButton;

import java.io.IOException;
import java.io.InputStream;

import cn.jpush.android.helper.Logger;
import cn.jpush.android.local.JPushConstants;
import cn.jpush.android.message.PushEntity;
import cn.jpush.android.notification.RichHelper;
import cn.jpush.android.ui.JPushWebViewClient;
import cn.jpush.android.util.AndroidUtil;
import cn.jpush.android.util.JRunnable;
import cn.jpush.android.webview.bridge.CustomChromeClient;
import cn.jpush.android.webview.bridge.HostJsScope;

public class SystemAlertHelper {
    private final static String TAG = "SystemAlertHelper";
    private static int WINDOWWIDTH = 400;
    private static int WINDOWHEIGHT = 600;

    public static void close() {
        if(wm==null){
            return;
        }
        try{
            if(webView!=null){
                wm.removeView(webView);
            }
            if(imageClose!=null){
                wm.removeView(imageClose);
            }
        }catch (Throwable throwable){

        }finally {
            wm = null;
            webView = null;
            imageClose = null;
        }

    }

    public static void systemAlert() { }
    private static ImageButton imageClose;
    private static WindowManager wm;
    private static  WebView webView;
    public static void systemAlert(final Context context , final PushEntity showEntity) {
        Handler handler = new Handler(Looper.getMainLooper());
        handler.post(new JRunnable("SystemAlertHelper#systemAlert") {
            @SuppressLint("NewApi")
            @Override
            public void JRun() {
                String url = showEntity.showUrl ;
                if(TextUtils.isEmpty(url)){
                    Logger.e(TAG, " not Rich Notification");
                    return;
                }
                wm = (WindowManager)context.getSystemService(Context.WINDOW_SERVICE);
                webView = new WebView(context);
                imageClose = new ImageButton(context);

                systemAlertCreate(context, wm , webView, imageClose);

                webView.setHorizontalScrollBarEnabled(false);//水平不显示
                webView.setVerticalScrollBarEnabled(false); //垂直不显示

                webView.setScrollbarFadingEnabled(true);
                webView.setScrollBarStyle(WebView.SCROLLBARS_OUTSIDE_OVERLAY);
                WebSettings webSettings = webView.getSettings();
                AndroidUtil.webSettings(webSettings);
                AndroidUtil.fixSecure(webView);


//		        webView.addJavascriptInterface(new SystemAlertWebViewCallback(context1 , entity1 , wm , webView , imageClose), JPushConstants.PARAM_JS_MODULE);

                webView.setWebChromeClient(new CustomChromeClient(RichHelper.PARAM_JS_MODULE, HostJsScope.class, null, null));

                webView.setWebViewClient(new JPushWebViewClient(showEntity,context));

                if(!TextUtils.isEmpty(url) && url.startsWith("http")) {
                    webView.loadUrl(url);
                }

                imageClose.setOnClickListener(new OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        close();
                    }
                });
            }
        } ) ;

    }

    private static void systemAlertCreate(Context context , WindowManager wm , WebView webView , ImageButton imageClose){
        int closeX = 200;
        int closeY = -300;
        DisplayMetrics dm = getResolution(context);
        if(null != dm) {
            WINDOWWIDTH = dm.widthPixels * 3/4;
            WINDOWHEIGHT= dm.heightPixels /2;

            closeX = WINDOWWIDTH / 2;
            closeY = -(WINDOWHEIGHT / 2);
        }

        WindowManager.LayoutParams wmParams = new WindowManager.LayoutParams();
        wmParams.format=1;
        wmParams.gravity = Gravity.CENTER;
        wmParams.type = WindowManager.LayoutParams.TYPE_SYSTEM_ALERT;
        wmParams.flags |= WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL |
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE |
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS;

        wmParams.width =  WINDOWWIDTH; //400 ;
        wmParams.height = WINDOWHEIGHT; //600 ;
        wmParams.x = WindowManager.LayoutParams.FILL_PARENT;
        wmParams.y = WindowManager.LayoutParams.FILL_PARENT;
        wm.addView(webView, wmParams);

        imageClose.setBackgroundColor(context.getResources().getColor(android.R.color.transparent));
        int layoutId = context.getResources().getIdentifier("jpush_close", "drawable", context.getPackageName());
//        imageClose.setImageBitmap(getImageFromAssetsFile(context , "jpush_close.png"));
        imageClose.setImageDrawable(context.getResources().getDrawable(layoutId));
        wmParams.width= WindowManager.LayoutParams.WRAP_CONTENT;
        wmParams.height= WindowManager.LayoutParams.WRAP_CONTENT;
        wmParams.y= closeY; // -300 ;
        wmParams.x= closeX; // 200 ;
        wm.addView(imageClose, wmParams);

    }

    public static int getWindowWidth() {
        return WINDOWWIDTH ;
    }
    public static int getWindowHeight() {
        return WINDOWHEIGHT ;
    }

    private static DisplayMetrics getResolution(Context context) {
        DisplayMetrics dm = context.getResources().getDisplayMetrics();

        if(null != dm) {
            Logger.d(TAG, "width : " + dm.widthPixels ) ;	// 屏幕宽（像素，如：480px）
            Logger.d(TAG, "height : " + dm.heightPixels) ;	// 屏幕高（像素，如：800px）
            Logger.d(TAG, "density : " + dm.density) ; 	// 屏幕密度（像素比例：0.75/1.0/1.5/2.0）
            Logger.d(TAG, "densityDpi : " + dm.densityDpi) ;	// 屏幕密度（每寸像素：120/160/240/320）
            Logger.d(TAG, "xdpi : " + dm.xdpi) ;
            Logger.d(TAG, "ydpi : " + dm.ydpi) ;

            return dm ;
        }
        return null ;
    }

    public static Bitmap getImageFromAssetsFile(Context context, String fileName) {
        Bitmap image = null;
        AssetManager am = context.getResources().getAssets();
        try {
            InputStream is = am.open(fileName);
            image = BitmapFactory.decodeStream(is);
            is.close();
        } catch (IOException e) {
//            e.printStackTrace();
        }
        return image;
    }

    @SuppressWarnings("rawtypes")
    public static void startActivityByName(WebView webView,String activityName, String params) {
        Logger.d(TAG, "action --- startActivityByName" + "--------activityName : " + activityName + "----- params : " + params) ;
        if (TextUtils.isEmpty(activityName)) {
            Logger.ee(TAG, "The activity name is null or empty, Give up..");
        }
        if (null == webView) return;
        Context context = JPushConstants.getAppContext(webView.getContext());
        if(context==null){
            return;
        }
        Class activityClass = null;
        try {
            activityClass = Class.forName(activityName);
        } catch (Exception e) {
            Logger.ee(TAG, "The activity name is invalid, Give up..");
            return;
        }

        if (null != activityClass) {
            Intent intent = new Intent(webView.getContext(), activityClass);
            intent.putExtra(JPushInterface.EXTRA_ACTIVITY_PARAM, params);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            context.startActivity(intent);
            close() ;
        }

    }

}
