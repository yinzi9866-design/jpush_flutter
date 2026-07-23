package cn.jpush.android.util;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;

import cn.jpush.android.helper.Logger;


public class ImageUtils {
    private static final String TAG = "ImageUtils";

    public static void compressImage(String filePath, String url) {
        if (filePath == null || url == null) {
            Logger.d(TAG, "File path or URL is null.");
            return;
        }
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inJustDecodeBounds = true;
        options.inSampleSize = 1;
        BitmapFactory.decodeFile(filePath, options);
        int srcWidth = options.outWidth;
        int srcHeight = options.outHeight;
        int computeSize = computeSize(srcWidth, srcHeight);
        Logger.d(TAG, "compressImage computeSize=" + computeSize);
        BitmapFactory.Options newOptions = new BitmapFactory.Options();
        newOptions.inSampleSize = computeSize;
        newOptions.inJustDecodeBounds = false;
        Bitmap tagBitmap = BitmapFactory.decodeFile(filePath, newOptions);
        if (tagBitmap == null) {
            Logger.d(TAG, "compressImage tagBitmap is null");
            return;
        }
        String type = AndroidUtil.getTypeFromUrl(url);
        Logger.d(TAG, "compressImage file type=" + type);
        try (ByteArrayOutputStream stream = new ByteArrayOutputStream()) {
            boolean compressSuccessful = tagBitmap.compress(getCompressFormat(type), 60, stream);
            Logger.d(TAG, "compressImage compress=" + compressSuccessful);
            if (!compressSuccessful) {
                return;
            }
            File file = new File(filePath);
            if (file.exists() && !file.delete()) {
                Logger.d(TAG, "Failed to delete original file: " + filePath);
            }
            try (FileOutputStream fos = new FileOutputStream(filePath)) {
                fos.write(stream.toByteArray());
            }
        } catch (IOException e) {
            Logger.d(TAG, "compressImage IOException=" + e.getMessage());
        } finally {
            tagBitmap.recycle();
        }
    }


    private static Bitmap.CompressFormat getCompressFormat(String type){
        switch (type){
            case "image/png":
                return Bitmap.CompressFormat.PNG;
        }
        return Bitmap.CompressFormat.JPEG;

    }

    private static int computeSize(int srcWidth,int srcHeight) {
        srcWidth = srcWidth % 2 == 1 ? srcWidth + 1 : srcWidth;
        srcHeight = srcHeight % 2 == 1 ? srcHeight + 1 : srcHeight;

        int longSide = Math.max(srcWidth, srcHeight);
        int shortSide = Math.min(srcWidth, srcHeight);

        float scale = ((float) shortSide / longSide);
        if (scale <= 1 && scale > 0.5625) {
            if (longSide < 1664) {
                return 1;
            } else if (longSide < 4990) {
                return 2;
            } else if (longSide > 4990 && longSide < 10240) {
                return 4;
            } else {
                return longSide / 1280 == 0 ? 1 : longSide / 1280;
            }
        } else if (scale <= 0.5625 && scale > 0.5) {
            return longSide / 1280 == 0 ? 1 : longSide / 1280;
        } else {
            return (int) Math.ceil(longSide / (1280.0 / scale));
        }
    }


    /**
     * Return bitmap.
     *
     * @param filePath  The path of file.
     * @param maxWidth  The maximum width.
     * @param maxHeight The maximum height.
     * @return bitmap
     */
    public static Bitmap getBitmap(final String filePath, final int maxWidth, final int maxHeight) {
        BitmapFactory.Options options = new BitmapFactory.Options();
        return BitmapFactory.decodeFile(filePath, options);
    }
}
