# JPush厂商动态加载版集成文档

## 1. 产品说明

极光推送（JPush）是一个端到端的推送服务，使得服务器端消息能够及时地推送到终端用户手机上，让开发者积极地保持与用户的连接，从而提高用户活跃度、提高应用的留存率。

JPush厂商动态加载版优点：动态加载厂商通道版本可根据设备系统自动适配相应的厂商推送服务，无需另外手动集成厂商通道，大大减少了开发者接入时间和 APP 的体量。

## 2. 配置说明

- libs/(cpu-type)/libjcore2xy.so
  - 各种 CPU 类型的 native 开发包。
- libs/jcore-android-2.x.y.jar
  - JCore包
- libs/jpush-android-3.x.y.jar
  - JPush包
- libs/jpush-android-3.x.y-thirdplugin.jar
  - JPush厂商通道动态加载版基础功能jar包
- assets/jpush/2000-version-basic-v3.x.y.jar
  - JPush厂商通道动态加载版基础组件jar包
- res
  - 集成极光通道必须添加的资源文件
- third/res
  - 集成厂商通道必须添加的资源文件
- example
  - 是一个完整的 Android 项目，通过这个演示了 JPush SDK 的基本用法，可以用来做参考。

## 3. 极光通道配置

### 3.1 导入文件

1. 将libs/(cpu-type)/libjcore2xy.so拷贝到工程libs/目录下
2. 将libs/jcore-android-2.x.y.jar拷贝到工程libs/目录下
3. 将libs/jpush-android-3.x.y.jar拷贝到工程libs/目录下
4. 将res/资源文件拷贝到工程res/目录下

### 3.2 build.gradle

```
android {
    ......
    defaultConfig {
        applicationId "应用包名"
        ......
        ndk {
            //选择要添加的对应cpu类型的 .so 库。还可以添加 'x86', 'x86_64', 'mips', 'mips64'
            abiFilters 'armeabi', 'armeabi-v7a', 'arm64-v8a'
        }
        manifestPlaceholders = [
                JPUSH_APPKEY : "应用AppleKey",  //使用包名申请到的AppKey,按需修改
                JPUSH_CHANNEL: "应用Channel"    //方便开发者统计APK分发渠道,按需修改
        ]
    }
    ......
    sourceSets {
        main {
            jniLibs.srcDirs = ['libs']
        }
    }
}
```

```
dependencies {
    implementation 'jcore-android-2.x.y.jar'
    implementation 'jpush-android-3.x.y.jar'
}
```

### 3.3 AndroidManifest

```
    <permission
        android:name="${applicationId}.permission.JPUSH_MESSAGE"
        android:protectionLevel="signature" />

    <!-- Required -->
    <uses-permission android:name="${applicationId}.permission.JPUSH_MESSAGE" />

    <uses-permission android:name="android.permission.INTERNET" />
    <uses-permission android:name="android.permission.READ_PHONE_STATE" />
    <uses-permission android:name="android.permission.WRITE_EXTERNAL_STORAGE" />
    <uses-permission android:name="android.permission.READ_EXTERNAL_STORAGE" />
    <uses-permission android:name="android.permission.MOUNT_UNMOUNT_FILESYSTEMS" />
    <uses-permission android:name="android.permission.ACCESS_NETWORK_STATE" />
    <uses-permission android:name="android.permission.ACCESS_WIFI_STATE" />

    <!-- Optional. Required for location feature -->
    <uses-permission android:name="android.permission.ACCESS_BACKGROUND_LOCATION" />
    <uses-permission android:name="android.permission.SYSTEM_ALERT_WINDOW" />
    <uses-permission android:name="android.permission.ACCESS_COARSE_LOCATION" />
    <uses-permission android:name="android.permission.CHANGE_WIFI_STATE" />
    <uses-permission android:name="android.permission.ACCESS_FINE_LOCATION" />
    <uses-permission android:name="android.permission.ACCESS_LOCATION_EXTRA_COMMANDS" />
    <uses-permission android:name="android.permission.CHANGE_NETWORK_STATE" />
    <uses-permission android:name="android.permission.GET_TASKS" />
    <uses-permission android:name="android.permission.VIBRATE" />
```

