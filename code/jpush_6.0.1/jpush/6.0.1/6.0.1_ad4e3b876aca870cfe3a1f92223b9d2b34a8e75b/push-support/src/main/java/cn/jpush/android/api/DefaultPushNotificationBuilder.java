package cn.jpush.android.api;

import android.app.Notification;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.drawable.Icon;
import android.os.Build;
import android.text.TextUtils;
import android.widget.RemoteViews;

import org.json.JSONObject;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.TreeMap;

import cn.jpush.android.helper.Logger;
import cn.jpush.android.notification.ChannelHelper;
import cn.jpush.android.notification.NotificationHelper;
import cn.jpush.android.notification.ResourceHelper;

/**
 * If you have not defined any notification builder, this one will be used by default.
 * <p>
 * It will:
 * 1) Use android default notification status bar to show your PUSH
 * 2) When you click the notification, will open your application's default launch activity
 */
public class DefaultPushNotificationBuilder implements PushNotificationBuilder {
    private static final String TAG = "DefaultPushNotificationBuilder";
    protected Context context;
    public static final int NOTI_STYLE_BIG_TEXT = 1;
    public static final int NOTI_STYLE_INBOX = 2;
    public static final int NOTI_STYLE_BIG_PICTURE = 3;
    protected NotificationMessage notificationMessage;

