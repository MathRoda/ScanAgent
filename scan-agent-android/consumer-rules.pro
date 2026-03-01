# ScanAgent SDK — consumer ProGuard/R8 rules
# These rules are automatically included when consumers enable minification.

# Keep the public API contract
-keep class dev.mathroda.scanagent.ScanAgentContract { *; }

# Keep public model classes (Parcelable)
-keep class dev.mathroda.scanagent.models.BarcodeScannerInput { *; }
-keep class dev.mathroda.scanagent.models.BarcodeScannerResult { *; }
-keep class dev.mathroda.scanagent.models.BarcodeScannerResult$Success { *; }
-keep class dev.mathroda.scanagent.models.BarcodeScannerResult$Cancelled { *; }
-keep class dev.mathroda.scanagent.models.BarcodeScannerResult$Error { *; }
-keep class dev.mathroda.scanagent.models.BarcodeScannerResult$Error$ErrorType { *; }

# Keep enum values (prevent R8 from removing entries)
-keepclassmembers enum dev.mathroda.scanagent.models.BarcodeScanType {
    <fields>;
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

-keepclassmembers enum dev.mathroda.scanagent.models.BarcodeScannerResult$Error$ErrorType {
    <fields>;
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# Keep Parcelable CREATOR fields
-keepclassmembers class dev.mathroda.scanagent.models.** implements android.os.Parcelable {
    public static final ** CREATOR;
}