```
    <application
        android:icon="@drawable/ic_launcher"
        android:label="@string/app_name"
        android:name="Your Application Name">

        <!-- Required SDK 核心功能-->
        <!-- 可配置 android:process 参数将 PushService 放在其他进程中 -->
        <service
            android:name="cn.jpush.android.service.PushService"
            android:enabled="true"
            android:exported="false">
            <intent-filter>
                <action android:name="cn.jpush.android.intent.REGISTER" />
                <action android:name="cn.jpush.android.intent.REPORT" />
                <action android:name="cn.jpush.android.intent.PushService" />
                <action android:name="cn.jpush.android.intent.PUSH_TIME" />
            </intent-filter>
        </service>

        <!-- since 3.0.9 Required SDK 核心功能-->
        <provider
            android:authorities="${applicationId}.DataProvider"
            android:name="cn.jpush.android.service.DataProvider"
            android:exported="false" />

        <!-- since 1.8.0 option 可选项。用于同一设备中不同应用的 JPush 服务相互拉起的功能。 -->
        <!-- 若不启用该功能可删除该组件，或把 enabled 设置成 false ；App 不会被其他 App 拉起，但会拉起其他的 App。 -->
        <service
            android:name="cn.jpush.android.service.DaemonService"
            android:enabled="true"
            android:exported="true">
            <intent-filter>
                <action android:name="cn.jpush.android.intent.DaemonService" />
                <category android:name="${applicationId}" />
            </intent-filter>
        </service>

        <!-- since 3.1.0 Required SDK 核心功能-->
        <provider
            android:authorities="${applicationId}.DownloadProvider"
            android:name="cn.jpush.android.service.DownloadProvider"
            android:exported="true" />

        <!-- Required SDK 核心功能-->
        <receiver
            android:name="cn.jpush.android.service.PushReceiver"
            android:enabled="false"
            android:enabled="true">
            <intent-filter android:priority="1000">
                <action android:name="cn.jpush.android.intent.NOTIFICATION_RECEIVED_PROXY" />
                <category android:name="${applicationId}" />
            </intent-filter>
        </receiver>

        <!-- Required SDK 核心功能-->
        <activity
            android:name="cn.jpush.android.ui.PushActivity"
            android:configChanges="orientation|keyboardHidden"
  android:permission="${applicationId}.permission.JPUSH_MESSAGE"
            android:exported="false"
            android:theme="@android:style/Theme.NoTitleBar">
            <intent-filter>
                <action android:name="cn.jpush.android.ui.PushActivity" />

                <category android:name="android.intent.category.DEFAULT" />
                <category android:name="${applicationId}" />
            </intent-filter>
        </activity>

        <!-- SDK 核心功能-->
        <activity
            android:name="cn.jpush.android.ui.PopWinActivity"
            android:configChanges="orientation|keyboardHidden"
  android:permission="${applicationId}.permission.JPUSH_MESSAGE"
            android:exported="false"
            android:theme="@style/JPushDialogStyle">
            <intent-filter>
                <category android:name="android.intent.category.DEFAULT" />
                <category android:name="${applicationId}" />
            </intent-filter>
        </activity>

        <!-- 注意此配置在 JPush 3.2.0 及以前版本是必须配置，3.2.0 以后版本已废弃此配置-->
        <service
            android:name="cn.jpush.android.service.DownloadService"
            android:enabled="true"
            android:exported="false"></service>

        <!-- Since JCore2.0.0 Required SDK核心功能-->
        <!-- 可配置android:process参数将Service放在其他进程中；android:enabled属性不能是false -->
        <!-- 这个是自定义Service，要继承极光JCommonService，可以在更多手机平台上使得推送通道保持的更稳定 -->
        <service
            android:name="xx.xx.XService"
            android:enabled="true"
            android:exported="false"
            android:process=":pushcore">
            <intent-filter>
                <action android:name="cn.jiguang.user.service.action" />
            </intent-filter>
        </service>

        <!-- Required SDK 核心功能-->
        <receiver android:name="cn.jpush.android.service.AlarmReceiver" />

        <!-- 5.2.0开始所有事件将通过该类回调 -->
        <!-- 该广播需要继承 JPush 提供的 JPushMessageReceiver 类, 并如下新增一个 Intent-Filter -->
        <service
            android:name="自定义 Receiver"
            android:enabled="true"
            android:exported="false">
            <intent-filter>
                <action android:name="cn.jpush.android.intent.RECEIVER_MESSAGE" />
                <category android:name="${applicationId}" />
            </intent-filter>
        </service>

        <!-- User defined. 用户自定义的广播接收器-->
        <!-- 这是3.3.0之前版本的接收方式，5.2.0开始是通过继承 JPushMessageReceiver并配置来接收所有事件回调。>
        <!-- 如果仍然需要在这个Receiver里接收，需要在JPushMessageReceiver 的子类里不重写对应的回调方法，或者重写方法且调用super-->
        <receiver
            android:name="您自己定义的 Receiver"
            android:enabled="true"
            android:exported="false">
            <intent-filter>
                <!--Required 用户注册 SDK 的 intent-->
                <action android:name="cn.jpush.android.intent.REGISTRATION" />
                <!--Required 用户接收 SDK 消息的 intent-->
                <action android:name="cn.jpush.android.intent.MESSAGE_RECEIVED" />
                <!--Required 用户接收 SDK 通知栏信息的 intent-->
                <action android:name="cn.jpush.android.intent.NOTIFICATION_RECEIVED" />
                <!--Required 用户打开自定义通知栏的 intent-->
                <action android:name="cn.jpush.android.intent.NOTIFICATION_OPENED" />
                <!-- 接收网络变化 连接/断开 since 1.6.3 -->
                <action android:name="cn.jpush.android.intent.CONNECTION" />
                <category android:name="${applicationId}" />
            </intent-filter>
        </receiver>

        <!-- User defined. 用户自定义 Receiver 接收被拉起回调-->
        <!-- 自定义 Receiver 组件，继承cn.jpush.android.service.WakedResultReceiver类,复写onWake(int wakeType)或 onWake(Context context, int wakeType)方法以监听被拉起 -->
        <receiver android:name="xx.xx.xx.MyWakedResultReceiver">
            <intent-filter>
                <action android:name="cn.jpush.android.intent.WakedReceiver" />
                <category android:name="${applicationId}" />
            </intent-filter>
        </receiver>

        <!--Required SDK核心功能 since 3.3.0-->
        <activity
            android:name="cn.jpush.android.service.JNotifyActivity"
            android:exported="true"
            android:taskAffinity=""
            android:theme="@style/JPushTheme">
            <intent-filter>
                <action android:name="cn.jpush.android.intent.JNotifyActivity" />
                <category android:name="android.intent.category.DEFAULT"/>
                <category android:name="${applicationId}" />
            </intent-filter>
        </activity>
 <!-- since 4.6.0 Required SDK核心功能 -->
        <activity
            android:name="cn.android.service.JTransitActivity"
            android:exported="true"
            android:taskAffinity=""
            android:theme="@style/JPushTheme" >
            <intent-filter>
                <action android:name="cn.android.service.JTransitActivity" />
                <category android:name="android.intent.category.DEFAULT"/>

                <category android:name="${applicationId}" />
            </intent-filter>
        </activity>
        <!-- Required. For publish channel feature -->
        <meta-data
            android:name="JPUSH_CHANNEL"
            android:value="${JPUSH_CHANNEL}" />
        <!-- Required. AppKey copied from Portal -->
        <meta-data
            android:name="JPUSH_APPKEY"
            android:value="${JPUSH_APPKEY}" />
    </application>
```

