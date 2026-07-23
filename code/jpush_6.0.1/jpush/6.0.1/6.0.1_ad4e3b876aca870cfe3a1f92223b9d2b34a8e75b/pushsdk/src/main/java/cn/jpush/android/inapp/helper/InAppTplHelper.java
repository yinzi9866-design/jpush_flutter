package cn.jpush.android.inapp.helper;

import android.content.Context;
import android.net.Uri;
import android.text.TextUtils;

import org.json.JSONObject;

import java.io.File;
import java.io.FileInputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import cn.jpush.android.briage.JPushActionConstants;
import cn.jpush.android.briage.JPushGobal;
import cn.jpush.android.helper.JPushReportHelper;
import cn.jpush.android.helper.Logger;
import cn.jpush.android.helper.ReportStateCode;
import cn.jpush.android.inapp.cache.InAppCacheMgr;
import cn.jpush.android.inapp.model.InAppTemplate;
import cn.jpush.android.inapp.warpper.BaseInAppWrapper;
import cn.jpush.android.message.PushEntity;
import cn.jpush.android.net.HttpManager;
import cn.jpush.android.util.AndroidUtil;
import cn.jpush.android.util.FileUtils;
import cn.jpush.android.util.ImageUtils;
import cn.jpush.android.util.Utils;

public class InAppTplHelper {
    private static final String TAG = "InAppTplHelper";

    private static final String FILE_TPL_CONFIG = "tpl.cache";
    private static final String TPL_IMAGE_PRE = "in_pic_path";//图片前缀
    public static final String FILE_NAME_PRE = "j_in_app_";//创建文件夹前缀
    public static final String SAVE_FILE_NAME_PRE = "j_in_app_image_";//保存文件前缀
    private static final int NOTIFY_INAPP_MAX_PIC_SIZE = 1024 * 1024;//通知转in app图片最大尺寸（1M）
    private static final int INAPP_MAX_PIC_SIZE = 3 * 1024 * 1024;//in app图片最大尺寸（3M）

    private static ArrayList<String> loadH5TemplateImageResources(ArrayList<String> list, Context context, String urlPrefix, String msgId) {
        return loadH5TemplateImageResources(list, context, urlPrefix, msgId, true);
    }

    private static ArrayList<String> loadH5TemplateImageResources(ArrayList<String> list, Context context, String urlPrefix, String msgId, boolean deleDir) {
        boolean totalSucceed = true;
        ArrayList<String> localImgLst = new ArrayList<>();
        Logger.v(TAG, "action:loadH5TemplateImageResources - urlPrefix:" + urlPrefix);
        try {
            if (AndroidUtil.checkValidUrl(urlPrefix) && context != null && list.size() > 0 && !TextUtils.isEmpty(msgId)) {
                for (String name : list) {
                    String urlpath = name;
                    if (!TextUtils.isEmpty(urlpath) && !urlpath.startsWith(JPushGobal.HTTP_PRE) && !urlpath.startsWith(JPushGobal.HTTPS_PRE)) { //if file name have http://, download it directly
                        urlpath = urlPrefix + name;
                    }
                    if (AndroidUtil.checkValidImageUrl(urlpath,false)) {
                        byte[] bytz = HttpManager.httpGetIconBytes(context,urlpath, "h5_tpl", 3, NOTIFY_INAPP_MAX_PIC_SIZE);
                        if (bytz != null) {
                            try {
                                String fileName = name;

                                Logger.d(TAG, "download image resource success, path: " + name);

                                if (fileName.startsWith(JPushGobal.HTTP_PRE) || fileName.startsWith(JPushGobal.HTTPS_PRE)) {
                                    fileName = FileUtils.getFileNameFromUrl(fileName,false);
                                }
                                //每次显示都会将之前譔目录下下载的图片资源进行一次删除操作。
                                String filePath = FileUtils.getDirectoryH5Template(context, FileUtils.H5_NOTIFY_INAPP_IMG, 0, deleDir) + fileName;
                                boolean ret = FileUtils.createImgFile(filePath, bytz);//图片缓存到本地
                                if (ret) {
                                    //图片缓存本地成功
                                    localImgLst.add(filePath);

                                    Logger.d(TAG, "download image resource cache to local success, path: " + filePath);
                                }
                                Logger.v(TAG, "Succeed to load image - " + filePath + ", cache local status: " + ret);
                            } catch (Throwable e) {
                                Logger.ww(TAG, "Write storage error,  create img file fail.", e);
                                totalSucceed = false;
                            }
                        } else {
                            Logger.w(TAG, "download image resource failed, path: " + urlpath);
                            totalSucceed = false;
                        }
                    } else {
                        Logger.w(TAG, "image url " + urlpath + " is not image url");
                        totalSucceed = false;
                    }

                }

                Logger.i(TAG, "template image resource download completed. local image list: " + localImgLst.toString());
            }
        } catch (Throwable t) {
            totalSucceed = false;
            Logger.w(TAG, "load h5 template image resource failed, " + t.getMessage());
        }

        return totalSucceed ? localImgLst : null;
    }


