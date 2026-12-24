# Keep domain models, enums, protocol encoders, and Smart Cycle service intact under R8
-keep class com.greeac.remote.domain.model.** { *; }
-keep class com.greeac.remote.ir.** { *; }
-keep class com.greeac.remote.cycle.SmartCycleForegroundService { *; }
-keepclassmembers enum com.greeac.remote.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}