### 3.4 Application

```
    @Override
    public void onCreate() {
        super.onCreate();
        JPushInterface.setDebugMode(true);
         JPushInterface.init(this);
    }

    @Override
    protected void attachBaseContext(Context base) {
        JPushInterface.attachBaseContext(base);
        super.attachBaseContext(base);
    }
```

## 4.厂商通道配置

只需在极光通道的配置基础上添加即可

### 4.1 导入文件

1. 将libs/jpush-android-3.x.y-thirdplugin.jar拷贝到工程libs/目录下
2. 将assets下面的jpush整个目录拷贝到工程assets/目录下,请自行选择需要集成的插件。插件名称为xxxx-version-厂商-vx.x.x.bks。2000-version-basic-vx.x.x.bks为必须放置的包
3. res/资源文件拷贝到工程res/目录下
4. 如果需要集成华为通道，需要把other/huawei下面对应的目录都放到工程目录中
5. fcm仅支持本地集成。请参考other/fcm中的集成文档进行集成

> 注意：
> 1.集成动态加载版厂商通道，不能同时集成普通版厂商通道。
> 2.如本地有集成过普通版厂商通道，请删除jpush-android-plugin-xxx.jar和厂商推送jar/aar包。
> 3.华为目前最新官方版本为4.0.2.300，动态加载方案仅支持华为2.6.3版本

### 4.2 build.gradle

