package cn.jpush.android.thirdpush;

import android.content.Context;
import android.text.TextUtils;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

import cn.jpush.android.briage.JPushGobal;
import cn.jpush.android.cache.Key;
import cn.jpush.android.cache.Sp;
import cn.jpush.android.helper.JCoreHelper;
import cn.jpush.android.helper.JPushReportHelper;
import cn.jpush.android.helper.Logger;
import cn.jpush.android.helper.ReportStateCode;
import cn.jpush.android.helper.RequestIdGenerator;
import cn.jpush.android.local.JPushConstants;
import cn.jpush.android.proto.JPushCommands;
import cn.jpush.android.proto.JPushPackageInfoUtils;

/**
 * 更新三方平台的rid
 */
public class PluginPlatformRidUpdate {
    private static final String TAG = "PluginPlatformRidUpdate";
    private Map<Byte, PluginPlatformRegIDBean> regIDBeanMap = new HashMap<Byte, PluginPlatformRegIDBean>();
    private Map<Byte, HashMap<String, Boolean>> regIDCache = new HashMap<Byte, HashMap<String, Boolean>>();
    private Map<Byte, String> regIDReportResultMap = new HashMap<Byte, String>();
    private static volatile PluginPlatformRidUpdate mInstance;
    private static final int RETRY_LIMIT_COUNT = 3;

    private PluginPlatformRidUpdate() {
    }

    public static PluginPlatformRidUpdate getInstance() {
        if (mInstance == null) {
            synchronized (PluginPlatformRidUpdate.class) {
                if (mInstance == null) {
                    mInstance = new PluginPlatformRidUpdate();
                }
            }
        }
        return mInstance;
    }

    private class PluginPlatformRegIDBean {
        public byte pluginPlatformType;
        public String regid;
        public long rid;
        public byte[] sendData;
        public int retryCount;

        public PluginPlatformRegIDBean(byte pluginPlatformType, String regid, long rid, byte[] sendData) {
            this.pluginPlatformType = pluginPlatformType;
            this.regid = regid;
            this.rid = rid;
            this.sendData = sendData;
            this.retryCount = 0;
        }

        @Override
        public String toString() {
            return "PluginPlatformRegIDBean{" +
                    "pluginPlatformType=" + pluginPlatformType +
                    ", regid='" + regid + '\'' +
                    ", rid=" + rid +
                    ", retryCount=" + retryCount +
                    '}';
        }
    }

    public void reUploadToken(Context context) {
        try {
            Logger.d(TAG, "reUploadToken cache size="+regIDCache.size()+" map="+regIDCache);
            if (!regIDCache.isEmpty()) {
                for (Map.Entry<Byte, HashMap<String, Boolean>> map : regIDCache.entrySet()) {
                    Byte platform = map.getKey();
                    HashMap<String, Boolean> value = map.getValue();
                    for (Map.Entry<String, Boolean> data : value.entrySet()) {
                        String regID = data.getKey();
                        Boolean unBindToken = data.getValue();
                        Logger.d(TAG, "reUploadToken platform="+platform+" regID="+regID+" unBindToken="+unBindToken);
                        handleUpdateRegIdRequest(context,platform,regID,unBindToken);
                    }
                }
            }
        }catch (Throwable throwable){

        }
    }

    public synchronized void handleUpdateRegIdRequest(final Context context, byte romtype, String regId, boolean unBindToken) {
        if (romtype != ThirdPushManager.PLATFORM_UNKNOW) {
            if (!JPushConstants.isTcpConnected()) {
                HashMap<String, Boolean> data = new HashMap<>();
                data.put(regId, unBindToken);
                regIDCache.put(romtype, data);
                JPushReportHelper.reportMsgResult("99999363732041973", ReportStateCode.RESULT_TYPE_TCP_DISCONNECT, context);
                Logger.d(TAG, "tcp disconnected,cache data="+regIDCache);
                Logger.d(TAG, "tcp disconnected,cache size="+regIDCache.size());
                return;
            }
            if(regIDBeanMap.containsKey(romtype)){
                if(TextUtils.equals(regIDBeanMap.get(romtype).regid,regId)){
                    Logger.d(TAG,"same regid request, drop it");
                    return;
                }
            }
            if(regIDReportResultMap.containsKey(romtype)&& (TextUtils.equals(regIDReportResultMap.get(romtype),regId))){
                Logger.ke(TAG,"rom is "+romtype + " regId had report success,not need report again");
                return;
            }
            sendRidRequst(context, romtype, regId,unBindToken);
        } else {
            Logger.w(TAG, "unknown plugin platform type");
        }
    }

