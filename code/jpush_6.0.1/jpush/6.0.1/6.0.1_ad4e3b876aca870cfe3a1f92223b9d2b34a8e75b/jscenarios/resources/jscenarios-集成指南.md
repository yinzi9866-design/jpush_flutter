# JPush SDK JScenarios集成指南
## 先配置PUSH功能
+ 详情请您按照【[极光推送SDK集成指南](https://docs.jiguang.cn/jpush/client/Android/android_guide)】步骤进行操作（涉及到 SDK 文件则以本文档上述说明为准）。
+ 【[配置华为厂商](https://docs.jiguang.cn/jpush/client/Android/android_3rd_guide#华为通道集成指南)】

## 再配置JScenarios功能

###  重点配置：添加事件接收回调
#### 配置一：配置接收广播（AndroidManifest.xml）
+ 配置接收广播，接收广播类要继承JScenarios.JCallBack接口
```
        <receiver
            android:name=".对应您继承JScenarios.JCallBack的类"
            android:exported="false">
            <intent-filter>
                <action android:name="cn.jpush.android.scenarios.intent.RECEIVER_MESSAGE" />

                <category android:name="${applicationId}" />
            </intent-filter>
        </receiver>
```
#### 配置二：继承SmartFenceService

+ **步骤一：** 继承SmartFenceService，并重写 onScenariosBind 方法
```
public class MySmartFenceService extends SmartFenceService {
    private static final String ACTION = "com.huawei.hms.location.action.common.geofence";
    private static final String JG_ACTION = "com.huawei.hms.location.action.jg.geofence";
    
    @Override
    public IBinder onScenariosBind(Intent intent) {
        if(intent != null && (TextUtils.equals(ACTION, intent.getAction()) || TextUtils.equals(JG_ACTION, intent.getAction()))) {
            String value1 = intent.getStringExtra("fenceId");
            String value2 = intent.getStringExtra("geoId");
            Log.d("MySmartFenceService", "onScenariosBind, intent: " + intent.getExtras());
            
            // 自定义处理逻辑（如埋点上报等）
        
        }
        
        return new Binder();
    }
}

```

+  **步骤二：** 声明MySmartFenceService（AndroidManifest.xml），并移除JScenarios SDK中定义的SmartFenceService的intent-filter
```
    <service android:name=".MySmartFenceService"
        android:permission="com.huawei.hms.location.permission.PENDINGINTENT"
        android:enabled="true"
        android:exported="true">
        <intent-filter>
            <action android:name="com.huawei.hms.location.action.common.geofence" />
            <action android:name="com.huawei.hms.location.action.jg.geofence" />
        </intent-filter>
    </service>
    
    <!-- 移除JScenarios AAR 中 SmartFenceService 的 intent-filter -->
    <service
        android:name="cn.jpush.android.scenarios.service.SmartFenceService"
        tools:node="merge">

        <!-- 使用 remove 指令移除整个 intent-filter -->
        <intent-filter tools:node="remove">
            <action android:name="com.huawei.hms.location.action.common.geofence" />
            <action android:name="com.huawei.hms.location.action.jg.geofence" />
        </intent-filter>
    </service>
```

- **拉活回调接口说明：**
* JScenarios.JCallBack的 onScenarios与 MySmartFenceService的 onScenariosBind接口，均会在拉活成功后触发。
* 为避免数据重复上报，拉活上报埋点逻辑应统一仅在任一接口中实现，不可重复设置。
* 建议优先在 MySmartFenceService的 onScenariosBind接口中实现埋点上报。


### 自动集成 release 包
+ 在应用 module 的 gradle 中 dependencies 节点添加如下代码:

```
    // 如果您已经集成了JPush SDK
    dependencies {
        则直接使用：
        implementation 'cn.jiguang.sdk:jpush_jscenarios:x.y.z' //版本号按照实际填写
        替换掉：
        implementation 'cn.jiguang.sdk:jpush:x.y.z'
    }


    // 如果您未集成过JPush SDK
    dependencies {
        implementation 'cn.jiguang.sdk:jpush_jscenarios:x.y.z' //版本号按照实际填写
    }

```

### 自动集成 Google 包
+ 在应用 module 的 gradle 中 dependencies 节点添加如下代码:

```
    // 如果您已经集成了JPush SDK
    dependencies {
        则直接使用：
        implementation 'cn.jiguang.sdk:jpush-google-jscenarios:x.y.z' //版本号按照实际填写
        替换掉：
        implementation 'cn.jiguang.sdk:jpush-google:x.y.z'
    }


    // 如果您未集成过JPush SDK
    dependencies {
        implementation 'cn.jiguang.sdk: jpush-google-jscenarios:x.y.z' //版本号按照实际填写
    }

```

### 手动集成
+ 如果您已经集成了 JPush SDK
    + 如果使用的是 release 包：则使用 jpush-android-x.y.z-jscenarios.aar 替换 jpush-android-x.y.z.jar
    + 如果使用的是 google play版本：则使用 jpush-android-x.y.z-jscenarios_google_play.aar 替换 jpush-android-x.y.z-google_play.jar

+ 如果您未集成过 JPush SDK
    + 如果选择使用 release 包：复制 jpush-android-x.y.z-jscenarios.aar 到工程 libs/ 目录下。 
    + 如果选择使用 google play 包：复制 jpush-android-x.y.z-jscenarios_google_play.aar 到工程 libs/ 目录下。 

  
### 权限 AndroidManifest 配置
+ 权限
```
    <uses-permission android:name="android.permission.ACCESS_COARSE_LOCATION" />
    <uses-permission android:name="android.permission.ACCESS_FINE_LOCATION" />
```

## 权限说明

<div align="center" >
	<table border="1" width = "100%">
        <tr bgcolor="#D3D3D3">
            <th style="text-align:center;">权限</th>
            <th style="text-align:center;">是否可选</th>
            <th>说明</th>
        </tr>
        <tr style="text-align:center;">
            <td style="text-align:center;">INTERNET</td>
            <td style="text-align:center;">必选</td>
            <td>网络权限。用于实现和服务器通信，以便提供业务服务。</td>
        </tr>
        <tr style="text-align:center;">
            <td style="text-align:center;" >ACCESS_NETWORK_STATE</td>
            <td style="text-align:center;">必选</td>
            <td>查看网络状态的权限。用于实现网络断开后 sdk 重新连接。</td>
        </tr>
        <tr style="text-align:center;">
            <td style="text-align:center;">ACCESS_COARSE_LOCATION</td>
            <td>必选</td>
            <td>如果只是基于行政区域（省市级别）拉活，则可选；<br/>如果需要精确小围栏（商场、景区等）促活则必选。</td>
        </tr>
        <tr style="text-align:center;">
            <td style="text-align:center;">ACCESS_FINE_LOCATION</td>
            <td>必选</td>
            <td> 如果只是基于行政区域（省市级别）拉活，则可选；<br/>如果需要精确小围栏（商场、景区等）促活则必选。 </td>
        </tr>
    </table>
</div>