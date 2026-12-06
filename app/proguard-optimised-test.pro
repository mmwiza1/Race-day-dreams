# Optimised-test variant only (0.22 Part 5D): test uses that R8 TraceReferences cannot see.
# Never applied to the release build.

# Tests compare app resource IDs (R.style.AppTheme, R.mipmap.ic_launcher, ...) through the R classes.
-keep class org.racedaydreams.R$* { <fields>; }

# Migration tests run ProfileDatabase's private schema steps by name.
-keepclassmembers class org.racedaydreams.data.ProfileDatabase {
    private static void createVersionOne(android.database.sqlite.SQLiteDatabase);
    private static void migrate*(android.database.sqlite.SQLiteDatabase);
}

# HealthConnectGatewayTest reads AggregateRequest's private fields to check the exact request.
-keepclassmembers class androidx.health.connect.client.request.AggregateRequest { <fields>; }

# HealthConnectGatewayTest fakes HealthConnectClient with a java.lang.reflect.Proxy that dispatches
# on method names.
-keep interface androidx.health.connect.client.HealthConnectClient { <methods>; }