```
android {
    ......
    defaultConfig {
        applicationId "应用包名"
        ......
        ndk {
            //选择要添加的对应cpu类型的 .so 库。还可以添加 'x86', 'x86_64', 'mips', 'mips64'
            abiFilters 'armeabi', 'armeabi-v7a', 'arm64-v8a'
        }
        manifestPlaceholders = [
                JPUSH_APPKEY : "应用AppleKey",  //使用包名申请到的AppKey,按需修改
                JPUSH_CHANNEL: "应用Channel",    //方便开发者统计APK分发渠道,按需修改
                //huawei
                HUAWEI_APPID:"appid=在portal端填入的值",
                //xiaomi
                XIAOMI_APPID:"MI-在portal端填入的值",
                XIAOMI_APPKEY:"MI-在portal端填入的值"
                //meizu
                MEIZU_APPKEY:"MZ-在portal端填入的值",
                MEIZU_APPID:"MZ-在portal端填入的值",
                //oppo
                OPPO_APPKEY:"OP-在portal端填入的值",
                OPPO_APPID:"OP-在portal端填入的值",
                OPPO_APPSECRET:"OP-在portal端填入的值",
                //vivo
                VIVO_APPKEY:"在portal端填入的值",
                VIVO_APPID:"在portal端填入的值"
        ]
    }
    ......
    sourceSets {
        main {
            jniLibs.srcDirs = ['libs']
        }
    }
}
```

```
dependencies {
    implementation 'jcore-android-2.x.y.jar'
    implementation 'jpush-android-3.x.y.jar'
    implementation 'jpush-android-3.x.y-thirdplugin.jar' 
}
```

### 4.3 AndroidManifest.xml

```
  <!-- xiaomi-->
  <permission
      android:name="${applicationId}.permission.MIPUSH_RECEIVE"
      android:protectionLevel="signature" />
  <uses-permission android:name="${applicationId}.permission.MIPUSH_RECEIVE" />
  
  <!-- meizu-->
	<uses-permission android:name="com.meizu.c2dm.permission.RECEIVE" />
	<permission
		android:name="${applicationId}.permission.C2D_MESSAGE"
		android:protectionLevel="signature" />
	<uses-permission android:name="${applicationId}.permission.C2D_MESSAGE" />  
  
  <!-- oppo-->
  <uses-permission android:name="com.coloros.mcs.permission.RECIEVE_MCS_MESSAGE"/>
  <!--since 3.4.0 oppo need-->
  <uses-permission android:name="com.heytap.mcs.permission.RECIEVE_MCS_MESSAGE" />
  
  <!-- vivo 5.8.0-->
    <permission android:name="${applicationId}.permission.JPUSH_MESSAGE"
        android:protectionLevel="signature"/>
    <uses-permission android:name="${applicationId}.permission.JPUSH_MESSAGE"/>

```