    /**
     * 读取模板配置存储的文件
     *
     * @return
     */
    private static LinkedHashMap<String, InAppTemplate> readTemplateConfig(Context context) {
        LinkedHashMap<String, InAppTemplate> tplMap = new LinkedHashMap<>();
        if (context == null) {
            Logger.w(TAG, "readTemplateConfig context is null");
            return tplMap;
        }

        FileInputStream inputStream = null;
        try {
            File file = FileUtils.inFiles(context, FILE_TPL_CONFIG);
            if (null != file && file.exists()) {
                String str = FileUtils.read2Str(file);
                if (!TextUtils.isEmpty(str)) {
//                    inputStream = new FileInputStream(file);
//                    byte[] bytes = Utils.readAvailable(inputStream);
                    JSONObject jsonObject = new JSONObject(str);
                    Iterator<String> keys = jsonObject.keys();
                    while (keys.hasNext()) {
                        String key = keys.next();
                        JSONObject tplJSON = jsonObject.getJSONObject(key);
                        InAppTemplate template = InAppTemplate.toInAppTemplate(tplJSON);
                        if (template != null) {
                            tplMap.put(template.templateId, template);
                        }
                    }
                }
            }
        } catch (Throwable e) {
            //删除无效的文件，避免反序列化失败时一直保留错误数据
            Logger.w(TAG, "readTemplateConfig failed, " + e.getMessage());
        } finally {
            Utils.closeQuietly(inputStream);
        }
        return tplMap;
    }

    /**
     * 保存模板配置数据到文件中
     *
     * @param templates
     */
    private static void saveTemplateConfig(Context context, LinkedHashMap<String, InAppTemplate> templates) {
        try {
            File file = FileUtils.inFiles(context, FILE_TPL_CONFIG);
            if (null == file) {
                Logger.w(TAG, "saveTemplateConfig file is null");
                return;
            }

            JSONObject jsonObject = new JSONObject();
            if (templates.size() > FileUtils.MAX_H5_TEMPLATE_NUM) {
                //缓存模板大于20时，则需要进行排序然后对最旧缓存模板进行删除操作
                templates = sortHashMap(templates);
            }
            int fileCount = 0;
            for (Map.Entry<String, InAppTemplate> next : templates.entrySet()) {
                InAppTemplate value = next.getValue();
                if (fileCount < FileUtils.MAX_H5_TEMPLATE_NUM) {
                    String key = next.getKey();
                    jsonObject.put(key, value.toJSON());
                } else {
                    //仅对前20个记录缓存到配置文件，超过的文件目录也会对应进行删除
                    String filePath = value.templateFileName;//文件删除
                    File oldFile = new File(filePath);
                    if (oldFile.exists() && oldFile.isFile()) {
                        oldFile.delete();
                        Logger.d(TAG, "exceed max template cache count, delete old template file: "
                                + filePath + ", maxCacheCount: " + FileUtils.MAX_H5_TEMPLATE_NUM);
                    }
                }
                ++fileCount;
            }
            Logger.d(TAG, "[saveTemplateConfig] template config info: " + jsonObject.toString()
                    + ", templateSize: " + templates.values().size());

            FileUtils.save(file.getAbsolutePath(), jsonObject.toString());
        } catch (Throwable throwable) {
            Logger.w(TAG, "saveTemplateConfig failed, " + throwable.getMessage());
        }
    }

