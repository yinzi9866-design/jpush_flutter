package cn.jpush.android.notification;

import android.annotation.TargetApi;
import android.content.Context;
import android.content.res.AssetManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.drawable.Icon;
import android.os.Build;
import android.text.TextUtils;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;

import cn.jpush.android.helper.Logger;

public class ResourceHelper {
    private static final String TAG = "ResourceHelper";
    public static int getIconResId(Context context) {
        int smallResId =context.getResources().getIdentifier(
                "jpush_notification_icon", "drawable",context.getPackageName());
        if (0 == smallResId) {
            try {
                smallResId = context.getPackageManager().getApplicationInfo(
                        context.getPackageName(), 0).icon;
                Logger.i(TAG, "JPush.mPackageInconId == 0 ?, get icon from application info.");
            } catch (Throwable e) {
                Logger.ee(TAG, "failed to get application info and icon.", e);
            }
        } else {
            // use defined icon - jpush_notification_icon
        }
        return smallResId;
    }

    /**
     * 根据本地路径获取Bitmap图片资源（仅支持本地资源，不支持网络URL）
     * 
     * @param context 上下文
     * @param path 本地图片路径，支持以下格式：
     *             - assets下的文件：如 "assets/image.png" 或 "assets/ddd/ddd/image.png"（支持子目录）
     *             - res/drawable/xxx：如 "res/drawable/image.png" 或 "drawable/image.png"
     *             - res/drawable-ldpi/xxx：如 "res/drawable-ldpi/image.png" 或 "drawable-ldpi/image.png"
     *             - res/mipmap/xxx：如 "res/mipmap/image.png" 或 "mipmap/image.png"
     *             - res/mipmap-ldpi/xxx：如 "res/mipmap-ldpi/image.png" 或 "mipmap-ldpi/image.png"
     *             - res/raw/xxx：如 "res/raw/image.png" 或 "raw/image.png"
     *             - 如果path直接就是文件名（没有前缀），默认是drawable下的，如 "image.png" 会查找 "drawable/image"
     * @return Bitmap对象，如果获取失败返回null
     */
    public static Bitmap getBitmapFromLocalResource(Context context, String path) {
        if (context == null || path == null || path.isEmpty()) {
            Logger.w(TAG, "getBitmapFromLocalResource: context or path is null or empty");
            return null;
        }

        try {
            // 规范化路径
            path = normalizePath(path);
            
            // 判断是否为assets资源
            if (path.startsWith("assets/")) {
                // assets资源需要特殊处理，保留完整路径（包括子目录）
                String assetsPath = path.substring(7); // 去掉 "assets/" 或 "Assets/"
                return getBitmapFromAssets(context, assetsPath);
            }
            
            // 对于res资源（drawable、mipmap、raw），复用getResIdFromResource获取资源ID
            int resId = getResIdFromResource(context, path);
            if (resId == 0) {
                Logger.w(TAG, "getBitmapFromLocalResource: resource not found - " + path);
                return null;
            }
            
            // 通过资源ID获取Bitmap
            Bitmap bitmap = getBitmap(context, resId);
            if (bitmap != null) {
                Logger.d(TAG, "getBitmapFromLocalResource success: " + path + ", resId: " + resId);
            } else {
                Logger.w(TAG, "getBitmapFromLocalResource: decodeResource returned null for resId: " + resId);
            }
            return bitmap;
        } catch (Throwable e) {
            Logger.ee(TAG, "getBitmapFromLocalResource failed: " + path, e);
            return null;
        }
    }
    public static Icon getIconFromLocalResource(Context context, String path) {
        if (context == null || path == null || path.isEmpty()) {
            Logger.w(TAG, "getIconFromLocalResource: context or path is null or empty");
            return null;
        }

        try {
            if (Build.VERSION.SDK_INT >= 23) {
                // 规范化路径
                path = normalizePath(path);
                // 判断是否为assets资源（assets不支持Icon，需要先转为Bitmap再转Icon）
                if (path.startsWith("assets/")) {
                    // assets资源不支持直接创建Icon，需要先获取Bitmap
                    String assetsPath = path.substring(7); // 去掉 "assets/" 或 "Assets/"
                    Bitmap bitmap = getBitmapFromAssets(context, assetsPath);
                    if (bitmap != null) {
                        return Icon.createWithBitmap(bitmap);
                    }
                    return null;
                }
                
                // 判断是否为文件路径（先尝试文件路径）
                Icon icon = createIcon(path);
                if (icon != null) {
                    Logger.d(TAG, "getIconFromLocalResource success with file path: " + path);
                    return icon;
                }
                
                // 对于res资源（drawable、mipmap、raw），复用getResIdFromResource获取资源ID
                int resId = getResIdFromResource(context, path);
                if (resId != 0) {
                    icon = Icon.createWithResource(context, resId);
                    Logger.d(TAG, "getIconFromLocalResource success with resId: " + resId);
                    return icon;
                }
                
                Logger.d(TAG, "getIconFromLocalResource: resource not found - " + path);
            } else {
                Logger.d(TAG, "getIconFromLocalResource: Android version < 23, Icon not supported");
            }
        } catch (Throwable e) {
            Logger.w(TAG, "getIconFromLocalResource failed: " + path, e);
        }
        return null;
    }

