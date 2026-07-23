package cn.jpush.android.local;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;

import java.util.Map;
import java.util.Set;

import cn.jiguang.api.JCoreManager;
import cn.jiguang.internal.JConstants;
import cn.jpush.android.api.CallBackParams;
import cn.jpush.android.api.CustomMessage;
import cn.jpush.android.api.NotificationMessage;
import cn.jpush.android.api.TagAliasCallback;
import cn.jpush.android.briage.JPushActionConstants;
import cn.jpush.android.briage.JPushGobal;
import cn.jpush.android.base.JPushActionImpl;
import cn.jpush.android.helper.JCoreHelper;
import cn.jpush.android.helper.Logger;
import cn.jpush.android.p.LoadedResource;
import cn.jpush.android.proto.JPushCommands;
import cn.jpush.android.service.JPushMessageReceiver;
import cn.jpush.android.util.JRunnable;

public class ActionHelper {
    private static final String TAG = "ActionHelper";
    private static final Object locker = new Object();
    private static volatile ActionHelper actionHelper;
    private JPushAction jPushAction;
    private LoadedResource loadedResource;
    private ActionHelper(){
//        JCoreManager.onEvent(null, JPushGobal.SDK_TYPE,13,TAG,null);
    }

    public void onEvent(Thread t, Throwable e){
        JCoreManager.onEvent(null, JPushConstants.SDK_TYPE, 93, null, null, t, e);
    }

    public static ActionHelper getInstance() {
        if (actionHelper == null) {
            synchronized (locker) {
                if (actionHelper == null) {
                    actionHelper = new ActionHelper();
                }
            }
        }
        return actionHelper;
    }
    private synchronized void initLoad(Context context){
        if(jPushAction!=null){
            return;
        }
        // 将谷歌标识判断放在最外部，谷歌版可以彻底清除此动态逻辑
        if(!JPushConstants.IG){
            try{
                if(JPushConstants.SUPPORT_DY ){
                    //jcore版本大于220才进行加载
                    if(JConstants.SDK_VERSION_INT>=220){
                        long currentTimeMillis = System.currentTimeMillis();
                        loadedResource = LoadedResource.loadResource(context);
                        Logger.d(TAG,"load use time:"+(System.currentTimeMillis()-currentTimeMillis)+",lr:"+loadedResource);
                        if(loadedResource!=null){
                            Class aClass = loadedResource.getClass("cn.p.jpush.JPushActionImpl");
                            Logger.d(TAG,"load from cloud");
                            jPushAction = (JPushAction) aClass.newInstance();
                        }
                    }
                }

            }catch (Throwable throwable){
                Logger.ww(TAG,"try l p failed:"+throwable.getMessage());
            }
        }

        if(jPushAction==null){
            Logger.d(TAG,"load from local");
            jPushAction = new JPushActionImpl();
        }
    }
    //插件生效后获取插件资源
    public int getResourceID(Context context,String fieldName,String type,String packageName) {
        if(JPushConstants.IG){
            return 0;
        }
        int resId = 0;
        if(loadedResource!=null){
            resId = loadedResource.getResourceID(type,fieldName);
            Logger.d(TAG,"[getResourceID] try load:"+resId);
        }else{
            resId = context.getResources().getIdentifier(fieldName,type,packageName);
            Logger.d(TAG,"[getResourceID]:"+resId);
        }
        return resId;
    }

    public Class getClassInPlugin(String name){
        if(JPushConstants.IG){
            return null;
        }
        try {
            if(loadedResource!=null){
                Class aClass = loadedResource.getClass(name);
                Logger.d(TAG,"load class from p");
                if (aClass != null){
                    return aClass;
                }
            }
        } catch (Throwable e) {
            Logger.w(TAG,"[getClassInPlugin] error:"+e);
        }
        return null;
    }


    public void doAction(Context context, String action, Object data){
        Logger.dd(TAG,"doAction:"+action);//通知处理，JPush分发及调度的事件处理(从Jcore派发过来）
        JCoreHelper.majorExecutor(context,TAG, new Action(context,action,data));
    }

