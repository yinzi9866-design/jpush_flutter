package cn.jpush.android.api;

import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.widget.RemoteViews;

import cn.jpush.android.helper.Logger;


/**
 * Based on {@link BasicPushNotificationBuilder}, this class let you customize the View of notification.
 */
public class CustomPushNotificationBuilder extends BasicPushNotificationBuilder {
    private static final String TAG = "CustomPushNotificationB";
    /**
     * layout id for time on status bar
     */
    public int layoutTimeId;

    /**
     * layout res (int) in your res/layout for customized status bar
     */
    public int layout;

    /**
     * layout id for icon on customized status bar
     */
    public int layoutIconId;

    /**
     * layout id for title on status bar
     */
    public int layoutTitleId;

    /**
     * layout id for content on status bar
     */
    public int layoutContentId;

    /**
     * res/drawable (int) for layoutIconId
     */
    public int layoutIconDrawable = 0;


    CustomPushNotificationBuilder(Context context) {
        super(context);
    }

    public CustomPushNotificationBuilder(Context context,
                                         int layout, int layoutIconId, int subjectId, int contentId, int timeId) {
        super(context);

        this.layout = layout;
        this.layoutTitleId = subjectId;
        this.layoutContentId = contentId;
        this.layoutTimeId = timeId;
        this.layoutIconId = layoutIconId;
        try{
            ApplicationInfo appInfo = context.getPackageManager().getApplicationInfo(
                    context.getPackageName(), 0);
            if (null == appInfo){
                Logger.ee(TAG, "JPush get NULL appInfo.");
                return;
            }
            this.layoutIconDrawable = appInfo.icon;
        }catch (Throwable throwable){
            Logger.ww(TAG,"[statusBarDrawable] JPush get NULL appInfo.");
        }
    }

    public CustomPushNotificationBuilder(Context context,
                                         int layout, int layoutIconId, int subjectId, int contentId) {
        super(context);

        this.layout = layout;
        this.layoutIconId = layoutIconId;
        this.layoutTitleId = subjectId;
        this.layoutContentId = contentId;
    }

    @Override
    RemoteViews buildContentView(String alert, String notificationTitle) {
        RemoteViews customRemoteView = new RemoteViews(mContext.getPackageName(), this.layout);
        customRemoteView.setTextViewText(layoutTitleId, notificationTitle);
        customRemoteView.setImageViewResource(layoutIconId, layoutIconDrawable);
        customRemoteView.setTextViewText(layoutContentId, alert);
        if (layoutTimeId != 0) {
            customRemoteView.setLong(layoutTimeId, "setTime", System.currentTimeMillis());
        }
        return customRemoteView;
    }

    @Override
    public String toString() {
        return "custom" + PARAM_INTERVAL + toPreferenceString();
    }

    @Override
    String toPreferenceString() {
        return super.toPreferenceString()
                + PARAM_INTERVAL + layout
                + PARAM_INTERVAL + layoutIconId
                + PARAM_INTERVAL + layoutTitleId
                + PARAM_INTERVAL + layoutContentId
                + PARAM_INTERVAL + layoutIconDrawable
                + PARAM_INTERVAL + layoutTimeId
                ;
    }

    @Override
    void fromPreferenceParams(String[] params) throws NumberFormatException {
        super.fromPreferenceParams(params);

        this.layout = Integer.parseInt(params[5]);
        this.layoutIconId = Integer.parseInt(params[6]);
        this.layoutTitleId = Integer.parseInt(params[7]);
        this.layoutContentId = Integer.parseInt(params[8]);
        this.layoutIconDrawable = Integer.parseInt(params[9]);
        //兼容老版本没有timeId的情况
        if(params.length == 11) {
            this.layoutTimeId = Integer.parseInt(params[10]);
        }
    }

}

