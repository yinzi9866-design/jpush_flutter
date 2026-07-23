package cn.jpush.android.dy;

import android.annotation.TargetApi;
import android.app.Application;
import android.content.Context;
import android.os.Build;
import android.text.TextUtils;

import java.io.Closeable;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;

import cn.jpush.android.helper.JCoreHelper;
import cn.jpush.android.helper.Logger;
import cn.jpush.android.local.JPushConstants;
import dalvik.system.BaseDexClassLoader;

import static cn.jpush.android.dy.PluginInstallUtil.FOLDER;

public class ThirdDexClassLoader extends ClassLoader {
    private static final String TAG = "ThirdDexClassLoader";
    private ThirdBaseDexClassLoader parentClassLoader;
    private static final String ASSETS_BASE_PATH = "jpush";

    public ThirdDexClassLoader(String dexPath, File optimizedDirectory, String librarySearchPath, ClassLoader parentClassLoader) {
        super(parentClassLoader);
        Logger.d(TAG, "init cl...start");
        this.parentClassLoader = new ThirdBaseDexClassLoader(dexPath, optimizedDirectory, librarySearchPath, ThirdDexClassLoader.class.getClassLoader());
    }

    @Override
    public Class<?> findClass(String var1) throws ClassNotFoundException {
        return this.parentClassLoader.findClass(var1);
    }


    private static void setParent(ClassLoader var0, ClassLoader var1) {
        try {
            Field var2 = ClassLoader.class.getDeclaredField("parent");
            var2.setAccessible(true);
            var2.set(var0, var1);
        } catch (IllegalAccessException | NoSuchFieldException | IllegalArgumentException var3) {
            throw new RuntimeException(var3);
        }
    }

    private static ClassLoader createBasicClassLoader(Context context, String dexPath, File optimizedDirectory, String librarySearchPath) {
        String distDexPath = fixDyFile(context, dexPath);
        ThirdDexClassLoader myDexClassLoader = new ThirdDexClassLoader(distDexPath, optimizedDirectory, librarySearchPath,thirdClassLoader!=null?thirdClassLoader:Context.class.getClassLoader());
        setParent(ThirdDexClassLoader.class.getClassLoader(), myDexClassLoader);
        deleteDexFileAfterLoad(context, dexPath, distDexPath);
        return myDexClassLoader;
    }
    private static ClassLoader createThirdClassLoader(Context context, String dexPath, File optimizedDirectory, String librarySearchPath) {
        String distDexPath = fixDyFile(context, dexPath);
        ThirdDexClassLoader myDexClassLoader = new ThirdDexClassLoader(distDexPath, optimizedDirectory, librarySearchPath, Context.class.getClassLoader());
        setParent(basicClassLoader==null?ThirdDexClassLoader.class.getClassLoader():basicClassLoader, myDexClassLoader);
        deleteDexFileAfterLoad(context, dexPath, distDexPath);
        return myDexClassLoader;
    }

    private static String THIRD_LOCAL_NAME;

