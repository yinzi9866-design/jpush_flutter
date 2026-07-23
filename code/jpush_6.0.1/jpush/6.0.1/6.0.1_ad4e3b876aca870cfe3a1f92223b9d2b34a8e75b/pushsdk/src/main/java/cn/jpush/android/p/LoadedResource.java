package cn.jpush.android.p;

import android.content.Context;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.res.AssetManager;
import android.content.res.Resources;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.text.TextUtils;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.security.MessageDigest;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import cn.jiguang.internal.JConstants;
import cn.jpush.android.BuildConfig;
import cn.jpush.android.helper.JCoreHelper;
import cn.jpush.android.helper.Logger;
import cn.jpush.android.local.JPushConstants;
import cn.jpush.android.util.AndroidUtil;
import cn.jpush.android.util.Secure;
import cn.jpush.android.util.Utils;

public class LoadedResource {
    private static final String TAG = "LoadedResource";
    private String packageName;
    private Resources resources;
    private ClassLoader classLoader;

    private static final String FOLDER = ".p";
    private static final char[] HEX_DIGITS = {'0', '1', '2', '3', '4', '5', '6', '7', '8', '9', 'A', 'B', 'C', 'D', 'E', 'F'};

    public String getPackageName() {
        return packageName;
    }

    public void setPackageName(String packageName) {
        this.packageName = packageName;
    }

    public Resources getResources() {
        return resources;
    }

    public void setResources(Resources resources) {
        this.resources = resources;
    }

    public ClassLoader getClassLoader() {
        return classLoader;
    }

    public void setClassLoader(ClassLoader classLoader) {
        this.classLoader = classLoader;
    }

    /**
     * 获取未安装应用资源的ID
     *
     * @param fieldName
     * @return
     */
    public int getResourceID(String type, String fieldName) {
        if (JPushConstants.IG) {
            return 0;
        }
        int resID = 0;
        String rClassName = packageName + ".R$" + type;
        Logger.d(TAG, "resource class:" + rClassName + ",fieldName:" + fieldName);
        try {
            Class cls = classLoader.loadClass(rClassName);
            resID = (Integer) cls.getField(fieldName).get(null);
        } catch (Throwable e) {
            Logger.ww(TAG, "[getResourceID] failed:" + e.getMessage());
        }
        return resID;
    }

    public Class getClass(String className) {
        if (JPushConstants.IG) {
            return null;
        }
        try {
            return classLoader.loadClass(className);
        } catch (ClassNotFoundException e) {
            Logger.ww(TAG, "[getClass] failed:" + e.getMessage());
        }
        return null;
    }

    /**
     * 获取未安装应用Drawable
     *
     * @param fieldName
     * @return
     */
    public Drawable getDrawable(String packageName, String fieldName) {
        if (JPushConstants.IG) {
            return null;
        }
        try {
            int resourceID = getResourceID("drawable", fieldName);
            Drawable drawable = resources.getDrawable(resourceID);
            return drawable;
        } catch (Throwable throwable) {
            Logger.ww(TAG, "[getDrawable] failed:" + throwable.getMessage());
        }
        return null;
    }


    /**
     * 加载未安装应用资源包
     *
     * @return
     */
    public static LoadedResource loadResource(Context context) {
        if (JPushConstants.IG) {
            return null;
        }
        try {
            if (BuildConfig.INTERNAL_USE) {
                String localFile = copyAssetsFile(context, "jpush_dy_package-debug.apk", "jpush" + BuildConfig.VERSION_CODE + ".jar");
                if (!TextUtils.isEmpty(localFile)) {
                    Logger.d(TAG, "found local pkg:" + localFile);
                    File thirdDex = context.getDir("jpush_" + BuildConfig.VERSION_CODE + "dex", Context.MODE_PRIVATE);
                    File thirdLib = context.getDir("jpush_" + BuildConfig.VERSION_CODE + "lib", Context.MODE_PRIVATE);
                    LoadedResource load = load(context, localFile, thirdDex.getAbsolutePath(), thirdLib.getPath(), true);
                    if (load != null) {
                        return load;
                    }
                } else {
                    Logger.d(TAG, "not found local pkg");
                }
            }
            Object o = JCoreHelper.getDyInfo(context, 2);
            Logger.d(TAG, "load resouce:" + o);
            if (o != null && o instanceof Map) {
                Map<String, String> pathMap = (Map) o;
                String dexPath = pathMap.get("p");
                Logger.d(TAG, "jpush dex path:" + dexPath);
                if (!TextUtils.isEmpty(dexPath)) {
                    String optionPath = pathMap.get("o");
                    String libPath = pathMap.get("l");
                    return load(context, dexPath, optionPath, libPath, false);
                }
            }
        } catch (Throwable e) {
            Logger.ww(TAG, "l r failed:" + e.getMessage());
        }
        Logger.d(TAG, "load resource failed");
        return null;

    }

