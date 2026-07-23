package cn.jpush.android.geo;

import android.annotation.SuppressLint;
import android.content.Context;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Message;
import android.text.TextUtils;

import java.util.Date;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;

import cn.jpush.android.cache.PushConfig;
import cn.jpush.android.geo.helper.GeoCallbackHelper;
import cn.jpush.android.geo.helper.GeoLocHelper;
import cn.jpush.android.geo.helper.GeofenceDataHelper;
import cn.jpush.android.helper.JCoreHelper;
import cn.jpush.android.helper.Logger;
import cn.jpush.android.util.Utils;


public class CustomGeofenAction extends GeofenceAction {

    private static final String TAG = "CustomGeofenAction";
    private static final int PEROID_TASK_WHAT = 1000;
    private static final int GPS_TIMEOUT_WHAT = 1001;
    private static final int TRY_LOCATE_WHAT = 1002;

    private long mCustomInterval;
    private LocationManager mLocationManager;
    private Handler mHandler;
    private static final int INTERVAL_DEFAULT = 15 * 60 * 1000;
    private long mInterval = INTERVAL_DEFAULT;
    private static final int INTERVAL_SHORT = 3 * 60 * 1000;
    //为避免获取超时30s内再次调用lbs接口
    private long GPS_TIME_OUT = 30 * 1000;
    private String provider;
    
    // 防抖机制，避免短时间内重复定位
    private static final long LOCATE_DEBOUNCE_TIME = 3000; // 3秒防抖
    private long lastTryLocateTime = 0;

    private boolean isRunning = false;
    @SuppressLint("MissingPermission")
    private LocationListener mLocationLister = new LocationListener() {
        @Override
        public void onLocationChanged(Location location) {
            mLocationManager.removeUpdates(this);
            isLocating.set(false);
            scanGeofence(location);
        }

        @Override
        public void onStatusChanged(String provider, int status, Bundle extras) {

        }

        @Override
        public void onProviderEnabled(String provider) {

        }

        @Override
        public void onProviderDisabled(String provider) {

        }
    };

    public CustomGeofenAction(Context context) {
        super(context);
        mLocationManager = (LocationManager) context.getSystemService(Context.LOCATION_SERVICE);
        mInterval = PushConfig.getGeofenceInterval(context, INTERVAL_DEFAULT);
        mCustomInterval = PushConfig.getGeofenceInterval(context, -1);
    }

    @Override
    protected synchronized void stopListen() {
        Logger.dd(TAG, "geofence size:" + GeofenceDataHelper.getInstance().getAllDeoSize());
        Logger.dd(TAG, "stop listen geofence");
        if (isRunning) {
            if (mHandler != null) {
                mHandler.removeMessages(PEROID_TASK_WHAT);
            }
            isRunning = false;
        }
    }


    @Override
    protected void createGeofence(Geofence geofence) {
        Logger.dd(TAG, "Geofence create success, id=" + geofence.geofenceid);
        if (isRunning && mHandler != null){ //如果还未启动，则等refresh方法启动，自带定位，如果已启动，则额外发定位信号
            // 添加防抖，避免短时间内重复定位
            long currentTime = System.currentTimeMillis();
            if (currentTime - lastTryLocateTime < LOCATE_DEBOUNCE_TIME) {
                Logger.dd(TAG, "Skip locate due to debounce, last locate time: " + (currentTime - lastTryLocateTime) + "ms ago");
                return;
            }
            
            // 移除可能已存在的待处理定位消息
            if (mHandler.hasMessages(TRY_LOCATE_WHAT)) {
                Logger.dd(TAG, "Remove pending locate message");
                mHandler.removeMessages(TRY_LOCATE_WHAT);
            }
            
            mHandler.sendEmptyMessage(TRY_LOCATE_WHAT);
            lastTryLocateTime = currentTime;
        }
    }

    @Override
    protected void updateGeofence(Geofence oldGeofence, Geofence newGeofence) {
        if(oldGeofence!=null){
            Logger.dd(TAG, "Geofence update success, id=" + oldGeofence.geofenceid);
        }
        if (isRunning && mHandler != null){ //如果还未启动，则等refresh方法启动，自带定位，如果已启动，则额外发定位信号
            // 添加防抖，避免短时间内重复定位
            long currentTime = System.currentTimeMillis();
            if (currentTime - lastTryLocateTime < LOCATE_DEBOUNCE_TIME) {
                Logger.dd(TAG, "Skip locate due to debounce, last locate time: " + (currentTime - lastTryLocateTime) + "ms ago");
                return;
            }
            
            // 移除可能已存在的待处理定位消息
            if (mHandler.hasMessages(TRY_LOCATE_WHAT)) {
                Logger.dd(TAG, "Remove pending locate message");
                mHandler.removeMessages(TRY_LOCATE_WHAT);
            }
            
            mHandler.sendEmptyMessage(TRY_LOCATE_WHAT);
            lastTryLocateTime = currentTime;
        }
    }

