# Keep Shizuku Provider & API classes intact during R8 shrinking
-keep class rikka.shizuku.** { *; }
-keep interface rikka.shizuku.** { *; }

# Keep Hashimon UserService & generated AIDL binder stub
-keep class com.takoyune.hashimon.data.installer.InstallerService { *; }
-keep class com.takoyune.hashimon.data.installer.IInstallerService** { *; }

# Strip verbose/debug/info logs from release builds
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
    public static int i(...);
}
