# VaultX release shrinking rules (R8). Keep rules are added only where required.

# argon2kt: JNI bridge to the Argon2 reference C implementation. The native side looks up these
# classes/fields by name, so they must survive minification and obfuscation.
-keep class com.lambdapioneer.argon2kt.** { *; }
-keepclasseswithmembernames class * { native <methods>; }

# Keep useful stack traces without leaking source layout (no secrets are ever logged).
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
