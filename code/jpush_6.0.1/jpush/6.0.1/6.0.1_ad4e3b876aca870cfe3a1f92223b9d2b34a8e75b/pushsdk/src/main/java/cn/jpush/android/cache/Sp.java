package cn.jpush.android.cache;


import android.content.Context;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.text.TextUtils;

import java.util.HashMap;
import java.util.LinkedList;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import cn.jiguang.internal.JConstants;
import cn.jpush.android.helper.JCoreHelper;
import cn.jpush.android.helper.Logger;
import cn.jpush.android.local.JPushConstants;
import cn.jpush.android.util.JRunnable;
import cn.jpush.android.util.Secure;
import cn.jpush.android.util.Utils;

/**
 * sharedPreferences操作类
 */
public class Sp {

    private static final String TAG = "Sp";

    private static final Map<String, SharedPreferences> spMap = new ConcurrentHashMap<>();

    //Public API

    /**
     * 保存值，可以传多个，多个以第一个元素的文件为准，因此要传同一个文件的keys
     */
    public static void set(Context context, Key<?>... keys){

        if (keys != null && keys.length > 0){
            if(isMainThread()) {//仅当在主线程时，commit异步提交
                Logger.d(TAG, "main thread, async sp set");

                sp_set(context, true, keys);
            }else{
                sync_set(context, keys);
            }
        }

//        if (keys != null && keys.length > 0){
//            SharedPreferences sp = getSp(context, keys[0].file);
//            if (sp != null){
//                SharedPreferences.Editor editor = sp.edit();
//                for (Key<?> key : keys) {
//                    edit(editor, key.name, key.value, key.encrypt);
//                }
//                editor.commit();
//            }
//        }
    }

    /** 同步保存
     * @param context
     * @param keys
     */
    public static void sync_set(final Context context, final Key<?>... keys){
        if (keys != null && keys.length > 0){
            sp_set(context, false, keys);
        }
    }

    private static boolean isMainThread() {
        return Looper.getMainLooper().getThread().getId() == Thread.currentThread().getId();
    }

    /**
     *保存到sp
     * @param context
     * @param isAsync 是否需要异步保存
     * @param keys
     */
    private static void sp_set(final Context context, boolean isAsync, final Key<?>... keys){

        final JRunnable writeToDiskRunnable = new JRunnable() {
            @Override
            public void JRun() {
                try {
                    Map<String, SharedPreferences.Editor> map = new HashMap<>();
                    for (Key<?> key : keys) {
                        SharedPreferences.Editor editor = map.get(key.file);
                        if (editor == null) {
                            SharedPreferences sp = getSp(context, key.file);
                            if (sp != null) {
                                editor = sp.edit();
                                map.put(key.file, editor);
                            }
                        }

                        edit(editor, key.name, key.value, key.encrypt);
                    }

                    for (String spFile : map.keySet()) {
                        SharedPreferences.Editor editor = map.get(spFile);
                        if (null != editor) {
                            boolean isSuccess = editor.commit();
                            if (!isSuccess) {
                                Logger.w(TAG, "sp commit failed, sp_file: " + spFile);
                            }
                        }
                    }
                } catch (Throwable t) {
                    Logger.w(TAG, "sp commit failed, " + t.getMessage());
                }
            }
        };

        try {
            if (isAsync) {
                QueueWork.queue(context, writeToDiskRunnable, false);
            } else {
                writeToDiskRunnable.run();
            }
        }catch (Throwable t){

        }
    }

    /**
     * get方法，对于多进程的key，失败时会reload后再取一次
     * 注意key要求value不为空
     */
    public static <T> T get(Context context, Key<T> key) {
        T ret = getWithNull(context, key);
        if (ret != null){
            return ret;
        } else {
            return key.value;
        }
    }

