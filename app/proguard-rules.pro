-keep class android.app.StatusBarManager { *; }

-keep class dev.cloudly.launcher.settings.LauncherSettings { *; }
-keep class dev.cloudly.launcher.settings.FavoriteFolder { *; }
-keep class dev.cloudly.launcher.data.AppEntry { *; }
-keep class dev.cloudly.launcher.data.AppShortcut { *; }
-keep class dev.cloudly.launcher.media.NowPlaying { *; }
-keep class dev.cloudly.launcher.notifications.NotificationPreview { *; }

-keepclassmembers enum dev.cloudly.launcher.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
    public java.lang.String name();
}

-keepattributes *Annotation*, InnerClasses, Signature
