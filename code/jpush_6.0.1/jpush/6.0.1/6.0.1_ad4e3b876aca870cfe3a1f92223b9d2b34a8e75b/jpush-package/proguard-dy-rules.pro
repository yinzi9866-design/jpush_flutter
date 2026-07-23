#-libraryjars /usr/local/sdk_soft/android-sdk-macosx/platforms/android-23/android.jar

-optimizations !code/simplification/arithmetic,!field/*,!class/merging/*
# 不做预校验 https://www.likecs.com/ask-802130.html https://blog.csdn.net/weixin_30872337/article/details/97418485
-dontpreverify
-dontusemixedcaseclassnames
-dontskipnonpubliclibraryclasses
-dontnote
-verbose
-dontshrink
-keepattributes Signature
-optimizations !code/simplification/arithmetic,!field/*,!class/merging/*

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

-keepattributes *Annotation*

-applymapping dy.mapping

-flattenpackagehierarchy cn.p.jpush

-keep class cn.jpush.android.base.**{
    *;
}
-keep class cn.jpush.android.ui.PopWinActivityImpl{
    *;
}
-keep class cn.jpush.android.ui.PushActivityImpl{
    *;
}
-keep public class cn.jpush.android.ui.RoundedImageView {*;}
-keep public class cn.jpush.android.ui.ShadowViewCard {*;}

-keep public class cn.jpush.android.webview.bridge.HostJsScope {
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

-keepclassmembers class * {
      @android.webkit.JavascriptInterface <methods>;
 }

-dontwarn cn.jiguang.**
-dontwarn cn.jpush.**





