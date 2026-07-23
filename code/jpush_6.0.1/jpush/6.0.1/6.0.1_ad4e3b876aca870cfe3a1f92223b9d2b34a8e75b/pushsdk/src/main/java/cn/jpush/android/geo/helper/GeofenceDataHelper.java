package cn.jpush.android.geo.helper;

import android.content.Context;
import android.text.TextUtils;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.io.FileInputStream;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

import cn.jpush.android.briage.JPushGobal;
import cn.jpush.android.cache.Key;
import cn.jpush.android.cache.PushConfig;
import cn.jpush.android.cache.Sp;
import cn.jpush.android.geo.Geofence;
import cn.jpush.android.helper.Logger;
import cn.jpush.android.message.PushEntity;
import cn.jpush.android.util.FileUtils;
import cn.jpush.android.util.Utils;

public class GeofenceDataHelper {

    private static final String TAG = "GeofenceDataHelper";

    private static final String FILE_NAME_GEOFENCE_V3 = "jpush_geofence_v3";
    private static final String FILE_NAME_GEOFENCE_V4 = "jpush_geofence_v4";
    private static final String FILE_NAME_GEOFENCE_V5 = "jpush_geofence_v5";
    private static final String FILE_NAME_GEOFENCE_V5_REPORT = "jpush_geofence_v5_report";



    protected static final String GPS_PERMISSION = "android.permission.ACCESS_FINE_LOCATION";
    private static final int DEFAULT_MAX_GEOFENCE_NUM = 10;
    protected Context mContext;
    protected int LIMIT_GEOFENCE = 100;
    public static  int LIMIT_GEOFENCE_REPORT = 200;
    private volatile LinkedHashMap<String, Geofence> mShowGeoMap;
    private volatile LinkedHashMap<String, Geofence> mReportGeoMap;

    private  GeofenceDataHelper(){ }

    private static GeofenceDataHelper mGeoDataHelper;
    
    private static final class SingleHolder {
        private static final GeofenceDataHelper single = new GeofenceDataHelper();
    }

    public static GeofenceDataHelper getInstance() {
        return SingleHolder.single;
    }

    public synchronized void init(Context context){
        if(context == null){
            return;
        }
        mContext = context.getApplicationContext();
        LIMIT_GEOFENCE = PushConfig.getGeofenceMaxNum(context, DEFAULT_MAX_GEOFENCE_NUM);
        recoverGeofence(context);
        checkLimit(LIMIT_GEOFENCE);
    }

