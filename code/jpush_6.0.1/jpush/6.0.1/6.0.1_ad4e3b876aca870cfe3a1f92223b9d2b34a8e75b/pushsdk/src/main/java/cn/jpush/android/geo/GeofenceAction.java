package cn.jpush.android.geo;

import android.content.Context;
import android.location.Location;
import android.os.Bundle;

import org.json.JSONObject;

import cn.jiguang.api.JCoreManager;
import cn.jiguang.api.ReportCallBack;
import cn.jpush.android.briage.JPushGobal;
import cn.jpush.android.geo.helper.GeofenceDataHelper;
import cn.jpush.android.helper.Logger;
import cn.jpush.android.message.MessageHelper;

public abstract class GeofenceAction {
    private static final String TAG = "GeofenceAction";
    protected Context mContext;

    public GeofenceAction(Context context) {
        mContext = context.getApplicationContext();
        GeofenceDataHelper.getInstance().setOnRefreshCallback(new GeofenceDataHelper.RefreshCallback() {
            @Override
            public void onRefresh(boolean isEmpty) {
                //保存变化
                if (isEmpty) {
                    stopListen();
                } else {
                    startListen();
                }
            }

            @Override
            public void onCreate(Geofence geofence) {
                createGeofence(geofence);
            }

            @Override
            public void onUpdate(Geofence geofence, Geofence oldGeofence) {
                updateGeofence(geofence,oldGeofence);
            }

            @Override
            public void onDelete(Geofence geofence) {
                deleteGeofence(geofence);
            }
        });
    }

    public void startListen() { }

    protected void stopListen() { }

    protected abstract void createGeofence(Geofence geofence);

    protected abstract void updateGeofence(Geofence oldGeofence, Geofence newGeofence);

    protected abstract void deleteGeofence(Geofence oldGeofence);


    public void triggerGeofence(Bundle bundle) {
    }

    public void setInterval(long interval) {
    }

    protected void processGeofence(Geofence geofence, Location location) {
        try {
            if (geofence != null){
                if (geofence.geofencetype == Geofence.GEOFENCE_TYPE_REPORT){
                    reportGeofence(mContext, geofence,location);
                } else if (geofence.entity != null){
                    MessageHelper.processPushEntity(mContext, geofence.entity);
                } else {
                    Logger.w(TAG, "there is no push entity, won't show notification");
                }
            }
        } catch (Throwable e) {
            Logger.ww(TAG, "process geofence error:" + e);
        }
    }

    private void reportGeofence(Context context, Geofence geofence, Location location){
        try {
            Logger.d(TAG, "geofence report id=" + geofence.geofenceid);
            JSONObject json = new JSONObject();
            json.put("geofence_id", geofence.geofenceid);
            if(location!=null){// since v4.2.6
                JSONObject gps = new JSONObject();
                gps.put("lat",location.getLatitude()+"");
                gps.put("lng",location.getLongitude()+"");
                json.put("gps",gps);
            }
            Object o = JCoreManager.onEvent(null, null, 26, null, null, json, "geo_fence");
            if (o instanceof JSONObject){
                JCoreManager.onEvent(context, JPushGobal.SDK_TYPE, 15, null, null, json, new ReportCallBack() {
                    @Override
                    public void onFinish(int i) {
                        Logger.d(TAG, "report with callback:" + i);
                    }
                });
            }
        } catch (Throwable e) {
            Logger.w(TAG, "report geofence error:" + e);
        }
    }



}
