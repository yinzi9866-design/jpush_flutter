package cn.jpush.android.geo;



import android.content.Context;
import android.text.TextUtils;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.Serializable;

import cn.jpush.android.helper.JCoreHelper;
import cn.jpush.android.helper.Logger;
import cn.jpush.android.message.PushEntity;

public class Geofence implements Serializable {
    private static final long serialVersionUID=2310616383854860780L;

    private static final String TAG = "Geofence";

    public static final int GEOFENCE_TYPE_SHOW_NOTI = 1;
    public static final int GEOFENCE_TYPE_REPORT = 2;
    /**
     * 地理围栏
     *
     * @param context
     */
    //地理围栏
    public static final String KEY_GEOFENCE = "geofence";
    public static final String KEY_GEOFENCE_ID = "geofenceid";
    public static final String KEY_RADIUS = "radius";
    public static final String KEY_STATUS = "status";
    public static final String KEY_REPEAT = "repeat";
    public static final String KEY_EXPIRATION = "expiration";
    public static final String KEY_TYPE = "type";
    public static final String KEY_CENTER = "center";
    public static final String KEY_LON = "lon";
    public static final String KEY_LAT = "lat";
    public static final String GEOFENCE_IN = "in";
    public static final String GEOFENCE_OUT = "out";
    public static final String GEOFENCE_INSIDE = "inside";

    public static final String KEY_NAME = "name";
    public static final String KEY_REPEAT_WEEK_NUM = "repeat_week_num";
    public static final String KEY_REPEAT_DAY_NUM = "repeat_day_num";
    public static final String KEY_REPEAT_TIME = "repeat_time";
    public static final int DEFAULT_INSIDE_REPEAT_TIME = 3600;// inside 类型默认一小时触发一次


    //since 3.1.8 geofence
    public String geofenceid;
    public long radius;
    public String status;
    public boolean repeat;
    public long expiration;
    public double longitude = 200;
    public double latitude = 200;
    public String lastGeoStatus;
    public int geofencetype;

    public String name;
    public String op;
    public int repeatWeekNum;
    public int repeatDayNum;
    public int repeatTime;

    public long lastTime;   //用于判断repeatTime
    public String lastTimeWeek;   //格式是yyyy-ww
    public int weekNum;
    public String lastTimeDay;    //格式是yyyy-DDD
    public int dayNum;


    public PushEntity entity;

    public static Geofence parse(JSONObject geofenceJson){
        //解析地理围栏
        try {
            if (geofenceJson != null) {
                Geofence geofence = new Geofence();
                Logger.d(TAG, "geofence message:" + geofenceJson.toString());
                geofence.op = geofenceJson.optString("op");
                geofence.geofenceid = geofenceJson.optString(KEY_GEOFENCE_ID);
                geofence.name = geofenceJson.optString(KEY_NAME);
                geofence.radius = geofenceJson.optLong(KEY_RADIUS);
                geofence.status = geofenceJson.optString(KEY_STATUS);
                geofence.repeat = geofenceJson.optBoolean(KEY_REPEAT);
                geofence.repeatWeekNum = geofenceJson.optInt(KEY_REPEAT_WEEK_NUM);
                geofence.repeatDayNum = geofenceJson.optInt(KEY_REPEAT_DAY_NUM);
                geofence.repeatTime = geofenceJson.optInt(KEY_REPEAT_TIME);
                geofence.expiration = geofenceJson.optLong(KEY_EXPIRATION);
                geofence.geofencetype = geofenceJson.optInt(KEY_TYPE, GEOFENCE_TYPE_SHOW_NOTI);
                JSONObject center = geofenceJson.optJSONObject(KEY_CENTER);
                if (center != null) {
                    geofence.longitude = center.optDouble(KEY_LON, 200);
                    geofence.latitude = center.optDouble(KEY_LAT, 200);
                }
                return geofence;
            } else {
                Logger.w(TAG, "geofence json is null");
            }
        } catch (Throwable throwable) {

        }
        return null;
    }

    public void update(JSONObject geofenceJson){
        try {
            if (geofenceJson.has(KEY_NAME)){
                name = geofenceJson.optString(KEY_NAME);
            }
            long l = geofenceJson.optLong(KEY_RADIUS, -1);
            if (l > 0){
                radius = l;
            }
            if (geofenceJson.has(KEY_STATUS)){
                status = geofenceJson.optString(KEY_STATUS);
            }
            if (geofenceJson.has(KEY_REPEAT)){
                repeat = geofenceJson.optBoolean(KEY_REPEAT);
                if (repeat){
                    if (geofenceJson.has(KEY_REPEAT_WEEK_NUM)){
                        repeatWeekNum = geofenceJson.optInt(KEY_REPEAT_WEEK_NUM);
                    }
                    if (geofenceJson.has(KEY_REPEAT_DAY_NUM)){
                        repeatDayNum = geofenceJson.optInt(KEY_REPEAT_DAY_NUM);
                    }
                    if (geofenceJson.has(KEY_REPEAT_TIME)){
                        repeatTime = geofenceJson.optInt(KEY_REPEAT_TIME);
                    }
                }
            }
            if (geofenceJson.has(KEY_EXPIRATION)){
                expiration = geofenceJson.optLong(KEY_EXPIRATION);
            }
            JSONObject center = geofenceJson.optJSONObject(KEY_CENTER);
            if (center != null) {
                double lng = center.optDouble(KEY_LON, 200);
                double lat = center.optDouble(KEY_LAT, 200);
                if (lng >= -180 && lng <= 180 && lat >= -90 && lat<= 90){
                    longitude = lng;
                    latitude = lat;
                } else {
                    Logger.w(TAG, "update center failed because value invalid, [" + lat + "," + lng + "]");
                }
            }
        } catch (Throwable e){}
    }

