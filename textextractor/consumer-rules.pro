# These rules will be applied to apps that consume this library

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