    public static String getThirdLocalName(){
        try{
            if(!TextUtils.isEmpty(THIRD_LOCAL_NAME)){
                return THIRD_LOCAL_NAME;
            }
            int thirdPuginId = getThirdPuginId();
            String lowerManufacturer =getLowerCase();
            THIRD_LOCAL_NAME = thirdPuginId + "-version-" + lowerManufacturer + "-v" + JPushConstants.SDK_VERSION_NAME + ".bks";
        }catch (Throwable throwable){

        }
        return THIRD_LOCAL_NAME;
    }
    public static boolean localFileExist(Context context){
        try{
            if(context == null || context.getAssets() == null){
                return false;
            }
            String thirdLocalName = getThirdLocalName();
            if(!TextUtils.isEmpty(thirdLocalName)){
                String[] list = context.getAssets().list(ASSETS_BASE_PATH);
                if(list!=null){
                    for (String name :list) {
                        if (name.equals(thirdLocalName)) {
                            return true;
                        }
                    }
                }
            }
        }catch (Throwable throwable){

        }
        return false;
    }
    private static Integer THIRD_PLUGIN_ID;
    public static int getThirdPuginId() {
        if(THIRD_PLUGIN_ID!=null){
            return THIRD_PLUGIN_ID.intValue();
        }
        int id = 0;
        try {
            String lowerManufacturer = getLowerCase();
            if ("huawei".equals(lowerManufacturer) || "honor".equals(lowerManufacturer)) {
                id = 2002;
            } else if ("xiaomi".equals(lowerManufacturer)) {
                id = 2001;
            } else if ("oppo".equals(lowerManufacturer)) {
                id = 2004;
            } else if ("vivo".equals(lowerManufacturer)) {
                id = 2005;
            } else if ("meizu".equals(lowerManufacturer)) {
                id = 2003;
            }
        } catch (Throwable throwable) {

        }
        THIRD_PLUGIN_ID = id;
        return id;
    }
    public static int getLocalVersion(Context context){
        if(localFileExist(context)){
            return JPushConstants.SDK_VERSION_CODE;
        }
        return 0;
    }

    public static void update(Context context){
        int thirdPuginId = getThirdPuginId();
        if(thirdPuginId>0){
            UpdatePluginManager.getInstance().start(context,thirdPuginId,null);
        }
    }