```
        <!-- huawei start-->
        <activity
            android:name="com.huawei.hms.activity.BridgeActivity"
            android:configChanges="orientation|locale|screenSize|layoutDirection|fontScale"
            android:excludeFromRecents="true"
            android:exported="false"
            android:hardwareAccelerated="true"
            android:theme="@android:style/Theme.Translucent" >
            <meta-data
                android:name="hwc-theme"
                android:value="androidhwext:style/Theme.Emui.Translucent" />
        </activity>

        <receiver android:name="cn.jpush.android.service.PluginHuaweiPlatformsReceiver">
            <intent-filter>
                <action android:name="com.huawei.android.push.intent.REGISTRATION" /> 
                <action android:name="com.huawei.android.push.intent.RECEIVE" />
                <action android:name="com.huawei.android.push.intent.CLICK" />
                <action android:name="com.huawei.intent.action.PUSH_STATE" />
            </intent-filter>
            <meta-data
                android:name="CS_cloud_ablitity"
                android:value="successRateAnalytics" />
        </receiver>

        <provider android:name="com.huawei.hms.update.provider.UpdateProvider"
            android:authorities="${applicationId}.hms.update.provider" android:exported="false"
            android:grantUriPermissions="true"></provider>
            
        <meta-data
            android:name="com.huawei.hms.client.appid"
            android:value="${HUAWEI_APPID}" />
        <!-- huawei end-->
        
        <!--xiaomi start-->
        <service
            android:name="com.xiaomi.push.service.XMJobService"
            android:enabled="true"
            android:exported="false"
            android:permission="android.permission.BIND_JOB_SERVICE"
            android:process=":pushcore" />
            
        <service
            android:name="com.xiaomi.push.service.XMPushService"
            android:enabled="true"
            android:process=":pushcore" />
            
        <service
            android:name="com.xiaomi.mipush.sdk.PushMessageHandler"
            android:enabled="true"
            android:exported="true" />
            
        <service
            android:name="com.xiaomi.mipush.sdk.MessageHandleService"
            android:enabled="true" />

       
     

        <receiver
            android:name="cn.jpush.android.service.PluginXiaomiPlatformsReceiver"
            android:exported="true">
            <intent-filter>
                <action android:name="com.xiaomi.mipush.RECEIVE_MESSAGE" />
            </intent-filter>
            <intent-filter>
                <action android:name="com.xiaomi.mipush.MESSAGE_ARRIVED" />
            </intent-filter>
            <intent-filter>
                <action android:name="com.xiaomi.mipush.ERROR" />
            </intent-filter>
        </receiver>
    <activity
            android:name="com.xiaomi.mipush.sdk.NotificationClickedActivity"
            android:enabled="true"
            android:excludeFromRecents="true"
            android:exported="true"
            android:launchMode="singleInstance"
            android:theme="@android:style/Theme.Translucent.NoTitleBar" >
            <meta-data
                android:name="supportStyle"
                android:value="scene|voip" />
        </activity>
        <meta-data
            android:name="XIAOMI_APPID"
            android:value="${XIAOMI_APPID}\" />
        <meta-data
            android:name="XIAOMI_APPKEY"
            android:value="${XIAOMI_APPKEY}\" />
        <!--xiaomi end-->
        
        <!--meizu start-->
        <receiver android:name="cn.jpush.android.service.PluginMeizuPlatformsReceiver">
            <intent-filter>
                <action android:name="com.meizu.flyme.push.intent.MESSAGE" />
                <action android:name="com.meizu.flyme.push.intent.REGISTER.FEEDBACK" />
                <action android:name="com.meizu.flyme.push.intent.UNREGISTER.FEEDBACK" />
                <action android:name="com.meizu.c2dm.intent.REGISTRATION" />
                <action android:name="com.meizu.c2dm.intent.RECEIVE" />
                <category android:name="${applicationId}" />
            </intent-filter>
        </receiver>
        
        <meta-data
            android:name="MEIZU_APPKEY"
            android:value="${MEIZU_APPKEY}" />
        
        <meta-data
            android:name="MEIZU_APPID"
            android:value="${MEIZU_APPID}" />
        <!--meizhu end-->

        <!-- oppo start-->
        <service android:name="cn.jpush.android.service.PluginOppoPushService"
                    android:permission="com.coloros.mcs.permission.SEND_MCS_MESSAGE">
                    <intent-filter>
                        <action android:name="com.coloros.mcs.action.RECEIVE_MCS_MESSAGE" />
                    </intent-filter>
             </service>
        
                <!-- since 3.4.0 oppo 核心功能-->
                <service
                    android:name="com.heytap.mcssdk.AppPushService"
                    android:permission="com.heytap.mcs.permission.SEND_MCS_MESSAGE">
                    <intent-filter>
                        <action android:name="com.heytap.mcs.action.RECEIVE_MCS_MESSAGE" />
                    </intent-filter>
                </service>

        <meta-data
            android:name="OPPO_APPKEY"
            android:value="${OPPO_APPKEY}" />

        <meta-data
            android:name="OPPO_APPID"
            android:value="${OPPO_APPID}" />

        <meta-data
            android:name="OPPO_APPSECRET"
            android:value="${OPPO_APPSECRET}" />
        <!-- oppo end-->

        <!--vivo start-->
        <receiver android:name="cn.jpush.android.service.PluginVivoMessageReceiver"
                  android:exported="false"
                  android:permission="${applicationId}.permission.JPUSH_MESSAGE">
            <intent-filter>
                <action android:name="com.vivo.pushclient.action.RECEIVE" />
            </intent-filter>
        </receiver>

        <service
            android:name="com.vivo.push.sdk.service.CommandClientService"
            android:permission="com.push.permission.UPSTAGESERVICE"
            android:exported="true" />

        <meta-data
            android:name="com.vivo.push.api_key"
            android:value="${VIVO_APPKEY}" />

        <meta-data
            android:name="com.vivo.push.app_id"
            android:value="${VIVO_APPID}" />
        <!--vivo end-->

    </application>
```















