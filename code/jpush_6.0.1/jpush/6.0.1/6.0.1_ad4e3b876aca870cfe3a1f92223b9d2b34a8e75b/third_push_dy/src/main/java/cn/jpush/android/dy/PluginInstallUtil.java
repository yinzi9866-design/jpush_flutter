package cn.jpush.android.dy;

import android.content.Context;
import android.text.TextUtils;

import java.io.File;
import cn.jpush.android.helper.Logger;


/**
 * Created by Ivanwu on 2017/9/8.
 * 策略：根据策略，插件共分为3种：1、本地assets的插件；2、插件目录下的插件；3、网络下载的缓存插件。
 * 具体的加载策略：
 * 1、加载时首先检查网络下载的缓存的插件，检查通过后，会将该缓存的插件移到插件目录；
 * 2、假如第一步中缓存的插件检查失败后，会到插件目录下加载上次加载成功的插件；
 * 3、上述都失败后，会加载本地assets的插件；
 */

public class PluginInstallUtil {
    private static final String TAG = "PIU";

    private static final String LIB_PATH = "o";
    private static final String ODEX_PATH = "ox";
    public static final String FOLDER = ".p";

    public static boolean validatePlugin(File file, PluginInfo pluginInfo, boolean isCheckMd5) {
        //1.插件文件是否存在
        //2.插件文件是否可读
        if (!file.exists() || !file.canRead()) {
            Logger.e(TAG, "p :" + file.getAbsolutePath() + " not.");
            return false;
        }

        if (isCheckMd5) {
            //3.检查插件md5是否相符,不符合时需要删除
            //RSA解密出md5值
            //String md5 = RSAUtils.decryptContent(pluginInfo.getMd5());
            if (TextUtils.isEmpty(pluginInfo.md5)) {
                Logger.e(TAG, "p M error.");
                return false;

            }

            String pluginMd5 = StringUtil.getFileMD5(file.getAbsolutePath());
            if (TextUtils.isEmpty(pluginMd5)) {
                Logger.e(TAG, "g p M f.");
                return false;
            }
            if (!pluginInfo.md5.equalsIgnoreCase(pluginMd5)) {
                file.delete();
                Logger.e(TAG, "p M not m, c m: " + pluginInfo.md5 + ", b f m:" + pluginMd5);
                return false;
            }
        }
        return true;

    }


    public static File getRealFile(Context context, String md5, int pluginId, int version) {

        String name = getName(md5, pluginId + "", version);

        return new File(context.getFilesDir() + File.separator + FOLDER, name);
    }

    private static String getName(String md5, String pluginId, int version) {
        String name = md5;
        if (TextUtils.isEmpty(name)) {
            name = pluginId + version;
        }
        return  "."+name;
    }

}
