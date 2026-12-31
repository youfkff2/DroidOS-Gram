# TDLib JNI bindings are reached from native code.
-keep class org.drinkless.tdlib.** { *; }
-keep class dev.g000sha256.tdl.** { *; }
-dontwarn org.drinkless.tdlib.**