    @TargetApi(Build.VERSION_CODES.M)
    public static Icon createIcon(String path) {
        try {
            if (new File(path).exists()) {
                return Icon.createWithFilePath(path);
            } else {
                Logger.w(TAG, "icon file doesn't exist, path=" + path);
            }
        } catch (Throwable e) {
            Logger.w(TAG, "createIcon err:" + e);
        }
        return null;
    }

    public static Bitmap getBitmap(Context context, int resId) {
        try {
            if (resId == 0) {
                Logger.w(TAG, "getBitmap: resId is 0");
                return null;
            }
            Bitmap bitmap = BitmapFactory.decodeResource(context.getResources(), resId);
            return bitmap;
        } catch (Throwable e) {
            Logger.w(TAG, "getBitmap failed: resId=" + resId, e);
            return null;
        }
    }

    /**
     * 根据本地路径获取资源ID（仅支持res资源，不支持assets）
     * 
     * @param context 上下文
     * @param path 本地资源路径，支持以下格式：
     *             - res/drawable/xxx：如 "res/drawable/image.png" 或 "drawable/image.png"
     *             - res/drawable-ldpi/xxx：如 "res/drawable-ldpi/image.png" 或 "drawable-ldpi/image.png"
     *             - res/mipmap/xxx：如 "res/mipmap/image.png" 或 "mipmap/image.png"
     *             - res/mipmap-ldpi/xxx：如 "res/mipmap-ldpi/image.png" 或 "mipmap-ldpi/image.png"
     *             - res/raw/xxx：如 "res/raw/image.png" 或 "raw/image.png"
     *             - 如果path直接就是文件名（没有前缀），默认是drawable下的，如 "image.png" 会查找 "drawable/image"
     *             - 注意：assets资源没有resId，如果传入assets路径会返回0
     * @return 资源ID，如果获取失败或资源不存在返回0
     */
    private static int getResIdFromResource(Context context, String path) {
        if (context == null || path == null || path.isEmpty()) {
            Logger.w(TAG, "getResIdFromResource: context or path is null or empty");
            return 0;
        }

        try {
            // 规范化路径
            path = normalizePath(path);
            
            // 去掉开头的"res/"前缀（如果存在）
            if (path.startsWith("res/")) {
                path = path.substring(4); // 去掉 "res/" 或 "Res/"
            }
            
            // 判断path是否包含"/"来区分是否有前缀
            if (path.contains("/")) {
                String[] parts = path.split("/", 2);
                if (parts.length != 2) {
                    Logger.w(TAG, "getResIdFromResource: invalid path format: " + path);
                    return 0;
                }
                
                String prefix = parts[0].toLowerCase();
                String resourceName = parts[1];
                // 判断 resourceName 是否为文件名而不是路径（即不包含 '/'）
                if (resourceName.contains("/")) {
                    Logger.w(TAG, "getResIdFromResource: resourceName is a path, not a file name: " + resourceName);
                    return 0;
                }
                // 去掉文件扩展名（如果有）
                if (resourceName.contains(".")) {
                    resourceName = resourceName.substring(0, resourceName.lastIndexOf("."));
                }
                
                // assets资源没有resId
                if ("assets".equals(prefix)) {
                    Logger.w(TAG, "getResIdFromResource: assets resource does not have resId: " + path);
                    return 0;
                }
                // 处理drawable资源（包括drawable-ldpi, drawable-mdpi等）
                else if (prefix.startsWith("drawable")) {
                    return getResIdFromResourceType(context, resourceName, "drawable");
                }
                // 处理mipmap资源（包括mipmap-ldpi, mipmap-mdpi等）
                else if (prefix.startsWith("mipmap")) {
                    return getResIdFromResourceType(context, resourceName, "mipmap");
                }
                // 处理raw资源
                else if ("raw".equals(prefix)) {
                    return getResIdFromResourceType(context, resourceName, "raw");
                } else {
                    Logger.w(TAG, "getResIdFromResource: unsupported prefix: " + prefix);
                    return 0;
                }
            } else {
                // 没有前缀，默认当作drawable处理
                String resourceName = path;
                // 去掉文件扩展名（如果有）
                if (resourceName.contains(".")) {
                    resourceName = resourceName.substring(0, resourceName.lastIndexOf("."));
                }
                return getResIdFromResourceType(context, resourceName, "drawable");
            }
        } catch (Throwable e) {
            Logger.ee(TAG, "getResIdFromResource failed: " + path, e);
            return 0;
        }
    }
    public static int getResIdFromDrawable(Context context, String path) {
        if (context == null || path == null || path.isEmpty()) {
            Logger.w(TAG, "getResIdFromDrawable: context or path is null or empty");
            return 0;
        }

        try {
            // 规范化路径
            path = normalizePath(path);

            // 去掉开头的"res/"前缀（如果存在）
            if (path.startsWith("res/")) {
                path = path.substring(4); // 去掉 "res/" 或 "Res/"
            }

            // 判断path是否包含"/"来区分是否有前缀
            if (path.contains("/")) {
                String[] parts = path.split("/", 2);
                if (parts.length != 2) {
                    Logger.w(TAG, "getResIdFromDrawable: invalid path format: " + path);
                    return 0;
                }

                String prefix = parts[0].toLowerCase();
                String resourceName = parts[1];
                // 判断 resourceName 是否为文件名而不是路径（即不包含 '/'）
                if (resourceName.contains("/")) {
                    Logger.w(TAG, "getResIdFromDrawable: resourceName is a path, not a file name: " + resourceName);
                    return 0;
                }
                // 去掉文件扩展名（如果有）
                if (resourceName.contains(".")) {
                    resourceName = resourceName.substring(0, resourceName.lastIndexOf("."));
                }

                if (prefix.startsWith("drawable")) {
                    return getResIdFromResourceType(context, resourceName, "drawable");
                }else {
                    Logger.w(TAG, "getResIdFromDrawable: unsupported prefix: " + prefix);
                    return 0;
                }
            } else {
                // 没有前缀，默认当作drawable处理
                String resourceName = path;
                // 去掉文件扩展名（如果有）
                if (resourceName.contains(".")) {
                    resourceName = resourceName.substring(0, resourceName.lastIndexOf("."));
                }
                return getResIdFromResourceType(context, resourceName, "drawable");
            }
        } catch (Throwable e) {
            Logger.ee(TAG, "getResIdFromDrawable failed: " + path, e);
            return 0;
        }
    }

