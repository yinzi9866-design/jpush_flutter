package cn.jpush.android.util;

import android.app.Application;
import android.content.Context;
import android.os.Build;
import android.text.TextUtils;
import android.util.DisplayMetrics;
import android.util.TypedValue;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;

import org.json.JSONArray;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.Closeable;
import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Field;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicReference;
import java.util.regex.Pattern;
import java.util.zip.GZIPInputStream;

import cn.jpush.android.helper.JCoreHelper;
import cn.jpush.android.helper.Logger;
import cn.jpush.android.local.JPushConstants;

public class Utils {
    public static final String AES_ENCRYPTION_SEED = Guard.string(new byte[]{85, 118, 97, 33, 60, 84, 32, 0, 98, 46, 73, 85, 85, 116, 18, 44});//"jpush";
    private static final String TAG = "Utils";
    private static final String regEx = "[^0-9]";

    public static ArrayList<String> jsonArray2StringList(JSONArray array) {
        ArrayList<String> list = new ArrayList<String>();
        if (null == array || array.length() == 0) return list;

        for (int i = 0; i < array.length(); i++) {
            String item = array.optString(i);
            if (!TextUtils.isEmpty(item))
                list.add(item);
        }
        return list;
    }

    public static String listToString(Collection<String> collection, String split) {
        StringBuilder sb = new StringBuilder();
        for (String s : collection) {
            sb.append(s).append(split);
        }
        if (sb.length() > 0) {
            sb.deleteCharAt(sb.length() - 1);
        }
        return sb.toString();
    }

    // 返回单位是米
    public static double getDistance(double longitude1, double latitude1,
                                     double longitude2, double latitude2) {
        final double ARC_1 = Math.PI / 360.0;
        final double EARTH_DIAMETER = 12756274.0;

        double Lat1 = latitude1 * ARC_1;
        double Lat2 = latitude2 * ARC_1;
        double a = Lat1 - Lat2;
        double b = (longitude1 - longitude2) * ARC_1;
        double s = Math.asin(
                Math.sqrt(Math.pow(Math.sin(a), 2)
                        + Math.cos(Lat1 * 2) * Math.cos(Lat2 * 2)
                        * Math.pow(Math.sin(b), 2)))
                * EARTH_DIAMETER;
        s = Math.round(s * 10000) / 10000;
        return s;
    }

    public static void closeQuietly(Closeable closeable) {
        if (closeable != null) {
            try {
                closeable.close();
            } catch (IOException e) {
//                e.printStackTrace();
            }
        }
    }

    /**
     * 通过Available方式读取数据，适合FileInputStream，因为available就是总长度
     * 不要用到网络类IO流上
     */
    public static byte[] readAvailable(InputStream input) throws IOException {
        if (input == null) {
            throw new IOException("InputStream is null");
        }
        byte[] buffer = new byte[input.available()];
        input.read(buffer);
        return buffer;
    }

    /**
     * 一次1K的方式读取数据，适合不确定长度的IO流
     */
    public static byte[] read1024(InputStream input) throws IOException {
        if (input == null) {
            throw new IOException("InputStream is null");
        }
        ByteArrayOutputStream bos = null;
        try {
            bos = new ByteArrayOutputStream();
            byte[] buffer = new byte[1024];
            int length;
            while ((length = input.read(buffer)) != -1) {
                bos.write(buffer, 0, length);
            }
            return bos.toByteArray();
        } finally {
            closeQuietly(bos);
        }
    }


    public static byte[] gUnzip(byte[] src) throws IOException {
        if (src == null || src.length == 0) {
            return src;
        }

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ByteArrayInputStream in = new ByteArrayInputStream(src);
        GZIPInputStream gUnzip = null;
        try {
            gUnzip = new GZIPInputStream(in);
            byte[] buffer = new byte[256];
            int n;
            while ((n = gUnzip.read(buffer)) >= 0) {
                out.write(buffer, 0, n);
            }
            return out.toByteArray();
        } finally {
            closeQuietly(out);
            closeQuietly(in);
            closeQuietly(gUnzip);
        }
    }


    /**
     * 锁对象
     */
    private static final Object dateLock = new Object();

    /**
     * 存放不同的日期模板格式的sdf的Map
     */
    private static ConcurrentHashMap<String, ThreadLocal<SimpleDateFormat>> sdfMap = new ConcurrentHashMap<String, ThreadLocal<SimpleDateFormat>>();


