package cn.jpush.android.api;

import android.app.Notification;
import android.content.Context;

import java.util.Map;

public interface PushNotificationBuilder {
    
	Notification buildNotification(Map<String, String> extras);


	Notification buildNotification(Context context, NotificationMessage notificationMessage);
	
	/** This result will expose to developer in intent by extra name: EXTRA_NOTIFICATION_DEVELOPER_ARG0 */
	String getDeveloperArg0();
    
}
