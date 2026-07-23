package cn.jpush.android.geo;

import android.content.Context;
import android.os.Bundle;
import android.text.TextUtils;

import org.json.JSONObject;

import cn.jiguang.internal.JConstants;
import cn.jpush.android.geo.helper.GeoControl;
import cn.jpush.android.geo.helper.GeoPullResponse;
import cn.jpush.android.geo.helper.GeofenceDataHelper;
import cn.jpush.android.geo.helper.GeofencePullHelper;
import cn.jpush.android.helper.Logger;
import cn.jpush.android.util.Utils;


public class GeofenceManager {
    private static final String TAG = "GeofenceManager";
//    private static GeofenceManager mGeoManger;
//    private static final Object lock = new Object();
    private GeofenceAction mGeofenAction;
    private GeofencePullHelper mGeofencePullHelper;

    private GeofenceManager() {
        init();
    }

    private static final class SingleHolder {
        private static final GeofenceManager single = new GeofenceManager();
    }

    public static GeofenceManager getInstance() {
        return SingleHolder.single;
    }

    private void init() {
//        if (context == null) {
//            Logger.dd(TAG, "context is null,init failed");
//            return;
//        }
        Context context= Utils.getAppContext();
        GeofenceDataHelper.getInstance().init(context);
        mGeofenAction = new CustomGeofenAction(context);
        mGeofencePullHelper = new GeofencePullHelper(context);
    }

    public void start() {
        mGeofenAction.startListen();
    }

    public void stop() {
        mGeofenAction.stopListen();
    }

    public void recvGeofence(Geofence geofence) {
        Logger.dd(TAG, "recv geofence...");
        GeofenceDataHelper.getInstance().addGeofence(geofence);
    }

    public void triggerGeofence(Bundle bundle) {
        Logger.d(TAG, "geofence trigger...");
        mGeofenAction.triggerGeofence(bundle);
    }

    public void dealCtrl(JSONObject ctrlJson){
        try{
            JSONObject content = ctrlJson.getJSONObject("content");
            if (content != null && content.length() > 0){
                String op = content.optString("op");
                String geofenceid = content.optString(Geofence.KEY_GEOFENCE_ID);
                if (TextUtils.isEmpty(op) || TextUtils.isEmpty(geofenceid)){
                    Logger.w(TAG, "json error: required key not found");
                    return;
                }
                switch (op){
                    case "add": //先生成完整的数据
                        Geofence geofence = Geofence.parse(content);
                        GeofenceDataHelper.getInstance().addGeofence(geofence);
                        break;
                    case "upd": //直接传json
                        GeofenceDataHelper.getInstance().updateGeofence(geofenceid,content,true);
                        break;
                    case "del":
                        GeofenceDataHelper.getInstance().deleteGeofence(geofenceid);
                        break;
                    default:
                        Logger.w(TAG, "operation " + op + " not supported");
                        break;
                }
            }
        } catch (Throwable e){
            Logger.w(TAG, "json error:" + e);
        }
    }


    public void setGeoScanInterval(long interval) {
        mGeofenAction.setInterval(interval);
    }

    public void setGeofenceNum(int geofenceNum) {
        GeofenceDataHelper.getInstance().setGeofenceNum(geofenceNum);
    }

    public void deleteGeofence(String geofenceid){
        GeofenceDataHelper.getInstance().deleteGeofence(geofenceid);
    }

    public void onLogin(){
        mGeofencePullHelper.onLogin();
    }

    public void onTcpDisconnected(){
        mGeofencePullHelper.onTcpDisconnected();
    }

    public void geoControl(GeoControl geoControl){
        mGeofencePullHelper.geoControll(geoControl);
    }

    public void onPullResponse(long requestId, int code, GeoPullResponse geoPullResponse){
        mGeofencePullHelper.onPullResponse(requestId,code,geoPullResponse);
    }
}
