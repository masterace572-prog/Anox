# Anox release ProGuard/R8 rules (M6)
#
# R8 full mode with default Android optimization rules. These additional
# rules preserve the classes that reflection, serialization, or Hilt
# might reference.

# --- Hilt / Dagger ---
-keep class dagger.hilt.** { *; }
-keep class javax.inject.** { *; }
-keep @dagger.hilt.android.lifecycle.HiltViewModel class * { *; }
-keep class com.anox.ai.** { *; }

# --- Kotlinx Serialization ---
-keepattributes *Annotation*, Signature, InnerClasses, EnclosingMethod
-keepclassmembers class kotlinx.serialization.json.** { *; }

# --- Room ---
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *
-dontwarn androidx.room.paging.**

# --- Compose ---
-dontwarn androidx.compose.**

# --- OkHttp ---
-dontwarn okhttp3.**
-dontwarn okio.**

# --- Lottie ---
-dontwarn com.airbnb.lottie.**

# --- Developer credentials (M6) ---
# Keep the credential injector and generated release credentials class.
-keep class com.anox.ai.core.security.ReleaseCredentialInjector { *; }
-keep class com.anox.ai.core.security.ReleaseCredentials { *; }
-keep class com.anox.ai.core.security.ApiKeyStore { *; }
-keep class com.anox.ai.core.security.KeyCipher { *; }
-keep class com.anox.ai.core.search.SearchCredentialStore { *; }
