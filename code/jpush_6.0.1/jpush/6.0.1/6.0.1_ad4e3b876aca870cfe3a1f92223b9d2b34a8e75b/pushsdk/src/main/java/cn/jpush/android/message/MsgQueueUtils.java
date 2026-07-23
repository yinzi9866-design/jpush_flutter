package cn.jpush.android.message;


import android.content.Context;
import android.text.TextUtils;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;

import cn.jpush.android.helper.Logger;
import cn.jpush.android.util.FileUtils;
import cn.jpush.android.util.Utils;

/**
 * Push message fiter
 */
public class MsgQueueUtils {
    private static final String TAG="MsgQueueUtils";
    /**
     * cache file name
     * */
    public static final String MSG_QUEUE_FILE = "msg_queue_v350";

    //文件限制 - push message 条数
    private static final int MAX_SP_MSG_SIZE = 50;

    //内存限制-push message条数
    private static final int MAX_CACHED_MSG = 200;

    private static Queue<EntityKey> lastMsgQueue = null;


    private static synchronized  void saveObjects(Context context, String key, ArrayList<EntityKey> mObjectList) {
        Logger.v(TAG,"Action - saveObjects");
        if(context == null) {
            Logger.w(TAG,"unexcepted , context is null");
            return;
        }
        if (mObjectList == null) {
            Logger.w(TAG,"mObjectList is null");
            return;
        }
        try {
            File file = new File(context.getFilesDir(), key);
            JSONArray jsonArray = new JSONArray();
            for (int i = 0; i < mObjectList.size(); i++) {
                EntityKey entityKey = mObjectList.get(i);
                jsonArray.put(entityKey.toJson());
            }
            FileUtils.save(file.getAbsolutePath(),jsonArray.toString());
        } catch (Throwable e) {
            Logger.ww(TAG,"save Objects  error:"+e.getMessage());
        }
    }
    //TODO:: 多线程调用时removeObject/loadObjects 此处是有隐患的可能会导致数据丢失的问题.
    public static synchronized void removeObject(Context context, String key) {
        if (context == null) {
            Logger.w(TAG,"unexcepted , context is null");
            return;
        }
        File dirFiles = context.getFilesDir();
        if (dirFiles == null){
            Logger.w(TAG, "can't get files dir");
            return;
        }
        File f = new File(dirFiles, key);
        if (f.exists()) {
            f.delete();
        }
    }

    private static synchronized  ArrayList<EntityKey> loadObjects(Context context, String key) {
        if (context == null) {
            Logger.w(TAG,"unexcepted , context is null");
            return null;
        }
        ArrayList<EntityKey> mObjectList = new ArrayList<EntityKey>();
        FileInputStream inputStream = null;
        try {
            File file = new File(context.getFilesDir(), key);
            if(file.exists()){
                String str = FileUtils.read2Str(file);
                if (!TextUtils.isEmpty(str)) {
//                    inputStream = new FileInputStream(file);
//                    byte[] bytes = Utils.readAvailable(inputStream);
                    JSONArray jsonArray = new JSONArray(str);
                    if (jsonArray != null) {
                        for (int i = 0; i < jsonArray.length(); i++) {
                            JSONObject jsonObject = jsonArray.getJSONObject(i);
                            EntityKey entityKey = EntityKey.parseEntityKey(jsonObject);
                            mObjectList.add(entityKey);
                        }
                    }
                }
            }
        } catch (Throwable e) {
            Logger.w(TAG,"load objects error:"+e.getMessage());
            //删除无效的文件，避免反序列化失败时一直保留错误数据
            removeObject(context,key);
        } finally {
            Utils.closeQuietly(inputStream);
        }
        return mObjectList;
    }
    /**
     * 判断是否是重复下发的message
     * @param context
     * @param entityKey  下发消息key值
     * */
    public static boolean isDuplicatedMsg(Context context, EntityKey entityKey){
        if(lastMsgQueue==null){
            lastMsgQueue = new ConcurrentLinkedQueue<EntityKey>();
            try{
                ArrayList<EntityKey> loadObjects= loadObjects(context,MSG_QUEUE_FILE);
                if(loadObjects!=null&&!loadObjects.isEmpty()){
                    for (EntityKey object:loadObjects){
                        lastMsgQueue.offer(object);
                    }
                }
            }catch (Exception e){
                Logger.ww(TAG,"init lastMsgQueue failed:"+e.getMessage());
            }
        }
        if(context == null){
            Logger.ww(TAG,"#unexcepted - context was null");
            return false;
        }
        if(entityKey == null){
            Logger.ww(TAG,"#unexcepted - entityKey was null");
        }
        if (lastMsgQueue.contains(entityKey)) {
            Logger.e(TAG, "Duplicated msg. Give up processing - " + entityKey);
            return true;
        } else {
            if (lastMsgQueue.size() >= MAX_CACHED_MSG) {
                lastMsgQueue.poll();
            }
            lastMsgQueue.offer(entityKey);
            try{
                ArrayList<EntityKey> loadObjects = loadObjects(context,MSG_QUEUE_FILE);
                if(loadObjects==null){
                    loadObjects = new ArrayList<EntityKey>();
                }
                if(loadObjects.size()>= MAX_SP_MSG_SIZE){
                    loadObjects.remove(0);
                }
                loadObjects.add(entityKey);
                saveObjects(context,MSG_QUEUE_FILE,loadObjects);
            }catch (Exception e){
                Logger.ww(TAG,"msg save in sp failed:"+e.getMessage());
            }
        }
        return false;
    }
}