    public void doSingleAction(Context context, String action, Object data){
        Logger.dd(TAG, "doSingleAction: " + action);//对外调用或一次性调用任务处理
        JCoreHelper.futureExecutor(context, TAG, new Action(context,action,data));
    }

    public String getSdkVersion(String sdkType){
        if(jPushAction!=null){
            return jPushAction.getSdkVersion(sdkType);
        }
        return JPushConstants.SDK_VERSION_NAME;
    }
    public Object beforLogin(Context context, String s, int loginVer, String filedName) {
        initLoad(context);
        if(null != jPushAction){
            return jPushAction.beforLogin(context,s,loginVer,filedName);
        }

        return null;
    }
    public boolean isSupportedCMD(String sdkType, int command) {
        if(jPushAction!=null){
            return jPushAction.isSupportedCMD(sdkType,command);
        }
        return command == JPushCommands.PushMessage.CMD ||
                command == JPushCommands.Alias.CMD ||
                command == JPushCommands.Tag.CMD ||
                command == JPushCommands.RefreshPluginPlatformRegID.CMD ||
                command == JPushCommands.TagAlias.CMD ||
                command == JPushCommands.UserCtrl.CMD ||
                command == JPushCommands.Ctrl.CMD ||
                command == JPushCommands.InAppMessageReq.CMD ||
                command == JPushCommands.GeoControl.CMD ||
                command == JPushCommands.GeoPull.CMD;
    }


    public void onJPushMessageReceive(Context context, JPushMessageReceiver jPushMessageReceiver, Intent intent) {
        initLoad(context);
        if(jPushAction != null){
            jPushAction.onJPushMessageReceive(context, jPushMessageReceiver,intent);
        }
    }

    public void onJPushMessageReceive(Context context, String method, String arg, Bundle bundle) {
        initLoad(context);
        if (jPushAction != null) {
            jPushAction.onJPushMessageReceive(context, method, arg, bundle);
        }
    }

    public void onMessage(Context context, CustomMessage customMessage) {
        initLoad(context);
        if(jPushAction != null) {
            jPushAction.onMessage(context, customMessage);
        }
    }

    public  void onNotifyMessageOpened(Context context, NotificationMessage message){
        initLoad(context);
        if(jPushAction != null) {
            jPushAction.onNotifyMessageOpened(context, message);
        }
    }

    public  void onNotifyMessageArrived(Context context, NotificationMessage message){
        initLoad(context);
        if(jPushAction != null) {
            jPushAction.onNotifyMessageArrived(context, message);
        }
    }

    public void handleNotificationIntent(Context context, Intent intent) {
        initLoad(context);
        if(jPushAction != null) {
            jPushAction.handleNotificationIntent(context, intent);
        }
    }
    public void onMultiAction(Context context, Intent intent) {
        initLoad(context);
        if(jPushAction != null) {
            jPushAction.onMultiAction(context, intent);
        }
    }

    public void onTagAliasResponse(Context context, long rid, int errorCode, Intent intent){
        initLoad(context);
        if(jPushAction != null) {
            jPushAction.onTagAliasResponse(context, rid, errorCode, intent);
        }
    }
    public void onActivityLifeCallback(Activity activity, String lifeType){
        if(null != activity && jPushAction != null){
            jPushAction.onActivityLifeCallback(activity, lifeType);
        }
    }

    public  ProxyActivityAction getPopWinActivity(Context context){
        initLoad(context);
        if(jPushAction != null) {
            return jPushAction.getPopWinActivity(context);
        }

        return null;
    }

    public  ProxyActivityAction getPushActivity(Context context){
        initLoad(context);
        if(jPushAction != null) {
            return jPushAction.getPushActivity(context);
        }

        return null;
    }