    public static <T> T getWithNull(Context context, Key<T> key){
        T ret = getImpl(getSp(context, key.file), key.name, key.value);
        if (ret == null && key.multiProcess){
            ret = getImpl(reload(context, key.file), key.name, key.value);
        }

        if (ret != null){
            if (key.encrypt && ret instanceof String && (((String) ret).length() > 0)){
                ret = (T) Secure.aesDecrypt((String)ret, Utils.AES_ENCRYPTION_SEED);
            }
            key.set(ret);
            return ret;
        } else {
            return null;
        }
    }

    /**
     * 批量获取方法
     */
    public static void read(Context context, Key<?>... keys){
        if (keys != null &&  keys.length > 0){
            for (Key<?> key : keys) {
                get(context, key);
            }
        }
    }

    public static void clear(Context context, String file){
        SharedPreferences sp = getSp(context, file);
        if (sp != null){
            sp.edit().clear().apply();
        }
    }


    /**
     * 内部实现
     */

    public static SharedPreferences reload(Context context, String file){
        context = JPushConstants.getAppContext(context);
        if (context != null){
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.HONEYCOMB) {
                //api 11以上用MULTI_PROCESS 可以使数据异步reload
                context.getSharedPreferences(file, Context.MODE_MULTI_PROCESS);
            }
            //api11以下默认就会reload
            return context.getSharedPreferences(file, Context.MODE_PRIVATE);
        }
        return null;
    }

    private static <T> void edit(SharedPreferences.Editor editor, String key, T value, boolean encrypt){
        if (editor != null) {
            if (value == null){
                editor.remove(key); //传null直接删除
            } else if (value instanceof Boolean) {
                editor.putBoolean(key, (Boolean) value);
            } else if (value instanceof String) {
                String old = (String)value;
                if (encrypt && ((String) value).length() > 0){
                    value = (T)Secure.aesEncrypt((String)value, Utils.AES_ENCRYPTION_SEED);
                }
                editor.putString(key, (String) value);
            } else if (value instanceof Integer) {
                editor.putInt(key, (Integer) value);
            } else if (value instanceof Long) {
                editor.putLong(key, (Long) value);
            } else if (value instanceof Float) {
                editor.putFloat(key, (Float) value);
            }
        }
    }


    /**
     * 从sp读取值，不存在key或类型不对，一律返回null
     */
    private static <T> T getImpl(SharedPreferences sp, String name, T defVal){
        if (sp == null || !sp.contains(name)){
            return null;
        }

        try {
            if (defVal instanceof Boolean) {
                return (T) Boolean.valueOf(sp.getBoolean(name, (Boolean) defVal));
            } else if (defVal instanceof String) {
                return (T) sp.getString(name, (String) defVal);
            } else if (defVal instanceof Integer) {
                return (T) Integer.valueOf(sp.getInt(name, (Integer) defVal));
            } else if (defVal instanceof Long) {
                return (T) Long.valueOf(sp.getLong(name, (Long) defVal));
            } else if (defVal instanceof Float) {
                return (T) Float.valueOf(sp.getFloat(name, (Float) defVal));
            }
        } catch (Throwable e){}
        return null;
    }

    //获取sp工具类，找不到则重新获取
    private static SharedPreferences getSp(Context context, String file){
        if (TextUtils.isEmpty(file)){
            return null;
        }
        SharedPreferences sp = spMap.get(file);
        if (sp == null){
            context = JPushConstants.getAppContext(context);
            if (context != null){
                sp = context.getSharedPreferences(file, Context.MODE_PRIVATE);
                spMap.put(file, sp);
                upgradeSp(context, file);
            }
        }
        return sp;
    }

    private static <T> void transfer(Context context, Key<T> key, Key<T> originKey){
        T value = getWithNull(context, key);
        if (value == null){
            value = getWithNull(context, originKey);
            if (value != null){
                set(context, key.set(value));
                set(context, originKey.set(null));
            }
        }
    }


    private static void upgradeSp(Context context, String file) {
        //判断版本号，决定是否更新
        //有没有可能循环调用？
//        if (file.equals(Key.SharePro)){
//            transfer(context, Key.SharePro_uuid(), Key.SharePro_uuid().file(Key.Multi));
//            transfer(context, Key.SharePro_uuidCreateTime(), Key.SharePro_uuidCreateTime().file(Key.Multi));
//            transfer(context, Key.SharePro_state(), Key.SharePro_state().file(Key.Multi));
//        } else if (file.equals(Key.UserSet)) {
//            transfer(context, Key.UserSet_optChannel(), Key.UserSet_optChannel().file("cn.jpush.preferences.v2"));
//            transfer(context, Key.UserSet_accountId(), Key.UserSet_accountId().set(Key.Multi));
//        } else if (file.equals(Key.User)){
//            transfer(context, Key.User_uid(), Key.User_uid().file(Key.Multi).name("device_uid"));
//            transfer(context, Key.User_rid(), Key.User_rid().file(Key.Multi).name("device_registration_id"));
//            transfer(context, Key.User_pwd(), Key.User_pwd().file(Key.Multi).name("device_password"));
//        }
    }

    private static class QueueWork{
        private static Handler sHandler = null;
        private static final Object sLock = new Object();
        private static final LinkedList<Runnable> sWork = new LinkedList<>();
        private static final long DELAY = 100;
        private static boolean sCanDelay = true;
        private static Context context;
        /**
         * 该锁主要是为了仅有一个线程同时去处理 sWork队列中的任务
         */
        private static final Object sProcessingWork = new Object();

        private static Handler getHandler(Context ctx) {
            context = ctx!=null ? ctx.getApplicationContext() : JPushConstants.getAppContext(null);

            if (sHandler == null) {
                synchronized (sLock) {
                    if (sHandler == null) {
                        sHandler = new QueuedWorkHandler(Looper.getMainLooper());
                    }
                }
            }

            return sHandler;
        }

        /**
         * 放入任务队列，统一执行异步任务
         *
         * @param work 新的sp set任务
         * @param shouldDelay 该消息是否需要延迟操作
         */
        public static void queue(Context context, Runnable work, boolean shouldDelay) {
            try {
                Handler handler = getHandler(context);
                if(null != handler) {
                    synchronized (sLock) {
                        sWork.add(work);

                        if (shouldDelay && sCanDelay) {
                            handler.sendEmptyMessageDelayed(QueuedWorkHandler.MSG_RUN, DELAY);
                        } else {
                            handler.sendEmptyMessage(QueuedWorkHandler.MSG_RUN);
                        }
                    }
                }
            }catch (Throwable t){
                Logger.w(TAG, "sp task add queue failed, " + t.getMessage());
            }
        }

        /**
         * 执行sp 写入任务
         */
        private static void processPendingWork(Context ctx) {
            try {
                long startTime = System.currentTimeMillis();

                synchronized (sProcessingWork) {
                    LinkedList<Runnable> work;

                    synchronized (sLock) {
                        work = (LinkedList<Runnable>) sWork.clone();
                        sWork.clear();

                        // Remove all msg-s as all work will be processed now
                        Handler handler = getHandler(ctx);
                        if(null != handler) {
                            handler.removeMessages(QueuedWorkHandler.MSG_RUN);
                        }
                    }

                    if (work.size() > 0) {

                        for (Runnable w : work) {
                            w.run();
                        }

                        if(JConstants.INTERNAL_USE && JConstants.DEBUG_MODE) {
                            Logger.d(TAG, "sp processing " + work.size() + " items took " +
                                    +(System.currentTimeMillis() - startTime) + " ms");
                        }
                    }
                }
            }catch (Throwable t){
                Logger.w(TAG, "sp commit task error, " + t.getMessage());
            }
        }

        private static class QueuedWorkHandler extends Handler {
            static final int MSG_RUN = 1;

            QueuedWorkHandler(Looper looper) {
                super(looper);
            }

            public void handleMessage(Message msg) {
                if (msg.what == MSG_RUN) {
                    JCoreHelper.futureExecutor(context, new JRunnable() {
                        @Override
                        public void JRun() {
                            processPendingWork(context);
                        }
                    });
                }
            }
        }
    }

}
