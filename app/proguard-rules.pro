# PdfBox-Android: optional JPEG 2000 decoder is not bundled.
-dontwarn com.gemalto.jp2.JP2Decoder
-dontwarn com.gemalto.jp2.JP2Encoder
# PdfBox-Android loads fonts and resources by reflection.
-keep class com.tom_roush.pdfbox.** { *; }
-keep class com.tom_roush.fontbox.** { *; }
# ML Kit (firebase-components) creates its registrars by reflection with the empty constructor. The
# library rule keeps only the class name, and since AGP 9 that no longer keeps the constructor too:
# without this OCR fails in the release build only.
-keepclassmembers class * implements com.google.firebase.components.ComponentRegistrar { void <init>(); }
