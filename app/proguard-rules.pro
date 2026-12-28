# Production ProGuard & R8 Configuration for StorePoint POS

# 1. Line numbers & debugging attributes
-keepattributes SourceFile,LineNumberTable
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod

# 2. Room Database, FTS4 & ViewModel Rules
-keep class androidx.room.Room { *; }
-keep class * extends androidx.room.RoomDatabase {
    public <init>();
}
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Fts4 class * { *; }
-keep @androidx.room.Dao interface * { *; }
-keep class * extends androidx.room.migration.Migration { *; }
-keep class * extends androidx.lifecycle.ViewModel {
    public <init>(...);
}
-keep class com.munzo.storepoint.ui.StorePointViewModel {
    public <init>(...);
}
-keep class com.example.ui.StorePointViewModel {
    public <init>(...);
}
-keep class com.munzo.storepoint.data.AppDatabase_Impl { *; }
-dontwarn androidx.room.paging.**

# 3. Data & Domain Models (prevent stripping of SQLite reflection/columns)
-keep class com.munzo.storepoint.data.** { *; }
-keepclassmembers class com.munzo.storepoint.data.** { *; }
-keep class com.munzo.storepoint.domain.** { *; }

# 4. Biometric, FileProvider, ML Kit Barcode Scanning, CameraX & Expressive Graphics JNI
-keep class androidx.biometric.** { *; }
-keep class androidx.core.content.FileProvider { *; }
-keep class com.google.mlkit.vision.barcode.** { *; }
-keep class com.google.mlkit.vision.common.** { *; }
-keep class androidx.camera.** { *; }
-keep class androidx.graphics.path.** { *; }
-keep class androidx.graphics.shapes.** { *; }
-dontwarn androidx.camera.**
-dontwarn com.google.mlkit.**

# 5. Kotlin Coroutines
-dontwarn kotlinx.coroutines.**
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}

# 6. Device Admin, File Sharing & App Entrypoints
-keep class com.munzo.storepoint.StorePointApplication { *; }
-keep class com.munzo.storepoint.StorePointDeviceAdminReceiver { *; }
-keep class com.munzo.storepoint.BootReceiver { *; }
-keep class com.munzo.storepoint.MainActivity { *; }
-keep class com.munzo.storepoint.util.** { *; }
