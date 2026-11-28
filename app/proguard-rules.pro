-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod,RuntimeVisibleAnnotations
-keep class app.glassline.core.model.** { *; }
-keepclassmembers class app.glassline.core.model.** { *; }
-keep,includedescriptorclasses class app.glassline.core.model.**$$serializer { *; }
-keepclassmembers class app.glassline.core.model.** {
    *** Companion;
}
-keepclassmembers class * {
    @kotlinx.serialization.Serializable <fields>;
}
-dontwarn kotlinx.serialization.**
-keepclassmembers class kotlinx.serialization.json.** { *; }