    private static boolean called;
    public static void attachBaseContext(Context context) {
        try {
            //该接口只能调用一次
            if(called){
                Logger.e(TAG,"[failed]repeat call");
                return;
            }
            called = true;
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.ICE_CREAM_SANDWICH) {
                Logger.ee(TAG,"not support this device,os is "+Build.VERSION.SDK_INT+" less 14");
                return;
            }

            long millis = System.currentTimeMillis();
            File basicdex = context.getDir("jpush_third_basic_dex", Context.MODE_PRIVATE);
            File basicLib = context.getDir("jpush_third_basic_lib", Context.MODE_PRIVATE);
            String basicDexName = "2000-version-basic-v" + JPushConstants.SDK_VERSION_NAME;
            String basicDexPath = copyAssetsFile(context, ASSETS_BASE_PATH+File.separator + basicDexName + ".bks", basicDexName + ".dex");
            //优先检查basic的可用性，如果没有，则所有的三方插件包均不动态加载
            if (TextUtils.isEmpty(basicDexPath)) {
                Logger.e(TAG, "not found basic bks");
                return;
            }
            Logger.d(TAG,"copy  basic bks use time:"+(System.currentTimeMillis()-millis));
            millis = System.currentTimeMillis();
            //加载basic,在所有4.0以上的设备都需要加载。控制三方插件是否加载即可
            basicClassLoader = createBasicClassLoader(context, basicDexPath, basicdex, basicLib.getAbsolutePath());
            Logger.d(TAG,"load basic bks use time:"+(System.currentTimeMillis()-millis)+",obj:"+basicClassLoader);
            millis = System.currentTimeMillis();
            loadThirdDex(context);
            Logger.d(TAG,"third use time:"+(System.currentTimeMillis()-millis));
        } catch (Throwable throwable) {
//            throwable.printStackTrace();
        }
    }
    private static ClassLoader basicClassLoader;
    private static ClassLoader thirdClassLoader;


    private static String getLowerCase(){
        String manufacturer = Build.MANUFACTURER;
        String lowerCase = manufacturer.toLowerCase();
        if("oneplus".equals(lowerCase)||"realme".equals(lowerCase)){
            return "oppo";
        }
        return lowerCase;
    }


    public static void loadThirdDex(Context context){
        try{
            String lowerManufacturer = getLowerCase();
            int id = getThirdPuginId();
            if (id == 0) {
                Logger.dd(TAG, "unkown manufacturer:" + lowerManufacturer);
                return;
            }
            //获取下载插件
            String thirdDexPath = getDexPath(context,id);
            if (TextUtils.isEmpty(thirdDexPath)) {
                //从assets中拷贝
                if(!localFileExist(context)){
                    Logger.ww(TAG, "not found " + id + " dex in assets");
                    return;
                }
                String assetdistName =getDistName(context,id);
                File cacheDir = context.getCacheDir();
                File pluginFile = new File(cacheDir, assetdistName);
                //已经拷贝过，说明曾经加载过了。可以直接加载,未拷贝则在三方管理器启动时进行加载
                if(!pluginFile.exists()){
//                    fetureLoad(context);
                    return;
                }
                thirdDexPath = pluginFile.getAbsolutePath();
                Logger.dd(TAG,"load from local");
            }else{
                Logger.dd(TAG,"load from cloud");
            }
            loadSync(context,thirdDexPath,id);
        }catch (Throwable throwable){
            Logger.ww(TAG,"load third failed:"+throwable.getMessage());
        }

    }

    private static void fetureLoad(Context context){
        try{
            FutureTask<ClassLoader> future = new FutureTask<>(new LoadAsync(context));
            if(JCoreHelper.getJCoreSDKVersionInt() >=238 && JCoreHelper.getJPushSDKVersionInt()>=366)//238才支持线程优化调度方案
                JCoreHelper.futureExecutor(context, future);
            else
                new Thread(future).start();
            ClassLoader classLoader = future.get(500, TimeUnit.MILLISECONDS);
            if(classLoader!=null){
                Logger.dd(TAG,"future load success");
            }
        }catch (Throwable throwable){
            Logger.dd(TAG,"feture load failed:"+throwable.getMessage());
        }

    }

    public static synchronized void loadByJPush(Context context){
        Logger.d(TAG,"[loadByJPush]");
        if(thirdClassLoader!=null){
            Logger.dd(TAG,"has load in attachBaseContext");
            return;
        }
        int id = getThirdPuginId();
        if(id==0){
            Logger.dd(TAG,"[loadByJPush] not support this device");
            return;
        }
        String assetdistName = getDistName(context,id);
        String assetSrcName = ASSETS_BASE_PATH+File.separator + getThirdLocalName();
        String thirdDexPath = copyAssetsFile(context, assetSrcName, assetdistName);
        if (TextUtils.isEmpty(thirdDexPath)) {
            Logger.e(TAG, "not found " + id + " dex");
            return;
        }
        loadSync(context,thirdDexPath,id);

    }

    static class LoadAsync implements Callable<ClassLoader> {
        private Context context;
        public LoadAsync(Context context){
            this.context = context;
        }
        @Override
        public ClassLoader call() throws Exception {
            loadByJPush(context);
            return thirdClassLoader;
        }
    }

    private static void loadSync(Context context,String thirdDexPath,int id){
        Logger.dd(TAG, "[loadSync] load third:" + id);
        Logger.d(TAG, "dex path:" + thirdDexPath);
        String lowerManufacturer = getLowerCase();
        File thirdDex = context.getDir("jpush_" + lowerManufacturer + "_dex", Context.MODE_PRIVATE);
        File thirdLib = context.getDir("jpush_" + lowerManufacturer + "_lib", Context.MODE_PRIVATE);
        //加载对应厂商的包
        thirdClassLoader = createThirdClassLoader(context, thirdDexPath, thirdDex, thirdLib.getAbsolutePath());
    }

    public static void tryloadInThread(Context context,String filePath){
        try{
            if(JCoreHelper.getJCoreSDKVersionInt() >= 238 && JCoreHelper.getJPushSDKVersionInt()>=366)//238才支持线程优化调度方案
                JCoreHelper.futureExecutor(context, new TryLoadThread(context, filePath));
            else
                new Thread(new TryLoadThread(context,filePath)).start();
        }catch (Throwable throwable){
            Logger.ww(TAG,"[tryloadInThread] failed:"+throwable.getMessage());
        }
    }
    static class TryLoadThread implements Runnable{
        private String filePath;
        private Context context;
        public TryLoadThread(Context context,String filePath){
            this.context = context;
            this.filePath = filePath;
        }
        @Override
        public void run() {
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.ICE_CREAM_SANDWICH) {
                    Logger.d(TAG,"try load file:"+filePath);
                    String lowerManufacturer = getLowerCase();
                    File thirdDex = context.getDir("jpush_" + lowerManufacturer + "dex", Context.MODE_PRIVATE);
                    File thirdLib = context.getDir("jpush_" + lowerManufacturer + "lib", Context.MODE_PRIVATE);
                    String distDexPath = fixDyFile(context, filePath);
                    new BaseDexClassLoader(distDexPath,thirdDex,thirdLib.getAbsolutePath(),ClassLoader.getSystemClassLoader());
                    deleteDexFileAfterLoad(context, filePath, distDexPath);
                }
            }catch (Throwable throwable){
                Logger.e(TAG,"try load failed:"+throwable.getMessage());
            }
        }
    }

    /**
     * 完成classLoader加载后，立即将临时动态文件删除操作
     * @param context
     * @param originDexPath
     * @param distDexPath
     */
    private static void deleteDexFileAfterLoad(Context context, String originDexPath, String distDexPath){
        //仅android14及以上设备才需要处理
        if(Build.VERSION.SDK_INT<34 || context.getApplicationInfo().targetSdkVersion<34){
            return ;
        }
        if(TextUtils.isEmpty(originDexPath) || TextUtils.isEmpty(distDexPath)){
            return;
        }
        try {
            String dexMd5 = StringUtil.toHash(originDexPath);
            if (pluginCache.containsKey(dexMd5) && !TextUtils.equals(originDexPath, distDexPath)){
                pluginCache.remove(dexMd5);
                File distDexFile = new File(distDexPath);
                if(distDexFile.exists()){
                    distDexFile.delete();
                    Logger.d(TAG,"d d file success:"+distDexFile.getAbsolutePath());
                }
            }
        }catch (Throwable throwable){
            Logger.w(TAG, "d dex f failed, " +  throwable.getMessage());
        }
    }

    private static Map<String, String> pluginCache = new ConcurrentHashMap<>();

    /**
     * 适配android14，将动态加载文件设置为只读模式
     * @param context
     * @param dexFilePath
     * @return
     */
    private static String fixDyFile(Context context, String dexFilePath){
        FileOutputStream outputStream = null;
        FileInputStream fileInputStream = null;
        try{
            String dexMd5 = StringUtil.toHash(dexFilePath);
            if(Build.VERSION.SDK_INT<34 || context.getApplicationInfo().targetSdkVersion<34){
                return dexFilePath;
            }
            if(pluginCache.containsKey(dexMd5)){
                Logger.d(TAG, "use d f cache");
                return pluginCache.get(dexMd5);
            }
            String curProcessName = getCurProcessName(context);
            String pidMd5 = StringUtil.toHash(curProcessName);
            //vivo funtionOS 3.0 Lite版本存在文件名一样时多进程动态加载存在问题
            if(TextUtils.isEmpty(pidMd5)){
                Logger.w(TAG,"process name to hash failed");
                return dexFilePath;
            }
            File dexFile = new File(dexFilePath);
            String pidFileMd5 = StringUtil.toHash(pidMd5+dexFile.getName());
            if(TextUtils.isEmpty(pidFileMd5)) {
                Logger.w(TAG, "process + fileName to hash failed");
                return dexFilePath;
            }

            String distPath = context.getCacheDir() + File.separator + FOLDER;
            File tmpFile = new File(distPath,pidMd5+File.separator+pidFileMd5 + ".d");
            if(tmpFile.exists()){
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
        }catch (Throwable throwable){
            Logger.w(TAG, "fix d file failed, " + throwable.getMessage());
        }finally {
            closeQuietly(outputStream);
            closeQuietly(fileInputStream);
        }

        return dexFilePath;
    }

    private static void closeQuietly(Closeable closeable){
        if (closeable != null){
            try {
                closeable.close();
            } catch (Throwable e) {}
        }
    }

    private static String getDexPath(Context context,int pluginId){
        PluginInfo pluginInfo = PluginHelper.getPluginInfoUse(context, pluginId);
        if (null == pluginInfo) {
            return null;
        }
        //比对版本号，本地版本大于插件版本，则使用本地并清除缓存的插件版本
        boolean checkLocalVcode = checkLocalVcode(context,pluginInfo);
        if(!checkLocalVcode){
            return null;
        }
        String path = null;
        File installInfo = PluginHelper.getInstallFile(context, pluginInfo, true);
        if (null != installInfo) {
            path = installInfo.getAbsolutePath();
            Logger.d(TAG, "p:" + path);
        }
        return path;
    }
    private static boolean checkLocalVcode(Context context,PluginInfo pluginInfo){
        try{
            int parseInt = getLocalVersion(context);
            Logger.d(TAG,"p c vc:"+parseInt+",p vc:"+pluginInfo.vcode);
            if(parseInt>=pluginInfo.vcode){
                PluginHelper.clearPlugin(context,pluginInfo);
                return false;
            }
        }catch (Throwable throwable){

        }
        return true;
    }
    private static String copyAssetsFile(Context context, String fileName, String distName) {
        if (context == null || context.getAssets() == null) {
            return "";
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

            // 使用缓冲区读取和写入文件
            while ((bytesRead = inputStream.read(buffer)) != -1) {
                outputStream.write(buffer, 0, bytesRead);
            }

        } catch (IOException e) {
            Logger.ww(TAG, "Copying assets file failed: " + e.getMessage());
            if (pluginFile.exists()) {
                pluginFile.delete();
            }
            return null;
        }
        return pluginFile.getAbsolutePath();
    }

    private static String getDistName(Context context,int id){
        String curProcessName = getCurProcessName(context);
        return StringUtil.toHash(curProcessName+id+ "-v" + JPushConstants.SDK_VERSION_NAME)+".dex";
    }
    private static String curProcessName;
    private static String getCurProcessName(Context context){
        if (!TextUtils.isEmpty(curProcessName)){
            return curProcessName;
        }
        try {
            //1)通过Application的API获取当前进程名
            if (Build.VERSION.SDK_INT >= 28) {
                curProcessName = Application.getProcessName();
                if(!TextUtils.isEmpty(curProcessName)){
                    return curProcessName;
                }
            }

            //2)通过反射ActivityThread获取当前进程名
            try {
                final Method declaredMethod = Class.forName("android.app.ActivityThread", false, Application.class.getClassLoader())
                        .getDeclaredMethod("currentProcessName", (Class<?>[]) new Class[0]);
                declaredMethod.setAccessible(true);
                final Object invoke = declaredMethod.invoke(null, new Object[0]);
                if (invoke instanceof String) {
                    curProcessName = (String) invoke;
                    if(!TextUtils.isEmpty(curProcessName)){
                        return curProcessName;
                    }
                }
            } catch (Throwable e) {
            }

            //3)通过ActivityManager获取当前进程名
            curProcessName = getCurProcessNameByCmd();

        } catch (Throwable var6) {
            Logger.ww(TAG, "#unexcepted - getCurProcessName failed:" + var6.getMessage());
        }
        Logger.d(TAG,"curProcessName:"+curProcessName);
        return curProcessName;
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

    @TargetApi(Build.VERSION_CODES.ICE_CREAM_SANDWICH)
    private static class ThirdBaseDexClassLoader extends BaseDexClassLoader {

        private ThirdBaseDexClassLoader(String dexPath, File optimizedDirectory, String librarySearchPath, ClassLoader parent) {
            super(dexPath, optimizedDirectory, librarySearchPath, parent);
        }

        public Class<?> findClass(String var1) throws ClassNotFoundException {
            return super.findClass(var1);
        }
    }
}
