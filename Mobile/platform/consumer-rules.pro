# R8 rules applied to the apps that depend on :platform.

# Google Play services binds this WearableListenerService by the class name in the manifest. AAPT already keeps
# manifest components; the rule states the contract explicitly so a manifest refactor cannot drop it silently.
# Its callbacks override WearableListenerService methods and are kept through the superclass.
-keep class vn.esmarch.platform.EsmarchListenerService { <init>(); }
