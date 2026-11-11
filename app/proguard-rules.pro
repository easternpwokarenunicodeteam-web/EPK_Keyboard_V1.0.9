# ProGuard / R8 rules for EPK Keyboard App

# Keep Input Method Service & Main Entry Points
-keep class com.EPKUT.epkkeyboard.EPKInputMethodService { *; }
-keep class com.EPKUT.epkkeyboard.MainActivity { *; }
-keep class com.EPKUT.epkkeyboard.VoicePermissionActivity { *; }
-keep class com.EPKUT.epkkeyboard.SettingsManager { *; }
-keep class com.EPKUT.epkkeyboard.ui.KeyboardLanguage { *; }
-keep class com.EPKUT.epkkeyboard.suggestions.EasternPwoKarenSuggestions { *; }
-keep class com.EPKUT.epkkeyboard.suggestions.EnglishSuggestions { *; }

# Keep Enum values and names for DataStore / reflection
-keepclassmembers enum * {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# Keep DataStore
-keepclassmembers class * extends androidx.datastore.preferences.core.Preferences { *; }

-dontwarn android.view.**
-dontwarn androidx.**
