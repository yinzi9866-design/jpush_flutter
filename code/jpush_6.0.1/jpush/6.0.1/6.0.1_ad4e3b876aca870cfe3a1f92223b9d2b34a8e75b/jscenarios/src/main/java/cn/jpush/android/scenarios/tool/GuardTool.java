package cn.jpush.android.scenarios.tool;

import android.text.TextUtils;
import android.util.Log;

import java.util.Arrays;


public class GuardTool {

    public static byte[] guard(byte[] data){
        try {
            byte[] mask = new byte[]{0x20, 0x19, 0x08, 0x16, 0x11, 0x30};
            byte[] ret = new byte[data.length];
            for (int i = 0; i < data.length; i++) {
                ret[i]= (byte)(data[i] ^ mask[(data.length + i) % mask.length]);
            }
            return ret;
        } catch (Throwable e){
            return new byte[0];
        }
    }

    public static String string(byte[] data){
        return new String(guard(data));
    }


    public static void test(String string) {
        if (TextUtils.isEmpty(string)) {
            return;
        }
        try {
            byte[] bytes = string.getBytes();
            byte[] guard = guard(bytes);
            Log.e("xxx", "guard=" + Arrays.toString(guard));

//            public static final String MD5 = Guard.string(new byte[]{91, 85, 5});//"MD5";
            String guardString = Arrays.toString(guard).replace("[", "").replace("]", "");
            Log.e("xxx", " public static final String " + string + " = Guard.string(new byte[]{" + guardString + "});//\"" + string+"\"");


            byte[] ret = guard(guard);
            Log.e("xxx", "reverse=" + new String(ret));
        } catch (Throwable e) {
            Log.e("xxx", "e:" + e);
        }
    }
    public static void test(String string,String name) {
        if (TextUtils.isEmpty(string)) {
            return;
        }
        try {
            byte[] bytes = string.getBytes();
            byte[] guard = guard(bytes);
            Log.e("xxx", "guard=" + Arrays.toString(guard));

//            public static final String MD5 = Guard.string(new byte[]{91, 85, 5});//"MD5";
            String guardString = Arrays.toString(guard).replace("[", "").replace("]", "");
            Log.e("xxx", " public static final String " + name + " = Guard.string(new byte[]{" + guardString + "});//\"" + string+"\"");


            byte[] ret = guard(guard);
            Log.e("xxx", "reverse=" + new String(ret));
        } catch (Throwable e) {
            Log.e("xxx", "e:" + e);
        }
    }

}