    /**
     * 返回一个ThreadLocal的sdf,每个线程只会new一次sdf
     *
     * @param pattern
     * @return
     */
    public static SimpleDateFormat getSimpleDateformate(String pattern) {
        ThreadLocal<SimpleDateFormat> format = sdfMap.get(pattern);

        // 双重锁实现单例
        if (format == null) {
            synchronized (dateLock) {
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

    /**
     * dp转px
     *
     * @return
     */
    public static int dpToPx(Context context, int dp) {
        if (null == context) return dp;
        return (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, dp, context.getResources().getDisplayMetrics());
    }
    public static int pxTodp(Context context, float pxValue) {
        final float scale = context.getResources().getDisplayMetrics().density;
        return (int) (pxValue / scale + 0.5f);
    }
    /**
     * 设置某个View的margin
     *
     * @param view   需要设置的view
     * @param isDp   需要设置的数值是否为DP
     * @param left   左边距
     * @param right  右边距
     * @param top    上边距
     * @param bottom 下边距
     * @return
     */
    public static ViewGroup.LayoutParams setViewMargin(Context context, View view, boolean isDp,
                                                       int left, int top, int right, int bottom) {

        try {
            if (context != null && view != null) {
                int leftPx = left;
                int rightPx = right;
                int topPx = top;
                int bottomPx = bottom;
                ViewGroup.LayoutParams params = view.getLayoutParams();
                ViewGroup.MarginLayoutParams marginParams = null;
                //获取view的margin设置参数
                if (params instanceof ViewGroup.MarginLayoutParams) {
                    marginParams = (ViewGroup.MarginLayoutParams) params;
                } else {
                    //不存在时创建一个新的参数
                    marginParams = new ViewGroup.MarginLayoutParams(params);
                }

                //根据DP与PX转换计算值
                if (isDp) {
                    leftPx = dpToPx(context, left);
                    rightPx = dpToPx(context, right);
                    topPx = dpToPx(context, top);
                    bottomPx = dpToPx(context, bottom);
                }
                //设置margin
                marginParams.setMargins(leftPx, topPx, rightPx, bottomPx);
                view.setLayoutParams(marginParams);

                return marginParams;
            }
        } catch (Throwable ex) {
            Logger.w(TAG, "[setViewMargin] failed. err: " + ex.getMessage());
        }

        return null;
    }

    /**
     * 获取设备分辨率等信息
     *
     * @param context
     * @return
     */
    public static DisplayMetrics providesDisplayMetrics(Context context) {
        DisplayMetrics displayMetrics = new DisplayMetrics();
        if (null != context) {
            WindowManager windowManager = (WindowManager) context.getSystemService(Context.WINDOW_SERVICE);
            if (null != windowManager) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.JELLY_BEAN_MR1) {
                    windowManager.getDefaultDisplay().getRealMetrics(displayMetrics);
                } else {
                    windowManager.getDefaultDisplay().getMetrics(displayMetrics);
                }
            }
        }
        return displayMetrics;
    }


    public static int pxToSp(Context context, int px) {
        return (int) (px / context.getResources().getDisplayMetrics().scaledDensity);
    }
    //应用内消息，设计高度为375，需要等比缩放
    public static int getWidth(Context context,int viewWidth) {
        DisplayMetrics displayMetrics = providesDisplayMetrics(context);
        return (int) (displayMetrics.widthPixels * (viewWidth / 375f));
    }
    //应用内消息，设计高度为667，需要等比缩放
    public static int getHeight(Context context,int viewHeight) {
        DisplayMetrics displayMetrics = providesDisplayMetrics(context);
        return (int) (displayMetrics.heightPixels * (viewHeight / 667f));
    }
    public static int getNumber(String string) {
        try {
            Pattern compile = Pattern.compile(regEx);
            return Integer.valueOf(compile.matcher(string).replaceAll("").trim());
        } catch (Throwable throwable) {

        }
        return -1;

    }

    public static void checkNeedIPV6Priority(Context context, List<String> list) {
        if (JCoreHelper.isIpv6Priority(context)) {
            if (list != null && list.size() >= 2 && !list.get(0).contains("ipv6")) {
                Collections.swap(list, 0, 1);
            }
        }
    }

    public static LinkedList<String> getUrls(String value){
        try {
            LinkedList<String> set = new LinkedList<>();
            if (value != null) {
                if (value.length() > 0) {
                    for (String s : value.split(",")) {
                        if (!TextUtils.isEmpty(s)) {
                            set.add(s);
                        }
                    }
                }
            }
            return set;
        }catch (Throwable throwable){

        }
        return null;
    }
    public static long change(long data) {
        return data ^ 2000;
    }
    private static final AtomicReference<Context> mApplicationContext = new AtomicReference<>();

    public static Context getAppContext() {
        return getAppContext(null);
    }

    public static Context getAppContext(Context context) {
        Context appContext = mApplicationContext.get();
        if (appContext == null) {
            if (context != null) {
                appContext = context.getApplicationContext();
            } else {
                try {
                    appContext =  JPushConstants.getAppContext(context);
                } catch (Throwable e) {
                }
                if (null == appContext){
                    appContext = getApplicationByReflect();
                }
            }
            if (!mApplicationContext.compareAndSet(null, appContext)) {
                appContext = mApplicationContext.get();
            }
        }
        return appContext;
    }

    private static Application getApplicationByReflect() {
        try {
            Class activityThreadClass = Class.forName("android.app.ActivityThread");
            Object thread = getActivityThread();
            Object app = activityThreadClass.getMethod("getApplication").invoke(thread);
            if (app == null) {
                return null;
            }
            return (Application) app;
        } catch (Throwable e) {}
        return null;
    }

    private static Object getActivityThread() {
        Object activityThread = getActivityThreadInActivityThreadStaticField();
        if (activityThread != null) return activityThread;
        return getActivityThreadInActivityThreadStaticMethod();
    }

    private static Object getActivityThreadInActivityThreadStaticField() {
        try {
            Class activityThreadClass = Class.forName("android.app.ActivityThread");
            Field sCurrentActivityThreadField = activityThreadClass.getDeclaredField("sCurrentActivityThread");
            sCurrentActivityThreadField.setAccessible(true);
            return sCurrentActivityThreadField.get(null);
        } catch (Throwable e) {
            return null;
        }
    }

    private static Object getActivityThreadInActivityThreadStaticMethod() {
        try {
            Class activityThreadClass = Class.forName("android.app.ActivityThread");
            return activityThreadClass.getMethod("currentActivityThread").invoke(null);
        } catch (Throwable e) {
            return null;
        }
    }
}
