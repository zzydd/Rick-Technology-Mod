# Rick Technology conservative release obfuscation.
# Name obfuscation only: shrinking and optimization are deliberately disabled because
# NeoForge performs annotation scanning and Minecraft uses codecs/serialization.

-dontshrink
-dontoptimize
-dontnote
-dontwarn

-keepattributes Exceptions,InnerClasses,EnclosingMethod,Signature,*Annotation*,AnnotationDefault,MethodParameters,Record,PermittedSubclasses

# NeoForge discovers these entry points through annotations.
-keep @net.neoforged.fml.common.Mod class * { *; }
-keep @net.neoforged.fml.common.EventBusSubscriber class * { *; }
-keepclassmembers class * {
    @net.neoforged.bus.api.SubscribeEvent <methods>;
}

-keepclassmembers enum * {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}
-keepclasseswithmembernames,includedescriptorclasses class * {
    native <methods>;
}

# Preserve line numbers for privately retracing crash reports, but hide source file names.
-renamesourcefileattribute SourceFile
-keepattributes SourceFile,LineNumberTable
