package cn.jpush.android.notification;


import android.graphics.Bitmap;

/**
 * Created by shikk on 2019-12-13 .
 */
public class NotificationIcon {
    public static final int ICON_TYPE_BITMAP = 100;
    public static final int ICON_TYPE_RES_ID = 101;
    public static final int ICON_TYPE_ICON = 102;
    public static final long BUILD_RESULT_CODE_SUCCESS = 0;

    private long resultCode = BUILD_RESULT_CODE_SUCCESS;
    private int iconType;
    private Object icon;
    private Bitmap bitmap;
    private int resourceID;

    public int getIconType() {
        return iconType;
    }

    public void setIconType(int iconType) {
        this.iconType = iconType;
    }

    public Object getIcon() {
        return icon;
    }

    public void setIcon(Object icon) {
        this.icon = icon;
    }

    public Bitmap getBitmap() {
        return bitmap;
    }

    public void setBitmap(Bitmap bitmap) {
        this.bitmap = bitmap;
    }

    public int getResourceID() {
        return resourceID;
    }

    public void setResourceID(int resourceID) {
        this.resourceID = resourceID;
    }

    public long getResultCode() {
        return resultCode;
    }

    public void setResultCode(long resultCode) {
        this.resultCode = resultCode;
    }
}
