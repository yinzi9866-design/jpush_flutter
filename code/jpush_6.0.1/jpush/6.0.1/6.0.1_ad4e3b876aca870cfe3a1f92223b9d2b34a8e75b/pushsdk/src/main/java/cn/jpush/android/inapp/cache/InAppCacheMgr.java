package cn.jpush.android.inapp.cache;

import android.content.Context;
import android.text.TextUtils;

import org.json.JSONArray;

import java.io.File;
import java.io.FileInputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

import cn.jpush.android.briage.JPushActionConstants;
import cn.jpush.android.helper.JPushReportHelper;
import cn.jpush.android.helper.Logger;
import cn.jpush.android.helper.ReportStateCode;
import cn.jpush.android.inapp.helper.InAppConstants;
import cn.jpush.android.inapp.warpper.BaseInAppWrapper;
import cn.jpush.android.message.PushEntity;
import cn.jpush.android.util.FileUtils;
import cn.jpush.android.util.Utils;

public class InAppCacheMgr {

    private static final String TAG = "InAppCacheMgr";

    private static final String NOTIFY_INAPP_FILE = "notify_inapp_data";
    private static final String INAPP_FILE = "inapp_data";

    private static List<PushEntity> mNotifyInAppList = new LinkedList<>();//通知in app缓存数据
    private static List<PushEntity> mInAppList = new LinkedList<>();//通知in app缓存数据

    private static final int DEFAULT_MAX_CACHE_NUMB = 10;//默认最大转in app条数
    private static int gServerMaxCacheNumb = DEFAULT_MAX_CACHE_NUMB;
    private Context mContext;

    private InAppCacheMgr() {
    }

    private static final class SingleHolder {
        private static final InAppCacheMgr single = new InAppCacheMgr();
    }

    public static InAppCacheMgr getInstance() {
        return SingleHolder.single;
    }

    private static boolean isNotifyInApp(int type) {
        return BaseInAppWrapper.NOTIFICATION_TO_IN_APP == type;
    }

    private static List<PushEntity> getList(int type) {
        return isNotifyInApp(type) ? mNotifyInAppList : mInAppList;
    }

    private static String getFileName(int type) {
        return isNotifyInApp(type) ? NOTIFY_INAPP_FILE : INAPP_FILE;
    }


    public void init(Context context) {
        mContext = context;
        initData(mNotifyInAppList, NOTIFY_INAPP_FILE, true);
        initData(mInAppList, INAPP_FILE, true);
    }

    private void initData(List<PushEntity> list, String fileName, boolean isForceUpdate) {
        if (isForceUpdate) {
            list.clear();
        }
        loadObjects(fileName, list);
        sortPriorityAndTime(list);
    }

    private void checkList(boolean isForceUpdate) {
        if (mInAppList.size() == 0 || isForceUpdate) {
            initData(mInAppList, INAPP_FILE, isForceUpdate);
        }
        if (mNotifyInAppList.size() == 0 || isForceUpdate) {
            initData(mNotifyInAppList, NOTIFY_INAPP_FILE, isForceUpdate);
        }
    }

    public PushEntity getMessageById(String msgId) {
        Logger.d(TAG, "deleteMessage msgID=" + msgId);
        for (PushEntity item : mNotifyInAppList) {
            if (item.messageId.equals(msgId)) {
                return item;
            }
        }
        for (PushEntity item : mInAppList) {
            if (item.messageId.equals(msgId)) {
                return item;
            }
        }
        return null;
    }
    public void saveMessage(PushEntity message) {
        if (null == message) {
            return;
        }
        int type = message.inAppType;
        gServerMaxCacheNumb = message.notifyInAppCacheNumb > 0 ? message.notifyInAppCacheNumb : DEFAULT_MAX_CACHE_NUMB;
        saveMessage(getList(type), message, getFileName(type));
    }

    private void saveMessage(List<PushEntity> list, PushEntity pushEntity, String fileName) {
        if (containMessage(pushEntity, list)) {
            Logger.d(TAG, "the notify message cache already, messageId: " + pushEntity.messageId);
            return;
        }
        checkMaxCacheNumb(list);
        list.add(pushEntity);
        sortPriorityAndTime(list);
        saveObjects(fileName,list);
    }

