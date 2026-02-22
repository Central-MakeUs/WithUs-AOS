# Add project specific ProGuard rules here.
# You can control the set of applied configuration files using the
# proguardFiles setting in build.gradle.
#
# For more details, see
#   http://developer.android.com/guide/developing/tools/proguard.html

# If your project uses WebView with JS, uncomment the following
# and specify the fully qualified class name to the JavaScript interface
# class:
#-keepclassmembers class fqcn.of.javascript.interface.for.webview {
#   public *;
#}

# Uncomment this to preserve the line number information for
# debugging stack traces.
#-keepattributes SourceFile,LineNumberTable

# If you keep the line number information, uncomment this to
# hide the original source file name.
#-renamesourcefileattribute SourceFile
-dontwarn javax.annotation.Nullable

-keepattributes Signature, InnerClasses, EnclosingMethod
-keepattributes RuntimeVisibleAnnotations, RuntimeVisibleParameterAnnotations
-keep interface retrofit2.** { *; }
-keep class org.withus.app.remote.ApiService { *; }
-dontwarn retrofit2.**


# Kakao SDK 난독화 방지
-keep class com.kakao.sdk.**.model.** { *; }
-keep interface com.kakao.sdk.**.Api { *; }

# 에러 코드 관련 Enum 및 필드 유지 (NoSuchFieldException 방지)
-keepclassmembers enum * {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# Retrofit & OkHttp 관련 (네트워크 인터페이스 보호)
-keepattributes Signature, InnerClasses, EnclosingMethod
-keepattributes RuntimeVisibleAnnotations, RuntimeVisibleParameterAnnotations
-keep interface retrofit2.** { *; }
-keep class com.yeogijeogi.withus.data.remote.** { *; } # ApiService 패키지 경로

# 특정 필드 TokenNotFound 관련 추정 클래스 보호
# (정확한 클래스를 알 수 없을 때 카카오 관련 모델 전체를 유지)
-keep class com.kakao.sdk.auth.model.** { *; }
-keep class org.withus.app.model.** { *; }
-keep class org.withus.app.model.request.** { *; }
-keep class com.google.gson.** { *; }
-dontwarn com.google.gson.**

-keep class * implements com.google.gson.TypeAdapterFactory
-keep class * implements com.google.gson.JsonSerializer
-keep class * implements com.google.gson.JsonDeserializer

-keepattributes Signature
-keepattributes Exceptions
-keep class retrofit2.** { *; }
-keep class okhttp3.** { *; }
-keep interface retrofit2.** { *; }

# API 인터페이스
-keep interface com.widthus.app.network.** { *; }
-keep class com.widthus.app.** { *; }
-keepattributes *Annotation*
-keepattributes Signature
-dontwarn okhttp3.**
-dontwarn retrofit2.**


# 1. 기본적인 Retrofit/OkHttp/Gson 유지
-keepattributes Signature, InnerClasses, EnclosingMethod, RuntimeVisibleAnnotations, RuntimeVisibleParameterAnnotations
-dontwarn retrofit2.**
-dontwarn okhttp3.**
-dontwarn javax.annotation.**

# 2. ApiService 인터페이스 보호 (패키지 경로 정확히 일치시켜야 함)
-keep interface org.withus.app.remote.ApiService { *; }

# 3. 모든 데이터 모델(DTO) 보호 (가장 중요)
-keep class org.withus.app.model.** { *; }
-keep class org.withus.app.model.request.** { *; }

# 4. GSON 관련 설정
-keep class com.google.gson.** { *; }
-keepclassmembers class * {
    @com.google.gson.annotations.SerializedName <fields>;
}

# 5. Enum 클래스 보호 (에러 코드 등)
-keepclassmembers enum * {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# 6. Dagger Hilt 관련 (난독화 시 의존성 주입 실패 방지)
-keep class * extends org.withus.app.di.** { *; }

-keepclassmembers class * {
    @com.google.gson.annotations.SerializedName <fields>;
}

# --- [1. 우리 앱 프로젝트 보호 (가장 중요)] ---
# 모든 Repository, ViewModel, DI, Remote 관련 클래스 이름 유지
-keep class org.withus.app.remote.** { *; }
-keep class org.withus.app.repository.** { *; }
-keep class org.withus.app.di.** { *; }
-keep class org.withus.app.token.** { *; }
-keep class org.withus.app.model.** { *; }

# --- [2. Dagger Hilt 관련 설정] ---
# Hilt가 생성한 클래스들에 대한 경고 무시 및 유지
-keep class * { @dagger.hilt.android.lifecycle.HiltViewModel <methods>; }
-keep class * extends org.withus.app.di.** { *; }
-dontwarn org.withus.app.di.**
-dontwarn dagger.hilt.android.internal.**

# --- [3. Retrofit & OkHttp & GSON] ---
-keepattributes Signature, InnerClasses, EnclosingMethod, RuntimeVisibleAnnotations, RuntimeVisibleParameterAnnotations
-keep interface org.withus.app.remote.ApiService { *; }
-dontwarn retrofit2.**
-dontwarn okhttp3.**
-dontwarn com.google.gson.**