    @Override
    protected void deleteGeofence(Geofence oldGeofence) {
        Logger.dd(TAG, "Geofence delete success, id=" + oldGeofence.geofenceid);
    }

    @Override
    public synchronized void startListen() {
        boolean lbsEnable = JCoreHelper.geoEnable(mContext);
        Logger.dd(TAG, "start listen geofence lbsEnable="+lbsEnable);
        if(!lbsEnable){
            Logger.ww(TAG, "lbs is disable!");
            return;
        }
        if (isRunning) {
            Logger.ii(TAG, "geofence is running!");
            return;
        }

        if (GeofenceDataHelper.getInstance().getAllDeoSize() == 0) {
            Logger.dd(TAG, "No geofence,not need listen");
            return;
        }

        if (mHandler == null) {
            initHanlder();
        }

        schedule(0);    //立即触发定位+刷新周期
        isRunning = true;
    }

    private void initHanlder() {
        try {
            //message消息处理，HandlerThread -> Thread CustomGeofenAction
            HandlerThread handlerThread = new HandlerThread("jg_cgf_thread") {
                @Override
                public void run() {
                    try {
                        super.run();
                    } catch (RuntimeException e) {
                        Logger.e(TAG, "handler thread run e:" + e + "  t=" + Thread.currentThread().getName() + "_" + Thread.currentThread().getId());//TODO
                    }
                }
            };
            handlerThread.start();
            mHandler = new Handler(handlerThread.getLooper()) {
                @SuppressLint("MissingPermission")
                @Override
                public void handleMessage(Message msg) {
                    switch (msg.what) {
                        case PEROID_TASK_WHAT:
                            Logger.d(TAG, "period task tid " + Thread.currentThread().getId());
                            schedule(mInterval);    //此处没有break，因为周期信号比定位信号多一个周期任务
                        case TRY_LOCATE_WHAT:
                            tryLocate();
                            break;
                        case GPS_TIMEOUT_WHAT:
                            removeGPSListener();
                            try {
                                if (provider != null && provider.equals(LocationManager.GPS_PROVIDER)) {
                                    Logger.dd(TAG, "GPS provider time out!");
                                    provider = LocationManager.NETWORK_PROVIDER;
                                    if (mLocationManager.isProviderEnabled(provider)) {
                                        mLocationManager.requestLocationUpdates(provider, 2000, 0, mLocationLister);
                                        mHandler.sendEmptyMessageDelayed(GPS_TIMEOUT_WHAT, GPS_TIME_OUT / 2);
                                        return;
                                    } else {
                                        Logger.dd(TAG, "Network provider is disabled");
                                    }
                                } else {
                                    Logger.dd(TAG, "Network provider time out!");
                                }
                            } catch (Throwable e) {
                                Logger.dd(TAG, "request location error#" + e);
                            }
                            isLocating.set(false);
                            break;
                    }
                }
            };
        } catch (Throwable e) {
            Logger.ww(TAG, "init geofence handler failed:" + e);
        }
    }

    @SuppressLint("MissingPermission")
    private void removeGPSListener() {
        try {
            if (null != mLocationLister) {
                if (null != mLocationManager) {
                    mLocationManager.removeUpdates(mLocationLister);
                } else {
                    Logger.w(TAG, "locationManager is null , do nothing!");
                }
            } else {
                Logger.w(TAG, "Location listener is null , do nothing!");
            }
        } catch (Throwable e) {
            Logger.w(TAG, "remove location listener failed  e:" + e.getMessage());
        }
    }

    private void tryLocate() {
        Logger.d(TAG, "try locate...");
        
        // 更新最后定位时间
        lastTryLocateTime = System.currentTimeMillis();

        if (!GeoLocHelper.isGpsEnable(mContext,mLocationManager)) {
            Logger.dd(TAG, "No enabled provider");
            return;
        }
        Logger.d(TAG,"sdk int:"+Build.VERSION.SDK_INT+",targetSdkVersion:"+mContext.getApplicationInfo().targetSdkVersion);

        if (GeofenceDataHelper.getInstance().getAllDeoSize() <= 0) {
            stopListen();
            return;
        }

        if (isLocating.get()){
            Logger.d(TAG, "isLocating...");
            return;
        }

        fetchLocation();
    }