    private void checkMaxCacheNumb(List<PushEntity> list) {
        if (list.size() >= gServerMaxCacheNumb) {
            sortTime(list);
            int idx = list.size();
            while (idx >= gServerMaxCacheNumb) {
                PushEntity entity = list.get(0);
                list.remove(0);
                FileUtils.deleteFile(mContext, entity.messageId);
                report(entity,true);
                idx = list.size();
            }
            sortPriorityAndTime(list);
        }
    }

    private void sortTime(List<PushEntity> list) {
        if (list == null || list.size() <= 1) {
            return;
        }
        //对数据进行排序，按接收消息时间：时间从低到高，也就是最新排在后面，老的排前面
        Collections.sort(list, new Comparator<PushEntity>() {
            @Override
            public int compare(PushEntity o1, PushEntity o2) {
                long b = o1.msgTime - o2.msgTime;
                return b > 0 ? 1 : -1;
            }
        });
    }

    private void sortPriorityAndTime(List<PushEntity> list) {
        //对数据进行排序，优先判断：优先级从高到低，然后再判断接收消息时间：时间从高到低，也就是最新排在前面
        if (list == null || list.size() <= 1) {
            return;
        }
        Collections.sort(list, new Comparator<PushEntity>() {
            @Override
            public int compare(PushEntity o1, PushEntity o2) {
                int a = o1.inAppPriority - o2.inAppPriority;
                if (a != 0) {
                    return a > 0 ? -1 : 1;
                }
                long b = o1.msgTime - o2.msgTime;
                return b > 0 ? -1 : 1;
            }
        });
    }

    private boolean containMessage(PushEntity entity, List<PushEntity> list) {
        if (list.size() <= 0)
            return false;
        if (null == entity)
            return true;

        for (PushEntity item : list) {
            if (item.messageId.equals(entity.messageId))
                return true;
        }

        return false;
    }

    public synchronized int getCacheSize() {
        return mNotifyInAppList.size() + mInAppList.size();
    }

    private List<Integer> mCacheShowedMessage = new ArrayList<>();


    public void updateShowMessage() {
        mCacheShowedMessage.clear();
    }

    public List<PushEntity> getNotifyInApp(int msgType) {
        synchronized (mNotifyInAppList) {
            List<PushEntity> resultList = new ArrayList<>();
            List<PushEntity> toRemove = new ArrayList<>();

            // 一次遍历完成分类
            for (PushEntity entity : mNotifyInAppList) {
                if (entity == null) continue;

                if (entity.expired <= System.currentTimeMillis()) {
                    // 过期消息
                    Logger.dd(TAG, "getNotifyInApp out of date, endTime: " + entity.expired);
                    report(entity, false);
                    toRemove.add(entity);
                } else if (entity.notifyInAppMsgType == msgType) {
                    // 匹配类型的消息
                    resultList.add(entity);
                }
            }

            deleteNotifyInAppList(toRemove);

            return resultList;
        }
    }



