# Keep kotlinx.serialization models
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt

-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}

-keep,includedescriptorclasses class com.adhanpro.app.domain.model.**$$serializer { *; }
-keepclassmembers class com.adhanpro.app.domain.model.** {
    *** Companion;
}
-keepclasseswithmembers class com.adhanpro.app.domain.model.** {
    kotlinx.serialization.KSerializer serializer(...);
}
