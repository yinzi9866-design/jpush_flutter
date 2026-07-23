package cn.jpush.android.geo.helper;

import android.content.Context;
import android.content.Intent;
import android.text.TextUtils;

import cn.jpush.android.briage.JPushActionConstants;
import cn.jpush.android.helper.JMessageReceiverHelper;
import cn.jpush.android.helper.Logger;
import cn.jpush.android.local.JPushConstants;

public class GeoCallbackHelper {

    private static final String TAG = "GeoCallbackHelper";

    public static void onGeofenceRegion(Context context, String geo, double lat, double lng) {
        Logger.dd(TAG, "onGeofenceRegion,geo:" + geo + ",lat:" + lat + ",lng:" + lng);
        callback(context, JPushActionConstants.GEO_MESSAGE.ACTION_GEO_REGION, geo, lat, lng);
    }

    public static void onGeofenceReceived(Context context, String geos) {
        Logger.dd(TAG, "onGeofenceReceived,geos:" + geos);
        callback(context, JPushActionConstants.GEO_MESSAGE.ACTION_GEO_RECEIVED, geos, 0, 0);
    }

    /**
     * 回调结果给开发者
     */
    public static void callback(Context context, String action, String geo, double lat, double lng) {
        if (context == null) {
            return;
        }
        try {
            String messageServiceClass = JPushConstants.getMessageReceiverClass(context);
            if (!TextUtils.isEmpty(messageServiceClass)) {
                Intent geoIntent = new Intent(context,Class.forName(messageServiceClass));
                geoIntent.setAction(action);
                geoIntent.putExtra(JPushActionConstants.GEO_MESSAGE.KEY.GEO, geo);
                geoIntent.putExtra(JPushActionConstants.GEO_MESSAGE.KEY.LAT, lat);
                geoIntent.putExtra(JPushActionConstants.GEO_MESSAGE.KEY.LNG, lng);
                JMessageReceiverHelper.selectSendMethod(context,geoIntent);
//                context.startService(geoIntent);
            }else{
                Logger.d(TAG,"not found messageReceiver");
            }
        } catch (Throwable e) {
            Logger.ww(TAG, "onResult error:" + e);
        }
    }
}
