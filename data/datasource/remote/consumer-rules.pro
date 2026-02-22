# remote 모듈 내의 모든 클래스를 보호 (통신 모델 포함)
-keep class org.withus.app.data.remote.** { *; }
-keep interface org.withus.app.data.remote.** { *; }

# DTO 모델들이 다른 모듈(model 모듈 등)에 있다면 해당 경로도 추가
-keep class org.withus.app.model.** { *; }

# Retrofit 필수 어노테이션 유지
-keepattributes Signature, InnerClasses, EnclosingMethod, RuntimeVisibleAnnotations, RuntimeVisibleParameterAnnotations