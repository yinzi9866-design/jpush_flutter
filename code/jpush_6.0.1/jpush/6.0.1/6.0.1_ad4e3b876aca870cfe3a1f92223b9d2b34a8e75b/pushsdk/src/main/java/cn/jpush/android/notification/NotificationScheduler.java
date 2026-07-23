package cn.jpush.android.notification;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.text.TextUtils;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.LinkedList;

import cn.jpush.android.cache.Key;
import cn.jpush.android.cache.Sp;
import cn.jpush.android.helper.Logger;
import cn.jpush.android.message.MessageHelper;
import cn.jpush.android.message.PushEntity;
import cn.jpush.android.service.SchedulerReceiver;
import cn.jpush.android.util.DateUtils;

public class NotificationScheduler {
    private static final String TAG = "NotificationScheduler";

    static class Item{
        private long operationTime;
        private boolean showOrDismiss;
        private PushEntity pushEntity;
        private int notifyId;
        private boolean isDelayByInapp;

        public Item(JSONObject json){
            try{
                operationTime = json.getLong("operationTime");
                showOrDismiss = json.optBoolean("showOrDismiss");
                String entityString = json.optString("pushEntity");
                if (!TextUtils.isEmpty(entityString)){
                    pushEntity = PushEntity.parseJSONString(entityString);
                }
                notifyId = json.optInt("notifyId");
            } catch (Throwable e){}
        }

        public Item(long showTime, PushEntity pushEntity, boolean delayByInapp) {
            this.operationTime = showTime;
            this.showOrDismiss = true;
            this.pushEntity = pushEntity;
            this.isDelayByInapp = delayByInapp;
        }

        public Item(long dismissTime, int notifyId){
            this.operationTime = dismissTime;
            this.showOrDismiss = false;
            this.notifyId = notifyId;
        }

        @Override
        public String toString() {
            return "Item{" +
                    "operationTime=" + operationTime +
                    ", showOrDismiss=" + showOrDismiss +
                    ", pushEntity=" + pushEntity +
                    ", notifyId=" + notifyId +
                    ", isDelayByInapp=" + isDelayByInapp +
                    '}';
        }

        public JSONObject toJSON(){
            try {
                JSONObject json = new JSONObject();
                json.put("operationTime", operationTime);
                json.put("showOrDismiss", showOrDismiss);
                if (showOrDismiss){
                    json.put("pushEntity", pushEntity != null ? pushEntity.toJSONString() : null);
                } else {
                    json.put("notifyId", notifyId);
                }
                return json;
            } catch (Throwable e){}
            return null;
        }
    }

    private NotificationScheduler(){}
    private static volatile NotificationScheduler instance;

    public static NotificationScheduler getInstance(){
        if (instance == null){
            synchronized (NotificationScheduler.class){
                if (instance == null){
                    instance = new NotificationScheduler();
                }
            }
        }
        return instance;
    }


    private LinkedList<Item> list;
    private LinkedList<Item> inappDelaySspList;//因为之前有横幅inapp展示，ssp延时展示
    private final Comparator<Item> comparator = new Comparator<Item>() {
        @Override
        public int compare(Item o1, Item o2) {
            return o1.operationTime < o2.operationTime ? -1 : (o1.operationTime == o2.operationTime ? 0 : 1);
        }
    };

    public void read(Context context){
        list = new LinkedList<>();
        if(null == inappDelaySspList){
            inappDelaySspList = new LinkedList<>();
        }
        String spString = Sp.get(context, Key.NotiSchedule());
        if (!TextUtils.isEmpty(spString)){
            try {
                JSONArray array = new JSONArray(spString);
                for (int i = 0; i < array.length(); i++) {
                    list.add(new Item(array.getJSONObject(i)));
                }
            } catch (Throwable e) {
            }
        }
        if(inappDelaySspList.size()>0) {
            //将因横幅inapp展示，导致ssp延时展示的消息，添加到展示列表中
            list.addAll(inappDelaySspList);
            inappDelaySspList.clear();
            Collections.sort(list, comparator);
        }
//        Logger.d(TAG, "read list=" + list);
    }

