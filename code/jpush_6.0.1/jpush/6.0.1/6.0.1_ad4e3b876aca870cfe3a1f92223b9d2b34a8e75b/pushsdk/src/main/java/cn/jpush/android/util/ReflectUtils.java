package cn.jpush.android.util;

import java.lang.reflect.Method;

/**
 * Created by efan on 2017/4/6.
 */

public class ReflectUtils {


    private static void checkNull(Object obj) throws Exception {
        if (obj == null){
            throw new Exception("owner can not be null");
        }
    }

    private static void checkNum(Class<?>[] argClasses, Object[] args) throws Exception {
        int argsSize = args != null ? args.length : 0;
        int argClassesSize = argClasses != null ? argClasses.length : 0;
        if (argsSize != argClassesSize){
            throw new Exception("argClasses' size is not equal to args' size");
        }
    }

    //避免使用可变参数，因为可变参数会使基本类型封包成包装类型，比如int.class变成Integer.class,会使反射找不到方法

    public static Object invokeStaticMethod(Class<?> ownerCls, String methodName, Object[] args, Class[] argClasses) throws Exception {
        checkNull(ownerCls);
        checkNum(argClasses, args);
        Method method = ownerCls.getMethod(methodName, argClasses);
        return method.invoke(ownerCls, args);
    }

    public static Object invokeMethod(Object owner, String methodName,
                                      Class[] argClasses, Object[] args) throws Exception{
        int argsSize = args != null ? args.length : 0;
        int argClassesSize = argClasses != null ? argClasses.length : 0;
        if (argsSize != argClassesSize){
            throw new IllegalArgumentException("argClasses' size is not equal to args' size");
        }

        Method method;
        method = owner.getClass().getMethod(methodName, argClasses);
        boolean isAccessible = method.isAccessible();
        if (!isAccessible){
            method.setAccessible(true);
        }
        Object ret = null;
        Exception exception = null;
        try {
            ret = method.invoke(owner, args);
        } catch (Exception e){
            exception = e;
        }
        if (!isAccessible){
            method.setAccessible(false);
        }
        if (exception != null){
            throw exception;
        }
        return ret;
    }
}