    /**
     * 从本地读取已保存的围栏列表
     * @param context
     */
    private void recoverGeofence(Context context) {
        boolean needSaveNewShowGeo = false;
        boolean needSaveNewReportGeo = false;
        try {
            // 读取回调类型围栏
            File saveReport = FileUtils.inFiles(context, FILE_NAME_GEOFENCE_V5_REPORT);
            if (saveReport != null && saveReport.exists()){ //新文件在，读取新文件
                mReportGeoMap =loadObjects(context,Geofence.GEOFENCE_TYPE_REPORT);
            }

            // 读取展示类型围栏
            File saveShow = FileUtils.inFiles(context, FILE_NAME_GEOFENCE_V5);
            if (saveShow != null && saveShow.exists()){ //新文件在，读取新文件
                mShowGeoMap =loadObjects(context,Geofence.GEOFENCE_TYPE_SHOW_NOTI);
            } else {    //新文件不在，且属于旧版本升级上来的，需要从旧文件读取
                int oldVer = Sp.get(context, Key.PushVerCode());
                if (oldVer >= 318 && oldVer <= 330){    //318~330期间有这个
                    HashMap<String, PushEntity> map = (LinkedHashMap<String, PushEntity>) FileUtils.readObject(FileUtils.inFiles(context, FILE_NAME_GEOFENCE_V3));
                    if (map != null && !map.isEmpty()){
                        Logger.d(TAG, "old geofences:" + map);
                        LinkedHashMap<String, Geofence> newMap = new LinkedHashMap<>();
                        for (Map.Entry<String, PushEntity> entry : map.entrySet()) {
                            newMap.put(entry.getKey(), toGeofence(entry.getValue()));
                        }
                        if (!newMap.isEmpty()){
                            mShowGeoMap = newMap;
                            needSaveNewShowGeo = true;
                        }
                    }
                }else if(oldVer>330&&oldVer<350){
                    File saveV4 = FileUtils.inFiles(context, FILE_NAME_GEOFENCE_V4);
                    mShowGeoMap = (LinkedHashMap<String, Geofence>) FileUtils.readObject(saveV4);
                    needSaveNewShowGeo = mShowGeoMap!=null && !mShowGeoMap.isEmpty();
                }
            }
            Sp.set(context, Key.PushVerCode().set(JPushGobal.SDK_VERSION_CODE));
        } catch (Throwable e) {
            Logger.dd(TAG, "recover geofence failed:" + e);
        }

        if (mReportGeoMap == null) {
            mReportGeoMap = new LinkedHashMap<>();
        }
        if (mShowGeoMap == null) {
            mShowGeoMap = new LinkedHashMap<>();
        }else{
            // 剥离展示类围栏列表内的回调列表。3.8.0及之前的版本展示和回调类型都是存在一个文件
            Set<Map.Entry<String, Geofence>> entries = mShowGeoMap.entrySet();
            Iterator<Map.Entry<String, Geofence>> iterator = entries.iterator();
            while (iterator.hasNext()) {
                Map.Entry<String, Geofence> next = iterator.next();
                Geofence geofence = next.getValue();
                if (geofence != null && geofence.geofencetype == Geofence.GEOFENCE_TYPE_REPORT){
                    Logger.dd(TAG, "save Geofence " + geofence.geofenceid + "to report!");
                    mReportGeoMap.put(geofence.geofenceid,geofence);
                    iterator.remove();
                    needSaveNewReportGeo = true;
                }
            }
        }

        boolean needSaveReport = checkOutOfDate(Geofence.GEOFENCE_TYPE_REPORT);
        boolean needSaveShow = checkOutOfDate(Geofence.GEOFENCE_TYPE_SHOW_NOTI);

        if(needSaveNewShowGeo || needSaveShow){
            save(Geofence.GEOFENCE_TYPE_SHOW_NOTI);
        }
        if(needSaveNewReportGeo || needSaveReport){
            save(Geofence.GEOFENCE_TYPE_REPORT);
        }
        Logger.dd(TAG, "Recover show geofence size:" + mShowGeoMap.size()+"  report geofence size:"+mReportGeoMap.size());
    }

    /**
     * 检查是否有过期围栏
     * @param type
     * @return 是否有过期
     */
    private boolean checkOutOfDate(int type) {
        LinkedHashMap<String, Geofence> mGeoMap = (type == Geofence.GEOFENCE_TYPE_REPORT ? mReportGeoMap : mShowGeoMap);
        if(mGeoMap==null||mGeoMap.isEmpty()){
            return false;
        }

        Set<Map.Entry<String, Geofence>> entries = mGeoMap.entrySet();
        Iterator<Map.Entry<String, Geofence>> iterator = entries.iterator();
        boolean needSave = false;
        while (iterator.hasNext()) {
            Map.Entry<String, Geofence> next = iterator.next();
            Geofence geofence = next.getValue();
            if (geofence != null && geofence.expiration * 1000 <= System.currentTimeMillis()){
                needSave = true;
                Logger.dd(TAG, "Geofence " + geofence.geofenceid + " is out of date!");
                iterator.remove();
            }
        }
        return  needSave;
    }

    private  LinkedHashMap<String,Geofence> loadObjects(Context context,int type) {
        if (context == null) {
            Logger.w(TAG,"unexcepted , context is null");
            return null;
        }
        LinkedHashMap<String,Geofence> mObjectList = new LinkedHashMap<String, Geofence>();
        FileInputStream inputStream = null;
        try {
            // 回调类型，展示类型分开存储
            File file = FileUtils.inFiles(context, type==Geofence.GEOFENCE_TYPE_REPORT?FILE_NAME_GEOFENCE_V5_REPORT:FILE_NAME_GEOFENCE_V5);
            if(file.exists()){
                String str = FileUtils.read2Str(file);
                if(!TextUtils.isEmpty(str)){
                    JSONObject jsonObject = new JSONObject(str);
                    Iterator<String> keys = jsonObject.keys();
                    while(keys.hasNext()){
                        String key = keys.next();
                        JSONObject geoJSON = jsonObject.getJSONObject(key);
                        Geofence geofence = Geofence.toGeofenceV5(context,geoJSON);
                        if(geofence!=null){
                            mObjectList.put(geofence.geofenceid,geofence);
                        }
                    }
                }
            }
        } catch (Throwable e) {
            Logger.w(TAG,"load objects error:"+e.getMessage());
            //删除无效的文件，避免反序列化失败时一直保留错误数据
        } finally {
            Utils.closeQuietly(inputStream);
        }
        return mObjectList;
    }


