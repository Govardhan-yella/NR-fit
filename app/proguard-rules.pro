# ProGuard rules for NRfit Android fitness app

# Keep Room entities, DAOs, and database classes from being obfuscated/removed
-keep class androidx.room.** { *; }
-keep class * extends androidx.room.Entity { *; }
-keep class * extends androidx.room.Dao { *; }
-keep class * extends androidx.room.RoomDatabase { *; }

# Keep Room TypeConverters
-keep class * extends androidx.room.TypeConverter { *; }

# Keep ViewModels from being obfuscated/removed
-keep class androidx.lifecycle.ViewModel { *; }
-keep class * extends androidx.lifecycle.ViewModel { *; }
-keep class * extends androidx.lifecycle.AndroidViewModel { *; }

# Keep data models (com.yourbrand.fitness.data and subpackages)
-keep class com.yourbrand.fitness.data.** { *; }
-keep class com.yourbrand.fitness.model.** { *; }
-keep class com.yourbrand.fitness.**.model.** { *; }

# Keep @Entity annotated classes
-keep @androidx.room.Entity class * { *; }

# Keep @Dao annotated classes and their methods
-keep @interface androidx.room.Dao { *; }
-keepclassmembers @androidx.room.Dao class * { *; }

# Keep @Database annotated classes
-keep @androidx.room.Database class * { *; }

# Keep Gson serialized classes and their fields (used with Retrofit/OpenFoodFacts)
-keep class com.google.gson.** { *; }
-keepattributes *Annotation*, Signature, InnerClass, EnclosingClass, EnclosingMethod

# Keep Retrofit service interfaces
-keep interface retrofit2.** { *; }
-keep class retrofit2.** { *; }
-keepattributes Signature
-keepattributes Exceptions
-keepclasseswithmembers interface * {
    @retrofit2.http.* <methods>;
}

# Keep OkHttp logging interceptor classes
-keep class okhttp3.logging.** { *; }

# Keep MPAndroidChart classes
-keep class com.github.mikephil.charting.** { *; }
-keep interface com.github.mikephil.charting.** { *; }

# Keep Glide generated classes
-keep class com.bumptech.glide.** { *; }
-keep public class * implements com.bumptech.glide.module.GlideModule
-keep public class * extends com.bumptech.glide.AppGlideModule
-keep public class * extends com.bumptech.glide.module.AppGlideModule
-keep public class * extends com.bumptech.glide.module.LibraryGlideModule

# Keep CameraX classes
-keep class androidx.camera.** { *; }

# Keep ML Kit classes
-keep class com.google.mlkit.** { *; }

# Keep navigation classes
-keep class androidx.navigation.** { *; }

# Keep LiveData and lifecycle classes
-keep class androidx.lifecycle.** { *; }

# Keep annotation types used by Room and other libraries
-keep @interface androidx.room.Entity
-keep @interface androidx.room.Dao
-keep @interface androidx.room.Database
-keep @interface androidx.room.TypeConverter
-keep @interface androidx.room.PrimaryKey
-keep @interface androidx.room.ColumnInfo
-keep @interface androidx.room.Ignore
-keep @interface androidx.room.ForeignKey
-keep @interface androidx.room.Index

# Preserve line numbers for debugging
-keepattributes SourceFile, LineNumberTable

# Do not shrink, optimize or obfuscate test code
-keep class * extends junit.framework.TestCase { *; }
-keep class * extends androidx.test.** { *; }

# Warn rules - suppress known harmless warnings
-dontwarn androidx.room.**
-dontwarn com.google.mlkit.**
-dontwarn com.github.mikephil.charting.**
