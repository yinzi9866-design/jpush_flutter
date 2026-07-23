package cn.jpush.android.helper;

import android.content.Context;
import android.os.Bundle;

import java.nio.ByteBuffer;

import cn.jiguang.api.JDispatchAction;
import cn.jpush.android.briage.JPushActionConstants;
import cn.jpush.android.local.ActionHelper;
import cn.jpush.android.local.JPushConstants;
import cn.jpush.android.local.JPushResponse;

public class JPushDispacthAction extends JDispatchAction {
    private static final String TAG = "JPushDispacthAction";

    @Override
    public boolean isSupportedCMD(String sdkType, int command) {
        return ActionHelper.getInstance().isSupportedCMD(sdkType,command);
    }

    @Override
    public void dispatchMessage(Context context, String sdkType, int command, int ver, long rid, long requestId, ByteBuffer body) {
        Logger.d(TAG,"dispatchMessage command:"+command+",ver:"+ver+",rid:"+rid+",requestid:"+requestId);
        JPushResponse jPushProtoBean = new JPushResponse(command, rid, requestId, body);
        ActionHelper.getInstance().doAction(context, JPushActionConstants.ACTION.ACTION_MSG, jPushProtoBean);
    }

    @Override
    public void dispatchTimeOutMessage(Context context, String sdkType, long rid, int command) {
        Bundle bundle = new Bundle();
        bundle.putLong(JPushActionConstants.ACTION.KEY.RID, rid);
        bundle.putInt(JPushActionConstants.ACTION.KEY.CMD, command);
        ActionHelper.getInstance().doAction(context, JPushActionConstants.ACTION.ACTION_TIMEOUT, bundle);

    }

    @Override
    public void onEvent(Context context, String sdkType, int eventType, int code, String msg) {
        Bundle bundle = new Bundle();
        bundle.putInt(JPushActionConstants.ACTION.KEY.TYPE, eventType);
        bundle.putInt(JPushActionConstants.ACTION.KEY.CODE, code);
        bundle.putString(JPushActionConstants.ACTION.KEY.MSG, msg);
        ActionHelper.getInstance().doAction(context, JPushActionConstants.ACTION.ACTION_ON_EVENT, bundle);
    }

    @Override
    public String getSdkVersion(String sdkType) {
        return ActionHelper.getInstance().getSdkVersion(sdkType);
    }

    @Override
    public String getReportVersionKey(String sdkType) {
        return "sdk_ver";
    }

    @Override
    public short getRegFlag(String sdkType) {
        return 0x01;
    }

    @Override
    public short getLoginFlag(String sdkType) {
        return 0x01;
    }

    @Override
    public short getRegPriority(String sdkType) {
        return 0;
    }

    @Override
    public short getLogPriority(String sdkType) {
        return 1;
    }

    @Override
    public short getUserCtrlProperty(String s) {
        return 1;
    }

    @Override
    public void onActionRun(Context context, String sdkType, String action, Bundle bundle) {
        ActionHelper.getInstance().doAction(context, action, bundle);
    }

    @Override
    public Object beforLogin(Context context, String s, int loginVer, String filedName) {
        return ActionHelper.getInstance().beforLogin(context,s,loginVer,filedName);
    }

    @Override
    public void handleMessage(Context context, String s, Object o) {
        ActionHelper.getInstance().doAction(context,JPushActionConstants.ACTION.ACTION_HANDLE_MESSAGE,o);
    }

    @Override
    public Bundle getPInfo(String s) {
        Bundle bundle = new Bundle();
        bundle.putInt("pid",2);
        bundle.putString("code", JPushConstants.SDK_VERSION_CODE+"");
        return bundle;
    }

    @Override
    public Object getDataByCmd(Context context, int cmd) {
        if (30001 == cmd) {//获取sdk本地版本号的key
            return "sdk_ver_local";
        } else if (30002 == cmd) {//获取sdk本地版本号的value
            return JPushConstants.SDK_VERSION_NAME;
        }
        try {
            return ActionHelper.getInstance().getDataByCmd(context, cmd);
        } catch (Throwable e) {
        }
        return null;
    }
    @Override
    public int getSdkType() {
        return super.getSdkType();
    }
}
