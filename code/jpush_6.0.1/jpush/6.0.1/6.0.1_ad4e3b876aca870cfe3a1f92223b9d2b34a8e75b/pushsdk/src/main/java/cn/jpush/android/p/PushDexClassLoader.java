package cn.jpush.android.p;

import android.util.Log;

import dalvik.system.DexClassLoader;

public class PushDexClassLoader extends DexClassLoader {
    private static final String TAG = "PushDexClassLoader";
    private ClassLoader parentClassLoader;
    public PushDexClassLoader(String dexPath, String optimizedDirectory, String librarySearchPath, ClassLoader parent) {
        super(dexPath, optimizedDirectory, librarySearchPath, DexClassLoader.class.getClassLoader());
        this.parentClassLoader = parent;
        Log.d(TAG,"init jpush cl...");
    }

    @Override
    public Class<?> loadClass(String name) throws ClassNotFoundException {
        try{
            return super.loadClass(name);
        }catch (ClassNotFoundException e){
            try{
                return parentClassLoader.loadClass(name);
            }catch (Throwable throwable){
//                Log.w(TAG,"parent load class failed:"+throwable.getMessage());
            }
        }
        throw new ClassNotFoundException("jpush not found "+name);
    }

}
