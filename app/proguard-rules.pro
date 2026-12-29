# Raily Production R8 / ProGuard Rules

-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Room entities & generated DAOs
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class * { *; }
-dontwarn androidx.room.paging.**

# OkHttp & Okio
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn javax.annotation.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**

# Readability4J & Jsoup HTML parser
-keep class net.dankito.readability4j.** { *; }
-keep class org.jsoup.nodes.** { *; }
-dontwarn org.jsoup.**
-dontwarn org.slf4j.**

# Vico & Compose Markdown Renderer
-keep class com.patrykandpatrick.vico.** { *; }
-keep class com.mikepenz.markdown.** { *; }