    public void save(Context context){
        String spString = null;
        if (list != null){
            JSONArray array = new JSONArray();
            for (Item item : list) {
                if(item.isDelayByInapp){
                    //inapp展示导致ssp延时，不进行文件缓存（只有内存缓存）
                    inappDelaySspList.add(item);
                }else {
                    array.put(item.toJSON());
                }
            }
            spString = array.toString();

            Collections.sort(list, comparator);
//        Logger.d(TAG, "save spString=" + spString);
            Sp.set(context, Key.NotiSchedule().set(spString));
        }
    }

//    private static final int TRIGGER_TOLERANCE = 400;   //避免在很短时间内调用Alarm，400毫秒内会触发的任务就作为当下触发了。

    public synchronized void update(Context context, Item newItem){
        read(context);
        LinkedList<Item> newList = new LinkedList<>();
        long now = System.currentTimeMillis();

        boolean needAdd = newItem != null;
        for (Item item : list) {
            if (needAdd && item.operationTime > newItem.operationTime){ //读到的操作时间比本次添加的晚，则先添加本次的
                needAdd = false;
                dealItem(context, newList, now, newItem);
            }
            dealItem(context, newList, now, item);
        }

        if (needAdd){   //如果新项目在最后，则需补充到最后
            dealItem(context, newList, now, newItem);
        }

//        Logger.d(TAG, "all notify tasks:" + newList);
        list = newList;
        save(context);
        if (!newList.isEmpty()){
            schedule(context, newList.getFirst());
        }
    }

    private static void dealItem(Context context, LinkedList<Item> newList, long now, Item item){
        if (item == null){
            return;
        }
        if(item.pushEntity!=null && TextUtils.equals(item.pushEntity.source, MessageHelper.FLAG_SSP)) {
            Logger.d(TAG, "ssp notification message");
            return;
        }
        if (item.operationTime <= now){
            if (item.showOrDismiss){    //处理展示
                if (item.pushEntity!=null && NotificationRecords.isAlreadyCancel(context, item.pushEntity.messageId,item.pushEntity.overrideMessageId,item.pushEntity.msgType)){
                    Logger.d(TAG, "item: "+item+" already cancel");
                    return; //已撤销的，不需要展示，也不需要留记录。
                }
                long endTime = DateUtils.getTime(item.pushEntity.showEndTime);
                int notificationID = NotificationHelper.getNotificationID(item.pushEntity);
                if (endTime <= 0) {
                    //没有下发endTime,只下发beginTime，不处理撤销，只展示
                    Logger.d(TAG, "handleNotification:" + item);
                    NotificationHelper.NotifyAction.handleNotification(context, item.pushEntity);//立即展示
                } else if (endTime <= now) {
                    Logger.d(TAG, "cancelNotification:" + item);
                    NotificationHelper.cancelNotification(context, notificationID); //处理消失
                } else {
                    Logger.d(TAG, "handleNotification:" + item);
                    NotificationHelper.NotifyAction.handleNotification(context, item.pushEntity);//立即展示
                    //记录延时消失
                    newList.add(new Item(endTime, notificationID));
                }
            } else {
                Logger.d(TAG, "cancelNotification:"+item);
                NotificationHelper.cancelNotification(context, item.notifyId); //处理消失
            }
        } else { //维持记录
            newList.add(item);
        }
    }

    private static final int CODE_DELAY_NOTIFY = 1000;

    private void schedule(Context context, Item item){
        try {
            Logger.d(TAG, "schedule item=" + item);
            Intent intent = new Intent(context, SchedulerReceiver.class);
            intent.setAction(SchedulerReceiver.DELAY_NOTIFY);
            PendingIntent pendingIntent = PendingIntent.getBroadcast(context, CODE_DELAY_NOTIFY, intent, 0|PendingIntent.FLAG_IMMUTABLE);
            AlarmManager am = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
            if (am != null){
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT) {
                    //参数2是开始时间、参数3是允许系统延迟的时间
                    am.setWindow(AlarmManager.RTC_WAKEUP, item.operationTime, 300, pendingIntent);
                } else {
                    am.set(AlarmManager.RTC_WAKEUP, item.operationTime, pendingIntent);
                }
                Logger.d(TAG, "setAlarm at=" +DateUtils.getSdf("yyyy-MM-dd HH:mm:ss").format(new Date(item.operationTime)));
            }
        }catch (Throwable e){
            Logger.ww(TAG,"can't trigger alarm cause by exception:"+e);
        }
    }

}
