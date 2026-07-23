package cn.jpush.android.util;

import android.os.SystemClock;

import java.util.HashSet;
import java.util.Random;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

import cn.jpush.android.helper.Logger;

/**
 * 不重复整数生成器
 * 提供多种方式生成不重复的int数值
 */
public class UniqueIntGenerator {
    
    private static final String TAG = "UniqueIntGenerator";
    
    // 使用原子整数确保线程安全
    private static final AtomicInteger sAtomicCounter = new AtomicInteger((int) SystemClock.elapsedRealtime());

    /**
     * 获取递增的不重复整数
     * 从1开始递增，线程安全
     * 
     * @return 不重复的递增整数
     */
    public static int getNextIncrement() {
        return sAtomicCounter.getAndIncrement();
    }
    
} 