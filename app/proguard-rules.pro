# Lancé par Shizuku d'après son nom, dans un autre processus : rien ne l'appelle dans l'application.
-keep class io.github.joynix28.waveout.power.Helper { <init>(...); *; }
-keep class rikka.shizuku.** { *; }
-dontwarn rikka.shizuku.**
