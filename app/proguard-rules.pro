# The signature kit is plain framework Java reached only through the app's own
# intents; keep its two activities by name so manifest merging and the launcher
# can always find them.
-keep class com.nijatva.signature.SignatureAppearanceActivity { *; }
-keep class com.nijatva.signature.SignatureDeveloperActivity { *; }
-keep class com.nijatva.signature.SignatureScreenActivity { *; }
-keep class com.nijatva.signature.Signature { *; }

# Compose and Kotlin metadata are handled by the default AGP rules.
