# Mohit Music ProGuard / R8 Rules
-keep class org.mozilla.javascript.** { *; }
-keep class org.mozilla.classfile.ClassFileWriter
-dontwarn org.mozilla.javascript.tools.**

-keep class com.mohityadav.mohitmusic.core.model.** { *; }
-keep class com.mohityadav.mohitmusic.data.db.** { *; }