    private final AtomicBoolean isLocating = new AtomicBoolean();

    @SuppressLint("MissingPermission")
    private void fetchLocation() {
        try {
            if (mLocationManager != null) {
                //获取最近获取的location信息
                Location location = GeoLocHelper.getLatestLocation(mContext,mLocationManager, true);

                if ((System.currentTimeMillis() - (location != null ? location.getTime() : 0)) < GeoLocHelper.DEFAULT_VALID_LBS_TIME) {
                    Logger.dd(TAG, "need not restart gpslocation,the time with last:" + (System.currentTimeMillis() - (location != null ? location.getTime() : 0)));
                    scanGeofence(location);
                    return;
                }

                provider = null;
                if (mLocationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                    provider = LocationManager.GPS_PROVIDER;
                } else if (mLocationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
                    provider = LocationManager.NETWORK_PROVIDER;
                }

                Logger.d(TAG, "provider " + provider);
                if (TextUtils.isEmpty(provider)) {
                    Logger.dd(TAG, "not gps nor network provider,stop scan geofence");
                    return;
                }
                isLocating.set(true);
                mLocationManager.requestLocationUpdates(provider, 2000, 0, mLocationLister);
                mHandler.sendEmptyMessageDelayed(GPS_TIMEOUT_WHAT, GPS_TIME_OUT);
            } else {
                Logger.ww(TAG, "locationManager is null");
            }
        } catch (SecurityException e) {
            Logger.ww(TAG, "No suitable permission when get last known location!");
        } catch (Throwable e) {
            Logger.ww(TAG, "The provider is illegal argument!" + e);
        }
    }

    private void scanGeofence(Location location) {
        Logger.dd(TAG, "current location:" + location);
        if (mHandler != null && mHandler.hasMessages(GPS_TIMEOUT_WHAT)) {
            mHandler.removeMessages(GPS_TIMEOUT_WHAT);
        }
        if (location == null) {
            return;
        }
        if(GeofenceDataHelper.getInstance().getAllDeoSize()<=0){
            return;
        }
        double longitude = location.getLongitude();
        double latitude = location.getLatitude();
        boolean isNeedShortInterval = false;

        LinkedHashMap<String, Geofence> mGeofenMap = GeofenceDataHelper.getInstance().getAllGeo();
        //扫描所有地理围栏
        Iterator<Map.Entry<String, Geofence>> iterator = mGeofenMap.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<String, Geofence> entry = iterator.next();
            Geofence geofence = entry.getValue();
            if (geofence.expiration * 1000 <= System.currentTimeMillis()) {
                Logger.dd(TAG, "Out of date geofence " + geofence.geofenceid);
                iterator.remove();
                GeofenceDataHelper.getInstance().deleteGeofence(geofence);
//                deleteGeofence(geofence);
                continue;
            }

            double distance = Utils.getDistance(longitude, latitude, geofence.longitude, geofence.latitude);
            Logger.dd(TAG, geofence.geofenceid + " distance to center:" + distance);
            String currentStatus;
            if (distance <= geofence.radius) {
                currentStatus = Geofence.GEOFENCE_IN;
            } else {
                currentStatus = Geofence.GEOFENCE_OUT;
            }

            //修改监控周期
            if (Math.abs(distance - geofence.radius) < 1000) {
                isNeedShortInterval = true;
            }

            Logger.d(TAG, "lastStatus:" + geofence.lastGeoStatus + ",currentStatus:" + currentStatus);
            Logger.d(TAG, "geofence status :" + geofence.lastGeoStatus + ",currentStatus:" + currentStatus+ ",geoStatus:" + currentStatus);
            // 非 inside 类型 （in 和 out 类型），如果当前与上次状态一致，则不触发围栏，继续判断下一个
            if (!geofence.status.equals(Geofence.GEOFENCE_INSIDE) && currentStatus.equals(geofence.lastGeoStatus)) {
                //状态没有变化
                continue;
            }

            // inside 类型，如果当前状态不在圈内，则继续判断下一个
            if (geofence.status.equals(Geofence.GEOFENCE_INSIDE) && currentStatus == Geofence.GEOFENCE_OUT) {
                // inside 只判断圈内状态
                continue;
            }

            if (geofence.status.equals(Geofence.GEOFENCE_INSIDE) || // inside 类型则符合，因为上述已经筛选出了圈外的状态
                    (geofence.lastGeoStatus != null && currentStatus.equals(geofence.status))){
                //状态匹配成功
                if (geofenceAllowed(geofence)) {   //判断是否允许
                    updateRepeat(geofence); //更新记录
                    processGeofence(geofence,location);  //处理地理围栏
                    GeoCallbackHelper.onGeofenceRegion(mContext,geofence.toJSONV5().toString(),latitude,longitude);
                    if (!geofence.repeat) {
                        Logger.dd(TAG, "No repeat geofence " + geofence.geofenceid);
                        iterator.remove();
                        GeofenceDataHelper.getInstance().deleteGeofence(geofence);
//                        saveGeofenceToFile();
//                        deleteGeofence(geofence);
                    }
                }
            }

            geofence.lastGeoStatus = currentStatus;
            GeofenceDataHelper.getInstance().updateGeofence(geofence.geofenceid,geofence.toJSONV5(),false);
        }

