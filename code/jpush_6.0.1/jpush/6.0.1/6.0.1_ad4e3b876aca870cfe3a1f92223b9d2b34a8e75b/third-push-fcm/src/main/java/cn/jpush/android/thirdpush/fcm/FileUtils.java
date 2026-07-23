package cn.jpush.android.thirdpush.fcm;

import android.content.Context;
import android.os.Environment;
import android.text.TextUtils;

import java.io.Closeable;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.Arrays;
import java.util.Comparator;

import cn.jpush.android.helper.Logger;
import cn.jpush.android.local.JPushConstants;

/**
 * 将Push主库工具类移动过来，主要是为了兼容厂商包与push包的升级不一致场景
 */

public class FileUtils {
    private static final String TAG = "FileUtils";

    public static final int MAX__RICH_FILE_NUM = 10;
    public static final String RICH = "rich";

    /**
     * 如果文件不存在则为其创建目录和文件
     */
    public static void createFileIfNeed(File file){
        if (file != null && !file.exists()){
            File parent = file.getParentFile();
            if (parent != null && !parent.exists()){
                parent.mkdirs();
            }
            try {
                file.createNewFile();
            } catch (Throwable ignore) {
            }
        }
    }

    public static boolean isFileExist(String path){
        if (TextUtils.isEmpty(path)){
            return false;
        }
        try {
            File file = new File(path);
            return file.exists();
        } catch (Throwable e){
            Logger.w(TAG, "FileUtils e:" + e);
            return false;
        }
    }

    /**
     * 获取app files目录下的文件，主要为了统一处理context.getFilesDir()在某些API上返回null的问题，避免NPE
     */
    public static File inFiles(Context context, String file) {
        if (context != null) {
            File filesDir = context.getFilesDir();
            if (filesDir != null) {
                return new File(filesDir, file);
            }
        }
        Logger.w(TAG, "can't get file :" + file);
        return null;
    }

    public static String getStorageDir(Context context, String name) {
        try {
            File dir = inFiles(context, name);
            if (dir == null) {
                Logger.w(TAG, name + " can't be null");
                return "";
            }
            if (dir.isFile()) {  //文件强制改成目录
                dir.delete();
            }
            if (!dir.exists()) {
                dir.mkdirs();
            }
            return dir.getAbsolutePath() + File.separator;
        } catch (Throwable e) {
            return "";
        }
    }

    private static boolean isSdcardExist() {
        boolean ret = false;
        if(!JPushConstants.IG) {
            try {
                ret = Environment.getExternalStorageState().equals(Environment.MEDIA_MOUNTED);
            } catch (Throwable e) {
                Logger.w(TAG, "isSdcardExist exception: " + e);
            }
            if (!ret) {
                Logger.d(TAG, "SDCard is not mounted");
            }
        }
        return ret;
    }

    public static String getDirectoryRichPush(Context context, String name) {
        try {
            if (isSdcardExist()&&!JPushConstants.IG) {
                String sdPath = context.getExternalFilesDir(Environment.DIRECTORY_PICTURES).getAbsolutePath();
                String kkpath = sdPath + File.separator + name + File.separator;
                File file = new File(kkpath);
                if (!file.exists()) {
                    file.mkdirs();
                }
                return kkpath;
            }else{
                deleteOldDir(context, RICH, MAX__RICH_FILE_NUM, null);
                return getStorageDir(context, RICH + File.separator + name);
            }
        } catch (Throwable e) {
//            e.printStackTrace();
        }
        return "";
    }


    public static String getDirectoryBigPicPath(Context context, String developerPath) {
        try {
            if (isSdcardExist()&&!JPushConstants.IG) {
                String exStorageDir = context.getExternalFilesDir(Environment.DIRECTORY_PICTURES).getAbsolutePath();
                String srcPath = exStorageDir + File.separator + developerPath;
                File file = new File(srcPath);
                if (file.exists()) {
                    return srcPath;
                } else {
                    Logger.ww(TAG, "Can't find developer picture resource in SDCard.");
                    return "";
                }
            }
        } catch (Throwable e) {
            Logger.ww(TAG, "Get developer picture resource failed."+e);
//            e.printStackTrace();
            return "";
        }
        return "";
    }

    private static boolean save(String path, byte[] data) {
        if (TextUtils.isEmpty(path)) {
            return false;
        }
        if (data == null) {
            data = new byte[0];
        }
        FileOutputStream fos = null;
        try {
            File file = new File(path);
            createFileIfNeed(file);
            fos = new FileOutputStream(file);
            fos.write(data);
            return true;
        } catch (Exception e) {
            Logger.w(TAG, "save to file exception:" + e + " path = " + path);
            return false;
        } finally {
            closeQuietly(fos);
        }
    }

    public static boolean createImgFile(String filePath, byte[] buffer) {
        if (buffer != null && buffer.length > 0) {
            return save(filePath, buffer);
        }
        return false;
    }
    private static void deleteOldDir(Context context, String fileName, int maxFileNumb, File desFile) {
        File file = desFile;
        if(desFile == null){
            file = inFiles(context, fileName);
        }
        if (file == null){
            return;
        }
        if(file.exists() && file.isDirectory()) {
            File[] files = file.listFiles();
            if(files!=null){
                if (files.length > maxFileNumb) {
                    Arrays.sort( files, new Comparator<File>()
                    {
                        public int compare(File o1, File o2) {

                            if (o1.lastModified() > o2.lastModified()) {
                                return -1;
                            } else if (o1.lastModified() < o2.lastModified()) {
                                return +1;
                            } else {
                                return 0;
                            }
                        }

                    });
                    deleteDirectory(files[files.length -1]);
                }
            }
        }
    }

    /**
     * Delets a dir recursively deleting anything inside it.
     * @param dir The dir to delete
     * @return true if the dir was successfully deleted
     */
    public static boolean deleteDirectory(File dir) {
        try {
            if(!dir.exists()) return false;
            if(dir.isFile()){
                return dir.delete();
            };
            String[] files = dir.list();
            if(files!=null){
                for (String file : files) {
                    File f = new File(dir, file);
                    if (f.isDirectory()) {
                        deleteDirectory(f);
                    } else {
                        f.delete();
                    }
                }
            }
            return dir.delete();
        } catch (Exception e) {
            Logger.e(TAG, "Delete dir error");
            return false;
        }
    }

    public static void closeQuietly(Closeable closeable){
        if (closeable != null){
            try {
                closeable.close();
            } catch (IOException e) {
//                e.printStackTrace();
            }
        }
    }

    /**
     * 获取文件后缀名，格式：.png，支持带参数url获取 http://xxx.png?abc=123
     * @param url
     * @return
     */
    public static String getFileFormatFromUrl(String url) {
        if (TextUtils.isEmpty(url)) return "";

        try {
            int paramIdx = url.indexOf("?");
            if (paramIdx > 0) {//带参url
                url = url.substring(0, paramIdx);
                if (TextUtils.isEmpty(url)) return "";
            }

            url = url.substring(url.lastIndexOf("."));
        }catch (Throwable t){
            url = "";
        }

        return url;
    }

    public static boolean checkValidImageUrl(String url) {
        if (TextUtils.isEmpty(url)) {
            return false;
        }
        boolean ret = false;
        try {
            url = url.trim();
            String ptn = "^https?(.*)\\.(png|jpg|jpeg)(\\?.*)?$";//支持带参数图片下载 since395
            ret = url.matches(ptn);
            if (!ret) {
                Logger.w(TAG, "Invalid url - " + url);
            }
        }catch (Throwable t){
        }
        return ret;
    }
}