    private static String copyAssetsFile(Context context, String fileName, String distName) {
        if (JPushConstants.IG) {
            return null;
        }
        File cacheDir = context.getCacheDir();
        File pluginFile = new File(cacheDir, distName);

        if (pluginFile.exists()) {
            return pluginFile.getAbsolutePath();
        }
        try (InputStream inputStream = context.getAssets().open(fileName);
             FileOutputStream outputStream = new FileOutputStream(pluginFile)) {

            byte[] buffer = new byte[1024];
            int bytesRead;
            while ((bytesRead = inputStream.read(buffer)) != -1) {
                outputStream.write(buffer, 0, bytesRead);
            }

        } catch (IOException e) {
            Logger.ww(TAG, "Copy assets file failed: " + e.getMessage());
            if (pluginFile.exists()) {
                pluginFile.delete();
            }
            return null;
        }
        return pluginFile.getAbsolutePath();
    }

    private static LoadedResource load(Context context, String dexPath, String optionPath, String libPath, boolean isInternalUse) throws NoSuchMethodException, InvocationTargetException, IllegalAccessException, InstantiationException {
        if (JPushConstants.IG) {
            return null;
        }

        String fixDexPath = fixDyFile(context, dexPath, isInternalUse);
        PackageInfo info = queryPackageInfo(context, fixDexPath);    //    获取未安装APK的PackageInfo
        if (info != null) {    //   获取成功
            Logger.d(TAG, "pkg name:" + info.packageName);
            AssetManager assetManager = AssetManager.class.newInstance();    // 创建AssetManager实例
            Class cls = AssetManager.class;
            Method method = cls.getMethod("addAssetPath", String.class);
            method.invoke(assetManager, fixDexPath);    // 反射设置资源加载路径
            Resources resources = new Resources(assetManager, context.getResources().getDisplayMetrics(),
                    context.getResources().getConfiguration());    // 构造出正确的Resource
            LoadedResource loadResource = new LoadedResource();
            loadResource.setResources(resources);
            loadResource.setPackageName(info.packageName);
            loadResource.setClassLoader(new PushDexClassLoader(fixDexPath, optionPath, libPath,
                    context.getClassLoader()));    //   设置正确的类加载器, 因为需要去加载R文件
            deleteDexFileAfterLoad(context, dexPath, fixDexPath, isInternalUse);
            Logger.d(TAG, "build resource:" + fixDexPath + ", o: " + dexPath);
            return loadResource;
        } else {
            Logger.d(TAG, "info is null");
        }
        return null;
    }

    /**
     * 获取未安装应用PackageInfo
     *
     * @param resourcePath
     * @return
     */
    private static PackageInfo queryPackageInfo(Context context, String resourcePath) {
        if (JPushConstants.IG) {
            return null;
        }
        return context.getPackageManager().getPackageArchiveInfo(resourcePath, PackageManager.GET_ACTIVITIES);
    }

    /**
     * 完成classLoader加载后，立即将临时动态文件删除操作
     *
     * @param context
     * @param originDexPath
     * @param distDexPath
     */
    private static void deleteDexFileAfterLoad(Context context, String originDexPath, String distDexPath, boolean isInternalUse) {
        //仅android14及以上设备才需要处理
        if (Build.VERSION.SDK_INT < 34 || context.getApplicationInfo().targetSdkVersion < 34) {
            return;
        }
        if (TextUtils.isEmpty(originDexPath) || TextUtils.isEmpty(distDexPath)) {
            return;
        }
        if (!isInternalUse && JConstants.SDK_VERSION_INT >= 440) {
            //Jcore440已经处理Android14，Jpush SDK无需要再处理
            return;
        }
        try {
            String dexMd5 = toHash(originDexPath);
            if (pluginCache.containsKey(dexMd5) && !TextUtils.equals(originDexPath, distDexPath)) {
                pluginCache.remove(dexMd5);
                File distDexFile = new File(distDexPath);
                if (distDexFile.exists()) {
                    distDexFile.delete();
                    Logger.d(TAG, "d d file success:" + distDexFile.getAbsolutePath());
                }
            }
        } catch (Throwable throwable) {
            Logger.w(TAG, "d dex f failed, " + throwable.getMessage());
        }
    }

