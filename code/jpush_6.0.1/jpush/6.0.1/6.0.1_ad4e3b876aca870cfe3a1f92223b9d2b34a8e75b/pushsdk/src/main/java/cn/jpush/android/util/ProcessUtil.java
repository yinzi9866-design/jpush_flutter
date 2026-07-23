package cn.jpush.android.util;

import android.app.Application;
import android.content.Context;
import android.os.Build;
import android.text.TextUtils;

import java.io.FileInputStream;
import java.lang.reflect.Method;

import cn.jpush.android.helper.Logger;

/**
 * 将获取方式，参考自：https://juejin.cn/post/6877127949452050446
 */

public class ProcessUtil {
    private static final String TAG = "ProcessUtil";

    private static String currentProcessName;

    /**
     * @return 当前进程名
     */
    public static String getCurrentProcessName(Context context) {
        if (!TextUtils.isEmpty(currentProcessName)) {
            return currentProcessName;
        }

        //1)通过Application的API获取当前进程名
        currentProcessName = getCurrentProcessNameByApplication();
        if (!TextUtils.isEmpty(currentProcessName)) {
            return currentProcessName;
        }

        //2)通过反射ActivityThread获取当前进程名
        currentProcessName = getCurrentProcessNameByActivityThread();
        if (!TextUtils.isEmpty(currentProcessName)) {
            return currentProcessName;
        }

        //3)通过ActivityManager获取当前进程名
        currentProcessName = getCurProcessNameByCmd();
        currentProcessName = !TextUtils.isEmpty(currentProcessName) ? currentProcessName : "";

        return currentProcessName;
    }

    /**
     * 通过Application新的API获取进程名，无需反射，无需IPC，效率最高。
     * 当用户compile sdk version小于28时，会出现编译报错，故Sdk不使用该方式
     */
    private static String getCurrentProcessNameByApplication() {
        if (Build.VERSION.SDK_INT >= 28) {
            return Application.getProcessName();
        }
        return null;
    }

    /**
     * 通过反射ActivityThread获取进程名，避免了ipc
     */
    private static String getCurrentProcessNameByActivityThread() {
        String processName = null;
        try {
            final Method declaredMethod = Class.forName("android.app.ActivityThread", false, Application.class.getClassLoader())
                    .getDeclaredMethod("currentProcessName", (Class<?>[]) new Class[0]);
            declaredMethod.setAccessible(true);
            final Object invoke = declaredMethod.invoke(null, new Object[0]);
            if (invoke instanceof String) {
                processName = (String) invoke;
            }
        } catch (Throwable e) {
            Logger.w(TAG, "getCurrentProcessNameByActivityThread failed, " + e.getMessage());
        }
        return processName;
    }

    private static String getCurProcessNameByCmd() {
        FileInputStream in = null;
        try {
            String fn = "/proc/self/cmdline";
            in = new FileInputStream(fn);
            byte[] buffer = new byte[256];
            int len = 0;
            int b;
            while ((b = in.read()) > 0 && len < buffer.length) {
                buffer[len++] = (byte) b;
            }
            if (len > 0) {
                return new String(buffer, 0, len, "UTF-8");
            }
        } catch (Throwable e) {
        } finally {
            try {
                if (in != null) {
                    in.close();
                }
            } catch (Throwable e) {
            }
        }
        return "";
    }
}
