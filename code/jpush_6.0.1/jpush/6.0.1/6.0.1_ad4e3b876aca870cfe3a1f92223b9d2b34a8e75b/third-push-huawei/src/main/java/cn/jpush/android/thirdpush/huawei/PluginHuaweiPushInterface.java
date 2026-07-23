package cn.jpush.android.thirdpush.huawei;

/**
 * Created by shikk on 2020-03-17 .
 */

import android.app.Activity;
import android.content.Context;

import com.huawei.agconnect.config.AGConnectServicesConfig;
import com.huawei.hms.aaid.HmsInstanceId;
import com.huawei.hms.common.ApiException;

import cn.jpush.android.helper.JCoreHelper;
import cn.jpush.android.helper.Logger;


/**
 * 用于处理华为HMS 检测华为移动服务客户端太低时有可能让用户升级HMS apk
 * */
public class PluginHuaweiPushInterface {
    private static final String TAG = "PluginHuaweiPushInterface";
    protected Activity mActivity;
    private boolean isSupport;

    public PluginHuaweiPushInterface(Context context){
        if(context == null){
            Logger.ww(TAG,"context was null");
            return;
        }
        isSupport = HWPushHelper.isSupport(context);
    }

    public void onStart(Activity activity){
        Logger.i(TAG,"onStart mActivity:"+mActivity + ",activity:"+activity);
        if(activity == null){
            Logger.ww(TAG,"activity was null");
            return;
        }
        try {
            if (isSupport){
                mActivity = activity;
                getToken();
            }
        }catch (Throwable e){
            Logger.e(TAG,"onStart - error:"+e);
        }
    }

    private void getToken() {

        if(null == mActivity){
            Logger.d(TAG, "[getToken] mActivity is null");
            return;
        }
        // 用activity的context去调用即会触发升级服务
        HWPushHelper.getToken(mActivity,false);
    }

    public void onStop(Activity activity){
        Logger.i(TAG,"onStop mActivity:"+mActivity + ",activity:"+activity);
        if (activity == null){
            Logger.ww(TAG,"activity was null");
        }
        mActivity = null;
    }
}

