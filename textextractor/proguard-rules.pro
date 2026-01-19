# Add project specific ProGuard rules here.
# You can control the set of applied configuration files using the
# proguardFiles setting in build.gradle.kts.

# Keep SDK public API
-keep public class com.textextractor.sdk.TextExtractor {
    public *;
}

-keep public class com.textextractor.sdk.config.TextExtractorConfig {
    public *;
}

-keep public class com.textextractor.sdk.config.TextExtractorConfig$Builder {
    public *;
}

# Keep data models for JSON serialization
-keep class com.textextractor.sdk.models.** { *; }

# OkHttp
-dontwarn okhttp3.**
-dontwarn okio.**
-keepnames class okhttp3.internal.publicsuffix.PublicSuffixDatabase

# Moshi
-keepclasseswithmembers class * {
    @com.squareup.moshi.* <methods>;
}
-keep @com.squareup.moshi.JsonQualifier interface *

# Kotlin
-keep class kotlin.Metadata { *; }
