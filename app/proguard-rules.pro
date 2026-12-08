# SQLCipher usa JNI y reflexión interna: no ofuscar ni recortar.
-keep class net.zetetic.database.** { *; }
-keep interface net.zetetic.database.** { *; }
-dontwarn net.zetetic.database.**

# Los receivers y entidades Room se referencian por nombre desde el manifest/SQL.
-keep class com.kevvyh.hibi.data.organization.OrganizationReminderReceiver
-keep class com.kevvyh.hibi.data.organization.OrganizationBootReceiver
-keep class com.kevvyh.hibi.data.checkin.CheckInReceiver
