# RemoteViews calls these methods by name.
-keepclassmembers class * {
    @android.widget.RemoteViews$RemotableViewMethod <methods>;
}
