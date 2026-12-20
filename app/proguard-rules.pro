# ToneCraft — keep Parcelize models if minify is enabled later
-keepclassmembers class * implements android.os.Parcelable {
    public static final ** CREATOR;
}