    /**
     * 对模板配置数据按使用时间倒序排序
     *
     * @param map
     * @return
     */
    public static LinkedHashMap<String, InAppTemplate> sortHashMap(LinkedHashMap<String, InAppTemplate> map) {
        //創建一個HashMap的子類LinkedHashMap集合
        LinkedHashMap<String, InAppTemplate> linkedHashMap = new LinkedHashMap<>();
        try {
            //從HashMap中恢復entry集合，得到全部的鍵值對集合
            Set<Map.Entry<String, InAppTemplate>> entey = map.entrySet();
            //將Set集合轉為List集合，為了實用工具類的排序方法
            List<Map.Entry<String, InAppTemplate>> list = new ArrayList<>(entey);
            //使用Collections工具類對list進行排序
            Collections.sort(list, new Comparator<Map.Entry<String, InAppTemplate>>() {
                @Override
                public int compare(Map.Entry<String, InAppTemplate> o1, Map.Entry<String, InAppTemplate> o2) {
                    //按照recentUseTime倒敘排列
                    if (o2.getValue().recentUseTime > o1.getValue().recentUseTime) {
                        return 1;
                    } else if (o2.getValue().recentUseTime < o1.getValue().recentUseTime) {
                        return -1;
                    } else {
                        return 0;
                    }
                }
            });

            //將list中的數據存入LinkedHashMap中
            for (Map.Entry<String, InAppTemplate> entry : list) {
                linkedHashMap.put(entry.getKey(), entry.getValue());
            }
        } catch (Throwable t) {
            Logger.w(TAG, "sortHashMap failed, " + t.getMessage());
        }

        return linkedHashMap;
    }

    public static PushEntity handleNotifyTemplate(Context context, PushEntity pushEntity) {
        try {
            //1.从本地获取模板缓存
            String webPagePath = "";
            String templateId = pushEntity.inAppTplId;
            if (TextUtils.isEmpty(templateId)) {
                templateId = AndroidUtil.toHash(pushEntity.inAppTplUrl);//没有模板ID,则使用url md5值
            }
            String msgId = pushEntity.messageId;

            //notify in app template 与 ad in app template 存放于同一目录下，两种类型in app模板占总缓存模板数量
            LinkedHashMap<String, InAppTemplate> templateCfgs = readTemplateConfig(context);
            InAppTemplate template = templateCfgs.get(templateId);
            if (null != template) {
                webPagePath = template.templateFileName;
                if (FileUtils.isFileExist(webPagePath)) {
                    pushEntity.inAppWebPageUrl = "file://" + webPagePath;

                    //更新模板使用时间及文件最近修改时间
                    template.recentUseTime = System.currentTimeMillis();
                    //更新模板文件修改时间
                    boolean ret = new File(webPagePath).setLastModified(template.recentUseTime);

                    Logger.d(TAG, "use cache template, templateId: " + templateId + ", webPagePath: " + webPagePath
                            + ", totalTemplateCount: " + templateCfgs.values().size() + ", update template file time: " + ret);
                } else {
                    //配置存在文件记录，但实际文件已经不存在，删除文件配置信息。
                    webPagePath = "";
                    templateCfgs.remove(templateId);

                    Logger.d(TAG, "local config has template path, but the template file is not exist, will download again.");
                }

                saveTemplateConfig(context, templateCfgs);
            }

            String webPageTplContent = "";
            String showUrl = pushEntity.inAppTplUrl;//模板网络地址
            if (TextUtils.isEmpty(webPagePath)) {
                //2. 本地缓存中没有该模板，则进行下载
                boolean resourceGetSucceed = false;
                Logger.d(TAG, "no local template cache, start download template, url: " + showUrl);

                if (!TextUtils.isEmpty(showUrl)) {
                    String httpResponse = HttpManager.httpSimpleGet(context,showUrl, "inapp_tpl",PushEntity.RESOURCE_RETRY_TIMES, PushEntity.RESOURCE_RETRY_INTERVAL);
                    if (!TextUtils.isEmpty(httpResponse)) {
                        resourceGetSucceed = true;
                        webPageTplContent = httpResponse;
                    } else {
                        resourceGetSucceed = false;
                    }
                } else {
                    Logger.w(TAG, "template url is Empty! Give up to download!");
                }

                if (resourceGetSucceed) {
                    String webPagePathPrefix = FileUtils.getDirectoryH5Template(context, FileUtils.H5_TEMPLATES,
                            FileUtils.MAX_H5_TEMPLATE_NUM);
                    webPagePath = webPagePathPrefix + templateId + ".html";

                    Logger.d(TAG, "download template success, will save to local of path: " + webPagePath);
                } else {
                    //模板下载失败，则不进行应用内消息展示，模板图片下载失败，仍然使用网络图片进行展示
                    Logger.w(TAG, "NOTE: failed to download html page. Give up this.");
                    return null;
                }

                //为富媒体创建本地缓存。
                if (FileUtils.createHtmlFile(webPagePath, webPageTplContent)) {
                    pushEntity.inAppWebPageUrl = "file://" + webPagePath;

                    Logger.d(TAG, "cache h5 template to local success, templateId: " + templateId + ", path: " + pushEntity.inAppWebPageUrl);

                    //将下载缓存成功的模板添加到配置列表保存
                    template = InAppTemplate.toInAppTemplate(templateId, webPagePath, System.currentTimeMillis());
                    templateCfgs.put(templateId, template);
                    saveTemplateConfig(context, templateCfgs);
                } else {
                    pushEntity.inAppWebPageUrl = pushEntity.inAppTplUrl;//h5模板直接使用网络链接显示
                }
            }

            //下载并替换模板中存在的图片资源
            if (pushEntity.inAppShowResList.size() > 0) {
                Logger.d(TAG, "template has image resource, start download image to local, images: "
                        + pushEntity.inAppShowResList.toString());
                String urlPrefix = showUrl.substring(0, showUrl.lastIndexOf("/") + 1);
                ArrayList<String> imageResources = loadH5TemplateImageResources(pushEntity.inAppShowResList,
                        context, urlPrefix, msgId);
                if (imageResources == null) {
                    //缓存应用内消息图片资源失败，上报该情况，并使用url加载。
                    Logger.w(TAG, "Load notify in-app message image resources failed, give up this in app!");
                    return null;//图片下载失败，不进行in app展示（因为sdk下载失败，h5也可能同样下载失败，所以下载失败就无需再展示 add by llx 2020.09.17
                } else {
                    //缓存图片资源成功。
                    Logger.d(TAG, "Load notify in-app message image succeed, webView will open cache!");

                    //用本地png地址替换html中外网的png地址。
                    //3.将透传到h5数据中的图片资源进行下载替换
                    String templateData = pushEntity.inAppTplData;
                    try {
                        JSONObject jsonObject = new JSONObject(templateData);
                        for (int i = 0; i < imageResources.size(); i++) {
                            String imgkey = "in_pic_path" + (i + 1);
                            jsonObject.put(imgkey, imageResources.get(i));
                        }
                        pushEntity.inAppTplData = jsonObject.toString();

                        Logger.d(TAG, "http image resources replace local path, new templateData: " + pushEntity.inAppTplData);
                    } catch (Throwable e) {
                        pushEntity.inAppTplData = templateData;
                        Logger.w(TAG, "replace template picture resource error, " + e.getMessage());
                    }
                }
            } else {
                Logger.d(TAG, "template no image resource.");
            }
        } catch (Throwable t) {
        }

        return pushEntity;
    }

