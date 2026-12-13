# JNI entry points are resolved by symbol name, so R8 must not rename the
# bridge class or its native methods.
-keep class cn.enaium.harfbuzz.Jni { *; }