    private void sendRidRequst(Context context, byte pluginPlatformType, String regid,boolean unBindToken) {
        long rid = RequestIdGenerator.generatorRequstId();
        Logger.v(TAG, "sendRidRequst regid:" + regid + ",rid:" + rid + ",whichPlatform:"+pluginPlatformType+" unBindToken:"+unBindToken);
        byte[] bytes = JPushPackageInfoUtils.packageUpdatePluginPlatformRegID(regid ,pluginPlatformType,unBindToken);
        PluginPlatformRegIDBean platformRegIDBean = new PluginPlatformRegIDBean(pluginPlatformType, regid, rid, bytes);
        regIDBeanMap.put(pluginPlatformType,platformRegIDBean);
        sendData(context,platformRegIDBean);
    }

    /**
     * 做成同步发送请求
     * */
    private synchronized void sendData(Context context, PluginPlatformRegIDBean regIDBean){
        JCoreHelper.sendRequest(context, JPushGobal.SDK_TYPE, JPushCommands.RefreshPluginPlatformRegID.CMD,JPushCommands.RefreshPluginPlatformRegID.VERSION,regIDBean.rid,10*1000,regIDBean.sendData);
    }
    /**
     * 收到userctrl的response
     *
     * @param context
     * @param rid
     */
    public void onUpdateRidFailed(Context context, long rid, int errorCode) {
        PluginPlatformRegIDBean platBeanByRid = getPlatBeanByRid(rid);
        Logger.ki(TAG, "onUpdateRidFailed rid:" + rid + ",errorCode:" + errorCode + " ,pluginPlatformRegIDBean:" + platBeanByRid);
        if(platBeanByRid!=null){
            if(platBeanByRid.retryCount<RETRY_LIMIT_COUNT){
                platBeanByRid.retryCount++;
                sendData(context,platBeanByRid);
            }else{
                Logger.d(TAG,"updateRegId failed");
                //清除缓存，等待下次触发上报
                regIDBeanMap.remove(platBeanByRid.pluginPlatformType);
            }
        }
    }
    private PluginPlatformRegIDBean getPlatBeanByRid(long rid){
        Set<Map.Entry<Byte, PluginPlatformRegIDBean>> entries = regIDBeanMap.entrySet();
        for (Map.Entry<Byte,PluginPlatformRegIDBean> entry:entries) {
            if(entry.getValue().rid==rid){
                return entry.getValue();
            }
        }
        Logger.d(TAG,"can not find uploadBean by rid");
        return null;
    }

    /**
     * 收到UpdateRid的response
     *
     * @param context
     * @param rid
     */
    public void onUpdateRidSuccess(Context context, long rid) {
        PluginPlatformRegIDBean platBeanByRid = getPlatBeanByRid(rid);
        Logger.ki(TAG, "onUpdateRidSuccess rid:" + rid + " ,pluginPlatformRegIDBean:" + platBeanByRid);
        if (platBeanByRid != null) {
            Sp.set(context,Key.ThirdPush_RegID(platBeanByRid.pluginPlatformType).set(platBeanByRid.regid));
            Sp.set(context,Key.ThirdPush_RegUpload(platBeanByRid.pluginPlatformType).set(true));
            ThirdPushManager.getInstance().updatePlatformsOnServiceProcess(context,platBeanByRid.pluginPlatformType);
            //清除缓存，等待下次触发上报
            regIDBeanMap.remove(platBeanByRid.pluginPlatformType);
            regIDCache.remove(platBeanByRid.pluginPlatformType);
            regIDReportResultMap.put(platBeanByRid.pluginPlatformType,platBeanByRid.regid);
            ThirdPushManager.getInstance().callBackTokenToUser(context,platBeanByRid.pluginPlatformType,platBeanByRid.regid);
        }
    }

    public void onUpdateRidTimeout(Context context, long rid) {
        PluginPlatformRegIDBean platBeanByRid = getPlatBeanByRid(rid);
        Logger.ki(TAG, "onUpdateRidTimeout rid:" + rid + " ,pluginPlatformRegIDBean:" + platBeanByRid);
        if(platBeanByRid!=null){
            if(platBeanByRid.retryCount<RETRY_LIMIT_COUNT){
                platBeanByRid.retryCount++;
                sendData(context,platBeanByRid);
            }else{
                Logger.d(TAG,"updateRegId failed by timeout");
                //清除缓存，等待下次触发上报
                regIDBeanMap.remove(platBeanByRid.pluginPlatformType);
            }
        }
    }
}
