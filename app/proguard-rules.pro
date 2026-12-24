# Keep Kotlin metadata and enum names used for JSON persistence (ToolKind, PresetCategory)
-keepattributes *Annotation*
-keep enum com.alea.trng.data.ToolKind { *; }
-keep enum com.alea.trng.data.PresetCategory { *; }
-keep enum com.alea.trng.core.DieType { *; }
