package cn.jpush.android.util;

import android.content.Context;
import android.os.Environment;
import android.text.TextUtils;
import android.util.Log;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.UnsupportedEncodingException;
import java.util.Arrays;
import java.util.Comparator;

import cn.jpush.android.briage.JPushGobal;
import cn.jpush.android.helper.Logger;
import cn.jpush.android.inapp.helper.InAppTplHelper;
import cn.jpush.android.local.JPushConstants;

public class FileUtils {
    private static final String TAG = "FileUtils";
    private static final String HEADER = "j-c-o-r-e-";
    public static final int MAX__RICH_FILE_NUM = 10;
    private static final String UTF_8 = "UTF-8";
    public static final int MAX_H5_TEMPLATE_NUM = 20;
    public static final String RICH = "rich";
    public static final String H5_TEMPLATES = "h5_tpls";//h5模板资源目录
    public static final String H5_TPL_IMAGE_RES = "h5_tpl_imgs";//h5模板html图片资源目录
    public static final String H5_NOTIFY_INAPP_IMG = "h5_noti_imgs";//通知转inapp图片资源目录
    public static final String INAPP_IMG = "inapp_imgs";//inapp图片资源目录

    public static Object readObject(File file) throws Exception {
        if (file == null || !file.exists() || file.isDirectory()) {
            return null;
        }
        ObjectInputStream is = null;
        try {
            is = new ObjectInputStream(new FileInputStream(file));
            return is.readObject();
        } finally {
            Utils.closeQuietly(is);
        }
    }


    public static boolean saveObject(File file, Object object) {
        if (file == null || file.isDirectory()) {
            Logger.w(TAG, "file should not be null or a directory");
            return false;
        }
        ObjectOutputStream os = null;
        try {
            createFileIfNeed(file);
            os = new ObjectOutputStream(new FileOutputStream(file));
            os.writeObject(object);
            return true;
        } catch (Throwable e) {
            Logger.w(TAG, "save to file exception:" + e + " path = " + file.getAbsolutePath());
            return false;
        } finally {
            Utils.closeQuietly(os);
        }
    }

    /**
     * 如果文件不存在则为其创建目录和文件
     */
    public static void createFileIfNeed(File file) {
        if (file != null && !file.exists()) {
            File parent = file.getParentFile();
            if (parent != null && !parent.exists()) {
                parent.mkdirs();
            }
            try {
                file.createNewFile();
            } catch (Throwable ignore) {
            }
        }
    }

