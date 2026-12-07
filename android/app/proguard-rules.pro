# Regras do R8 para o release (minify ainda desligado).

# WorkManager (vem com Firebase/ML Kit) cria o banco Room por reflexão: sem isto o
# app fecha ao abrir na versão de release ("Failed to create an instance of WorkDatabase").
-keep class * extends androidx.room.RoomDatabase { <init>(); }
-keep class androidx.work.impl.WorkDatabase_Impl { *; }
