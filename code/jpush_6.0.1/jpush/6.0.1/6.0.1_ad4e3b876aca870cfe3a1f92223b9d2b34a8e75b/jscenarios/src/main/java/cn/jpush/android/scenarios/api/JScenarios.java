package cn.jpush.android.scenarios.api;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

import java.util.List;

import cn.jpush.android.api.JPushMessage;
import cn.jpush.android.data.JPushConfig;
import cn.jpush.android.scenarios.helper.JScenariosHelper;
import cn.jpush.android.scenarios.helper.LabelHelper;
import cn.jpush.android.scenarios.service.BuildConfig;
import cn.jpush.android.scenarios.tool.JCoreTool;
import cn.jpush.android.scenarios.tool.ReportHttp;

public class JScenarios {

    public static void init(Context context) {
        JScenariosHelper.init(context);
    }

    public static void init(Context context, JPushConfig config) {
        JScenariosHelper.init(context, config);
    }

    public static void onTagOperatorResult(final Context context, final JPushMessage jPushMessage) {
        JScenariosHelper.onTagOperatorResult(context, jPushMessage);
    }

    public static void query(Context context, String fenceId) {
        JScenariosHelper.query(context, fenceId, null);
    }


    public static void query(Context context, String fenceId, FenceIdInfoCallBack jCallBack) {
        JScenariosHelper.query(context, fenceId, jCallBack);
    }

//    public static void setCallBack(Context context, JCallBack jCallBack) {
//        JScenariosHelper.setCallBack(context, jCallBack);
//    }


    public static abstract class JCallBack extends BroadcastReceiver {
        public static class Scenarios {
            public static final class CODE {
                public static final int OK_STATE = 0;// 正常状态
                public static final int INIT_NOT_SUCC_STATE = 1000;// 1000:还没有初始化成功，请初始化
                public static final int CONFIG_ERROR_STATE = 2000;//2000：配置不没有配置好,请根据华为通道集成指南配置:https://docs.jiguang.cn/jpush/client/Android/android_3rd_guide#华为通道集成指南
            }

            public static final class TYPE {
                //"policyType":0, // 0:默认策略，1：标签策略，2：wifi策略
                public static final int FENCE = 0;// 0:默认策略
                public static final int LABEL = 1;//1：标签策略
                public static final int WIFI = 2;//2：wifi策略
            }

            private int type;//触发类型， 0:默认策略，1：标签策略，2：wifi策略
            private String groupId;//围栏组id
            private String fenceId;//围栏id，另外type为2：wifi策略时，没有这个数据
            private String geoId;//经纬度，另外type为2：wifi策略时，没有这个数据
            private List<String> policyResult;//type为 1：标签策略时policyResult为标签数组 或 type为 2：wifi策略 时，为wifi名称数组
            private FenceIdInfo fenceIdInfo;//2：wifi策略 没有这个数据,//如果没有这个数据可以调用接口JScenarios.query查询
            private Message message;//当有携带自定义信息时有这个数据

            public Message getMessage() {
                return message;
            }

            public void setMessage(Message message) {
                this.message = message;
            }

            public int getType() {
                return type;
            }

            public void setType(int type) {
                this.type = type;
            }

            public FenceIdInfo getFenceIdInfo() {
                return fenceIdInfo;
            }

            public void setFenceIdInfo(FenceIdInfo fenceIdInfo) {
                this.fenceIdInfo = fenceIdInfo;
            }

            public String getGroupId() {
                return groupId;
            }

            public void setGroupId(String groupId) {
                this.groupId = groupId;
            }

            public String getFenceId() {
                return fenceId;
            }

            public void setFenceId(String fenceId) {
                this.fenceId = fenceId;
            }

            public String getGeoId() {
                return geoId;
            }

            public void setGeoId(String geoId) {
                this.geoId = geoId;
            }

            public List<String> getPolicyResult() {
                return policyResult;
            }

            public void setPolicyResult(List<String> policyResult) {
                this.policyResult = policyResult;
            }

            @Override
            public String toString() {
                return "Scenarios{" +
                        "type=" + type +
                        ", groupId='" + groupId + '\'' +
                        ", fenceId='" + fenceId + '\'' +
                        ", geoId='" + geoId + '\'' +
                        ", policyResult=" + policyResult +
                        ", fenceIdInfo=" + fenceIdInfo +
                        ", message=" + message +
                        '}';
            }
        }

        public static class Message {
            private String url;//自定义信息url
            private String title;//自定义信息标题
            private String content;//自定义信息内容

            public String getUrl() {
                return url;
            }

            public void setUrl(String url) {
                this.url = url;
            }

            public String getTitle() {
                return title;
            }

            public void setTitle(String title) {
                this.title = title;
            }

            public String getContent() {
                return content;
            }

            public void setContent(String content) {
                this.content = content;
            }

            @Override
            public String toString() {
                return "Message{" +
                        "url='" + url + '\'' +
                        ", title='" + title + '\'' +
                        ", content='" + content + '\'' +
                        '}';
            }
        }

        public static class FenceIdInfo {
            private String fenceId;//围栏id
            private String fenceCityName;//围栏所在城市
            private String fenceName;//围栏名称
            private String typesName;//围栏类型名称

            public String getFenceId() {
                return fenceId;
            }

            public void setFenceId(String fenceId) {
                this.fenceId = fenceId;
            }

            public String getFenceCityName() {
                return fenceCityName;
            }

            public void setFenceCityName(String fenceCityName) {
                this.fenceCityName = fenceCityName;
            }

            public String getFenceName() {
                return fenceName;
            }

            public void setFenceName(String fenceName) {
                this.fenceName = fenceName;
            }

            public String getTypesName() {
                return typesName;
            }

            public void setTypesName(String typesName) {
                this.typesName = typesName;
            }

            @Override
            public String toString() {
                return "FenceIdInfo{" +
                        "fenceId='" + fenceId + '\'' +
                        ", fenceCityName='" + fenceCityName + '\'' +
                        ", fenceName='" + fenceName + '\'' +
                        ", typesName='" + typesName + '\'' +
                        '}';
            }
        }

        public abstract void onScenarios(Context context, Scenarios scenarios, int state, String msg);//{//收到通知后回调
        //}

//        public void onScenariosError(Context context, int code, String msg) {//收到通知后异常回调
//
//        }

        public abstract void onFenceIdInfo(Context context, int code, String errMsg, String fenceId, FenceIdInfo fenceIdInfo);// {
//        }

        @Override
        public final void onReceive(Context context, Intent intent) {

        }
    }

    public static abstract class FenceIdInfoCallBack {
        public abstract void onFenceIdInfo(Context context, int code, String errMsg, String fenceId, JCallBack.FenceIdInfo fenceIdInfo);
    }



    /**
     * 测试设置地址使用，只在debug版本可用
     *
     * @param u
     */
    public void t(String u) {
        if (BuildConfig.INTERNAL_USE) {
            LabelHelper.setTest_url(u);
        }
    }

    public void t2(String u) {
        if (BuildConfig.INTERNAL_USE) {
            ReportHttp.setTestUrl(u);
        }
    }
    public void t3(){
        JCoreTool.assistInit = false;
    }
}
