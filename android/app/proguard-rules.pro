# Tesseract يستخدم JNI
-keep class com.googlecode.tesseract.android.** { *; }


# تشديد الحماية: إخفاء البنية والأسماء والمصدر
-repackageclasses 'a'
-allowaccessmodification
-overloadaggressively
-renamesourcefileattribute SourceFile
-keepattributes !SourceFile,!LineNumberTable,!LocalVariableTable,!LocalVariableTypeTable
-optimizationpasses 5
-dontusemixedcaseclassnames

# حذف رسائل السجل وفحوصات المكتبة في النسخة النهائية
-assumenosideeffects class android.util.Log {
    public static *** v(...);
    public static *** d(...);
    public static *** i(...);
    public static *** w(...);
    public static *** e(...);
    public static *** println(...);
}
-assumenosideeffects class kotlin.jvm.internal.Intrinsics {
    static void check*(...);
}
-assumenosideeffects class kotlin.jvm.internal.Intrinsics {
    static void throw*(...);
}
