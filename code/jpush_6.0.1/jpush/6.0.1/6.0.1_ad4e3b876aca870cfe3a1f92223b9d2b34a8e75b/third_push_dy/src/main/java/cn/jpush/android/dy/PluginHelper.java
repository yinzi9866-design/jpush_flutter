package cn.jpush.android.dy;

import android.content.Context;
import android.os.Bundle;

import java.io.File;
import java.util.HashMap;
import java.util.Map;

import cn.jpush.android.helper.Logger;


/**
 * Created by cloud on 18/4/12.
 */

public class PluginHelper {
    private static final String TAG = "PH";
    public static final String TYPE_USE = "use";
    private static Map<Integer,Bundle> pMap = new HashMap<Integer,Bundle>();

    public static File getInstallInfo(Context context, int pluginId) {
        try {

            PluginInfo pluginInfo = getPluginInfoUse(context, pluginId);
            File installInfo = getInstallFile(context, pluginInfo, true);
            return installInfo;
        } catch (Throwable throwable) {
            Logger.w(TAG, "getIIf error:" + throwable.getMessage());
        }
        return null;
    }

    public static PluginInfo getPluginInfoUse(Context context, int pluginId) {
        String configInfo = JPushExtConfigs.getExtensionConfig(context, pluginId, TYPE_USE);
        return PluginInfo.parsePluginInfo(configInfo);
    }
    public static void setPluginInfoUse(Context context, int pluginId,String data) {
        JPushExtConfigs.setExtensionConfig(context, pluginId, TYPE_USE,data);
    }

    /**
     * 得到插件文件
     * 有可能返回空，返回空是说明无插件或者插件不可用，请loadlocal
     *
     * @param context
     * @param pluginInfo
     * @return
     */
    public static File getInstallFile(Context context, PluginInfo pluginInfo, boolean isCheckMd5) {
        try {
            //1.检查插件目录是否已经存在
            if (pluginInfo == null) {
                return null;
            }
            File pluginFile = PluginInstallUtil.getRealFile(context, pluginInfo.md5, pluginInfo.pluginId, pluginInfo.vcode);
            Logger.d(TAG, "pF:" + pluginFile);

            boolean ret = PluginInstallUtil.validatePlugin(pluginFile, pluginInfo, isCheckMd5);
            if (ret) {
                return pluginFile;
            }
        } catch (Throwable throwable) {
            Logger.d(TAG, "gIF error:" + throwable.getMessage());
        }
        return null;
    }
    public static void clearPlugin(Context context,PluginInfo pluginInfo){
        try{
            Logger.d(TAG,"clearPlugin...");
            JPushExtConfigs.setExtensionConfig(context,pluginInfo.pluginId,PluginHelper.TYPE_USE,"");
            File realFile = PluginInstallUtil.getRealFile(context, pluginInfo.md5, pluginInfo.pluginId, pluginInfo.vcode);
            if(realFile.exists()){
                realFile.delete();
            }
        }catch (Throwable throwable){

        }
    }
}
