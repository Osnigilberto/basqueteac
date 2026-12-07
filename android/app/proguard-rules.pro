# Regras do R8 para o release (minify ainda desligado).

# WorkManager (vem com Firebase/ML Kit) cria o banco Room por reflexão: sem isto o
# app fecha ao abrir na versão de release ("Failed to create an instance of WorkDatabase").
-keep class * extends androidx.room.RoomDatabase { <init>(); }
-keep class androidx.work.impl.WorkDatabase_Impl { *; }

# Detecção de pose (ML Kit usa o MediaPipe por baixo): a parte nativa registra métodos
# Java pelo nome. Se o R8 renomear essas classes, o app fecha ao abrir a câmera do treino
# ("Failed during native method registration").
-keep class com.google.mediapipe.** { *; }
-keep class com.google.mlkit.** { *; }
-keep class com.google.android.gms.internal.mlkit_** { *; }
-keep class com.google.android.odml.** { *; }
-keepclasseswithmembernames class * { native <methods>; }