    private static final Map<String, String> pluginCache = new ConcurrentHashMap<>();

    /**
     * 适配android14，将动态加载文件设置为只读模式
     *
     * @param context
     * @param dexFilePath
     * @return
     */
    private static String fixDyFile(Context context, String dexFilePath, boolean isInternalUse) {
        FileOutputStream outputStream = null;
        FileInputStream fileInputStream = null;
        try {
            if (Build.VERSION.SDK_INT < 34 || context.getApplicationInfo().targetSdkVersion < 34) {
                return dexFilePath;
            }
            if (!isInternalUse && JConstants.SDK_VERSION_INT >= 440) {
                //jcore440中已经完成android14适配，直接使用热更新文件
                return dexFilePath;
            }

            String dexMd5 = toHash(dexFilePath);
            if (pluginCache.containsKey(dexMd5)) {
                Logger.d(TAG, "use d f cache");
                return pluginCache.get(dexMd5);
            }
            String curProcessName = AndroidUtil.getCurProcessName(context);
            String pidMd5 = toHash(curProcessName);
            //vivo funtionOS 3.0 Lite版本存在文件名一样时多进程动态加载存在问题
            if (TextUtils.isEmpty(pidMd5)) {
                Logger.w(TAG, "process name to hash failed");
                return dexFilePath;
            }
            File dexFile = new File(dexFilePath);
            String pidFileMd5 = toHash(pidMd5 + dexFile.getName());
            if (TextUtils.isEmpty(pidFileMd5)) {
                Logger.w(TAG, "process + fileName to hash failed");
                return dexFilePath;
            }

            String distPath = context.getCacheDir() + File.separator + FOLDER;
            File tmpFile = new File(distPath, pidMd5 + File.separator + pidFileMd5 + ".d");
            if (tmpFile.exists()) {
                tmpFile.delete();
            }
            tmpFile.getParentFile().mkdirs();
            tmpFile.createNewFile();
            fileInputStream = new FileInputStream(dexFilePath);
            outputStream = new FileOutputStream(tmpFile);
            // 创建缓冲区
            byte[] buffer = new byte[8192];
            int bytesRead;

            // 从源文件读取数据，并将其写入目标文件
            while ((bytesRead = fileInputStream.read(buffer)) != -1) {
                outputStream.write(buffer, 0, bytesRead);
            }
            // Set the file to read-only first to prevent race conditions
            tmpFile.setReadOnly();
            pluginCache.put(dexMd5, tmpFile.getAbsolutePath());
            Logger.d(TAG, "fix d success, name: " + tmpFile.getName());
            return tmpFile.getAbsolutePath();
        } catch (Throwable throwable) {
            Logger.w(TAG, "fix d file failed, " + throwable.getMessage());
        } finally {
            Utils.closeQuietly(outputStream);
            Utils.closeQuietly(fileInputStream);
        }

        return dexFilePath;
    }

    //md5转化为string类型的字符串
    private static String toHexString(byte[] b) {
        StringBuilder sb = new StringBuilder(b.length * 2);
        for (int i = 0; i < b.length; i++) {
            sb.append(HEX_DIGITS[(b[i] & 0xf0) >>> 4]);
            sb.append(HEX_DIGITS[b[i] & 0x0f]);
        }
        return sb.toString();
    }

    private static String toHash(String source) {
        if (null == source || "".equals(source))
            return null;
        try {

            MessageDigest digest = MessageDigest.getInstance(Secure.MD5);

            digest.update(source.getBytes());
            return toHexString(digest.digest());
        } catch (Throwable e) {
        }
        return null;
    }

}
