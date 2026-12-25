# Add project specific ProGuard rules here.
# You can control the set of applied configuration files using the
# proguardFiles setting in build.gradle.
#
# For more details, see
#   http://developer.android.com/guide/developing/tools/proguard.html

# If your project uses WebView with JS, uncomment the following
# and specify the fully qualified class name to the JavaScript interface
# class:
#-keepclassmembers class fqcn.of.javascript.interface.for.webview {
#   public *;
#}

# Uncomment this to preserve the line number information for
# debugging stack traces.
#-keepattributes SourceFile,LineNumberTable

# If you keep the line number information, uncomment this to
# hide the original source file name.
#-renamesourcefileattribute SourceFile

# Preserve Firestore data model classes and annotations for reflection-based deserialization
-keep @androidx.annotation.Keep class * { *; }
-keepclassmembers class com.example.data.** {
    <fields>;
    <init>(...);
    public *;
}
-keepattributes Signature,RuntimeVisibleAnnotations,AnnotationDefault,*Annotation*,EnclosingMethod,InnerClasses
-keep class com.google.firebase.firestore.IgnoreExtraProperties { *; }
-keep class com.google.firebase.firestore.DocumentId { *; }
-keep class com.google.firebase.firestore.ServerTimestamp { *; }

# Keep Google Play / Credential Manager / Firebase AI serialization helpers safe
-dontwarn com.google.errorprone.annotations.**
-dontwarn javax.annotation.**
-dontwarn org.slf4j.**

