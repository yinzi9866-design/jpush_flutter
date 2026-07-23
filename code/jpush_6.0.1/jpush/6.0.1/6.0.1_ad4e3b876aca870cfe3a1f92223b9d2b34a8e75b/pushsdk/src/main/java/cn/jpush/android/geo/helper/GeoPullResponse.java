package cn.jpush.android.geo.helper;

import android.text.TextUtils;

import org.json.JSONArray;
import org.json.JSONObject;

import java.nio.ByteBuffer;

import cn.jpush.android.briage.JPushGobal;
import cn.jpush.android.helper.Logger;
import cn.jpush.android.local.JPushResponse;


public class GeoPullResponse extends JPushResponse {


    private static final String TAG = "GeoPullResponse";

    public GeoPullResponse(int cmd, long rid, long requestId, ByteBuffer body) {
        super(cmd, rid, requestId, body);
        parseBody();
    }

    public GeoPullResponse(JPushResponse jPushResponse){
        this(jPushResponse.getCmd(),jPushResponse.getRid(),jPushResponse.rquestId,jPushResponse.getBody());
    }

    private int code = -1;
    private JSONObject limit;
    private JSONArray geoArray;

    @Override
    protected void parseBody() {
        try {
            if(null == body) {
                Logger.ww(TAG,"geo pull response empty");
                return;
            }
            this.code = body.getShort();
            if(this.code != 0){
                Logger.ww(TAG,"geo pull response error code :"+code);
                return;
            }
            short len = body.getShort();
            byte[] bytes = new byte[len];
            body.get(bytes);
            String content = new String(bytes, JPushGobal.ENCODING_UTF_8);
            Logger.d(TAG, "receive content："+content);
            if(!TextUtils.isEmpty(content)){
                JSONObject resBody = new JSONObject(content);
                geoArray = resBody.getJSONArray("geofence");
                resBody.remove("geofence");
                limit = resBody;
            }

        } catch (Throwable e) {
            Logger.ww(TAG,"parse geo pull response failed");
        }
    }

    public JSONObject getLimit() {
        return this.limit;
    }
    public JSONArray getGeoArray() {
        return this.geoArray;
    }

    @Override
    public String toString() {
        return "[GeoPullResponse] - limit:" + this.limit+" - geoArray:"+ this.geoArray
                + " - " + super.toString();
    }
}