    public PushEntity getMessage(String target) {
        PushEntity returnEntity = null;
        try {
            for (PushEntity entity : mInAppList) {
                //先选出全屏消息：当前消息是全屏消息
                if (InAppConstants.PRIORITY_FULL == entity.inAppPriority) {
                    //先选出全屏消息：上一次显示的不是全屏消息。每进入一个新页面只显示一条全屏消息
                    if (mCacheShowedMessage.contains(entity.inAppPriority)) {
                        Logger.d(TAG, "Full message had show, current type message show only once in this activity");
                        continue;
                    } else if (TextUtils.isEmpty(entity.target)) {
                        Logger.d(TAG, " full message target is null, so can show any activity");
                        returnEntity = entity;
                        break;
                        //全局消息能在当前目标页面显示
                    } else if (!TextUtils.isEmpty(target) && target.contains(entity.target)) {
                        Logger.d(TAG, "find full match target=" + target);
                        returnEntity = entity;
                        break;

                    }
                    //再选出插屏消息：当前是插屏消息
                } else if (InAppConstants.PRIORITY_INTERSTITIAL == entity.inAppPriority) {
//                上一次显示的不是插屏消息。每进入一个新页面只显示一条插屏消息
                    if (mCacheShowedMessage.contains(entity.inAppPriority)) {
                        Logger.d(TAG, "Interstitial message had show, current type message show only once in this activity");
                        continue;
                    } else if (TextUtils.isEmpty(entity.target)) {
                        Logger.d(TAG, " interstitial message target is null, so can show any activity");
                        returnEntity = entity;
                        break;
                        //插屏消息能在当前目标页面显示
                    } else if (!TextUtils.isEmpty(target) && target.contains(entity.target)) {
                        Logger.d(TAG, "find interstitial match target=" + target);
                        returnEntity = entity;
                        break;
                    }
                } else if (InAppConstants.PRIORITY_BANNER == entity.inAppPriority) {//剩余类型都是banner，只要符目标页面即可
                    if (TextUtils.isEmpty(entity.target)) {
                        Logger.d(TAG, " banner message target is null, so can show any activity");
                        returnEntity = entity;
                        //插屏消息能在当前目标页面显示
                    } else if (!TextUtils.isEmpty(target) && target.contains(entity.target)) {
                        Logger.d(TAG, "find banner match target=" + target);
                        returnEntity = entity;
                    }
                    break;
                }
            }
            if (returnEntity==null && mNotifyInAppList.size() > 0) {
                Logger.d(TAG, "find notify to inapp message match target=" + target);
                returnEntity = mNotifyInAppList.get(0);//直接取第一位
            }
        } catch (Throwable throwable) {
            Logger.d(TAG, "get message throwable=" + throwable);
        }
        if (returnEntity != null) {
            long messageEndTime = returnEntity.expired;
            if (messageEndTime <= System.currentTimeMillis()) {
                Logger.dd(TAG, "getMessage  out of date, endTime: " + messageEndTime);
                report(returnEntity, false);
                //删掉过期消息
                deleteMessage(returnEntity.messageId);
                //触发下一条消息获取
               return getMessage(target);
            }
        }
        return returnEntity;
    }

    public void cacheShowSuccessMessage(PushEntity entity) {
        try {
            if (mCacheShowedMessage == null) {
                mCacheShowedMessage = new ArrayList<>();
            }
            mCacheShowedMessage.add(entity.inAppPriority);
        } catch (Throwable throwable) {

        }
    }

    public void deleteNotifyInAppList(List<PushEntity> toRemove) {
        // 直接删除，避免 deleteMessage 的重复遍历
        for (PushEntity entity : toRemove) {
            mNotifyInAppList.remove(entity);
        }
        updateCacheFile(NOTIFY_INAPP_FILE, mNotifyInAppList);
    }

    public boolean deleteMessage(String msgId) {
        Logger.d(TAG, "deleteMessage msgID=" + msgId);
        for (PushEntity item : mNotifyInAppList) {
            if (item.messageId.equals(msgId)) {
                mNotifyInAppList.remove(item);
                Logger.d(TAG, "deleteMessage  mNotifyInAppList remove msgID=" + msgId);
                updateCacheFile(NOTIFY_INAPP_FILE, mNotifyInAppList);
                return true;

            }
        }
        for (PushEntity item : mInAppList) {
            if (item.messageId.equals(msgId)) {
                mInAppList.remove(item);
                Logger.d(TAG, "deleteMessage  mInAppList remove msgID=" + msgId);
                updateCacheFile(INAPP_FILE, mInAppList);
                return true;
            }
        }
        return false;
    }

    public void updateCacheFile(String fileName, List<PushEntity> list) {
        saveObjects(fileName, list);
    }

    private AtomicBoolean hasExpired = new AtomicBoolean(false);

