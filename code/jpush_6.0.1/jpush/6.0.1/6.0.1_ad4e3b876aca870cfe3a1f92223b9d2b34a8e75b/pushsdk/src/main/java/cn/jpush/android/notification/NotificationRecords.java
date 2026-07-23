package cn.jpush.android.notification;

import android.content.Context;
import android.text.TextUtils;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.Iterator;
import java.util.List;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;

import cn.jpush.android.cache.Key;
import cn.jpush.android.cache.Sp;
import cn.jpush.android.helper.JPushReportHelper;
import cn.jpush.android.helper.Logger;
import cn.jpush.android.helper.ReportStateCode;

/**
 * Created by shikk on 2020-05-06 .
 */
public class NotificationRecords {
    private static final String TAG = "NotificationRecords";
    private static final Object lock = new Object();
    private static final int CANCEL_CACHE_TIME = 1000 * 60 * 60 * 24;   //撤销id保留时长1天
    private static final int NOTIFICATION_CACHE_COUNT = 70;  // 通知记录最大个数

    private static final String KEY_TIME = "time";
    private static final String KEY_ID = "id";
    private static final String KEY_TYPE = "type";

    private static volatile Queue<String> msgIdQueue;


    public static boolean isAlreadyCancel(Context context, String messageId, String overrideMessageId, int type) {
        try {
            JSONArray jsonArray = readNotiCancel(context);
            if (jsonArray == null || jsonArray.length() == 0) {
                return false;
            }
            JSONArray newArray = new JSONArray();
            long now = System.currentTimeMillis();
            boolean ret = false;
            for (int i = 0; i < jsonArray.length(); i++) {
                JSONObject json = jsonArray.getJSONObject(i);
                long cancelTime = json.getLong(KEY_TIME);
                int saveType = json.optInt(KEY_TYPE, -1);
                if (now < cancelTime + CANCEL_CACHE_TIME) {
                    newArray.put(json);
                    if (!ret) {  //命中了就不必再检查了
                        String id = json.getString(KEY_ID);
                        if (!TextUtils.isEmpty(messageId) && messageId.equals(id) && (saveType == -1 || type == saveType)) {
                            ret = true;
                            JPushReportHelper.reportMsgResult(messageId, ReportStateCode.RESULT_TYPE_MSG_ALREADY_CANCEL, context);
                            continue;
                        }
                        if (!TextUtils.isEmpty(overrideMessageId) && overrideMessageId.equals(id) && (saveType == -1 || type == saveType)) {
                            ret = true;
                            JPushReportHelper.reportMsgResult(messageId, ReportStateCode.RESULT_TYPE_OVERIDE_MSG_ALREADY_CANCEL, context);
                        }
                    }
                }
            }
            if (newArray.length() != jsonArray.length()) {
                String saveString = newArray.length() > 0 ? newArray.toString() : null;
                Logger.d(TAG, "saveString when check=" + saveString);
                Sp.set(context, Key.NotiCancel().set(saveString));
            }
            return ret;
        } catch (Throwable e) {
            Logger.w(TAG, "isAlreadyCancel e:" + e);
        }
        return false;
    }

    private static JSONArray readNotiCancel(Context context) {
        String spString = Sp.get(context, Key.NotiCancel());
        JSONArray jsonArray = null;
        if (!TextUtils.isEmpty(spString)) {
            try {
                Logger.d(TAG, "read=" + spString);
                jsonArray = new JSONArray(spString);
            } catch (Throwable e) {
                Logger.w(TAG, "read NotiCancel e:" + e);
            }
        }
        return jsonArray != null ? jsonArray : new JSONArray();
    }


    /**
     * 保存取消过的msgId
     */
    public static void saveCancelIds(Context context, List<String> idList,int type) {
        try {
            JSONArray jsonArray = readNotiCancel(context);
            JSONArray newArray = new JSONArray();
            long now = System.currentTimeMillis();

            for (int i = 0; i < jsonArray.length(); i++) {
                JSONObject json = jsonArray.getJSONObject(i);   //找到重复的，更新时间
                String id = json.getString(KEY_ID);
                if (idList != null && idList.remove(id)) {
                    json.put(KEY_TIME, now);
                }

                long cancelTime = json.getLong(KEY_TIME);
                if (now < cancelTime + CANCEL_CACHE_TIME) {      //过滤过期的，只留下有效的
                    newArray.put(json);
                }
            }

            if (idList != null) {
                for (String id : idList) {                      //补上还剩下的
                    JSONObject json = new JSONObject();
                    json.put(KEY_TIME, now);
                    json.put(KEY_ID, id);
                    json.put(KEY_TYPE,type);
                    newArray.put(json);
                }
            }

            String saveString = newArray.length() > 0 ? newArray.toString() : null;
            Logger.d(TAG, "saveString=" + saveString);
            Sp.set(context, Key.NotiCancel().set(saveString));
        } catch (Throwable e) {
            Logger.w(TAG, "save NotiCancel e:" + e);
        }
    }

    private static void initMsgQuene(Context context) {
        if (msgIdQueue == null) {
            synchronized (NotificationRecords.class) {
                if (msgIdQueue == null) {
                    msgIdQueue = new ConcurrentLinkedQueue<String>();
                    String notiShow = Sp.get(context, Key.NotiShow());
                    if (!TextUtils.isEmpty(notiShow)) {
                        String[] split = notiShow.split(",");
                        for (String msgId : split) {
                            if (!TextUtils.isEmpty(msgId)) msgIdQueue.offer(msgId);
                        }
                    }
                }
            }
        }
    }

    // 只要在本地缓存找到了同样的msg_id 则认为是通过极光通道下来的通知
    // 没有找到的话，可能是从缓存被清理了，或者是厂商通道来的，如果清除通知记录里也没有，暂且统计为厂商的msg id
    public static boolean isInHistory(Context context, String messageId) {
        initMsgQuene(context);
        return msgIdQueue.contains(messageId);
    }

    public static void saveNotiHistory(Context context, String messageId) {
        try {
            initMsgQuene(context);
            if (TextUtils.isEmpty(messageId)) {
                return;
            }
            synchronized (lock) {
                if (msgIdQueue.size() >= NOTIFICATION_CACHE_COUNT) {
                    msgIdQueue.poll();
                }
                msgIdQueue.offer(messageId);
                StringBuilder sb = new StringBuilder();
                for (String msgId : msgIdQueue) {
                    sb.append(msgId + ",");
                }
                Sp.set(context, Key.NotiShow().set(sb.toString()));
            }
        } catch (Throwable e) {
            Logger.e(TAG, "saveNotiHistory failed,messageId = " + messageId);
        }

    }
}