    /**
     * 保存围栏到本地
     * @param type 0 保存全部，1 保存展示类围栏，2 保存回调类围栏
     */
    private void save(int type){
        if(type == 0){
            save(Geofence.GEOFENCE_TYPE_REPORT);
            save(Geofence.GEOFENCE_TYPE_SHOW_NOTI);
            return;
        }
        LinkedHashMap<String, Geofence> mGeofenMap;
        String filepath = "";
        if(type == Geofence.GEOFENCE_TYPE_REPORT){
            mGeofenMap = mReportGeoMap;
            filepath = FILE_NAME_GEOFENCE_V5_REPORT;
            Logger.dd(TAG, "save report geofence to file");
        }else{
            mGeofenMap = mShowGeoMap;
            filepath = FILE_NAME_GEOFENCE_V5;
            Logger.dd(TAG, "save show geofence to file");
        }
        if(mGeofenMap==null){
            return;
        }
        try{
            File file = FileUtils.inFiles(mContext, filepath);
            JSONObject jsonObject = new JSONObject();
            Iterator<Map.Entry<String, Geofence>> iterator = mGeofenMap.entrySet().iterator();
            while(iterator.hasNext()){
                Map.Entry<String, Geofence> next = iterator.next();
                String key = next.getKey();
                Geofence value = next.getValue();
                jsonObject.put(key,value.toJSONV5());
            }
            FileUtils.save(file.getAbsolutePath(),jsonObject.toString());
        }catch (Throwable throwable){
            Logger.ww(TAG,"save geo to file error:"+throwable.getMessage());
        }
    }


    /**
     * 获取所有地理围栏
     * @return
     */
    public LinkedHashMap<String,Geofence> getAllGeo( ){
        LinkedHashMap<String,Geofence> map = new LinkedHashMap<>();
        map.putAll(mReportGeoMap);
        map.putAll(mShowGeoMap);
        return map;
    }

    /**
     * 获取地理围栏数量
     * @return
     */
    public int getAllDeoSize( ){
        return mShowGeoMap.size()+mReportGeoMap.size();
    }

    /**
     * 获取展示类型地理围栏
     * @return
     */
    private LinkedHashMap<String,Geofence> getShowGeo( ){
        return mShowGeoMap;

    }

    /**
     * 获取回调类型地理围栏
     * @return
     */
    private LinkedHashMap<String,Geofence> getReportGeo( ){
        return mReportGeoMap;
    }

    /**
     * 根据type返回对应的地理围栏列表
     * @return
     */
    private LinkedHashMap<String,Geofence> getTypeGeo( int type){
        return type == Geofence.GEOFENCE_TYPE_REPORT ? mReportGeoMap : mShowGeoMap;

    }

    /**
     * 根据id删除围栏
     * @param id
     */
    public void deleteGeofence(String id){
        Logger.d(TAG, "will delete geofence=" + id);
        if (TextUtils.isEmpty(id)){
            return;
        }
        Geofence geofenceShow = mShowGeoMap.get(id);
        Geofence geofenceReport = mReportGeoMap.get(id);
        if (geofenceShow != null){
            deleteGeofence(geofenceShow);
        }
        if (geofenceReport!=null){
            deleteGeofence(geofenceReport);
        }
        if(geofenceShow == null && geofenceReport ==null) {
            Logger.d(TAG, "geofence=" + id + " already not exists");
        }
    }

