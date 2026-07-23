package cn.jpush.android.geo.helper;

import android.annotation.SuppressLint;
import android.content.Context;
import android.location.Location;
import android.location.LocationManager;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Message;
import android.text.TextUtils;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.HashMap;

import cn.jpush.android.api.JPushInterface;
import cn.jpush.android.briage.JPushGobal;
import cn.jpush.android.cache.PushConfig;
import cn.jpush.android.helper.JCoreHelper;
import cn.jpush.android.helper.Logger;
import cn.jpush.android.helper.RequestIdGenerator;
import cn.jpush.android.proto.JPushCommands;
import cn.jpush.android.proto.JPushPackageInfoUtils;
import cn.jpush.android.util.Utils;

public class GeofencePullHelper {


    private static final String TAG = "GeofencePullHelper";
    private static final int PEROID_PULL_TASK_WHAT = 1000;
    private static final int TRY_PULl_WHAT = 1001;
    private static final int PEROID_LOC_TASK_WHAT = 1002;
    private final LocationManager mLocationManager;

    private Context mContext;
    private Handler mHandler;
    private HashMap<String,JSONObject> requestMap = new HashMap<>();
    private volatile LastPullState mLastPullState;
    private volatile PullLimit mPullLimit;
    private boolean isSupport = false;// 默认不支持拉取，需要等后台下发 36 命令才会开启拉取


