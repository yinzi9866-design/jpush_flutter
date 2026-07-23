package cn.jpush.android.geo.helper;

import java.nio.ByteBuffer;

import cn.jpush.android.helper.Logger;
import cn.jpush.android.local.JPushResponse;

public class GeoControl extends JPushResponse {
    private static final String TAG = "GeoControl";

    public GeoControl(int cmd, long rid, long requestId, ByteBuffer body) {
        super(cmd, rid, requestId, body);
        parseBody();
    }
    private int type = 0;

    public GeoControl(JPushResponse jPushResponse){
        this(jPushResponse.getCmd(), jPushResponse.getRid(), jPushResponse.rquestId, jPushResponse.getBody());
    }

    @Override
    protected void parseBody() {
        try {
            if(null != body){
                type = body.get();
                Logger.ww(TAG,"control type:"+type);
            }
        } catch (Throwable e) {
            Logger.ww(TAG,"parse geoContorl failed");
        }
    }

    public int getType() {
        return type;
    }


    public String toString() {
        return "[GeoControl] - type:" + this.type +" - " + super.toString();
    }

}
