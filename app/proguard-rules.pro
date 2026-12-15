# Keep kotlinx.serialization serializers
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt

-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.karl.kkcalendar.data.remote.**$$serializer { *; }
-keepclassmembers class com.karl.kkcalendar.data.remote.** {
    *** Companion;
}
-keepclasseswithmembers class com.karl.kkcalendar.data.remote.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Keep Glance ActionCallback subclasses instantiated via reflection
-keep class * implements androidx.glance.appwidget.action.ActionCallback {
    public <init>();
}
