# Gridline R8 / ProGuard rules

# Preserve kotlinx.serialization metadata, serializers, and companion objects
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt

-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Keep generated serializers and models used for JSON persistence
-keep,includedescriptorclasses class com.gridline.app.domain.**$$serializer { *; }
-keepclassmembers class com.gridline.app.domain.** {
    *** Companion;
}
-keepclasseswithmembers class com.gridline.app.domain.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep class com.gridline.app.domain.** { *; }

-keep,includedescriptorclasses class com.gridline.app.engine.**$$serializer { *; }
-keepclassmembers class com.gridline.app.engine.** {
    *** Companion;
}
-keepclasseswithmembers class com.gridline.app.engine.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep enum com.gridline.app.engine.Difficulty { *; }

# Keep Compose Resource generated class references safe
-keep class com.gridline.app.resources.** { *; }
