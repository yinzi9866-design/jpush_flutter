package cn.jpush.android.util;

import android.text.TextUtils;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;
import java.util.concurrent.ConcurrentHashMap;

public class DateUtils {
    /** 锁对象 */
    private static final Object lock = new Object();

    /** 存放不同的日期模板格式的sdf的Map */
    private static ConcurrentHashMap<String, ThreadLocal<SimpleDateFormat>> sdfMap = new ConcurrentHashMap<String, ThreadLocal<SimpleDateFormat>>();


    /**
     * 返回一个ThreadLocal的sdf,每个线程只会new一次sdf
     *
     * @param pattern
     * @return
     */
    public static SimpleDateFormat getSdf(String pattern) {
        ThreadLocal<SimpleDateFormat> format = sdfMap.get(pattern);

        // 双重锁实现单例
        if (format == null) {
            synchronized (lock) {
                format = sdfMap.get(pattern);
                if (format == null) {
                    // 使用ThreadLocal<SimpleDateFormat>保证不同线程用不同实例
                    format = new DateFormatThreadLocal(pattern);
                    sdfMap.put(pattern, format);
                }
            }
        }
        return format.get();
    }

    private static class DateFormatThreadLocal extends ThreadLocal<SimpleDateFormat> {
        private String pattern;

        DateFormatThreadLocal(String pattern) {
            this.pattern = pattern;
        }

        @Override
        protected SimpleDateFormat initialValue() {
            return new SimpleDateFormat(pattern, Locale.ENGLISH);
        }
    }

    public static String defaultFormat() {
        return getSdf("yyyy-MM-dd HH:mm:ss").format(new Date());
    }

    private static final String NOTI_TIME_FORMAT = "yyyy-MM-dd HH:mm:ss";

    public static long getTime(String str){
        if (!TextUtils.isEmpty(str)){
            try {
                return DateUtils.getSdf(NOTI_TIME_FORMAT).parse(str).getTime();
            } catch (ParseException e) {
            }
        }
        return -1;
    }

    public static boolean isSameData(long currentTime,long dataTime) {
        try {
            Calendar nowCal = Calendar.getInstance();
            Calendar dataCal = Calendar.getInstance();
            SimpleDateFormat df1 = new SimpleDateFormat("yyyy-MM-dd  HH:mm:ss");
            SimpleDateFormat df2 = new SimpleDateFormat("yyyy-MM-dd  HH:mm:ss");
            Long nowLong = currentTime;
            Long dataLong = dataTime;
            String data1 = df1.format(nowLong);
            String data2 = df2.format(dataLong);
            java.util.Date now = df1.parse(data1);
            java.util.Date date = df2.parse(data2);
            nowCal.setTime(now);
            dataCal.setTime(date);
            return nowCal.get(Calendar.ERA) == dataCal.get(Calendar.ERA)
                    && nowCal.get(Calendar.YEAR) == dataCal.get(Calendar.YEAR)
                    && nowCal.get(Calendar.DAY_OF_YEAR) == dataCal.get(Calendar.DAY_OF_YEAR);
        } catch (Throwable e) {

        }
        return false;
    }

}
