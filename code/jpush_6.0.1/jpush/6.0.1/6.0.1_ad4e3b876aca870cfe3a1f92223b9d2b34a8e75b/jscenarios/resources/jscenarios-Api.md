# JPush SDK JScenarios Api


### API - setCallBack （5.6.0版本废弃）
5.6.0版本废弃，代替方法请查看集成指南或数据接收广播配置
监听回调数据接口
特定情况：
* 需要在Application.onCreate设置，这样能在冷启动也能收到数据

#### 接口定义
```
       public static void setCallBack(Context context, JCallBack jCallBack)
```

####参数说明

+ context:应用上下文
+ jCallBack: 回调数据，有两个回调接口

#### 调用示例

```
 JScenarios.setCallBack(this, new JScenarios.JCallBack() {
           
            @Override
            public void onScenarios(Context context, Scenarios scenarios, int state, String msg) {
                Log.e("JIGUANG-JDemo", TAG + " scenarios: " + scenarios);
                Log.e("JIGUANG-JDemo", TAG + " state: " + state);
                Log.e("JIGUANG-JDemo", TAG + " msg: " + msg);
                //JScenarios.query(context,scenarios.getFenceId());
            }
 
             @Override
             public void onFenceIdInfo(Context context, int code, String errMsg, String fenceId, FenceIdInfo fenceIdInfo) {
                 String title = "code:" + code + ", fenceId:" + fenceId;
                 String content = "errMsg:" + errMsg ;
                 String data = title + "\n" + content + "\n" + fenceIdInfo;
 
                 Log.e("JIGUANG-JDemo", TAG + " onFenceIdInfo: " + data);
             }
         });
```
### API - 数据接收广播配置
5.6.0生效
监听回调数据接口
+ 配置接收广播，接收广播类要继承JScenarios.JCallBack接口
```
        <receiver
            android:name=".ScenariosBroadcastReceiver"//对应您继承JScenarios.JCallBack的类
            android:exported="false">
            <intent-filter>
                <action android:name="cn.jpush.android.scenarios.intent.RECEIVER_MESSAGE" />

                <category android:name="${applicationId}" />
            </intent-filter>
        </receiver>
```

####参数说明
+ JScenarios.JCallBack: 回调数据，有两个回调接口

#### 调用示例

