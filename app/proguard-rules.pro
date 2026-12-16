# The source is public, so hiding names gains nothing and makes crash reports unreadable.
-dontobfuscate

# These load classes by name or call them from native code.
-keep class io.matthewnelson.kmp.** { *; }
-keep class net.i2p.** { *; }
-keep class IPtProxy.** { *; }
-keep class go.** { *; }

# Parts of the I2P router and of kmp-tor for desktop computers, which do not exist on Android.
-dontwarn java.lang.management.**
-dontwarn javax.naming.**
-dontwarn java.beans.**