    /**
     * 从资源文件获取资源ID
     */
    private static int getResIdFromResourceType(Context context, String resourceName, String resourceType) {
        try {
            int resId = context.getResources().getIdentifier(
                    resourceName, resourceType, context.getPackageName());
            if (resId == 0) {
                Logger.w(TAG, "getResIdFromResourceType: resource not found - " + resourceType + "/" + resourceName);
            } else {
                Logger.d(TAG, "getResIdFromResourceType success: " + resourceType + "/" + resourceName + ", resId: " + resId);
            }
            return resId;
        } catch (Throwable e) {
            Logger.ee(TAG, "getResIdFromResourceType failed: " + resourceType + "/" + resourceName, e);
            return 0;
        }
    }

    /**
     * 规范化路径：如果以 "/assets/" 或 "/res/" 开头，去掉开头的 "/"
     * 
     * @param path 原始路径
     * @return 规范化后的路径
     */
    private static String normalizePath(String path) {
        if (path == null || path.isEmpty()) {
            return path;
        }
        // 如果以 "/assets/" 或 "/res/" 开头，先去掉开头的 "/"
        if (path.startsWith("/assets/") || path.startsWith("/res/")) {
            return path.substring(1); // 去掉开头的 "/"
        }
        return path;
    }

    /**
     * 从assets文件夹获取Bitmap
     */
    private static Bitmap getBitmapFromAssets(Context context, String fileName) {
        AssetManager am = context.getResources().getAssets();
        InputStream is = null;
        try {
            is = am.open(fileName);
            Bitmap bitmap = BitmapFactory.decodeStream(is);
            Logger.d(TAG, "getBitmapFromAssets success: " + fileName);
            return bitmap;
        } catch (Throwable e) {
            Logger.w(TAG, "getBitmapFromAssets failed: " + fileName, e);
            return null;
        } finally {
            if (is != null) {
                try {
                    is.close();
                } catch (Throwable e) {
                    Logger.w(TAG, "close InputStream failed", e);
                }
            }
        }
    }
}