    private static String downImage(Context context, String url,String msgId) {
        try {
            byte[] bytz = HttpManager.httpGetIconBytes(context,url,"inapp_image", 3, INAPP_MAX_PIC_SIZE,true);
            if (bytz != null) {
                try {
                    String fileName = url;
                    Logger.d(TAG, "download image resource success, path: " + fileName);

                    if (fileName.startsWith(JPushGobal.HTTP_PRE) || fileName.startsWith(JPushGobal.HTTPS_PRE)) {
                        fileName = FileUtils.getFileNameFromUrl(fileName,true);
                    }
                    //每次显示都会将之前譔目录下下载的图片资源进行一次删除操作。
                    String filePath = FileUtils.getDirectoryH5Template(context, FILE_NAME_PRE+msgId, 0, true) + fileName;
                    boolean ret = FileUtils.createImgFile(filePath, bytz);//图片缓存到本地
                    if (ret) {
                        //图片缓存本地成功
                        Logger.d(TAG, "download image resource cache to local success, path: " + filePath);
                        Logger.d(TAG, "download image resource cache to local success, Uri.fromFile: " + Uri.fromFile(new File(fileName)));
                        ImageUtils.compressImage(filePath,url);
                        return filePath;
                    }
                    Logger.v(TAG, "Succeed to load image - " + filePath + ", cache local status: " + ret);
                } catch (Throwable e) {
                    Logger.ww(TAG, "Write storage error,  create img file fail.", e);
                }
            } else {
                Logger.w(TAG, "download image resource failed, path: " + url);
            }
        } catch (Throwable t) {
            Logger.w(TAG, "load h5 template image resource failed, " + t.getMessage());
        }
        return null;
    }