    public void setAliasAndTagsWithCallBack(Context context, String alias, Set<String> tags, TagAliasCallback callback, int protoType, int action) {
        CallBackParams callBackParams = new CallBackParams(alias, tags, callback, System.currentTimeMillis(), protoType, action);
        JCoreHelper.majorExecutor(context, TAG, new TagAliasAction(context,alias,tags,0,callBackParams));

    }

    public void setAliasWithCallBack(Context context, int sequence, String alias, int protoType, int action) {
        CallBackParams callBackParams = new CallBackParams(sequence, alias, System.currentTimeMillis(), protoType, action);
        JCoreHelper.majorExecutor(context, TAG, new TagAliasAction(context,alias,null,sequence,callBackParams));

    }

    public void setTagsWithCallBack(Context context, int sequence, Set<String> tags, int protoType, int action) {
        CallBackParams callBackParams = new CallBackParams(sequence,tags, System.currentTimeMillis(), protoType, action);
        JCoreHelper.majorExecutor(context, TAG, new TagAliasAction(context,null,tags,sequence,callBackParams));
    }
    public void setPropertyWithCallBack(Context context, int sequence, Map<String,Object> pros, int protoType, int action) {
        CallBackParams callBackParams = new CallBackParams(sequence, pros, System.currentTimeMillis(), protoType, action);
        JCoreHelper.majorExecutor(context, TAG, new TagAliasAction(context,null,null,sequence,callBackParams));
    }
    int sequence=10;
    public void setPushStatusWithCallBack(Context context, int protoType, int action) {
        sequence++;
        CallBackParams callBackParams = new CallBackParams(sequence, System.currentTimeMillis(), protoType, action);
        JCoreHelper.majorExecutor(context, TAG, new TagAliasAction(context,null,null,sequence,callBackParams));
    }

    public void onInAppMessageShow(Context context, NotificationMessage message){
        initLoad(context);
        if(jPushAction != null) {
            jPushAction.onInAppMessageShow(context, message);
        }
    }

    public void onInAppMessageClick(Context context, NotificationMessage message){
        initLoad(context);
        if(jPushAction != null) {
            jPushAction.onInAppMessageClick(context, message);
        }
    }

    public Object getDataByCmd(Context context, int cmd) {
        initLoad(context);
        if(jPushAction != null) {
            return jPushAction.getDataByCmd(context, cmd);
        }
        return null;
    }

    class TagAliasAction extends JRunnable{
        private Context context;
        private String alias;
        private int sequence;
        private Set<String> tags;
        private CallBackParams callBackParams;
        public TagAliasAction(Context context,String alias,Set<String> tags,int sequence,CallBackParams callBackParams){
            this.callBackParams = callBackParams;
            this.alias = alias;
            this.sequence = sequence;
            this.context = context;
            this.tags = tags;
            this.mName = "ActionHelper#TagAliasAction";
        }
        @Override
        public void JRun() {
            try{
                initLoad(context);
                jPushAction.setAliasAndTags(context, alias, tags,callBackParams);
            }catch (Throwable throwable){
//                throwable.printStackTrace();
            }

        }
    }

    class Action extends JRunnable {
        private Context context;
        private String action;
        private Object bundle;
        public Action(Context context,String action,Object data){
            this.context = context;
            this.action = action;
            this.bundle = data;
            this.mName = "ActionHelper#Action";
        }
        @Override
        public void JRun() {
            try{
                initLoad(context);
                jPushAction.handleAction(context,action,bundle);
            }catch (Throwable throwable){
//                throwable.printStackTrace();
            }
        }
    }

    public void addCallBack(Context context, Class<? extends CallBack> clazz) {
        JCoreHelper.majorExecutor(context,TAG, new Action(context, JPushActionConstants.ACTION.ACTION_ADD_CALLBACK, clazz.getName()));
    }

    public abstract static class CallBack {
        public static final String TYPE_REGISTER = "register";
        public static final String TYPE_TCP_CONNECTED = "tcp_connected";
        public static final String TYPE_ADD_CALLBACK_SUCCESS = "add_callback_success";

        public abstract void onData(Context context, String type, Object object);
    }
}
