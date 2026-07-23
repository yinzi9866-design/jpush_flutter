package cn.jpush.android.geo.helper;

import android.annotation.SuppressLint;
import android.content.Context;
import android.location.Location;
import android.location.LocationManager;

import cn.jpush.android.cache.PushConfig;
import cn.jpush.android.helper.JCoreHelper;
import cn.jpush.android.helper.Logger;
import cn.jpush.android.local.JPushConstants;
import cn.jpush.android.util.AndroidUtil;

public class GeoLocHelper {

    private  static final String TAG = "GeoLocHelper";
    protected static final String GPS_PERMISSION = "android.permission.ACCESS_FINE_LOCATION";
    private static long startScanTime = 0;
    public static final long DEFAULT_VALID_LBS_TIME = 30*1000L;

    /**
     * 获取地理位置信息
     * @param context
     * @param locationManager
     * @param checkScanTime 是否上次定位时间隔，主要处理获取lbs数据定位时间大于30s的无效调用，
     *                      通过判断距 getLastKnownLocation 接口调用时间间隔，来决定是否调用该接口【合规调用】
     * @return
     */
    @SuppressLint("MissingPermission")
    public static Location getLatestLocation(Context context,LocationManager locationManager, boolean checkScanTime){
        boolean isTimeToScan = !checkScanTime || (System.currentTimeMillis() - startScanTime < DEFAULT_VALID_LBS_TIME);
        if (locationManager != null && isGpsEnable(context,locationManager) && isTimeToScan) {
            startScanTime = System.currentTimeMillis();
            Location gpsLocation = locationManager.getLastKnownLocation(LocationManager.GPS_PROVIDER);
            Location netLocation = locationManager.getLastKnownLocation(LocationManager.NETWORK_PROVIDER);
            Location passLocation = locationManager.getLastKnownLocation(LocationManager.PASSIVE_PROVIDER);
            Logger.v(TAG, "gpsLocation:" + gpsLocation);
            Logger.v(TAG, "netLocation:" + netLocation);
            Logger.v(TAG, "passLocation:" + passLocation);

            long gpsTime = gpsLocation == null ? 0 : gpsLocation.getTime();
            long netTime = netLocation == null ? 0 : netLocation.getTime();
            long passTime = passLocation == null ? 0 : passLocation.getTime();
            //获取最近获取的location信息
            Location location = gpsTime > netTime ? (gpsTime > passTime ? gpsLocation : passLocation) : (netTime > passTime ? netLocation : passLocation);
            return location;
        }
        return null;
    }

    public static boolean isGpsEnable(Context context, LocationManager locationManager){
        if (!AndroidUtil.hasPermission(context, GPS_PERMISSION)) {
            Logger.w(TAG, "Require the permission" + GPS_PERMISSION);
            Logger.dd(TAG, "No location permission!");
            return false;
        }
        //兼容Android Q如果是后台需检查是否有权限
        if(!JPushConstants.canGetLbsInBackGround(context)){
            Logger.ww(TAG, "can not get lbs in background");
            return false;
        }
        boolean lbsEnable = JCoreHelper.geoEnable(context);
        if(!lbsEnable){
            Logger.ww(TAG, "lbs is disable by user");
            return false;
        }
        try {
            if (null != locationManager) {
                return locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER) ||
                        locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER) ||
                        locationManager.isProviderEnabled(LocationManager.PASSIVE_PROVIDER);
            } else {
                return false;
            }
        } catch (SecurityException e) {
            Logger.ww(TAG, "No suitable permission is present when get GPS_PROVIDER!");
            return false;
        } catch (IllegalArgumentException e) {
            Logger.ww(TAG, "The provider [" + LocationManager.GPS_PROVIDER + "] is illegal argument!");
            return false;
        } catch (Throwable e) {
            // Fix ILocationManager NullPointer
            Logger.ww(TAG, "Check GPS enable failed:" + e);
            return false;
        }
    }
}
