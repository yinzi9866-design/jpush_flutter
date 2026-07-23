package cn.jpush.android.notification;

import android.content.Context;
import android.text.TextUtils;

import java.util.ArrayList;

import cn.jpush.android.briage.JPushGobal;
import cn.jpush.android.helper.JPushReportHelper;
import cn.jpush.android.helper.Logger;
import cn.jpush.android.helper.ReportStateCode;
import cn.jpush.android.net.HttpManager;
import cn.jpush.android.util.AndroidUtil;
import cn.jpush.android.util.FileUtils;

public class RichHelper {
    private static final String TAG = "RichHelper";

    public static final String PARAM_JS_MODULE = "JPushWeb";
    public static boolean loadHtmlImageResources(ArrayList<String> list, Context context, String urlPrefix, String msgId, boolean isRichPush) {
        boolean totalSucceed = true;
        Logger.v(TAG, "action:loadHtmlImageResources - urlPrefix:" + urlPrefix);
        if (AndroidUtil.checkValidUrl(urlPrefix) && context != null
                && list.size() > 0 && !TextUtils.isEmpty(msgId)) {
            for (String name : list) {
                String urlpath = name;
                if (null != urlpath && (!urlpath.startsWith(JPushGobal.HTTP_PRE) && !urlpath.startsWith(JPushGobal.HTTPS_PRE))){ //if file name have http://, download it directly
                    urlpath = urlPrefix + name;
                }
                if (AndroidUtil.checkValidImageUrl(urlpath,false)) {
                    byte[] bytz = HttpManager.httpGet(context,urlpath,"notify_h_img", 5, 5000);
                    if (bytz != null) {
                        try {
                            String fileName = name;
                            String imgPrefix = "";
                            if (fileName.startsWith(JPushGobal.HTTP_PRE) || fileName.startsWith(JPushGobal.HTTPS_PRE)) {
                                //这里获取图片路径原因：富媒体html路径与图片路径不一致，http://xxxx.html / http://xxx/20210123/xxx.jpg，
                                //这样在handleRich方法中，则会出现本地图片找不到，富媒体显示出错（原因图片路径多了个日期，但保存时未日期目录） modify by llx 2021.1.23
                                imgPrefix = fileName.substring(0, fileName.lastIndexOf("/") + 1);
                                fileName = FileUtils.getFileNameFromUrl(fileName,false);
                            }
                            String filePath = !isRichPush ? FileUtils.getStorageDir(context, msgId) : FileUtils.getDirectoryRichPush(context, msgId);
                            if (!TextUtils.isEmpty(imgPrefix)) {
                                filePath = imgPrefix.replaceAll(urlPrefix, filePath);
                            }
                            filePath += fileName;


                            FileUtils.createImgFile(filePath, bytz);
                            Logger.v(TAG, "Succeed to load image - " + filePath);
                        } catch (Exception e) {
                            Logger.ww(TAG, "Write storage error,  create img file fail.", e);
                            totalSucceed = false;
                        }
                    } else {
                        JPushReportHelper.reportMsgActionResult(msgId, ReportStateCode.RESULT_TYPE_IMAGE_LOAD_FAIL, null, context);
                        totalSucceed = false;
                    }
                }else {
                    totalSucceed = false;
                }
            }
        }
        return totalSucceed;
    }

}
