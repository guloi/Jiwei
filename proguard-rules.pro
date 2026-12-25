# R8 配置

# kotlinx.serialization 生成的 serializer 不能被裁掉。
-keepattributes *Annotation*, InnerClasses, Signature, Exceptions
-dontnote kotlinx.serialization.AnnotationsKt

-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}

-keep,includedescriptorclasses class com.kus.jiwei.**$$serializer { *; }
-keepclassmembers class com.kus.jiwei.** {
    *** Companion;
}
-keepclasseswithmembers class com.kus.jiwei.** {
    kotlinx.serialization.KSerializer serializer(...);
}
