#-libraryjars /usr/local/sdk_soft/android-sdk-macosx/platforms/android-23/android.jar

-optimizations !code/simplification/arithmetic,!field/*,!class/merging/*
# 不做预校验 https://www.likecs.com/ask-802130.html https://blog.csdn.net/weixin_30872337/article/details/97418485
-dontpreverify
-dontusemixedcaseclassnames
-dontskipnonpubliclibraryclasses
-dontnote
-verbose
-keepattributes Signature
-keepattributes InnerClasses
-optimizations !code/simplification/arithmetic,!field/*,!class/merging/*

-dontwarn cn.jpush.android.**

-keep public class * extends android.app.Activity
-keep public class * extends android.app.Application
-keep public class * extends android.widget.LinearLayout
-keep public class * extends android.app.Service
-keep public class * extends android.app.IntentService
-keep public class * extends android.content.BroadcastReceiver
-keep public class * extends android.content.ContentProvider
-keep public class * extends android.app.backup.BackupAgentHelper
-keep public class * extends android.preference.Preference
-keep public class com.android.vending.licensing.ILicensingService


#保持所有实现 Serializable 接口的类成员
-keepclassmembers class * implements java.io.Serializable {
    static final long serialVersionUID;
    private static final java.io.ObjectStreamField[] serialPersistentFields;
    private void writeObject(java.io.ObjectOutputStream);
    private void readObject(java.io.ObjectInputStream);
    java.lang.Object writeReplace();
    java.lang.Object readResolve();
}

-applymapping base.mapping

-flattenpackagehierarchy cn.jpush.android


-keep public class cn.jpush.android.service.ServiceInterface
-keep public class cn.jpush.android.api.JPushInterface {
    public static final java.lang.String **;
    public static int **;
    public <methods>;
    private <methods>;
}

-keep class cn.jpush.android.api.JPushInterface$ErrorCode {
    *;
}

-keep class cn.jpush.android.api.JPushInterface$InAppStyle{
    *;
}

-keep public interface cn.jpush.android.api.TagAliasCallback {
      public <methods>;
}

-keep public class cn.jpush.android.api.JPushMessage {
      public <methods>;
}
-keep public class cn.jpush.android.api.JThirdPlatFormInterface {
      *;
}
-keep class cn.jpush.android.data.JPushCollectControl {
    *;
}

-keepattributes InnerClasses
-keep class cn.jpush.android.data.JPushCollectControl$Builder {
    *;
}
-keep public class cn.jpush.android.helper.Logger {
      public <methods>;
}

-keep public class cn.jpush.android.cache.Sp{
    public <methods>;
}
-keep public class cn.jpush.android.cache.Key{
    public <methods>;
}

-keep public class cn.jpush.android.helper.JCoreHelper{
    public <methods>;
}

-keep public class cn.jpush.android.service.** {
    *;
}

-keep public class cn.jpush.android.local.** {
    *;
}

-keep public class cn.jpush.android.api.** {
    public static final java.lang.String **;
    public <methods>;
}

-keep public class cn.jpush.android.api.CmdMessage {
   *;
}
-keep public class cn.jpush.android.api.CustomMessage {
   *;
}
-keep public class cn.jpush.android.api.NotificationMessage {
   *;
}
-keep public class cn.jpush.android.api.CallBackParams {
   *;
}

-keep public class cn.jpush.android.api.PushNotificationBuilder
-keep public class * implements cn.jpush.android.api.PushNotificationBuilder
-keepclassmembers class * implements cn.jpush.android.api.PushNotificationBuilder{
    public <init>(android.content.Context);
    public <init>(android.content.Context, int, int, int, int);
    public <init>(android.content.Context, int, int, int, int, int);
    public java.lang.String **;
    public int **;
}

-keep public class cn.jpush.android.api.MultiActionsNotificationBuilder {
    *;
}
-keep public class cn.jpush.android.service.SisInfo {*;}

-keepattributes *Annotation*
-keep public class cn.jpush.android.util.JavascriptCallback
-keep public class * implements cn.jpush.android.util.JavascriptCallback
-keepclassmembers class * implements cn.jpush.android.util.JavascriptCallback {
    <methods>;
}

-keep public class cn.jpush.android.data.JPushLocalNotification {
	public <methods>;
}
-keep public class cn.jpush.android.data.JPushConfig {
	public <methods>;
}
-keep public class cn.jpush.android.data.JPushConfigEx {
	public <methods>;
}

-keep public class cn.jpush.android.service.JPushMessageReceiver {
    public <methods>;
}

-keep public class cn.jpush.android.support.JPushSupport {
    public <methods>;
}

-keepclasseswithmembernames class * {
    native <methods>;
}

-keepclasseswithmembernames class * {
    public <init>(android.content.Context, android.util.AttributeSet);
}

-keepclasseswithmembernames class * {
    public <init>(android.content.Context, android.util.AttributeSet, int);
}

-keepclassmembers enum * {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

-keep class * implements android.os.Parcelable {
  *;
}

-keep public class cn.jpush.android.webview.bridge.HostJsScope {
    public <methods>;
}
-keep public class cn.jpush.android.ui.FullScreenView {*;}

-keep public class cn.jpush.android.ui.PushActivity {*;}
-keep public class cn.jpush.android.ui.PopWinActivity {*;}
-keep public class cn.jpush.android.ui.RoundedImageView {*;}
-keep public class cn.jpush.android.ui.ShadowViewCard {*;}

-keepclassmembers class * {
      @android.webkit.JavascriptInterface <methods>;
 }

-dontwarn cn.jiguang.**
-dontwarn cn.asus.**
-keep public class cn.asus.**{*;}
-keep public class cn.jpush.android.ups.**{*;}
-keep public class cn.jpush.android.ups.JPushUPSManager{
    public static final java.lang.String **;
    public static int **;
    public <methods>;
    private <methods>;
}