    private void loadObjects(String key, List<PushEntity> list) {
        FileInputStream inputStream = null;
        try {
            File file = FileUtils.inFiles(mContext, key);
            if (null != file && file.exists()) {
                String str = FileUtils.read2Str(file);
                if (!TextUtils.isEmpty(str)) {
                    JSONArray jsonArray = new JSONArray(str);
                    hasExpired.set(false);
                    for (int i = jsonArray.length() - 1; i >= 0; i--) {
                        PushEntity entity = PushEntity.parseJSONString(jsonArray.get(i).toString());
                        if (null == entity) continue;
                        long messageEndTime = entity.expired;
                        if (messageEndTime <= System.currentTimeMillis()) {//过期消息直接丢弃
                            Logger.dd(TAG, "loadObjects message out of date, endTime: " + messageEndTime);
                            hasExpired.set(true);
                            report(entity, false);
                            continue;
                        }
                        //保持之前收到消息顺序，最近收到放于队列最尾端
                        list.add(entity);
                        if (list.size() == gServerMaxCacheNumb) {
                            Logger.d(TAG, "[loadObjects] reach max cache message count: " + gServerMaxCacheNumb + ", drop message count: " + (jsonArray.length() - gServerMaxCacheNumb));
                            break;
                        }
                    }
                }
            }
        } catch (Throwable e) {
            Logger.w(TAG, "load objects error:" + e.getMessage());
            //删除无效的文件，避免反序列化失败时一直保留错误数据
            removeObject(key);
        } finally {
            if (hasExpired.get()) {
                updateCacheFile(key, list);
            }
            Utils.closeQuietly(inputStream);
        }
        Logger.i(TAG, "load object size: " + list.size());
    }

    private void removeObject(String key) {
        File dirFiles = FileUtils.inFiles(mContext, key);
        if (dirFiles == null) {
            Logger.w(TAG, "can't get files dir");
            return;
        }
        if (dirFiles.exists()) {
            dirFiles.delete();
        }
    }

    private void saveObjects(String key, List<PushEntity> list) {
        Logger.v(TAG, "Action - saveObjects");
        if (list == null || list.size() < 0) {
            Logger.w(TAG, "mObjectList is null or size is 0");
            return;
        }
        if (list.size() == 0) {
            removeObject(key);
            return;
        }
        try {
            File file = FileUtils.inFiles(mContext, key);
            if (null == file) {
                Logger.w(TAG, "file is null");
                return;
            }
            JSONArray jsonArray = new JSONArray();
            List<String> addLst = new ArrayList<>();
            for (int i = list.size() - 1; i >= 0; i--) {
                PushEntity entity = list.get(i);
                if (null == entity) {
                    continue;
                }

                long messageEndTime = entity.expired;
                if (messageEndTime <= System.currentTimeMillis()) {
                    list.remove(entity);
                    Logger.dd(TAG, "saveObjects message out of date, endTime: " + entity.messageId);
                    report(entity, false);
                    continue;
                }
                String string = entity.toJSONString();
                addLst.add(0, string);

                if (addLst.size() == gServerMaxCacheNumb) {
                    Logger.d(TAG, "[saveObjects] reach max cache message count: " + gServerMaxCacheNumb + ", drop message count: " + (list.size() - gServerMaxCacheNumb));
                    break;
                }
            }

            jsonArray = new JSONArray(addLst);
            FileUtils.save(file.getAbsolutePath(), jsonArray.toString());
        } catch (Throwable e) {
            Logger.ww(TAG, "save Objects  error:" + e.getMessage());
        }
    }

    private void report(PushEntity entity, boolean isMaxFile) {
        if (isMaxFile) {
            JPushReportHelper.reportMsgResult(mContext, entity.messageId, ReportStateCode.REPORT_CODE_MESSAGE_COUNT_OVER_MAX_VALUE, JPushActionConstants.BUSINESS.INAPP);
        } else {
            if (BaseInAppWrapper.NOTIFICATION_TO_IN_APP == entity.inAppType) {
                JPushReportHelper.reportMsgResult(entity.messageId, ReportStateCode.RESULT_TYPE_NOTIFY_IN_APP_EXPIRED, mContext);
            } else {
                JPushReportHelper.reportMsgResult(mContext, entity.messageId, ReportStateCode.REPORT_CODE_EXPIRED, JPushActionConstants.BUSINESS.INAPP);
            }
        }
    }
}
