# ProGuard rules for MonoGluco
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.monogluco.app.data.local.**$$serializer { *; }
-keepclassmembers class com.monogluco.app.data.local.** {
    *** Companion;
}
-keepclasseswithmembers class com.monogluco.app.data.local.** {
    kotlinx.serialization.KSerializer serializer(...);
}
