package cn.jpush.android.scenarios.tool;

import android.app.Activity;
import android.app.Service;
import android.content.BroadcastReceiver;
import android.content.ContentProvider;
import android.content.Context;
import android.content.pm.ComponentInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.text.TextUtils;

import cn.jpush.android.helper.Logger;

public class ScenariosAndroidUtil {
    private static final String TAG = "ScenariosAndroidUtil";
    public static ComponentInfo getComponentInfo(Context context, String packageName, Class<?> cls){
        if(context == null|| TextUtils.isEmpty(packageName) || cls == null){
            Logger.w(TAG,"Action - hasComponent, invalide param, context:"+context+",packageName:"+packageName+",cls:"+cls);
            return null;
        }
        try {
            int flag = 0;
            if (Service.class.isAssignableFrom(cls)){
                flag = PackageManager.GET_SERVICES;
            } else if (BroadcastReceiver.class.isAssignableFrom(cls)){
                flag = PackageManager.GET_RECEIVERS;
            } else if (Activity.class.isAssignableFrom(cls)){
                flag = PackageManager.GET_ACTIVITIES;
            } else if (ContentProvider.class.isAssignableFrom(cls)){
                flag = PackageManager.GET_PROVIDERS;
            }
            PackageInfo pkgInfo = getPackageInfo(context, packageName, flag);
            if(null == pkgInfo){
                return null;
            }
            ComponentInfo[] components;
            switch (flag){
                case PackageManager.GET_SERVICES:
                    components = pkgInfo.services;
                    break;
                case PackageManager.GET_RECEIVERS:
                    components = pkgInfo.receivers;
                    break;
                case PackageManager.GET_ACTIVITIES:
                    components = pkgInfo.activities;
                    break;
                case PackageManager.GET_PROVIDERS:
                    components = pkgInfo.providers;
                    break;
                default:
                    components = null;
                    break;
            }
            if (components == null){
                return null;
            }
            for (ComponentInfo component : components){
                try {
                    // 直接调用 Class.forName(name）会导致初始化其他类的静态代码块和静态变量,通过调用 Class.forName（name,false,classloader）可以防止类初始化。
                    if (cls.isAssignableFrom(Class.forName(component.name,false,cls.getClassLoader()))){
                        return component;
                    }
                } catch (Throwable e){}
            }
        } catch (Throwable e) {
            Logger.ww(TAG,"hasComponent error:"+e.getMessage());
        }
        return null;
    }

    public static PackageInfo getPackageInfo(Context context, String packageName, int flag) {
        PackageInfo packageInfo = null;
        try {
            if (context == null || TextUtils.isEmpty(packageName) || flag < 0) {
                Logger.d(TAG, "get p info failed, because param is illegal");
                return packageInfo;
            }
            packageInfo = context.getPackageManager().getPackageInfo(packageName, flag);
        } catch (Throwable throwable) {
            Logger.w(TAG, "get p info failed, error: " + throwable.getMessage());
        }

        return packageInfo;
    }
}
