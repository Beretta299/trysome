package com.karas.trysome.learning.themes_to_repeat.build_tools

/**
 * ============================================================
 *  UPM — Unity Package Manager
 * ============================================================
 *
 * What is UPM?
 *   Unity's official dependency management system for distributing
 *   and consuming reusable code packages (libraries, tools, assets).
 *   Similar to npm (Node) or Gradle (Android) but for Unity.
 *
 * Why relevant for Android developers?
 *   When building SDK/plugins for games, native Android libraries
 *   (AAR/JAR) are often distributed to Unity developers via UPM.
 *   The Android plugin is wrapped inside a UPM package.
 *
 * ========================================
 *  PACKAGE STRUCTURE
 * ========================================
 *
 *   my-package/
 *   ├── package.json          ← package manifest (name, version, dependencies)
 *   ├── README.md             ← documentation
 *   ├── CHANGELOG.md          ← version history
 *   ├── LICENSE.md             ← license
 *   ├── Runtime/               ← C# code used at runtime
 *   │   ├── MyPlugin.cs
 *   │   └── MyPlugin.asmdef   ← assembly definition
 *   ├── Editor/                ← C# code for Unity Editor only
 *   │   ├── MyPluginEditor.cs
 *   │   └── MyPluginEditor.asmdef
 *   ├── Tests/                 ← unit/integration tests
 *   │   ├── Runtime/
 *   │   └── Editor/
 *   ├── Plugins/               ← native plugins (Android/iOS)
 *   │   ├── Android/
 *   │   │   ├── my-library.aar    ← Android native library
 *   │   │   └── AndroidManifest.xml
 *   │   └── iOS/
 *   │       └── MyPlugin.framework
 *   └── Documentation~/        ← additional docs (excluded from import)
 *
 * ========================================
 *  package.json
 * ========================================
 *
 *   {
 *     "name": "com.company.my-plugin",          // reverse domain naming
 *     "version": "1.2.3",                        // semantic versioning
 *     "displayName": "My Plugin",
 *     "description": "A plugin that does X",
 *     "unity": "2020.3",                         // minimum Unity version
 *     "dependencies": {
 *       "com.unity.modules.androidjni": "1.0.0"  // dependency on other packages
 *     },
 *     "author": {
 *       "name": "Company Name",
 *       "email": "support@company.com"
 *     },
 *     "keywords": ["android", "plugin", "sdk"]
 *   }
 *
 * ========================================
 *  DISTRIBUTION METHODS
 * ========================================
 *
 *   1. Git URL — package hosted in a Git repo
 *      manifest.json: "com.company.plugin": "https://github.com/company/plugin.git#v1.2.3"
 *      Pros: easy to set up, version via tags
 *      Cons: no dependency resolution, must have Git installed
 *
 *   2. Local Path — during development
 *      manifest.json: "com.company.plugin": "file:../../my-package"
 *      Pros: instant changes during development
 *      Cons: not distributable
 *
 *   3. Scoped Registry — private package hosting (like private npm)
 *      manifest.json:
 *      "scopedRegistries": [{
 *        "name": "My Registry",
 *        "url": "https://registry.company.com",
 *        "scopes": ["com.company"]
 *      }]
 *      Pros: proper versioning, dependency resolution, authentication
 *      Cons: requires hosting infrastructure (Verdaccio, Artifactory, etc.)
 *
 *   4. Tarball (.tgz)
 *      Pack with: npm pack (in package directory)
 *      Install: UPM window → "Add package from tarball"
 *      Pros: easy to distribute via email/download
 *      Cons: manual updates, no auto-resolution
 *
 *   5. OpenUPM — community package registry
 *      Public packages only
 *      Install: openupm add com.company.plugin
 *
 * ========================================
 *  EMBEDDING ANDROID AAR IN UPM
 * ========================================
 *
 *   The key workflow for Android SDK developers:
 *   1. Build your Android library (AAR) with Gradle
 *   2. Place AAR in Plugins/Android/ inside the UPM package
 *   3. Add AndroidManifest.xml if needed (permissions, activities)
 *   4. Write C# wrapper in Runtime/ that calls Android code via AndroidJNI
 *   5. Publish the UPM package
 *
 *   Unity developers add the package → they get the AAR + C# wrapper automatically.
 *
 * Interview one-liner:
 *   "UPM is Unity's package manager for distributing reusable code. For Android SDK
 *    distribution to Unity, we wrap the AAR in a UPM package with a C# bridge layer
 *    and distribute via Git URL, scoped registry, or tarball."
 */

// ---- C# BRIDGE EXAMPLE (calling Android native code from Unity) ----

/*
// File: Runtime/MyPlugin.cs (C#)
// This is how Unity calls your Android Kotlin/Java code:

using UnityEngine;

public class MyPlugin
{
    private static AndroidJavaObject _nativePlugin;

    public static void Initialize(string apiKey)
    {
#if UNITY_ANDROID && !UNITY_EDITOR
        // Get the current Activity
        AndroidJavaClass unityPlayer = new AndroidJavaClass("com.unity3d.player.UnityPlayer");
        AndroidJavaObject currentActivity = unityPlayer.GetStatic<AndroidJavaObject>("currentActivity");

        // Create instance of your Kotlin/Java class
        _nativePlugin = new AndroidJavaObject("com.company.sdk.MyNativePlugin");
        _nativePlugin.Call("initialize", currentActivity, apiKey);
#endif
    }

    public static string GetDeviceId()
    {
#if UNITY_ANDROID && !UNITY_EDITOR
        return _nativePlugin.Call<string>("getDeviceId");
#else
        return "editor-device-id";
#endif
    }
}
*/


// ---- CORRESPONDING KOTLIN CODE (your Android library) ----

/*
// File: MyNativePlugin.kt (inside your AAR)
package com.company.sdk

import android.content.Context

class MyNativePlugin {
    private lateinit var context: Context

    fun initialize(activity: android.app.Activity, apiKey: String) {
        this.context = activity.applicationContext
        // Initialize your SDK
    }

    fun getDeviceId(): String {
        return Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.ANDROID_ID
        )
    }
}
*/


// ---- manifest.json (Unity project that consumes the package) ----

/*
// File: Packages/manifest.json
{
  "dependencies": {
    "com.company.my-plugin": "https://github.com/company/my-plugin.git#v1.2.3",
    "com.unity.modules.androidjni": "1.0.0"
  },
  "scopedRegistries": [
    {
      "name": "Company Registry",
      "url": "https://registry.company.com",
      "scopes": ["com.company"]
    }
  ]
}
*/