```
 public class ScenariosBroadcastReceiver extends JScenarios.JCallBack {
           
            @Override
            public void onScenarios(Context context, Scenarios scenarios, int state, String msg) {
                Log.e("JIGUANG-JDemo", TAG + " scenarios: " + scenarios);
                Log.e("JIGUANG-JDemo", TAG + " state: " + state);
                Log.e("JIGUANG-JDemo", TAG + " msg: " + msg);
                //JScenarios.query(context,scenarios.getFenceId());
            }
 
             @Override
             public void onFenceIdInfo(Context context, int code, String errMsg, String fenceId, FenceIdInfo fenceIdInfo) {
                 String title = "code:" + code + ", fenceId:" + fenceId;
                 String content = "errMsg:" + errMsg ;
                 String data = title + "\n" + content + "\n" + fenceIdInfo;
 
                 Log.e("JIGUANG-JDemo", TAG + " onFenceIdInfo: " + data);
             }
         }
```
### API - init
需要调用该接口代替JPush的init接口，详情可查看文档(https://docs.jiguang.cn/jpush/client/Android/android_api#开启推送业务功能-api)

#### 接口定义
```
public static void init(Context context)
public static void init(Context context, JPushConfig config)
```

####参数说明

+ context:应用上下文
+ config: 配置对象

#### 调用示例

```
boolean isPrivacyReady; // app根据是否已弹窗获取隐私授权来赋值
if(!isPrivacyReady){
    //用户同意隐私政策前，不要调用任何极光API接口
}else{
    //App用户同意了隐私政策授权，并且开发者确定要开启推送业务功能后调用
    JScenarios.init()
}
```



### API - query
通过 fenceId 查对应的围栏商圈等位置名和所在市名字，
结果通过JCallBack的public void onFenceIdInfo(Context context, int code, String errMsg, String fenceId, FenceIdInfo fenceIdInfo)回调

#### 接口定义
```
       public static void query(Context context, String fenceId)
       public static void query(Context context, String fenceId, FenceIdInfoCallBack jCallBack)
```

####参数说明

+ context:应用上下文
+ fenceId: 情况感知回调的fenceId
+ jCallBack: 回调接口，用于接收查询结果。如果传入该参数，结果将通过该回调返回；如果不传入，结果将通过JCallBack的onFenceIdInfo方法返回

#### 调用示例

```
 JScenarios.query(context, fenceId)
```

```
 JScenarios.query(context, fenceId, new JScenarios.FenceIdInfoCallBack() {
     @Override
     public void onFenceIdInfo(Context context, int code, String errMsg, String fenceId, JScenarios.JCallBack.FenceIdInfo fenceIdInfo) {
         if (code == 0) {
             Log.e("JIGUANG-JDemo", "查询成功: " + fenceIdInfo);
         } else {
             Log.e("JIGUANG-JDemo", "查询失败: " + errMsg);
         }
     }
 })
```


### API - onTagOperatorResult
需要使用围栏标签功能的用户，需要先调用[JPush的标签管理接口](https://docs.jiguang.cn/jpush/client/Android/android_api#设置标签)，然后在 JPush 的回调接口内调用方法 JScenarios.onTagOperatorResult(context,jPushMessage) 即可。

#### 接口定义
```
       public static void onTagOperatorResult(final Context context, final JPushMessage jPushMessage)
```

####参数说明

+ context:应用上下文
+ jPushMessage: 对应JPushMessageReceiver的回调数据

#### 调用示例

```
 public class PushMessageReceiver extends JPushMessageReceiver{
     

     @Override
     public void onTagOperatorResult(Context context,JPushMessage jPushMessage) {
         Log.e(TAG,"[onTagOperatorResult] "+jPushMessage);
         super.onTagOperatorResult(context, jPushMessage);
         JScenarios.onTagOperatorResult(context,jPushMessage);
     }
 }
```



### Class - JCallBack
回调数据对应接口
#### 接口onScenarios
围栏定向促活回调接口
##### 接口定义
```
      public void onScenarios(Context context, Scenarios scenarios, int state, String msg)

```
##### 参数说明

+ context:应用上下文
+ scenarios: 围栏定向促活内容
+ state: 状态码(无论哪种状态码，都表示 APP 已经被拉活正常，都会计费。)  
+ + 0 (JScenarios.JCallBack.Scenarios.CODE.OK_STATE): 成功拉活，且 Push 状态正常 
+ + 1000 (JScenarios.JCallBack.Scenarios.CODE.INIT_NOT_SUCC_STATE): 成功拉活，但 Push 还未初始化
+ + 2000 (JScenarios.JCallBack.Scenarios.CODE.CONFIG_ERROR_STATE)：成功拉活，但 Push 配置有异常，可根据华为通道集成指南配置:https://docs.jiguang.cn/jpush/client/Android/android_3rd_guide#华为通道集成指南
+ msg: 对应信息
   
##### 调用示例
```
JScenarios.setCallBack(this,new JScenarios.JCallBack() {
            @Override
            public void onScenarios(Context context, Scenarios scenarios, int state, String msg) {
                Log.e("JIGUANG-JDemo", TAG + " scenarios: " + scenarios);
                Log.e("JIGUANG-JDemo", TAG + " state: " + state);
                Log.e("JIGUANG-JDemo", TAG + " msg: " + msg);
                //JScenarios.query(context,scenarios.getFenceId());
            }
        });
```
##### code说明

<div align="center" >
	<table border="1" width = "100%">
        <tr bgcolor="#D3D3D3">
            <th style="text-align:center;">code</th>
            <th style="text-align:center;">值</th>
            <th>说明</th>
        </tr>
        <tr style="text-align:center;">
            <td style="text-align:center;" >JScenarios.JCallBack.Scenarios.CODE.OK_STATE</td>
            <td style="text-align:center;">0</td>
            <td>成功拉活，且 Push 状态正常 </td>
        </tr>
        <tr style="text-align:center;">
            <td style="text-align:center;" >JScenarios.JCallBack.Scenarios.CODE.INIT_NOT_SUCC_STATE</td>
            <td style="text-align:center;">1000</td>
            <td>成功拉活，但 Push 还未初始化</td>
        </tr>
        <tr style="text-align:center;">
            <td style="text-align:center;">JScenarios.JCallBack.Scenarios.CODE.CONFIG_ERROR_STATE</td>
            <td>2000</td>
            <td>成功拉活，但 Push 配置有异常，可根据华为通道集成指南配置:https://docs.jiguang.cn/jpush/client/Android/android_3rd_guide#华为通道集成指南</td>
        </tr>
    </table>
</div>


#### onFenceIdInfo
通过JScenarios.query(context, fenceId)的结果回调接口
##### 接口定义
```
       public void onFenceIdInfo(Context context, int code, String errMsg, String fenceId, FenceIdInfo fenceIdInfo)
```
##### 参数说明

+ context:应用上下文
+ code: 状态// 0:成功，其他失败
+ fenceId: 围栏id
+ errMsg: 失败信息
+ fenceIdInfo: 围栏信息数据


##### 代码例子
```
JScenarios.setCallBack(this,new JScenarios.JCallBack() {
        @Override
        public void onFenceIdInfo(Context context, int code, String errMsg, String fenceId, FenceIdInfo fenceIdInfo) {
              String title = "code:" + code + ", fenceId:" + fenceId;
              String content = "errMsg:" + errMsg ;
              String data = title + "\n" + content + "\n" + fenceIdInfo;
      
              Log.e("JIGUANG-JDemo", TAG + " onFenceIdInfo: " + data);
        }
    });
```

##### JCallBack回调数据和含义
```
public static abstract class JCallBack {
        public static class Scenarios {
            public static final class CODE {
                public static final int OK_STATE = 0;// 成功拉活，且 Push 状态正常 
                public static final int INIT_NOT_SUCC_STATE = 1000;// 成功拉活，但 Push 还未初始化
                public static final int CONFIG_ERROR_STATE = 2000;// 成功拉活，但 Push 配置有异常，可根据华为通道集成指南配置:https://docs.jiguang.cn/jpush/client/Android/android_3rd_guide#华为通道集成指南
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
        }

        public static class Message {
            private String url;//自定义信息url
            private String title;//自定义信息标题
            private String content;//自定义信息内容
        }

        public static class FenceIdInfo {
            private String fenceId;//围栏id
            private String fenceCityName;//围栏所在城市
            private String fenceName;//围栏名称
            private String typesName;//围栏类型名称
        }

        public void onScenarios(Context context, Scenarios scenarios, int state, String msg) {//收到后回调

        }

        public void onFenceIdInfo(Context context, int code, String errMsg, String fenceId, FenceIdInfo fenceIdInfo) {

        }
    }

```


