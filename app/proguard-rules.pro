# Keep @Keep-annotated Firestore DTOs and reflection models
-keep @androidx.annotation.Keep class * { *; }
-keepclassmembers class * {
    @com.google.firebase.firestore.DocumentId <fields>;
    @com.google.firebase.firestore.PropertyName <fields>;
    @com.google.firebase.firestore.PropertyName <methods>;
    @com.google.firebase.firestore.ServerTimestamp <fields>;
    @com.google.firebase.firestore.IgnoreExtraProperties <fields>;
}

# Preserve Firestore data model classes & no-arg constructors
-keep class com.example.data.firebase.** { *; }
-keep class com.example.domain.model.** { *; }

# Keep Firebase Messaging service entry point
-keep class com.example.notifications.VigiliaMessagingService { *; }

# Keep WorkManager workers instantiated via reflection
-keep class com.example.workers.** { *; }

# Preserve Credential Manager / Google ID classes
-keep class androidx.credentials.** { *; }
-keep class com.google.android.libraries.identity.googleid.** { *; }

# Keep line numbers for crash diagnostics
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod
