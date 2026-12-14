# Add project specific ProGuard rules here.
# You can control the set of applied configuration files using the
# proguardFiles setting in build.gradle.
#
# For more details, see
#   http://developer.android.com/guide/developing/tools/proguard.html

# Retrofit 2 rules
-keepattributes Signature, InnerClasses, AnnotationDefault
-keepattributes *Annotation*
-dontwarn retrofit2.**
-keep class retrofit2.** { *; }
-keep interface retrofit2.** { *; }

# Gson rules
-keep class com.google.gson.** { *; }
-keep class com.google.gson.reflect.TypeToken
-keep class * extends com.google.gson.reflect.TypeToken
-keepattributes EnclosingMethod

# Keep Data Models to prevent Gson from failing to map fields
-keep class com.ToBoGaming.TitanMUsicPlayer.LyricsOvhResponse { *; }
-keep class com.ToBoGaming.TitanMUsicPlayer.MusixmatchResponse { *; }
-keep class com.ToBoGaming.TitanMUsicPlayer.MusixmatchMessage { *; }
-keep class com.ToBoGaming.TitanMUsicPlayer.MusixmatchBody { *; }
-keep class com.ToBoGaming.TitanMUsicPlayer.MusixmatchLyrics { *; }
-keep class com.ToBoGaming.TitanMUsicPlayer.LyricsResponse { *; }
-keep class com.ToBoGaming.TitanMUsicPlayer.Playlist { *; }
-keep class com.ToBoGaming.TitanMUsicPlayer.Song { *; }

# Keep Retrofit API Interfaces
-keep interface com.ToBoGaming.TitanMUsicPlayer.LyricsOvhApi { *; }
-keep interface com.ToBoGaming.TitanMUsicPlayer.MusixmatchApi { *; }
-keep interface com.ToBoGaming.TitanMUsicPlayer.MusicBrainzApi { *; }
-keep interface com.ToBoGaming.TitanMUsicPlayer.LrcLibService { *; }

# ProGuard rules for AdMob Mediation Adapters

# AppLovin
-keep class com.applovin.** { *; }
-dontwarn com.applovin.**

# Meta (Facebook)
-keep class com.facebook.ads.** { *; }
-dontwarn com.facebook.ads.**

# IronSource
-keep class com.ironsource.** { *; }
-dontwarn com.ironsource.**
-keepclassmembers class com.ironsource.sdk.controller.IronSourceWebView$JSInterface {
    public *;
}

# Unity Ads
-keep class com.unity3d.ads.** { *; }
-keep class com.unity3d.services.** { *; }
-dontwarn com.unity3d.ads.**

# Liftoff (Vungle)
-keep class com.vungle.warren.** { *; }
-dontwarn com.vungle.warren.**

# Mintegral
-keep class com.mbridge.msdk.** { *; }
-dontwarn com.mbridge.msdk.**

# Pangle
-keep class com.bytedance.sdk.openadsdk.** { *; }
-dontwarn com.bytedance.sdk.openadsdk.**

# MyTarget
-keep class com.my.target.** { *; }
-dontwarn com.my.target.**

# Yandex Ads
-keep class com.yandex.mobile.ads.** { *; }
-dontwarn com.yandex.mobile.ads.**
-keepclassmembers class * implements com.yandex.mobile.ads.nativeads.NativeAdEventListener {
    !private <methods>;
}

-keep class com.admob.mobileads.YandexBanner { *; }
-keep class com.admob.mobileads.YandexInterstitial { *; }
-keep class com.admob.mobileads.YandexRewarded { *; }
-keep class com.admob.mobileads.YandexNative { *; }

-keepclassmembers class com.monetization.ads.banner.InternalAdView {
    public void setAutomaticRefreshingEnabled(boolean);
}

# General AdMob
-keep public class com.google.android.gms.ads.** {
   public *;
}
-keep public class com.google.ads.** {
   public *;
}

# If your project uses WebView with JS, uncomment the following
# and specify the fully qualified class name to the JavaScript interface
# class:
#-keepclassmembers class fqcn.of.javascript.interface.for.webview {
#   public *;
#}

# Uncomment this to preserve the line number information for
# debugging stack traces.
-keepattributes SourceFile,LineNumberTable

# If you keep the line number information, uncomment this to
# hide the original source file name.
-renamesourcefileattribute SourceFile