    public GeofencePullHelper(Context context) {
        mContext = context.getApplicationContext();
        mLocationManager = (LocationManager) mContext.getSystemService(Context.LOCATION_SERVICE);
        initHanlder();
        initLastPullState();
        initLimit();

    }
    private void initHanlder() {
        try {
            //message消息处理，HandlerThread -> Thread GeofencePullHelper
            HandlerThread handlerThread = new HandlerThread("jg_gph_thread") {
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
                        case PEROID_PULL_TASK_WHAT:
                            schedulePull(mPullLimit.nextInterval);
                        case TRY_PULl_WHAT:
                            tryPull();
                            break;
                        case PEROID_LOC_TASK_WHAT:
                            // 检测超出公里限制直接请求一次
                            if(checkLocOverLimit()){
                                schedulePull(0);
                            }
                            scheduleLoc(mPullLimit.lbsInterval);
                            break;
                    }
                }
            };
        } catch (Throwable e) {
            Logger.ww(TAG, "init geofence pull handler failed:" + e);
        }
    }

    /**
     * 处理cmd 36 控制是否开启围栏列表请求
     * @param control
     */
    public void geoControll(GeoControl control){
        if(control == null){
            return;
        }
        int type = control.getType();
        Logger.d(TAG, "control pull geo type:"+type);
        if(isSupport^(type==1)){
            isSupport = type == 1;
            PushConfig.setGeofencePullEnable(mContext,isSupport);
            if(isSupport){
                startSchedulePull();
            }else{
                stopSchedulePull();
            }
        }
    }

    public void onLogin(){
        Logger.d(TAG, "onLogin");
        if(!isSupport){
            Logger.dd(TAG, "do not support pull");
            return;
        }
        startSchedulePull();
    }

    public void onTcpDisconnected(){
        Logger.d(TAG, "onTcpDisconnected");
        stopSchedulePull();
    }

    private void startSchedulePull(){
        Logger.dd(TAG, "start schedule geofence pull");
        if(checkTimeOverLimit()||checkLocOverLimit()){
            schedulePull(0);
        }else{
            schedulePull(mPullLimit.nextInterval);
        }
        scheduleLoc(mPullLimit.lbsInterval);
    }

    private void schedulePull(long interval){
        Logger.dd(TAG, "pull geofence after " + interval*1000 + "ms");
        if (mHandler == null) {
            return;
        }
        if (mHandler.hasMessages(PEROID_PULL_TASK_WHAT)) {
            mHandler.removeMessages(PEROID_PULL_TASK_WHAT);
        }
        mHandler.sendEmptyMessageDelayed(PEROID_PULL_TASK_WHAT, interval*1000);
    }

    private void stopSchedulePull(){
        Logger.dd(TAG, "stop schedule geofence pull");
        if (mHandler == null) {
            return;
        }
        if (mHandler.hasMessages(PEROID_PULL_TASK_WHAT)) {
            mHandler.removeMessages(PEROID_PULL_TASK_WHAT);
        }
        if (mHandler.hasMessages(TRY_PULl_WHAT)) {
            mHandler.removeMessages(TRY_PULl_WHAT);
        }
        if (mHandler.hasMessages(PEROID_LOC_TASK_WHAT)) {
            mHandler.removeMessages(PEROID_LOC_TASK_WHAT);
        }
    }

    @SuppressLint("MissingPermission")
    private void tryPull() {
        Logger.dd(TAG, "try pull...");
        //获取最近获取的location信息
        Location location = GeoLocHelper.getLatestLocation(mContext,mLocationManager,false);
        if(location==null){
            Logger.dd(TAG, "stop pull,get loction failed");
            return;
        }
        sendRequest(location.getLatitude(),location.getLongitude());
    }


    /**
     * 发送拉取围栏列表请求
     * @param lat
     * @param lng
     */
    private void sendRequest(double lat,double lng) {
        try{
            JSONObject requestBody = new JSONObject();
            requestBody.put("lat",lat);
            requestBody.put("lng",lng);
            requestBody.put("time",System.currentTimeMillis()/1000);
            long requestId = RequestIdGenerator.generatorRequstId();
            Logger.dd(TAG,"will send report geo request:"+requestBody+",requestid:"+requestId);
            requestMap.put(requestId+"",requestBody);
            byte[] sendBuf = JPushPackageInfoUtils.packageGeoRequestInfo(requestBody.toString());
            JCoreHelper.sendRequest(mContext, JPushGobal.SDK_TYPE, JPushCommands.GeoPull.CMD, JPushCommands.GeoPull.VERSION,requestId,0,sendBuf);
        }catch (Throwable e){
            Logger.dd(TAG,"send report geo request failed:"+e.getMessage());
        }
    }

    /**
     * 拉取消息响应
     * @param geoPullResponse
     */
    public void onPullResponse(long requestId, int code, GeoPullResponse geoPullResponse){
        JSONObject state = requestMap.remove(requestId + "");
        if(code == JPushInterface.ErrorCode.TIMEOUT){
            Logger.dd(TAG,"pull geo is timeout,requestid:"+requestId);
            return;
        }

        if(state == null){
            Logger.dd(TAG,"can not find request from requestid:"+requestId);
            return;
        }

        JSONObject limit = geoPullResponse.getLimit();
        if(limit == null){
            Logger.dd(TAG,"onPullResponse empty pull response");
            return;
        }
        mPullLimit.save(mContext,limit);
        JSONArray geoArray = geoPullResponse.getGeoArray();
        if(geoArray == null){
            geoArray = new JSONArray();
        }

        Logger.dd(TAG,"onPullResponse:"+geoArray);
        // 如果返回的围栏列表为空的，即当前用户不在支持回调型地理围栏拉取
        if(geoArray.length()==0){
            isSupport = false;
            PushConfig.setGeofencePullEnable(mContext,isSupport);
            stopSchedulePull();
        }
        mLastPullState.save(mContext,state);
        GeofenceDataHelper.getInstance().replaceReportGeofences(geoArray);
        // 将拉起回调结果发给用户
        GeoCallbackHelper.onGeofenceReceived(mContext,geoArray!=null?geoArray.toString():"");
    }



    private void scheduleLoc(long interval){
        Logger.dd(TAG, "compile loc after " + interval*1000 + "ms");
        if (mHandler == null) {
            return;
        }
        if (mHandler.hasMessages(PEROID_LOC_TASK_WHAT)) {
            mHandler.removeMessages(PEROID_LOC_TASK_WHAT);
        }
        mHandler.sendEmptyMessageDelayed(PEROID_LOC_TASK_WHAT, interval*1000);
    }

    /**
     * 位置上是否支持拉取
     * @return
     */
    private boolean checkLocOverLimit(){
        Location location = GeoLocHelper.getLatestLocation(mContext, mLocationManager,false);
        if(location!=null){
            double distance = Utils.getDistance(location.getLongitude(), location.getLatitude(), mLastPullState.lng, mLastPullState.lat);
            Logger.d(TAG, "check current distance to last pull distance:" + distance+",lbsKilo:"+mPullLimit.lbsKilo*1000);
            if(distance>mPullLimit.lbsKilo*1000){
                return true;
            }
        }
        Logger.dd(TAG, "loc limit");
        return false;
    }

    /**
     * 时间上是否支持拉取
     * @return
     */
    private boolean checkTimeOverLimit(){
        long currentTime = System.currentTimeMillis()/1000;
        long lastTime = mLastPullState.time;
        Logger.dd(TAG, "lastPullTime:"+lastTime+",currentTime:"+currentTime+",minInterval:"+mPullLimit.interval);
        if(((currentTime-lastTime)<mPullLimit.interval)){
            Logger.dd(TAG, "time limit");
            return false;
        }
        return true;
    }



    /**
     * 初始化上次拉取状态
     */
    private void initLastPullState(){
        mLastPullState = new LastPullState();
        mLastPullState.init(mContext);
    }

    /**
     * 初始化频控参数
     */
    private void initLimit(){
        mPullLimit = new PullLimit();
        mPullLimit.init(mContext);
        isSupport = PushConfig.isGeofencePullEnable(mContext);
    }


    public class LastPullState{
        public long time;
        public double lat;
        public double lng;

        public void init(Context context){
            String json = PushConfig.getGeofenceLastPullState(context);
            if(!TextUtils.isEmpty(json)){
                Logger.d(TAG, "last pull state:"+json);
                try {
                    JSONObject jsonObject = new JSONObject(json);
                    update(jsonObject);

                } catch (JSONException e) {
//                    e.printStackTrace();
                }
            }
        }
        public void update(JSONObject state){
            mLastPullState.lat = state.optDouble("lat",200);
            mLastPullState.lng = state.optDouble("lng",200);
            mLastPullState.time = state.optLong("time",0);
        }

        public void save(Context context,JSONObject state){
            if(state == null){
                return;
            }
            Logger.d(TAG,"saveGeofenceLastPullState:"+state.toString());
            update(state);
            PushConfig.setGeofenceLastPullState(mContext,state.toString());
        }
    }

    public class PullLimit{
        public int interval = 30 * 60;// 最小请求间隔,单位秒
        public int nextInterval = 3 * 60 * 60;// 下一次请求定时器,单位秒
        public int lbsInterval = 15 * 60;// 地理位置触发的最小请求间隔,单位秒
        public int lbsKilo = 20;// 由于地理位置变化触发请求的长度,单位公里

        public void init(Context context){
            String json = PushConfig.getGeofencePullLimit(context);

            if(!TextUtils.isEmpty(json)){
                Logger.d(TAG, "pull limit:"+json);
                try {
                    JSONObject jsonObject = new JSONObject(json);
                    update(jsonObject);
                } catch (Throwable e) {
                }
            }
        }

        private void update(JSONObject limit) {
            mPullLimit.interval = limit.optInt("minInterval",mPullLimit.interval);
            mPullLimit.nextInterval = limit.optInt("nextInterval",mPullLimit.nextInterval);
            mPullLimit.lbsInterval = limit.optInt("minLBSInterval",mPullLimit.lbsInterval);
            mPullLimit.lbsKilo = limit.optInt("minLBSKilo",mPullLimit.lbsKilo);
        }

        public void save(Context context,JSONObject limit) {
            if(limit == null){
                return;
            }
            try {
                update(limit);
                JSONObject jsonObject = new JSONObject();
                updateLimit(limit,jsonObject,"minInterval",mPullLimit.interval);
                updateLimit(limit,jsonObject,"nextInterval",mPullLimit.nextInterval);
                updateLimit(limit,jsonObject,"minLBSInterval",mPullLimit.lbsInterval);
                updateLimit(limit,jsonObject,"minLBSKilo",mPullLimit.lbsKilo);
                PushConfig.setGeofencepullLimit(context,jsonObject.toString());
            }catch (Throwable e){
                Logger.d(TAG,"save limit failed");
            }
        }

        private void updateLimit(JSONObject limit,JSONObject jsonObject,String key,int value) throws JSONException {
            if(limit.has(key)){
                jsonObject.put(key,value);
            }
        }

    }

}