    public static PushEntity handleImage(Context context, PushEntity entity) {
        try {
            JSONObject jsonObject = new JSONObject(entity.originalMessage);
            boolean isNeedUpdate = false;
            if (jsonObject.has(InAppConstants.IMAGE)) {
                String path = jsonObject.optString(InAppConstants.IMAGE);
                if (!TextUtils.isEmpty(path)) {
                    Logger.d(TAG, "handleImage path: " + path);
                    //http 开头的需要下载，其他都是缓存路径，不用下载更新
                    if (path.startsWith("http")) {
                        if (AndroidUtil.checkValidImageUrl(path,true)) {
                            String downImage = downImage(context, path,entity.messageId);
                            Logger.d(TAG, "handleImage downImage: " + downImage);
                            if (TextUtils.isEmpty(downImage)) {
                                imageEmpty(context,path,entity.messageId);
                                return null;
                            } else {
                                isNeedUpdate = true;
                                jsonObject.put(InAppConstants.IMAGE, downImage);//下载成功后，直接替换为本地图片地址
                            }
                        } else {
                            if(BaseInAppWrapper.BANNER_ALL!=entity.inAppType){
                                Logger.d(TAG, "handleImage path  is not image so delete cache message");
                                JPushReportHelper.reportMsgResult(context, entity.messageId, ReportStateCode.REPORT_CODE_RICH_IMAGE_DISPLAY_FAILED, JPushActionConstants.BUSINESS.INAPP);
                                InAppCacheMgr.getInstance().deleteMessage(entity.messageId);
                                return null;
                            }
                        }
                    }
                }
            }
            if ( BaseInAppWrapper.BANNER_ALL == entity.inAppType && jsonObject.has(InAppConstants.BANNER)) {
                JSONObject banner = jsonObject.getJSONObject(InAppConstants.BANNER);
                if (banner.has(InAppConstants.SMALL_IMAGE)) {
                    String imagePath = banner.optString(InAppConstants.SMALL_IMAGE);
                    if (!TextUtils.isEmpty(imagePath)) {
                        Logger.d(TAG, "handleImage small path: " + imagePath);
                        //http 开头的需要下载，其他都是缓存路径，不用下载更新
                        if (imagePath.startsWith("http")) {
                            if (AndroidUtil.checkValidImageUrl(imagePath,true)) {
                                String downImage = downImage(context, imagePath,entity.messageId);
                                Logger.d(TAG, "handleImage  small downImage: " + downImage);
                                if (TextUtils.isEmpty(downImage)) {
                                    imageEmpty(context,imagePath,entity.messageId);
                                    return null;
                                } else {
                                    banner.put(InAppConstants.SMALL_IMAGE, downImage);//下载成功后，直接替换为本地图片地址
                                    isNeedUpdate = true;
                                }
                            } else {
                                JPushReportHelper.reportMsgResult(context, entity.messageId, ReportStateCode.REPORT_CODE_RICH_IMAGE_DISPLAY_FAILED, JPushActionConstants.BUSINESS.INAPP);
                                    Logger.d(TAG, "handleImage small  path  is not image so delete cache message");
                                    InAppCacheMgr.getInstance().deleteMessage(entity.messageId);
                                    return null;
                            }
                        }
                    }
                }
            }
            if (isNeedUpdate) {
                entity.originalMessage = jsonObject.toString();
            }
        } catch (Throwable t) {
            Logger.w(TAG, "load  image resource failed, " + t.getMessage());
        }
        return entity;
    }
    private static void imageEmpty(Context context,String path,String msgId){
        Logger.d(TAG, "handleImage   downImage is null "  );
        String errorCode = HttpManager.getErrorCode(path);
        Logger.d(TAG, "handleImage   downImage is null,errorCode= "+errorCode  );
        if (!TextUtils.isEmpty(errorCode) ) {
            Logger.d(TAG, "downImage fail by network,so save it,wait network change good to show "  );
            HttpManager.deleteErrorCode(path);
        }else {
            Logger.d(TAG, "downImage fail by other reason，so delete message"  );
            JPushReportHelper.reportMsgResult(context, msgId, ReportStateCode.REPORT_CODE_RICH_IMAGE_DISPLAY_FAILED, JPushActionConstants.BUSINESS.INAPP);
            InAppCacheMgr.getInstance().deleteMessage(msgId);
        }
    }
}