    /**
     * 删除围栏
     * @param geofence
     */
    public void deleteGeofence(Geofence geofence){
        if (geofence!=null && TextUtils.isEmpty(geofence.geofenceid)){
            return;
        }
        int type = geofence.geofencetype;
        String id = geofence.geofenceid;
        LinkedHashMap<String, Geofence> mGeofenMap = getTypeGeo(type);
        Logger.dd(TAG, "Before delete.Current geofence size:" + mGeofenMap.size()+",type:"+type);
        Geofence rmGeofence = mGeofenMap.remove(id);
        if (rmGeofence != null){
            refresh(type);
            if(mRefreshCallback!=null){
                mRefreshCallback.onDelete(geofence);
            }
        } else {
            Logger.d(TAG, "geofence=" + geofence.geofenceid + " already not exists");
        }
    }


    /**
     * 更新地理围栏
     * @param geofenceid
     * @param json
     * @param needCallback 控制是否回调更新状态
     */
    public void updateGeofence(String geofenceid, JSONObject json,boolean needCallback){
        if (TextUtils.isEmpty(geofenceid) || json == null || json.length() == 0){
            return;
        }
        if(json.has(Geofence.KEY_TYPE)){
            updateGeofence(geofenceid,json,json.optInt(Geofence.KEY_TYPE, Geofence.GEOFENCE_TYPE_SHOW_NOTI),needCallback);
        }else{
            // cmd 直接发下来的更新命令不带 type类型，需要在两个type中寻找
            updateGeofence(geofenceid,json,Geofence.GEOFENCE_TYPE_SHOW_NOTI,needCallback);
            updateGeofence(geofenceid,json,Geofence.GEOFENCE_TYPE_REPORT,needCallback);
        }
    }

    private void updateGeofence(String geofenceid, JSONObject json,int type,boolean needCallback){
        LinkedHashMap<String, Geofence> mGeofenMap = getTypeGeo(type);
        Logger.dd(TAG, "Before update.Current geofence size:" + mGeofenMap.size()+",type:"+type);
        Geofence oldGeofence = mGeofenMap.get(geofenceid);
        if (oldGeofence == null){
            Logger.ww(TAG, "can not update geofence because origin one not found");
            return;
        }
        oldGeofence.update(json);
        if (oldGeofence.expiration * 1000 <= System.currentTimeMillis()) {
            //时间已过期需要删除
            mGeofenMap.remove(geofenceid);
            deleteGeofence(oldGeofence);
        } else {
            //更新
            if(needCallback && mRefreshCallback!=null){
                mRefreshCallback.onUpdate(oldGeofence, oldGeofence);
            }
        }
        refresh(type);
    }

    public void addGeofence(Geofence geofence) {

        if (!isGeoFenceValidate(geofence)) {
            return;
        }
        int type = geofence.geofencetype;
        LinkedHashMap<String, Geofence> mGeofenMap = getTypeGeo(type);
        Logger.dd(TAG, "Before add.Current geofence size:" + mGeofenMap.size()+",type:"+type);

        Geofence oldGeofence = mGeofenMap.get(geofence.geofenceid);
        if (oldGeofence != null) {//已经存在相同围栏
            if (geofence.expiration * 1000 <= System.currentTimeMillis()) {
                //时间已过期需要删除
                mGeofenMap.remove(geofence.geofenceid);
                deleteGeofence(oldGeofence);
            } else {
                geofence.fillRecords(oldGeofence);  //将老的历史记录填充给新的
                mGeofenMap.put(geofence.geofenceid, geofence);
                if(mRefreshCallback!=null){
                    mRefreshCallback.onUpdate(oldGeofence, geofence);
                }

            }
        } else {
            if(type==Geofence.GEOFENCE_TYPE_REPORT && mGeofenMap.size()>=LIMIT_GEOFENCE_REPORT){
                Logger.dd(TAG, "Report geofence size limit :" + LIMIT_GEOFENCE_REPORT+",won't add geofence"+geofence.geofenceid);
                return;
            }
            //创建地理围栏
            if (geofence.expiration * 1000 <= System.currentTimeMillis()) {
                //时间已过期不创建
                Logger.dd(TAG, "The geofence " + geofence.geofenceid +
                        " is out of date, will not create!");
                return;
            }
            checkLimit(LIMIT_GEOFENCE - 1);
            mGeofenMap.put(geofence.geofenceid, geofence);
            if(mRefreshCallback!=null){
                mRefreshCallback.onCreate(geofence);
            }
        }
        refresh(type);
    }

