package cn.jpush.android.scenarios.tool;

import android.os.SystemClock;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.Closeable;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Collection;
import java.util.LinkedList;
import java.util.Random;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;


/**
 * 工具类集合，为了节省类的个数
 * Created by efan on 2017/6/21.
 */

public class UtilsTool {

    /////////////////gzip压缩和解压方法/////////////////////

    public static byte[] gzip(byte[] src) throws IOException {
        if (src == null || src.length == 0) {
            return src;
        }

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        OutputStream gzip = null;
        try {
            gzip = new GZIPOutputStream(out);
            gzip.write(src);
            gzip.close();
            return out.toByteArray();
        } finally {
            closeQuietly(out);
            closeQuietly(gzip);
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


    ////////////////集合操作方法///////////////////////////

    //乱序
    public static <T> LinkedList<T> shuffle(Collection<T> collection){
        LinkedList<T> ret = new LinkedList<>();

        int size = collection != null ? collection.size() : 0;
        if (size == 0){
            return ret;
        }
        if (size == 1){
            ret.addAll(collection);
            return ret;
        } else {
            int i = 0;
            Random random = new SecureRandom();
            for (T t : collection) {
                ret.add(random.nextInt(++i), t);
            }
            return ret;
        }
    }

    /////////////////////时间判断方法/////////////////////

    /**
     * 判断距离上次是否满足间隔。
     * 注意使用的是SystemClock.elapsedRealtime()
     * @return true时间已到可以操作，false表示还在间隔内，不应操作
     */
    public static boolean isTimeUp(long last, long interval){
        if (interval <= 0) throw new AssertionError();

        long now = SystemClock.elapsedRealtime();
        if (last <= 0){     //上次时间没有记录，视为时间到需要操作
            return true;
        } else {
            if (now <= last){    //现在时间比上次小，说明重启了，视为时间到需要操作
                return true;
            } else if (now > last + interval){
                return true;    //超过时间，需要操作
            } else {
                return false;    //还在间隔内，不可操作
            }
        }
    }

    /**
     * 判断间隔内是否超过limit次 = 回溯limit次的触发时间是否超过interval
     *
     * 如果重启了手机，则直接判定满足间隔
     *
     * @return 如果返回与last一样，则表示间隔内超过limit次，不需要操作
     * 如果返回与last不一样，表示间隔内还没超过limit次，需要操作，且需要更新时间
     */
    public static long[] block(long[] last, long interval, int limit){
        if (interval <= 0 || limit <= 0) throw new AssertionError();

        int size = last != null ? last.length : 0;
        long now = SystemClock.elapsedRealtime();

        if (size < limit){
            if (size == 0){
                return array(now);
            } else {
                long[] ret = Arrays.copyOf(last, size + 1);
                ret[size] = now;
                return ret;
            }
        } else {
            if (now <= last[size - 1]){ //现在时间比上次小，说明重启了，视为已超过时间，可以操作
                return array(now);
            } else {
                int first = size - limit;
                if (now > last[first] + interval){
                    if (limit == 1){
                        return array(now);
                    } else {
                        long[] ret = new long[limit];
                        System.arraycopy(last, first + 1, ret, 0, limit - 1);
                        ret[limit - 1] = now;
                        return  ret;
                    }
                } else {
                    return last;    //还在间隔内，不可操作
                }
            }
        }
    }

    private static long[] array(long time){
        long[] ret = new long[1];
        ret[0] = time;
        return ret;
    }


    ////////////////////IO方法//////////////////////////


    public static void closeQuietly(Closeable closeable){
        if (closeable != null){
            try {
                closeable.close();
            } catch (Throwable e) {}
        }
    }

    /**
     * 通过Available方式读取数据，适合FileInputStream，因为available就是总长度
     * 不要用到网络类IO流上
     */
    public static byte[] readAvailable(InputStream input) throws IOException {
        if (input == null){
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
        if (input == null){
            throw new IOException("InputStream is null");
        }
        ByteArrayOutputStream bos = null;
        try {
            bos = new ByteArrayOutputStream();
            byte[] buffer = new byte[1024];
            int length;
            while((length = input.read(buffer)) != -1){
                bos.write(buffer, 0, length);
            }
            return bos.toByteArray();
        } finally {
            closeQuietly(bos);
        }
    }

    /**
     * 字节的转换与短整型
     * @return 短整型
     */
    public static short byteToShort(byte[] b) throws Exception {
        if (b == null || b.length == 0){
            throw new Exception("byte could not be empty");
        }
        if (b.length == 1){
            return b[0];
        }
        short s1 = (short)((b[0] & 0xff) << 8);
        short s2 = (short)(b[1] & 0xff);
        return (short)(s1 | s2);
    }

}
