package cn.jpush.android.proto;

import android.text.TextUtils;

import cn.jpush.android.briage.JPushGobal;
import cn.jpush.android.helper.Logger;

/**
 * pushsdk 组合协议包的工具类
 * */
public class JPushPackageInfoUtils {
    private static final String TAG = "PushPackage";
    public static final int OUTPUT_DATA_TEMP_BUF_SIZE = 8 * 1024; // 8k
    public static final int OUTPUT_DATA_TEMP_BUF_SIZE_SHORT = 128; // 128byte

    /**
     * 以下为之前jni部分一些类型对应的字节数,后续组包时可参考以下类型的字节数
     * int len:4 byte(32)
     * uint len:4 byte(32)
     * short len: byte(16)
     * ushort len:2 byte(16)
     * char len:1 byte(8)
     * uchar len:1 byte(8)
     * long len:4 byte(32)
     * ulong len:4 byte(32)
     * long64 len:8 byte(64)
     * ulong64 len:8 byte(U64)
     * */


    /**
     * combination login package
     * */
    public static byte[] packageTagAliasInfo(String senderId,int cmd, String json){
        OutputDataUtil outputDataUtil = new OutputDataUtil(OUTPUT_DATA_TEMP_BUF_SIZE);
        if(cmd== JPushCommands.TagAlias.CMD) {
            outputDataUtil.writeByteArrayincludeLength(stringToUtf8Bytes(senderId));
        }
        outputDataUtil.writeByteArrayincludeLength(stringToUtf8Bytes(json));
        return outputDataUtil.toByteArray();
    }
    public static byte[] packageProsInfo(int type, String json){
        OutputDataUtil outputDataUtil = new OutputDataUtil(OUTPUT_DATA_TEMP_BUF_SIZE);
        outputDataUtil.writeU8(type);
        outputDataUtil.writeString(json);
        return outputDataUtil.toByteArray();
    }
    public static byte[] packagePushStatus(int status){
        OutputDataUtil outputDataUtil = new OutputDataUtil(OUTPUT_DATA_TEMP_BUF_SIZE_SHORT);
        outputDataUtil.writeU8(status);
        return outputDataUtil.toByteArray();
    }
    /**
     * combination MsgResponse package
     * */
    public static byte[] packageMsgResponseInfo(int respCode, byte msgType, long msgId,String jData){
        OutputDataUtil outputDataUtil = new OutputDataUtil(OUTPUT_DATA_TEMP_BUF_SIZE_SHORT);
        outputDataUtil.writeU16(respCode);
        outputDataUtil.writeU8(msgType);
        outputDataUtil.writeU64(msgId);//pkg uid
        if(!TextUtils.isEmpty(jData)){
            outputDataUtil.writeByteArrayincludeLength(stringToUtf8Bytes(jData));
        }
        return outputDataUtil.toByteArray();
    }

    /**
     * combination MsgResponse package
     * */
    public static byte[] packageUpdatePluginPlatformRegID(String regid, byte pluginPlatformType, boolean unBindToken){
        OutputDataUtil outputDataUtil = new OutputDataUtil(OUTPUT_DATA_TEMP_BUF_SIZE);
        outputDataUtil.writeByteArrayincludeLength((TextUtils.isEmpty(regid) ? new byte[0] : stringToUtf8Bytes(regid)));
        outputDataUtil.writeU8(pluginPlatformType);
        outputDataUtil.writeU8(unBindToken?0:1);
        return outputDataUtil.toByteArray();
    }

    /**
     * combination user ctrl package
     *  property  1 - Push， 2 - IM， 3 - 换量， 4 - 统计， 5 - 分享, 6 - jcore, 7 - mobilenumber
     * operator 1 - 开启， 2 - 关闭，有些属性没有关闭功能，取决具体需求
     * @param mobileNumber
     * @return
     */
    public static byte[] packageMobileNumberInfo(String mobileNumber){
        OutputDataUtil outputDataUtil = new OutputDataUtil(OUTPUT_DATA_TEMP_BUF_SIZE_SHORT);
        outputDataUtil.writeU8(JPushCommands.UserCtrl.PROPERTY_PHONENUMBER);//property
        outputDataUtil.writeU8(1);//operator
        outputDataUtil.writeByteArrayincludeLength(mobileNumber !=null?stringToUtf8Bytes(mobileNumber):new byte[0]);
        return outputDataUtil.toByteArray();
    }

    public static byte[] stringToUtf8Bytes(String data){
        try {
            return data.getBytes(JPushGobal.ENCODING_UTF_8);
        } catch (Throwable e) {
            Logger.ee(TAG,"stringToUtf8Bytes error:"+e.getMessage());
        }
        return data.getBytes();
    }

    /**
     * combination login package
     * */
    public static byte[] packageHbInfo(int userType, int supportInstall, int supportUser,int layoutVerion,
                                       int supportINAPP,int supportSSP, String pkgIdx, String devInfo,
                                       String adInfo, String extras){
        OutputDataUtil outputer = new OutputDataUtil(OUTPUT_DATA_TEMP_BUF_SIZE_SHORT);
        outputer.writeU8(userType);
        outputer.writeU8(supportInstall);
        outputer.writeU8(supportUser);
        outputer.writeU8(layoutVerion);
        outputer.writeU8(supportINAPP);
        outputer.writeU8(supportSSP);
        outputer.writeString(pkgIdx);
        outputer.writeString(devInfo);
        outputer.writeString(adInfo);
        outputer.writeString(extras);
        return outputer.toByteArray();
    }

    /**
     * combination geoReuest package
     * */
    public static byte[] packageGeoRequestInfo(String json){
        OutputDataUtil outputDataUtil = new OutputDataUtil(OUTPUT_DATA_TEMP_BUF_SIZE);
        outputDataUtil.writeByteArrayincludeLength(stringToUtf8Bytes(json));
        return outputDataUtil.toByteArray();
    }

    /**
     * in app模板类型
     * @param type
     * @return
     */
    public static byte[] packageInAppTplType(int type, String adInfo, String devInfo, String extras) {
        OutputDataUtil outputer = new OutputDataUtil(OUTPUT_DATA_TEMP_BUF_SIZE_SHORT);
        outputer.writeU8(type);
        outputer.writeString(adInfo);
        outputer.writeString(devInfo);
        outputer.writeString(extras);
        return outputer.toByteArray();
    }

}