    /**
     * 替换所有report类型围栏列表
     * @param geofences
     */
    public void replaceReportGeofences(JSONArray geofences) {
        if(geofences == null){
            return;
        }
        LinkedHashMap<String, Geofence> reportGeoMap = new LinkedHashMap<>();

        try {
            // report 围栏列表最多只能保存 200 条
            for (int i = 0; i < (geofences.length()<=LIMIT_GEOFENCE_REPORT?geofences.length():LIMIT_GEOFENCE_REPORT); i++) {
                Geofence geofence = Geofence.parse(geofences.getJSONObject(i));
                if (geofence == null) {
                    continue;
                }
                
                // 保留旧围栏的历史状态，避免重复触发
                Geofence oldGeofence = mReportGeoMap.get(geofence.geofenceid);
                if (oldGeofence != null) {
                    // 将旧围栏的历史记录填充到新围栏
                    geofence.fillRecords(oldGeofence);
                    Logger.dd(TAG, "Preserve old geofence records for: " + geofence.geofenceid + 
                             ", lastGeoStatus=" + geofence.lastGeoStatus + 
                             ", lastTime=" + geofence.lastTime);
                }
                
                reportGeoMap.put(geofence.geofenceid,geofence);
            }
        }catch (Throwable e){
            Logger.dd(TAG, "Replace report geofences failed:" + e.getMessage());
            return;
        }
        mReportGeoMap = reportGeoMap;
        refresh(Geofence.GEOFENCE_TYPE_REPORT);
        if(mRefreshCallback!=null){
            // 只起到告知作用，不用具体告诉是哪个围栏
            mRefreshCallback.onUpdate(null ,null);
        }
    }

    /**
     * 围栏更新回调类
     */
    public interface RefreshCallback{
        void onRefresh(boolean isEmpty);
        void onCreate(Geofence geofence);
        void onUpdate(Geofence geofence,Geofence oldGeofence);
        void onDelete(Geofence geofence);
    }
    private RefreshCallback mRefreshCallback;
    public void setOnRefreshCallback(RefreshCallback refeshCallback){
        this.mRefreshCallback = refeshCallback;
    }

    private void refresh(int type){
        //保存变化
        save(type);
        if(mRefreshCallback!=null){
            mRefreshCallback.onRefresh(mShowGeoMap.isEmpty() && mReportGeoMap.isEmpty());
        }
    }


    private boolean isGeoFenceValidate(Geofence geofence) {
        if (geofence == null || TextUtils.isEmpty(geofence.geofenceid) || geofence.radius == -1 ||
                geofence.latitude < -90 || geofence.latitude > 90
                || geofence.longitude < -180 || geofence.longitude > 180) {
            Logger.ww(TAG, "The geofence is invalid, won't operate!");
            return false;
        }
        return true;
    }

    private static Geofence toGeofence(PushEntity entity){
        Geofence geo = new Geofence();
        geo.geofenceid = entity.geofenceid;
        geo.radius = entity.radius;
        geo.status = entity.status;
        geo.repeat = entity.repeat;
        geo.expiration = entity.expiration;
        geo.longitude = entity.longitude;
        geo.latitude = entity.latitude;
        geo.lastGeoStatus = entity.lastGeoStatus;
        return geo;
    }

    /**
     * 设置围栏存储个数，只针对展示类围栏
     * @param geofenceNum
     */
    public void setGeofenceNum(int geofenceNum) {
        PushConfig.setGeofenceMaxNum(mContext, geofenceNum);
        LIMIT_GEOFENCE = geofenceNum;
        checkLimit(LIMIT_GEOFENCE);
    }

    /**
     * 检查是否超过存储期限，只针对展示地理围栏
     * @param limit
     */
    private void checkLimit(int limit) {
        int count = mShowGeoMap.size();
        if (count > limit) {
            Logger.dd(TAG, "ShowGeofence count= "+ count + ",limit=" + limit + ",need remove earliest");

            Iterator<Geofence> it = mShowGeoMap.values().iterator();
            while (it.hasNext() && count > limit){
                Geofence geofence = it.next();
                if (geofence != null){
                    deleteGeofence(geofence);
                }
                it.remove();
                count--;
            }
        }
    }


}