    public static boolean isFileExist(String path) {
        if (TextUtils.isEmpty(path)) {
            return false;
        }
        try {
            File file = new File(path);
            return file.exists();
        } catch (Throwable e) {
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

    public static String getDirectoryRichPush(Context context, String name) {
        try {
            if (AndroidUtil.isSdcardExist() && !JPushConstants.IG) {
                String sdPath = context.getExternalFilesDir(Environment.DIRECTORY_PICTURES).getAbsolutePath();
                String kkpath = sdPath + File.separator + name + File.separator;
                File file = new File(kkpath);
                if (!file.exists()) {
                    file.mkdirs();
                }
                return kkpath;
            } else {
                deleteOldDir(context, RICH, MAX__RICH_FILE_NUM, null);
                return getStorageDir(context, RICH + File.separator + name);
            }
        } catch (Throwable e) {
//            e.printStackTrace();
        }
        return "";
    }

    public static void deleteFile(Context context, String msgId) {
        try {
            String path = getDirectoryH5Template(context, InAppTplHelper.FILE_NAME_PRE + msgId, 0, false);
            File dir = new File(path);
            deleteDirectory(dir);
        } catch (Throwable throwable) {
            Logger.ee(TAG, "delete file throwable" + throwable);
        }

    }

    /**
     * 获取h5模板下载缓存目录
     *
     * @param context
     * @return
     */
    public static String getDirectoryH5Template(Context context, String name, int maxFileNumb) {
        return getDirectoryH5Template(context, name, maxFileNumb, true);
    }

    public static String getDirectoryH5Template(Context context, String name, int maxFileNumb, boolean deleDir) {
        try {
            if (context == null) return null;

            String desPath = "";
            File desFile = null;
            if (AndroidUtil.isSdcardExist() && !JPushConstants.IG) {
                String sdPath = context.getExternalFilesDir(Environment.DIRECTORY_PICTURES).getAbsolutePath();
                desPath = sdPath + File.separator + name + File.separator;
                desFile = new File(desPath);
                if (!desFile.exists()) {
                    desFile.mkdirs();
                }
            } else {
                desPath = getStorageDir(context, name + File.separator);
            }
            if (deleDir) {
                deleteOldDir(context, name, maxFileNumb, desFile);
            }
            return desPath;
        } catch (Throwable e) {
//            e.printStackTrace();
        }
        return "";
    }

    public static String getDirectoryBigPicPath(Context context, String developerPath) {
        try {
            String exStorageDir = null;
            if (AndroidUtil.isSdcardExist() && !JPushConstants.IG) {
                exStorageDir = context.getExternalFilesDir(Environment.DIRECTORY_PICTURES).getAbsolutePath();
            } else {
                exStorageDir = context.getFilesDir().getAbsolutePath();
            }
            String srcPath = exStorageDir + File.separator + developerPath;
            File file = new File(srcPath);
            if (file.exists()) {
                return srcPath;
            } else {
                Logger.ww(TAG, "Can't find developer picture resource in SDCard.");
                return "";
            }
        } catch (Throwable e) {
            Logger.ww(TAG, "Get developer picture resource failed." + e);
//            e.printStackTrace();
            return "";
        }
    }

    public static String getFileNameFromUrl(String fileName, boolean isUseTimeForName) {
        if (TextUtils.isEmpty(fileName)) return "";

        int paramIdx = fileName.indexOf("?");
        if (paramIdx > 0) {//支持带参url
            fileName = fileName.substring(0, paramIdx);
            if (TextUtils.isEmpty(fileName)) return "";
        }
        if (isUseTimeForName) {
            return InAppTplHelper.SAVE_FILE_NAME_PRE + System.currentTimeMillis();
        }
        return fileName.substring(fileName.lastIndexOf("/") + 1);
    }

    public static String read2Str(File file) {
        byte[] buffer = read2Bytes(file);
        if (buffer == null) {
            return null;
        }
        try {
            return dealReadStr(new String(buffer, UTF_8));
        } catch (UnsupportedEncodingException e) {
            return null;
        }
    }

    public static byte[] read2Bytes(File file) {
        if (file == null || !file.exists() || file.isDirectory()) {
            return null;
        }
        FileInputStream fis = null;
        try {
            fis = new FileInputStream(file);
            return Utils.readAvailable(fis);
        } catch (Throwable e) {
            return null;
        } finally {
            Utils.closeQuietly(fis);
        }
    }

    public static String read2Str(InputStream file) {
        byte[] buffer = read2Bytes(file);
        if (buffer == null) {
            return null;
        }
        try {
            return dealReadStr(new String(buffer, UTF_8));
        } catch (Throwable e) {
            return null;
        }
    }

    private static String dealReadStr(String str) {
        try {
            if (TextUtils.isEmpty(str)) {
                return str;
            }
            return hadHeader(str) ? change(str.substring(HEADER.length())) : str;
        } catch (Throwable e) {

        }
        return str;
    }

    public static boolean hadHeader(String str) {
        try {
            if (TextUtils.isEmpty(str)) {
                return false;
            }
            char[] data = str.toCharArray();
            char[] header = new char[HEADER.length()];
            if (data.length <= HEADER.length()) {
                return false;
            }
            for (int x = 0; x < HEADER.length(); x++) {
                header[x] = (char) (data[x] ^ 2000);
            }
            return HEADER.equals(new String(header));
        } catch (Throwable e) {

        }
        return false;
    }

    public static byte[] read2Bytes(InputStream file) {
        if (file == null) {
            return null;
        }
        try {
            return Utils.readAvailable(file);
        } catch (Throwable e) {
            Log.d(TAG, "can't read, give up read. e:" + e);
            return null;
        }
    }

    public static boolean save(String path, String data) {
        return save(path, data, true);
    }

    public static boolean save(String path, String data, boolean isAddHeader) {
        try {
//            Logger.w("debug_117", "save isAddHeader" + isAddHeader);
//            Logger.w("debug_117", "save first data" + data);
            if (isAddHeader) {
                data = addHeader(data);
            }
//            Logger.w("debug_117", "save after data" + data);
            byte[] bytes = data != null ? data.getBytes(JPushGobal.ENCODING_UTF_8) : null;
            return save(path, bytes);
        } catch (Exception e) {
            Logger.w(TAG, "getBytes exception:" + e);
            return false;
        }
    }

    private static String addHeader(String str) {
        try {
            StringBuilder builder = new StringBuilder(str);
            builder.insert(0, HEADER);
            return change(builder.toString());
        } catch (Throwable throwable) {

        }
        return str;
    }

    public static String change(String str) {
        try {
            if (TextUtils.isEmpty(str)) {
                return str;
            }
            char[] data = str.toCharArray();
            for (int x = 0; x < data.length; x++) {
                data[x] = (char) (data[x] ^ 2000);
            }
            return new String(data);
        } catch (Throwable throwable) {

        }
        return str;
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
            Utils.closeQuietly(fos);
        }
    }

    public static boolean createHtmlFile(String filePath, String content) {
        Logger.v(TAG, "action:createHtmlFile - filePath:" + filePath + ", content:" + content);

        if (!TextUtils.isEmpty(content)) {
            return save(filePath, content, false);
        }
        return false;
    }


    public static boolean createImgFile(String filePath, byte[] buffer) {
        if (buffer != null && buffer.length > 0) {
            return save(filePath, buffer);
        }
        return false;
    }

    private static void deleteOldDir(Context context, String fileName, int maxFileNumb, File desFile) {
        File file = desFile;
        if (desFile == null) {
            file = inFiles(context, fileName);
        }
        if (file == null) {
            return;
        }
        if (file.exists() && file.isDirectory()) {
            File[] files = file.listFiles();
            if (files != null) {
                if (files.length > maxFileNumb) {
                    Arrays.sort(files, new Comparator<File>() {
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
                    deleteDirectory(files[files.length - 1]);
                }
            }
        }
    }

    /**
     * Delets a dir recursively deleting anything inside it.
     *
     * @param dir The dir to delete
     * @return true if the dir was successfully deleted
     */
    public static boolean deleteDirectory(File dir) {
        try {
            if (!dir.exists()) return false;
            if (dir.isFile()) {
                return dir.delete();
            }
            String[] files = dir.list();
            if (files != null) {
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
}
