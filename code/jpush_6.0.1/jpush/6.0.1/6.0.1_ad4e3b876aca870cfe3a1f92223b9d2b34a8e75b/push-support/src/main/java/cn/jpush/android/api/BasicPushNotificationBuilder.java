package cn.jpush.android.api;

import android.annotation.TargetApi;
import android.app.Notification;
import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.os.Build;

import cn.jpush.android.helper.Logger;
import cn.jpush.android.notification.NotificationHelper;


/**
 * Let you customize basic behavior of status bar notification style. Includes:
 * 1) defaults and flags
 * 2) status icon and layout icon
 * 3) add a global developer used arg0(String): will transform to you with broadcasting by user click
 * 
 */
public class BasicPushNotificationBuilder extends DefaultPushNotificationBuilder {
	private static final String TAG = "BasicPushNotificationBu";
	protected static final String PARAM_INTERVAL = "_____";
	
	/** used to apply to notification.defaults value */
	public int notificationDefaults = -2;
	
	/** used to apply to notification.flags value */ 
	public int notificationFlags =  Notification.FLAG_AUTO_CANCEL;
	
	/** used to apply to notification.icon value */
    public int statusBarDrawable = 0;
    
    /** Developer used param: set here will get it from notification clicked broadcast */
    public String developerArg0 = "developerArg0";
    
    protected Context mContext;

    public BasicPushNotificationBuilder(Context context) {
    	if (null == context) throw new IllegalArgumentException("NULL context");
        this.mContext = context;
        try{
			ApplicationInfo appInfo = context.getPackageManager().getApplicationInfo(
					context.getPackageName(), 0);
			if (null == appInfo){
				Logger.ee(TAG, "JPush get NULL appInfo.");
				return;
			}
			statusBarDrawable = appInfo.icon;
		}catch (Throwable throwable){
        	Logger.ww(TAG,"[statusBarDrawable] JPush get NULL appInfo.");
		}

    }
    
    public String getDeveloperArg0() {
    	return developerArg0;
    }

	@TargetApi(Build.VERSION_CODES.HONEYCOMB)
	@Override
    Notification getNotification(Notification.Builder builder) {
		Notification notification;
		if(notificationDefaults != -2) {
			//use local settings
			builder.setDefaults(notificationDefaults);
		}
		builder.setSmallIcon(statusBarDrawable);

		NotificationHelper.addCustomButtons(context, notificationMessage.customButtons, builder, notificationMessage.msgId, (byte) notificationMessage.platform);

		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.JELLY_BEAN) {
			notification = builder.build();
		} else {
			notification = builder.getNotification();
		}

		notification.flags = Notification.FLAG_SHOW_LIGHTS|notificationFlags;
		return notification;
	}

	@Override
    void resetNotificationParams(Notification notification) {
    	notification.defaults = notificationDefaults;
    	notification.flags = notificationFlags;
    	notification.icon = statusBarDrawable;
    }
    
    public String toString() {
    	return "basic" + PARAM_INTERVAL + toPreferenceString();
    }
    
    String toPreferenceString() {
    	return notificationDefaults 
    			+ PARAM_INTERVAL + notificationFlags
    			+ PARAM_INTERVAL + statusBarDrawable
    			+ PARAM_INTERVAL + developerArg0
    			;
    }
    
    void fromPreferenceParams(String[] params) throws NumberFormatException {
    	this.notificationDefaults = Integer.parseInt(params[1]);
    	this.notificationFlags = Integer.parseInt(params[2]);
    	this.statusBarDrawable = Integer.parseInt(params[3]);
		//兼容开发者使用老版本的sdk，但没有设置developerArg0属性的情况。
		if (params.length>=5) {
			this.developerArg0 = params[4];
		} else {
			//use default developerArg0
		}
    }
    
   public static PushNotificationBuilder parseFromPreference(Context context,String preferenceBuilderString) {
        String[] params = preferenceBuilderString.split(PARAM_INTERVAL);
        
    	String type = params[0];
    	BasicPushNotificationBuilder builder = null;
    	if ("basic".equals(type)) {
        	builder = new BasicPushNotificationBuilder(context);
    	} else if ("custom".equals(type)) {
        	builder = new CustomPushNotificationBuilder(context);
    	} else {
        	builder = new BasicPushNotificationBuilder(context);
    	}
    	
    	builder.fromPreferenceParams(params);
    	
    	return builder;
    }

}