    @Override
    public Notification buildNotification(Map<String, String> intentExtras) {
        if (context == null) {
            Logger.w(TAG, "Can't find valid context when build notification.");
            return null;
        }
        String notificationTitle = null;
        try {
            notificationTitle = context.getApplicationInfo().loadLabel(context.getPackageManager()).toString();
        } catch (Throwable e){}
        String alert = "";
        String notificationBigText = "";
        String notificationInbox = "";
        int notificationPriority = 0;
        int notificationImportance = -1;
        String notificationCategory = "";
        String notificationBigPicPath = "";
        int notificationAlertType = Notification.DEFAULT_ALL;

        String smallIcon = "";
        String largeIcon = "";
        String msgId = "";

        if (intentExtras.containsKey(JPushInterface.EXTRA_MSG_ID)) {
            msgId = intentExtras.get(JPushInterface.EXTRA_MSG_ID);
        }

        if (intentExtras.containsKey(JPushInterface.EXTRA_ALERT)) {
            alert = intentExtras.get(JPushInterface.EXTRA_ALERT);
        }

        if (TextUtils.isEmpty(alert)) {
            Logger.ww(TAG, "No notification content to show. Give up.");
            return null;
        }
        if (intentExtras.containsKey(JPushInterface.EXTRA_NOTIFICATION_SMALL_ICON)) {
            smallIcon = intentExtras.get(JPushInterface.EXTRA_NOTIFICATION_SMALL_ICON);
        }

        if (intentExtras.containsKey(JPushInterface.EXTRA_NOTIFICATION_LARGET_ICON)) {
            largeIcon = intentExtras.get(JPushInterface.EXTRA_NOTIFICATION_LARGET_ICON);
        }

        if (intentExtras.containsKey(JPushInterface.EXTRA_NOTIFICATION_TITLE)) {
            notificationTitle = intentExtras.get(JPushInterface.EXTRA_NOTIFICATION_TITLE);
        }

        if (intentExtras.containsKey(JPushInterface.EXTRA_BIG_TEXT)) {
            notificationBigText = intentExtras.get(JPushInterface.EXTRA_BIG_TEXT);
        }

        if (intentExtras.containsKey(JPushInterface.EXTRA_INBOX)) {
            notificationInbox = intentExtras.get(JPushInterface.EXTRA_INBOX);
        }

        if (intentExtras.containsKey(JPushInterface.EXTRA_NOTI_PRIORITY)) {
            notificationPriority = Integer.parseInt(intentExtras.get(JPushInterface.EXTRA_NOTI_PRIORITY));
        }
        if (intentExtras.containsKey(JPushInterface.EXTRA_NOTI_IMPORTANCE)) {
            notificationImportance = Integer.parseInt(intentExtras.get(JPushInterface.EXTRA_NOTI_IMPORTANCE));
        }

        if (intentExtras.containsKey(JPushInterface.EXTRA_NOTI_CATEGORY)) {
            notificationCategory = intentExtras.get(JPushInterface.EXTRA_NOTI_CATEGORY);
        }

        if (intentExtras.containsKey(JPushInterface.EXTRA_BIG_PIC_PATH)) {
            notificationBigPicPath = intentExtras.get(JPushInterface.EXTRA_BIG_PIC_PATH);
        }

        if (intentExtras.containsKey(JPushInterface.EXTRA_ALERT_TYPE)) {
            notificationAlertType = Integer.parseInt(intentExtras.get(JPushInterface.EXTRA_ALERT_TYPE));
        }
        //如果设置的alertType无效则修改为默认值
        if (notificationAlertType < -1 || notificationAlertType > 7) {
            notificationAlertType = Notification.DEFAULT_ALL;
        }

        RemoteViews remoteViews = buildContentView(alert, notificationTitle);
        //Android API 11 以上使用Builder构建通知；11以下还是构建Notification对象。
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.HONEYCOMB) {
            //在 DefaultBuilder 中只传入必要属性，其他属性由自定义 builder 来填充。
            Notification.Builder notificationBuilder = new Notification.Builder(context);
            notificationBuilder.setContentTitle(notificationTitle)
                    .setContentText(alert)
                    .setTicker(alert);
            int iconResId = ResourceHelper.getIconResId(context);
            //设置小图标
            if (iconResId != 0) {
                Logger.dd(TAG,"setSmallIcon with resId:"+iconResId);
                notificationBuilder.setSmallIcon(iconResId);
            } else {
                Logger.ww(TAG,"not found small icon in your app,will setSmallIcon with android.R.color.transparent ");
                notificationBuilder.setSmallIcon(android.R.color.transparent);
            }
            //设置大图标
            Object bigIcon = NotificationHelper.loadBigIcon(context, largeIcon);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                if (bigIcon instanceof Icon) {
                    notificationBuilder.setLargeIcon((Icon) bigIcon);
                }else if (bigIcon instanceof Bitmap) {
                    notificationBuilder.setLargeIcon((Bitmap) bigIcon);
                }
            }
            //兼容target设置为21以后，通知不显示时间
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.JELLY_BEAN_MR1) {
                notificationBuilder.setShowWhen(true);
            }
            //视频8.0通知栏新特性
            ChannelHelper.fixChannel(context, notificationBuilder,this.notificationMessage!=null?this.notificationMessage.notificationChannelId:"","", notificationPriority, notificationAlertType, null, notificationImportance);

            // 这两种样式仅支持在 API 16 及以上。
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.JELLY_BEAN) {
                if(remoteViews==null){
                    if (!TextUtils.isEmpty(notificationBigText)) {
                        Notification.BigTextStyle bigTextStyle = new Notification.BigTextStyle();
                        bigTextStyle.bigText(notificationBigText);
                        notificationBuilder.setStyle(bigTextStyle);
                    }

                    if (!TextUtils.isEmpty(notificationInbox)) {
                        Notification.InboxStyle inboxStyle = new Notification.InboxStyle();
                        try {
                            TreeMap<String, String> treeMap = new TreeMap<>();
                            JSONObject json = new JSONObject(notificationInbox);
                            Iterator<String> it = json.keys();

                            while (it.hasNext()) {
                                String key = it.next();
                                String value = json.optString(key);
                                treeMap.put(key, value);
                            }

                            for (String value : treeMap.values()) {
                                inboxStyle.addLine(value);
                            }
                            inboxStyle.setSummaryText(" + " + json.length() + " new messages");
                        } catch (Throwable e) {
                            Logger.ee(TAG, "Set inbox style error: " + e.getMessage());
                        }

                        notificationBuilder.setStyle(inboxStyle);
                    }

                    if (!TextUtils.isEmpty(notificationBigPicPath)) {
                        Logger.i(TAG, "Set notification BPS with picture path:" + notificationBigPicPath);
                        try {
                            Notification.BigPictureStyle bigPictureStyle = new Notification.BigPictureStyle();
                            Bitmap bm = BitmapFactory.decodeFile(notificationBigPicPath);
                            bigPictureStyle.bigPicture(bm);
                            notificationBuilder.setStyle(bigPictureStyle);
                        } catch (Throwable e) {
                            Logger.ww(TAG, "Create big picture style failed.");
                        }
                    }

                }
                if (notificationPriority == 0) {
//                    notificationBuilder.setPriority(Notification.PRIORITY_DEFAULT);
                } else if (notificationPriority == 1) {
                    notificationBuilder.setPriority(Notification.PRIORITY_HIGH);
                } else if (notificationPriority == 2) {
                    notificationBuilder.setPriority(Notification.PRIORITY_MAX);
                } else if (notificationPriority == -1) {
                    notificationBuilder.setPriority(Notification.PRIORITY_LOW);
                } else if (notificationPriority == -2) {
                    notificationBuilder.setPriority(Notification.PRIORITY_MIN);
                } else {
                    notificationBuilder.setPriority(Notification.PRIORITY_DEFAULT);
                }
                if (!TextUtils.isEmpty(notificationCategory)) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                        notificationBuilder.setCategory(notificationCategory);
                    }
                }
            }

            if (null != remoteViews) {
                notificationBuilder.setContent(remoteViews);
                // Android12 开始扩展状态自定义通知需要单独设置
                if(context.getApplicationInfo().targetSdkVersion>=31 && Build.VERSION.SDK_INT >= Build.VERSION_CODES.N){
                    notificationBuilder.setCustomBigContentView(remoteViews);
                }
            } else {
                Logger.i(TAG, " Use default notification view! ");
            }

            notificationBuilder.setDefaults(notificationAlertType);

            return getNotification(notificationBuilder);

        } else {
            Notification notification = new Notification(ResourceHelper.getIconResId(context), alert, System.currentTimeMillis());
            resetNotificationParams(notification);
            notification.defaults = notificationAlertType;
            if (null != remoteViews) {
                notification.contentView = remoteViews;
            } else {
                NotificationHelper.methodInvokeNoti(notification, context, notificationTitle, alert, null);
                //notification.setLatestEventInfo(JPush.mApplicationContext, notificationTitle, alert, null);
            }
            return notification;
        }
    }

    @Override
    public Notification buildNotification(Context context, NotificationMessage notificationMessage) {
        this.context = context;
        this.notificationMessage = notificationMessage;
        Map<String, String> extras = new HashMap<String, String>();
        if (notificationMessage != null) {
            Logger.d(TAG, "notificationContent:" + notificationMessage.notificationContent +
                    "\nnotificationTitle" + notificationMessage.notificationTitle +
                    "\nnotificationStyle:" + notificationMessage.notificationStyle +
                    "\nnotificationPriority:" + notificationMessage.notificationPriority +
                    "\nnotificationBigText:" + notificationMessage.notificationBigText +
                    "\nnotificationBigPicPath:" + notificationMessage.notificationBigPicPath +
                    "\nnotificationInbox:" + notificationMessage.notificationInbox +
                    "\nnotificationCategory:" + notificationMessage.notificationCategory +
                    "\nnotificationAlertType:" + notificationMessage.notificationAlertType +
                    "\nnotificationSmallIcon:" + notificationMessage.notificationSmallIcon +
                    "\nnotificationLargeIcon:" + notificationMessage.notificationLargeIcon +
                    "\nextraJson:" + notificationMessage.notificationExtras);
            extras.put(JPushInterface.EXTRA_MSG_ID, notificationMessage.msgId);
            extras.put(JPushInterface.EXTRA_ALERT, notificationMessage.notificationContent);
            extras.put(JPushInterface.EXTRA_ALERT_TYPE, notificationMessage.notificationAlertType + "");
            if (!TextUtils.isEmpty(notificationMessage.notificationTitle)) {
                extras.put(JPushInterface.EXTRA_NOTIFICATION_TITLE, notificationMessage.notificationTitle);
            }
            if (!TextUtils.isEmpty(notificationMessage.notificationExtras)) {
                extras.put(JPushInterface.EXTRA_EXTRA, notificationMessage.notificationExtras);
            }
            if (notificationMessage.notificationStyle == NOTI_STYLE_BIG_TEXT && !TextUtils.isEmpty(notificationMessage.notificationBigText)) {
                extras.put(JPushInterface.EXTRA_BIG_TEXT, notificationMessage.notificationBigText);
            } else if (notificationMessage.notificationStyle == NOTI_STYLE_INBOX && !TextUtils.isEmpty(notificationMessage.notificationInbox)) {
                extras.put(JPushInterface.EXTRA_INBOX, notificationMessage.notificationInbox);
            } else if ((notificationMessage.notificationStyle == NOTI_STYLE_BIG_PICTURE) && !TextUtils.isEmpty(notificationMessage.notificationBigPicPath)) {
                extras.put(JPushInterface.EXTRA_BIG_PIC_PATH, notificationMessage.notificationBigPicPath);
            } else {
                // default notification style.
            }
            if (!(notificationMessage.notificationPriority == Notification.PRIORITY_DEFAULT)) {
                extras.put(JPushInterface.EXTRA_NOTI_PRIORITY, notificationMessage.notificationPriority + "");
            }
            if (!(notificationMessage.notificationImportance == -1)) {
                extras.put(JPushInterface.EXTRA_NOTI_IMPORTANCE, notificationMessage.notificationImportance + "");
            }
            if (!TextUtils.isEmpty(notificationMessage.notificationCategory)) {
                extras.put(JPushInterface.EXTRA_NOTI_CATEGORY, notificationMessage.notificationCategory);
            }
            if (!TextUtils.isEmpty(notificationMessage.notificationSmallIcon)) {
                extras.put(JPushInterface.EXTRA_NOTIFICATION_SMALL_ICON, notificationMessage.notificationSmallIcon);
            }
            if (!TextUtils.isEmpty(notificationMessage.notificationLargeIcon)) {
                extras.put(JPushInterface.EXTRA_NOTIFICATION_LARGET_ICON, notificationMessage.notificationLargeIcon);
            }
        }
        return buildNotification(extras);
    }

    public String getDeveloperArg0() {
        return null;
    }

    RemoteViews buildContentView(String alert, String notificationTitle) {
        return null;
    }

    void resetNotificationParams(Notification notification) {
        // do nothing
    }

    //api 11以上用builder获取通知，又分两种情况，11~16和16以上，分别用不同方法。
    Notification getNotification(Notification.Builder builder) {
        try {
            NotificationHelper.addCustomButtons(context, notificationMessage.customButtons, builder, notificationMessage.msgId, (byte) notificationMessage.platform);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.JELLY_BEAN) {
                return builder.build();
            } else {
                return builder.getNotification();
            }
        } catch (Throwable e) {
            Logger.ww(TAG, "Build notification error:", e);
        }
        return null;
    }


    public String toString() {
        return "";
    }

}