    public void fillRecords(Geofence oldGeofence){
        lastGeoStatus = oldGeofence.lastGeoStatus;
        lastTime = oldGeofence.lastTime;
        lastTimeWeek = oldGeofence.lastTimeWeek;
        lastTimeDay = oldGeofence.lastTimeDay;
        weekNum = oldGeofence.weekNum;
        dayNum = oldGeofence.dayNum;
    }

    public static Geofence toGeofenceV5(Context context, JSONObject jsonObject){
        //解析地理围栏
        try {
            if (jsonObject != null) {
                Geofence geofence = new Geofence();
                Logger.d(TAG, "geofence message:" + jsonObject.toString());
                geofence.op = jsonObject.optString("op");
                geofence.geofenceid = jsonObject.optString(KEY_GEOFENCE_ID);
                geofence.name = jsonObject.optString(KEY_NAME);
                geofence.radius = jsonObject.optLong(KEY_RADIUS);
                geofence.status = jsonObject.optString(KEY_STATUS);
                geofence.repeat = jsonObject.optBoolean(KEY_REPEAT);
                geofence.repeatWeekNum = jsonObject.optInt(KEY_REPEAT_WEEK_NUM);
                geofence.repeatDayNum = jsonObject.optInt(KEY_REPEAT_DAY_NUM);
                geofence.repeatTime = jsonObject.optInt(KEY_REPEAT_TIME);
                geofence.expiration = jsonObject.optLong(KEY_EXPIRATION);
                geofence.geofencetype = jsonObject.optInt(KEY_TYPE, GEOFENCE_TYPE_SHOW_NOTI);
                geofence.longitude = jsonObject.optDouble(KEY_LON, 200);
                geofence.latitude = jsonObject.optDouble(KEY_LAT, 200);
                geofence.lastTime = jsonObject.optLong("lastTime");
                geofence.lastTimeWeek = jsonObject.optString("lastTimeWeek");
                geofence.weekNum = jsonObject.optInt("weekNum");
                geofence.lastTimeDay = jsonObject.optString("lastTimeDay");
                geofence.dayNum = jsonObject.optInt("dayNum");
                geofence.lastGeoStatus = jsonObject.optString("lastGeoStatus");
                String entityJSON = jsonObject.optString("entity");
                if(!TextUtils.isEmpty(entityJSON)){
                    PushEntity pushEntity = PushEntity.parseEntity(entityJSON,context.getPackageName(), JCoreHelper.getAppKey(context),0);
                    geofence.entity = pushEntity;
                }
                return geofence;
            } else {
                Logger.w(TAG, "geofence json is null");
            }
        } catch (Throwable throwable) {

        }
        return null;
    }
    public JSONObject toJSONV5(){
        try {
            JSONObject jsonObject = new JSONObject();
            jsonObject.put("op",op);
            jsonObject.put(KEY_GEOFENCE_ID,geofenceid);
            jsonObject.put(KEY_NAME,name);
            jsonObject.put(KEY_RADIUS,radius);
            jsonObject.put(KEY_STATUS,status);
            jsonObject.put(KEY_REPEAT,repeat);
            jsonObject.put(KEY_REPEAT_WEEK_NUM,repeatWeekNum);
            jsonObject.put(KEY_REPEAT_DAY_NUM,repeatDayNum);
            jsonObject.put(KEY_REPEAT_TIME,repeatTime);
            jsonObject.put(KEY_EXPIRATION,expiration);
            jsonObject.put(KEY_TYPE,geofencetype);
            jsonObject.put(KEY_LON,longitude);
            jsonObject.put(KEY_LAT,latitude);
            jsonObject.put("lastTime",lastTime);
            jsonObject.put("lastTimeWeek",lastTimeWeek);
            jsonObject.put("weekNum",weekNum);
            jsonObject.put("lastTimeDay",lastTimeDay);
            jsonObject.put("dayNum",dayNum);
            jsonObject.put("lastGeoStatus",lastGeoStatus);
            if(entity!=null){
                jsonObject.put("entity",entity.originalMessage);
            }
            return jsonObject;
        } catch (Throwable e) {
//            e.printStackTrace();
        }
        return null;
    }


}
