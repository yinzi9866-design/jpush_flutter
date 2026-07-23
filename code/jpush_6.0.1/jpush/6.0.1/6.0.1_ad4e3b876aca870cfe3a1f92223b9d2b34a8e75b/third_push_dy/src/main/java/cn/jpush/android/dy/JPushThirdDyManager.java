package cn.jpush.android.dy;

import android.content.Context;

import java.io.File;

import cn.jpush.android.helper.Logger;


public class JPushThirdDyManager {
    private static final String TAG = "JPushThirdDyManager";
    public static void attachBaseContext(Context context){
        Logger.dd(TAG,"attachBaseContext");
        ThirdDexClassLoader.attachBaseContext(context);
    }

    public static void update(Context context){
        Logger.dd(TAG,"u...");
       ThirdDexClassLoader.update(context);
    }

    public static void loadByJPush(Context context){
        ThirdDexClassLoader.loadByJPush(context);
    }
}
