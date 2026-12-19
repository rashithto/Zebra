# Keep Room entities, DAOs, and database classes
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao interface * { *; }

# Keep Moshi models & generated adapters
-keepclassmembers class * {
    @com.squareup.moshi.Json <fields>;
}
-keep @com.squareup.moshi.JsonClass class * { *; }

# Keep launcher services & overlay components
-keep class com.example.services.LaunchAccessibilityService { *; }
-keep class com.example.services.LaunchNotificationListenerService { *; }
-keep class com.example.services.DynamicIslandOverlayService { *; }

# Keep Kotlin coroutines & Compose runtime metadata
-dontwarn kotlin.coroutines.**
-dontwarn okhttp3.**
-dontwarn retrofit2.**
-keepattributes Signature,InnerClasses,EnclosingMethod,AnnotationDefault,*Annotation*
