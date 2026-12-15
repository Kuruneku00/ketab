-keep class com.ketabkhaneh.app.database.** { *; }
-keep class com.ketabkhaneh.app.backup.** { *; }
-keep class com.ketabkhaneh.app.worker.** { *; }
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod

# Preserve kotlinx.serialization metadata & companion serializers in minified release builds
-keepclassmembers class kotlinx.serialization.json.** { *; }
-keep,includedescriptorclasses class com.ketabkhaneh.app.**$$serializer { *; }
-keepclassmembers class com.ketabkhaneh.app.** {
    *** Companion;
}
-keepclasseswithmembers class com.ketabkhaneh.app.** {
    kotlinx.serialization.KSerializer serializer(...);
}