        //用户未设置过周期才修改时间，否则使用设置的时间
        if (mCustomInterval == -1) {
            int interval = isNeedShortInterval ? INTERVAL_SHORT : INTERVAL_DEFAULT;
            if(mInterval!=interval){
                mInterval = interval;
                Logger.dd(TAG, "need update scan peroid to:"+mInterval);
                schedule(interval);
            }
        }
//        saveGeofenceToFile();
    }

    private void updateRepeat(Geofence geofence){
        long now = System.currentTimeMillis();
        geofence.lastTime = now;
        Date date = new Date(now);
        String day = Utils.getSimpleDateformate("yyyy-DDD").format(date);
        if (day.equals(geofence.lastTimeDay)){
            geofence.dayNum++;
        } else {
            geofence.lastTimeDay = day;
            geofence.dayNum = 1;
        }

        String week = Utils.getSimpleDateformate("yyyy-ww").format(date);
        if (week.equals(geofence.lastTimeWeek)){
            geofence.weekNum++;
        } else {
            geofence.lastTimeWeek = week;
            geofence.weekNum = 1;
        }
    }



    private boolean geofenceAllowed(Geofence geofence){
        if (geofence.lastTime <= 0){
            return true;        //第一次一定允许
        }
        if (!geofence.repeat){
            Logger.dd(TAG, "can't repeat geofence");
            return false;       //非第一次，则首先得是可重复的
        }

        if(geofence.repeatTime <= 0 && geofence.status.equals(Geofence.GEOFENCE_INSIDE)){
            geofence.repeatTime = Geofence.DEFAULT_INSIDE_REPEAT_TIME;
        }
        long now = System.currentTimeMillis();
        if (geofence.repeatTime > 0 && geofence.lastTime > 0){
            if (now < geofence.lastTime + geofence.repeatTime * 1000){
                Logger.dd(TAG, "in " + geofence.repeatTime +"s, can't repeat geofence");
                return false;
            }
        }

        if (geofence.repeatDayNum > 0 && !TextUtils.isEmpty(geofence.lastTimeDay)){
            String day = Utils.getSimpleDateformate("yyyy-DDD").format(new Date(now));
            if (geofence.lastTimeDay.equals(day)){
                if (geofence.dayNum >= geofence.repeatDayNum){
                    Logger.dd(TAG, "today already repeat enough:" + geofence.dayNum +"/" + geofence.repeatDayNum);
                    return false;   //本日次数超过限制
                }
            }
        }

        if (geofence.repeatWeekNum > 0 && !TextUtils.isEmpty(geofence.lastTimeWeek)){
            String week = Utils.getSimpleDateformate("yyyy-ww").format(new Date(now));
            if (geofence.lastTimeWeek.equals(week)){
                if (geofence.weekNum >= geofence.repeatWeekNum){
                    Logger.dd(TAG, "this week already repeat enough:" + geofence.weekNum +"/" + geofence.repeatWeekNum);
                    return false;   //本周次数超过限制
                }
            }
        }
        return true;
    }


    private void schedule(long interval) {
        Logger.dd(TAG, "Scan geofence after " + interval + "ms");
        if (mHandler == null) {
            return;
        }
        if (mHandler.hasMessages(PEROID_TASK_WHAT)) {
            mHandler.removeMessages(PEROID_TASK_WHAT);
        }
        mHandler.sendEmptyMessageDelayed(PEROID_TASK_WHAT, interval);
    }



    @Override
    public void setInterval(long interval) {
        Logger.dd(TAG, "Set geofence interval " + interval);
        mInterval = interval;
        mCustomInterval = interval;
        PushConfig.setGeofenceInterval(mContext, interval);
    }
}
