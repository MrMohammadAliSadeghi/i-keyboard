import os
import shutil
import subprocess
import zipfile
from pathlib import Path

HOME = Path(os.environ["HOME"])
ANDROID_JAR = HOME / "android-sdk/platforms/android-35/android.jar"
BT = HOME / "android-sdk/build-tools/35/android-15"
AAPT2 = BT / "aapt2"
D8 = BT / "d8"
ZIPALIGN = BT / "zipalign"
APKSIGNER = BT / "apksigner"

WORK = Path("artifacts/file_generation/ttl=63d/intermediate/apk_build").resolve()
KEYSTORE = (HOME / "ios27-keyboard-release.keystore").resolve()
OUT_APK = Path("artifacts/file_generation/ttl=63d/output/ios27-keyboard.apk").resolve()
OUT_ZIP = Path("artifacts/file_generation/ttl=63d/output/i-keyboard-apk.zip").resolve()

FILES = {
    "AndroidManifest.xml": """<?xml version="1.0" encoding="utf-8"?>
<manifest xmlns:android="http://schemas.android.com/apk/res/android"
    package="com.ios27.liquidkeyboard"
    android:versionCode="38"
    android:versionName="38.0.0">

    <uses-sdk android:minSdkVersion="26" android:targetSdkVersion="35" />

    <uses-permission android:name="android.permission.RECORD_AUDIO" />
    <uses-permission android:name="android.permission.VIBRATE" />

    <queries>
        <intent>
            <action android:name="android.speech.RecognitionService" />
        </intent>
        <intent>
            <action android:name="android.speech.action.RECOGNIZE_SPEECH" />
        </intent>
    </queries>

    <application
        android:allowBackup="true"
        android:hardwareAccelerated="true"
        android:icon="@mipmap/ic_launcher_ios27"
        android:roundIcon="@mipmap/ic_launcher_ios27"
        android:label="@string/app_name"
        android:supportsRtl="true"
        android:theme="@style/AppTheme">

        <activity
            android:name=".MainActivity"
            android:exported="true"
            android:icon="@mipmap/ic_launcher_ios27"
            android:label="@string/app_name"
            android:windowSoftInputMode="adjustResize">
            <intent-filter>
                <action android:name="android.intent.action.MAIN" />
                <category android:name="android.intent.category.LAUNCHER" />
            </intent-filter>
        </activity>

        <activity
            android:name=".VoiceInputActivity"
            android:excludeFromRecents="true"
            android:exported="false"
            android:launchMode="singleTop"
            android:noHistory="false"
            android:theme="@android:style/Theme.Translucent.NoTitleBar" />

        <service
            android:name=".IOS27InputMethodService"
            android:exported="true"
            android:icon="@mipmap/ic_launcher_ios27"
            android:label="@string/ime_name"
            android:permission="android.permission.BIND_INPUT_METHOD">
            <intent-filter>
                <action android:name="android.view.InputMethod" />
            </intent-filter>
            <meta-data
                android:name="android.view.im"
                android:resource="@xml/method" />
        </service>
    </application>
</manifest>
""",

    "res/xml/method.xml": """<?xml version="1.0" encoding="utf-8"?>
<input-method xmlns:android="http://schemas.android.com/apk/res/android"
    android:settingsActivity="com.ios27.liquidkeyboard.MainActivity"
    android:supportsSwitchingToNextInputMethod="true">

    <subtype
        android:icon="@drawable/ic_app_icon"
        android:imeSubtypeLocale="fa_IR"
        android:imeSubtypeMode="keyboard"
        android:label="@string/subtype_fa" />

    <subtype
        android:icon="@drawable/ic_app_icon"
        android:imeSubtypeLocale="en_US"
        android:imeSubtypeMode="keyboard"
        android:label="@string/subtype_en" />
</input-method>
""",

    "res/values/strings.xml": """<?xml version="1.0" encoding="utf-8"?>
<resources>
    <string name="app_name">i keyboard</string>
    <string name="ime_name">i keyboard</string>
    <string name="subtype_fa">فارسی (i keyboard)</string>
    <string name="subtype_en">English (i keyboard)</string>
</resources>
""",

    "res/values/themes.xml": """<?xml version="1.0" encoding="utf-8"?>
<resources>
    <style name="AppTheme" parent="android:Theme.DeviceDefault.NoActionBar">
        <item name="android:statusBarColor">#000000</item>
        <item name="android:navigationBarColor">#000000</item>
    </style>
</resources>
""",

    # --- Adaptive Launcher Icon XML & Background Color ---
    "res/mipmap-anydpi-v26/ic_launcher_ios27.xml": """<?xml version="1.0" encoding="utf-8"?>
<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">
    <background android:drawable="@drawable/ic_launcher_ios27_bg" />
    <foreground android:drawable="@drawable/ic_launcher_ios27_fg" />
    <monochrome android:drawable="@drawable/ic_launcher_ios27_mono" />
</adaptive-icon>
""",

    "res/drawable/ic_launcher_ios27_bg.xml": """<?xml version="1.0" encoding="utf-8"?>
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    xmlns:aapt="http://schemas.android.com/aapt"
    android:width="108dp"
    android:height="108dp"
    android:viewportWidth="108"
    android:viewportHeight="108">
    <path android:pathData="M0,0h108v108h-108z">
        <aapt:attr name="android:fillColor">
            <gradient
                android:type="linear"
                android:startX="12"
                android:startY="6"
                android:endX="96"
                android:endY="102">
                <item android:color="#162952" android:offset="0.0" />
                <item android:color="#0A1329" android:offset="0.52" />
                <item android:color="#050914" android:offset="1.0" />
            </gradient>
        </aapt:attr>
    </path>
    <path android:pathData="M54,54m-42,0a42,42 0,1 1,84 0a42,42 0,1 1,-84 0">
        <aapt:attr name="android:fillColor">
            <gradient
                android:type="radial"
                android:centerX="54"
                android:centerY="48"
                android:gradientRadius="44">
                <item android:color="#5538BDF8" android:offset="0.0" />
                <item android:color="#221D4ED8" android:offset="0.55" />
                <item android:color="#00050914" android:offset="1.0" />
            </gradient>
        </aapt:attr>
    </path>
</vector>
""",

    "res/drawable/ic_launcher_ios27_fg.xml": """<?xml version="1.0" encoding="utf-8"?>
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    xmlns:aapt="http://schemas.android.com/aapt"
    android:width="108dp"
    android:height="108dp"
    android:viewportWidth="108"
    android:viewportHeight="108">
    <!-- Frosted Liquid Glass Keyboard Card -->
    <path
        android:pathData="M24,33 L84,33 A9,9 0 0,1 93,42 L93,69 A9,9 0 0,1 84,78 L24,78 A9,9 0 0,1 15,69 L15,42 A9,9 0 0,1 24,33 Z"
        android:strokeWidth="1.4"
        android:strokeColor="#88FFFFFF">
        <aapt:attr name="android:fillColor">
            <gradient
                android:type="linear"
                android:startX="15"
                android:startY="33"
                android:endX="93"
                android:endY="78">
                <item android:color="#46FFFFFF" android:offset="0.0" />
                <item android:color="#2460A5FA" android:offset="0.5" />
                <item android:color="#30FFFFFF" android:offset="1.0" />
            </gradient>
        </aapt:attr>
    </path>
    <!-- Row 1 Keys (6 rounded glass keys) -->
    <path android:fillColor="#E8FFFFFF" android:pathData="M22,40h8a2,2 0 0 1 2,2v5a2,2 0 0 1 -2,2h-8a2,2 0 0 1 -2,-2v-5a2,2 0 0 1 2,-2z" />
    <path android:fillColor="#E8FFFFFF" android:pathData="M34.5,40h8a2,2 0 0 1 2,2v5a2,2 0 0 1 -2,2h-8a2,2 0 0 1 -2,-2v-5a2,2 0 0 1 2,-2z" />
    <path android:fillColor="#E8FFFFFF" android:pathData="M47,40h8a2,2 0 0 1 2,2v5a2,2 0 0 1 -2,2h-8a2,2 0 0 1 -2,-2v-5a2,2 0 0 1 2,-2z" />
    <path android:fillColor="#E8FFFFFF" android:pathData="M59.5,40h8a2,2 0 0 1 2,2v5a2,2 0 0 1 -2,2h-8a2,2 0 0 1 -2,-2v-5a2,2 0 0 1 2,-2z" />
    <path android:fillColor="#E8FFFFFF" android:pathData="M72,40h8a2,2 0 0 1 2,2v5a2,2 0 0 1 -2,2h-8a2,2 0 0 1 -2,-2v-5a2,2 0 0 1 2,-2z" />
    <!-- Row 2 Keys (5 centered glass keys) -->
    <path android:fillColor="#D4FFFFFF" android:pathData="M26,52h8a2,2 0 0 1 2,2v5a2,2 0 0 1 -2,2h-8a2,2 0 0 1 -2,-2v-5a2,2 0 0 1 2,-2z" />
    <path android:fillColor="#D4FFFFFF" android:pathData="M39,52h8a2,2 0 0 1 2,2v5a2,2 0 0 1 -2,2h-8a2,2 0 0 1 -2,-2v-5a2,2 0 0 1 2,-2z" />
    <path android:fillColor="#D4FFFFFF" android:pathData="M52,52h8a2,2 0 0 1 2,2v5a2,2 0 0 1 -2,2h-8a2,2 0 0 1 -2,-2v-5a2,2 0 0 1 2,-2z" />
    <path android:fillColor="#D4FFFFFF" android:pathData="M65,52h8a2,2 0 0 1 2,2v5a2,2 0 0 1 -2,2h-8a2,2 0 0 1 -2,-2v-5a2,2 0 0 1 2,-2z" />
    <path android:fillColor="#9038BDF8" android:pathData="M78,52h7a2,2 0 0 1 2,2v5a2,2 0 0 1 -2,2h-7a2,2 0 0 1 -2,-2v-5a2,2 0 0 1 2,-2z" />
    <!-- Glowing Cyan-Blue Spacebar Pill -->
    <path android:pathData="M35,64h38a4,4 0 0 1 4,4v0.5a4,4 0 0 1 -4,4h-38a4,4 0 0 1 -4,-4v-0.5a4,4 0 0 1 4,-4z">
        <aapt:attr name="android:fillColor">
            <gradient
                android:type="linear"
                android:startX="31"
                android:startY="64"
                android:endX="77"
                android:endY="72">
                <item android:color="#38BDF8" android:offset="0.0" />
                <item android:color="#0A84FF" android:offset="1.0" />
            </gradient>
        </aapt:attr>
    </path>
    <!-- Side bottom keys -->
    <path android:fillColor="#B0FFFFFF" android:pathData="M21,64h7a3,3 0 0 1 3,3v2.5a3,3 0 0 1 -3,3h-7a3,3 0 0 1 -3,-3v-2.5a3,3 0 0 1 3,-3z" />
    <path android:fillColor="#B0FFFFFF" android:pathData="M80,64h7a3,3 0 0 1 3,3v2.5a3,3 0 0 1 -3,3h-7a3,3 0 0 1 -3,-3v-2.5a3,3 0 0 1 3,-3z" />
</vector>
""",

    "res/drawable/ic_launcher_ios27_mono.xml": """<?xml version="1.0" encoding="utf-8"?>
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="108dp"
    android:height="108dp"
    android:viewportWidth="108"
    android:viewportHeight="108">
    <path
        android:fillColor="#00000000"
        android:strokeColor="#FFFFFF"
        android:strokeWidth="3.2"
        android:pathData="M25,35 L83,35 A8,8 0 0,1 91,43 L91,68 A8,8 0 0,1 83,76 L25,76 A8,8 0 0,1 17,68 L17,43 A8,8 0 0,1 25,35 Z" />
    <path android:fillColor="#FFFFFF" android:pathData="M24,42h7v6h-7z M36,42h7v6h-7z M48,42h7v6h-7z M60,42h7v6h-7z M72,42h7v6h-7z" />
    <path android:fillColor="#FFFFFF" android:pathData="M28,53h7v6h-7z M40,53h7v6h-7z M52,53h7v6h-7z M64,53h7v6h-7z M76,53h7v6h-7z" />
    <path android:fillColor="#FFFFFF" android:pathData="M34,64h40a3,3 0 0 1 3,3v0.5a3,3 0 0 1 -3,3h-40a3,3 0 0 1 -3,-3v-0.5a3,3 0 0 1 3,-3z" />
</vector>
""",

    "res/values/colors.xml": """<?xml version="1.0" encoding="utf-8"?>
<resources>
    <color name="ic_launcher_background">#050912</color>
    <color name="ic_launcher_v28_bg">#0A1228</color>
</resources>
""",

    # --- SF-Symbols-Style SVG VectorDrawable Icons ---
    "res/drawable/ic_globe.xml": """<?xml version="1.0" encoding="utf-8"?>
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="25dp"
    android:height="25dp"
    android:viewportWidth="24"
    android:viewportHeight="24">
    <path
        android:fillColor="@android:color/transparent"
        android:strokeColor="#000000"
        android:strokeWidth="1.65"
        android:strokeLineCap="round"
        android:strokeLineJoin="round"
        android:pathData="M12,21 A9,9 0 1,1 12,3 A9,9 0 1,1 12,21 Z" />
    <path
        android:fillColor="@android:color/transparent"
        android:strokeColor="#000000"
        android:strokeWidth="1.5"
        android:pathData="M3.5,9.5 L20.5,9.5 M3.5,14.5 L20.5,14.5" />
    <path
        android:fillColor="@android:color/transparent"
        android:strokeColor="#000000"
        android:strokeWidth="1.5"
        android:pathData="M12,3 C9.2,6.5 9.2,17.5 12,21 M12,3 C14.8,6.5 14.8,17.5 12,21" />
</vector>
""",

    "res/drawable/ic_settings.xml": """<?xml version="1.0" encoding="utf-8"?>
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="20dp"
    android:height="20dp"
    android:viewportWidth="24"
    android:viewportHeight="24">
    <path
        android:fillColor="@android:color/transparent"
        android:strokeColor="#000000"
        android:strokeWidth="1.75"
        android:strokeLineCap="round"
        android:strokeLineJoin="round"
        android:pathData="M12,15 A3,3 0 1,0 12,9 A3,3 0 1,0 12,15 Z" />
    <path
        android:fillColor="@android:color/transparent"
        android:strokeColor="#000000"
        android:strokeWidth="1.7"
        android:strokeLineCap="round"
        android:strokeLineJoin="round"
        android:pathData="M19.4,15 A1.65,1.65 0 0,0 19.73,16.82 L19.79,16.88 A2,2 0 1,1 16.96,19.71 L16.9,19.65 A1.65,1.65 0 0,0 15.08,19.32 A1.65,1.65 0 0,0 14.08,20.83 L14.08,21 A2,2 0 1,1 10.08,21 L10.08,20.91 A1.65,1.65 0 0,0 9,19.4 A1.65,1.65 0 0,0 7.18,19.73 L7.12,19.79 A2,2 0 1,1 4.29,16.96 L4.35,16.9 A1.65,1.65 0 0,0 4.68,15.08 A1.65,1.65 0 0,0 3.17,14.08 L3,14.08 A2,2 0 1,1 3,10.08 L3.09,10.08 A1.65,1.65 0 0,0 4.6,9 A1.65,1.65 0 0,0 4.27,7.18 L4.21,7.12 A2,2 0 1,1 7.04,4.29 L7.1,4.35 A1.65,1.65 0 0,0 8.92,4.68 L9,4.68 A1.65,1.65 0 0,0 10,3.17 L10,3 A2,2 0 1,1 14,3 L14,3.09 A1.65,1.65 0 0,0 15,4.6 A1.65,1.65 0 0,0 16.82,4.27 L16.88,4.21 A2,2 0 1,1 19.71,7.04 L19.65,7.1 A1.65,1.65 0 0,0 19.32,8.92 L19.32,9 A1.65,1.65 0 0,0 20.83,10 L21,10 A2,2 0 1,1 21,14 L20.91,14 A1.65,1.65 0 0,0 19.4,15 Z" />
</vector>
""",

    "res/drawable/ic_qs_theme.xml": """<?xml version="1.0" encoding="utf-8"?>
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="22dp"
    android:height="22dp"
    android:viewportWidth="24"
    android:viewportHeight="24">
    <path
        android:fillColor="@android:color/transparent"
        android:strokeColor="#000000"
        android:strokeWidth="1.8"
        android:strokeLineCap="round"
        android:strokeLineJoin="round"
        android:pathData="M21,12.79 A9,9 0 1,1 11.21,3 A7,7 0 0,0 21,12.79 Z" />
</vector>
""",

    "res/drawable/ic_qs_palette.xml": """<?xml version="1.0" encoding="utf-8"?>
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="22dp"
    android:height="22dp"
    android:viewportWidth="24"
    android:viewportHeight="24">
    <path
        android:fillColor="@android:color/transparent"
        android:strokeColor="#000000"
        android:strokeWidth="1.8"
        android:strokeLineCap="round"
        android:strokeLineJoin="round"
        android:pathData="M12,3 A9,9 0 1,0 12,21 C13.66,21 15,19.66 15,18 C15,17.2 14.7,16.5 14.2,16 C13.7,15.5 13.4,14.8 13.4,14 C13.4,12.9 14.3,12 15.4,12 L17,12 C19.2,12 21,10.2 21,8 C21,5.2 17,3 12,3 Z" />
</vector>
""",

    "res/drawable/ic_qs_glass.xml": """<?xml version="1.0" encoding="utf-8"?>
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="22dp"
    android:height="22dp"
    android:viewportWidth="24"
    android:viewportHeight="24">
    <path
        android:fillColor="@android:color/transparent"
        android:strokeColor="#000000"
        android:strokeWidth="1.8"
        android:strokeLineCap="round"
        android:strokeLineJoin="round"
        android:pathData="M12,2 L14.5,9.5 L22,12 L14.5,14.5 L12,22 L9.5,14.5 L2,12 L9.5,9.5 Z" />
</vector>
""",

    "res/drawable/ic_qs_layout.xml": """<?xml version="1.0" encoding="utf-8"?>
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="22dp"
    android:height="22dp"
    android:viewportWidth="24"
    android:viewportHeight="24">
    <path
        android:fillColor="@android:color/transparent"
        android:strokeColor="#000000"
        android:strokeWidth="1.8"
        android:strokeLineCap="round"
        android:strokeLineJoin="round"
        android:pathData="M3,5 L21,5 C21.55,5 22,5.45 22,6 L22,18 C22,18.55 21.55,19 21,19 L3,19 C2.45,19 2,18.55 2,18 L2,6 C2,5.45 2.45,5 3,5 Z M6,9 L8,9 M11,9 L13,9 M16,9 L18,9 M7,15 L17,15" />
</vector>
""",

    "res/drawable/ic_qs_font.xml": """<?xml version="1.0" encoding="utf-8"?>
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="22dp"
    android:height="22dp"
    android:viewportWidth="24"
    android:viewportHeight="24">
    <path
        android:fillColor="@android:color/transparent"
        android:strokeColor="#000000"
        android:strokeWidth="1.9"
        android:strokeLineCap="round"
        android:strokeLineJoin="round"
        android:pathData="M4,19 L10,5 L16,19 M6.2,14.5 L13.8,14.5 M17,10 L21,10 M19,10 L19,19" />
</vector>
""",

    "res/drawable/ic_qs_numbers.xml": """<?xml version="1.0" encoding="utf-8"?>
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="22dp"
    android:height="22dp"
    android:viewportWidth="24"
    android:viewportHeight="24">
    <path
        android:fillColor="@android:color/transparent"
        android:strokeColor="#000000"
        android:strokeWidth="1.8"
        android:strokeLineCap="round"
        android:strokeLineJoin="round"
        android:pathData="M4,9 L20,9 M4,15 L20,15 M10,3 L8,21 M16,3 L14,21" />
</vector>
""",

    "res/drawable/ic_qs_spell.xml": """<?xml version="1.0" encoding="utf-8"?>
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="22dp"
    android:height="22dp"
    android:viewportWidth="24"
    android:viewportHeight="24">
    <path
        android:fillColor="@android:color/transparent"
        android:strokeColor="#000000"
        android:strokeWidth="1.9"
        android:strokeLineCap="round"
        android:strokeLineJoin="round"
        android:pathData="M20,6 L9,17 L4,12" />
</vector>
""",

    "res/drawable/ic_qs_suggest.xml": """<?xml version="1.0" encoding="utf-8"?>
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="22dp"
    android:height="22dp"
    android:viewportWidth="24"
    android:viewportHeight="24">
    <path
        android:fillColor="@android:color/transparent"
        android:strokeColor="#000000"
        android:strokeWidth="1.8"
        android:strokeLineCap="round"
        android:strokeLineJoin="round"
        android:pathData="M21,11.5 A8.38,8.38 0 0,1 12.5,20 A8.5,8.5 0 0,1 8.7,19.1 L3,21 L4.9,15.3 A8.5,8.5 0 1,1 21,11.5 Z" />
</vector>
""",

    "res/drawable/ic_qs_swipe.xml": """<?xml version="1.0" encoding="utf-8"?>
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="22dp"
    android:height="22dp"
    android:viewportWidth="24"
    android:viewportHeight="24">
    <path
        android:fillColor="@android:color/transparent"
        android:strokeColor="#000000"
        android:strokeWidth="1.9"
        android:strokeLineCap="round"
        android:strokeLineJoin="round"
        android:pathData="M3,17 C7,7 11,17 15,9 C17,5 19.5,6 21,11" />
</vector>
""",

    "res/drawable/ic_qs_sound.xml": """<?xml version="1.0" encoding="utf-8"?>
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="22dp"
    android:height="22dp"
    android:viewportWidth="24"
    android:viewportHeight="24">
    <path
        android:fillColor="@android:color/transparent"
        android:strokeColor="#000000"
        android:strokeWidth="1.8"
        android:strokeLineCap="round"
        android:strokeLineJoin="round"
        android:pathData="M11,5 L6,9 L2,9 L2,15 L6,15 L11,19 Z M15.5,8.5 A5,5 0 0,1 15.5,15.5 M18.5,5.5 A9,9 0 0,1 18.5,18.5" />
</vector>
""",

    "res/drawable/ic_qs_haptic.xml": """<?xml version="1.0" encoding="utf-8"?>
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="22dp"
    android:height="22dp"
    android:viewportWidth="24"
    android:viewportHeight="24">
    <path
        android:fillColor="@android:color/transparent"
        android:strokeColor="#000000"
        android:strokeWidth="1.8"
        android:strokeLineCap="round"
        android:strokeLineJoin="round"
        android:pathData="M8,4 L16,4 C17.1,4 18,4.9 18,6 L18,18 C18,19.1 17.1,20 16,20 L8,20 C6.9,20 6,19.1 6,18 L6,6 C6,4.9 6.9,4 8,4 Z M2,9 L2,15 M22,9 L22,15" />
</vector>
""",

    "res/drawable/ic_mic.xml": """<?xml version="1.0" encoding="utf-8"?>
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="22dp"
    android:height="22dp"
    android:viewportWidth="24"
    android:viewportHeight="24">
    <path
        android:fillColor="@android:color/transparent"
        android:strokeColor="#000000"
        android:strokeWidth="1.8"
        android:strokeLineCap="round"
        android:strokeLineJoin="round"
        android:pathData="M12,3 C10.07,3 8.5,4.57 8.5,6.5 L8.5,11.5 C8.5,13.43 10.07,15 12,15 C13.93,15 15.5,13.43 15.5,11.5 L15.5,6.5 C15.5,4.57 13.93,3 12,3 Z" />
    <path
        android:fillColor="@android:color/transparent"
        android:strokeColor="#000000"
        android:strokeWidth="1.8"
        android:strokeLineCap="round"
        android:strokeLineJoin="round"
        android:pathData="M5.5,11.5 C5.5,15.09 8.41,18 12,18 C15.59,18 18.5,15.09 18.5,11.5 M12,18 L12,21 M9,21 L15,21" />
</vector>
""",

    "res/drawable/ic_zwnj.xml": """<?xml version="1.0" encoding="utf-8"?>
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="21dp"
    android:height="21dp"
    android:viewportWidth="24"
    android:viewportHeight="24">
    <path
        android:fillColor="@android:color/transparent"
        android:strokeColor="#000000"
        android:strokeWidth="1.8"
        android:strokeLineCap="round"
        android:strokeLineJoin="round"
        android:pathData="M4.5,14.5 L4.5,17.5 C4.5,18.3 5.2,19 6,19 L18,19 C18.8,19 19.5,18.3 19.5,17.5 L19.5,14.5" />
    <path
        android:fillColor="@android:color/transparent"
        android:strokeColor="#000000"
        android:strokeWidth="1.8"
        android:strokeLineCap="round"
        android:pathData="M12,5 L12,15" />
    <path
        android:fillColor="@android:color/transparent"
        android:strokeColor="#000000"
        android:strokeWidth="1.7"
        android:strokeLineCap="round"
        android:strokeLineJoin="round"
        android:pathData="M8.5,8.2 L6,10 L8.5,11.8 M15.5,8.2 L18,10 L15.5,11.8" />
</vector>
""",

    "res/drawable/ic_emoji.xml": """<?xml version="1.0" encoding="utf-8"?>
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="23dp"
    android:height="23dp"
    android:viewportWidth="24"
    android:viewportHeight="24">
    <path
        android:fillColor="@android:color/transparent"
        android:strokeColor="#000000"
        android:strokeWidth="1.75"
        android:pathData="M12,21 A9,9 0 1,1 12,3 A9,9 0 1,1 12,21 Z" />
    <path
        android:fillColor="#000000"
        android:pathData="M8.8,10.2 A1.25,1.25 0 1,1 8.8,7.7 A1.25,1.25 0 1,1 8.8,10.2 Z M15.2,10.2 A1.25,1.25 0 1,1 15.2,7.7 A1.25,1.25 0 1,1 15.2,10.2 Z" />
    <path
        android:fillColor="@android:color/transparent"
        android:strokeColor="#000000"
        android:strokeWidth="1.75"
        android:strokeLineCap="round"
        android:pathData="M8.2,14.2 C9.2,16.4 14.8,16.4 15.8,14.2" />
</vector>
""",

    "res/drawable/ic_chevron_left.xml": """<?xml version="1.0" encoding="utf-8"?>
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="20dp"
    android:height="20dp"
    android:viewportWidth="24"
    android:viewportHeight="24">
    <path
        android:fillColor="@android:color/transparent"
        android:strokeColor="#000000"
        android:strokeWidth="2.1"
        android:strokeLineCap="round"
        android:strokeLineJoin="round"
        android:pathData="M15,6 L9,12 L15,18" />
</vector>
""",

    "res/drawable/ic_search.xml": """<?xml version="1.0" encoding="utf-8"?>
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="15dp"
    android:height="15dp"
    android:viewportWidth="24"
    android:viewportHeight="24">
    <path
        android:fillColor="@android:color/transparent"
        android:strokeColor="#000000"
        android:strokeWidth="2.0"
        android:strokeLineCap="round"
        android:pathData="M10.5,18 A7.5,7.5 0 1,1 10.5,3 A7.5,7.5 0 1,1 10.5,18 Z M16,16 L21,21" />
</vector>
""",

    "res/drawable/bg_emoji_card_dark.xml": """<?xml version="1.0" encoding="utf-8"?>
<shape xmlns:android="http://schemas.android.com/apk/res/android" android:shape="rectangle">
    <solid android:color="#E2141416" />
    <stroke android:width="0.9dp" android:color="#2EFFFFFF" />
    <corners android:radius="22dp" />
</shape>
""",

    "res/drawable/bg_emoji_card_light.xml": """<?xml version="1.0" encoding="utf-8"?>
<shape xmlns:android="http://schemas.android.com/apk/res/android" android:shape="rectangle">
    <solid android:color="#C8F7F8FC" />
    <stroke android:width="0.9dp" android:color="#E6FFFFFF" />
    <corners android:radius="22dp" />
</shape>
""",

    "res/drawable/bg_emoji_search_dark.xml": """<?xml version="1.0" encoding="utf-8"?>
<selector xmlns:android="http://schemas.android.com/apk/res/android">
    <item android:state_pressed="true">
        <shape android:shape="rectangle">
            <solid android:color="#48383840" />
            <stroke android:width="0.9dp" android:color="#55FFFFFF" />
            <corners android:radius="18dp" />
        </shape>
    </item>
    <item>
        <shape android:shape="rectangle">
            <solid android:color="#B81E1E22" />
            <stroke android:width="0.9dp" android:color="#3CFFFFFF" />
            <corners android:radius="18dp" />
        </shape>
    </item>
</selector>
""",

    "res/drawable/bg_emoji_search_light.xml": """<?xml version="1.0" encoding="utf-8"?>
<selector xmlns:android="http://schemas.android.com/apk/res/android">
    <item android:state_pressed="true">
        <shape android:shape="rectangle">
            <solid android:color="#FFFFFFFF" />
            <corners android:radius="18dp" />
        </shape>
    </item>
    <item>
        <shape android:shape="rectangle">
            <solid android:color="#C8FFFFFF" />
            <stroke android:width="0.9dp" android:color="#24000000" />
            <corners android:radius="18dp" />
        </shape>
    </item>
</selector>
""",

    "res/drawable/bg_emoji_dock_dark.xml": """<?xml version="1.0" encoding="utf-8"?>
<shape xmlns:android="http://schemas.android.com/apk/res/android" android:shape="rectangle">
    <gradient
        android:angle="270"
        android:startColor="#9C323238"
        android:centerColor="#82222226"
        android:endColor="#9218181C" />
    <stroke android:width="1.0dp" android:color="#52FFFFFF" />
    <corners android:radius="28dp" />
</shape>
""",

    "res/drawable/bg_emoji_dock_light.xml": """<?xml version="1.0" encoding="utf-8"?>
<shape xmlns:android="http://schemas.android.com/apk/res/android" android:shape="rectangle">
    <gradient
        android:angle="270"
        android:startColor="#CCFFFFFF"
        android:endColor="#B2EAEFF8" />
    <stroke android:width="1.0dp" android:color="#FFFFFFFF" />
    <corners android:radius="28dp" />
</shape>
""",

    "res/drawable/bg_emoji_circle_dark.xml": """<?xml version="1.0" encoding="utf-8"?>
<selector xmlns:android="http://schemas.android.com/apk/res/android">
    <item android:state_pressed="true">
        <shape android:shape="oval">
            <solid android:color="#B844444C" />
            <stroke android:width="1.0dp" android:color="#6EFFFFFF" />
        </shape>
    </item>
    <item>
        <shape android:shape="oval">
            <gradient
                android:angle="270"
                android:startColor="#9C34343A"
                android:endColor="#861B1B20" />
            <stroke android:width="1.0dp" android:color="#52FFFFFF" />
        </shape>
    </item>
</selector>
""",

    "res/drawable/bg_emoji_circle_light.xml": """<?xml version="1.0" encoding="utf-8"?>
<selector xmlns:android="http://schemas.android.com/apk/res/android">
    <item android:state_pressed="true">
        <shape android:shape="oval">
            <solid android:color="#FFFFFFFF" />
            <stroke android:width="1.0dp" android:color="#30000000" />
        </shape>
    </item>
    <item>
        <shape android:shape="oval">
            <gradient
                android:angle="270"
                android:startColor="#CCFFFFFF"
                android:endColor="#B2EAEFF8" />
            <stroke android:width="1.0dp" android:color="#FFFFFFFF" />
        </shape>
    </item>
</selector>
""",

    "res/drawable/bg_emoji_tab_active_dark.xml": """<?xml version="1.0" encoding="utf-8"?>
<shape xmlns:android="http://schemas.android.com/apk/res/android" android:shape="oval">
    <gradient
        android:angle="270"
        android:startColor="#56FFFFFF"
        android:endColor="#30FFFFFF" />
    <stroke android:width="0.9dp" android:color="#66FFFFFF" />
</shape>
""",

    "res/drawable/bg_emoji_tab_active_light.xml": """<?xml version="1.0" encoding="utf-8"?>
<shape xmlns:android="http://schemas.android.com/apk/res/android" android:shape="oval">
    <solid android:color="#E8FFFFFF" />
    <stroke android:width="0.9dp" android:color="#22000000" />
</shape>
""",

    "res/drawable/ic_chevron_down.xml": """<?xml version="1.0" encoding="utf-8"?>
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="18dp"
    android:height="18dp"
    android:viewportWidth="24"
    android:viewportHeight="24">
    <path
        android:fillColor="@android:color/transparent"
        android:strokeColor="#000000"
        android:strokeWidth="2.0"
        android:strokeLineCap="round"
        android:strokeLineJoin="round"
        android:pathData="M6,9 L12,15 L18,9" />
</vector>
""",

    "res/drawable/ic_chevron_up.xml": """<?xml version="1.0" encoding="utf-8"?>
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="18dp"
    android:height="18dp"
    android:viewportWidth="24"
    android:viewportHeight="24">
    <path
        android:fillColor="@android:color/transparent"
        android:strokeColor="#000000"
        android:strokeWidth="2.0"
        android:strokeLineCap="round"
        android:strokeLineJoin="round"
        android:pathData="M6,15 L12,9 L18,15" />
</vector>
""",

    "res/drawable/ic_keyboard.xml": """<?xml version="1.0" encoding="utf-8"?>
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="19dp"
    android:height="19dp"
    android:viewportWidth="24"
    android:viewportHeight="24">
    <path
        android:fillColor="@android:color/transparent"
        android:strokeColor="#000000"
        android:strokeWidth="1.7"
        android:strokeLineJoin="round"
        android:pathData="M4,6 L20,6 C21.1,6 22,6.9 22,8 L22,16 C22,17.1 21.1,18 20,18 L4,18 C2.9,18 2,17.1 2,16 L2,8 C2,6.9 2.9,6 4,6 Z" />
    <path
        android:fillColor="#000000"
        android:pathData="M6,9.5 h2 v2 h-2 z M10,9.5 h2 v2 h-2 z M14,9.5 h2 v2 h-2 z M18,9.5 h1.5 v2 h-1.5 z M7.5,13.5 h9 v1.8 h-9 z" />
</vector>
""",

    "res/drawable/ic_numpad.xml": """<?xml version="1.0" encoding="utf-8"?>
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="17dp"
    android:height="17dp"
    android:viewportWidth="24"
    android:viewportHeight="24">
    <path
        android:fillColor="#000000"
        android:pathData="M5,4 h3.5 v3.5 h-3.5 z M10.25,4 h3.5 v3.5 h-3.5 z M15.5,4 h3.5 v3.5 h-3.5 z M5,9.5 h3.5 v3.5 h-3.5 z M10.25,9.5 h3.5 v3.5 h-3.5 z M15.5,9.5 h3.5 v3.5 h-3.5 z M5,15 h3.5 v3.5 h-3.5 z M10.25,15 h3.5 v3.5 h-3.5 z M15.5,15 h3.5 v3.5 h-3.5 z" />
</vector>
""",

    "res/drawable/ic_backspace.xml": """<?xml version="1.0" encoding="utf-8"?>
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="23dp"
    android:height="23dp"
    android:viewportWidth="24"
    android:viewportHeight="24">
    <path
        android:fillColor="@android:color/transparent"
        android:strokeColor="#000000"
        android:strokeWidth="1.75"
        android:strokeLineCap="round"
        android:strokeLineJoin="round"
        android:pathData="M9.2,5.5 L19.5,5.5 C20.6,5.5 21.5,6.4 21.5,7.5 L21.5,16.5 C21.5,17.6 20.6,18.5 19.5,18.5 L9.2,18.5 C8.5,18.5 7.9,18.2 7.5,17.6 L3.2,12 L7.5,6.4 C7.9,5.8 8.5,5.5 9.2,5.5 Z" />
    <path
        android:fillColor="@android:color/transparent"
        android:strokeColor="#000000"
        android:strokeWidth="1.75"
        android:strokeLineCap="round"
        android:pathData="M11.8,9.5 L16.8,14.5 M16.8,9.5 L11.8,14.5" />
</vector>
""",

    "res/drawable/ic_shift.xml": """<?xml version="1.0" encoding="utf-8"?>
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="22dp"
    android:height="22dp"
    android:viewportWidth="24"
    android:viewportHeight="24">
    <path
        android:fillColor="@android:color/transparent"
        android:strokeColor="#000000"
        android:strokeWidth="1.8"
        android:strokeLineCap="round"
        android:strokeLineJoin="round"
        android:pathData="M12,4 L4.5,12.5 L8.8,12.5 L8.8,19.2 L15.2,19.2 L15.2,12.5 L19.5,12.5 Z" />
</vector>
""",

    "res/drawable/ic_shift_fill.xml": """<?xml version="1.0" encoding="utf-8"?>
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="22dp"
    android:height="22dp"
    android:viewportWidth="24"
    android:viewportHeight="24">
    <path
        android:fillColor="#000000"
        android:pathData="M12,3.5 L4,12.8 L8.5,12.8 L8.5,19.5 L15.5,19.5 L15.5,12.8 L20,12.8 Z" />
</vector>
""",

    "res/drawable/ic_capslock.xml": """<?xml version="1.0" encoding="utf-8"?>
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="22dp"
    android:height="22dp"
    android:viewportWidth="24"
    android:viewportHeight="24">
    <path
        android:fillColor="#000000"
        android:pathData="M12,3 L4,12 L8.5,12 L8.5,17 L15.5,17 L15.5,12 L20,12 Z M8.5,19.2 L15.5,19.2 L15.5,21.2 L8.5,21.2 Z" />
</vector>
""",

    "res/drawable/ic_return.xml": """<?xml version="1.0" encoding="utf-8"?>
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="28dp"
    android:height="22dp"
    android:viewportWidth="32"
    android:viewportHeight="24">
    <path
        android:fillColor="@android:color/transparent"
        android:strokeColor="#000000"
        android:strokeWidth="2.2"
        android:strokeLineCap="round"
        android:strokeLineJoin="round"
        android:pathData="M26.5,5.5 L26.5,12 C26.5,14.1 24.9,15.3 22.8,15.3 L5.2,15.3 M10.2,10.3 L5.0,15.3 L10.2,20.3" />
</vector>
""",

    "res/drawable/ic_clipboard.xml": """<?xml version="1.0" encoding="utf-8"?>
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="14dp"
    android:height="14dp"
    android:viewportWidth="24"
    android:viewportHeight="24">
    <path
        android:fillColor="@android:color/transparent"
        android:strokeColor="#FFFFFF"
        android:strokeWidth="2.0"
        android:strokeLineCap="round"
        android:strokeLineJoin="round"
        android:pathData="M9,4 L15,4 C15.6,4 16,4.4 16,5 L16,7 L8,7 L8,5 C8,4.4 8.4,4 9,4 Z M16,6 L18,6 C19.1,6 20,6.9 20,8 L20,19 C20,20.1 19.1,21 18,21 L6,21 C4.9,21 4,20.1 4,19 L4,8 C4,6.9 4.9,6 6,6 L8,6" />
</vector>
""",

    "res/drawable/ic_check_circle.xml": """<?xml version="1.0" encoding="utf-8"?>
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="18dp"
    android:height="18dp"
    android:viewportWidth="24"
    android:viewportHeight="24">
    <path
        android:fillColor="#30D158"
        android:pathData="M12,2 A10,10 0 1,1 12,22 A10,10 0 1,1 12,2 Z" />
    <path
        android:fillColor="@android:color/transparent"
        android:strokeColor="#FFFFFF"
        android:strokeWidth="2.2"
        android:strokeLineCap="round"
        android:strokeLineJoin="round"
        android:pathData="M7.5,12.2 L10.6,15.3 L16.8,9.1" />
</vector>
""",

    # --- Reference-Matched Soft Frosted Glass Drawables (2212.jpg aesthetic) ---
    "res/drawable/bg_liquid_tray_dark.xml": """<?xml version="1.0" encoding="utf-8"?>
<layer-list xmlns:android="http://schemas.android.com/apk/res/android">
    <item>
        <shape android:shape="rectangle">
            <gradient
                android:angle="270"
                android:startColor="#CC14151C"
                android:centerColor="#D90F1016"
                android:endColor="#EB090A0E" />
            <corners
                android:topLeftRadius="28dp"
                android:topRightRadius="28dp"
                android:bottomLeftRadius="0dp"
                android:bottomRightRadius="0dp" />
            <stroke android:width="0.8dp" android:color="#24FFFFFF" />
        </shape>
    </item>
    <item android:top="1dp" android:left="22dp" android:right="22dp" android:height="1.2dp">
        <shape android:shape="rectangle">
            <gradient
                android:angle="0"
                android:startColor="#00FFFFFF"
                android:centerColor="#45FFFFFF"
                android:endColor="#00FFFFFF" />
            <corners android:radius="2dp" />
        </shape>
    </item>
</layer-list>
""",

    "res/drawable/bg_liquid_tray_light.xml": """<?xml version="1.0" encoding="utf-8"?>
<layer-list xmlns:android="http://schemas.android.com/apk/res/android">
    <item>
        <shape android:shape="rectangle">
            <gradient
                android:angle="270"
                android:startColor="#C4EDF1F8"
                android:endColor="#D9DDE4F0" />
            <corners
                android:topLeftRadius="28dp"
                android:topRightRadius="28dp"
                android:bottomLeftRadius="0dp"
                android:bottomRightRadius="0dp" />
            <stroke android:width="1dp" android:color="#CCFFFFFF" />
        </shape>
    </item>
</layer-list>
""",

    # Tall Soft Frosted Pill Keys (exact 2212.jpg look: 16dp pill corners, clean matte glass fill, no heavy drop shadow)
    "res/drawable/bg_pill_key_dark.xml": """<?xml version="1.0" encoding="utf-8"?>
<selector xmlns:android="http://schemas.android.com/apk/res/android">
    <item android:state_pressed="true">
        <shape android:shape="rectangle">
            <solid android:color="#7AFFFFFF" />
            <stroke android:width="0.7dp" android:color="#4DFFFFFF" />
            <corners android:radius="15dp" />
        </shape>
    </item>
    <item>
        <shape android:shape="rectangle">
            <solid android:color="#3DFFFFFF" />
            <stroke android:width="0.6dp" android:color="#1AFFFFFF" />
            <corners android:radius="15dp" />
        </shape>
    </item>
</selector>
""",

    "res/drawable/bg_pill_key_light.xml": """<?xml version="1.0" encoding="utf-8"?>
<selector xmlns:android="http://schemas.android.com/apk/res/android">
    <item android:state_pressed="true">
        <shape android:shape="rectangle">
            <solid android:color="#FFFFFFFF" />
            <corners android:radius="15dp" />
        </shape>
    </item>
    <item>
        <shape android:shape="rectangle">
            <solid android:color="#B8FFFFFF" />
            <stroke android:width="0.6dp" android:color="#D9FFFFFF" />
            <corners android:radius="15dp" />
        </shape>
    </item>
</selector>
""",

    # Spacebar Pill (slightly brighter frosted pill like 2212.jpg)
    "res/drawable/bg_space_pill_dark.xml": """<?xml version="1.0" encoding="utf-8"?>
<selector xmlns:android="http://schemas.android.com/apk/res/android">
    <item android:state_pressed="true">
        <shape android:shape="rectangle">
            <solid android:color="#70FFFFFF" />
            <corners android:radius="16dp" />
        </shape>
    </item>
    <item>
        <shape android:shape="rectangle">
            <solid android:color="#47FFFFFF" />
            <stroke android:width="0.6dp" android:color="#20FFFFFF" />
            <corners android:radius="16dp" />
        </shape>
    </item>
</selector>
""",

    "res/drawable/bg_space_pill_light.xml": """<?xml version="1.0" encoding="utf-8"?>
<selector xmlns:android="http://schemas.android.com/apk/res/android">
    <item android:state_pressed="true">
        <shape android:shape="rectangle">
            <solid android:color="#FFFFFFFF" />
            <corners android:radius="16dp" />
        </shape>
    </item>
    <item>
        <shape android:shape="rectangle">
            <solid android:color="#CCFFFFFF" />
            <stroke android:width="0.7dp" android:color="#E6FFFFFF" />
            <corners android:radius="16dp" />
        </shape>
    </item>
</selector>
""",

    # Borderless Floating Action Key (transparent at rest, soft glass halo on press — matches Shift/Backspace/A-a/Return in 2212.jpg!)
    "res/drawable/bg_floating_key_dark.xml": """<?xml version="1.0" encoding="utf-8"?>
<selector xmlns:android="http://schemas.android.com/apk/res/android">
    <item android:state_pressed="true">
        <shape android:shape="rectangle">
            <solid android:color="#33FFFFFF" />
            <corners android:radius="14dp" />
        </shape>
    </item>
    <item>
        <shape android:shape="rectangle">
            <solid android:color="#00000000" />
        </shape>
    </item>
</selector>
""",

    "res/drawable/bg_floating_key_light.xml": """<?xml version="1.0" encoding="utf-8"?>
<selector xmlns:android="http://schemas.android.com/apk/res/android">
    <item android:state_pressed="true">
        <shape android:shape="rectangle">
            <solid android:color="#26000000" />
            <corners android:radius="14dp" />
        </shape>
    </item>
    <item>
        <shape android:shape="rectangle">
            <solid android:color="#00000000" />
        </shape>
    </item>
</selector>
""",

    # Floating Suggestion Pill (matches "The", "To", "the" pills in 2212.jpg!)
    "res/drawable/bg_suggestion_pill_dark.xml": """<?xml version="1.0" encoding="utf-8"?>
<selector xmlns:android="http://schemas.android.com/apk/res/android">
    <item android:state_pressed="true">
        <shape android:shape="rectangle">
            <solid android:color="#55FFFFFF" />
            <corners android:radius="16dp" />
        </shape>
    </item>
    <item>
        <shape android:shape="rectangle">
            <solid android:color="#2BFFFFFF" />
            <stroke android:width="0.6dp" android:color="#1EFFFFFF" />
            <corners android:radius="16dp" />
        </shape>
    </item>
</selector>
""",

    "res/drawable/bg_suggestion_pill_light.xml": """<?xml version="1.0" encoding="utf-8"?>
<selector xmlns:android="http://schemas.android.com/apk/res/android">
    <item android:state_pressed="true">
        <shape android:shape="rectangle">
            <solid android:color="#E6FFFFFF" />
            <corners android:radius="16dp" />
        </shape>
    </item>
    <item>
        <shape android:shape="rectangle">
            <solid android:color="#A6FFFFFF" />
            <stroke android:width="0.6dp" android:color="#CCFFFFFF" />
            <corners android:radius="16dp" />
        </shape>
    </item>
</selector>
""",

    "res/drawable/bg_key_accent.xml": """<?xml version="1.0" encoding="utf-8"?>
<selector xmlns:android="http://schemas.android.com/apk/res/android">
    <item android:state_pressed="true">
        <shape android:shape="rectangle">
            <solid android:color="#FF0062CC" />
            <corners android:radius="15dp" />
        </shape>
    </item>
    <item>
        <shape android:shape="rectangle">
            <solid android:color="#E60A84FF" />
            <stroke android:width="0.8dp" android:color="#66FFFFFF" />
            <corners android:radius="15dp" />
        </shape>
    </item>
</selector>
""",

    "res/drawable/bg_popup_glass_light.xml": """<?xml version="1.0" encoding="utf-8"?>
<shape xmlns:android="http://schemas.android.com/apk/res/android" android:shape="rectangle">
    <solid android:color="#F2FFFFFF" />
    <stroke android:width="0.8dp" android:color="#FFFFFFFF" />
    <corners android:radius="16dp" />
</shape>
""",

    "res/drawable/bg_popup_glass_dark.xml": """<?xml version="1.0" encoding="utf-8"?>
<shape xmlns:android="http://schemas.android.com/apk/res/android" android:shape="rectangle">
    <solid android:color="#EB2C2F3A" />
    <stroke android:width="0.8dp" android:color="#3DFFFFFF" />
    <corners android:radius="16dp" />
</shape>
""",

    "res/drawable/bg_ios_card_light.xml": """<?xml version="1.0" encoding="utf-8"?>
<shape xmlns:android="http://schemas.android.com/apk/res/android" android:shape="rectangle">
    <solid android:color="#FFFFFF" />
    <corners android:radius="16dp" />
</shape>
""",

    "res/drawable/bg_ios_card_dark.xml": """<?xml version="1.0" encoding="utf-8"?>
<shape xmlns:android="http://schemas.android.com/apk/res/android" android:shape="rectangle">
    <solid android:color="#161820" />
    <stroke android:width="0.7dp" android:color="#1FFFFFFF" />
    <corners android:radius="16dp" />
</shape>
""",

    "res/drawable/bg_pill_button_secondary_light.xml": """<?xml version="1.0" encoding="utf-8"?>
<shape xmlns:android="http://schemas.android.com/apk/res/android" android:shape="rectangle">
    <solid android:color="#F2F2F7" />
    <corners android:radius="13dp" />
</shape>
""",

    "res/drawable/bg_pill_button_secondary_dark.xml": """<?xml version="1.0" encoding="utf-8"?>
<shape xmlns:android="http://schemas.android.com/apk/res/android" android:shape="rectangle">
    <solid android:color="#232632" />
    <stroke android:width="0.7dp" android:color="#26FFFFFF" />
    <corners android:radius="13dp" />
</shape>
""",

    "res/drawable/bg_pill_chip.xml": """<?xml version="1.0" encoding="utf-8"?>
<shape xmlns:android="http://schemas.android.com/apk/res/android" android:shape="rectangle">
    <solid android:color="#E60A84FF" />
    <stroke android:width="0.6dp" android:color="#55FFFFFF" />
    <corners android:radius="16dp" />
</shape>
""",

    "res/drawable/ic_chevron_down.xml": """<?xml version="1.0" encoding="utf-8"?>
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="18dp"
    android:height="18dp"
    android:viewportWidth="24"
    android:viewportHeight="24">
    <path
        android:fillColor="#00000000"
        android:pathData="M6.5,9.5 L12,15 L17.5,9.5"
        android:strokeColor="#FFFFFF"
        android:strokeLineCap="round"
        android:strokeLineJoin="round"
        android:strokeWidth="2.2" />
</vector>
""",

    # --- Settings MainActivity with Number Row Toggle + Size + Glass Sliders ---
    "res/layout/activity_main.xml": """<?xml version="1.0" encoding="utf-8"?>
<LinearLayout xmlns:android="http://schemas.android.com/apk/res/android"
    android:id="@+id/mainRoot"
    android:layout_width="match_parent"
    android:layout_height="match_parent"
    android:background="#050507"
    android:fitsSystemWindows="true"
    android:orientation="vertical">

    <FrameLayout
        android:layout_width="match_parent"
        android:layout_height="0dp"
        android:layout_weight="1">

    <!-- ==================== PAGE 1: MAIN SETTINGS HOME (matching 2324.jpg) ==================== -->
    <ScrollView
        android:id="@+id/pageHome"
        android:layout_width="match_parent"
        android:layout_height="match_parent"
        android:clipToPadding="false"
        android:fillViewport="true"
        android:scrollbars="none">

        <LinearLayout
            android:layout_width="match_parent"
            android:layout_height="wrap_content"
            android:orientation="vertical"
            android:paddingLeft="16dp"
            android:paddingRight="16dp"
            android:paddingTop="14dp"
            android:paddingBottom="96dp">

            <!-- Header: Large Settings Title + Compact Language Pill -->
            <LinearLayout
                android:layout_width="match_parent"
                android:layout_height="wrap_content"
                android:gravity="center_vertical"
                android:orientation="horizontal"
                android:paddingBottom="14dp">

                <TextView
                    android:id="@+id/tvAppTitle"
                    android:layout_width="0dp"
                    android:layout_height="wrap_content"
                    android:layout_weight="1"
                    android:text="تنظیمات"
                    android:textColor="#FFFFFF"
                    android:textSize="30sp"
                    android:textStyle="bold" />

                <LinearLayout
                    android:id="@+id/langSwitchPill"
                    android:layout_width="wrap_content"
                    android:layout_height="34dp"
                    android:gravity="center_vertical"
                    android:orientation="horizontal"
                    android:padding="3dp">

                    <TextView
                        android:id="@+id/btnUiFa"
                        android:layout_width="40dp"
                        android:layout_height="28dp"
                        android:clickable="true"
                        android:focusable="true"
                        android:gravity="center"
                        android:text="فا"
                        android:textColor="#FFFFFF"
                        android:textSize="12.5sp"
                        android:textStyle="bold" />

                    <TextView
                        android:id="@+id/btnUiEn"
                        android:layout_width="40dp"
                        android:layout_height="28dp"
                        android:clickable="true"
                        android:focusable="true"
                        android:gravity="center"
                        android:text="EN"
                        android:textColor="#9AA2B5"
                        android:textSize="12sp"
                        android:textStyle="bold" />
                </LinearLayout>
            </LinearLayout>

            <!-- Frosted Search Bar (live filters rows) -->
            <LinearLayout
                android:id="@+id/searchBarBox"
                android:layout_width="match_parent"
                android:layout_height="44dp"
                android:layout_marginBottom="18dp"
                android:gravity="center_vertical"
                android:orientation="horizontal"
                android:paddingLeft="14dp"
                android:paddingRight="14dp">

                <ImageView
                    android:id="@+id/ivSearchIcon"
                    android:layout_width="18dp"
                    android:layout_height="18dp"
                    android:layout_marginEnd="10dp"
                    android:src="@drawable/ic_search" />

                <EditText
                    android:id="@+id/etSearchSettings"
                    android:layout_width="0dp"
                    android:layout_height="match_parent"
                    android:layout_weight="1"
                    android:background="@android:color/transparent"
                    android:hint="جستجو در تنظیمات..."
                    android:imeOptions="actionSearch"
                    android:inputType="text"
                    android:singleLine="true"
                    android:textColor="#FFFFFF"
                    android:textColorHint="#7A8090"
                    android:textSize="14.5sp" />
            </LinearLayout>

            <!-- GROUP 1: KEYBOARD -->
            <TextView
                android:id="@+id/tvGrpKeyboard"
                android:layout_width="match_parent"
                android:layout_height="wrap_content"
                android:layout_marginStart="8dp"
                android:layout_marginBottom="7dp"
                android:letterSpacing="0.06"
                android:text="کیبورد"
                android:textColor="#7A8090"
                android:textSize="11.5sp"
                android:textStyle="bold" />

            <LinearLayout
                android:id="@+id/groupCardKeyboard"
                android:layout_width="match_parent"
                android:layout_height="wrap_content"
                android:layout_marginBottom="18dp"
                android:orientation="vertical">

                <!-- Row: Setup & Languages -->
                <LinearLayout
                    android:id="@+id/rowNavSetup"
                    android:layout_width="match_parent"
                    android:layout_height="58dp"
                    android:clickable="true"
                    android:focusable="true"
                    android:gravity="center_vertical"
                    android:orientation="horizontal"
                    android:paddingLeft="14dp"
                    android:paddingRight="14dp">

                    <FrameLayout android:id="@+id/iconBgSetup" android:layout_width="34dp" android:layout_height="34dp">
                        <ImageView android:id="@+id/ivIconSetup" android:layout_width="19dp" android:layout_height="19dp" android:layout_gravity="center" android:src="@drawable/ic_globe" />
                    </FrameLayout>

                    <TextView
                        android:id="@+id/tvNavSetup"
                        android:layout_width="0dp"
                        android:layout_height="wrap_content"
                        android:layout_marginStart="12dp"
                        android:layout_weight="1"
                        android:text="راه‌اندازی و زبان‌ها"
                        android:textColor="#FFFFFF"
                        android:textSize="15sp" />

                    <TextView
                        android:id="@+id/tvValSetup"
                        android:layout_width="wrap_content"
                        android:layout_height="wrap_content"
                        android:layout_marginEnd="6dp"
                        android:text="فعال"
                        android:textColor="#7A8090"
                        android:textSize="13sp" />

                    <ImageView android:id="@+id/chevNavSetup" android:layout_width="14dp" android:layout_height="14dp" android:src="@drawable/ic_chevron_left" />
                </LinearLayout>

                <View android:id="@+id/hDiv1" android:layout_width="match_parent" android:layout_height="0.6dp" android:layout_marginStart="60dp" android:layout_marginEnd="14dp" android:background="#20FFFFFF" />

                <!-- Row: Layout & Sizing -->
                <LinearLayout
                    android:id="@+id/rowNavLayout"
                    android:layout_width="match_parent"
                    android:layout_height="58dp"
                    android:clickable="true"
                    android:focusable="true"
                    android:gravity="center_vertical"
                    android:orientation="horizontal"
                    android:paddingLeft="14dp"
                    android:paddingRight="14dp">

                    <FrameLayout android:id="@+id/iconBgLayout" android:layout_width="34dp" android:layout_height="34dp">
                        <ImageView android:id="@+id/ivIconLayout" android:layout_width="19dp" android:layout_height="19dp" android:layout_gravity="center" android:src="@drawable/ic_keyboard" />
                    </FrameLayout>

                    <TextView
                        android:id="@+id/tvNavLayout"
                        android:layout_width="0dp"
                        android:layout_height="wrap_content"
                        android:layout_marginStart="12dp"
                        android:layout_weight="1"
                        android:text="چیدمان و ابعاد"
                        android:textColor="#FFFFFF"
                        android:textSize="15sp" />

                    <TextView
                        android:id="@+id/tvValLayout"
                        android:layout_width="wrap_content"
                        android:layout_height="wrap_content"
                        android:layout_marginEnd="6dp"
                        android:text="iOS 27"
                        android:textColor="#7A8090"
                        android:textSize="13sp" />

                    <ImageView android:id="@+id/chevNavLayout" android:layout_width="14dp" android:layout_height="14dp" android:src="@drawable/ic_chevron_left" />
                </LinearLayout>

                <View android:id="@+id/hDiv2" android:layout_width="match_parent" android:layout_height="0.6dp" android:layout_marginStart="60dp" android:layout_marginEnd="14dp" android:background="#20FFFFFF" />

                <!-- Row: Font & Smart Typing -->
                <LinearLayout
                    android:id="@+id/rowNavTyping"
                    android:layout_width="match_parent"
                    android:layout_height="58dp"
                    android:clickable="true"
                    android:focusable="true"
                    android:gravity="center_vertical"
                    android:orientation="horizontal"
                    android:paddingLeft="14dp"
                    android:paddingRight="14dp">

                    <FrameLayout android:id="@+id/iconBgTyping" android:layout_width="34dp" android:layout_height="34dp">
                        <ImageView android:id="@+id/ivIconTyping" android:layout_width="19dp" android:layout_height="19dp" android:layout_gravity="center" android:src="@drawable/ic_qs_font" />
                    </FrameLayout>

                    <TextView
                        android:id="@+id/tvNavTyping"
                        android:layout_width="0dp"
                        android:layout_height="wrap_content"
                        android:layout_marginStart="12dp"
                        android:layout_weight="1"
                        android:text="فونت و تایپ هوشمند"
                        android:textColor="#FFFFFF"
                        android:textSize="15sp" />

                    <TextView
                        android:id="@+id/tvValTyping"
                        android:layout_width="wrap_content"
                        android:layout_height="wrap_content"
                        android:layout_marginEnd="6dp"
                        android:text="فونت iOS"
                        android:textColor="#7A8090"
                        android:textSize="13sp" />

                    <ImageView android:id="@+id/chevNavTyping" android:layout_width="14dp" android:layout_height="14dp" android:src="@drawable/ic_chevron_left" />
                </LinearLayout>
            </LinearLayout>

            <!-- GROUP 2: LOOK & FEEL -->
            <TextView
                android:id="@+id/tvGrpLook"
                android:layout_width="match_parent"
                android:layout_height="wrap_content"
                android:layout_marginStart="8dp"
                android:layout_marginBottom="7dp"
                android:letterSpacing="0.06"
                android:text="ظاهر و حس"
                android:textColor="#7A8090"
                android:textSize="11.5sp"
                android:textStyle="bold" />

            <LinearLayout
                android:id="@+id/groupCardLook"
                android:layout_width="match_parent"
                android:layout_height="wrap_content"
                android:layout_marginBottom="18dp"
                android:orientation="vertical">

                <!-- Row: Appearance -->
                <LinearLayout
                    android:id="@+id/rowNavAppearance"
                    android:layout_width="match_parent"
                    android:layout_height="58dp"
                    android:clickable="true"
                    android:focusable="true"
                    android:gravity="center_vertical"
                    android:orientation="horizontal"
                    android:paddingLeft="14dp"
                    android:paddingRight="14dp">

                    <FrameLayout android:id="@+id/iconBgAppearance" android:layout_width="34dp" android:layout_height="34dp">
                        <ImageView android:id="@+id/ivIconAppearance" android:layout_width="19dp" android:layout_height="19dp" android:layout_gravity="center" android:src="@drawable/ic_qs_palette" />
                    </FrameLayout>

                    <TextView
                        android:id="@+id/tvNavAppearance"
                        android:layout_width="0dp"
                        android:layout_height="wrap_content"
                        android:layout_marginStart="12dp"
                        android:layout_weight="1"
                        android:text="ظاهر و شیشه مایع"
                        android:textColor="#FFFFFF"
                        android:textSize="15sp" />

                    <TextView
                        android:id="@+id/tvValAppearance"
                        android:layout_width="wrap_content"
                        android:layout_height="wrap_content"
                        android:layout_marginEnd="6dp"
                        android:text="شیشه مایع"
                        android:textColor="#7A8090"
                        android:textSize="13sp" />

                    <ImageView android:id="@+id/chevNavAppearance" android:layout_width="14dp" android:layout_height="14dp" android:src="@drawable/ic_chevron_left" />
                </LinearLayout>

                <View android:id="@+id/hDiv3" android:layout_width="match_parent" android:layout_height="0.6dp" android:layout_marginStart="60dp" android:layout_marginEnd="14dp" android:background="#20FFFFFF" />

                <!-- Row: Sound & Haptics -->
                <LinearLayout
                    android:id="@+id/rowNavFeedback"
                    android:layout_width="match_parent"
                    android:layout_height="58dp"
                    android:clickable="true"
                    android:focusable="true"
                    android:gravity="center_vertical"
                    android:orientation="horizontal"
                    android:paddingLeft="14dp"
                    android:paddingRight="14dp">

                    <FrameLayout android:id="@+id/iconBgFeedback" android:layout_width="34dp" android:layout_height="34dp">
                        <ImageView android:id="@+id/ivIconFeedback" android:layout_width="19dp" android:layout_height="19dp" android:layout_gravity="center" android:src="@drawable/ic_qs_sound" />
                    </FrameLayout>

                    <TextView
                        android:id="@+id/tvNavFeedback"
                        android:layout_width="0dp"
                        android:layout_height="wrap_content"
                        android:layout_marginStart="12dp"
                        android:layout_weight="1"
                        android:text="صدا و لرزش"
                        android:textColor="#FFFFFF"
                        android:textSize="15sp" />

                    <TextView
                        android:id="@+id/tvValFeedback"
                        android:layout_width="wrap_content"
                        android:layout_height="wrap_content"
                        android:layout_marginEnd="6dp"
                        android:text="55%"
                        android:textColor="#7A8090"
                        android:textSize="13sp" />

                    <ImageView android:id="@+id/chevNavFeedback" android:layout_width="14dp" android:layout_height="14dp" android:src="@drawable/ic_chevron_left" />
                </LinearLayout>
            </LinearLayout>

            <!-- GROUP 3: TOOLS & DATA -->
            <TextView
                android:id="@+id/tvGrpTools"
                android:layout_width="match_parent"
                android:layout_height="wrap_content"
                android:layout_marginStart="8dp"
                android:layout_marginBottom="7dp"
                android:letterSpacing="0.06"
                android:text="ابزارها و پشتیبان"
                android:textColor="#7A8090"
                android:textSize="11.5sp"
                android:textStyle="bold" />

            <LinearLayout
                android:id="@+id/groupCardTools"
                android:layout_width="match_parent"
                android:layout_height="wrap_content"
                android:orientation="vertical">

                <!-- Row: Voice Typing -->
                <LinearLayout
                    android:id="@+id/rowNavVoice"
                    android:layout_width="match_parent"
                    android:layout_height="58dp"
                    android:clickable="true"
                    android:focusable="true"
                    android:gravity="center_vertical"
                    android:orientation="horizontal"
                    android:paddingLeft="14dp"
                    android:paddingRight="14dp">

                    <FrameLayout android:id="@+id/iconBgVoice" android:layout_width="34dp" android:layout_height="34dp">
                        <ImageView android:id="@+id/ivIconVoice" android:layout_width="19dp" android:layout_height="19dp" android:layout_gravity="center" android:src="@drawable/ic_mic" />
                    </FrameLayout>

                    <TextView
                        android:id="@+id/tvNavVoice"
                        android:layout_width="0dp"
                        android:layout_height="wrap_content"
                        android:layout_marginStart="12dp"
                        android:layout_weight="1"
                        android:text="تایپ صوتی"
                        android:textColor="#FFFFFF"
                        android:textSize="15sp" />

                    <TextView
                        android:id="@+id/tvValVoice"
                        android:layout_width="wrap_content"
                        android:layout_height="wrap_content"
                        android:layout_marginEnd="6dp"
                        android:text="آماده"
                        android:textColor="#7A8090"
                        android:textSize="13sp" />

                    <ImageView android:id="@+id/chevNavVoice" android:layout_width="14dp" android:layout_height="14dp" android:src="@drawable/ic_chevron_left" />
                </LinearLayout>

                <View android:id="@+id/hDiv4" android:layout_width="match_parent" android:layout_height="0.6dp" android:layout_marginStart="60dp" android:layout_marginEnd="14dp" android:background="#20FFFFFF" />

                <!-- Row: Backup & Restore -->
                <LinearLayout
                    android:id="@+id/rowNavBackup"
                    android:layout_width="match_parent"
                    android:layout_height="58dp"
                    android:clickable="true"
                    android:focusable="true"
                    android:gravity="center_vertical"
                    android:orientation="horizontal"
                    android:paddingLeft="14dp"
                    android:paddingRight="14dp">

                    <FrameLayout android:id="@+id/iconBgBackup" android:layout_width="34dp" android:layout_height="34dp">
                        <ImageView android:id="@+id/ivIconBackup" android:layout_width="19dp" android:layout_height="19dp" android:layout_gravity="center" android:src="@drawable/ic_clipboard" />
                    </FrameLayout>

                    <TextView
                        android:id="@+id/tvNavBackup"
                        android:layout_width="0dp"
                        android:layout_height="wrap_content"
                        android:layout_marginStart="12dp"
                        android:layout_weight="1"
                        android:text="پشتیبان‌گیری و بازیابی"
                        android:textColor="#FFFFFF"
                        android:textSize="15sp" />

                    <TextView
                        android:id="@+id/tvValBackup"
                        android:layout_width="wrap_content"
                        android:layout_height="wrap_content"
                        android:layout_marginEnd="6dp"
                        android:text="JSON"
                        android:textColor="#7A8090"
                        android:textSize="13sp" />

                    <ImageView android:id="@+id/chevNavBackup" android:layout_width="14dp" android:layout_height="14dp" android:src="@drawable/ic_chevron_left" />
                </LinearLayout>
            </LinearLayout>
        </LinearLayout>
    </ScrollView>

    <!-- ==================== PAGE 2: SUB-PAGE CONTAINER (matching 2325.jpg) ==================== -->
    <LinearLayout
        android:id="@+id/subPageWrapper"
        android:layout_width="match_parent"
        android:layout_height="match_parent"
        android:orientation="vertical"
        android:visibility="gone">

        <!-- iOS 27 Top Navigation Bar: Centered Title + Frosted Back Pill -->
        <FrameLayout
            android:layout_width="match_parent"
            android:layout_height="56dp"
            android:paddingLeft="14dp"
            android:paddingRight="14dp">

            <TextView
                android:id="@+id/tvSubPageTitle"
                android:layout_width="wrap_content"
                android:layout_height="wrap_content"
                android:layout_gravity="center"
                android:text="ظاهر"
                android:textColor="#FFFFFF"
                android:textSize="17sp"
                android:textStyle="bold" />

            <LinearLayout
                android:id="@+id/btnSubBack"
                android:layout_width="wrap_content"
                android:layout_height="38dp"
                android:layout_gravity="start|center_vertical"
                android:clickable="true"
                android:focusable="true"
                android:gravity="center"
                android:orientation="horizontal"
                android:paddingLeft="14dp"
                android:paddingRight="14dp">

                <ImageView
                    android:id="@+id/ivSubBackArrow"
                    android:layout_width="14dp"
                    android:layout_height="14dp"
                    android:layout_marginEnd="4dp"
                    android:src="@drawable/ic_chevron_left" />

                <TextView
                    android:id="@+id/tvSubBack"
                    android:layout_width="wrap_content"
                    android:layout_height="wrap_content"
                    android:text="بازگشت"
                    android:textColor="#0A84FF"
                    android:textSize="14sp"
                    android:textStyle="bold" />
            </LinearLayout>
        </FrameLayout>

        <ScrollView
            android:id="@+id/subPageScroll"
            android:layout_width="match_parent"
            android:layout_height="0dp"
            android:layout_weight="1"
            android:clipToPadding="false"
            android:fillViewport="true"
            android:scrollbars="none">

            <LinearLayout
                android:layout_width="match_parent"
                android:layout_height="wrap_content"
                android:orientation="vertical"
                android:paddingLeft="16dp"
                android:paddingRight="16dp"
                android:paddingTop="6dp"
                android:paddingBottom="96dp">

                <!-- ===== SUB-PAGE: SETUP & LANGUAGES ===== -->
                <LinearLayout android:id="@+id/pageSetup" android:layout_width="match_parent" android:layout_height="wrap_content" android:orientation="vertical" android:visibility="gone">
                    <TextView android:id="@+id/tvSubSecSetup" android:layout_width="match_parent" android:layout_height="wrap_content" android:layout_marginStart="8dp" android:layout_marginBottom="7dp" android:text="فعال‌سازی کیبورد" android:textColor="#7A8090" android:textSize="11.5sp" android:textStyle="bold" />
                    <LinearLayout android:id="@+id/subCardSetup" android:layout_width="match_parent" android:layout_height="wrap_content" android:orientation="vertical" android:padding="14dp">
                        <TextView android:id="@+id/tvSetupStatusDetail" android:layout_width="match_parent" android:layout_height="wrap_content" android:layout_marginBottom="12dp" android:text="وضعیت کیبورد" android:textColor="#9AA2B5" android:textSize="13sp" />
                        <LinearLayout android:layout_width="match_parent" android:layout_height="wrap_content" android:orientation="horizontal">
                            <Button android:id="@+id/btnEnableKeyboard" android:layout_width="0dp" android:layout_height="44dp" android:layout_marginEnd="5dp" android:layout_weight="1" android:stateListAnimator="@null" android:text="۱. فعال‌سازی" android:textAllCaps="false" android:textColor="#FFFFFF" android:textSize="13.5sp" />
                            <Button android:id="@+id/btnSelectKeyboard" android:layout_width="0dp" android:layout_height="44dp" android:layout_marginStart="5dp" android:layout_weight="1" android:stateListAnimator="@null" android:text="۲. انتخاب کیبورد" android:textAllCaps="false" android:textColor="#0A84FF" android:textSize="13.5sp" />
                        </LinearLayout>
                    </LinearLayout>
                </LinearLayout>

                <!-- ===== SUB-PAGE: APPEARANCE (matching 2325.jpg with PREVIEW card + Segmented Controls) ===== -->
                <LinearLayout android:id="@+id/pageAppearance" android:layout_width="match_parent" android:layout_height="wrap_content" android:orientation="vertical" android:visibility="gone">
                    <TextView android:id="@+id/tvPreviewHeader" android:layout_width="match_parent" android:layout_height="wrap_content" android:layout_marginStart="8dp" android:layout_marginBottom="7dp" android:text="پیش‌نمایش" android:textColor="#7A8090" android:textSize="11.5sp" android:textStyle="bold" />
                    <!-- Live Mini-Keyboard Preview Card -->
                    <LinearLayout android:id="@+id/previewCardOuter" android:layout_width="match_parent" android:layout_height="wrap_content" android:layout_marginBottom="18dp" android:orientation="vertical" android:padding="12dp">
                        <LinearLayout android:id="@+id/previewMiniKeyboard" android:layout_width="match_parent" android:layout_height="wrap_content" android:orientation="vertical" android:padding="10dp">
                            <TextView android:id="@+id/tvMiniBadge" android:layout_width="wrap_content" android:layout_height="22dp" android:layout_gravity="center_horizontal" android:layout_marginBottom="8dp" android:gravity="center" android:paddingLeft="12dp" android:paddingRight="12dp" android:text="i keyboard • Liquid Glass" android:textColor="#FFFFFF" android:textSize="11sp" />
                            <LinearLayout android:layout_width="match_parent" android:layout_height="30dp" android:layout_marginBottom="6dp" android:orientation="horizontal">
                                <TextView android:id="@+id/mk1" android:layout_width="0dp" android:layout_height="match_parent" android:layout_margin="2dp" android:layout_weight="1" android:gravity="center" android:text="Q" android:textColor="#FFFFFF" android:textSize="12sp" />
                                <TextView android:id="@+id/mk2" android:layout_width="0dp" android:layout_height="match_parent" android:layout_margin="2dp" android:layout_weight="1" android:gravity="center" android:text="W" android:textColor="#FFFFFF" android:textSize="12sp" />
                                <TextView android:id="@+id/mk3" android:layout_width="0dp" android:layout_height="match_parent" android:layout_margin="2dp" android:layout_weight="1" android:gravity="center" android:text="E" android:textColor="#FFFFFF" android:textSize="12sp" />
                                <TextView android:id="@+id/mk4" android:layout_width="0dp" android:layout_height="match_parent" android:layout_margin="2dp" android:layout_weight="1" android:gravity="center" android:text="R" android:textColor="#FFFFFF" android:textSize="12sp" />
                                <TextView android:id="@+id/mk5" android:layout_width="0dp" android:layout_height="match_parent" android:layout_margin="2dp" android:layout_weight="1" android:gravity="center" android:text="T" android:textColor="#FFFFFF" android:textSize="12sp" />
                                <TextView android:id="@+id/mk6" android:layout_width="0dp" android:layout_height="match_parent" android:layout_margin="2dp" android:layout_weight="1" android:gravity="center" android:text="Y" android:textColor="#FFFFFF" android:textSize="12sp" />
                                <TextView android:id="@+id/mk7" android:layout_width="0dp" android:layout_height="match_parent" android:layout_margin="2dp" android:layout_weight="1" android:gravity="center" android:text="U" android:textColor="#FFFFFF" android:textSize="12sp" />
                                <TextView android:id="@+id/mk8" android:layout_width="0dp" android:layout_height="match_parent" android:layout_margin="2dp" android:layout_weight="1" android:gravity="center" android:text="I" android:textColor="#FFFFFF" android:textSize="12sp" />
                            </LinearLayout>
                            <LinearLayout android:layout_width="match_parent" android:layout_height="30dp" android:orientation="horizontal">
                                <TextView android:id="@+id/mk123" android:layout_width="0dp" android:layout_height="match_parent" android:layout_margin="2dp" android:layout_weight="1.2" android:gravity="center" android:text="123" android:textColor="#FFFFFF" android:textSize="11sp" />
                                <TextView android:id="@+id/mkSpace" android:layout_width="0dp" android:layout_height="match_parent" android:layout_margin="2dp" android:layout_weight="3.4" android:gravity="center" android:text="فارسی / English" android:textColor="#FFFFFF" android:textSize="11sp" />
                                <TextView android:id="@+id/mkGo" android:layout_width="0dp" android:layout_height="match_parent" android:layout_margin="2dp" android:layout_weight="1.4" android:gravity="center" android:text="Go" android:textColor="#FFFFFF" android:textSize="11.5sp" android:textStyle="bold" />
                            </LinearLayout>
                        </LinearLayout>
                    </LinearLayout>

                    <TextView android:id="@+id/tvThemeStyleHeader" android:layout_width="match_parent" android:layout_height="wrap_content" android:layout_marginStart="8dp" android:layout_marginBottom="7dp" android:text="تم و سبک" android:textColor="#7A8090" android:textSize="11.5sp" android:textStyle="bold" />
                    <LinearLayout android:id="@+id/subCardAppearance" android:layout_width="match_parent" android:layout_height="wrap_content" android:orientation="vertical" android:padding="14dp">
                        <TextView android:id="@+id/tvThemeModeTitle" android:layout_width="match_parent" android:layout_height="wrap_content" android:text="تم کیبورد" android:textColor="#FFFFFF" android:textSize="13.5sp" android:textStyle="bold" />
                        <LinearLayout android:id="@+id/segThemeTrack" android:layout_width="match_parent" android:layout_height="40dp" android:layout_marginTop="8dp" android:orientation="horizontal" android:padding="3dp">
                            <Button android:id="@+id/btnThemeAuto" android:layout_width="0dp" android:layout_height="match_parent" android:layout_weight="1" android:stateListAnimator="@null" android:text="خودکار سیستم" android:textAllCaps="false" android:textSize="12.5sp" />
                            <Button android:id="@+id/btnThemeDark" android:layout_width="0dp" android:layout_height="match_parent" android:layout_weight="1" android:stateListAnimator="@null" android:text="تیره" android:textAllCaps="false" android:textSize="12.5sp" />
                            <Button android:id="@+id/btnThemeLight" android:layout_width="0dp" android:layout_height="match_parent" android:layout_weight="1" android:stateListAnimator="@null" android:text="روشن" android:textAllCaps="false" android:textSize="12.5sp" />
                        </LinearLayout>

                        <View android:id="@+id/divAp1" android:layout_width="match_parent" android:layout_height="0.6dp" android:layout_marginTop="14dp" android:layout_marginBottom="12dp" android:background="#20FFFFFF" />

                        <TextView android:id="@+id/tvGlassStyleTitle" android:layout_width="match_parent" android:layout_height="wrap_content" android:text="سبک شیشه مایع" android:textColor="#FFFFFF" android:textSize="13.5sp" android:textStyle="bold" />
                        <LinearLayout android:id="@+id/segGlassTrack" android:layout_width="match_parent" android:layout_height="40dp" android:layout_marginTop="8dp" android:orientation="horizontal" android:padding="3dp">
                            <Button android:id="@+id/btnGlassFrosted" android:layout_width="0dp" android:layout_height="match_parent" android:layout_weight="1" android:stateListAnimator="@null" android:text="شیشه مایع" android:textAllCaps="false" android:textSize="11.5sp" />
                            <Button android:id="@+id/btnGlassCrystal" android:layout_width="0dp" android:layout_height="match_parent" android:layout_weight="1" android:stateListAnimator="@null" android:text="کریستال" android:textAllCaps="false" android:textSize="11.5sp" />
                            <Button android:id="@+id/btnGlassNeon" android:layout_width="0dp" android:layout_height="match_parent" android:layout_weight="1" android:stateListAnimator="@null" android:text="نئون" android:textAllCaps="false" android:textSize="11.5sp" />
                            <Button android:id="@+id/btnGlassSmoked" android:layout_width="0dp" android:layout_height="match_parent" android:layout_weight="1" android:stateListAnimator="@null" android:text="دودی" android:textAllCaps="false" android:textSize="11.5sp" />
                        </LinearLayout>

                        <View android:id="@+id/divAp2" android:layout_width="match_parent" android:layout_height="0.6dp" android:layout_marginTop="14dp" android:layout_marginBottom="12dp" android:background="#20FFFFFF" />

                        <TextView android:id="@+id/tvColorPaletteTitle" android:layout_width="match_parent" android:layout_height="wrap_content" android:text="رنگ تم (۱۰ رنگ)" android:textColor="#FFFFFF" android:textSize="13.5sp" android:textStyle="bold" />
                        <HorizontalScrollView android:layout_width="match_parent" android:layout_height="wrap_content" android:layout_marginTop="8dp" android:scrollbars="none">
                            <LinearLayout android:id="@+id/colorSwatchesRow" android:layout_width="wrap_content" android:layout_height="wrap_content" android:gravity="center_vertical" android:orientation="horizontal" />
                        </HorizontalScrollView>

                        <View android:id="@+id/divAp3" android:layout_width="match_parent" android:layout_height="0.6dp" android:layout_marginTop="14dp" android:layout_marginBottom="12dp" android:background="#20FFFFFF" />

                        <TextView android:id="@+id/tvTouchFxTitle" android:layout_width="match_parent" android:layout_height="wrap_content" android:text="جلوه نوری و گرافیکی کلیدها" android:textColor="#FFFFFF" android:textSize="13.5sp" android:textStyle="bold" />
                        <HorizontalScrollView android:layout_width="match_parent" android:layout_height="wrap_content" android:layout_marginTop="8dp" android:scrollbars="none">
                            <LinearLayout android:layout_width="wrap_content" android:layout_height="wrap_content" android:orientation="horizontal">
                                <Button android:id="@+id/btnFxNone" android:layout_width="wrap_content" android:layout_height="36dp" android:layout_marginEnd="6dp" android:minWidth="62dp" android:paddingLeft="12dp" android:paddingRight="12dp" android:stateListAnimator="@null" android:text="خاموش" android:textAllCaps="false" android:textSize="12sp" />
                                <Button android:id="@+id/btnFxRipple" android:layout_width="wrap_content" android:layout_height="36dp" android:layout_marginEnd="6dp" android:minWidth="66dp" android:paddingLeft="12dp" android:paddingRight="12dp" android:stateListAnimator="@null" android:text="موج نوری" android:textAllCaps="false" android:textSize="12sp" />
                                <Button android:id="@+id/btnFxGlow" android:layout_width="wrap_content" android:layout_height="36dp" android:layout_marginEnd="6dp" android:minWidth="66dp" android:paddingLeft="12dp" android:paddingRight="12dp" android:stateListAnimator="@null" android:text="هاله نئون" android:textAllCaps="false" android:textSize="12sp" />
                                <Button android:id="@+id/btnFxSparks" android:layout_width="wrap_content" android:layout_height="36dp" android:layout_marginEnd="6dp" android:minWidth="62dp" android:paddingLeft="12dp" android:paddingRight="12dp" android:stateListAnimator="@null" android:text="جرقه" android:textAllCaps="false" android:textSize="12sp" />
                                <Button android:id="@+id/btnFxStarburst" android:layout_width="wrap_content" android:layout_height="36dp" android:layout_marginEnd="6dp" android:minWidth="62dp" android:paddingLeft="12dp" android:paddingRight="12dp" android:stateListAnimator="@null" android:text="ستاره" android:textAllCaps="false" android:textSize="12sp" />
                                <Button android:id="@+id/btnFxRainbow" android:layout_width="wrap_content" android:layout_height="36dp" android:layout_marginEnd="6dp" android:minWidth="68dp" android:paddingLeft="12dp" android:paddingRight="12dp" android:stateListAnimator="@null" android:text="رنگین‌کمان" android:textAllCaps="false" android:textSize="12sp" />
                                <Button android:id="@+id/btnFxIce" android:layout_width="wrap_content" android:layout_height="36dp" android:layout_marginEnd="6dp" android:minWidth="68dp" android:paddingLeft="12dp" android:paddingRight="12dp" android:stateListAnimator="@null" android:text="یخ‌زدگی" android:textAllCaps="false" android:textSize="12sp" />
                                <Button android:id="@+id/btnFxShatter" android:layout_width="wrap_content" android:layout_height="36dp" android:minWidth="78dp" android:paddingLeft="12dp" android:paddingRight="12dp" android:stateListAnimator="@null" android:text="شکستن شیشه" android:textAllCaps="false" android:textSize="12sp" />
                            </LinearLayout>
                        </HorizontalScrollView>

                        <TextView android:id="@+id/tvLightLayerTitle" android:layout_width="match_parent" android:layout_height="wrap_content" android:layout_marginTop="12dp" android:text="موقعیت هاله نوری" android:textColor="#FFFFFF" android:textSize="13sp" android:textStyle="bold" />
                        <LinearLayout android:id="@+id/segLightLayerTrack" android:layout_width="match_parent" android:layout_height="40dp" android:layout_marginTop="7dp" android:orientation="horizontal" android:padding="3dp">
                            <Button android:id="@+id/btnLayerOver" android:layout_width="0dp" android:layout_height="match_parent" android:layout_weight="1" android:stateListAnimator="@null" android:text="روی کلیدها (فعلی)" android:textAllCaps="false" android:textSize="12.5sp" />
                            <Button android:id="@+id/btnLayerUnder" android:layout_width="0dp" android:layout_height="match_parent" android:layout_weight="1" android:stateListAnimator="@null" android:text="زیر حروف و کلیدها" android:textAllCaps="false" android:textSize="12.5sp" />
                        </LinearLayout>

                        <View android:id="@+id/divAp4" android:layout_width="match_parent" android:layout_height="0.6dp" android:layout_marginTop="14dp" android:layout_marginBottom="12dp" android:background="#20FFFFFF" />

                        <TextView android:id="@+id/tvGlassLabel" android:layout_width="match_parent" android:layout_height="wrap_content" android:text="شدت شیشه‌ای و بلور: 78%" android:textColor="#9AA2B5" android:textSize="13sp" />
                        <SeekBar android:id="@+id/seekGlass" android:layout_width="match_parent" android:layout_height="wrap_content" android:layout_marginTop="6dp" android:max="100" android:progress="78" />
                    </LinearLayout>
                </LinearLayout>

                <!-- ===== SUB-PAGE: LAYOUT & SIZING ===== -->
                <LinearLayout android:id="@+id/pageLayout" android:layout_width="match_parent" android:layout_height="wrap_content" android:orientation="vertical" android:visibility="gone">
                    <LinearLayout android:id="@+id/subCardLayout" android:layout_width="match_parent" android:layout_height="wrap_content" android:orientation="vertical" android:padding="14dp">
                        <TextView android:id="@+id/tvLayoutStyleTitle" android:layout_width="match_parent" android:layout_height="wrap_content" android:text="سبک چیدمان کیبورد" android:textColor="#FFFFFF" android:textSize="13.5sp" android:textStyle="bold" />
                        <LinearLayout android:id="@+id/segLayoutTrack" android:layout_width="match_parent" android:layout_height="40dp" android:layout_marginTop="8dp" android:orientation="horizontal" android:padding="3dp">
                            <Button android:id="@+id/btnLayoutIos" android:layout_width="0dp" android:layout_height="match_parent" android:layout_weight="1" android:stateListAnimator="@null" android:text="iOS 27" android:textAllCaps="false" android:textSize="12sp" />
                            <Button android:id="@+id/btnLayoutGboard" android:layout_width="0dp" android:layout_height="match_parent" android:layout_weight="1" android:stateListAnimator="@null" android:text="جی‌بورد" android:textAllCaps="false" android:textSize="12sp" />
                            <Button android:id="@+id/btnLayoutSamsung" android:layout_width="0dp" android:layout_height="match_parent" android:layout_weight="1" android:stateListAnimator="@null" android:text="سامسونگ" android:textAllCaps="false" android:textSize="12sp" />
                            <Button android:id="@+id/btnLayoutSony" android:layout_width="0dp" android:layout_height="match_parent" android:layout_weight="1" android:stateListAnimator="@null" android:text="سونی" android:textAllCaps="false" android:textSize="12sp" />
                        </LinearLayout>

                        <View android:id="@+id/divL1" android:layout_width="match_parent" android:layout_height="0.6dp" android:layout_marginTop="14dp" android:background="#20FFFFFF" />

                        <LinearLayout android:id="@+id/row_switchNumberRow" android:layout_width="match_parent" android:layout_height="48dp" android:clickable="true" android:focusable="true" android:gravity="center_vertical" android:orientation="horizontal">
                            <TextView android:id="@+id/tvSwNumberRow" android:layout_width="0dp" android:layout_height="wrap_content" android:layout_marginEnd="10dp" android:layout_weight="1" android:text="ردیف اعداد در بالای کیبورد" android:textColor="#FFFFFF" android:textSize="14sp" />
                            <Switch android:id="@+id/switchNumberRow" android:layout_width="wrap_content" android:layout_height="wrap_content" android:text="" />
                        </LinearLayout>
                        <View android:id="@+id/divL2" android:layout_width="match_parent" android:layout_height="0.6dp" android:background="#20FFFFFF" />
                        <LinearLayout android:id="@+id/row_switchTopBar" android:layout_width="match_parent" android:layout_height="48dp" android:clickable="true" android:focusable="true" android:gravity="center_vertical" android:orientation="horizontal">
                            <TextView android:id="@+id/tvSwTopBar" android:layout_width="0dp" android:layout_height="wrap_content" android:layout_marginEnd="10dp" android:layout_weight="1" android:text="نوار ابزار بالا (تنظیمات، میکروفون، پیست)" android:textColor="#FFFFFF" android:textSize="14sp" />
                            <Switch android:id="@+id/switchTopBar" android:layout_width="wrap_content" android:layout_height="wrap_content" android:text="" />
                        </LinearLayout>
                        <View android:id="@+id/divL3" android:layout_width="match_parent" android:layout_height="0.6dp" android:background="#20FFFFFF" />
                        <LinearLayout android:id="@+id/row_switchBottomBorders" android:layout_width="match_parent" android:layout_height="48dp" android:clickable="true" android:focusable="true" android:gravity="center_vertical" android:orientation="horizontal">
                            <TextView android:id="@+id/tvSwBottomBorders" android:layout_width="0dp" android:layout_height="wrap_content" android:layout_marginEnd="10dp" android:layout_weight="1" android:text="حاشیه شیشه‌ای برای کلیدهای ردیف پایین" android:textColor="#FFFFFF" android:textSize="14sp" />
                            <Switch android:id="@+id/switchBottomBorders" android:layout_width="wrap_content" android:layout_height="wrap_content" android:text="" />
                        </LinearLayout>

                        <View android:id="@+id/divL4" android:layout_width="match_parent" android:layout_height="0.6dp" android:layout_marginBottom="12dp" android:background="#20FFFFFF" />

                        <TextView android:id="@+id/tvKeyHeightLabel" android:layout_width="match_parent" android:layout_height="wrap_content" android:text="اندازه عمودی کلیدها: 100%" android:textColor="#9AA2B5" android:textSize="13sp" />
                        <SeekBar android:id="@+id/seekKeyHeight" android:layout_width="match_parent" android:layout_height="wrap_content" android:layout_marginTop="4dp" android:max="65" android:progress="25" />

                        <TextView android:id="@+id/tvKeyWidthLabel" android:layout_width="match_parent" android:layout_height="wrap_content" android:layout_marginTop="12dp" android:text="اندازه افقی کلیدها: 100%" android:textColor="#9AA2B5" android:textSize="13sp" />
                        <SeekBar android:id="@+id/seekKeyWidth" android:layout_width="match_parent" android:layout_height="wrap_content" android:layout_marginTop="4dp" android:max="60" android:progress="30" />

                        <TextView android:id="@+id/tvSizeLabel" android:layout_width="match_parent" android:layout_height="wrap_content" android:layout_marginTop="12dp" android:text="اندازه کلی کیبورد: 100%" android:textColor="#9AA2B5" android:textSize="13sp" />
                        <SeekBar android:id="@+id/seekSize" android:layout_width="match_parent" android:layout_height="wrap_content" android:layout_marginTop="4dp" android:max="50" android:progress="15" />
                    </LinearLayout>
                </LinearLayout>

                <!-- ===== SUB-PAGE: FONT & SMART TYPING ===== -->
                <LinearLayout android:id="@+id/pageTyping" android:layout_width="match_parent" android:layout_height="wrap_content" android:orientation="vertical" android:visibility="gone">
                    <LinearLayout android:id="@+id/subCardTyping" android:layout_width="match_parent" android:layout_height="wrap_content" android:orientation="vertical" android:padding="14dp">
                        <TextView android:id="@+id/tvFontTitle" android:layout_width="match_parent" android:layout_height="wrap_content" android:text="فونت کیبورد" android:textColor="#FFFFFF" android:textSize="13.5sp" android:textStyle="bold" />
                        <LinearLayout android:id="@+id/segFontTrack" android:layout_width="match_parent" android:layout_height="40dp" android:layout_marginTop="8dp" android:orientation="horizontal" android:padding="3dp">
                            <Button android:id="@+id/btnFontSystem" android:layout_width="0dp" android:layout_height="match_parent" android:layout_weight="1" android:stateListAnimator="@null" android:text="فونت سیستم" android:textAllCaps="false" android:textSize="13sp" />
                            <Button android:id="@+id/btnFontIos" android:layout_width="0dp" android:layout_height="match_parent" android:layout_weight="1" android:stateListAnimator="@null" android:text="فونت iOS" android:textAllCaps="false" android:textSize="13sp" />
                        </LinearLayout>

                        <TextView android:id="@+id/tvFontSizeLabel" android:layout_width="match_parent" android:layout_height="wrap_content" android:layout_marginTop="14dp" android:text="اندازه فونت کلیدها: 100%" android:textColor="#9AA2B5" android:textSize="13sp" />
                        <SeekBar android:id="@+id/seekFontSize" android:layout_width="match_parent" android:layout_height="wrap_content" android:layout_marginTop="4dp" android:max="65" android:progress="20" />

                        <View android:id="@+id/divT1" android:layout_width="match_parent" android:layout_height="0.6dp" android:layout_marginTop="12dp" android:background="#20FFFFFF" />

                        <LinearLayout android:id="@+id/row_switchAutocorrect" android:layout_width="match_parent" android:layout_height="48dp" android:clickable="true" android:focusable="true" android:gravity="center_vertical" android:orientation="horizontal">
                            <TextView android:id="@+id/tvSwAutocorrect" android:layout_width="0dp" android:layout_height="wrap_content" android:layout_marginEnd="10dp" android:layout_weight="1" android:text="اصلاح خودکار غلط‌های املایی" android:textColor="#FFFFFF" android:textSize="14sp" />
                            <Switch android:id="@+id/switchAutocorrect" android:layout_width="wrap_content" android:layout_height="wrap_content" android:text="" />
                        </LinearLayout>
                        <View android:id="@+id/divT2" android:layout_width="match_parent" android:layout_height="0.6dp" android:background="#20FFFFFF" />
                        <LinearLayout android:id="@+id/row_switchSuggestions" android:layout_width="match_parent" android:layout_height="48dp" android:clickable="true" android:focusable="true" android:gravity="center_vertical" android:orientation="horizontal">
                            <TextView android:id="@+id/tvSwSuggestions" android:layout_width="0dp" android:layout_height="wrap_content" android:layout_marginEnd="10dp" android:layout_weight="1" android:text="پیشنهاد کلمه و پیش‌بینی کلمه بعدی" android:textColor="#FFFFFF" android:textSize="14sp" />
                            <Switch android:id="@+id/switchSuggestions" android:layout_width="wrap_content" android:layout_height="wrap_content" android:text="" />
                        </LinearLayout>
                        <View android:id="@+id/divT3" android:layout_width="match_parent" android:layout_height="0.6dp" android:background="#20FFFFFF" />
                        <LinearLayout android:id="@+id/row_switchSwipe" android:layout_width="match_parent" android:layout_height="48dp" android:clickable="true" android:focusable="true" android:gravity="center_vertical" android:orientation="horizontal">
                            <TextView android:id="@+id/tvSwSwipe" android:layout_width="0dp" android:layout_height="wrap_content" android:layout_marginEnd="10dp" android:layout_weight="1" android:text="تایپ کشیدنی (Swipe Typing)" android:textColor="#FFFFFF" android:textSize="14sp" />
                            <Switch android:id="@+id/switchSwipe" android:layout_width="wrap_content" android:layout_height="wrap_content" android:text="" />
                        </LinearLayout>
                    </LinearLayout>
                </LinearLayout>

                <!-- ===== SUB-PAGE: SOUND & HAPTICS ===== -->
                <LinearLayout android:id="@+id/pageFeedback" android:layout_width="match_parent" android:layout_height="wrap_content" android:orientation="vertical" android:visibility="gone">
                    <LinearLayout android:id="@+id/subCardFeedback" android:layout_width="match_parent" android:layout_height="wrap_content" android:orientation="vertical" android:padding="14dp">
                        <LinearLayout android:id="@+id/row_switchPopup" android:layout_width="match_parent" android:layout_height="48dp" android:clickable="true" android:focusable="true" android:gravity="center_vertical" android:orientation="horizontal">
                            <TextView android:id="@+id/tvSwPopup" android:layout_width="0dp" android:layout_height="wrap_content" android:layout_marginEnd="10dp" android:layout_weight="1" android:text="نمایش حباب بزرگ‌نمایی کلید" android:textColor="#FFFFFF" android:textSize="14sp" />
                            <Switch android:id="@+id/switchPopup" android:layout_width="wrap_content" android:layout_height="wrap_content" android:text="" />
                        </LinearLayout>
                        <View android:id="@+id/divF1" android:layout_width="match_parent" android:layout_height="0.6dp" android:background="#20FFFFFF" />
                        <LinearLayout android:id="@+id/row_switchSound" android:layout_width="match_parent" android:layout_height="48dp" android:clickable="true" android:focusable="true" android:gravity="center_vertical" android:orientation="horizontal">
                            <TextView android:id="@+id/tvSwSound" android:layout_width="0dp" android:layout_height="wrap_content" android:layout_marginEnd="10dp" android:layout_weight="1" android:text="صدای کلیدها (آیفون)" android:textColor="#FFFFFF" android:textSize="14sp" />
                            <Switch android:id="@+id/switchSound" android:layout_width="wrap_content" android:layout_height="wrap_content" android:text="" />
                        </LinearLayout>
                        <View android:id="@+id/divF2" android:layout_width="match_parent" android:layout_height="0.6dp" android:background="#20FFFFFF" />
                        <LinearLayout android:id="@+id/row_switchHaptic" android:layout_width="match_parent" android:layout_height="48dp" android:clickable="true" android:focusable="true" android:gravity="center_vertical" android:orientation="horizontal">
                            <TextView android:id="@+id/tvSwHaptic" android:layout_width="0dp" android:layout_height="wrap_content" android:layout_marginEnd="10dp" android:layout_weight="1" android:text="لرزش لمسی (Haptic)" android:textColor="#FFFFFF" android:textSize="14sp" />
                            <Switch android:id="@+id/switchHaptic" android:layout_width="wrap_content" android:layout_height="wrap_content" android:text="" />
                        </LinearLayout>

                        <TextView android:id="@+id/tvHapticStrengthLabel" android:layout_width="match_parent" android:layout_height="wrap_content" android:layout_marginTop="10dp" android:text="شدت لرزش هنگام تایپ: 55%" android:textColor="#9AA2B5" android:textSize="13sp" />
                        <SeekBar android:id="@+id/seekHapticStrength" android:layout_width="match_parent" android:layout_height="wrap_content" android:layout_marginTop="4dp" android:max="90" android:progress="45" />

                        <EditText
                            android:id="@+id/etPinTest"
                            android:layout_width="match_parent"
                            android:layout_height="44dp"
                            android:layout_marginTop="14dp"
                            android:hint="تست کیپد اعداد / رمز (PIN)..."
                            android:inputType="number"
                            android:paddingLeft="14dp"
                            android:paddingRight="14dp"
                            android:textColor="#FFFFFF"
                            android:textColorHint="#7A8090"
                            android:textSize="13.5sp" />
                    </LinearLayout>
                </LinearLayout>

                <!-- ===== SUB-PAGE: VOICE TYPING ===== -->
                <LinearLayout android:id="@+id/pageVoice" android:layout_width="match_parent" android:layout_height="wrap_content" android:orientation="vertical" android:visibility="gone">
                    <LinearLayout android:id="@+id/subCardVoice" android:layout_width="match_parent" android:layout_height="wrap_content" android:orientation="vertical" android:padding="16dp">
                        <TextView android:id="@+id/tvVoiceDesc" android:layout_width="match_parent" android:layout_height="wrap_content" android:layout_marginBottom="14dp" android:lineSpacingExtra="4dp" android:text="برای استفاده از تایپ صوتی با نوار نورانی زنده، مجوز میکروفون را فعال کنید." android:textColor="#9AA2B5" android:textSize="13.5sp" />
                        <Button
                            android:id="@+id/btnMicPermission"
                            android:layout_width="match_parent"
                            android:layout_height="44dp"
                            android:stateListAnimator="@null"
                            android:text="🎙️ فعال‌سازی مجوز میکروفون"
                            android:textAllCaps="false"
                            android:textColor="#38E8FF"
                            android:textSize="13.5sp" />
                    </LinearLayout>
                </LinearLayout>

                <!-- ===== SUB-PAGE: BACKUP & RESTORE ===== -->
                <LinearLayout android:id="@+id/pageBackup" android:layout_width="match_parent" android:layout_height="wrap_content" android:orientation="vertical" android:visibility="gone">
                    <LinearLayout android:id="@+id/subCardBackup" android:layout_width="match_parent" android:layout_height="wrap_content" android:orientation="vertical" android:padding="16dp">
                        <TextView android:id="@+id/tvBackupTitle" android:layout_width="match_parent" android:layout_height="wrap_content" android:layout_marginBottom="14dp" android:lineSpacingExtra="4dp" android:text="از تمام تنظیمات ظاهری، چیدمان، جلوه نوری و صدای کیبورد فایل پشتیبان (JSON) تهیه کنید یا در هر زمان بازیابی نمایید." android:textColor="#9AA2B5" android:textSize="13.5sp" />
                        <Button
                            android:id="@+id/btnBackupSettings"
                            android:layout_width="match_parent"
                            android:layout_height="44dp"
                            android:layout_marginBottom="10dp"
                            android:stateListAnimator="@null"
                            android:text="💾 پشتیبان‌گیری از تنظیمات"
                            android:textAllCaps="false"
                            android:textColor="#FFFFFF"
                            android:textSize="14sp" />
                        <Button
                            android:id="@+id/btnRestoreSettings"
                            android:layout_width="match_parent"
                            android:layout_height="44dp"
                            android:stateListAnimator="@null"
                            android:text="♻️ بازیابی تنظیمات از فایل"
                            android:textAllCaps="false"
                            android:textColor="#0A84FF"
                            android:textSize="14sp" />
                    </LinearLayout>
                </LinearLayout>

            </LinearLayout>
        </ScrollView>
    </LinearLayout>

        <!-- Floating Circular Keyboard Preview Button (auto-hides while test bar is open so zero overlap!) -->
        <ImageButton
            android:id="@+id/fabKeyboard"
            android:layout_width="54dp"
            android:layout_height="54dp"
            android:layout_gravity="bottom|left"
            android:layout_marginLeft="18dp"
            android:layout_marginBottom="18dp"
            android:contentDescription="تست کیبورد"
            android:elevation="10dp"
            android:padding="14dp"
            android:scaleType="centerInside"
            android:src="@drawable/ic_keyboard"
            android:stateListAnimator="@null" />
    </FrameLayout>

    <!-- Docked Live Keyboard Test Bar (sits cleanly BELOW the ScrollView, NEVER overlapping any setting!) -->
    <LinearLayout
        android:id="@+id/floatingTestBar"
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:layout_marginLeft="12dp"
        android:layout_marginRight="12dp"
        android:layout_marginTop="6dp"
        android:layout_marginBottom="8dp"
        android:gravity="center_vertical"
        android:orientation="horizontal"
        android:paddingLeft="10dp"
        android:paddingRight="8dp"
        android:paddingTop="4dp"
        android:paddingBottom="4dp"
        android:visibility="gone">

        <EditText
            android:id="@+id/etTestArea"
            android:layout_width="0dp"
            android:layout_height="40dp"
            android:layout_weight="1"
            android:background="@android:color/transparent"
            android:hint="اینجا بنویسید تا کیبورد را زنده تست کنید..."
            android:inputType="textMultiLine"
            android:paddingLeft="8dp"
            android:paddingRight="8dp"
            android:textColor="#FFFFFF"
            android:textColorHint="#8E96A8"
            android:textSize="13.5sp" />

        <ImageButton
            android:id="@+id/btnCloseTestBar"
            android:layout_width="34dp"
            android:layout_height="34dp"
            android:background="@android:color/transparent"
            android:padding="7dp"
            android:scaleType="centerInside"
            android:src="@drawable/ic_close" />
    </LinearLayout>

</LinearLayout>
""",

    "res/layout/keyboard_view.xml": """<?xml version="1.0" encoding="utf-8"?>
<com.ios27.liquidkeyboard.KeyLightContainer xmlns:android="http://schemas.android.com/apk/res/android"
    android:id="@+id/keyboardTray"
    android:layout_width="match_parent"
    android:layout_height="wrap_content"
    android:background="@drawable/bg_liquid_tray_dark"
    android:clipChildren="false"
    android:clipToPadding="false"
    android:layoutDirection="ltr"
    android:orientation="vertical"
    android:paddingLeft="6dp"
    android:paddingRight="6dp"
    android:paddingTop="8dp"
    android:paddingBottom="10dp">

    <!-- Inline Luminous Voice Dictation Bar (appears smoothly when mic is active) -->
    <com.ios27.liquidkeyboard.VoiceGlowBar
        android:id="@+id/voiceGlowBar"
        android:layout_width="match_parent"
        android:layout_height="44dp"
        android:layout_marginLeft="4dp"
        android:layout_marginRight="4dp"
        android:layout_marginBottom="6dp"
        android:visibility="gone" />

    <!-- Top Bar: Quick Settings Gear + Icon-Only Clipboard Paste + Live Typing Suggestions + Quick Numpad -->
    <LinearLayout
        android:id="@+id/suggestionStrip"
        android:layout_width="match_parent"
        android:layout_height="36dp"
        android:layout_marginBottom="5dp"
        android:gravity="center_vertical"
        android:orientation="horizontal"
        android:paddingLeft="2dp"
        android:paddingRight="2dp">

        <ImageButton
            android:id="@+id/btnQuickSettings"
            android:layout_width="32dp"
            android:layout_height="30dp"
            android:layout_marginRight="4dp"
            android:background="@drawable/bg_floating_key_dark"
            android:contentDescription="تنظیمات سریع"
            android:padding="5dp"
            android:scaleType="centerInside"
            android:src="@drawable/ic_settings"
            android:stateListAnimator="@null" />

        <LinearLayout
            android:id="@+id/btnClipboardPaste"
            android:layout_width="32dp"
            android:layout_height="30dp"
            android:layout_marginRight="4dp"
            android:background="@drawable/bg_floating_key_dark"
            android:clickable="true"
            android:focusable="true"
            android:gravity="center"
            android:orientation="horizontal"
            android:visibility="gone">

            <ImageView
                android:id="@+id/ivClipboardIcon"
                android:layout_width="17dp"
                android:layout_height="17dp"
                android:src="@drawable/ic_clipboard" />

            <TextView
                android:id="@+id/tvClipboardLabel"
                android:layout_width="wrap_content"
                android:layout_height="wrap_content"
                android:visibility="gone"
                android:text="" />
        </LinearLayout>

        <LinearLayout
            android:id="@+id/suggestionsContainer"
            android:layout_width="0dp"
            android:layout_height="match_parent"
            android:layout_weight="1"
            android:gravity="center_vertical"
            android:orientation="horizontal" />

        <ImageButton
            android:id="@+id/btnVoice"
            android:layout_width="32dp"
            android:layout_height="30dp"
            android:layout_marginLeft="4dp"
            android:background="@drawable/bg_floating_key_dark"
            android:contentDescription="تایپ صوتی"
            android:padding="5dp"
            android:scaleType="centerInside"
            android:src="@drawable/ic_mic"
            android:stateListAnimator="@null" />

        <ImageButton
            android:id="@+id/btnQuickNumpad"
            android:layout_width="32dp"
            android:layout_height="30dp"
            android:layout_marginLeft="4dp"
            android:background="@drawable/bg_floating_key_dark"
            android:contentDescription="شماره‌گیر عددی"
            android:padding="5dp"
            android:scaleType="centerInside"
            android:src="@drawable/ic_numpad"
            android:stateListAnimator="@null" />
    </LinearLayout>

    <!-- In-Keyboard Quick Settings Icon Grid Panel -->
    <LinearLayout
        android:id="@+id/settingsPanel"
        android:layout_width="match_parent"
        android:layout_height="268dp"
        android:clipChildren="false"
        android:clipToPadding="false"
        android:orientation="vertical"
        android:paddingLeft="4dp"
        android:paddingRight="4dp"
        android:paddingTop="4dp"
        android:visibility="gone" />

    <!-- Dynamic Key Rows wrapped in SwipeOverlayLayout for fluid Glide/Swipe Typing -->
    <com.ios27.liquidkeyboard.SwipeOverlayLayout
        android:id="@+id/swipeOverlay"
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:clipChildren="false"
        android:clipToPadding="false">

        <LinearLayout
            android:id="@+id/rowsContainer"
            android:layout_width="match_parent"
            android:layout_height="wrap_content"
            android:clipChildren="false"
            android:clipToPadding="false"
            android:orientation="vertical" />
    </com.ios27.liquidkeyboard.SwipeOverlayLayout>

    <!-- Dedicated Numeric / PIN Keypad Container -->
    <LinearLayout
        android:id="@+id/numpadContainer"
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:clipChildren="false"
        android:clipToPadding="false"
        android:orientation="vertical"
        android:visibility="gone" />

    <!-- iOS 26/27 Liquid Glass Emoji Picker matching 2354.jpg: Full-Width Search Pill + Seamless 8-Col Grid + Bottom Strip (ABC | Categories | Backspace) -->
    <LinearLayout
        android:id="@+id/emojiPanel"
        android:layout_width="match_parent"
        android:layout_height="292dp"
        android:clipChildren="false"
        android:clipToPadding="false"
        android:orientation="vertical"
        android:paddingLeft="6dp"
        android:paddingRight="6dp"
        android:paddingTop="6dp"
        android:paddingBottom="2dp"
        android:visibility="gone">

        <!-- Hidden category label kept for compatibility -->
        <TextView
            android:id="@+id/tvEmojiCategoryTitle"
            android:layout_width="wrap_content"
            android:layout_height="wrap_content"
            android:text="Smileys"
            android:visibility="gone" />

        <!-- Top Full-Width Frosted Search Pill matching 2354.jpg -->
        <LinearLayout
            android:id="@+id/btnEmojiSearch"
            android:layout_width="match_parent"
            android:layout_height="38dp"
            android:layout_marginLeft="4dp"
            android:layout_marginRight="4dp"
            android:layout_marginBottom="8dp"
            android:background="@drawable/bg_emoji_search_dark"
            android:clickable="true"
            android:focusable="true"
            android:gravity="center_vertical"
            android:orientation="horizontal"
            android:paddingLeft="14dp"
            android:paddingRight="14dp">

            <ImageView
                android:id="@+id/ivEmojiSearchIcon"
                android:layout_width="16dp"
                android:layout_height="16dp"
                android:layout_marginRight="8dp"
                android:src="@drawable/ic_search" />

            <TextView
                android:id="@+id/tvEmojiSearchLabel"
                android:layout_width="0dp"
                android:layout_height="wrap_content"
                android:layout_weight="1"
                android:text="Describe an Emoji"
                android:textColor="#AAFFFFFF"
                android:textSize="14.5sp" />
        </LinearLayout>

        <!-- Optional Quick Filter Strip toggled by Search pill -->
        <HorizontalScrollView
            android:id="@+id/emojiFilterScroll"
            android:layout_width="match_parent"
            android:layout_height="32dp"
            android:layout_marginBottom="6dp"
            android:scrollbars="none"
            android:visibility="gone">

            <LinearLayout
                android:id="@+id/emojiFilterRow"
                android:layout_width="wrap_content"
                android:layout_height="match_parent"
                android:gravity="center_vertical"
                android:orientation="horizontal"
                android:paddingLeft="4dp"
                android:paddingRight="4dp" />
        </HorizontalScrollView>

        <!-- Seamless 8-Column Emoji Grid matching 2354.jpg -->
        <FrameLayout
            android:id="@+id/emojiCardFrame"
            android:layout_width="match_parent"
            android:layout_height="0dp"
            android:layout_weight="1"
            android:clipChildren="true"
            android:clipToPadding="true">

            <HorizontalScrollView
                android:id="@+id/emojiScrollView"
                android:layout_width="match_parent"
                android:layout_height="match_parent"
                android:clipToPadding="false"
                android:overScrollMode="always"
                android:scrollbars="none">

                <GridLayout
                    android:id="@+id/emojiGrid"
                    android:layout_width="wrap_content"
                    android:layout_height="match_parent"
                    android:orientation="vertical"
                    android:rowCount="4"
                    android:paddingLeft="2dp"
                    android:paddingRight="2dp"
                    android:paddingTop="2dp"
                    android:paddingBottom="2dp" />
            </HorizontalScrollView>
        </FrameLayout>

        <!-- Clean Single-Row Bottom Category Bar matching 2354.jpg: ABC | Categories | Backspace -->
        <LinearLayout
            android:layout_width="match_parent"
            android:layout_height="40dp"
            android:layout_marginTop="4dp"
            android:gravity="center_vertical"
            android:orientation="horizontal"
            android:paddingLeft="4dp"
            android:paddingRight="4dp">

            <TextView
                android:id="@+id/btnEmojiBack"
                android:layout_width="42dp"
                android:layout_height="36dp"
                android:clickable="true"
                android:focusable="true"
                android:gravity="center"
                android:text="ABC"
                android:textColor="#CCFFFFFF"
                android:textSize="13.5sp"
                android:textStyle="bold" />

            <HorizontalScrollView
                android:id="@+id/emojiTabsDock"
                android:layout_width="0dp"
                android:layout_height="36dp"
                android:layout_weight="1"
                android:layout_marginLeft="2dp"
                android:layout_marginRight="2dp"
                android:fillViewport="true"
                android:overScrollMode="never"
                android:scrollbars="none">

                <LinearLayout
                    android:id="@+id/emojiTabs"
                    android:layout_width="wrap_content"
                    android:layout_height="match_parent"
                    android:gravity="center"
                    android:orientation="horizontal" />
            </HorizontalScrollView>

            <ImageButton
                android:id="@+id/btnEmojiBackspace"
                android:layout_width="40dp"
                android:layout_height="36dp"
                android:background="@android:color/transparent"
                android:contentDescription="پاک کردن"
                android:padding="7dp"
                android:scaleType="centerInside"
                android:src="@drawable/ic_backspace"
                android:stateListAnimator="@null" />
        </LinearLayout>
    </LinearLayout>

    <!-- Bottom Row (Borderless A/a + Globe | Frosted Pill Spacebar | Period Pill . | Borderless Return ↵) -->
    <LinearLayout
        android:id="@+id/bottomBar"
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:layout_marginTop="8dp"
        android:clipChildren="false"
        android:clipToPadding="false"
        android:gravity="center_vertical"
        android:orientation="horizontal"
        android:paddingLeft="4dp"
        android:paddingRight="4dp">

        <Button
            android:id="@+id/btnMode"
            android:layout_width="0dp"
            android:layout_height="44dp"
            android:layout_weight="1.0"
            android:background="@drawable/bg_floating_key_dark"
            android:minWidth="0dp"
            android:padding="0dp"
            android:stateListAnimator="@null"
            android:text="۱۲۳"
            android:textAllCaps="false"
            android:textSize="14.5sp" />

        <ImageButton
            android:id="@+id/btnEmoji"
            android:layout_width="0dp"
            android:layout_height="44dp"
            android:layout_weight="0.88"
            android:background="@drawable/bg_floating_key_dark"
            android:contentDescription="ایموجی"
            android:padding="9dp"
            android:scaleType="centerInside"
            android:src="@drawable/ic_emoji"
            android:stateListAnimator="@null" />

        <ImageButton
            android:id="@+id/btnLang"
            android:layout_width="0dp"
            android:layout_height="44dp"
            android:layout_weight="0.95"
            android:background="@drawable/bg_floating_key_dark"
            android:contentDescription="تغییر زبان"
            android:padding="7dp"
            android:scaleType="centerInside"
            android:src="@drawable/ic_globe"
            android:stateListAnimator="@null" />

        <Button
            android:id="@+id/btnSpace"
            android:layout_width="0dp"
            android:layout_height="44dp"
            android:layout_marginLeft="2dp"
            android:layout_marginRight="2dp"
            android:layout_weight="2.55"
            android:background="@drawable/bg_space_pill_dark"
            android:minWidth="0dp"
            android:padding="0dp"
            android:stateListAnimator="@null"
            android:text="فاصله"
            android:textAllCaps="false"
            android:textSize="14sp" />

        <ImageButton
            android:id="@+id/btnZwnj"
            android:layout_width="0dp"
            android:layout_height="44dp"
            android:layout_marginRight="2dp"
            android:layout_weight="0.88"
            android:background="@drawable/bg_pill_key_dark"
            android:contentDescription="نیم‌فاصله"
            android:padding="9dp"
            android:scaleType="centerInside"
            android:src="@drawable/ic_zwnj"
            android:stateListAnimator="@null" />

        <Button
            android:id="@+id/btnPeriod"
            android:layout_width="0dp"
            android:layout_height="44dp"
            android:layout_marginRight="1dp"
            android:layout_weight="0.65"
            android:background="@drawable/bg_floating_key_dark"
            android:minWidth="0dp"
            android:minHeight="0dp"
            android:padding="0dp"
            android:stateListAnimator="@null"
            android:text="."
            android:textAllCaps="false"
            android:textSize="24sp" />

        <LinearLayout
            android:id="@+id/btnReturn"
            android:layout_width="0dp"
            android:layout_height="44dp"
            android:layout_marginLeft="2dp"
            android:layout_weight="1.85"
            android:background="@drawable/bg_floating_key_dark"
            android:clickable="true"
            android:focusable="true"
            android:gravity="center"
            android:orientation="horizontal"
            android:paddingLeft="6dp"
            android:paddingRight="6dp">

            <TextView
                android:id="@+id/tvReturnLabel"
                android:layout_width="wrap_content"
                android:layout_height="wrap_content"
                android:visibility="gone"
                android:text="" />

            <ImageView
                android:id="@+id/ivReturnIcon"
                android:layout_width="28dp"
                android:layout_height="22dp"
                android:scaleType="centerInside"
                android:src="@drawable/ic_return" />
        </LinearLayout>
    </LinearLayout>

</com.ios27.liquidkeyboard.KeyLightContainer>
""",

    "res/drawable/ic_close.xml": """<?xml version="1.0" encoding="utf-8"?>
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="18dp"
    android:height="18dp"
    android:viewportWidth="24"
    android:viewportHeight="24">
    <path
        android:fillColor="#00000000"
        android:pathData="M7,7 L17,17 M17,7 L7,17"
        android:strokeColor="#FFFFFF"
        android:strokeLineCap="round"
        android:strokeWidth="2.3" />
</vector>
""",

    "src/com/ios27/liquidkeyboard/VoiceGlowBar.java": """package com.ios27.liquidkeyboard;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import android.util.AttributeSet;
import android.view.Gravity;
import android.view.View;
import android.view.animation.LinearInterpolator;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

public class VoiceGlowBar extends FrameLayout {

    private final Paint bgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint auraPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint ripplePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint bottomGlowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF pillRect = new RectF();

    private ImageView ivMic;
    private TextView tvStatus;
    private ImageButton btnClose;

    private boolean isDark = true;
    private float breathePhase = 0f;
    private float rippleProgress = 1f;
    private float smoothRms = 0f;
    private float targetRms = 0f;
    private ValueAnimator breatheAnim;
    private ValueAnimator rippleAnim;

    public VoiceGlowBar(Context context) {
        super(context);
        init(context);
    }

    public VoiceGlowBar(Context context, AttributeSet attrs) {
        super(context, attrs);
        init(context);
    }

    private float dp(float v) {
        return v * getResources().getDisplayMetrics().density;
    }

    private void init(Context ctx) {
        setWillNotDraw(false);
        setClipChildren(false);
        setClipToPadding(false);

        borderPaint.setStyle(Paint.Style.STROKE);
        borderPaint.setStrokeWidth(dp(1.1f));

        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        int padH = Math.round(dp(8));
        row.setPadding(padH, 0, padH, 0);
        LayoutParams rowLp = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT);
        addView(row, rowLp);

        ivMic = new ImageView(ctx);
        ivMic.setImageResource(R.drawable.ic_mic);
        ivMic.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        int micPad = Math.round(dp(7));
        ivMic.setPadding(micPad, micPad, micPad, micPad);
        LinearLayout.LayoutParams micLp = new LinearLayout.LayoutParams(Math.round(dp(34)), Math.round(dp(34)));
        row.addView(ivMic, micLp);

        tvStatus = new TextView(ctx);
        tvStatus.setTextSize(15f);
        tvStatus.setSingleLine(true);
        tvStatus.setEllipsize(TextUtils.TruncateAt.END);
        tvStatus.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
        LinearLayout.LayoutParams tvLp = new LinearLayout.LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f);
        tvLp.setMargins(Math.round(dp(8)), 0, Math.round(dp(8)), 0);
        row.addView(tvStatus, tvLp);

        btnClose = new ImageButton(ctx);
        btnClose.setImageResource(R.drawable.ic_close);
        btnClose.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        int closePad = Math.round(dp(6));
        btnClose.setPadding(closePad, closePad, closePad, closePad);
        btnClose.setStateListAnimator(null);
        btnClose.setContentDescription("بستن");
        LinearLayout.LayoutParams closeLp = new LinearLayout.LayoutParams(Math.round(dp(28)), Math.round(dp(28)));
        row.addView(btnClose, closeLp);

        applyStyle(true, Typeface.DEFAULT);
    }

    public void applyStyle(boolean dark, Typeface tf) {
        this.isDark = dark;
        tvStatus.setTextColor(dark ? Color.parseColor("#F5F8FF") : Color.parseColor("#121726"));
        if (tf != null) tvStatus.setTypeface(tf);
        ivMic.setColorFilter(dark ? Color.WHITE : Color.parseColor("#0A4A7A"));

        GradientDrawable closeBg = new GradientDrawable();
        closeBg.setShape(GradientDrawable.OVAL);
        closeBg.setColor(dark ? Color.parseColor("#2BFFFFFF") : Color.parseColor("#1A000000"));
        btnClose.setBackground(closeBg);
        btnClose.setColorFilter(dark ? Color.parseColor("#E6FFFFFF") : Color.parseColor("#CC1C1C1E"));
        invalidate();
    }

    public void setStatusText(String text) {
        if (tvStatus != null) {
            tvStatus.setText(text);
        }
    }

    public void setOnCloseClickListener(OnClickListener l) {
        if (btnClose != null) btnClose.setOnClickListener(l);
    }

    public void setOnMicTapListener(OnClickListener l) {
        if (ivMic != null) ivMic.setOnClickListener(l);
        if (tvStatus != null) tvStatus.setOnClickListener(l);
    }

    public void setVoiceLevel(float rmsdB) {
        float norm = (rmsdB + 2f) / 12f;
        if (norm < 0f) norm = 0f;
        if (norm > 1f) norm = 1f;
        this.targetRms = norm;
    }

    public void startGlowAnimation() {
        stopGlowAnimation();
        smoothRms = 0.15f;
        targetRms = 0.15f;

        rippleProgress = 0f;
        rippleAnim = ValueAnimator.ofFloat(0f, 1f);
        rippleAnim.setDuration(520);
        rippleAnim.addUpdateListener(a -> {
            rippleProgress = (float) a.getAnimatedValue();
            invalidate();
        });
        rippleAnim.start();

        breatheAnim = ValueAnimator.ofFloat(0f, (float) (Math.PI * 2.0));
        breatheAnim.setDuration(1800);
        breatheAnim.setRepeatCount(ValueAnimator.INFINITE);
        breatheAnim.setInterpolator(new LinearInterpolator());
        breatheAnim.addUpdateListener(a -> {
            breathePhase = (float) a.getAnimatedValue();
            smoothRms += (targetRms - smoothRms) * 0.22f;
            targetRms *= 0.94f;
            invalidate();
        });
        breatheAnim.start();
    }

    public void stopGlowAnimation() {
        if (breatheAnim != null) {
            breatheAnim.cancel();
            breatheAnim = null;
        }
        if (rippleAnim != null) {
            rippleAnim.cancel();
            rippleAnim = null;
        }
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        stopGlowAnimation();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) return;

        float r = h / 2f;
        float inset = dp(1f);
        pillRect.set(inset, inset, w - inset, h - inset);

        bgPaint.setColor(isDark ? Color.parseColor("#DE121622") : Color.parseColor("#EDF2F7FF"));
        canvas.drawRoundRect(pillRect, r, r, bgPaint);

        int save = canvas.save();
        android.graphics.Path clip = new android.graphics.Path();
        clip.addRoundRect(pillRect, r, r, android.graphics.Path.Direction.CW);
        canvas.clipPath(clip);

        float micCx = dp(25f);
        float micCy = h / 2f;
        float breathe = (float) (0.5 + 0.5 * Math.sin(breathePhase));
        float energy = Math.min(1f, 0.25f + breathe * 0.25f + smoothRms * 0.75f);

        float wideRadius = dp(64f) + dp(34f) * energy;
        int c0 = Color.argb(Math.round((isDark ? 165 : 120) * (0.65f + 0.35f * energy)), 0, 224, 255);
        int c1 = Color.argb(Math.round((isDark ? 115 : 80) * (0.65f + 0.35f * energy)), 48, 128, 255);
        int c2 = Color.argb(Math.round((isDark ? 65 : 42) * (0.65f + 0.35f * energy)), 142, 76, 255);
        auraPaint.setShader(new RadialGradient(
                micCx, micCy, Math.max(1f, wideRadius),
                new int[]{c0, c1, c2, Color.TRANSPARENT},
                new float[]{0f, 0.35f, 0.68f, 1f},
                Shader.TileMode.CLAMP
        ));
        canvas.drawCircle(micCx, micCy, wideRadius, auraPaint);

        float orbRadius = dp(18f) + dp(8f) * energy;
        auraPaint.setShader(new RadialGradient(
                micCx, micCy, Math.max(1f, orbRadius),
                new int[]{
                        Color.argb(isDark ? 210 : 175, 86, 240, 255),
                        Color.argb(isDark ? 110 : 80, 42, 145, 255),
                        Color.TRANSPARENT
                },
                new float[]{0f, 0.55f, 1f},
                Shader.TileMode.CLAMP
        ));
        canvas.drawCircle(micCx, micCy, orbRadius, auraPaint);

        bottomGlowPaint.setShader(new LinearGradient(
                0f, h - dp(4f), w, h - dp(4f),
                new int[]{
                        Color.argb(isDark ? 150 : 110, 0, 229, 255),
                        Color.argb(isDark ? 120 : 85, 64, 140, 255),
                        Color.argb(isDark ? 95 : 65, 160, 88, 255),
                        Color.argb(isDark ? 30 : 20, 160, 88, 255)
                },
                new float[]{0f, 0.30f, 0.65f, 1f},
                Shader.TileMode.CLAMP
        ));
        canvas.drawRect(0f, h - dp(2.4f), w, h, bottomGlowPaint);

        if (rippleProgress < 1f) {
            float ripR = dp(14f) + rippleProgress * (w * 0.55f);
            int ripAlpha = Math.round((1f - rippleProgress) * (isDark ? 120 : 90));
            ripplePaint.setShader(new RadialGradient(
                    micCx, micCy, Math.max(1f, ripR),
                    new int[]{Color.TRANSPARENT, Color.argb(ripAlpha, 64, 224, 255), Color.TRANSPARENT},
                    new float[]{0.6f, 0.85f, 1f},
                    Shader.TileMode.CLAMP
            ));
            canvas.drawCircle(micCx, micCy, ripR, ripplePaint);
        }

        canvas.restoreToCount(save);

        borderPaint.setShader(new LinearGradient(
                0f, 0f, w, h,
                new int[]{
                        Color.argb(isDark ? 130 : 95, 70, 220, 255),
                        Color.argb(isDark ? 55 : 40, 255, 255, 255),
                        Color.argb(isDark ? 75 : 55, 155, 110, 255)
                },
                new float[]{0f, 0.5f, 1f},
                Shader.TileMode.CLAMP
        ));
        canvas.drawRoundRect(pillRect, r, r, borderPaint);
    }
}
""",

    "src/com/ios27/liquidkeyboard/VoiceInputActivity.java": """package com.ios27.liquidkeyboard;

import android.Manifest;
import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.speech.RecognizerIntent;
import android.widget.Toast;

import java.util.ArrayList;

public class VoiceInputActivity extends Activity {

    private static final int REQ_VOICE = 2026;
    private static final int REQ_MIC_PERM = 2027;
    private String lang = "fa-IR";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Intent in = getIntent();
        lang = in != null && in.getStringExtra("lang") != null ? in.getStringExtra("lang") : "fa-IR";
        String mode = in != null ? in.getStringExtra("mode") : "dialog_fallback";

        if ("request_permission".equals(mode)) {
            if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                IOS27InputMethodService.onMicPermissionGranted();
                finishQuietly();
            } else {
                requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, REQ_MIC_PERM);
            }
            return;
        }
        launchSystemVoiceDialog();
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQ_MIC_PERM) {
            if (grantResults != null && grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                IOS27InputMethodService.onMicPermissionGranted();
                finishQuietly();
            } else {
                launchSystemVoiceDialog();
            }
        }
    }

    private void launchSystemVoiceDialog() {
        Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, lang);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, lang);
        intent.putExtra(RecognizerIntent.EXTRA_ONLY_RETURN_LANGUAGE_PREFERENCE, false);
        intent.putExtra(RecognizerIntent.EXTRA_PROMPT, lang.startsWith("fa") ? "حالا صحبت کنید..." : "Speak Now...");
        try {
            startActivityForResult(intent, REQ_VOICE);
        } catch (ActivityNotFoundException e) {
            Toast.makeText(this, "سرویس تایپ صوتی گوگل روی گوشی نصب یا فعال نیست", Toast.LENGTH_LONG).show();
            finishQuietly();
        } catch (Throwable t) {
            finishQuietly();
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_VOICE && resultCode == RESULT_OK && data != null) {
            ArrayList<String> results = data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
            if (results != null && !results.isEmpty()) {
                String text = results.get(0);
                if (text != null && !text.trim().isEmpty()) {
                    IOS27InputMethodService.deliverVoiceResult(text.trim());
                }
            }
        }
        finishQuietly();
    }

    private void finishQuietly() {
        finish();
        overridePendingTransition(0, 0);
    }
}
""",

    "src/com/ios27/liquidkeyboard/KeyLightContainer.java": """package com.ios27.liquidkeyboard;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.SweepGradient;
import android.os.SystemClock;
import android.util.AttributeSet;
import android.widget.LinearLayout;

import java.util.ArrayList;
import java.util.List;

/**
 * Dual-layer GPU-accelerated graphical effect engine for i keyboard:
 * - onDraw(): volumetric light, shockwaves, frost aura & neon bloom BEHIND keys
 * - dispatchDraw(): key-surface Ice Frost shell/icicles, key-surface Glass Shatter
 *   fractures & 3D shards, neon key-border tubes, iridescent prism rims, and lens flares ON TOP of keys.
 */
public class KeyLightContainer extends LinearLayout {
    private static class LightBurst {
        float x, y;
        float left, top, right, bottom, cornerR;
        long startMs;
        int color;
        String type;
        float seed;
        boolean underOnly;
    }

    private final List<LightBurst> activeBursts = new ArrayList<>();
    private final Paint fxPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path fxPath = new Path();
    private final RectF tmpRect = new RectF();
    private final Matrix sweepMatrix = new Matrix();

    public KeyLightContainer(Context context) {
        super(context);
        init();
    }

    public KeyLightContainer(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public KeyLightContainer(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    private void init() {
        setWillNotDraw(false);
        setClipChildren(false);
        setClipToPadding(false);
    }

    public void triggerKeyLightEffect(float left, float top, float right, float bottom, float cornerR, int accentColor, String effectType, boolean underOnly) {
        if (effectType == null || "none".equals(effectType)) return;
        LightBurst b = new LightBurst();
        b.left = left;
        b.top = top;
        b.right = right;
        b.bottom = bottom;
        b.x = (left + right) * 0.5f;
        b.y = (top + bottom) * 0.5f;
        float maxR = Math.min(Math.max(1f, right - left), Math.max(1f, bottom - top)) * 0.5f;
        b.cornerR = Math.min(maxR, Math.max(dp(4f), cornerR));
        b.startMs = SystemClock.uptimeMillis();
        b.color = accentColor;
        b.type = effectType;
        b.seed = (float) (Math.random() * Math.PI * 2.0);
        b.underOnly = underOnly;
        if (activeBursts.size() > 14) activeBursts.remove(0);
        activeBursts.add(b);
        postInvalidateOnAnimation();
    }

    private float getDuration(String type) {
        if ("ice".equals(type)) return 760f;
        if ("shatter".equals(type)) return 700f;
        if ("rainbow".equals(type)) return 560f;
        if ("sparks".equals(type)) return 520f;
        return 480f;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (activeBursts.isEmpty()) return;

        long now = SystemClock.uptimeMillis();
        for (int i = activeBursts.size() - 1; i >= 0; i--) {
            LightBurst lb = activeBursts.get(i);
            float p = (now - lb.startMs) / getDuration(lb.type);
            if (p >= 1f) {
                activeBursts.remove(i);
                continue;
            }
            drawBackgroundLayer(canvas, lb, p);
            if (lb.underOnly) {
                drawForegroundLayer(canvas, lb, p);
            }
        }
    }

    @Override
    protected void dispatchDraw(Canvas canvas) {
        super.dispatchDraw(canvas);
        if (activeBursts.isEmpty()) return;

        long now = SystemClock.uptimeMillis();
        boolean anyAlive = false;
        for (int i = activeBursts.size() - 1; i >= 0; i--) {
            LightBurst lb = activeBursts.get(i);
            float p = (now - lb.startMs) / getDuration(lb.type);
            if (p >= 1f) {
                activeBursts.remove(i);
                continue;
            }
            anyAlive = true;
            if (!lb.underOnly) {
                drawForegroundLayer(canvas, lb, p);
            }
        }
        if (anyAlive) {
            postInvalidateOnAnimation();
        }
    }

    private void drawBackgroundLayer(Canvas canvas, LightBurst lb, float p) {
        float ease = 1f - (1f - p) * (1f - p);
        float ease3 = 1f - (1f - p) * (1f - p) * (1f - p);
        float fade = (1f - p) * (1f - p * 0.25f);
        int cr = Color.red(lb.color), cg = Color.green(lb.color), cb = Color.blue(lb.color);
        int br = Math.min(255, cr + 90), bg = Math.min(255, cg + 90), bb = Math.min(255, cb + 90);

        if ("ripple".equals(lb.type)) {
            float rad = dp(18f) + dp(56f) * ease3;
            fxPaint.setStyle(Paint.Style.FILL);
            fxPaint.setShader(new RadialGradient(
                    lb.x, lb.y, Math.max(1f, rad),
                    new int[]{
                            Color.argb(Math.round(170 * fade), br, bg, bb),
                            Color.argb(Math.round(105 * fade), cr, cg, cb),
                            Color.TRANSPARENT
                    },
                    new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP));
            canvas.drawCircle(lb.x, lb.y, rad, fxPaint);
            fxPaint.setShader(null);

            // Chromatic RGB split liquid shockwave rings
            fxPaint.setStyle(Paint.Style.STROKE);
            fxPaint.setStrokeWidth(dp(2.6f) * fade + dp(0.7f));
            fxPaint.setColor(Color.argb(Math.round(180 * fade), 0, 235, 255));
            canvas.drawCircle(lb.x, lb.y, rad * 1.04f, fxPaint);

            fxPaint.setStrokeWidth(dp(3.4f) * fade + dp(0.8f));
            fxPaint.setColor(Color.argb(Math.round(235 * fade), br, bg, bb));
            canvas.drawCircle(lb.x, lb.y, rad, fxPaint);

            fxPaint.setStrokeWidth(dp(2.0f) * fade + dp(0.6f));
            fxPaint.setColor(Color.argb(Math.round(155 * fade), 255, 80, 210));
            canvas.drawCircle(lb.x, lb.y, rad * 0.94f, fxPaint);
        } else if ("glow".equals(lb.type)) {
            float rad = dp(30f) + dp(44f) * ease;
            fxPaint.setStyle(Paint.Style.FILL);
            fxPaint.setShader(new RadialGradient(
                    lb.x, lb.y, Math.max(1f, rad),
                    new int[]{
                            Color.argb(Math.round(245 * fade), Math.min(255, cr + 120), Math.min(255, cg + 120), Math.min(255, cb + 120)),
                            Color.argb(Math.round(195 * fade), cr, cg, cb),
                            Color.argb(Math.round(90 * fade), cr, cg, cb),
                            Color.TRANSPARENT
                    },
                    new float[]{0f, 0.36f, 0.72f, 1f}, Shader.TileMode.CLAMP));
            canvas.drawCircle(lb.x, lb.y, rad, fxPaint);
            fxPaint.setShader(null);

            // Soft drifting bokeh orbs behind adjacent keys
            for (int k = 0; k < 6; k++) {
                double a = lb.seed + k * (Math.PI * 2.0 / 6.0) + p * 0.4;
                float d = dp(20f) + dp(34f) * ease3;
                float ox = lb.x + (float) (Math.cos(a) * d);
                float oy = lb.y + (float) (Math.sin(a) * d);
                float or = dp(5.5f + (k % 3) * 2.2f) * (1f - 0.3f * p);
                fxPaint.setColor(Color.argb(Math.round(110 * fade), br, bg, bb));
                canvas.drawCircle(ox, oy, or, fxPaint);
            }
        } else if ("rainbow".equals(lb.type)) {
            float rad = dp(22f) + dp(52f) * ease3;
            fxPaint.setStyle(Paint.Style.FILL);
            fxPaint.setShader(new RadialGradient(
                    lb.x, lb.y, Math.max(1f, rad),
                    new int[]{
                            Color.argb(Math.round(215 * fade), 0, 240, 255),
                            Color.argb(Math.round(185 * fade), 140, 88, 255),
                            Color.argb(Math.round(160 * fade), 255, 50, 155),
                            Color.argb(Math.round(120 * fade), 255, 200, 0),
                            Color.TRANSPARENT
                    },
                    new float[]{0f, 0.32f, 0.60f, 0.82f, 1f}, Shader.TileMode.CLAMP));
            canvas.drawCircle(lb.x, lb.y, rad, fxPaint);
            fxPaint.setShader(null);
        } else if ("ice".equals(lb.type)) {
            float freezeGrow = Math.min(1f, p / 0.22f);
            freezeGrow = 1f - (1f - freezeGrow) * (1f - freezeGrow) * (1f - freezeGrow);
            float iceAlpha = (p < 0.58f) ? 1f : Math.max(0f, 1f - (p - 0.58f) / 0.42f);
            iceAlpha = iceAlpha * iceAlpha;

            // Sub-zero arctic mist aura radiating behind the frozen key
            float frostR = dp(28f) + dp(38f) * freezeGrow + dp(8f) * p;
            fxPaint.setStyle(Paint.Style.FILL);
            fxPaint.setShader(new RadialGradient(
                    lb.x, lb.y, Math.max(1f, frostR),
                    new int[]{
                            Color.argb(Math.round(215 * iceAlpha), 220, 250, 255),
                            Color.argb(Math.round(170 * iceAlpha), 90, 224, 255),
                            Color.argb(Math.round(95 * iceAlpha), 10, 145, 255),
                            Color.TRANSPARENT
                    },
                    new float[]{0f, 0.38f, 0.74f, 1f}, Shader.TileMode.CLAMP));
            canvas.drawCircle(lb.x, lb.y, frostR, fxPaint);
            fxPaint.setShader(null);
        } else if ("shatter".equals(lb.type)) {
            if (p < 0.32f) {
                float fP = 1f - p / 0.32f;
                float fRad = dp(22f) + dp(42f) * (1f - fP);
                fxPaint.setStyle(Paint.Style.FILL);
                fxPaint.setShader(new RadialGradient(
                        lb.x, lb.y, Math.max(1f, fRad),
                        new int[]{
                                Color.argb(Math.round(220 * fP), 240, 252, 255),
                                Color.argb(Math.round(130 * fP), br, bg, bb),
                                Color.TRANSPARENT
                        },
                        new float[]{0f, 0.45f, 1f}, Shader.TileMode.CLAMP));
                canvas.drawCircle(lb.x, lb.y, fRad, fxPaint);
                fxPaint.setShader(null);
            }
        }
    }

    private void drawForegroundLayer(Canvas canvas, LightBurst lb, float p) {
        float ease = 1f - (1f - p) * (1f - p);
        float ease3 = 1f - (1f - p) * (1f - p) * (1f - p);
        float fade = (1f - p) * (1f - p * 0.2f);
        int cr = Color.red(lb.color), cg = Color.green(lb.color), cb = Color.blue(lb.color);
        int br = Math.min(255, cr + 95), bg = Math.min(255, cg + 95), bb = Math.min(255, cb + 95);
        float kw = Math.max(dp(24f), lb.right - lb.left);
        float kh = Math.max(dp(24f), lb.bottom - lb.top);

        if ("ice".equals(lb.type)) {
            // === KEY FREEZES SOLID WITH REALISTIC FROST SHELL, CRYSTALS, SHEEN & ICICLES ===
            float freezeGrow = Math.min(1f, p / 0.22f);
            freezeGrow = 1f - (1f - freezeGrow) * (1f - freezeGrow) * (1f - freezeGrow);
            float iceAlpha = (p < 0.56f) ? 1f : Math.max(0f, 1f - (p - 0.56f) / 0.44f);
            iceAlpha = iceAlpha * iceAlpha;
            float shimmer = 0.88f + 0.12f * (float) Math.sin(p * Math.PI * 8.0);

            tmpRect.set(lb.left - dp(1.5f), lb.top - dp(1.5f), lb.right + dp(1.5f), lb.bottom + dp(1.5f));
            float r = lb.cornerR;

            canvas.save();
            fxPath.reset();
            fxPath.addRoundRect(tmpRect, r, r, Path.Direction.CW);
            canvas.clipPath(fxPath);

            // 1. Translucent frosted ice glaze coating the key face
            fxPaint.setStyle(Paint.Style.FILL);
            fxPaint.setShader(new LinearGradient(
                    tmpRect.left, tmpRect.top, tmpRect.right, tmpRect.bottom,
                    new int[]{
                            Color.argb(Math.round(195 * iceAlpha * freezeGrow), 232, 252, 255),
                            Color.argb(Math.round(130 * iceAlpha * freezeGrow), 115, 226, 255),
                            Color.argb(Math.round(175 * iceAlpha * freezeGrow), 196, 244, 255)
                    },
                    new float[]{0f, 0.52f, 1f}, Shader.TileMode.CLAMP));
            canvas.drawRoundRect(tmpRect, r, r, fxPaint);
            fxPaint.setShader(null);

            // 2. Crawling crystalline frost dendrites inside the key surface
            fxPaint.setStyle(Paint.Style.STROKE);
            fxPaint.setStrokeCap(Paint.Cap.ROUND);
            float maxArm = Math.max(kw, kh) * 0.62f * freezeGrow;
            for (int k = 0; k < 6; k++) {
                double ang = lb.seed * 0.25 + k * (Math.PI / 3.0);
                float cA = (float) Math.cos(ang), sA = (float) Math.sin(ang);
                fxPaint.setStrokeWidth(dp(1.6f));
                fxPaint.setColor(Color.argb(Math.round(230 * iceAlpha * shimmer), 245, 254, 255));
                canvas.drawLine(lb.x, lb.y, lb.x + cA * maxArm, lb.y + sA * maxArm, fxPaint);

                fxPaint.setStrokeWidth(dp(1.05f));
                fxPaint.setColor(Color.argb(Math.round(195 * iceAlpha), 175, 242, 255));
                for (int tier = 1; tier <= 2; tier++) {
                    float d0 = maxArm * (tier == 1 ? 0.42f : 0.70f);
                    float nl = maxArm * (tier == 1 ? 0.34f : 0.24f);
                    float bx = lb.x + cA * d0, by = lb.y + sA * d0;
                    canvas.drawLine(bx, by, bx + (float) Math.cos(ang + 0.9) * nl, by + (float) Math.sin(ang + 0.9) * nl, fxPaint);
                    canvas.drawLine(bx, by, bx + (float) Math.cos(ang - 0.9) * nl, by + (float) Math.sin(ang - 0.9) * nl, fxPaint);
                }
            }

            // 3. Diagonal specular ice-sheen glint sweeping across the frozen key
            float sheenX = tmpRect.left - kw * 0.5f + (kw * 2.0f) * Math.min(1f, p * 1.65f);
            fxPaint.setStyle(Paint.Style.FILL);
            fxPaint.setShader(new LinearGradient(
                    sheenX - dp(12f), tmpRect.top, sheenX + dp(12f), tmpRect.bottom,
                    new int[]{Color.TRANSPARENT, Color.argb(Math.round(180 * iceAlpha), 255, 255, 255), Color.TRANSPARENT},
                    new float[]{0f, 0.5f, 1f}, Shader.TileMode.CLAMP));
            canvas.drawRect(tmpRect, fxPaint);
            fxPaint.setShader(null);
            canvas.restore();

            // 4. Crisp crystalline ice bevel border around the frozen key
            fxPaint.setStyle(Paint.Style.STROKE);
            fxPaint.setStrokeWidth(dp(2.6f));
            fxPaint.setColor(Color.argb(Math.round(240 * iceAlpha * freezeGrow), 225, 252, 255));
            canvas.drawRoundRect(tmpRect, r, r, fxPaint);

            fxPaint.setStrokeWidth(dp(1.1f));
            fxPaint.setColor(Color.argb(Math.round(215 * iceAlpha * freezeGrow), 90, 224, 255));
            tmpRect.inset(-dp(1.5f), -dp(1.5f));
            canvas.drawRoundRect(tmpRect, r + dp(1.5f), r + dp(1.5f), fxPaint);

            // 5. Mini hanging crystalline icicles along bottom edge of the frozen key!
            int icicleCount = Math.max(3, Math.min(7, Math.round(kw / dp(11f))));
            float icicleMelt = (p < 0.6f) ? freezeGrow : Math.max(0f, 1f - (p - 0.6f) / 0.4f);
            for (int k = 0; k < icicleCount; k++) {
                float frac = (k + 0.5f) / (float) icicleCount;
                float ix = lb.left + kw * (0.14f + 0.72f * frac);
                float iy = lb.bottom + dp(0.5f);
                float ih = dp(5.5f + ((k * 7 + 3) % 4) * 2.4f) * icicleMelt;
                float iw = dp(2.3f + (k % 2) * 0.8f);
                fxPath.reset();
                fxPath.moveTo(ix - iw, iy);
                fxPath.lineTo(ix + iw, iy);
                fxPath.lineTo(ix, iy + ih);
                fxPath.close();
                fxPaint.setStyle(Paint.Style.FILL);
                fxPaint.setColor(Color.argb(Math.round(215 * iceAlpha), 210, 248, 255));
                canvas.drawPath(fxPath, fxPaint);
                fxPaint.setStyle(Paint.Style.STROKE);
                fxPaint.setStrokeWidth(dp(0.8f));
                fxPaint.setColor(Color.argb(Math.round(245 * iceAlpha), 255, 255, 255));
                canvas.drawPath(fxPath, fxPaint);
            }

            // 6. Floating frost crystal sparkles around the frozen key
            fxPaint.setStyle(Paint.Style.FILL);
            for (int k = 0; k < 8; k++) {
                double a = lb.seed + k * (Math.PI * 2.0 / 8.0);
                float dist = Math.max(kw, kh) * 0.55f + dp(16f) * ease;
                float px = lb.x + (float) Math.cos(a) * dist;
                float py = lb.y + (float) Math.sin(a) * dist;
                float pr = dp(2.1f) * iceAlpha * shimmer;
                fxPaint.setColor(Color.argb(Math.round(240 * iceAlpha), 240, 254, 255));
                canvas.drawCircle(px, py, pr, fxPaint);
            }

        } else if ("shatter".equals(lb.type)) {
            // === THE KEY ITSELF SHATTERS INTO 20 3D-LIKE FLYING GLASS SHARDS + SPIDERWEB CRACKS ===
            float crackFade = Math.max(0f, 1f - p / 0.42f);
            float shardFade = (p < 0.62f) ? 1f : Math.max(0f, 1f - (p - 0.62f) / 0.38f);

            // 1. Spiderweb fracture lines right across the key face on impact
            if (crackFade > 0.01f) {
                float crackGrow = Math.min(1f, p / 0.11f);
                fxPaint.setStyle(Paint.Style.STROKE);
                fxPaint.setStrokeCap(Paint.Cap.ROUND);
                fxPaint.setStrokeJoin(Paint.Join.MITER);
                int cracks = 9;
                float maxR = Math.max(kw, kh) * 0.72f * crackGrow;
                float[] mxArr = new float[cracks];
                float[] myArr = new float[cracks];
                for (int k = 0; k < cracks; k++) {
                    double baseA = lb.seed + k * (Math.PI * 2.0 / cracks) + ((k % 2 == 0) ? 0.08 : -0.09);
                    float midD = maxR * (0.44f + 0.12f * (k % 3));
                    double kinkA = baseA + ((k % 2 == 0) ? 0.18 : -0.17);
                    float mx = lb.x + (float) Math.cos(baseA) * midD;
                    float my = lb.y + (float) Math.sin(baseA) * midD;
                    float ex = lb.x + (float) Math.cos(kinkA) * maxR * (0.85f + 0.22f * (k % 2));
                    float ey = lb.y + (float) Math.sin(kinkA) * maxR * (0.85f + 0.22f * (k % 2));
                    fxPath.reset();
                    fxPath.moveTo(lb.x, lb.y);
                    fxPath.lineTo(mx, my);
                    fxPath.lineTo(ex, ey);
                    // Glow crack
                    fxPaint.setStrokeWidth(dp(2.8f));
                    fxPaint.setColor(Color.argb(Math.round(130 * crackFade), br, bg, bb));
                    canvas.drawPath(fxPath, fxPaint);
                    // Sharp white fracture line
                    fxPaint.setStrokeWidth(dp(1.25f));
                    fxPaint.setColor(Color.argb(Math.round(250 * crackFade), 255, 255, 255));
                    canvas.drawPath(fxPath, fxPaint);
                    mxArr[k] = mx;
                    myArr[k] = my;
                }
                fxPaint.setStrokeWidth(dp(1.0f));
                fxPaint.setColor(Color.argb(Math.round(190 * crackFade), 225, 248, 255));
                for (int k = 0; k < cracks; k++) {
                    int next = (k + 1) % cracks;
                    canvas.drawLine(mxArr[k], myArr[k], mxArr[next], myArr[next], fxPaint);
                }
            }

            // 2. 20 Glossy 3D-like Glass Shards spawning directly from inside the key's rectangle and exploding outward!
            int shards = 20;
            for (int k = 0; k < shards; k++) {
                // Deterministic origin inside the key rectangle so the key visibly breaks apart!
                float oxFrac = (((k * 29 + 7) % 10) / 10f) - 0.5f;
                float oyFrac = (((k * 43 + 3) % 10) / 10f) - 0.5f;
                float startX = lb.x + oxFrac * kw * 0.85f;
                float startY = lb.y + oyFrac * kh * 0.85f;

                double ang = Math.atan2(startY - lb.y, startX - lb.x) + 0.22 * Math.sin(lb.seed + k * 1.7);
                float speed = 0.58f + 0.65f * ((k * 37 % 11) / 11f);
                float dist = dp(52f) * ease3 * speed;
                float sx = startX + (float) Math.cos(ang) * dist;
                float sy = startY + (float) Math.sin(ang) * dist + dp(26f) * p * p;

                float sz = (1f - 0.30f * p) * dp(5.8f + (k % 4) * 2.4f);
                float rot = (float) (ang + (k % 2 == 0 ? 1 : -1) * p * (3.2 + (k % 3) * 1.1));
                float glint = 0.68f + 0.32f * (float) Math.abs(Math.cos(rot * 1.8f));

                float c0 = (float) Math.cos(rot), s0 = (float) Math.sin(rot);
                float c1 = (float) Math.cos(rot + 1.95), s1 = (float) Math.sin(rot + 1.95);
                float c2 = (float) Math.cos(rot + 3.65), s2 = (float) Math.sin(rot + 3.65);
                float c3 = (float) Math.cos(rot + 5.15), s3 = (float) Math.sin(rot + 5.15);

                // Drop shadow for 3D lifted glass feel
                fxPath.reset();
                fxPath.moveTo(sx + c0 * sz * 1.35f, sy + dp(2.2f) + s0 * sz * 1.35f);
                fxPath.lineTo(sx + c1 * sz * 0.90f, sy + dp(2.2f) + s1 * sz * 0.90f);
                fxPath.lineTo(sx + c2 * sz * 1.10f, sy + dp(2.2f) + s2 * sz * 1.10f);
                if (k % 3 == 0) fxPath.lineTo(sx + c3 * sz * 0.78f, sy + dp(2.2f) + s3 * sz * 0.78f);
                fxPath.close();
                fxPaint.setStyle(Paint.Style.FILL);
                fxPaint.setColor(Color.argb(Math.round(75 * shardFade), 0, 0, 0));
                canvas.drawPath(fxPath, fxPaint);

                // Main shard polygon
                fxPath.reset();
                fxPath.moveTo(sx + c0 * sz * 1.35f, sy + s0 * sz * 1.35f);
                fxPath.lineTo(sx + c1 * sz * 0.90f, sy + s1 * sz * 0.90f);
                fxPath.lineTo(sx + c2 * sz * 1.10f, sy + s2 * sz * 1.10f);
                if (k % 3 == 0) fxPath.lineTo(sx + c3 * sz * 0.78f, sy + s3 * sz * 0.78f);
                fxPath.close();

                // Refractive glass fill
                fxPaint.setStyle(Paint.Style.FILL);
                fxPaint.setColor(Color.argb(Math.round(195 * shardFade * glint),
                        Math.min(255, 205 + cr / 5), Math.min(255, 238 + cg / 10), 255));
                canvas.drawPath(fxPath, fxPaint);

                // Razor-sharp specular highlight edge
                fxPaint.setStyle(Paint.Style.STROKE);
                fxPaint.setStrokeWidth(dp(1.2f));
                fxPaint.setColor(Color.argb(Math.round(252 * shardFade * glint), 255, 255, 255));
                canvas.drawPath(fxPath, fxPaint);
            }

            // 3. Tiny glittering glass dust sparks
            fxPaint.setStyle(Paint.Style.FILL);
            for (int k = 0; k < 12; k++) {
                double a = lb.seed * 2.1 + k * (Math.PI * 2.0 / 12.0);
                float d = dp(16f) + dp(54f) * ease3 * (0.7f + 0.35f * (k % 3) / 2f);
                float px = lb.x + (float) Math.cos(a) * d;
                float py = lb.y + (float) Math.sin(a) * d + dp(12f) * p * p;
                fxPaint.setColor(Color.argb(Math.round(235 * shardFade), 245, 253, 255));
                canvas.drawCircle(px, py, dp(1.6f) * shardFade + dp(0.4f), fxPaint);
            }

        } else if ("glow".equals(lb.type)) {
            // === VOLUMETRIC NEON PERIMETER TUBE HUGGING THE KEY ===
            tmpRect.set(lb.left, lb.top, lb.right, lb.bottom);
            fxPaint.setStyle(Paint.Style.STROKE);
            fxPaint.setStrokeWidth(dp(5.5f) * fade + dp(1.0f));
            fxPaint.setColor(Color.argb(Math.round(125 * fade), cr, cg, cb));
            canvas.drawRoundRect(tmpRect, lb.cornerR, lb.cornerR, fxPaint);

            fxPaint.setStrokeWidth(dp(2.0f) * fade + dp(0.5f));
            fxPaint.setColor(Color.argb(Math.round(245 * fade), Math.min(255, cr + 120), Math.min(255, cg + 120), Math.min(255, cb + 120)));
            canvas.drawRoundRect(tmpRect, lb.cornerR, lb.cornerR, fxPaint);

        } else if ("ripple".equals(lb.type)) {
            // === KEY SURFACE SPECULAR FLASH + LIQUID RIM ===
            if (p < 0.45f) {
                float rFade = 1f - p / 0.45f;
                tmpRect.set(lb.left, lb.top, lb.right, lb.bottom);
                fxPaint.setStyle(Paint.Style.STROKE);
                fxPaint.setStrokeWidth(dp(2.2f) * rFade);
                fxPaint.setColor(Color.argb(Math.round(220 * rFade), br, bg, bb));
                canvas.drawRoundRect(tmpRect, lb.cornerR, lb.cornerR, fxPaint);
            }

        } else if ("sparks".equals(lb.type)) {
            // === 18 COMET-TAIL ELECTRIC/PLASMA SPARKS ===
            fxPaint.setStrokeCap(Paint.Cap.ROUND);
            int count = 18;
            for (int k = 0; k < count; k++) {
                double ang = lb.seed + k * (Math.PI * 2.0 / count) + 0.12 * Math.sin(k * 3.1);
                float sp = 0.65f + 0.48f * ((k * 23 % 9) / 9f);
                float dHead = dp(10f) + dp(56f) * ease3 * sp;
                float dTail = Math.max(dp(4f), dHead - dp(14f) * (1f - p * 0.6f));
                float hx = lb.x + (float) Math.cos(ang) * dHead;
                float hy = lb.y + (float) Math.sin(ang) * dHead + dp(14f) * p * p;
                float tx = lb.x + (float) Math.cos(ang) * dTail;
                float ty = lb.y + (float) Math.sin(ang) * dTail + dp(10f) * p * p;

                // Plasma trail
                fxPaint.setStyle(Paint.Style.STROKE);
                fxPaint.setStrokeWidth(dp(3.4f) * fade + dp(0.8f));
                fxPaint.setColor(Color.argb(Math.round(150 * fade), cr, cg, cb));
                canvas.drawLine(tx, ty, hx, hy, fxPaint);

                // Hot white core streak
                fxPaint.setStrokeWidth(dp(1.5f) * fade + dp(0.4f));
                fxPaint.setColor(Color.argb(Math.round(255 * fade), 255, 250, 235));
                canvas.drawLine(tx + (hx - tx) * 0.35f, ty + (hy - ty) * 0.35f, hx, hy, fxPaint);

                // Glowing spark head
                fxPaint.setStyle(Paint.Style.FILL);
                fxPaint.setColor(Color.argb(Math.round(255 * fade), 255, 255, 255));
                canvas.drawCircle(hx, hy, dp(2.0f) * fade + dp(0.5f), fxPaint);
            }

        } else if ("starburst".equals(lb.type)) {
            // === CINEMATIC ANAMORPHIC LENS FLARE + DIAMOND NOVA ===
            float flareW = dp(32f) + dp(54f) * ease3;
            float flareH = dp(2.8f) * fade + dp(0.6f);
            // Horizontal anamorphic flare blade
            fxPaint.setStyle(Paint.Style.FILL);
            fxPaint.setShader(new LinearGradient(
                    lb.x - flareW, lb.y, lb.x + flareW, lb.y,
                    new int[]{Color.TRANSPARENT, Color.argb(Math.round(215 * fade), br, bg, bb), Color.argb(Math.round(255 * fade), 255, 255, 255), Color.argb(Math.round(215 * fade), br, bg, bb), Color.TRANSPARENT},
                    new float[]{0f, 0.34f, 0.5f, 0.66f, 1f}, Shader.TileMode.CLAMP));
            tmpRect.set(lb.x - flareW, lb.y - flareH, lb.x + flareW, lb.y + flareH);
            canvas.drawRoundRect(tmpRect, flareH, flareH, fxPaint);
            fxPaint.setShader(null);

            // Vertical lens flare blade
            float vLen = flareW * 0.62f;
            fxPaint.setShader(new LinearGradient(
                    lb.x, lb.y - vLen, lb.x, lb.y + vLen,
                    new int[]{Color.TRANSPARENT, Color.argb(Math.round(200 * fade), br, bg, bb), Color.argb(Math.round(250 * fade), 255, 255, 255), Color.argb(Math.round(200 * fade), br, bg, bb), Color.TRANSPARENT},
                    new float[]{0f, 0.34f, 0.5f, 0.66f, 1f}, Shader.TileMode.CLAMP));
            tmpRect.set(lb.x - flareH * 0.85f, lb.y - vLen, lb.x + flareH * 0.85f, lb.y + vLen);
            canvas.drawRoundRect(tmpRect, flareH, flareH, fxPaint);
            fxPaint.setShader(null);

            // 10 Tapered diamond star spikes
            fxPaint.setStyle(Paint.Style.STROKE);
            fxPaint.setStrokeCap(Paint.Cap.ROUND);
            fxPaint.setStrokeWidth(dp(2.2f) * fade + dp(0.5f));
            fxPaint.setColor(Color.argb(Math.round(235 * fade), 245, 252, 255));
            int rays = 10;
            float rIn = dp(7f) + dp(14f) * ease;
            float rOut = dp(20f) + dp(40f) * ease3;
            for (int k = 0; k < rays; k++) {
                double ang = lb.seed * 0.3 + k * (Math.PI * 2.0 / rays) + ease * 0.35;
                canvas.drawLine(
                        lb.x + (float) Math.cos(ang) * rIn, lb.y + (float) Math.sin(ang) * rIn,
                        lb.x + (float) Math.cos(ang) * rOut, lb.y + (float) Math.sin(ang) * rOut,
                        fxPaint);
            }

            // Blazing core
            float coreR = dp(10f) * fade + dp(2f);
            fxPaint.setStyle(Paint.Style.FILL);
            fxPaint.setShader(new RadialGradient(
                    lb.x, lb.y, Math.max(1f, coreR * 2.2f),
                    new int[]{Color.argb(Math.round(250 * fade), 255, 255, 255), Color.argb(Math.round(160 * fade), br, bg, bb), Color.TRANSPARENT},
                    new float[]{0f, 0.45f, 1f}, Shader.TileMode.CLAMP));
            canvas.drawCircle(lb.x, lb.y, coreR * 2.2f, fxPaint);
            fxPaint.setShader(null);

        } else if ("rainbow".equals(lb.type)) {
            // === SPINNING IRIDESCENT LIQUID-PRISM BORDER AROUND THE KEY ===
            tmpRect.set(lb.left, lb.top, lb.right, lb.bottom);
            SweepGradient sg = new SweepGradient(lb.x, lb.y,
                    new int[]{
                            Color.argb(Math.round(245 * fade), 0, 240, 255),
                            Color.argb(Math.round(245 * fade), 140, 90, 255),
                            Color.argb(Math.round(245 * fade), 255, 50, 155),
                            Color.argb(Math.round(245 * fade), 255, 200, 0),
                            Color.argb(Math.round(245 * fade), 48, 225, 130),
                            Color.argb(Math.round(245 * fade), 0, 240, 255)
                    }, null);
            sweepMatrix.setRotate(p * 320f, lb.x, lb.y);
            sg.setLocalMatrix(sweepMatrix);
            fxPaint.setStyle(Paint.Style.STROKE);
            fxPaint.setStrokeWidth(dp(3.0f) * fade + dp(0.9f));
            fxPaint.setShader(sg);
            canvas.drawRoundRect(tmpRect, lb.cornerR, lb.cornerR, fxPaint);
            fxPaint.setShader(null);
        }
    }

    private float dp(float v) {
        return v * getResources().getDisplayMetrics().density;
    }
}
""",

    "src/com/ios27/liquidkeyboard/SwipeOverlayLayout.java": """package com.ios27.liquidkeyboard;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.FrameLayout;

import java.util.ArrayList;
import java.util.List;

public class SwipeOverlayLayout extends FrameLayout {

    public interface OnSwipeWordListener {
        void onSwipeWord(String rawPath);
    }

    private boolean swipeEnabled = true;
    private int trailColor = Color.parseColor("#0A84FF");
    private OnSwipeWordListener listener;

    private final List<float[]> points = new ArrayList<>();
    private final StringBuilder swipedLetters = new StringBuilder();
    private final Paint glowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint corePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path drawPath = new Path();

    private float downX, downY;
    private int activePointerId = -1;
    private boolean multiTouchAborted = false;
    private String startLetter = null;
    private String lastLetter = null;
    private boolean isSwiping = false;
    private float trailAlpha = 1f;
    private View gapDelegatedKey = null;
    private final int[] gapParentLoc = new int[2];
    private final int[] gapChildLoc = new int[2];

    public SwipeOverlayLayout(Context context) {
        super(context);
        init();
    }

    public SwipeOverlayLayout(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    private void init() {
        setWillNotDraw(false);
        setMotionEventSplittingEnabled(true);
        glowPaint.setStyle(Paint.Style.STROKE);
        glowPaint.setStrokeCap(Paint.Cap.ROUND);
        glowPaint.setStrokeJoin(Paint.Join.ROUND);
        corePaint.setStyle(Paint.Style.STROKE);
        corePaint.setStrokeCap(Paint.Cap.ROUND);
        corePaint.setStrokeJoin(Paint.Join.ROUND);
    }

    public void setSwipeEnabled(boolean enabled) {
        this.swipeEnabled = enabled;
    }

    public void setTrailColor(int color) {
        this.trailColor = color;
    }

    public void setOnSwipeWordListener(OnSwipeWordListener l) {
        this.listener = l;
    }

    private static class LightBurst {
        float x, y;
        long startMs;
        int color;
        String type;
        float seed;
    }

    private final List<LightBurst> activeBursts = new ArrayList<>();
    private final Paint fxPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    public void triggerKeyLightEffect(float cx, float cy, int accentColor, String effectType) {
        if (effectType == null || "none".equals(effectType)) return;
        LightBurst b = new LightBurst();
        b.x = cx;
        b.y = cy;
        b.startMs = android.os.SystemClock.uptimeMillis();
        b.color = accentColor;
        b.type = effectType;
        b.seed = (float) (Math.random() * Math.PI * 2.0);
        if (activeBursts.size() > 14) activeBursts.remove(0);
        activeBursts.add(b);
        postInvalidateOnAnimation();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (activeBursts.isEmpty()) return;
        long now = android.os.SystemClock.uptimeMillis();
        boolean anyAlive = false;
        int rBase = Color.red(trailColor);
        int gBase = Color.green(trailColor);
        int bBase = Color.blue(trailColor);

        for (int i = activeBursts.size() - 1; i >= 0; i--) {
            LightBurst lb = activeBursts.get(i);
            float dur = "glow".equals(lb.type) ? 380f : 420f;
            float p = (now - lb.startMs) / dur;
            if (p >= 1f) {
                activeBursts.remove(i);
                continue;
            }
            anyAlive = true;
            float ease = 1f - (1f - p) * (1f - p);
            float fade = 1f - p;
            int cr = Color.red(lb.color), cg = Color.green(lb.color), cb = Color.blue(lb.color);

            if ("ripple".equals(lb.type)) {
                float rad = dp(10f) + dp(42f) * ease;
                fxPaint.setShader(null);
                fxPaint.setStyle(Paint.Style.STROKE);
                fxPaint.setStrokeWidth(dp(3.2f) * fade + dp(0.8f));
                fxPaint.setColor(Color.argb(Math.round(210 * fade), cr, cg, cb));
                canvas.drawCircle(lb.x, lb.y, rad, fxPaint);

                fxPaint.setStyle(Paint.Style.FILL);
                fxPaint.setShader(new android.graphics.RadialGradient(
                        lb.x, lb.y, Math.max(1f, rad),
                        new int[]{Color.argb(Math.round(110 * fade), cr, cg, cb), Color.TRANSPARENT},
                        new float[]{0f, 1f}, android.graphics.Shader.TileMode.CLAMP));
                canvas.drawCircle(lb.x, lb.y, rad, fxPaint);
                fxPaint.setShader(null);
            } else if ("glow".equals(lb.type)) {
                float rad = dp(24f) + dp(34f) * ease;
                fxPaint.setStyle(Paint.Style.FILL);
                fxPaint.setShader(new android.graphics.RadialGradient(
                        lb.x, lb.y, Math.max(1f, rad),
                        new int[]{
                                Color.argb(Math.round(215 * fade), Math.min(255, cr + 70), Math.min(255, cg + 70), Math.min(255, cb + 70)),
                                Color.argb(Math.round(135 * fade), cr, cg, cb),
                                Color.TRANSPARENT
                        },
                        new float[]{0f, 0.45f, 1f}, android.graphics.Shader.TileMode.CLAMP));
                canvas.drawCircle(lb.x, lb.y, rad, fxPaint);
                fxPaint.setShader(null);
            } else if ("sparks".equals(lb.type)) {
                fxPaint.setShader(null);
                fxPaint.setStyle(Paint.Style.FILL);
                int count = 10;
                for (int k = 0; k < count; k++) {
                    double ang = lb.seed + (k * Math.PI * 2.0 / count);
                    float dist = dp(10f) + dp(38f) * ease * (0.75f + 0.35f * (k % 3) / 2f);
                    float px = lb.x + (float) (Math.cos(ang) * dist);
                    float py = lb.y + (float) (Math.sin(ang) * dist) + dp(5f) * p * p;
                    float dotR = dp(2.8f) * fade + dp(0.7f);
                    fxPaint.setColor(Color.argb(Math.round(235 * fade), Math.min(255, cr + 55), Math.min(255, cg + 55), Math.min(255, cb + 55)));
                    canvas.drawCircle(px, py, dotR, fxPaint);
                }
            } else if ("starburst".equals(lb.type)) {
                fxPaint.setShader(null);
                fxPaint.setStyle(Paint.Style.STROKE);
                fxPaint.setStrokeCap(Paint.Cap.ROUND);
                fxPaint.setStrokeWidth(dp(2.4f) * fade + dp(0.6f));
                fxPaint.setColor(Color.argb(Math.round(220 * fade), Math.min(255, cr + 60), Math.min(255, cg + 60), Math.min(255, cb + 60)));
                int rays = 8;
                float rIn = dp(6f) + dp(14f) * ease;
                float rOut = dp(18f) + dp(36f) * ease;
                for (int k = 0; k < rays; k++) {
                    double ang = lb.seed * 0.35 + (k * Math.PI * 2.0 / rays) + ease * 0.25;
                    canvas.drawLine(
                            lb.x + (float) (Math.cos(ang) * rIn),
                            lb.y + (float) (Math.sin(ang) * rIn),
                            lb.x + (float) (Math.cos(ang) * rOut),
                            lb.y + (float) (Math.sin(ang) * rOut),
                            fxPaint
                    );
                }
            } else if ("rainbow".equals(lb.type)) {
                float rad = dp(14f) + dp(44f) * ease;
                fxPaint.setStyle(Paint.Style.FILL);
                fxPaint.setShader(new android.graphics.RadialGradient(
                        lb.x, lb.y, Math.max(1f, rad),
                        new int[]{
                                Color.argb(Math.round(190 * fade), 0, 234, 255),
                                Color.argb(Math.round(150 * fade), 130, 88, 255),
                                Color.argb(Math.round(125 * fade), 255, 55, 145),
                                Color.argb(Math.round(90 * fade), 255, 196, 0),
                                Color.TRANSPARENT
                        },
                        new float[]{0f, 0.32f, 0.60f, 0.82f, 1f}, android.graphics.Shader.TileMode.CLAMP));
                canvas.drawCircle(lb.x, lb.y, rad, fxPaint);
                fxPaint.setShader(null);
            }
        }
        if (anyAlive) {
            postInvalidateOnAnimation();
        }
    }

    private float dp(float v) {
        return v * getResources().getDisplayMetrics().density;
    }

    private String findLetterAt(float x, float y) {
        if (getChildCount() == 0) return null;
        View rows = getChildAt(0);
        if (!(rows instanceof ViewGroup)) return null;
        ViewGroup vg = (ViewGroup) rows;
        int rx = Math.round(x) - rows.getLeft();
        int ry = Math.round(y) - rows.getTop();
        for (int i = 0; i < vg.getChildCount(); i++) {
            View row = vg.getChildAt(i);
            if (!(row instanceof ViewGroup)) continue;
            if (ry >= row.getTop() && ry <= row.getBottom()) {
                ViewGroup rowVg = (ViewGroup) row;
                int localX = rx - row.getLeft();
                int localY = ry - row.getTop();
                for (int j = 0; j < rowVg.getChildCount(); j++) {
                    View key = rowVg.getChildAt(j);
                    if (key instanceof Button && "SWIPE_KEY".equals(key.getTag())) {
                        if (localX >= key.getLeft() && localX <= key.getRight()
                            && localY >= key.getTop() && localY <= key.getBottom()) {
                            CharSequence t = ((Button) key).getText();
                            if (t != null && t.length() > 0) return t.toString();
                        }
                    }
                }
            }
        }
        return null;
    }

    private View findKeyAtOrNearest(float x, float y, boolean exactOnly) {
        getLocationOnScreen(gapParentLoc);
        float absX = gapParentLoc[0] + x;
        float absY = gapParentLoc[1] + y;
        View best = null;
        float bestEdgeDistSq = Float.MAX_VALUE;
        float bestCenterDistSq = Float.MAX_VALUE;
        float maxRadiusSq = dp(32f) * dp(32f);

        java.util.ArrayDeque<View> stack = new java.util.ArrayDeque<>();
        for (int i = 0; i < getChildCount(); i++) stack.add(getChildAt(i));
        while (!stack.isEmpty()) {
            View v = stack.poll();
            if (v == null || v.getVisibility() != VISIBLE) continue;
            if (v instanceof ViewGroup && !(v instanceof Button) && !(v instanceof android.widget.ImageButton) && !v.isClickable()) {
                ViewGroup vg = (ViewGroup) v;
                for (int i = 0; i < vg.getChildCount(); i++) stack.add(vg.getChildAt(i));
                continue;
            }
            if (!(v instanceof Button) && !(v instanceof android.widget.ImageButton)) continue;
            v.getLocationOnScreen(gapChildLoc);
            float l = gapChildLoc[0], t = gapChildLoc[1];
            float r = l + v.getWidth(), b = t + v.getHeight();
            if (r <= l || b <= t) continue;
            if (absX >= l && absX <= r && absY >= t && absY <= b) {
                return v;
            }
            if (exactOnly) continue;
            float dx = (absX < l) ? (l - absX) : (absX > r ? (absX - r) : 0f);
            float dy = (absY < t) ? (t - absY) : (absY > b ? (absY - b) : 0f);
            float edgeDistSq = dx * dx + dy * dy;
            if (edgeDistSq <= maxRadiusSq) {
                float cx = (l + r) * 0.5f, cy = (t + b) * 0.5f;
                float cDistSq = (absX - cx) * (absX - cx) + (absY - cy) * (absY - cy);
                if (edgeDistSq < bestEdgeDistSq - 0.5f || (Math.abs(edgeDistSq - bestEdgeDistSq) <= 0.5f && cDistSq < bestCenterDistSq)) {
                    bestEdgeDistSq = edgeDistSq;
                    bestCenterDistSq = cDistSq;
                    best = v;
                }
            }
        }
        return best;
    }

    private boolean dispatchClampedToKey(View target, MotionEvent ev) {
        getLocationOnScreen(gapParentLoc);
        target.getLocationOnScreen(gapChildLoc);
        float absX = gapParentLoc[0] + ev.getX();
        float absY = gapParentLoc[1] + ev.getY();
        float localX = Math.max(1f, Math.min(target.getWidth() - 1f, absX - gapChildLoc[0]));
        float localY = Math.max(1f, Math.min(target.getHeight() - 1f, absY - gapChildLoc[1]));
        MotionEvent copy = MotionEvent.obtain(ev);
        copy.setLocation(localX, localY);
        boolean handled = target.dispatchTouchEvent(copy);
        copy.recycle();
        return handled;
    }

    @Override
    public boolean dispatchTouchEvent(MotionEvent ev) {
        int action = ev.getActionMasked();
        if (action == MotionEvent.ACTION_DOWN) {
            gapDelegatedKey = null;
            View exact = findKeyAtOrNearest(ev.getX(), ev.getY(), true);
            if (exact == null) {
                View nearest = findKeyAtOrNearest(ev.getX(), ev.getY(), false);
                if (nearest != null) {
                    gapDelegatedKey = nearest;
                    return dispatchClampedToKey(nearest, ev);
                }
            }
        } else if (gapDelegatedKey != null) {
            View target = gapDelegatedKey;
            if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
                gapDelegatedKey = null;
            }
            return dispatchClampedToKey(target, ev);
        }
        return super.dispatchTouchEvent(ev);
    }

    @Override
    public boolean onInterceptTouchEvent(MotionEvent ev) {
        if (!swipeEnabled) return false;
        switch (ev.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                activePointerId = ev.getPointerId(0);
                multiTouchAborted = false;
                downX = ev.getX();
                downY = ev.getY();
                isSwiping = false;
                points.clear();
                swipedLetters.setLength(0);
                startLetter = findLetterAt(downX, downY);
                lastLetter = startLetter;
                if (startLetter != null) {
                    points.add(new float[]{downX, downY});
                    swipedLetters.append(startLetter);
                }
                return false;
            case MotionEvent.ACTION_POINTER_DOWN:
                multiTouchAborted = true;
                startLetter = null;
                isSwiping = false;
                activePointerId = -1;
                points.clear();
                swipedLetters.setLength(0);
                return false;
            case MotionEvent.ACTION_MOVE:
                if (!multiTouchAborted && ev.getPointerCount() == 1 && startLetter != null && activePointerId != -1) {
                    int idx = ev.findPointerIndex(activePointerId);
                    if (idx < 0) return false;
                    float mx = ev.getX(idx);
                    float my = ev.getY(idx);
                    float dist = (float) Math.hypot(mx - downX, my - downY);
                    String cur = findLetterAt(mx, my);
                    if ((dist > dp(28) && cur != null && !cur.equals(startLetter)) || dist > dp(46)) {
                        isSwiping = true;
                        trailAlpha = 1f;
                        points.add(new float[]{mx, my});
                        if (cur != null && !cur.equals(lastLetter)) {
                            swipedLetters.append(cur);
                            lastLetter = cur;
                        }
                        invalidate();
                        return true;
                    }
                }
                return false;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                startLetter = null;
                isSwiping = false;
                activePointerId = -1;
                multiTouchAborted = false;
                return false;
        }
        return false;
    }

    @Override
    public boolean onTouchEvent(MotionEvent ev) {
        if (!isSwiping) return super.onTouchEvent(ev);
        switch (ev.getActionMasked()) {
            case MotionEvent.ACTION_MOVE:
                float x = ev.getX();
                float y = ev.getY();
                if (points.isEmpty() || Math.hypot(x - points.get(points.size() - 1)[0], y - points.get(points.size() - 1)[1]) > dp(3)) {
                    points.add(new float[]{x, y});
                    if (points.size() > 70) points.remove(0);
                }
                String cur = findLetterAt(x, y);
                if (cur != null && !cur.equals(lastLetter)) {
                    swipedLetters.append(cur);
                    lastLetter = cur;
                }
                invalidate();
                return true;
            case MotionEvent.ACTION_UP:
                String resultPath = swipedLetters.toString();
                isSwiping = false;
                startLetter = null;
                if (resultPath.length() >= 2 && listener != null) {
                    listener.onSwipeWord(resultPath);
                }
                fadeOutTrail();
                return true;
            case MotionEvent.ACTION_CANCEL:
                isSwiping = false;
                startLetter = null;
                points.clear();
                invalidate();
                return true;
        }
        return true;
    }

    private void fadeOutTrail() {
        postDelayed(new Runnable() {
            @Override
            public void run() {
                if (isSwiping) return;
                trailAlpha -= 0.18f;
                if (trailAlpha <= 0f) {
                    points.clear();
                    trailAlpha = 1f;
                    invalidate();
                } else {
                    invalidate();
                    postDelayed(this, 16);
                }
            }
        }, 16);
    }

    @Override
    protected void dispatchDraw(Canvas canvas) {
        super.dispatchDraw(canvas);
        if (points.size() < 2) return;

        int r = Color.red(trailColor);
        int g = Color.green(trailColor);
        int b = Color.blue(trailColor);

        int n = points.size();
        for (int i = 1; i < n; i++) {
            float progress = (float) i / (float) n;
            float alphaFactor = progress * trailAlpha;
            float w = dp(2.0f + 5.8f * progress);

            glowPaint.setStrokeWidth(w * 2.1f);
            glowPaint.setColor(Color.argb(Math.round(85 * alphaFactor), r, g, b));
            corePaint.setStrokeWidth(w);
            corePaint.setColor(Color.argb(Math.round(235 * alphaFactor), Math.min(255, r + 45), Math.min(255, g + 45), Math.min(255, b + 45)));

            float[] p0 = points.get(i - 1);
            float[] p1 = points.get(i);
            canvas.drawLine(p0[0], p0[1], p1[0], p1[1], glowPaint);
            canvas.drawLine(p0[0], p0[1], p1[0], p1[1], corePaint);
        }
    }
}
""",

    "src/com/ios27/liquidkeyboard/WordEngine.java": """package com.ios27.liquidkeyboard;

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Fast offline Persian & English spell-checker, autocorrect, word-suggestion,
 * bigram next-word prediction, and on-device personal learning engine.
 */
public class WordEngine {

    public static final String[] FA_WORDS = {
        "سلام","درود","خوبی","خوبید","چطوری","چطورید","ممنون","ممنونم","مرسی","متشکرم","سپاس","سپاسگزارم",
        "ببخشید","لطفاً","حتماً","واقعاً","تقریباً","اصلاً","کاملاً","مخصوصاً","معمولاً","احتمالاً","ظاهراً","نهایتاً",
        "باشه","چشم","عالی","عالیه","خیلی","خوب","خوبم","خوشحالم","قربانت","قربونت","فدات","عزیزم","عشقم","جانم",
        "دوست","دوستت","دوستم","دوستان","رفیق","همکار","مشتری","مدیر","آقا","خانم","استاد","معلم","دکتر","مهندس",
        "دارم","داری","داره","داریم","دارید","دارن","ندارم","نداری","نداره","نداریم","ندارن",
        "می‌خوام","می‌خواهم","می‌خوای","می‌خواد","می‌خوایم","می‌خواستم","نمی‌خوام","می‌شه","می‌شود","نمی‌شه","نمی‌شود",
        "می‌دونم","می‌دانم","نمی‌دونم","نمی‌دانم","می‌تونم","می‌توانم","نمی‌تونم","نمی‌توانم","می‌کنم","می‌کنی","می‌کنه",
        "می‌کنیم","می‌کنید","می‌کنند","نمی‌کنم","می‌رم","می‌ری","می‌ره","می‌ریم","می‌آم","می‌آی","می‌آد","می‌آیم",
        "می‌بینم","می‌بینمت","می‌گم","می‌گی","می‌گه","می‌گیم","می‌دم","می‌دی","می‌ده","می‌دیم","می‌زنم","می‌فرستم",
        "گفتم","گفتی","گفت","گفتیم","رفتم","رفتی","رفت","رفتیم","اومدم","اومدی","اومد","اومدیم","رسیدم","رسیدی","رسید",
        "کردم","کردی","کرد","کردیم","دادم","دادی","داد","شدم","شدی","شد","شده","بود","بودم","بودی","بودیم","هستم",
        "هستی","هست","هستیم","هستید","هستند","نیست","نیستم","نیستی","نیستیم",
        "امروز","فردا","پس‌فردا","دیروز","پریروز","الان","حالا","فعلاً","بعداً","زود","زودی","دیر","همیشه","هیچوقت","گاهی",
        "صبح","ظهر","عصر","شب","نصف‌شب","ساعت","دقیقه","ثانیه","روز","هفته","ماه","سال","امسال","پارسال",
        "بخیر","خسته","نباشید","نباشی","موفق","باشید","باشی","سلامت","زنده","پاینده","برقرار",
        "تولدت","عیدت","مبارک","انشالله","ماشالله","خدا","خدایا","حافظ","خداحافظ","شکر","قوت","خواهش","قابلی",
        "مراقب","خودت","خودتون","باش","بیا","بیایید","بریم","برم","برسم","ببین","ببینم","بگو","بگم","بده","بدید",
        "بگیر","بگیرم","بزن","بزنم","بفرست","بفرستم","بفرستید","ارسال","پیام","پیغام","تماس","زنگ","شماره","تلفن",
        "آدرس","لوکیشن","موقعیت","عکس","تصویر","فیلم","ویدیو","ویس","صدا","آهنگ","موزیک","گوشی","موبایل","کیبورد",
        "اینترنت","وای‌فای","شارژ","شارژر","باتری","صفحه","اسکرین‌شات",
        "کارت","بانک","بانکی","حساب","رمز","کد","تایید","پرداخت","واریز","انتقال","مبلغ","تومان","ریال","قیمت","تخفیف",
        "خرید","فروش","سفارش","فاکتور","رسید","ارسالی","پیک","پست",
        "کار","کارها","شرکت","دفتر","جلسه","پروژه","گزارش","ایمیل","فایل","لینک","سایت","برنامه","اپلیکیشن","آپدیت",
        "نسخه","تست","بررسی","توضیح","پاسخ","جواب","سوال","مشکل","مشکلی","راهکار","پیشنهاد","هماهنگ","هماهنگی","اطلاع",
        "خانه","خونه","خونه‌ام","اتاق","آشپزخانه","ماشین","تاکسی","اسنپ","مترو","اتوبوس","خیابان","کوچه","میدان",
        "تهران","ایران","مشهد","اصفهان","شیراز","تبریز","کرج","رشت","کیش","شمال",
        "دانشگاه","مدرسه","کلاس","امتحان","نمره","درس","کتاب","جزوه","تکلیف","دانشجو","پزشک","دارو","داروخانه","بیمارستان",
        "غذا","ناهار","شام","صبحانه","چای","قهوه","آب","میوه","شیرینی","کیک","پیتزا","کباب","رستوران","کافه",
        "سفر","مسافرت","هتل","پرواز","بلیط","قطار","هواپیما","چمدان",
        "پدر","مادر","مامان","بابا","برادر","خواهر","همسر","فرزند","بچه","خانواده","فامیل","مهمان","مهمانی",
        "بله","آره","نه","خیر","شاید","البته","فقط","همه","هیچ","چرا","کجا","کجایی","کی","چطور","چقدر","چند","کدوم",
        "چه","چی","چیکار","خبر","تازه","این","اون","اینجا","اونجا","اینطوری","اونطوری","همین","همان","همینطور",
        "من","منم","تو","توام","او","ما","شما","آنها","ایشون","خودم","خودش","خودمون",
        "برای","درباره","مورد","بدون","همراه","کنار","قبل","بعد","روی","زیر","داخل","بیرون","بین","تا","از","به","در","با","ولی","اما","چون","اگر","اگه","وقتی","هر","هم",
        "شروع","پایان","تموم","تمام","ادامه","تغییر","تنظیمات","انتخاب","حذف","اضافه","جدید","قدیمی","بزرگ","کوچک",
        "زیاد","کم","بهتر","بهترین","سریع","ساده","راحت","سخت","مهم","لازم","آماده","منتظر","منتظرم","نگران","خوشحال","ناراحت",
        "انجام","قرار","بذاریم","بذار","وقت","دستت","درد","نکنه","طلا","دمت","گرم","ایول","باریکلا","آفرین","مخلصم","ارادت",
        "حالت","حالتون","چطوره","خوبه","زحمت","لطف","خدمتم","درخدمتم","امید","امیدوارم","به‌زودی","نظرم","بنظرم","والا","راستی","حیف","کاش"
    };

    public static final String[] EN_WORDS = {
        "the","be","to","of","and","a","in","that","have","I","it","for","not","on","with","he","as","you","do","at",
        "this","but","his","by","from","they","we","say","her","she","or","an","will","my","one","all","would","there",
        "their","what","so","up","out","if","about","who","get","which","go","me","when","make","can","like","time","no",
        "just","him","know","take","people","into","year","your","good","some","could","them","see","other","than","then",
        "now","look","only","come","its","over","think","also","back","after","use","two","how","our","work","first","well",
        "way","even","new","want","because","any","these","give","day","most","us","hello","hi","hey","bye","thanks","thank",
        "please","sorry","excuse","welcome","great","awesome","amazing","perfect","nice","cool","love","miss","hope","happy",
        "morning","afternoon","evening","night","today","tomorrow","yesterday","week","month","minute","hour","ready","sure",
        "okay","ok","yes","yeah","yep","nope","maybe","actually","really","probably","definitely","especially","important",
        "different","possible","available","update","soon","later","already","still","never","always","sometimes","again",
        "here","where","why","much","many","more","very","too","enough","right","left","next","last","best","better","worse",
        "going","doing","coming","looking","waiting","working","trying","getting","making","taking","feeling","thinking",
        "keyboard","phone","message","email","photo","picture","video","music","friend","family","home","house","office",
        "meeting","project","report","password","number","code","bank","card","order","address","location","website","app",
        "download","install","settings","theme","color","light","dark","auto","font","size","emoji","search","send","call",
        "text","chat","reply","talk","speak","tell","ask","need","check","confirm","verify","account","login","sign","start",
        "stop","open","close","save","delete","edit","change","help","support","question","answer","problem","issue","fixed",
        "smooth","clean","design","dinner","lunch","breakfast","coffee","water","food","place","plan","plans","weekend","tonight",
        "don't","can't","won't","I'm","I've","I'll","I'd","you're","you've","you'll","that's","it's","didn't","doesn't",
        "isn't","wasn't","haven't","couldn't","wouldn't","shouldn't","we're","they're","let's","what's","here's","there's","who's"
    };

    private static final Set<String> FA_SET = new HashSet<>(Arrays.asList(FA_WORDS));
    private static final Set<String> EN_SET = new HashSet<>();
    private static final Map<String, String> FA_TYPOS = new HashMap<>();
    private static final Map<String, String> EN_TYPOS = new HashMap<>();
    private static final Map<String, String[]> FA_NEXT = new HashMap<>();
    private static final Map<String, String[]> EN_NEXT = new HashMap<>();

    // On-device lightweight personal memory (loaded once from SharedPreferences)
    private static final Map<String, Integer> USER_WORDS_FA = new LinkedHashMap<>();
    private static final Map<String, Integer> USER_WORDS_EN = new LinkedHashMap<>();
    private static final Map<String, List<String>> USER_NEXT_FA = new LinkedHashMap<>();
    private static final Map<String, List<String>> USER_NEXT_EN = new LinkedHashMap<>();
    private static boolean userMemoryLoaded = false;

    static {
        for (String w : EN_WORDS) EN_SET.add(w.toLowerCase(Locale.US));

        // Common Persian typos & missing ZWNJ fixes
        FA_TYPOS.put("سلم", "سلام");
        FA_TYPOS.put("سللم", "سلام");
        FA_TYPOS.put("سلاام", "سلام");
        FA_TYPOS.put("ممنن", "ممنون");
        FA_TYPOS.put("ممنوب", "ممنون");
        FA_TYPOS.put("مرس", "مرسی");
        FA_TYPOS.put("چطور", "چطوری");
        FA_TYPOS.put("میخوام", "می‌خوام");
        FA_TYPOS.put("میخواهم", "می‌خواهم");
        FA_TYPOS.put("میخوای", "می‌خوای");
        FA_TYPOS.put("میخواد", "می‌خواد");
        FA_TYPOS.put("میخوایم", "می‌خوایم");
        FA_TYPOS.put("میخواستم", "می‌خواستم");
        FA_TYPOS.put("نمیخوام", "نمی‌خوام");
        FA_TYPOS.put("میشه", "می‌شه");
        FA_TYPOS.put("میشود", "می‌شود");
        FA_TYPOS.put("نمیشه", "نمی‌شه");
        FA_TYPOS.put("نمیشود", "نمی‌شود");
        FA_TYPOS.put("میدونم", "می‌دونم");
        FA_TYPOS.put("میدانم", "می‌دانم");
        FA_TYPOS.put("نمیدونم", "نمی‌دونم");
        FA_TYPOS.put("نمیدانم", "نمی‌دانم");
        FA_TYPOS.put("میتونم", "می‌تونم");
        FA_TYPOS.put("میتوانم", "می‌توانم");
        FA_TYPOS.put("نمیتونم", "نمی‌تونم");
        FA_TYPOS.put("نمیتوانم", "نمی‌توانم");
        FA_TYPOS.put("میکنم", "می‌کنم");
        FA_TYPOS.put("میکنی", "می‌کنی");
        FA_TYPOS.put("میکنه", "می‌کنه");
        FA_TYPOS.put("میکنیم", "می‌کنیم");
        FA_TYPOS.put("میکنید", "می‌کنید");
        FA_TYPOS.put("نمیکنم", "نمی‌کنم");
        FA_TYPOS.put("میرم", "می‌رم");
        FA_TYPOS.put("میری", "می‌ری");
        FA_TYPOS.put("میره", "می‌ره");
        FA_TYPOS.put("میریم", "می‌ریم");
        FA_TYPOS.put("میام", "می‌آم");
        FA_TYPOS.put("میاد", "می‌آد");
        FA_TYPOS.put("میگم", "می‌گم");
        FA_TYPOS.put("میگی", "می‌گی");
        FA_TYPOS.put("میگه", "می‌گه");
        FA_TYPOS.put("میدم", "می‌دم");
        FA_TYPOS.put("میبینم", "می‌بینم");
        FA_TYPOS.put("میبینمت", "می‌بینمت");
        FA_TYPOS.put("میفرستم", "می‌فرستم");
        FA_TYPOS.put("ببخش", "ببخشید");
        FA_TYPOS.put("ببخشد", "ببخشید");
        FA_TYPOS.put("لطفا", "لطفاً");
        FA_TYPOS.put("حتما", "حتماً");
        FA_TYPOS.put("واقعا", "واقعاً");
        FA_TYPOS.put("تقریبا", "تقریباً");
        FA_TYPOS.put("اصلا", "اصلاً");
        FA_TYPOS.put("کاملا", "کاملاً");
        FA_TYPOS.put("فعلا", "فعلاً");
        FA_TYPOS.put("بعدا", "بعداً");
        FA_TYPOS.put("خدافظ", "خداحافظ");
        FA_TYPOS.put("خیل", "خیلی");
        FA_TYPOS.put("عاالی", "عالی");
        FA_TYPOS.put("باشع", "باشه");
        FA_TYPOS.put("متشکرمم", "متشکرم");
        FA_TYPOS.put("کیبرد", "کیبورد");
        FA_TYPOS.put("موبال", "موبایل");
        FA_TYPOS.put("انشاالله", "انشالله");

        // Common English typos & contractions
        EN_TYPOS.put("teh", "the");
        EN_TYPOS.put("hte", "the");
        EN_TYPOS.put("adn", "and");
        EN_TYPOS.put("nad", "and");
        EN_TYPOS.put("taht", "that");
        EN_TYPOS.put("waht", "what");
        EN_TYPOS.put("whta", "what");
        EN_TYPOS.put("wich", "which");
        EN_TYPOS.put("wher", "where");
        EN_TYPOS.put("helo", "hello");
        EN_TYPOS.put("hllo", "hello");
        EN_TYPOS.put("thnaks", "thanks");
        EN_TYPOS.put("thaks", "thanks");
        EN_TYPOS.put("thx", "thanks");
        EN_TYPOS.put("pls", "please");
        EN_TYPOS.put("plz", "please");
        EN_TYPOS.put("sry", "sorry");
        EN_TYPOS.put("becuase", "because");
        EN_TYPOS.put("bcuz", "because");
        EN_TYPOS.put("recieve", "receive");
        EN_TYPOS.put("definately", "definitely");
        EN_TYPOS.put("seperate", "separate");
        EN_TYPOS.put("untill", "until");
        EN_TYPOS.put("freind", "friend");
        EN_TYPOS.put("thier", "their");
        EN_TYPOS.put("wierd", "weird");
        EN_TYPOS.put("beleive", "believe");
        EN_TYPOS.put("tommorow", "tomorrow");
        EN_TYPOS.put("tomorow", "tomorrow");
        EN_TYPOS.put("keybord", "keyboard");
        EN_TYPOS.put("mesage", "message");
        EN_TYPOS.put("msg", "message");
        EN_TYPOS.put("dont", "don't");
        EN_TYPOS.put("cant", "can't");
        EN_TYPOS.put("wont", "won't");
        EN_TYPOS.put("im", "I'm");
        EN_TYPOS.put("ive", "I've");
        EN_TYPOS.put("ill", "I'll");
        EN_TYPOS.put("youre", "you're");
        EN_TYPOS.put("thats", "that's");
        EN_TYPOS.put("didnt", "didn't");
        EN_TYPOS.put("doesnt", "doesn't");
        EN_TYPOS.put("isnt", "isn't");
        EN_TYPOS.put("wasnt", "wasn't");
        EN_TYPOS.put("havent", "haven't");
        EN_TYPOS.put("couldnt", "couldn't");
        EN_TYPOS.put("wouldnt", "wouldn't");
        EN_TYPOS.put("shouldnt", "shouldn't");
        EN_TYPOS.put("alot", "a lot");
        EN_TYPOS.put("rly", "really");
        EN_TYPOS.put("prolly", "probably");

        // Rich Next-Word Predictions (Persian - 100+ conversational & formal bigrams)
        FA_NEXT.put("سلام", new String[]{"خوبی؟", "عزیزم", "چطوری؟"});
        FA_NEXT.put("درود", new String[]{"بر", "دوست", "عزیز"});
        FA_NEXT.put("خوبی", new String[]{"چطوری؟", "چه خبر؟", "عزیزم"});
        FA_NEXT.put("خوبی؟", new String[]{"چه خبر؟", "چطوری؟", "عزیزم"});
        FA_NEXT.put("خوبید", new String[]{"شما", "چه خبر؟", "ممنون"});
        FA_NEXT.put("خوبم", new String[]{"ممنون", "شکر", "تو"});
        FA_NEXT.put("چطوری", new String[]{"خوبی؟", "چه خبر؟", "عزیزم"});
        FA_NEXT.put("چطوری؟", new String[]{"چه خبر؟", "خوبی؟", "عزیزم"});
        FA_NEXT.put("چطورید", new String[]{"خوبید؟", "سلامت", "ممنون"});
        FA_NEXT.put("حالت", new String[]{"چطوره؟", "خوبه؟", "عزیزم"});
        FA_NEXT.put("حالتون", new String[]{"چطوره؟", "خوبه؟", "ممنون"});
        FA_NEXT.put("چه", new String[]{"خبر؟", "کار", "ساعتی"});
        FA_NEXT.put("صبح", new String[]{"بخیر", "زود", "امروز"});
        FA_NEXT.put("ظهر", new String[]{"بخیر", "امروز", "ناهار"});
        FA_NEXT.put("عصر", new String[]{"بخیر", "امروز", "فردا"});
        FA_NEXT.put("شب", new String[]{"بخیر", "خوش", "خوبی"});
        FA_NEXT.put("روز", new String[]{"بخیر", "خوبی", "خوش"});
        FA_NEXT.put("وقت", new String[]{"بخیر", "داری؟", "کردم"});
        FA_NEXT.put("خسته", new String[]{"نباشید", "نباشی", "شدم"});
        FA_NEXT.put("دستت", new String[]{"درد", "طلا", "ممنون"});
        FA_NEXT.put("درد", new String[]{"نکنه", "می‌کنه", "نداره"});
        FA_NEXT.put("دمت", new String[]{"گرم", "خیلی", "عزیزم"});
        FA_NEXT.put("ایول", new String[]{"عالیه", "دمت", "خیلی"});
        FA_NEXT.put("ممنون", new String[]{"عزیزم", "خیلی", "از"});
        FA_NEXT.put("ممنونم", new String[]{"عزیزم", "از", "خیلی"});
        FA_NEXT.put("مرسی", new String[]{"عزیزم", "خیلی", "فدات"});
        FA_NEXT.put("خیلی", new String[]{"ممنون", "خوب", "عالیه"});
        FA_NEXT.put("واقعاً", new String[]{"عالیه", "ممنون", "خوب"});
        FA_NEXT.put("خواهش", new String[]{"می‌کنم", "عزیزم", "دارم"});
        FA_NEXT.put("ببخشید", new String[]{"لطفاً", "دیر", "الان"});
        FA_NEXT.put("لطفاً", new String[]{"بفرست", "چک", "شماره"});
        FA_NEXT.put("حتماً", new String[]{"انجام", "می‌دم", "خبر"});
        FA_NEXT.put("باشه", new String[]{"حتماً", "عزیزم", "چشم"});
        FA_NEXT.put("چشم", new String[]{"حتماً", "الان", "عزیزم"});
        FA_NEXT.put("قربانت", new String[]{"عزیزم", "فدات", "ممنون"});
        FA_NEXT.put("قربونت", new String[]{"برم", "عزیزم", "فدات"});
        FA_NEXT.put("فدات", new String[]{"بشم", "عزیزم", "قربونت"});
        FA_NEXT.put("دوستت", new String[]{"دارم", "خیلی", "عزیزم"});
        FA_NEXT.put("مراقب", new String[]{"خودت", "باش", "باشید"});
        FA_NEXT.put("خودت", new String[]{"باش", "چطوری؟", "خوبی؟"});
        FA_NEXT.put("خودتون", new String[]{"باشید", "چطورید؟", "خوبید؟"});
        FA_NEXT.put("تولدت", new String[]{"مبارک", "عزیزم", "خیلی"});
        FA_NEXT.put("عیدت", new String[]{"مبارک", "عزیزم", "شما"});
        FA_NEXT.put("سال", new String[]{"نو", "مبارک", "جدید"});
        FA_NEXT.put("نو", new String[]{"مبارک", "باشه", "شده"});
        FA_NEXT.put("انشالله", new String[]{"فردا", "خیر", "بهتر"});
        FA_NEXT.put("خدا", new String[]{"حافظ", "شکر", "قوت"});
        FA_NEXT.put("خدایا", new String[]{"شکر", "کمک", "ممنون"});
        FA_NEXT.put("موفق", new String[]{"باشید", "باشی", "همیشه"});
        FA_NEXT.put("سلامت", new String[]{"باشید", "باشی", "و"});
        FA_NEXT.put("زنده", new String[]{"باشید", "باشی", "ممنون"});
        FA_NEXT.put("من", new String[]{"الان", "امروز", "می‌خوام"});
        FA_NEXT.put("منم", new String[]{"خوبم", "همینطور", "الان"});
        FA_NEXT.put("تو", new String[]{"چطوری؟", "کجایی؟", "خوبی؟"});
        FA_NEXT.put("شما", new String[]{"چطورید؟", "خوبید؟", "لطفاً"});
        FA_NEXT.put("ما", new String[]{"الان", "امروز", "داریم"});
        FA_NEXT.put("الان", new String[]{"می‌آم", "خونه‌ام", "ارسال"});
        FA_NEXT.put("امروز", new String[]{"ساعت", "می‌تونم", "خوب"});
        FA_NEXT.put("فردا", new String[]{"صبح", "ساعت", "می‌بینمت"});
        FA_NEXT.put("دیروز", new String[]{"گفتم", "رفتم", "بود"});
        FA_NEXT.put("کجا", new String[]{"هستی؟", "بریم؟", "رفتی؟"});
        FA_NEXT.put("کجایی", new String[]{"الان؟", "بیا", "عزیزم"});
        FA_NEXT.put("چیکار", new String[]{"می‌کنی؟", "کردی؟", "کنیم؟"});
        FA_NEXT.put("کی", new String[]{"می‌آی؟", "بریم؟", "رسیدی؟"});
        FA_NEXT.put("چرا", new String[]{"جواب", "نیومدی؟", "اینطوری"});
        FA_NEXT.put("چند", new String[]{"دقیقه", "ساعت", "نفر"});
        FA_NEXT.put("چقدر", new String[]{"خوب", "شد؟", "زمان"});
        FA_NEXT.put("ساعت", new String[]{"چند", "الان", "فردا"});
        FA_NEXT.put("دقیقه", new String[]{"دیگه", "پیش", "قبل"});
        FA_NEXT.put("می‌خوام", new String[]{"برم", "بیام", "بگم"});
        FA_NEXT.put("می‌خواستم", new String[]{"بگم", "بپرسم", "بیام"});
        FA_NEXT.put("می‌تونم", new String[]{"بیام", "کمک", "انجام"});
        FA_NEXT.put("نمی‌تونم", new String[]{"بیام", "برسم", "الان"});
        FA_NEXT.put("می‌دونم", new String[]{"چی", "ولی", "عزیزم"});
        FA_NEXT.put("نمی‌دونم", new String[]{"چرا", "چی", "والا"});
        FA_NEXT.put("می‌شه", new String[]{"لطفاً", "بفرستی؟", "فردا"});
        FA_NEXT.put("نمی‌شه", new String[]{"الان", "متاسفانه", "فردا"});
        FA_NEXT.put("رسیدم", new String[]{"خونه", "الان", "عزیزم"});
        FA_NEXT.put("بیا", new String[]{"بریم", "اینجا", "خونه"});
        FA_NEXT.put("بریم", new String[]{"بیرون", "کافه", "خونه"});
        FA_NEXT.put("شماره", new String[]{"کارت", "تلفن", "تماس"});
        FA_NEXT.put("کارت", new String[]{"بانکی", "رو", "بفرست"});
        FA_NEXT.put("لوکیشن", new String[]{"بفرست", "رو", "اینجا"});
        FA_NEXT.put("عکس", new String[]{"بفرست", "رو", "بگیر"});
        FA_NEXT.put("فایل", new String[]{"رو", "بفرست", "ارسال"});
        FA_NEXT.put("زنگ", new String[]{"بزن", "می‌زنم", "زدم"});
        FA_NEXT.put("پیام", new String[]{"بده", "دادم", "بفرست"});
        FA_NEXT.put("جواب", new String[]{"بده", "می‌دم", "ندادی"});
        FA_NEXT.put("پاسخ", new String[]{"بدید", "بده", "شما"});
        FA_NEXT.put("خبر", new String[]{"بده", "می‌دم", "تازه"});
        FA_NEXT.put("اطلاع", new String[]{"بدید", "بده", "می‌دم"});
        FA_NEXT.put("هماهنگ", new String[]{"می‌کنم", "کنیم", "شد"});
        FA_NEXT.put("ارسال", new String[]{"کردم", "شد", "می‌کنم"});
        FA_NEXT.put("انجام", new String[]{"شد", "می‌دم", "دادم"});
        FA_NEXT.put("آماده", new String[]{"هستم", "شد", "است"});
        FA_NEXT.put("منتظر", new String[]{"خبرت", "پاسخ", "تماس"});
        FA_NEXT.put("منتظرم", new String[]{"عزیزم", "بیا", "خبر"});
        FA_NEXT.put("قرار", new String[]{"بذاریم", "فردا", "ساعت"});
        FA_NEXT.put("کار", new String[]{"دارم", "می‌کنم", "تموم"});
        FA_NEXT.put("مشکلی", new String[]{"نیست", "نداره", "پیش"});
        FA_NEXT.put("هیچ", new String[]{"مشکلی", "چیزی", "وقت"});
        FA_NEXT.put("همه", new String[]{"چی", "خوب", "چیز"});
        FA_NEXT.put("هر", new String[]{"چی", "وقت", "کجا"});
        FA_NEXT.put("به", new String[]{"زودی", "نظرم", "امید"});
        FA_NEXT.put("در", new String[]{"مورد", "خدمتم", "حال"});
        FA_NEXT.put("برای", new String[]{"فردا", "امروز", "شما"});
        FA_NEXT.put("از", new String[]{"شما", "اینکه", "صبح"});
        FA_NEXT.put("امیدوارم", new String[]{"خوب", "همیشه", "زود"});

        // Rich Next-Word Predictions (English - 70+ everyday bigrams)
        EN_NEXT.put("hello", new String[]{"there", "everyone", "friend"});
        EN_NEXT.put("hi", new String[]{"there", "how", "everyone"});
        EN_NEXT.put("hey", new String[]{"there", "how", "what's"});
        EN_NEXT.put("good", new String[]{"morning", "night", "idea"});
        EN_NEXT.put("great", new String[]{"idea", "job", "thanks"});
        EN_NEXT.put("happy", new String[]{"birthday", "new", "to"});
        EN_NEXT.put("thank", new String[]{"you", "you!", "so"});
        EN_NEXT.put("thanks", new String[]{"so", "a lot", "again"});
        EN_NEXT.put("please", new String[]{"let", "send", "check"});
        EN_NEXT.put("sorry", new String[]{"for", "about", "I"});
        EN_NEXT.put("excuse", new String[]{"me", "me,", "my"});
        EN_NEXT.put("how", new String[]{"are", "about", "much"});
        EN_NEXT.put("what", new String[]{"are", "do", "about"});
        EN_NEXT.put("what's", new String[]{"up?", "new?", "the"});
        EN_NEXT.put("where", new String[]{"are", "is", "do"});
        EN_NEXT.put("when", new String[]{"are", "do", "is"});
        EN_NEXT.put("why", new String[]{"not?", "did", "are"});
        EN_NEXT.put("are", new String[]{"you", "we", "they"});
        EN_NEXT.put("do", new String[]{"you", "we", "not"});
        EN_NEXT.put("did", new String[]{"you", "it", "they"});
        EN_NEXT.put("can", new String[]{"you", "I", "we"});
        EN_NEXT.put("could", new String[]{"you", "we", "be"});
        EN_NEXT.put("would", new String[]{"you", "like", "be"});
        EN_NEXT.put("will", new String[]{"be", "do", "you"});
        EN_NEXT.put("should", new String[]{"we", "be", "I"});
        EN_NEXT.put("i", new String[]{"am", "will", "think"});
        EN_NEXT.put("i'm", new String[]{"good", "on", "ready"});
        EN_NEXT.put("i've", new String[]{"been", "got", "already"});
        EN_NEXT.put("i'll", new String[]{"be", "let", "send"});
        EN_NEXT.put("you", new String[]{"are", "can", "too"});
        EN_NEXT.put("you're", new String[]{"welcome", "right", "the"});
        EN_NEXT.put("we", new String[]{"can", "are", "should"});
        EN_NEXT.put("we're", new String[]{"going", "ready", "almost"});
        EN_NEXT.put("they", new String[]{"are", "will", "have"});
        EN_NEXT.put("it's", new String[]{"okay", "great", "not"});
        EN_NEXT.put("that's", new String[]{"great", "awesome", "true"});
        EN_NEXT.put("don't", new String[]{"worry", "know", "forget"});
        EN_NEXT.put("can't", new String[]{"wait", "make", "believe"});
        EN_NEXT.put("won't", new String[]{"be", "work", "take"});
        EN_NEXT.put("see", new String[]{"you", "ya", "what"});
        EN_NEXT.put("talk", new String[]{"to", "soon", "later"});
        EN_NEXT.put("call", new String[]{"me", "you", "back"});
        EN_NEXT.put("text", new String[]{"me", "you", "later"});
        EN_NEXT.put("send", new String[]{"me", "it", "the"});
        EN_NEXT.put("let", new String[]{"me", "us", "you"});
        EN_NEXT.put("let's", new String[]{"go", "do", "meet"});
        EN_NEXT.put("going", new String[]{"to", "well", "out"});
        EN_NEXT.put("want", new String[]{"to", "some", "me"});
        EN_NEXT.put("need", new String[]{"to", "help", "some"});
        EN_NEXT.put("like", new String[]{"to", "it", "this"});
        EN_NEXT.put("love", new String[]{"you", "it", "this"});
        EN_NEXT.put("miss", new String[]{"you", "it", "this"});
        EN_NEXT.put("hope", new String[]{"you", "so", "everything"});
        EN_NEXT.put("think", new String[]{"so", "about", "it's"});
        EN_NEXT.put("know", new String[]{"what", "if", "how"});
        EN_NEXT.put("no", new String[]{"problem", "worries", "way"});
        EN_NEXT.put("of", new String[]{"course", "the", "all"});
        EN_NEXT.put("on", new String[]{"my", "the", "time"});
        EN_NEXT.put("in", new String[]{"a", "the", "touch"});
        EN_NEXT.put("at", new String[]{"the", "home", "work"});
        EN_NEXT.put("for", new String[]{"the", "you", "sure"});
        EN_NEXT.put("to", new String[]{"the", "be", "see"});
        EN_NEXT.put("with", new String[]{"you", "me", "the"});
        EN_NEXT.put("about", new String[]{"it", "that", "the"});
        EN_NEXT.put("just", new String[]{"a", "wanted", "got"});
        EN_NEXT.put("really", new String[]{"good", "appreciate", "nice"});
        EN_NEXT.put("very", new String[]{"good", "much", "nice"});
        EN_NEXT.put("so", new String[]{"much", "good", "sorry"});
        EN_NEXT.put("my", new String[]{"way", "friend", "phone"});
        EN_NEXT.put("your", new String[]{"time", "help", "day"});
        EN_NEXT.put("have", new String[]{"a", "to", "you"});
        EN_NEXT.put("a", new String[]{"great", "good", "lot"});
    }

    public static synchronized void loadUserMemory(Context ctx) {
        if (userMemoryLoaded || ctx == null) return;
        userMemoryLoaded = true;
        try {
            SharedPreferences sp = ctx.getSharedPreferences("ios27_word_memory", Context.MODE_PRIVATE);
            parseUserWords(sp.getString("words_fa", ""), USER_WORDS_FA);
            parseUserWords(sp.getString("words_en", ""), USER_WORDS_EN);
            parseUserBigrams(sp.getString("bigrams_fa", ""), USER_NEXT_FA);
            parseUserBigrams(sp.getString("bigrams_en", ""), USER_NEXT_EN);
        } catch (Throwable ignored) {}
    }

    private static void parseUserWords(String raw, Map<String, Integer> target) {
        if (raw == null || raw.isEmpty()) return;
        String[] entries = raw.split("[|]");
        for (String e : entries) {
            int sep = e.lastIndexOf(':');
            if (sep > 0) {
                String w = e.substring(0, sep);
                try {
                    int cnt = Integer.parseInt(e.substring(sep + 1));
                    target.put(w, cnt);
                } catch (Throwable ignored) {}
            }
        }
    }

    private static void parseUserBigrams(String raw, Map<String, List<String>> target) {
        if (raw == null || raw.isEmpty()) return;
        String[] entries = raw.split("[|]");
        for (String e : entries) {
            int sep = e.indexOf('=');
            if (sep > 0 && sep + 1 < e.length()) {
                String k = e.substring(0, sep);
                String[] vals = e.substring(sep + 1).split(",");
                List<String> list = new ArrayList<>();
                for (String v : vals) {
                    if (!v.isEmpty() && !list.contains(v)) list.add(v);
                }
                if (!list.isEmpty()) target.put(k, list);
            }
        }
    }

    public static synchronized void learnWord(Context ctx, String prevWord, String word, boolean isFa) {
        if (ctx == null || word == null) return;
        String w = stripTrailingPunct(word.trim());
        if (w.length() < 2 || w.length() > 28) return;
        if (isFa) w = normalizePersian(w);
        Map<String, Integer> wMap = isFa ? USER_WORDS_FA : USER_WORDS_EN;
        String wKey = isFa ? w : w.toLowerCase(Locale.US);
        Integer old = wMap.get(wKey);
        wMap.put(wKey, old == null ? 1 : Math.min(999, old + 1));
        if (wMap.size() > 220) {
            String firstKey = wMap.keySet().iterator().next();
            wMap.remove(firstKey);
        }

        if (prevWord != null && !prevWord.trim().isEmpty()) {
            String p = stripTrailingPunct(prevWord.trim());
            if (p.length() >= 1 && p.length() <= 24) {
                String pKey = isFa ? normalizePersian(p) : p.toLowerCase(Locale.US);
                if (!pKey.equals(wKey)) {
                    Map<String, List<String>> bMap = isFa ? USER_NEXT_FA : USER_NEXT_EN;
                    List<String> list = bMap.get(pKey);
                    if (list == null) {
                        list = new ArrayList<>();
                        bMap.put(pKey, list);
                    }
                    list.remove(w);
                    list.add(0, w);
                    while (list.size() > 3) list.remove(list.size() - 1);
                    if (bMap.size() > 160) {
                        String firstBk = bMap.keySet().iterator().next();
                        bMap.remove(firstBk);
                    }
                }
            }
        }

        try {
            SharedPreferences sp = ctx.getSharedPreferences("ios27_word_memory", Context.MODE_PRIVATE);
            StringBuilder wb = new StringBuilder();
            for (Map.Entry<String, Integer> en : wMap.entrySet()) {
                if (wb.length() > 0) wb.append('|');
                wb.append(en.getKey()).append(':').append(en.getValue());
            }
            Map<String, List<String>> bMap = isFa ? USER_NEXT_FA : USER_NEXT_EN;
            StringBuilder bb = new StringBuilder();
            for (Map.Entry<String, List<String>> en : bMap.entrySet()) {
                if (bb.length() > 0) bb.append('|');
                bb.append(en.getKey()).append('=');
                List<String> vals = en.getValue();
                for (int i = 0; i < vals.size(); i++) {
                    if (i > 0) bb.append(',');
                    bb.append(vals.get(i));
                }
            }
            sp.edit()
                .putString(isFa ? "words_fa" : "words_en", wb.toString())
                .putString(isFa ? "bigrams_fa" : "bigrams_en", bb.toString())
                .apply();
        } catch (Throwable ignored) {}
    }

    private static String stripTrailingPunct(String s) {
        if (s == null) return "";
        int end = s.length();
        while (end > 0) {
            char c = s.charAt(end - 1);
            if (c == '.' || c == ',' || c == '،' || c == '؟' || c == '?' || c == '!' || c == '؛' || c == ':' || c == ')' || c == '»') {
                end--;
            } else {
                break;
            }
        }
        return s.substring(0, end);
    }

    private static String stripZwnj(String s) {
        if (s == null) return "";
        return s.replace("‌", "");
    }

    public static List<String> getSuggestions(String currentWord, String prevWord, boolean isFa) {
        List<String> out = new ArrayList<>();
        String[] dict = isFa ? FA_WORDS : EN_WORDS;

        // Next-word prediction mode (cursor is at start or after space/punctuation)
        if (currentWord == null || currentWord.trim().isEmpty()) {
            if (prevWord != null && !prevWord.trim().isEmpty()) {
                String rawPrev = prevWord.trim();
                String pExact = isFa ? normalizePersian(rawPrev) : rawPrev.toLowerCase(Locale.US);
                String pClean = stripTrailingPunct(pExact);

                // 1. User's personal learned next words first
                Map<String, List<String>> uNext = isFa ? USER_NEXT_FA : USER_NEXT_EN;
                List<String> uList = uNext.get(pClean);
                if (uList != null) {
                    for (String n : uList) {
                        if (!out.contains(n)) out.add(n);
                        if (out.size() >= 3) return out;
                    }
                }

                // 2. Built-in Persian/English bigram predictions
                Map<String, String[]> nextMap = isFa ? FA_NEXT : EN_NEXT;
                String[] next = nextMap.get(pExact);
                if (next == null && !pClean.equals(pExact)) next = nextMap.get(pClean);
                if (next != null) {
                    for (String n : next) {
                        if (!out.contains(n)) out.add(n);
                        if (out.size() >= 3) return out;
                    }
                }
            }
            return out;
        }

        String w = currentWord.trim();
        String lower = isFa ? normalizePersian(w) : w.toLowerCase(Locale.US);
        String lowerNoZwnj = isFa ? stripZwnj(lower) : lower;

        // 1. Direct typo / ZWNJ dictionary hit first
        String typoFix = isFa ? FA_TYPOS.get(lower) : EN_TYPOS.get(lower);
        if (typoFix == null && isFa) typoFix = FA_TYPOS.get(lowerNoZwnj);
        if (typoFix != null && !typoFix.equals(w)) {
            out.add(matchCase(w, typoFix, isFa));
        }

        // 2. User's personal learned words matching prefix (highest frequency first)
        Map<String, Integer> uWords = isFa ? USER_WORDS_FA : USER_WORDS_EN;
        if (!uWords.isEmpty() && out.size() < 3) {
            String bestU = null;
            int bestCnt = -1;
            for (Map.Entry<String, Integer> en : uWords.entrySet()) {
                String cand = en.getKey();
                boolean matches = cand.startsWith(lower) || (isFa && stripZwnj(cand).startsWith(lowerNoZwnj));
                if (matches && !cand.equals(lower)) {
                    String formatted = matchCase(w, cand, isFa);
                    if (!out.contains(formatted) && en.getValue() > bestCnt) {
                        bestU = formatted;
                        bestCnt = en.getValue();
                    }
                }
            }
            if (bestU != null) out.add(bestU);
        }

        // 3. Exact & ZWNJ-tolerant prefix matches from dictionary
        for (String candidate : dict) {
            String cLow = isFa ? normalizePersian(candidate) : candidate.toLowerCase(Locale.US);
            boolean prefixHit = cLow.startsWith(lower) || (isFa && stripZwnj(cLow).startsWith(lowerNoZwnj));
            if (prefixHit && !cLow.equals(lower)) {
                String formatted = matchCase(w, candidate, isFa);
                if (!out.contains(formatted)) {
                    out.add(formatted);
                    if (out.size() >= 3) return out;
                }
            }
        }

        // 4. Fuzzy spell-check (Levenshtein edit distance <= 2)
        if (w.length() >= 2 && out.size() < 3) {
            int maxDist = w.length() <= 3 ? 1 : 2;
            String best1 = null, best2 = null;
            int d1 = 99, d2 = 99;
            for (String candidate : dict) {
                String cLow = isFa ? normalizePersian(candidate) : candidate.toLowerCase(Locale.US);
                if (Math.abs(cLow.length() - lower.length()) > maxDist) continue;
                int dist = editDistance(lower, cLow);
                if (dist > 0 && dist <= maxDist) {
                    String formatted = matchCase(w, candidate, isFa);
                    if (out.contains(formatted)) continue;
                    if (dist < d1) {
                        best2 = best1; d2 = d1;
                        best1 = formatted; d1 = dist;
                    } else if (dist < d2) {
                        best2 = formatted; d2 = dist;
                    }
                }
            }
            if (best1 != null && out.size() < 3) out.add(best1);
            if (best2 != null && out.size() < 3) out.add(best2);
        }

        return out;
    }

    public static String normalizePersian(String s) {
        if (s == null) return "";
        return s.replace('ي', 'ی').replace('ك', 'ک').replace('ة', 'ه');
    }

    private static String collapseRepeats(String s) {
        if (s == null || s.length() < 3) return s;
        StringBuilder sb = new StringBuilder();
        int run = 1;
        sb.append(s.charAt(0));
        for (int i = 1; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == s.charAt(i - 1)) {
                run++;
                if (run <= 2) sb.append(c);
            } else {
                run = 1;
                sb.append(c);
            }
        }
        return sb.toString();
    }

    public static String getAutoCorrection(String word, boolean isFa) {
        if (word == null) return null;
        String w = word.trim();
        if (w.length() < 2) return null;
        String lower = isFa ? normalizePersian(w) : w.toLowerCase(Locale.US);

        if (isFa ? FA_SET.contains(lower) : EN_SET.contains(lower)) {
            return null;
        }

        String direct = isFa ? FA_TYPOS.get(lower) : EN_TYPOS.get(lower);
        if (direct != null && !direct.equals(w)) {
            return matchCase(w, direct, isFa);
        }

        if (isFa) {
            String collapsed = collapseRepeats(lower);
            StringBuilder single = new StringBuilder();
            for (int i = 0; i < lower.length(); i++) {
                if (i == 0 || lower.charAt(i) != lower.charAt(i - 1)) single.append(lower.charAt(i));
            }
            String s1 = single.toString();
            if (!s1.equals(lower) && FA_SET.contains(s1)) return s1;
            if (!collapsed.equals(lower) && FA_SET.contains(collapsed)) return collapsed;
            String collapsedTypo = FA_TYPOS.get(s1);
            if (collapsedTypo != null) return collapsedTypo;
        }

        int minFuzzyLen = isFa ? 6 : 5;
        if (lower.length() >= minFuzzyLen) {
            String[] dict = isFa ? FA_WORDS : EN_WORDS;
            String best = null;
            int matches = 0;
            for (String candidate : dict) {
                String cLow = isFa ? normalizePersian(candidate) : candidate.toLowerCase(Locale.US);
                if (Math.abs(cLow.length() - lower.length()) > 1) continue;
                if (editDistance(lower, cLow) == 1) {
                    best = matchCase(w, candidate, isFa);
                    matches++;
                    if (matches > 1) return null;
                }
            }
            return best;
        }
        return null;
    }

    private static String matchCase(String typed, String replacement, boolean isFa) {
        if (isFa || typed.isEmpty() || replacement.isEmpty()) return replacement;
        if (Character.isUpperCase(typed.charAt(0)) && Character.isLowerCase(replacement.charAt(0))) {
            return Character.toUpperCase(replacement.charAt(0)) + replacement.substring(1);
        }
        return replacement;
    }

    private static int editDistance(String a, String b) {
        int n = a.length(), m = b.length();
        int[][] dp = new int[n + 1][m + 1];
        for (int i = 0; i <= n; i++) dp[i][0] = i;
        for (int j = 0; j <= m; j++) dp[0][j] = j;
        for (int i = 1; i <= n; i++) {
            for (int j = 1; j <= m; j++) {
                int cost = a.charAt(i - 1) == b.charAt(j - 1) ? 0 : 1;
                int v = Math.min(Math.min(dp[i - 1][j] + 1, dp[i][j - 1] + 1), dp[i - 1][j - 1] + cost);
                if (i > 1 && j > 1 && a.charAt(i - 1) == b.charAt(j - 2) && a.charAt(i - 2) == b.charAt(j - 1)) {
                    v = Math.min(v, dp[i - 2][j - 2] + 1);
                }
                dp[i][j] = v;
            }
        }
        return dp[n][m];
    }

    public static List<String> matchSwipe(String rawPath, boolean isFa) {
        List<String> out = new ArrayList<>();
        if (rawPath == null || rawPath.length() < 2) return out;
        String path = isFa ? normalizePersian(rawPath) : rawPath.toLowerCase(Locale.US);
        path = stripZwnj(path);
        if (path.length() < 2) return out;

        char firstC = path.charAt(0);
        char lastC = path.charAt(path.length() - 1);

        List<String> pool = new ArrayList<>();
        Map<String, Integer> uWords = isFa ? USER_WORDS_FA : USER_WORDS_EN;
        for (String uw : uWords.keySet()) pool.add(uw);
        String[] dict = isFa ? FA_WORDS : EN_WORDS;
        for (String dw : dict) pool.add(dw);

        String best1 = null, best2 = null, best3 = null;
        int s1 = -9999, s2 = -9999, s3 = -9999;

        for (String cand : pool) {
            String cNorm = isFa ? stripZwnj(normalizePersian(cand)) : cand.toLowerCase(Locale.US);
            int len = cNorm.length();
            if (len < 2) continue;

            // Must start near first swiped key and end near last swiped key
            boolean startExact = cNorm.charAt(0) == firstC;
            boolean endExact = cNorm.charAt(len - 1) == lastC;
            boolean startNear = startExact || (path.length() >= 2 && cNorm.charAt(0) == path.charAt(1));
            boolean endNear = endExact || (path.length() >= 2 && cNorm.charAt(len - 1) == path.charAt(path.length() - 2));
            if (!startNear || !endNear) continue;

            // Count ordered subsequence match inside swiped path
            int pi = 0;
            int matched = 0;
            for (int ci = 0; ci < len; ci++) {
                char target = cNorm.charAt(ci);
                int found = path.indexOf(target, pi);
                if (found >= 0) {
                    matched++;
                    pi = found + 1;
                }
            }
            // Require strong coverage of the candidate's letters
            if (matched < len - 1 && (float) matched / len < 0.72f) continue;

            int score = matched * 30;
            if (startExact) score += 45;
            if (endExact) score += 45;
            if (matched == len) score += 50;
            score -= Math.abs(path.length() - len) * 6;
            score -= (len - matched) * 35;
            if (uWords.containsKey(isFa ? normalizePersian(cand) : cand.toLowerCase(Locale.US))) {
                score += 18;
            }

            if (cand.equals(best1) || cand.equals(best2) || cand.equals(best3)) continue;
            if (score > s1) {
                best3 = best2; s3 = s2;
                best2 = best1; s2 = s1;
                best1 = cand; s1 = score;
            } else if (score > s2) {
                best3 = best2; s3 = s2;
                best2 = cand; s2 = score;
            } else if (score > s3) {
                best3 = cand; s3 = score;
            }
        }

        if (best1 != null) out.add(best1);
        if (best2 != null) out.add(best2);
        if (best3 != null) out.add(best3);
        return out;
    }
}
""",

    "src/com/ios27/liquidkeyboard/KeyboardPrefs.java": """package com.ios27.liquidkeyboard;

import android.content.Context;
import android.content.SharedPreferences;

public class KeyboardPrefs {
    private final SharedPreferences prefs;

    public KeyboardPrefs(Context context) {
        prefs = context.getSharedPreferences("ios27_keyboard_prefs", Context.MODE_PRIVATE);
    }

    public String getThemeMode() { return prefs.getString("theme_mode", "auto"); }
    public void setThemeMode(String v) { prefs.edit().putString("theme_mode", v).apply(); }

    public boolean isEffectiveDark(Context ctx) {
        String mode = getThemeMode();
        if ("dark".equals(mode)) return true;
        if ("light".equals(mode)) return false;
        int nightMask = ctx.getResources().getConfiguration().uiMode & android.content.res.Configuration.UI_MODE_NIGHT_MASK;
        return nightMask == android.content.res.Configuration.UI_MODE_NIGHT_YES;
    }

    public String getColorTheme() { return prefs.getString("color_theme", "default"); }
    public void setColorTheme(String v) { prefs.edit().putString("color_theme", v).apply(); }

    public boolean isAutocorrectEnabled() { return prefs.getBoolean("autocorrect_enabled", true); }
    public void setAutocorrectEnabled(boolean v) { prefs.edit().putBoolean("autocorrect_enabled", v).apply(); }

    public boolean isDark() { return prefs.getBoolean("dark_mode", true); }
    public void setDark(boolean v) { prefs.edit().putBoolean("dark_mode", v).apply(); }

    public boolean isNumberRowEnabled() { return prefs.getBoolean("number_row", true); }
    public void setNumberRowEnabled(boolean v) { prefs.edit().putBoolean("number_row", v).apply(); }

    public boolean isPopupEnabled() { return prefs.getBoolean("popup_enabled", true); }
    public void setPopupEnabled(boolean v) { prefs.edit().putBoolean("popup_enabled", v).apply(); }

    public boolean isSoundEnabled() { return prefs.getBoolean("sound_enabled", true); }
    public void setSoundEnabled(boolean v) { prefs.edit().putBoolean("sound_enabled", v).apply(); }

    public boolean isHapticEnabled() { return prefs.getBoolean("haptic_enabled", true); }
    public void setHapticEnabled(boolean v) { prefs.edit().putBoolean("haptic_enabled", v).apply(); }

    public int getGlassIntensity() { return prefs.getInt("glass_intensity", 78); }
    public void setGlassIntensity(int v) {
        int clamped = Math.max(30, Math.min(100, v));
        prefs.edit().putInt("glass_intensity", clamped).apply();
    }

    public int getKeyboardSize() { return prefs.getInt("keyboard_size", 100); }
    public void setKeyboardSize(int v) {
        int clamped = Math.max(75, Math.min(130, v));
        prefs.edit().putInt("keyboard_size", clamped).apply();
    }

    public String getLanguage() { return prefs.getString("lang", "fa"); }
    public void setLanguage(String v) { prefs.edit().putString("lang", v).apply(); }

    public String getFontMode() { return prefs.getString("font_mode", "system"); }
    public void setFontMode(String v) { prefs.edit().putString("font_mode", v).apply(); }

    public int getKeyHeight() { return prefs.getInt("key_height", prefs.getInt("key_size", 100)); }
    public void setKeyHeight(int v) {
        int clamped = Math.max(70, Math.min(140, v));
        prefs.edit().putInt("key_height", clamped).apply();
    }

    public int getKeyWidth() { return prefs.getInt("key_width", 100); }
    public void setKeyWidth(int v) {
        int clamped = Math.max(70, Math.min(125, v));
        prefs.edit().putInt("key_width", clamped).apply();
    }

    public boolean isSwipeEnabled() { return prefs.getBoolean("swipe_typing", true); }
    public void setSwipeEnabled(boolean v) { prefs.edit().putBoolean("swipe_typing", v).apply(); }

    public int getFontSize() { return prefs.getInt("font_size", 100); }
    public void setFontSize(int v) {
        int clamped = Math.max(75, Math.min(140, v));
        prefs.edit().putInt("font_size", clamped).apply();
    }

    public boolean isTopBarEnabled() { return prefs.getBoolean("show_top_bar", false); }
    public boolean isBottomRowBordersEnabled() { return prefs.getBoolean("bottom_row_borders", false); }
    public void setBottomRowBordersEnabled(boolean v) { prefs.edit().putBoolean("bottom_row_borders", v).apply(); }
    public String getUiLanguage() { return prefs.getString("ui_language", "fa"); }
    public void setUiLanguage(String lang) { prefs.edit().putString("ui_language", lang).apply(); }
    public int getHapticStrength() { return prefs.getInt("haptic_strength", 55); }
    public void setHapticStrength(int v) { prefs.edit().putInt("haptic_strength", Math.max(10, Math.min(100, v))).apply(); }
    public String getTouchEffect() { return prefs.getString("touch_effect", "ripple"); }
    public void setTouchEffect(String v) { prefs.edit().putString("touch_effect", v).apply(); }
    public String getLightEffectLayer() { return prefs.getString("light_effect_layer", "over"); }
    public void setLightEffectLayer(String v) { prefs.edit().putString("light_effect_layer", v).apply(); }

    public String exportToJson() throws Exception {
        org.json.JSONObject root = new org.json.JSONObject();
        root.put("app", "i-keyboard");
        root.put("version", 32);
        org.json.JSONObject mapObj = new org.json.JSONObject();
        java.util.Map<String, ?> all = prefs.getAll();
        for (java.util.Map.Entry<String, ?> e : all.entrySet()) {
            Object val = e.getValue();
            if (val == null) continue;
            org.json.JSONObject item = new org.json.JSONObject();
            if (val instanceof Boolean) {
                item.put("t", "b"); item.put("v", val);
            } else if (val instanceof Integer) {
                item.put("t", "i"); item.put("v", val);
            } else if (val instanceof Long) {
                item.put("t", "l"); item.put("v", val);
            } else if (val instanceof Float) {
                item.put("t", "f"); item.put("v", ((Float) val).doubleValue());
            } else if (val instanceof String) {
                item.put("t", "s"); item.put("v", val);
            } else {
                continue;
            }
            mapObj.put(e.getKey(), item);
        }
        root.put("prefs", mapObj);
        return root.toString(2);
    }

    public boolean importFromJson(String json) {
        try {
            org.json.JSONObject root = new org.json.JSONObject(json);
            if (!"i-keyboard".equals(root.optString("app"))) return false;
            org.json.JSONObject mapObj = root.optJSONObject("prefs");
            if (mapObj == null) return false;
            SharedPreferences.Editor ed = prefs.edit();
            java.util.Iterator<String> keys = mapObj.keys();
            int count = 0;
            while (keys.hasNext()) {
                String k = keys.next();
                org.json.JSONObject item = mapObj.optJSONObject(k);
                if (item == null) continue;
                String t = item.optString("t");
                if ("b".equals(t)) {
                    ed.putBoolean(k, item.optBoolean("v"));
                    count++;
                } else if ("i".equals(t)) {
                    ed.putInt(k, item.optInt("v"));
                    count++;
                } else if ("l".equals(t)) {
                    ed.putLong(k, item.optLong("v"));
                    count++;
                } else if ("f".equals(t)) {
                    ed.putFloat(k, (float) item.optDouble("v"));
                    count++;
                } else if ("s".equals(t)) {
                    ed.putString(k, item.optString("v"));
                    count++;
                }
            }
            if (count == 0) return false;
            ed.commit();
            return true;
        } catch (Throwable t) {
            return false;
        }
    }
    public void setTopBarEnabled(boolean v) { prefs.edit().putBoolean("show_top_bar", v).apply(); }

    public boolean isSuggestionsEnabled() { return prefs.getBoolean("show_suggestions", true); }
    public void setSuggestionsEnabled(boolean v) { prefs.edit().putBoolean("show_suggestions", v).apply(); }

    public String getLayoutStyle() { return prefs.getString("layout_style", "ios"); }
    public void setLayoutStyle(String v) { prefs.edit().putString("layout_style", v).apply(); }

    public String getGlassStyle() { return prefs.getString("glass_style", "frosted"); }
    public void setGlassStyle(String v) { prefs.edit().putString("glass_style", v).apply(); }

    public SharedPreferences raw() { return prefs; }
}
""",

    "src/com/ios27/liquidkeyboard/KeyboardLayouts.java": """package com.ios27.liquidkeyboard;

import java.util.HashMap;
import java.util.Map;

public class KeyboardLayouts {

    public static final String[] NUMBER_ROW_EN = {"1", "2", "3", "4", "5", "6", "7", "8", "9", "0"};
    public static final String[] NUMBER_ROW_FA = {"۱", "۲", "۳", "۴", "۵", "۶", "۷", "۸", "۹", "۰"};

    public static final String[] QUICK_EMOJIS = {"🤩", "🥹", "🔥", "🙏", "🍿", "❤️", "✅", "😂"};

    public static final String[][] FA_ALPHA = {
        {"ض", "ص", "ث", "ق", "ف", "غ", "ع", "ه", "خ", "ح", "ج"},
        {"ش", "س", "ی", "ب", "ل", "ا", "ت", "ن", "م", "ک", "گ"},
        {"SHIFT", "ظ", "ط", "ز", "ر", "ذ", "د", "پ", "و", "چ", "BACKSPACE"}
    };

    public static final String[][] FA_ALPHA_GBOARD = {
        {"ض", "ص", "ث", "ق", "ف", "غ", "ع", "ه", "خ", "ح", "ج"},
        {"ش", "س", "ی", "ب", "ل", "ا", "ت", "ن", "م", "ک", "گ"},
        {"SHIFT", "ظ", "ط", "ز", "ر", "ذ", "د", "پ", "و", "چ", "BACKSPACE"}
    };

    public static final String[][] FA_ALPHA_SAMSUNG = {
        {"ض", "ص", "ث", "ق", "ف", "غ", "ع", "ه", "خ", "ح", "ج", "چ"},
        {"ش", "س", "ی", "ب", "ل", "ا", "ت", "ن", "م", "ک", "گ"},
        {"SHIFT", "ظ", "ط", "ز", "ر", "ذ", "د", "پ", "و", "BACKSPACE"}
    };

    public static final String[][] FA_ALPHA_SONY = {
        {"ض", "ص", "ث", "ق", "ف", "غ", "ع", "ه", "خ", "ح", "ج"},
        {"ش", "س", "ی", "ب", "ل", "ا", "ت", "ن", "م", "ک", "گ"},
        {"SHIFT", "ظ", "ط", "ز", "ر", "ذ", "د", "پ", "و", "چ", "ژ", "BACKSPACE"}
    };

    public static final String[][] FA_ALPHA_SHIFT = {
        {"ْ", "ٌ", "ٍ", "ً", "ُ", "ِ", "َ", "ّ", "ژ", "ة", "ؤ"},
        {"ئ", "إ", "أ", "آ", "ء", "«", "»", ":", "؛", "،", "ـ"},
        {"SHIFT", "ZWNJ", "؟", "!", ".", "«", "»", "(", ")", "﷼", "BACKSPACE"}
    };

    public static final String[][] FA_NUM = {
        {"۱", "۲", "۳", "۴", "۵", "۶", "۷", "۸", "۹", "۰"},
        {"-", "/", ":", "؛", "(", ")", "﷼", "«", "»", "،"},
        {"SYM", ".", "؟", "!", "،", "ZWNJ", "@", "#", "BACKSPACE"}
    };

    public static final String[][] FA_SYM = {
        {"[", "]", "{", "}", "#", "%", "^", "*", "+", "="},
        {"_", "\\\\", "|", "~", "<", ">", "€", "£", "¥", "•"},
        {"NUM", ".", "؟", "!", "'", "\\"", "÷", "×", "BACKSPACE"}
    };

    public static final String[][] EN_ALPHA = {
        {"q", "w", "e", "r", "t", "y", "u", "i", "o", "p"},
        {"a", "s", "d", "f", "g", "h", "j", "k", "l"},
        {"SHIFT", "z", "x", "c", "v", "b", "n", "m", "BACKSPACE"}
    };

    public static final String[][] EN_NUM = {
        {"1", "2", "3", "4", "5", "6", "7", "8", "9", "0"},
        {"-", "/", ":", ";", "(", ")", "$", "&", "@", "\\""},
        {"SYM", ".", ",", "?", "!", "'", "BACKSPACE"}
    };

    public static final String[][] EN_SYM = {
        {"[", "]", "{", "}", "#", "%", "^", "*", "+", "="},
        {"_", "\\\\", "|", "~", "<", ">", "€", "£", "¥", "•"},
        {"NUM", ".", ",", "?", "!", "'", "BACKSPACE"}
    };

    public static final String[][] NUMPAD_LATIN = {
        {"1", "2", "3", "-"},
        {"4", "5", "6", "+"},
        {"7", "8", "9", "BACKSPACE"},
        {"DIGIT_LANG", "0", ".", "RETURN"}
    };

    public static final String[][] NUMPAD_PERSIAN = {
        {"۱", "۲", "۳", "-"},
        {"۴", "۵", "۶", "+"},
        {"۷", "۸", "۹", "BACKSPACE"},
        {"DIGIT_LANG", "۰", ".", "RETURN"}
    };

    public static final Map<String, String[]> ALTERNATES = new HashMap<>();
    static {
        ALTERNATES.put("ا", new String[]{"آ", "أ", "إ"});
        ALTERNATES.put("ه", new String[]{"ة", "هٔ", "ۀ"});
        ALTERNATES.put("ی", new String[]{"ئ", "ي", "ى"});
        ALTERNATES.put("و", new String[]{"ؤ"});
        ALTERNATES.put("ک", new String[]{"ك"});
        ALTERNATES.put("ز", new String[]{"ژ"});
        ALTERNATES.put("a", new String[]{"à", "á", "â", "ä"});
        ALTERNATES.put("e", new String[]{"è", "é", "ê", "ë"});
        ALTERNATES.put("i", new String[]{"ì", "í", "î", "ï"});
        ALTERNATES.put("o", new String[]{"ò", "ó", "ô", "ö"});
        ALTERNATES.put("u", new String[]{"ù", "ú", "û", "ü"});
    }

    public static final String[] FA_SUGGESTIONS = {
        "سلام", "ممنون", "چطوری؟", "عالیه", "خوبی", "مرسی", "باشه", "حتماً",
        "لطفاً", "ببخشید", "می‌خوام", "می‌شه", "امروز", "فردا", "دوست", "خیلی"
    };

    public static final String[] EN_SUGGESTIONS = {
        "The", "To", "the", "Hello", "Thanks", "Awesome", "Good", "Morning",
        "Great", "Sure", "Please", "Today", "Tomorrow", "Love"
    };

    public static final String[] EMOJI_TAB_ICONS = {"🕒", "😀", "👋", "🐶", "🍕", "✈️", "⚽", "💡"};
    public static final String[] EMOJI_TITLES_EN = {
        "Recents", "Smileys & Emotion", "People & Gestures", "Animals & Nature",
        "Food & Drink", "Travel & Places", "Activities & Sports", "Objects, Symbols & Flags"
    };
    public static final String[] EMOJI_TITLES_FA = {
        "اخیر", "چهره و احساس", "افراد و دست‌ها", "حیوانات و طبیعت",
        "خوراکی و نوشیدنی", "سفر و مکان‌ها", "ورزش و سرگرمی", "اشیا، نمادها و پرچم‌ها"
    };

    public static final String[][] EMOJI_CATS = {
        {"🤩", "🥹", "🔥", "🙏", "🍿", "❤️", "✅", "😂", "😍", "✨", "👍", "😭", "😎", "🥰", "🎉", "💯", "🤝", "🫶", "🤍", "🌹", "☕", "📱", "🚀", "🥳"},
        {
            "😀","😃","😄","😁","😆","😅","🤣","😂","🙂","🙃","🫠","😉","😊","😇","🥰","😍","🤩","😘","😗","☺️","😚","😙","🥲","😋",
            "😛","😜","🤪","😝","🤑","🤗","🤭","🫢","🫣","🤫","🤔","🫡","🤐","🤨","😐","😑","😶","🫥","😏","😒","🙄","😬","😮‍💨","🤥",
            "😌","😔","😪","🤤","😴","😷","🤒","🤕","🤢","🤮","🤧","🥵","🥶","🥴","😵","😵‍💫","🤯","🤠","🥳","🥸","😎","🤓","🧐","😕",
            "🫤","😟","🙁","☹️","😮","😯","😲","😳","🥺","🥹","😦","😧","😨","😰","😥","😢","😭","😱","😖","😣","😞","😓","😩","😫",
            "🥱","😤","😡","😠","🤬","😈","👿","💀","☠️","💩","🤡","👹","👺","👻","👽","👾","🤖","😺","😸","😹","😻","😼","😽","🙀",
            "😿","😾","🙈","🙉","🙊","💋","💌","💘","💝","💖","💗","💓","💞","💕","💟","❣️","💔","❤️‍🔥","❤️‍🩹","❤️","🩷","🧡","💛","💚",
            "💙","🩵","💜","🤎","🖤","🩶","🤍","💯","💢","💥","💫","💦","💨","🕳️","💬","👁️‍🗨️","🗨️","🗯️","💭","💤"
        },
        {
            "👋","🤚","🖐️","✋","🖖","🫱","🫲","🫳","🫴","👌","🤌","🤏","✌️","🤞","🫰","🤟","🤘","🤙","👈","👉","👆","🖕","👇","☝️",
            "🫵","👍","👎","✊","👊","🤛","🤜","👏","🙌","🫶","👐","🤲","🤝","🙏","✍️","💅","🤳","💪","🦾","🦿","🦵","🦶","👂","🦻",
            "👃","🧠","🫀","🫁","🦷","🦴","👀","👁️","👅","👄","🫦","👶","🧒","👦","👧","🧑","👱","👨","🧔","👩","🧓","👴","👵","🙍",
            "🙎","🙅","🙆","💁","🙋","🧏","🙇","🤦","🤷","👮","🕵️","💂","🥷","👷","🤴","👸","👳","👲","🧕","🤵","👰","🤰","🤱","👼",
            "🎅","🤶","🦸","🦹","🧙","🧚","🧛","🧜","🧝","🧞","🧟","💆","💇","🚶","🧍","🧎","🏃","💃","🕺","👯","🧖","🧗","🤺","🏇",
            "⛷️","🏂","🏌️","🏄","🚣","🏊","⛹️","🏋️","🚴","🚵","🤸","🤼","🤽","🤾","🤹","🧘","🛀","🛌","👫","👬","👭","💏","💑","🫂","👪"
        },
        {
            "🐶","🐱","🐭","🐹","🐰","🦊","🐻","🐼","🐻‍❄️","🐨","🐯","🦁","🐮","🐷","🐽","🐸","🐵","🐔","🐧","🐦","🐤","🐣","🐥","🦆",
            "🦅","🦉","🦇","🐺","🐗","🐴","🦄","🐝","🪱","🐛","🦋","🐌","🐞","🐜","🪰","🪲","🪳","🦟","🦗","🕷️","🕸️","🦂","🐢","🐍",
            "🦎","🦖","🦕","🐙","🦑","🦐","🦞","🦀","🪸","🐡","🐠","🐟","🐬","🐳","🐋","🦈","🐊","🐅","🐆","🦓","🦍","🦧","🦣","🐘",
            "🦛","🦏","🐪","🐫","🦒","🦘","🦬","🐃","🐂","🐄","🐎","🐖","🐏","🐑","🦙","🐐","🦌","🐕","🐩","🦮","🐈","🐓","🦃","🦚",
            "🦜","🦢","🦩","🕊️","🐇","🦝","🦨","🦡","🦫","🦦","🦥","🐁","🐀","🐿️","🦔","🐾","🐉","🐲","🌵","🎄","🌲","🌳","🌴","🪵",
            "🌱","🌿","☘️","🍀","🎍","🪴","🎋","🍃","🍂","🍁","🍄","🐚","🪨","🌾","💐","🌷","🌹","🥀","🪷","🌺","🌸","🌼","🌻","🌞",
            "🌝","🌛","🌜","🌚","🌕","🌖","🌗","🌘","🌑","🌒","🌓","🌔","🌙","🌎","🌍","🌏","🪐","💫","⭐","🌟","✨","⚡","☄️","💥",
            "🔥","🌪️","🌈","☀️","🌤️","⛅","🌥️","☁️","🌦️","🌧️","⛈️","🌩️","🌨️","❄️","☃️","⛄","🌬️","💨","💧","💦","🫧","☔","☂️","🌊","🌫️"
        },
        {
            "🍏","🍎","🍐","🍊","🍋","🍌","🍉","🍇","🍓","🫐","🍈","🍒","🍑","🥭","🍍","🥥","🥝","🍅","🍆","🥑","🥦","🥬","🥒","🌶️",
            "🫑","🌽","🥕","🫒","🧄","🧅","🥔","🍠","🥐","🥯","🍞","🥖","🥨","🧀","🥚","🍳","🧈","🥞","🧇","🥓","🥩","🍗","🍖","🦴",
            "🌭","🍔","🍟","🍕","🫓","🥪","🥙","🧆","🌮","🌯","🫔","🥗","🥘","🫕","🥫","🍝","🍜","🍲","🍛","🍣","🍱","🥟","🦪","🍤",
            "🍙","🍚","🍘","🍥","🥠","🥮","🍢","🍡","🍧","🍨","🍦","🥧","🧁","🍰","🎂","🍮","🍭","🍬","🍫","🍿","🍩","🍪","🌰","🥜",
            "🫘","🍯","🥛","🍼","🫖","☕","🍵","🧃","🥤","🧋","🍶","🍺","🍻","🥂","🍷","🥃","🍸","🍹","🧉","🍾","🧊","🥄","🍴","🍽️","🥣"
        },
        {
            "🚗","🚕","🚙","🚌","🚎","🏎️","🚓","🚑","🚒","🚐","🛻","🚚","🚛","🚜","🦯","🦽","🦼","🛴","🚲","🛵","🏍️","🛺","🚨","🚔",
            "🚍","🚘","🚖","🚡","🚠","🚟","🚃","🚋","🚞","🚝","🚄","🚅","🚈","🚂","🚆","🚇","🚊","🚉","✈️","🛫","🛬","🛩️","💺","🛰️",
            "🚀","🛸","🚁","🛶","⛵","🚤","🛥️","🛳️","⛴️","🚢","⚓","🪝","⛽","🚧","🚦","🚥","🚏","🗺️","🗿","🗽","🗼","🏰","🏯","🏟️",
            "🎡","🎢","🎠","⛲","⛱️","🏖️","🏝️","🏜️","🌋","⛰️","🏔️","🗻","🏕️","⛺","🛖","🏠","🏡","🏘️","🏚️","🏗️","🏭","🏢","🏬","🏣",
            "🏤","🏥","🏦","🏨","🏪","🏫","🏩","💒","🏛️","⛪","🕌","🕍","🛕","🕋","⛩️","🛤️","🛣️","🗾","🎑","🏞️","🌅","🌄","🌠","🎇",
            "🎆","🌇","🌆","🏙️","🌃","🌌","🌉","🌁","⌚","🧭","⏰","⏱️","⏲️","🕰️"
        },
        {
            "⚽","🏀","🏈","⚾","🥎","🎾","🏐","🏉","🥏","🎱","🪀","🏓","🏸","🏒","🏑","🥍","🏏","🪃","🥅","⛳","🪁","🏹","🎣","🤿",
            "🥊","🥋","🎽","🛹","🛼","🛷","⛸️","🥌","🎿","⛷️","🏂","🪂","🏋️","🤼","🤸","⛹️","🤺","🤾","🏌️","🏇","🧘","🏄","🏊","🤽",
            "🚣","🧗","🚵","🚴","🏆","🥇","🥈","🥉","🏅","🎖️","🏵️","🎗️","🎫","🎟️","🎪","🤹","🎭","🩰","🎨","🎬","🎤","🎧","🎼","🎹",
            "🥁","🪘","🎷","🎺","🪗","🎸","🪕","🎻","🎲","♟️","🎯","🎳","🎮","🎰","🧩","🎉","🎊","🎈","🎁","🎀","🪅","🪩","🎇","🎆"
        },
        {
            "📱","📲","💻","⌨️","🖥️","🖨️","🖱️","🖲️","🕹️","🗜️","💽","💾","💿","📀","📼","📷","📸","📹","🎥","📽️","🎞️","📞","☎️","📟",
            "📠","📺","📻","🎙️","🎚️","🎛️","🧭","⏱️","⏲️","⏰","🕰️","⌛","⏳","📡","🔋","🪫","🔌","💡","🔦","🕯️","🪔","🧯","🛢️","💸",
            "💵","💴","💶","💷","🪙","💰","💳","💎","⚖️","🪜","🧰","🪛","🔧","🔨","⚒️","🛠️","⛏️","🪚","🔩","⚙️","🪤","🧱","⛓️","🧲",
            "🔫","💣","🧨","🪓","🔪","🗡️","⚔️","🛡️","🚬","⚰️","🪦","⚱️","🏺","🔮","📿","🧿","🪬","💈","⚗️","🔭","🔬","🕳️","🩹","🩺",
            "💊","💉","🩸","🧬","🦠","🧫","🧪","🌡️","🧹","🪠","🧺","🧻","🚽","🚰","🚿","🛁","🧼","🪥","🪒","🧽","🪣","🧴","🛎️","🔑",
            "🗝️","🚪","🪑","🛋️","🛏️","🛌","🧸","🪆","🖼️","🪞","🪟","🛍️","🛒","🎁","🎈","🎏","🎀","🪄","🪅","🎊","🎉","✉️","📩","📨",
            "📧","💌","📥","📤","📦","🏷️","🪧","📪","📫","📬","📭","📮","📯","📜","📃","📄","📑","🧾","📊","📈","📉","🗒️","🗓️","📆",
            "📅","🗑️","📇","🗃️","🗳️","🗄️","📋","📁","📂","🗂️","🗞️","📰","📓","📔","📒","📕","📗","📘","📙","📚","📖","🔖","🧷","🔗",
            "📎","🖇️","📐","📏","🧮","📌","📍","✂️","🖊️","🖋️","✒️","🖌️","🖍️","📝","✏️","🔍","🔎","🔏","🔐","🔒","🔓",
            "✅","☑️","✔️","❌","❎","➕","➖","➗","✖️","♾️","💲","💱","™️","©️","®️","〰️","➰","➿","🔚","🔙","🔛","🔝","🔜","🔴",
            "🟠","🟡","🟢","🔵","🟣","⚫","⚪","🟤","🔺","🔻","🔸","🔹","🔶","🔷","🔳","🔲","▪️","▫️","◾","◽","◼️","◻️","🟥","🟧",
            "🟨","🟩","🟦","🟪","⬛","⬜","🟫","🔔","🔕","🎵","🎶","🔊","🔉","🔈","🔇","📢","📣","⚠️","🚸","⛔","🚫","🚳","🚭","🚯",
            "🚱","🚷","📵","🔞","☢️","☣️","⬆️","↗️","➡️","↘️","⬇️","↙️","⬅️","↖️","↕️","↔️","↩️","↪️","⤴️","⤵️","🔃","🔄","🔀","🔁",
            "🇮🇷","🇺🇸","🇬🇧","🇨🇦","🇩🇪","🇫🇷","🇮🇹","🇪🇸","🇹🇷","🇦🇪","🇸🇦","🇯🇵","🇰🇷","🇨🇳","🇮🇳","🇷🇺","🇧🇷","🇦🇺","🇸🇪","🇨🇭","🇳🇱","🇺🇦","🇵🇸","🏳️"
        }
    };

    public static final String[] EMOJI_FILTER_EN = {"All", "Laugh", "Love", "Fire", "Hands", "Party"};
    public static final String[] EMOJI_FILTER_FA = {"همه", "خنده", "عشق", "داغ", "دست", "جشن"};
    public static final String[][] EMOJI_FILTER_SETS = {
        null,
        {"😂", "🤣", "😄", "😁", "😆", "😅", "😜", "🤪", "😋", "😊", "😉", "🥹"},
        {"❤️", "🥰", "😍", "😘", "🩷", "💖", "💘", "🫶", "🤍", "💕", "🌹", "🥹"},
        {"🔥", "✨", "💯", "⚡", "🌟", "🤩", "😎", "🚀", "💥", "👑", "🏆", "💫"},
        {"👋", "👍", "👏", "🙌", "🙏", "🤝", "✌️", "👌", "🤌", "🫶", "💪", "🤙"},
        {"🥳", "🎉", "🎈", "🎁", "🍿", "🎂", "🍰", "🥂", "🎶", "✨", "🏆", "🎊"}
    };
}
""",

    "src/com/ios27/liquidkeyboard/MainActivity.java": """package com.ios27.liquidkeyboard;

import android.Manifest;
import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.provider.Settings;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.view.Window;
import android.view.animation.DecelerateInterpolator;
import android.view.inputmethod.InputMethodInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import java.util.List;

public class MainActivity extends Activity {
    private static final int REQ_BACKUP_SETTINGS = 4001;
    private static final int REQ_RESTORE_SETTINGS = 4002;

    private KeyboardPrefs prefs;
    private LinearLayout mainRoot;
    private ScrollView pageHome, subPageScroll;
    private LinearLayout subPageWrapper;
    private LinearLayout pageSetup, pageAppearance, pageLayout, pageTyping, pageFeedback, pageVoice, pageBackup;
    private LinearLayout[] subPages;
    private int currentSubPage = -1;

    private TextView tvAppTitle, btnUiFa, btnUiEn, tvSubPageTitle, tvSubBack;
    private LinearLayout langSwitchPill, searchBarBox, btnSubBack, floatingTestBar;
    private ImageView ivSearchIcon, ivSubBackArrow;
    private EditText etSearchSettings, etTestArea, etPinTest;
    private ImageButton fabKeyboard, btnCloseTestBar;

    // Home grouped cards & rows
    private TextView tvGrpKeyboard, tvGrpLook, tvGrpTools;
    private LinearLayout groupCardKeyboard, groupCardLook, groupCardTools;
    private LinearLayout rowNavSetup, rowNavLayout, rowNavTyping, rowNavAppearance, rowNavFeedback, rowNavVoice, rowNavBackup;
    private TextView tvNavSetup, tvNavLayout, tvNavTyping, tvNavAppearance, tvNavFeedback, tvNavVoice, tvNavBackup;
    private TextView tvValSetup, tvValLayout, tvValTyping, tvValAppearance, tvValFeedback, tvValVoice, tvValBackup;
    private FrameLayout[] iconBgs;
    private ImageView[] rowIcons, rowChevrons;

    // Sub-page cards & preview
    private LinearLayout[] subCards;
    private LinearLayout previewCardOuter, previewMiniKeyboard;
    private LinearLayout segThemeTrack, segGlassTrack, segLayoutTrack, segFontTrack, segLightLayerTrack;
    private TextView tvMiniBadge, mk1, mk2, mk3, mk4, mk5, mk6, mk7, mk8, mk123, mkSpace, mkGo;
    private TextView tvSubSecSetup, tvSetupStatusDetail, tvPreviewHeader, tvThemeStyleHeader;
    private TextView tvThemeModeTitle, tvGlassStyleTitle, tvColorPaletteTitle, tvTouchFxTitle, tvLightLayerTitle, tvGlassLabel;
    private TextView tvLayoutStyleTitle, tvKeyHeightLabel, tvKeyWidthLabel, tvSizeLabel;
    private TextView tvFontTitle, tvFontSizeLabel, tvHapticStrengthLabel, tvVoiceDesc, tvBackupTitle;
    private TextView tvSwNumberRow, tvSwTopBar, tvSwBottomBorders, tvSwAutocorrect, tvSwSuggestions, tvSwSwipe, tvSwPopup, tvSwSound, tvSwHaptic;

    private Button btnEnable, btnSelect, btnMicPermission, btnBackupSettings, btnRestoreSettings;
    private Button btnThemeAuto, btnThemeDark, btnThemeLight;
    private Button btnGlassFrosted, btnGlassCrystal, btnGlassNeon, btnGlassSmoked;
    private Button btnLayoutIos, btnLayoutGboard, btnLayoutSamsung, btnLayoutSony;
    private Button btnFontSystem, btnFontIos;
    private Button btnFxNone, btnFxRipple, btnFxGlow, btnFxSparks, btnFxStarburst, btnFxRainbow, btnFxIce, btnFxShatter;
    private Button btnLayerOver, btnLayerUnder;

    private SeekBar seekGlass, seekKeyHeight, seekKeyWidth, seekSize, seekFontSize, seekHapticStrength;
    private Switch switchNumberRow, switchTopBar, switchBottomBorders, switchAutocorrect, switchSuggestions, switchSwipe, switchPopup, switchSound, switchHaptic;
    private LinearLayout colorSwatchesRow;
    private View[] dividers;

    private final String[] colorKeys = {"default", "ocean", "purple", "rose", "emerald", "amber", "aurora", "sunset", "mint", "obsidian"};
    private final String[] colorHex = {"#0A84FF", "#00B4D8", "#BF5AF2", "#FF375F", "#30D158", "#FF9F0A", "#5E5CE6", "#FF6B4A", "#2EE6C5", "#3A3A44"};

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        prefs = new KeyboardPrefs(this);

        bindViews();
        wireNavigation();
        wireSettingsControls();
        applyUiLanguage();
        updateThemeAndColorUI(prefs.isEffectiveDark(this));
        updateKeyboardStatus();
    }

    private void bindViews() {
        mainRoot = findViewById(R.id.mainRoot);
        pageHome = findViewById(R.id.pageHome);
        subPageWrapper = findViewById(R.id.subPageWrapper);
        subPageScroll = findViewById(R.id.subPageScroll);

        pageSetup = findViewById(R.id.pageSetup);
        pageAppearance = findViewById(R.id.pageAppearance);
        pageLayout = findViewById(R.id.pageLayout);
        pageTyping = findViewById(R.id.pageTyping);
        pageFeedback = findViewById(R.id.pageFeedback);
        pageVoice = findViewById(R.id.pageVoice);
        pageBackup = findViewById(R.id.pageBackup);
        subPages = new LinearLayout[]{pageSetup, pageLayout, pageTyping, pageAppearance, pageFeedback, pageVoice, pageBackup};

        tvAppTitle = findViewById(R.id.tvAppTitle);
        langSwitchPill = findViewById(R.id.langSwitchPill);
        btnUiFa = findViewById(R.id.btnUiFa);
        btnUiEn = findViewById(R.id.btnUiEn);
        searchBarBox = findViewById(R.id.searchBarBox);
        ivSearchIcon = findViewById(R.id.ivSearchIcon);
        etSearchSettings = findViewById(R.id.etSearchSettings);

        tvSubPageTitle = findViewById(R.id.tvSubPageTitle);
        btnSubBack = findViewById(R.id.btnSubBack);
        ivSubBackArrow = findViewById(R.id.ivSubBackArrow);
        tvSubBack = findViewById(R.id.tvSubBack);

        floatingTestBar = findViewById(R.id.floatingTestBar);
        etTestArea = findViewById(R.id.etTestArea);
        btnCloseTestBar = findViewById(R.id.btnCloseTestBar);
        fabKeyboard = findViewById(R.id.fabKeyboard);

        tvGrpKeyboard = findViewById(R.id.tvGrpKeyboard);
        tvGrpLook = findViewById(R.id.tvGrpLook);
        tvGrpTools = findViewById(R.id.tvGrpTools);
        groupCardKeyboard = findViewById(R.id.groupCardKeyboard);
        groupCardLook = findViewById(R.id.groupCardLook);
        groupCardTools = findViewById(R.id.groupCardTools);

        rowNavSetup = findViewById(R.id.rowNavSetup);
        rowNavLayout = findViewById(R.id.rowNavLayout);
        rowNavTyping = findViewById(R.id.rowNavTyping);
        rowNavAppearance = findViewById(R.id.rowNavAppearance);
        rowNavFeedback = findViewById(R.id.rowNavFeedback);
        rowNavVoice = findViewById(R.id.rowNavVoice);
        rowNavBackup = findViewById(R.id.rowNavBackup);

        tvNavSetup = findViewById(R.id.tvNavSetup);
        tvNavLayout = findViewById(R.id.tvNavLayout);
        tvNavTyping = findViewById(R.id.tvNavTyping);
        tvNavAppearance = findViewById(R.id.tvNavAppearance);
        tvNavFeedback = findViewById(R.id.tvNavFeedback);
        tvNavVoice = findViewById(R.id.tvNavVoice);
        tvNavBackup = findViewById(R.id.tvNavBackup);

        tvValSetup = findViewById(R.id.tvValSetup);
        tvValLayout = findViewById(R.id.tvValLayout);
        tvValTyping = findViewById(R.id.tvValTyping);
        tvValAppearance = findViewById(R.id.tvValAppearance);
        tvValFeedback = findViewById(R.id.tvValFeedback);
        tvValVoice = findViewById(R.id.tvValVoice);
        tvValBackup = findViewById(R.id.tvValBackup);

        iconBgs = new FrameLayout[]{
                findViewById(R.id.iconBgSetup), findViewById(R.id.iconBgLayout), findViewById(R.id.iconBgTyping),
                findViewById(R.id.iconBgAppearance), findViewById(R.id.iconBgFeedback), findViewById(R.id.iconBgVoice), findViewById(R.id.iconBgBackup)
        };
        rowIcons = new ImageView[]{
                findViewById(R.id.ivIconSetup), findViewById(R.id.ivIconLayout), findViewById(R.id.ivIconTyping),
                findViewById(R.id.ivIconAppearance), findViewById(R.id.ivIconFeedback), findViewById(R.id.ivIconVoice), findViewById(R.id.ivIconBackup)
        };
        rowChevrons = new ImageView[]{
                findViewById(R.id.chevNavSetup), findViewById(R.id.chevNavLayout), findViewById(R.id.chevNavTyping),
                findViewById(R.id.chevNavAppearance), findViewById(R.id.chevNavFeedback), findViewById(R.id.chevNavVoice), findViewById(R.id.chevNavBackup)
        };

        subCards = new LinearLayout[]{
                findViewById(R.id.subCardSetup), findViewById(R.id.previewCardOuter), findViewById(R.id.subCardAppearance),
                findViewById(R.id.subCardLayout), findViewById(R.id.subCardTyping), findViewById(R.id.subCardFeedback),
                findViewById(R.id.subCardVoice), findViewById(R.id.subCardBackup)
        };
        previewCardOuter = findViewById(R.id.previewCardOuter);
        previewMiniKeyboard = findViewById(R.id.previewMiniKeyboard);
        tvMiniBadge = findViewById(R.id.tvMiniBadge);
        mk1 = findViewById(R.id.mk1); mk2 = findViewById(R.id.mk2); mk3 = findViewById(R.id.mk3); mk4 = findViewById(R.id.mk4);
        mk5 = findViewById(R.id.mk5); mk6 = findViewById(R.id.mk6); mk7 = findViewById(R.id.mk7); mk8 = findViewById(R.id.mk8);
        mk123 = findViewById(R.id.mk123); mkSpace = findViewById(R.id.mkSpace); mkGo = findViewById(R.id.mkGo);

        segThemeTrack = findViewById(R.id.segThemeTrack);
        segGlassTrack = findViewById(R.id.segGlassTrack);
        segLayoutTrack = findViewById(R.id.segLayoutTrack);
        segFontTrack = findViewById(R.id.segFontTrack);
        segLightLayerTrack = findViewById(R.id.segLightLayerTrack);

        tvSubSecSetup = findViewById(R.id.tvSubSecSetup);
        tvSetupStatusDetail = findViewById(R.id.tvSetupStatusDetail);
        tvPreviewHeader = findViewById(R.id.tvPreviewHeader);
        tvThemeStyleHeader = findViewById(R.id.tvThemeStyleHeader);
        tvThemeModeTitle = findViewById(R.id.tvThemeModeTitle);
        tvGlassStyleTitle = findViewById(R.id.tvGlassStyleTitle);
        tvColorPaletteTitle = findViewById(R.id.tvColorPaletteTitle);
        tvTouchFxTitle = findViewById(R.id.tvTouchFxTitle);
        tvLightLayerTitle = findViewById(R.id.tvLightLayerTitle);
        tvGlassLabel = findViewById(R.id.tvGlassLabel);
        tvLayoutStyleTitle = findViewById(R.id.tvLayoutStyleTitle);
        tvKeyHeightLabel = findViewById(R.id.tvKeyHeightLabel);
        tvKeyWidthLabel = findViewById(R.id.tvKeyWidthLabel);
        tvSizeLabel = findViewById(R.id.tvSizeLabel);
        tvFontTitle = findViewById(R.id.tvFontTitle);
        tvFontSizeLabel = findViewById(R.id.tvFontSizeLabel);
        tvHapticStrengthLabel = findViewById(R.id.tvHapticStrengthLabel);
        tvVoiceDesc = findViewById(R.id.tvVoiceDesc);
        tvBackupTitle = findViewById(R.id.tvBackupTitle);

        tvSwNumberRow = findViewById(R.id.tvSwNumberRow);
        tvSwTopBar = findViewById(R.id.tvSwTopBar);
        tvSwBottomBorders = findViewById(R.id.tvSwBottomBorders);
        tvSwAutocorrect = findViewById(R.id.tvSwAutocorrect);
        tvSwSuggestions = findViewById(R.id.tvSwSuggestions);
        tvSwSwipe = findViewById(R.id.tvSwSwipe);
        tvSwPopup = findViewById(R.id.tvSwPopup);
        tvSwSound = findViewById(R.id.tvSwSound);
        tvSwHaptic = findViewById(R.id.tvSwHaptic);

        btnEnable = findViewById(R.id.btnEnableKeyboard);
        btnSelect = findViewById(R.id.btnSelectKeyboard);
        btnMicPermission = findViewById(R.id.btnMicPermission);
        btnBackupSettings = findViewById(R.id.btnBackupSettings);
        btnRestoreSettings = findViewById(R.id.btnRestoreSettings);
        btnThemeAuto = findViewById(R.id.btnThemeAuto);
        btnThemeDark = findViewById(R.id.btnThemeDark);
        btnThemeLight = findViewById(R.id.btnThemeLight);
        btnGlassFrosted = findViewById(R.id.btnGlassFrosted);
        btnGlassCrystal = findViewById(R.id.btnGlassCrystal);
        btnGlassNeon = findViewById(R.id.btnGlassNeon);
        btnGlassSmoked = findViewById(R.id.btnGlassSmoked);
        btnLayoutIos = findViewById(R.id.btnLayoutIos);
        btnLayoutGboard = findViewById(R.id.btnLayoutGboard);
        btnLayoutSamsung = findViewById(R.id.btnLayoutSamsung);
        btnLayoutSony = findViewById(R.id.btnLayoutSony);
        btnFontSystem = findViewById(R.id.btnFontSystem);
        btnFontIos = findViewById(R.id.btnFontIos);
        btnFxNone = findViewById(R.id.btnFxNone);
        btnFxRipple = findViewById(R.id.btnFxRipple);
        btnFxGlow = findViewById(R.id.btnFxGlow);
        btnFxSparks = findViewById(R.id.btnFxSparks);
        btnFxStarburst = findViewById(R.id.btnFxStarburst);
        btnFxRainbow = findViewById(R.id.btnFxRainbow);
        btnFxIce = findViewById(R.id.btnFxIce);
        btnFxShatter = findViewById(R.id.btnFxShatter);
        btnLayerOver = findViewById(R.id.btnLayerOver);
        btnLayerUnder = findViewById(R.id.btnLayerUnder);

        seekGlass = findViewById(R.id.seekGlass);
        seekKeyHeight = findViewById(R.id.seekKeyHeight);
        seekKeyWidth = findViewById(R.id.seekKeyWidth);
        seekSize = findViewById(R.id.seekSize);
        seekFontSize = findViewById(R.id.seekFontSize);
        seekHapticStrength = findViewById(R.id.seekHapticStrength);

        switchNumberRow = findViewById(R.id.switchNumberRow);
        switchTopBar = findViewById(R.id.switchTopBar);
        switchBottomBorders = findViewById(R.id.switchBottomBorders);
        switchAutocorrect = findViewById(R.id.switchAutocorrect);
        switchSuggestions = findViewById(R.id.switchSuggestions);
        switchSwipe = findViewById(R.id.switchSwipe);
        switchPopup = findViewById(R.id.switchPopup);
        switchSound = findViewById(R.id.switchSound);
        switchHaptic = findViewById(R.id.switchHaptic);
        etPinTest = findViewById(R.id.etPinTest);
        colorSwatchesRow = findViewById(R.id.colorSwatchesRow);

        dividers = new View[]{
                findViewById(R.id.hDiv1), findViewById(R.id.hDiv2), findViewById(R.id.hDiv3), findViewById(R.id.hDiv4),
                findViewById(R.id.divAp1), findViewById(R.id.divAp2), findViewById(R.id.divAp3), findViewById(R.id.divAp4),
                findViewById(R.id.divL1), findViewById(R.id.divL2), findViewById(R.id.divL3), findViewById(R.id.divL4),
                findViewById(R.id.divT1), findViewById(R.id.divT2), findViewById(R.id.divT3),
                findViewById(R.id.divF1), findViewById(R.id.divF2)
        };
    }

    private void wireNavigation() {
        rowNavSetup.setOnClickListener(v -> openSubPage(0));
        rowNavLayout.setOnClickListener(v -> openSubPage(1));
        rowNavTyping.setOnClickListener(v -> openSubPage(2));
        rowNavAppearance.setOnClickListener(v -> openSubPage(3));
        rowNavFeedback.setOnClickListener(v -> openSubPage(4));
        rowNavVoice.setOnClickListener(v -> openSubPage(5));
        rowNavBackup.setOnClickListener(v -> openSubPage(6));

        btnSubBack.setOnClickListener(v -> closeSubPage());

        // Floating circular keyboard preview button (bottom-left FAB)
        fabKeyboard.setOnClickListener(v -> {
            if (floatingTestBar.getVisibility() == View.VISIBLE) {
                hideTestBar();
            } else {
                fabKeyboard.setVisibility(View.GONE);
                floatingTestBar.setVisibility(View.VISIBLE);
                floatingTestBar.setAlpha(0f);
                floatingTestBar.setTranslationY(dp(10));
                floatingTestBar.animate().alpha(1f).translationY(0f).setDuration(180).start();
                etTestArea.requestFocus();
                InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
                if (imm != null) imm.showSoftInput(etTestArea, InputMethodManager.SHOW_IMPLICIT);
            }
        });
        btnCloseTestBar.setOnClickListener(v -> hideTestBar());

        // Live search filter on Settings Home
        etSearchSettings.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                filterHomeRows(s == null ? "" : s.toString().trim().toLowerCase());
            }
            @Override public void afterTextChanged(Editable s) {}
        });
    }

    private void hideTestBar() {
        floatingTestBar.setVisibility(View.GONE);
        fabKeyboard.setVisibility(View.VISIBLE);
        InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
        if (imm != null) imm.hideSoftInputFromWindow(etTestArea.getWindowToken(), 0);
    }

    private void filterHomeRows(String q) {
        LinearLayout[] rows = {rowNavSetup, rowNavLayout, rowNavTyping, rowNavAppearance, rowNavFeedback, rowNavVoice, rowNavBackup};
        String[] keywords = {
                "setup enable language فعال زبان راه‌اندازی",
                "layout sizing gboard samsung sony border number bar چیدمان ابعاد جی‌بورد سامسونگ سونی اعداد حاشیه",
                "font typing autocorrect swipe suggest فونت تایپ کشیدنی اصلاح پیشنهاد",
                "appearance theme dark light glass color blur effect ice shatter rainbow neon ظاهر تم شیشه رنگ جلوه نوری یخ شکستن",
                "sound haptic vibration popup pin صدا لرزش آیفون حباب",
                "voice mic speech تایپ صوتی میکروفون گفتار",
                "backup restore json export import پشتیبان بکاپ بازیابی"
        };
        for (int i = 0; i < rows.length; i++) {
            boolean match = q.isEmpty() || keywords[i].contains(q);
            rows[i].setVisibility(match ? View.VISIBLE : View.GONE);
        }
        boolean anyK = rowNavSetup.getVisibility() == View.VISIBLE || rowNavLayout.getVisibility() == View.VISIBLE || rowNavTyping.getVisibility() == View.VISIBLE;
        boolean anyL = rowNavAppearance.getVisibility() == View.VISIBLE || rowNavFeedback.getVisibility() == View.VISIBLE;
        boolean anyT = rowNavVoice.getVisibility() == View.VISIBLE || rowNavBackup.getVisibility() == View.VISIBLE;
        tvGrpKeyboard.setVisibility(anyK ? View.VISIBLE : View.GONE);
        groupCardKeyboard.setVisibility(anyK ? View.VISIBLE : View.GONE);
        tvGrpLook.setVisibility(anyL ? View.VISIBLE : View.GONE);
        groupCardLook.setVisibility(anyL ? View.VISIBLE : View.GONE);
        tvGrpTools.setVisibility(anyT ? View.VISIBLE : View.GONE);
        groupCardTools.setVisibility(anyT ? View.VISIBLE : View.GONE);
    }

    private void openSubPage(int idx) {
        currentSubPage = idx;
        for (int i = 0; i < subPages.length; i++) {
            subPages[i].setVisibility(i == idx ? View.VISIBLE : View.GONE);
        }
        updateSubPageTitle();
        subPageScroll.scrollTo(0, 0);

        boolean rtl = !"en".equals(prefs.getUiLanguage());
        float slideFrom = rtl ? -dp(48) : dp(48);
        subPageWrapper.setVisibility(View.VISIBLE);
        subPageWrapper.setAlpha(0f);
        subPageWrapper.setTranslationX(slideFrom);
        subPageWrapper.animate()
                .alpha(1f)
                .translationX(0f)
                .setDuration(220)
                .setInterpolator(new DecelerateInterpolator(2f))
                .start();

        pageHome.animate()
                .alpha(0f)
                .setDuration(140)
                .withEndAction(() -> {
                    if (currentSubPage >= 0) pageHome.setVisibility(View.GONE);
                })
                .start();
    }

    private void closeSubPage() {
        if (currentSubPage < 0) return;
        currentSubPage = -1;
        updateHomeValueSummaries();
        boolean rtl = !"en".equals(prefs.getUiLanguage());
        float slideOut = rtl ? -dp(42) : dp(42);

        pageHome.setVisibility(View.VISIBLE);
        pageHome.setAlpha(0f);
        pageHome.animate().alpha(1f).setDuration(200).start();

        subPageWrapper.animate()
                .alpha(0f)
                .translationX(slideOut)
                .setDuration(190)
                .setInterpolator(new DecelerateInterpolator(2f))
                .withEndAction(() -> {
                    if (currentSubPage < 0) {
                        subPageWrapper.setVisibility(View.GONE);
                        subPageWrapper.setTranslationX(0f);
                    }
                })
                .start();
    }

    @Override
    public void onBackPressed() {
        if (floatingTestBar.getVisibility() == View.VISIBLE) {
            hideTestBar();
            return;
        }
        if (currentSubPage >= 0) {
            closeSubPage();
            return;
        }
        super.onBackPressed();
    }

    private void wireSettingsControls() {
        btnUiFa.setOnClickListener(v -> {
            if (!"fa".equals(prefs.getUiLanguage())) {
                prefs.setUiLanguage("fa");
                applyUiLanguage();
                updateThemeAndColorUI(prefs.isEffectiveDark(this));
            }
        });
        btnUiEn.setOnClickListener(v -> {
            if (!"en".equals(prefs.getUiLanguage())) {
                prefs.setUiLanguage("en");
                applyUiLanguage();
                updateThemeAndColorUI(prefs.isEffectiveDark(this));
            }
        });

        btnEnable.setOnClickListener(v -> startActivity(new Intent(Settings.ACTION_INPUT_METHOD_SETTINGS)));
        btnSelect.setOnClickListener(v -> {
            InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
            if (imm != null) imm.showInputMethodPicker();
        });

        btnMicPermission.setOnClickListener(v -> {
            if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                boolean en = "en".equals(prefs.getUiLanguage());
                Toast.makeText(this, en ? "Mic permission active ✓" : "مجوز میکروفون فعال است ✓", Toast.LENGTH_SHORT).show();
            } else {
                requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, 1001);
            }
        });

        btnBackupSettings.setOnClickListener(v -> {
            try {
                Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
                intent.addCategory(Intent.CATEGORY_OPENABLE);
                intent.setType("application/json");
                intent.putExtra(Intent.EXTRA_TITLE, "i-keyboard-backup.json");
                startActivityForResult(intent, REQ_BACKUP_SETTINGS);
            } catch (Throwable t) {
                boolean en = "en".equals(prefs.getUiLanguage());
                Toast.makeText(this, en ? "Could not open file picker" : "باز کردن انتخابگر فایل ناموفق بود", Toast.LENGTH_SHORT).show();
            }
        });

        btnRestoreSettings.setOnClickListener(v -> {
            try {
                Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
                intent.addCategory(Intent.CATEGORY_OPENABLE);
                intent.setType("*/*");
                intent.putExtra(Intent.EXTRA_MIME_TYPES, new String[]{"application/json", "text/plain", "*/*"});
                startActivityForResult(intent, REQ_RESTORE_SETTINGS);
            } catch (Throwable t) {
                boolean en = "en".equals(prefs.getUiLanguage());
                Toast.makeText(this, en ? "Could not open file picker" : "باز کردن انتخابگر فایل ناموفق بود", Toast.LENGTH_SHORT).show();
            }
        });

        btnThemeAuto.setOnClickListener(v -> { prefs.setThemeMode("auto"); updateThemeAndColorUI(prefs.isEffectiveDark(this)); });
        btnThemeDark.setOnClickListener(v -> { prefs.setThemeMode("dark"); prefs.setDark(true); updateThemeAndColorUI(true); });
        btnThemeLight.setOnClickListener(v -> { prefs.setThemeMode("light"); prefs.setDark(false); updateThemeAndColorUI(false); });

        btnGlassFrosted.setOnClickListener(v -> { prefs.setGlassStyle("frosted"); updateThemeAndColorUI(prefs.isEffectiveDark(this)); });
        btnGlassCrystal.setOnClickListener(v -> { prefs.setGlassStyle("crystal"); updateThemeAndColorUI(prefs.isEffectiveDark(this)); });
        btnGlassNeon.setOnClickListener(v -> { prefs.setGlassStyle("neon"); updateThemeAndColorUI(prefs.isEffectiveDark(this)); });
        btnGlassSmoked.setOnClickListener(v -> { prefs.setGlassStyle("smoked"); updateThemeAndColorUI(prefs.isEffectiveDark(this)); });

        btnLayoutIos.setOnClickListener(v -> { prefs.setLayoutStyle("ios"); updateThemeAndColorUI(prefs.isEffectiveDark(this)); });
        btnLayoutGboard.setOnClickListener(v -> { prefs.setLayoutStyle("gboard"); updateThemeAndColorUI(prefs.isEffectiveDark(this)); });
        btnLayoutSamsung.setOnClickListener(v -> { prefs.setLayoutStyle("samsung"); updateThemeAndColorUI(prefs.isEffectiveDark(this)); });
        btnLayoutSony.setOnClickListener(v -> { prefs.setLayoutStyle("sony"); updateThemeAndColorUI(prefs.isEffectiveDark(this)); });

        btnFontSystem.setOnClickListener(v -> { prefs.setFontMode("system"); updateThemeAndColorUI(prefs.isEffectiveDark(this)); });
        btnFontIos.setOnClickListener(v -> { prefs.setFontMode("ios"); updateThemeAndColorUI(prefs.isEffectiveDark(this)); });

        btnFxNone.setOnClickListener(v -> { prefs.setTouchEffect("none"); updateThemeAndColorUI(prefs.isEffectiveDark(this)); });
        btnFxRipple.setOnClickListener(v -> { prefs.setTouchEffect("ripple"); updateThemeAndColorUI(prefs.isEffectiveDark(this)); });
        btnFxGlow.setOnClickListener(v -> { prefs.setTouchEffect("glow"); updateThemeAndColorUI(prefs.isEffectiveDark(this)); });
        btnFxSparks.setOnClickListener(v -> { prefs.setTouchEffect("sparks"); updateThemeAndColorUI(prefs.isEffectiveDark(this)); });
        btnFxStarburst.setOnClickListener(v -> { prefs.setTouchEffect("starburst"); updateThemeAndColorUI(prefs.isEffectiveDark(this)); });
        btnFxRainbow.setOnClickListener(v -> { prefs.setTouchEffect("rainbow"); updateThemeAndColorUI(prefs.isEffectiveDark(this)); });
        btnFxIce.setOnClickListener(v -> { prefs.setTouchEffect("ice"); updateThemeAndColorUI(prefs.isEffectiveDark(this)); });
        btnFxShatter.setOnClickListener(v -> { prefs.setTouchEffect("shatter"); updateThemeAndColorUI(prefs.isEffectiveDark(this)); });
        btnLayerOver.setOnClickListener(v -> { prefs.setLightEffectLayer("over"); updateThemeAndColorUI(prefs.isEffectiveDark(this)); });
        btnLayerUnder.setOnClickListener(v -> { prefs.setLightEffectLayer("under"); updateThemeAndColorUI(prefs.isEffectiveDark(this)); });

        // Switches + full row tap
        int[] rowIds = {R.id.row_switchNumberRow, R.id.row_switchTopBar, R.id.row_switchBottomBorders,
                R.id.row_switchAutocorrect, R.id.row_switchSuggestions, R.id.row_switchSwipe,
                R.id.row_switchPopup, R.id.row_switchSound, R.id.row_switchHaptic};
        Switch[] rowSws = {switchNumberRow, switchTopBar, switchBottomBorders,
                switchAutocorrect, switchSuggestions, switchSwipe,
                switchPopup, switchSound, switchHaptic};
        for (int i = 0; i < rowIds.length; i++) {
            final Switch sw = rowSws[i];
            View r = findViewById(rowIds[i]);
            if (r != null && sw != null) r.setOnClickListener(v -> sw.toggle());
        }

        switchNumberRow.setChecked(prefs.isNumberRowEnabled());
        switchTopBar.setChecked(prefs.isTopBarEnabled());
        switchBottomBorders.setChecked(prefs.isBottomRowBordersEnabled());
        switchAutocorrect.setChecked(prefs.isAutocorrectEnabled());
        switchSuggestions.setChecked(prefs.isSuggestionsEnabled());
        switchSwipe.setChecked(prefs.isSwipeEnabled());
        switchPopup.setChecked(prefs.isPopupEnabled());
        switchSound.setChecked(prefs.isSoundEnabled());
        switchHaptic.setChecked(prefs.isHapticEnabled());

        switchNumberRow.setOnCheckedChangeListener((b, c) -> prefs.setNumberRowEnabled(c));
        switchTopBar.setOnCheckedChangeListener((b, c) -> prefs.setTopBarEnabled(c));
        switchBottomBorders.setOnCheckedChangeListener((b, c) -> prefs.setBottomRowBordersEnabled(c));
        switchAutocorrect.setOnCheckedChangeListener((b, c) -> prefs.setAutocorrectEnabled(c));
        switchSuggestions.setOnCheckedChangeListener((b, c) -> prefs.setSuggestionsEnabled(c));
        switchSwipe.setOnCheckedChangeListener((b, c) -> prefs.setSwipeEnabled(c));
        switchPopup.setOnCheckedChangeListener((b, c) -> prefs.setPopupEnabled(c));
        switchSound.setOnCheckedChangeListener((b, c) -> prefs.setSoundEnabled(c));
        switchHaptic.setOnCheckedChangeListener((b, c) -> prefs.setHapticEnabled(c));

        // Sliders
        seekGlass.setProgress(prefs.getGlassIntensity());
        seekKeyHeight.setProgress(Math.max(0, Math.min(65, prefs.getKeyHeight() - 75)));
        seekKeyWidth.setProgress(Math.max(0, Math.min(60, prefs.getKeyWidth() - 70)));
        seekSize.setProgress(Math.max(0, Math.min(50, prefs.getKeyboardSize() - 85)));
        seekFontSize.setProgress(Math.max(0, Math.min(65, prefs.getFontSize() - 80)));
        seekHapticStrength.setProgress(Math.max(0, Math.min(90, prefs.getHapticStrength() - 10)));

        seekGlass.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar s, int p, boolean u) { prefs.setGlassIntensity(p); updateSliderLabels(); updateMiniPreview(); }
            @Override public void onStartTrackingTouch(SeekBar s) {}
            @Override public void onStopTrackingTouch(SeekBar s) {}
        });
        seekKeyHeight.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar s, int p, boolean u) { prefs.setKeyHeight(75 + p); updateSliderLabels(); }
            @Override public void onStartTrackingTouch(SeekBar s) {}
            @Override public void onStopTrackingTouch(SeekBar s) {}
        });
        seekKeyWidth.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar s, int p, boolean u) { prefs.setKeyWidth(70 + p); updateSliderLabels(); }
            @Override public void onStartTrackingTouch(SeekBar s) {}
            @Override public void onStopTrackingTouch(SeekBar s) {}
        });
        seekSize.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar s, int p, boolean u) { prefs.setKeyboardSize(85 + p); updateSliderLabels(); }
            @Override public void onStartTrackingTouch(SeekBar s) {}
            @Override public void onStopTrackingTouch(SeekBar s) {}
        });
        seekFontSize.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar s, int p, boolean u) { prefs.setFontSize(80 + p); updateSliderLabels(); }
            @Override public void onStartTrackingTouch(SeekBar s) {}
            @Override public void onStopTrackingTouch(SeekBar s) {}
        });
        seekHapticStrength.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar s, int p, boolean u) {
                int strength = 10 + p;
                prefs.setHapticStrength(strength);
                updateSliderLabels();
                if (u && prefs.isHapticEnabled()) previewVibration(strength);
            }
            @Override public void onStartTrackingTouch(SeekBar s) {}
            @Override public void onStopTrackingTouch(SeekBar s) {}
        });
    }

    private void previewVibration(int strength) {
        try {
            Vibrator vib = (Vibrator) getSystemService(Context.VIBRATOR_SERVICE);
            if (vib != null && vib.hasVibrator()) {
                int amp = Math.max(12, Math.min(255, Math.round(strength * 2.55f)));
                long dur = Math.max(8L, Math.round(8L + strength * 0.22f));
                if (Build.VERSION.SDK_INT >= 26) {
                    vib.vibrate(VibrationEffect.createOneShot(dur, amp));
                } else {
                    vib.vibrate(dur);
                }
            }
        } catch (Throwable ignored) {}
    }

    private void applyUiLanguage() {
        boolean en = "en".equals(prefs.getUiLanguage());
        mainRoot.setLayoutDirection(en ? View.LAYOUT_DIRECTION_LTR : View.LAYOUT_DIRECTION_RTL);
        for (ImageView c : rowChevrons) c.setRotation(en ? 180f : 0f);
        ivSubBackArrow.setRotation(en ? 0f : 180f);

        tvAppTitle.setText(en ? "Settings" : "تنظیمات");
        etSearchSettings.setHint(en ? "Search settings" : "جستجو در تنظیمات...");
        tvSubBack.setText(en ? "Back" : "بازگشت");
        etTestArea.setHint(en ? "Type here to test keyboard live..." : "اینجا بنویسید تا کیبورد را زنده تست کنید...");
        etPinTest.setHint(en ? "Test numeric / PIN keypad..." : "تست کیپد اعداد / رمز (PIN)...");

        tvGrpKeyboard.setText(en ? "KEYBOARD" : "کیبورد");
        tvGrpLook.setText(en ? "LOOK & FEEL" : "ظاهر و حس");
        tvGrpTools.setText(en ? "TOOLS & DATA" : "ابزارها و پشتیبان");

        tvNavSetup.setText(en ? "Setup & Languages" : "راه‌اندازی و زبان‌ها");
        tvNavLayout.setText(en ? "Layout & Sizing" : "چیدمان و ابعاد");
        tvNavTyping.setText(en ? "Font & Smart Typing" : "فونت و تایپ هوشمند");
        tvNavAppearance.setText(en ? "Appearance" : "ظاهر و شیشه مایع");
        tvNavFeedback.setText(en ? "Sound & Haptics" : "صدا و لرزش");
        tvNavVoice.setText(en ? "Voice Typing" : "تایپ صوتی");
        tvNavBackup.setText(en ? "Backup & Restore" : "پشتیبان‌گیری و بازیابی");

        tvSubSecSetup.setText(en ? "KEYBOARD ACTIVATION" : "فعال‌سازی کیبورد");
        btnEnable.setText(en ? "1. Enable" : "۱. فعال‌سازی");
        btnSelect.setText(en ? "2. Select" : "۲. انتخاب کیبورد");

        tvPreviewHeader.setText(en ? "PREVIEW" : "پیش‌نمایش");
        tvThemeStyleHeader.setText(en ? "THEME & STYLE" : "تم و سبک");
        tvThemeModeTitle.setText(en ? "Keyboard Theme" : "تم کیبورد");
        btnThemeAuto.setText(en ? "System Auto" : "خودکار سیستم");
        btnThemeDark.setText(en ? "Dark" : "تیره");
        btnThemeLight.setText(en ? "Light" : "روشن");

        tvGlassStyleTitle.setText(en ? "Liquid Glass Style" : "سبک شیشه مایع");
        btnGlassFrosted.setText(en ? "Liquid" : "شیشه مایع");
        btnGlassCrystal.setText(en ? "Crystal" : "کریستال");
        btnGlassNeon.setText(en ? "Neon" : "نئون");
        btnGlassSmoked.setText(en ? "Smoked" : "دودی");

        tvColorPaletteTitle.setText(en ? "Theme Color (10 Colors)" : "رنگ تم (۱۰ رنگ)");
        tvTouchFxTitle.setText(en ? "Key Touch Graphics & Light Effect" : "جلوه نوری و گرافیکی کلیدها");
        btnFxNone.setText(en ? "Off" : "خاموش");
        btnFxRipple.setText(en ? "Ripple" : "موج نوری");
        btnFxGlow.setText(en ? "Neon Glow" : "هاله نئون");
        btnFxSparks.setText(en ? "Sparks" : "جرقه");
        btnFxStarburst.setText(en ? "Starburst" : "ستاره");
        btnFxRainbow.setText(en ? "Rainbow" : "رنگین‌کمان");
        btnFxIce.setText(en ? "Ice Frost" : "یخ‌زدگی");
        btnFxShatter.setText(en ? "Glass Shatter" : "شکستن شیشه");
        tvLightLayerTitle.setText(en ? "Light Halo Position" : "موقعیت هاله نوری");
        btnLayerOver.setText(en ? "On Keys (Default)" : "روی کلیدها (فعلی)");
        btnLayerUnder.setText(en ? "Under Keys & Letters" : "زیر حروف و کلیدها");

        tvLayoutStyleTitle.setText(en ? "Keyboard Layout Style" : "سبک چیدمان کیبورد");
        btnLayoutIos.setText("iOS 27");
        btnLayoutGboard.setText(en ? "Gboard" : "جی‌بورد");
        btnLayoutSamsung.setText(en ? "Samsung" : "سامسونگ");
        btnLayoutSony.setText(en ? "Sony" : "سونی");

        tvSwNumberRow.setText(en ? "Number row on top" : "ردیف اعداد در بالای کیبورد");
        tvSwTopBar.setText(en ? "Top toolbar (Settings, Mic, Paste)" : "نوار ابزار بالا (تنظیمات، میکروفون، پیست)");
        tvSwBottomBorders.setText(en ? "Glass borders on bottom row keys" : "حاشیه شیشه‌ای برای کلیدهای ردیف پایین");

        tvFontTitle.setText(en ? "Keyboard Font" : "فونت کیبورد");
        btnFontSystem.setText(en ? "System Font" : "فونت سیستم");
        btnFontIos.setText(en ? "iOS Font" : "فونت iOS");
        tvSwAutocorrect.setText(en ? "Autocorrect (Persian & English)" : "اصلاح خودکار غلط‌های املایی");
        tvSwSuggestions.setText(en ? "Word suggestions & next-word" : "پیشنهاد کلمه و پیش‌بینی کلمه بعدی");
        tvSwSwipe.setText(en ? "Swipe / Glide Typing" : "تایپ کشیدنی (Swipe Typing)");

        tvSwPopup.setText(en ? "Key press magnification popup" : "نمایش حباب بزرگ‌نمایی کلید");
        tvSwSound.setText(en ? "Key click sound (iPhone)" : "صدای کلیدها (آیفون)");
        tvSwHaptic.setText(en ? "Haptic vibration feedback" : "لرزش لمسی (Haptic)");

        tvVoiceDesc.setText(en
                ? "Grant microphone permission so the luminous inline Voice Typing bar works smoothly."
                : "برای استفاده از تایپ صوتی با نوار نورانی زنده، مجوز میکروفون را فعال کنید.");
        tvBackupTitle.setText(en
                ? "Export all your appearance, layout, light effects, and sound settings into a JSON backup file, or restore them anytime."
                : "از تمام تنظیمات ظاهری، چیدمان، جلوه نوری و صدای کیبورد فایل پشتیبان (JSON) تهیه کنید یا در هر زمان بازیابی نمایید.");
        btnBackupSettings.setText(en ? "💾 Backup Settings" : "💾 پشتیبان‌گیری از تنظیمات");
        btnRestoreSettings.setText(en ? "♻️ Restore Settings" : "♻️ بازیابی تنظیمات از فایل");

        updateSubPageTitle();
        updateSliderLabels();
        updateHomeValueSummaries();
    }

    private void updateSubPageTitle() {
        boolean en = "en".equals(prefs.getUiLanguage());
        String[] titlesFa = {"راه‌اندازی و زبان‌ها", "چیدمان و ابعاد", "فونت و تایپ هوشمند", "ظاهر و شیشه مایع", "صدا و لرزش", "تایپ صوتی", "پشتیبان‌گیری و بازیابی"};
        String[] titlesEn = {"Setup & Languages", "Layout & Sizing", "Font & Smart Typing", "Appearance", "Sound & Haptics", "Voice Typing", "Backup & Restore"};
        if (currentSubPage >= 0 && currentSubPage < titlesFa.length) {
            tvSubPageTitle.setText(en ? titlesEn[currentSubPage] : titlesFa[currentSubPage]);
        }
    }

    private void updateSliderLabels() {
        boolean en = "en".equals(prefs.getUiLanguage());
        tvGlassLabel.setText((en ? "Glass & blur intensity: " : "شدت شیشه‌ای و بلور: ") + prefs.getGlassIntensity() + "%");
        tvKeyHeightLabel.setText((en ? "Vertical key size: " : "اندازه عمودی کلیدها: ") + prefs.getKeyHeight() + "%");
        tvKeyWidthLabel.setText((en ? "Horizontal key size: " : "اندازه افقی کلیدها: ") + prefs.getKeyWidth() + "%");
        tvSizeLabel.setText((en ? "Overall keyboard size: " : "اندازه کلی کیبورد: ") + prefs.getKeyboardSize() + "%");
        tvFontSizeLabel.setText((en ? "Key font size: " : "اندازه فونت کلیدها: ") + prefs.getFontSize() + "%");
        tvHapticStrengthLabel.setText((en ? "Typing vibration strength: " : "شدت لرزش هنگام تایپ: ") + prefs.getHapticStrength() + "%");
    }

    private void updateHomeValueSummaries() {
        boolean en = "en".equals(prefs.getUiLanguage());
        String ls = prefs.getLayoutStyle();
        if ("gboard".equals(ls)) tvValLayout.setText(en ? "Gboard" : "جی‌بورد");
        else if ("samsung".equals(ls)) tvValLayout.setText(en ? "Samsung" : "سامسونگ");
        else if ("sony".equals(ls)) tvValLayout.setText(en ? "Sony" : "سونی");
        else tvValLayout.setText("iOS 27");

        tvValTyping.setText("ios".equals(prefs.getFontMode()) ? (en ? "iOS Font" : "فونت iOS") : (en ? "System" : "سیستم"));

        String gs = prefs.getGlassStyle();
        if ("crystal".equals(gs)) tvValAppearance.setText(en ? "Crystal" : "کریستال");
        else if ("neon".equals(gs)) tvValAppearance.setText(en ? "Neon" : "نئون");
        else if ("smoked".equals(gs)) tvValAppearance.setText(en ? "Smoked" : "دودی");
        else tvValAppearance.setText(en ? "Liquid Glass" : "شیشه مایع");

        tvValFeedback.setText(prefs.isHapticEnabled() ? (prefs.getHapticStrength() + "%") : (en ? "Muted" : "بی‌لرزش"));

        boolean hasMic = checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED;
        tvValVoice.setText(hasMic ? (en ? "Ready ✓" : "آماده ✓") : (en ? "Grant" : "نیاز به مجوز"));
    }

    private int getAccentInt() {
        String c = prefs.getColorTheme();
        for (int i = 0; i < colorKeys.length; i++) {
            if (colorKeys[i].equals(c)) return Color.parseColor(colorHex[i]);
        }
        return Color.parseColor("#0A84FF");
    }

    private GradientDrawable makeAmbientBackdrop(boolean dark, int accent) {
        int r = Color.red(accent), g = Color.green(accent), b = Color.blue(accent);
        int[] cols = dark
                ? new int[]{
                        Color.rgb(Math.min(32, 10 + r / 10), Math.min(36, 12 + g / 10), Math.min(48, 18 + b / 8)),
                        Color.parseColor("#080A0F"),
                        Color.rgb(Math.min(28, 10 + b / 12), Math.min(24, 9 + r / 12), Math.min(38, 14 + g / 10))
                }
                : new int[]{
                        Color.parseColor("#E6EBF5"),
                        Color.parseColor("#ECEFF7"),
                        Color.parseColor("#E4E8F3")
                };
        return new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, cols);
    }

    private GradientDrawable makeCardDrawable(boolean dark, float radiusDp) {
        GradientDrawable d = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                dark ? new int[]{Color.parseColor("#2C242B3A"), Color.parseColor("#1E171D29")}
                     : new int[]{Color.parseColor("#EDFFFFFF"), Color.parseColor("#E2F8FAFF")});
        d.setStroke(dp(1.0f), dark ? Color.parseColor("#34FFFFFF") : Color.parseColor("#FFFFFFFF"));
        d.setCornerRadius(dp(Math.max(24f, radiusDp)));
        return d;
    }

    private GradientDrawable makeSegmentTrack(boolean dark) {
        GradientDrawable d = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                dark ? new int[]{Color.parseColor("#30141822"), Color.parseColor("#420E121B")}
                     : new int[]{Color.parseColor("#18000000"), Color.parseColor("#12000000")});
        d.setStroke(dp(0.8f), dark ? Color.parseColor("#28FFFFFF") : Color.parseColor("#33FFFFFF"));
        d.setCornerRadius(dp(14));
        return d;
    }

    private GradientDrawable makeSegmentActive(boolean dark) {
        GradientDrawable d = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{Color.parseColor("#2B9BFF"), Color.parseColor("#0A84FF"), Color.parseColor("#006AE0")});
        d.setStroke(dp(0.95f), Color.parseColor("#78FFFFFF"));
        d.setCornerRadius(dp(11));
        return d;
    }

    private GradientDrawable makeAccentPill(int accent, float radiusDp) {
        GradientDrawable d = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{Color.parseColor("#2B9BFF"), Color.parseColor("#0A84FF"), Color.parseColor("#006AE0")});
        d.setStroke(dp(0.95f), Color.parseColor("#78FFFFFF"));
        d.setCornerRadius(dp(radiusDp));
        return d;
    }

    private GradientDrawable makeGlassPill(boolean dark, float radiusDp) {
        GradientDrawable d = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                dark ? new int[]{Color.parseColor("#38FFFFFF"), Color.parseColor("#18FFFFFF")}
                     : new int[]{Color.parseColor("#D8FFFFFF"), Color.parseColor("#A8EEF3FF")});
        d.setStroke(dp(1.0f), dark ? Color.parseColor("#4CFFFFFF") : Color.parseColor("#F0FFFFFF"));
        d.setCornerRadius(dp(radiusDp));
        return d;
    }

    private void updateMiniPreview() {
        boolean dark = prefs.isEffectiveDark(this);
        int acc = getAccentInt();
        String gs = prefs.getGlassStyle();

        // Rich colorful rainbow/ambient liquid glass card backdrop (matching 2325.jpg!)
        GradientDrawable tray = new GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                dark ? new int[]{Color.parseColor("#1A3A5C"), Color.argb(220, Color.red(acc) / 2, Color.green(acc) / 2, Color.blue(acc) / 2), Color.parseColor("#2B1A42")}
                     : new int[]{Color.parseColor("#DCEBFF"), Color.parseColor("#F5E2FF"), Color.parseColor("#FFF0DC")});
        tray.setCornerRadius(dp(18));
        tray.setStroke(dp(1.0f), "neon".equals(gs) ? acc : (dark ? Color.parseColor("#44FFFFFF") : Color.parseColor("#AAFFFFFF")));
        previewMiniKeyboard.setBackground(tray);

        GradientDrawable badgeBg = new GradientDrawable();
        badgeBg.setColor(dark ? Color.parseColor("#66000000") : Color.parseColor("#AAFFFFFF"));
        badgeBg.setCornerRadius(dp(11));
        tvMiniBadge.setBackground(badgeBg);
        tvMiniBadge.setTextColor(dark ? Color.WHITE : Color.parseColor("#1C1C1E"));

        TextView[] mks = {mk1, mk2, mk3, mk4, mk5, mk6, mk7, mk8, mk123, mkSpace};
        int keyFill = dark ? ("crystal".equals(gs) ? Color.parseColor("#28FFFFFF") : Color.parseColor("#3BFFFFFF"))
                           : Color.parseColor("#D8FFFFFF");
        int keyStroke = "neon".equals(gs) ? acc : (dark ? Color.parseColor("#38FFFFFF") : Color.parseColor("#24000000"));
        for (TextView k : mks) {
            GradientDrawable kd = new GradientDrawable();
            kd.setColor(keyFill);
            kd.setStroke(dp(0.8f), keyStroke);
            kd.setCornerRadius(dp(8));
            k.setBackground(kd);
            k.setTextColor(dark ? Color.WHITE : Color.parseColor("#1C1C1E"));
        }
        mkGo.setBackground(makeAccentPill(acc, 8f));
        mkGo.setTextColor(Color.WHITE);
    }

    private void updateThemeAndColorUI(boolean dark) {
        int accent = getAccentInt();
        int bgColor = dark ? Color.parseColor("#080A0F") : Color.parseColor("#E8ECF5");
        int textPrim = dark ? Color.WHITE : Color.parseColor("#1C1C1E");
        int textSec = dark ? Color.parseColor("#8E94A4") : Color.parseColor("#5C6272");

        mainRoot.setBackground(makeAmbientBackdrop(dark, accent));
        try {
            Window w = getWindow();
            w.setStatusBarColor(bgColor);
            w.setNavigationBarColor(bgColor);
            if (Build.VERSION.SDK_INT >= 23) {
                int flags = w.getDecorView().getSystemUiVisibility();
                flags = dark ? (flags & ~View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR) : (flags | View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
                w.getDecorView().setSystemUiVisibility(flags);
            }
        } catch (Throwable ignored) {}

        tvAppTitle.setTextColor(textPrim);
        tvSubPageTitle.setTextColor(textPrim);
        tvSubBack.setTextColor(accent);
        ivSubBackArrow.setColorFilter(accent);
        btnSubBack.setBackground(makeGlassPill(dark, 20f));

        // Language pill
        langSwitchPill.setBackground(makeSegmentTrack(dark));
        boolean en = "en".equals(prefs.getUiLanguage());
        btnUiFa.setBackground(!en ? makeAccentPill(accent, 14f) : null);
        btnUiFa.setTextColor(!en ? Color.WHITE : textSec);
        btnUiEn.setBackground(en ? makeAccentPill(accent, 14f) : null);
        btnUiEn.setTextColor(en ? Color.WHITE : textSec);

        // Search bar
        searchBarBox.setBackground(makeGlassPill(dark, 22f));
        ivSearchIcon.setColorFilter(textSec);
        etSearchSettings.setTextColor(textPrim);
        etSearchSettings.setHintTextColor(textSec);

        // Floating FAB & Test bar
        GradientDrawable fabBg = new GradientDrawable();
        fabBg.setShape(GradientDrawable.OVAL);
        fabBg.setColors(dark ? new int[]{Color.parseColor("#66324468"), Color.parseColor("#8810182C")} : new int[]{Color.parseColor("#EBFFFFFF"), Color.parseColor("#C8E4EEFF")});
        fabBg.setOrientation(GradientDrawable.Orientation.TOP_BOTTOM);
        fabBg.setStroke(dp(1.2f), dark ? Color.parseColor("#70FFFFFF") : Color.parseColor("#FFFFFFFF"));
        fabKeyboard.setBackground(fabBg);
        fabKeyboard.setColorFilter(textPrim);

        GradientDrawable tbBg = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                dark ? new int[]{Color.parseColor("#E61C263B"), Color.parseColor("#F0111726")}
                     : new int[]{Color.parseColor("#F4FFFFFF"), Color.parseColor("#EAF0F5FF")});
        tbBg.setStroke(dp(1.0f), dark ? Color.parseColor("#4EFFFFFF") : Color.parseColor("#28000000"));
        tbBg.setCornerRadius(dp(18));
        floatingTestBar.setBackground(tbBg);
        etTestArea.setTextColor(textPrim);
        etTestArea.setHintTextColor(textSec);
        btnCloseTestBar.setColorFilter(textSec);

        // Home group cards & icons
        groupCardKeyboard.setBackground(makeCardDrawable(dark, 22f));
        groupCardLook.setBackground(makeCardDrawable(dark, 22f));
        groupCardTools.setBackground(makeCardDrawable(dark, 22f));
        for (LinearLayout sc : subCards) sc.setBackground(makeCardDrawable(dark, 22f));

        for (FrameLayout ib : iconBgs) {
            GradientDrawable d = new GradientDrawable(
                    GradientDrawable.Orientation.TOP_BOTTOM,
                    dark ? new int[]{Color.parseColor("#38FFFFFF"), Color.parseColor("#1AFFFFFF")}
                         : new int[]{Color.parseColor("#DDFFFFFF"), Color.parseColor("#A8E6EEFF")});
            d.setStroke(dp(0.8f), dark ? Color.parseColor("#42FFFFFF") : Color.parseColor("#FFFFFFFF"));
            d.setCornerRadius(dp(10));
            ib.setBackground(d);
        }
        for (ImageView iv : rowIcons) iv.setColorFilter(textPrim);
        for (ImageView ch : rowChevrons) ch.setColorFilter(textSec);

        TextView[] navTitles = {tvNavSetup, tvNavLayout, tvNavTyping, tvNavAppearance, tvNavFeedback, tvNavVoice, tvNavBackup,
                tvThemeModeTitle, tvGlassStyleTitle, tvColorPaletteTitle, tvTouchFxTitle, tvLightLayerTitle, tvLayoutStyleTitle, tvFontTitle,
                tvSwNumberRow, tvSwTopBar, tvSwBottomBorders, tvSwAutocorrect, tvSwSuggestions, tvSwSwipe, tvSwPopup, tvSwSound, tvSwHaptic};
        for (TextView tv : navTitles) tv.setTextColor(textPrim);

        TextView[] secLabels = {tvGrpKeyboard, tvGrpLook, tvGrpTools, tvValSetup, tvValLayout, tvValTyping, tvValAppearance,
                tvValFeedback, tvValVoice, tvValBackup, tvSubSecSetup, tvSetupStatusDetail, tvPreviewHeader, tvThemeStyleHeader,
                tvGlassLabel, tvKeyHeightLabel, tvKeyWidthLabel, tvSizeLabel, tvFontSizeLabel, tvHapticStrengthLabel, tvVoiceDesc, tvBackupTitle};
        for (TextView tv : secLabels) tv.setTextColor(textSec);

        int divColor = dark ? Color.parseColor("#20FFFFFF") : Color.parseColor("#18000000");
        for (View dv : dividers) if (dv != null) dv.setBackgroundColor(divColor);

        // Segmented controls (exact 2325.jpg style!)
        segThemeTrack.setBackground(makeSegmentTrack(dark));
        segGlassTrack.setBackground(makeSegmentTrack(dark));
        segLayoutTrack.setBackground(makeSegmentTrack(dark));
        segFontTrack.setBackground(makeSegmentTrack(dark));
        segLightLayerTrack.setBackground(makeSegmentTrack(dark));

        String tm = prefs.getThemeMode();
        styleSegment(btnThemeAuto, "auto".equals(tm), dark, textPrim, textSec);
        styleSegment(btnThemeDark, "dark".equals(tm), dark, textPrim, textSec);
        styleSegment(btnThemeLight, "light".equals(tm), dark, textPrim, textSec);

        String gs = prefs.getGlassStyle();
        styleSegment(btnGlassFrosted, "frosted".equals(gs), dark, textPrim, textSec);
        styleSegment(btnGlassCrystal, "crystal".equals(gs), dark, textPrim, textSec);
        styleSegment(btnGlassNeon, "neon".equals(gs), dark, textPrim, textSec);
        styleSegment(btnGlassSmoked, "smoked".equals(gs), dark, textPrim, textSec);

        String ls = prefs.getLayoutStyle();
        styleSegment(btnLayoutIos, "ios".equals(ls), dark, textPrim, textSec);
        styleSegment(btnLayoutGboard, "gboard".equals(ls), dark, textPrim, textSec);
        styleSegment(btnLayoutSamsung, "samsung".equals(ls), dark, textPrim, textSec);
        styleSegment(btnLayoutSony, "sony".equals(ls), dark, textPrim, textSec);

        String fs = prefs.getFontMode();
        styleSegment(btnFontSystem, "system".equals(fs), dark, textPrim, textSec);
        styleSegment(btnFontIos, "ios".equals(fs), dark, textPrim, textSec);

        String ll = prefs.getLightEffectLayer();
        styleSegment(btnLayerOver, !"under".equals(ll), dark, textPrim, textSec);
        styleSegment(btnLayerUnder, "under".equals(ll), dark, textPrim, textSec);

        // Action buttons
        btnEnable.setBackground(makeAccentPill(accent, 14f));
        btnEnable.setTextColor(Color.WHITE);
        btnSelect.setBackground(makeGlassPill(dark, 14f));
        btnSelect.setTextColor(accent);
        btnBackupSettings.setBackground(makeAccentPill(accent, 14f));
        btnBackupSettings.setTextColor(Color.WHITE);
        btnRestoreSettings.setBackground(makeGlassPill(dark, 14f));
        btnRestoreSettings.setTextColor(accent);
        etPinTest.setBackground(makeGlassPill(dark, 14f));
        etPinTest.setTextColor(textPrim);
        etPinTest.setHintTextColor(textSec);

        // Touch effect horizontal pills
        String fx = prefs.getTouchEffect();
        Button[] fxBtns = {btnFxNone, btnFxRipple, btnFxGlow, btnFxSparks, btnFxStarburst, btnFxRainbow, btnFxIce, btnFxShatter};
        String[] fxKeys = {"none", "ripple", "glow", "sparks", "starburst", "rainbow", "ice", "shatter"};
        for (int i = 0; i < fxBtns.length; i++) {
            boolean sel = fx.equals(fxKeys[i]);
            fxBtns[i].setBackground(sel ? makeAccentPill(accent, 12f) : makeGlassPill(dark, 12f));
            fxBtns[i].setTextColor(sel ? Color.WHITE : textSec);
        }

        // Color swatches
        colorSwatchesRow.removeAllViews();
        String curColor = prefs.getColorTheme();
        for (int i = 0; i < colorKeys.length; i++) {
            final String key = colorKeys[i];
            int cVal = Color.parseColor(colorHex[i]);
            boolean sel = key.equals(curColor);
            View dot = new View(this);
            GradientDrawable gd = new GradientDrawable();
            gd.setShape(GradientDrawable.OVAL);
            gd.setColor(cVal);
            if (sel) gd.setStroke(dp(2.5f), dark ? Color.WHITE : Color.parseColor("#1C1C1E"));
            dot.setBackground(gd);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(34), dp(34));
            lp.setMarginEnd(dp(10));
            dot.setLayoutParams(lp);
            dot.setOnClickListener(v -> {
                prefs.setColorTheme(key);
                updateThemeAndColorUI(prefs.isEffectiveDark(this));
            });
            colorSwatchesRow.addView(dot);
        }

        int activeBlue = Color.parseColor("#0A84FF");
        int iosGreen = Color.parseColor("#34C759");
        android.content.res.ColorStateList trackTint = new android.content.res.ColorStateList(
                new int[][]{new int[]{android.R.attr.state_checked}, new int[]{}},
                new int[]{iosGreen, dark ? Color.parseColor("#38FFFFFF") : Color.parseColor("#2E000000")});
        android.content.res.ColorStateList thumbTint = new android.content.res.ColorStateList(
                new int[][]{new int[]{android.R.attr.state_checked}, new int[]{}},
                new int[]{Color.WHITE, Color.WHITE});
        Switch[] allSw = {switchNumberRow, switchTopBar, switchBottomBorders, switchAutocorrect, switchSuggestions, switchSwipe, switchPopup, switchSound, switchHaptic};
        for (Switch sw : allSw) {
            if (sw != null) {
                sw.setTrackTintList(trackTint);
                sw.setThumbTintList(thumbTint);
            }
        }
        android.content.res.ColorStateList blueCsl = android.content.res.ColorStateList.valueOf(activeBlue);
        SeekBar[] allSeeks = {seekGlass, seekKeyHeight, seekKeyWidth, seekSize, seekFontSize, seekHapticStrength};
        for (SeekBar sb : allSeeks) {
            if (sb != null) {
                sb.setProgressTintList(blueCsl);
                sb.setThumbTintList(blueCsl);
            }
        }

        updateMiniPreview();
        updateHomeValueSummaries();
        updateMicButtonUI();
    }

    private void styleSegment(Button b, boolean active, boolean dark, int textPrim, int textSec) {
        b.setBackground(active ? makeSegmentActive(dark) : null);
        b.setTextColor(active ? Color.WHITE : textSec);
    }

    private void updateMicButtonUI() {
        boolean dark = prefs.isEffectiveDark(this);
        boolean en = "en".equals(prefs.getUiLanguage());
        boolean granted = checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED;
        btnMicPermission.setBackground(makeGlassPill(dark, 14f));
        if (granted) {
            btnMicPermission.setText(en ? "🎙️ Microphone active & ready ✓" : "🎙️ مجوز میکروفون فعال و آماده است ✓");
            btnMicPermission.setTextColor(Color.parseColor("#30D158"));
        } else {
            btnMicPermission.setText(en ? "🎙️ Grant Microphone Permission" : "🎙️ فعال‌سازی مجوز میکروفون (تایپ صوتی)");
            btnMicPermission.setTextColor(Color.parseColor("#38E8FF"));
        }
    }

    private void updateKeyboardStatus() {
        boolean en = "en".equals(prefs.getUiLanguage());
        boolean enabled = false;
        try {
            InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
            if (imm != null) {
                List<InputMethodInfo> list = imm.getEnabledInputMethodList();
                for (InputMethodInfo info : list) {
                    if (info.getPackageName().equals(getPackageName())) { enabled = true; break; }
                }
            }
        } catch (Throwable ignored) {}
        tvValSetup.setText(enabled ? (en ? "Active ✓" : "فعال ✓") : (en ? "Setup" : "غیرفعال"));
        tvSetupStatusDetail.setText(enabled
                ? (en ? "i keyboard is enabled and ready to use." : "کیبورد i keyboard فعال و آماده استفاده است.")
                : (en ? "Tap Enable first, then Select i keyboard." : "ابتدا روی «۱. فعال‌سازی» و سپس «۲. انتخاب کیبورد» بزنید."));
        updateMicButtonUI();
        updateHomeValueSummaries();
    }

    @Override
    protected void onResume() {
        super.onResume();
        updateKeyboardStatus();
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == 1001) {
            updateMicButtonUI();
            updateHomeValueSummaries();
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode != RESULT_OK || data == null || data.getData() == null) return;
        android.net.Uri uri = data.getData();
        boolean en = "en".equals(prefs.getUiLanguage());
        if (requestCode == REQ_BACKUP_SETTINGS) {
            try (java.io.OutputStream os = getContentResolver().openOutputStream(uri)) {
                if (os != null) {
                    String json = prefs.exportToJson();
                    os.write(json.getBytes(java.nio.charset.StandardCharsets.UTF_8));
                    os.flush();
                    Toast.makeText(this, en ? "Settings backup saved ✓" : "پشتیبان تنظیمات ذخیره شد ✓", Toast.LENGTH_SHORT).show();
                }
            } catch (Throwable t) {
                Toast.makeText(this, en ? "Backup failed" : "خطا در ذخیره پشتیبان", Toast.LENGTH_SHORT).show();
            }
        } else if (requestCode == REQ_RESTORE_SETTINGS) {
            try (java.io.InputStream is = getContentResolver().openInputStream(uri)) {
                if (is != null) {
                    java.io.ByteArrayOutputStream bos = new java.io.ByteArrayOutputStream();
                    byte[] buf = new byte[4096];
                    int n;
                    while ((n = is.read(buf)) > 0) bos.write(buf, 0, n);
                    String json = new String(bos.toByteArray(), java.nio.charset.StandardCharsets.UTF_8);
                    if (prefs.importFromJson(json)) {
                        Toast.makeText(this, en ? "Settings restored ✓" : "تنظیمات با موفقیت بازیابی شد ✓", Toast.LENGTH_SHORT).show();
                        recreate();
                    } else {
                        Toast.makeText(this, en ? "Invalid backup file" : "فایل پشتیبان معتبر نیست", Toast.LENGTH_SHORT).show();
                    }
                }
            } catch (Throwable t) {
                Toast.makeText(this, en ? "Restore failed" : "خطا در بازیابی تنظیمات", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private int dp(float v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}
""",

    "src/com/ios27/liquidkeyboard/IOS27InputMethodService.java": """package com.ios27.liquidkeyboard;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.content.res.Configuration;
import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.inputmethodservice.InputMethodService;
import android.os.Bundle;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.widget.Toast;
import android.media.AudioManager;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.text.InputType;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.view.Window;
import android.view.WindowManager;
import android.view.Display;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.PathInterpolator;
import android.view.animation.OvershootInterpolator;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputConnection;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.GridLayout;
import android.widget.HorizontalScrollView;
import android.widget.ScrollView;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.PopupWindow;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class IOS27InputMethodService extends InputMethodService {

    private KeyboardPrefs prefs;
    private AudioManager audioManager;
    private android.media.SoundPool iosSoundPool;
    private int sndTapId = 0, sndDeleteId = 0, sndModId = 0;
    private ClipboardManager clipboardManager;

    private LinearLayout rootView;
    private LinearLayout rowsContainer;
    private LinearLayout numpadContainer;
    private LinearLayout suggestionStrip;
    private LinearLayout suggestionsContainer;
    private VoiceGlowBar voiceGlowBar;
    private static volatile String pendingVoiceText = null;
    private static volatile boolean pendingAutoStartVoice = false;
    private static java.lang.ref.WeakReference<IOS27InputMethodService> activeServiceRef = null;

    public static void deliverVoiceResult(String text) {
        pendingVoiceText = text;
        IOS27InputMethodService svc = activeServiceRef != null ? activeServiceRef.get() : null;
        if (svc != null) {
            svc.handler.post(svc::flushPendingVoiceText);
        }
    }

    public static void onMicPermissionGranted() {
        pendingAutoStartVoice = true;
        IOS27InputMethodService svc = activeServiceRef != null ? activeServiceRef.get() : null;
        if (svc != null) {
            svc.handler.postDelayed(svc::checkAutoStartVoice, 180);
        }
    }

    private ImageButton btnQuickSettings;
    private LinearLayout btnClipboardPaste;
    private ImageView ivClipboardIcon;
    private TextView tvClipboardLabel;
    private ImageButton btnQuickNumpad;
    private LinearLayout settingsPanel;
    private boolean isSettingsOpen = false;
    private LinearLayout emojiPanel;
    private TextView tvEmojiCategoryTitle;
    private LinearLayout btnEmojiSearch;
    private ImageView ivEmojiSearchIcon;
    private TextView tvEmojiSearchLabel;
    private HorizontalScrollView emojiFilterScroll;
    private LinearLayout emojiFilterRow;
    private FrameLayout emojiCardFrame;
    private HorizontalScrollView emojiScrollView;
    private HorizontalScrollView emojiTabsDock;
    private LinearLayout emojiTabs;
    private GridLayout emojiGrid;
    private TextView btnEmojiBack;
    private ImageButton btnEmojiBackspace;
    private LinearLayout bottomBar;
    private Button btnMode;
    private ImageButton btnEmoji;
    private ImageButton btnLang;
    private Button btnSpace;
    private ImageButton btnZwnj;
    private Button btnPeriod;
    private KeyLightContainer keyLightContainer;
    private SwipeOverlayLayout swipeOverlay;
    private ImageButton btnVoice;
    private LinearLayout btnReturn;
    private TextView tvReturnLabel;
    private ImageView ivReturnIcon;
    private SpeechRecognizer speechRecognizer;
    private boolean isVoiceListening = false;
    private List<String> lastSwipeAlts = null;
    private String lastSwipeCommitted = null;

    private String currentMode = "alpha";
    private boolean isShift = false;
    private boolean isCaps = false;
    private boolean isEmojiOpen = false;
    private boolean isNumpadMode = false;
    private boolean numpadPersianDigits = false;
    private int emojiTabIndex = 1;
    private boolean isEmojiSearchOpen = false;
    private int emojiFilterIndex = 0;
    private final List<String> recentEmojis = new ArrayList<>();
    private long lastSpaceTime = 0L;
    private long lastShiftTime = 0L;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final PathInterpolator iosPressInterpolator = new PathInterpolator(0.20f, 0.0f, 0.15f, 1.0f);
    private final PathInterpolator springInterpolator = new PathInterpolator(0.18f, 1.18f, 0.32f, 1.0f);
    private final PathInterpolator smoothInterpolator = new PathInterpolator(0.22f, 1.0f, 0.36f, 1.0f);
    private Runnable deleteRunnable;
    private PopupWindow altPopup;
    private PopupWindow keyPreviewPopup;
    private TextView keyPreviewText;
    private Typeface iosFontFa;
    private Typeface iosFontEn;

    @Override
    public void onCreate() {
        super.onCreate();
        activeServiceRef = new java.lang.ref.WeakReference<>(this);
        prefs = new KeyboardPrefs(this);
        for (String e : KeyboardLayouts.EMOJI_CATS[0]) recentEmojis.add(e);
        audioManager = (AudioManager) getSystemService(Context.AUDIO_SERVICE);
        try {
            android.media.AudioAttributes attrs = new android.media.AudioAttributes.Builder()
                    .setUsage(android.media.AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                    .setContentType(android.media.AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build();
            iosSoundPool = new android.media.SoundPool.Builder()
                    .setMaxStreams(8)
                    .setAudioAttributes(attrs)
                    .build();
            sndTapId = iosSoundPool.load(this, R.raw.ios_key_tap, 1);
            sndDeleteId = iosSoundPool.load(this, R.raw.ios_key_delete, 1);
            sndModId = iosSoundPool.load(this, R.raw.ios_key_mod, 1);
        } catch (Throwable ignored) {}
        clipboardManager = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        try {
            iosFontFa = Typeface.createFromAsset(getAssets(), "fonts/ios_fa.ttf");
        } catch (Throwable ignored) {}
        try {
            iosFontEn = Typeface.createFromAsset(getAssets(), "fonts/ios_en.ttf");
        } catch (Throwable ignored) {}
        prefs.raw().registerOnSharedPreferenceChangeListener(livePrefListener);
    }

    private final SharedPreferences.OnSharedPreferenceChangeListener livePrefListener = (sp, key) -> {
        handler.post(() -> {
            if (rootView != null) {
                applyRealLiquidGlassWindow();
                renderAll(false);
                if (isEmojiOpen) renderEmojiPanel();
                if (isSettingsOpen) renderQuickSettingsPanel();
                refreshClipboardPill();
                updateSuggestions();
            }
        });
    };

    @Override
    public void onDestroy() {
        try { prefs.raw().unregisterOnSharedPreferenceChangeListener(livePrefListener); } catch (Throwable ignored) {}
        stopVoiceTyping();
        super.onDestroy();
    }

    private Typeface getActiveTypeface(boolean isPersian) {
        if ("ios".equals(prefs.getFontMode())) {
            if (isPersian && iosFontFa != null) return iosFontFa;
            if (!isPersian && iosFontEn != null) return iosFontEn;
            if (iosFontFa != null) return iosFontFa;
        }
        return Typeface.DEFAULT;
    }

    @Override
    public View onCreateInputView() {
        rootView = (LinearLayout) getLayoutInflater().inflate(R.layout.keyboard_view, null);
        rowsContainer = rootView.findViewById(R.id.rowsContainer);
        if (rowsContainer != null) rowsContainer.setMotionEventSplittingEnabled(true);
        numpadContainer = rootView.findViewById(R.id.numpadContainer);
        voiceGlowBar = rootView.findViewById(R.id.voiceGlowBar);
        if (voiceGlowBar != null) {
            voiceGlowBar.setOnCloseClickListener(v -> {
                playFeedback(v, AudioManager.FX_KEYPRESS_STANDARD);
                stopVoiceTyping();
            });
            voiceGlowBar.setOnMicTapListener(v -> {
                playFeedback(v, AudioManager.FX_KEYPRESS_STANDARD);
                if (!isVoiceListening) {
                    toggleVoiceTyping();
                } else {
                    restartInlineVoiceListening();
                }
            });
        }
        suggestionStrip = rootView.findViewById(R.id.suggestionStrip);
        suggestionsContainer = rootView.findViewById(R.id.suggestionsContainer);
        btnQuickSettings = rootView.findViewById(R.id.btnQuickSettings);
        btnClipboardPaste = rootView.findViewById(R.id.btnClipboardPaste);
        ivClipboardIcon = rootView.findViewById(R.id.ivClipboardIcon);
        tvClipboardLabel = rootView.findViewById(R.id.tvClipboardLabel);
        btnQuickNumpad = rootView.findViewById(R.id.btnQuickNumpad);
        settingsPanel = rootView.findViewById(R.id.settingsPanel);
        emojiPanel = rootView.findViewById(R.id.emojiPanel);
        tvEmojiCategoryTitle = rootView.findViewById(R.id.tvEmojiCategoryTitle);
        btnEmojiSearch = rootView.findViewById(R.id.btnEmojiSearch);
        ivEmojiSearchIcon = rootView.findViewById(R.id.ivEmojiSearchIcon);
        tvEmojiSearchLabel = rootView.findViewById(R.id.tvEmojiSearchLabel);
        emojiFilterScroll = rootView.findViewById(R.id.emojiFilterScroll);
        emojiFilterRow = rootView.findViewById(R.id.emojiFilterRow);
        emojiCardFrame = rootView.findViewById(R.id.emojiCardFrame);
        emojiScrollView = rootView.findViewById(R.id.emojiScrollView);
        emojiTabsDock = rootView.findViewById(R.id.emojiTabsDock);
        emojiTabs = rootView.findViewById(R.id.emojiTabs);
        emojiCardFrame.setOutlineProvider(ViewOutlineProvider.BACKGROUND);
        emojiCardFrame.setClipToOutline(true);
        emojiTabsDock.setOutlineProvider(ViewOutlineProvider.BACKGROUND);
        emojiTabsDock.setClipToOutline(true);
        emojiGrid = rootView.findViewById(R.id.emojiGrid);
        btnEmojiBack = rootView.findViewById(R.id.btnEmojiBack);
        btnEmojiBackspace = rootView.findViewById(R.id.btnEmojiBackspace);
        bottomBar = rootView.findViewById(R.id.bottomBar);
        if (bottomBar != null) bottomBar.setMotionEventSplittingEnabled(true);
        btnMode = rootView.findViewById(R.id.btnMode);
        btnEmoji = rootView.findViewById(R.id.btnEmoji);
        btnLang = rootView.findViewById(R.id.btnLang);
        btnSpace = rootView.findViewById(R.id.btnSpace);
        btnZwnj = rootView.findViewById(R.id.btnZwnj);
        btnPeriod = rootView.findViewById(R.id.btnPeriod);
        keyLightContainer = rootView.findViewById(R.id.keyboardTray);
        swipeOverlay = rootView.findViewById(R.id.swipeOverlay);
        btnVoice = rootView.findViewById(R.id.btnVoice);
        btnReturn = rootView.findViewById(R.id.btnReturn);
        tvReturnLabel = rootView.findViewById(R.id.tvReturnLabel);
        ivReturnIcon = rootView.findViewById(R.id.ivReturnIcon);
        swipeOverlay.setOnSwipeWordListener(this::handleSwipeWord);

        applyRealLiquidGlassWindow();
        initKeyPreviewPopup();
        setupBottomBar();
        renderEmojiPanel();
        renderAll(false);
        return rootView;
    }

    private float sizeScale() {
        return prefs.getKeyboardSize() / 100f;
    }

    private float keyHeightScale() {
        return prefs.getKeyHeight() / 100f;
    }

    private float keyWidthScale() {
        return prefs.getKeyWidth() / 100f;
    }

    private float fontScalePref() {
        return prefs.getFontSize() / 100f;
    }

    private void applyRealLiquidGlassWindow() {
        try {
            if (getWindow() != null && getWindow().getWindow() != null) {
                Window w = getWindow().getWindow();
                w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
                w.setDimAmount(0f);
                try {
                    WindowManager wm = (WindowManager) getSystemService(Context.WINDOW_SERVICE);
                    Display disp = (Build.VERSION.SDK_INT >= 30 && rootView != null && rootView.getDisplay() != null)
                        ? rootView.getDisplay()
                        : (wm != null ? wm.getDefaultDisplay() : null);
                    if (disp != null) {
                        Display.Mode activeMode = disp.getMode();
                        WindowManager.LayoutParams lp = w.getAttributes();
                        if (activeMode != null) {
                            lp.preferredDisplayModeId = activeMode.getModeId();
                            lp.preferredRefreshRate = activeMode.getRefreshRate();
                            w.setAttributes(lp);
                        }
                    }
                } catch (Throwable ignored) {}
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    int intensity = prefs.getGlassIntensity();
                    String gs = prefs.getGlassStyle();
                    float mult = "crystal".equals(gs) ? 1.25f : ("smoked".equals(gs) ? 0.85f : 1.0f);
                    int blurRadius = Math.round((18 + (intensity / 100f) * 52) * mult);
                    w.addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND);
                    w.setBackgroundBlurRadius(Math.min(95, blurRadius));
                }
            }
        } catch (Throwable ignored) {}
    }

    private void animatePressDown(View v, float scale) {
        v.animate().cancel();
        v.setAlpha(1f);
        float lift = scale > 1f ? -dp(1.6f) : dp(0.8f);
        v.animate()
            .scaleX(scale)
            .scaleY(scale)
            .translationY(lift)
            .setDuration(72)
            .setInterpolator(iosPressInterpolator)
            .start();
    }

    @Override
    public void onUpdateSelection(int oldSelStart, int oldSelEnd, int newSelStart, int newSelEnd, int candidatesStart, int candidatesEnd) {
        super.onUpdateSelection(oldSelStart, oldSelEnd, newSelStart, newSelEnd, candidatesStart, candidatesEnd);
        if (rootView != null && !isEmojiOpen && !isNumpadMode) {
            updateSuggestions();
        }
    }

    private void animateSpringRelease(View v) {
        v.animate().cancel();
        v.setAlpha(1f);
        v.animate()
            .scaleX(1f)
            .scaleY(1f)
            .translationY(0f)
            .setDuration(200)
            .setInterpolator(springInterpolator)
            .start();
    }

    private void attachSpringTap(View v, Runnable onTap) {
        attachSpringTap(v, true, onTap);
    }

    private void attachSpringTap(View v, boolean triggerLight, Runnable onTap) {
        v.setOnTouchListener((view, event) -> {
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    view.setPressed(true);
                    animatePressDown(view, 0.92f);
                    if (triggerLight) triggerLightEffectForView(view);
                    return true;
                case MotionEvent.ACTION_UP:
                    view.setPressed(false);
                    animateSpringRelease(view);
                    onTap.run();
                    return true;
                case MotionEvent.ACTION_CANCEL:
                    view.setPressed(false);
                    animateSpringRelease(view);
                    return true;
            }
            return false;
        });
    }

    private void initKeyPreviewPopup() {
        keyPreviewText = new TextView(this);
        keyPreviewText.setGravity(Gravity.CENTER);
        keyPreviewText.setTextSize(26f);
        keyPreviewText.setTypeface(Typeface.DEFAULT);
        keyPreviewPopup = new PopupWindow(keyPreviewText, dp(48), dp(56), false);
        keyPreviewPopup.setTouchable(false);
        keyPreviewPopup.setElevation(18f);
    }

    private void showKeyPreview(View anchor, String label) {
        if (!prefs.isPopupEnabled()) return;
        boolean dark = prefs.isEffectiveDark(this);
        keyPreviewText.setText(label);
        keyPreviewText.setTextSize(26f * fontScalePref());
        keyPreviewText.setTypeface(getActiveTypeface(prefs.getLanguage().equals("fa")));
        keyPreviewText.setTextColor(dark ? Color.WHITE : Color.parseColor("#1C1C1E"));
        keyPreviewText.setBackgroundResource(dark ? R.drawable.bg_popup_glass_dark : R.drawable.bg_popup_glass_light);
        if (keyPreviewPopup.isShowing()) keyPreviewPopup.dismiss();
        int xOff = (anchor.getWidth() - dp(48)) / 2;
        int yOff = -anchor.getHeight() - dp(62);
        try {
            keyPreviewText.animate().cancel();
            keyPreviewText.setAlpha(0f);
            keyPreviewText.setScaleX(0.72f);
            keyPreviewText.setScaleY(0.72f);
            keyPreviewText.setTranslationY(dp(10));
            keyPreviewPopup.showAsDropDown(anchor, xOff, yOff);
            keyPreviewText.animate()
                .alpha(1f)
                .scaleX(1f)
                .scaleY(1f)
                .translationY(0f)
                .setDuration(115)
                .setInterpolator(springInterpolator)
                .withLayer()
                .start();
        } catch (Throwable ignored) {}
    }

    private void hideKeyPreview() {
        if (keyPreviewPopup != null && keyPreviewPopup.isShowing()) {
            try { keyPreviewPopup.dismiss(); } catch (Throwable ignored) {}
        }
    }

    private boolean isNumericInputType(EditorInfo info) {
        if (info == null) return false;
        int cls = info.inputType & InputType.TYPE_MASK_CLASS;
        return cls == InputType.TYPE_CLASS_NUMBER
            || cls == InputType.TYPE_CLASS_PHONE
            || cls == InputType.TYPE_CLASS_DATETIME;
    }

    @Override
    public void onConfigurationChanged(Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        if (rootView != null && "auto".equals(prefs.getThemeMode())) {
            applyRealLiquidGlassWindow();
            renderAll(false);
            updateSuggestions();
        }
    }

    private int getAccentColor() {
        switch (prefs.getColorTheme()) {
            case "ocean": return Color.parseColor("#00B4D8");
            case "purple": return Color.parseColor("#BF5AF2");
            case "rose": return Color.parseColor("#FF375F");
            case "emerald": return Color.parseColor("#30D158");
            case "amber": return Color.parseColor("#FF9F0A");
            case "aurora": return Color.parseColor("#5E5CE6");
            case "sunset": return Color.parseColor("#FF6B4A");
            case "mint": return Color.parseColor("#2EE6C5");
            case "obsidian": return Color.parseColor("#8E8E93");
            default: return Color.parseColor("#0A84FF");
        }
    }

    private float getLayoutCornerRadiusDp() {
        switch (prefs.getLayoutStyle()) {
            case "gboard": return 9f;
            case "samsung": return 11f;
            case "sony": return 6.5f;
            default: return 8.5f;
        }
    }

    private GradientDrawable makeTrayDrawable(boolean dark) {
        String c = prefs.getColorTheme();
        String gs = prefs.getGlassStyle();
        int acc = getAccentColor();
        int startC, endC, strokeC;
        if (dark) {
            strokeC = "neon".equals(gs)
                ? Color.argb(150, Color.red(acc), Color.green(acc), Color.blue(acc))
                : ("crystal".equals(gs) ? Color.parseColor("#48FFFFFF") : Color.parseColor("#26FFFFFF"));
            switch (c) {
                case "ocean":    startC = Color.parseColor("#D40B1B2B"); endC = Color.parseColor("#EB06101B"); break;
                case "purple":   startC = Color.parseColor("#D41A102B"); endC = Color.parseColor("#EB0E081A"); break;
                case "rose":     startC = Color.parseColor("#D426101B"); endC = Color.parseColor("#EB160810"); break;
                case "emerald":  startC = Color.parseColor("#D40B2118"); endC = Color.parseColor("#EB06140E"); break;
                case "amber":    startC = Color.parseColor("#D424190C"); endC = Color.parseColor("#EB140D06"); break;
                case "aurora":   startC = Color.parseColor("#D4141838"); endC = Color.parseColor("#EB09222B"); break;
                case "sunset":   startC = Color.parseColor("#D42B1418"); endC = Color.parseColor("#EB1B0B1E"); break;
                case "mint":     startC = Color.parseColor("#D40A2424"); endC = Color.parseColor("#EB061619"); break;
                case "obsidian": startC = Color.parseColor("#DE0B0B0D"); endC = Color.parseColor("#F5030305"); break;
                default:         startC = Color.parseColor("#82121216"); endC = Color.parseColor("#A40A0A0E"); break;
            }
            if ("crystal".equals(gs)) {
                startC = Color.argb(112, Color.red(startC), Color.green(startC), Color.blue(startC));
                endC = Color.argb(148, Color.red(endC), Color.green(endC), Color.blue(endC));
            } else if ("smoked".equals(gs)) {
                startC = Color.argb(214, Math.max(0, Color.red(startC) - 6), Math.max(0, Color.green(startC) - 6), Math.max(0, Color.blue(startC) - 6));
                endC = Color.argb(236, 4, 4, 7);
            }
        } else {
            strokeC = "neon".equals(gs)
                ? Color.argb(145, Color.red(acc), Color.green(acc), Color.blue(acc))
                : ("crystal".equals(gs) ? Color.parseColor("#F0FFFFFF") : Color.parseColor("#D4FFFFFF"));
            switch (c) {
                case "ocean":    startC = Color.parseColor("#CEE3F4FC"); endC = Color.parseColor("#DFCEEAF8"); break;
                case "purple":   startC = Color.parseColor("#CEF1E8FC"); endC = Color.parseColor("#DFE4D5F8"); break;
                case "rose":     startC = Color.parseColor("#CEFCE8EE"); endC = Color.parseColor("#DFF8D6E0"); break;
                case "emerald":  startC = Color.parseColor("#CEE6F9EE"); endC = Color.parseColor("#DFD2F2DF"); break;
                case "amber":    startC = Color.parseColor("#CEFCF3E3"); endC = Color.parseColor("#DFF8E6CA"); break;
                case "aurora":   startC = Color.parseColor("#CEE6EAFC"); endC = Color.parseColor("#DFD4F2F0"); break;
                case "sunset":   startC = Color.parseColor("#CEFDEBE6"); endC = Color.parseColor("#DFF8D9E6"); break;
                case "mint":     startC = Color.parseColor("#CEE3FBF7"); endC = Color.parseColor("#DFCCF5EE"); break;
                case "obsidian": startC = Color.parseColor("#DCE4E6EB"); endC = Color.parseColor("#EBD4D7DF"); break;
                default:         startC = Color.parseColor("#D4CFD4E4"); endC = Color.parseColor("#E2C6CCDE"); break;
            }
            if ("crystal".equals(gs)) {
                startC = Color.argb(142, Color.red(startC), Color.green(startC), Color.blue(startC));
                endC = Color.argb(168, Color.red(endC), Color.green(endC), Color.blue(endC));
            } else if ("smoked".equals(gs)) {
                startC = Color.argb(232, Math.max(0, Color.red(startC) - 12), Math.max(0, Color.green(startC) - 12), Math.max(0, Color.blue(startC) - 12));
                endC = Color.argb(244, Math.max(0, Color.red(endC) - 14), Math.max(0, Color.green(endC) - 14), Math.max(0, Color.blue(endC) - 14));
            }
        }
        GradientDrawable gd = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{startC, endC});
        float r = dp(28);
        gd.setCornerRadii(new float[]{r, r, r, r, 0f, 0f, 0f, 0f});
        gd.setStroke(Math.max(1, dp("neon".equals(gs) ? 1.2f : 0.85f)), strokeC);
        return gd;
    }

    private StateListDrawable makeKeyGlassDrawable(boolean dark, boolean isSpace, boolean isActionPill) {
        String gs = prefs.getGlassStyle();
        int acc = getAccentColor();
        float radius = dp(isSpace ? Math.max(8.5f, getLayoutCornerRadiusDp()) : getLayoutCornerRadiusDp());

        int fillNorm, fillPress, strokeNorm;
        float strokeW = 0.7f;

        if (dark) {
            if ("crystal".equals(gs)) {
                fillNorm = isActionPill ? Color.parseColor("#1EFFFFFF") : Color.parseColor("#26FFFFFF");
                fillPress = Color.parseColor("#4AFFFFFF");
                strokeNorm = Color.parseColor("#48FFFFFF");
                strokeW = 0.85f;
            } else if ("neon".equals(gs)) {
                fillNorm = isActionPill ? Color.parseColor("#2410131C") : Color.parseColor("#32161A26");
                fillPress = Color.argb(120, Color.red(acc), Color.green(acc), Color.blue(acc));
                strokeNorm = Color.argb(isSpace ? 175 : 130, Color.red(acc), Color.green(acc), Color.blue(acc));
                strokeW = 1.0f;
            } else if ("smoked".equals(gs)) {
                fillNorm = isActionPill ? Color.parseColor("#22FFFFFF") : Color.parseColor("#2CFFFFFF");
                fillPress = Color.parseColor("#4AFFFFFF");
                strokeNorm = Color.parseColor("#1AFFFFFF");
                strokeW = 0.6f;
            } else {
                fillNorm = isActionPill ? Color.parseColor("#2AFFFFFF") : (isSpace ? Color.parseColor("#32FFFFFF") : Color.parseColor("#38FFFFFF"));
                fillPress = Color.parseColor("#58FFFFFF");
                strokeNorm = Color.parseColor("#24FFFFFF");
                strokeW = 0.7f;
            }
        } else {
            if ("crystal".equals(gs)) {
                fillNorm = isActionPill ? Color.parseColor("#96FFFFFF") : Color.parseColor("#B8FFFFFF");
                fillPress = Color.parseColor("#EEFFFFFF");
                strokeNorm = Color.parseColor("#EEFFFFFF");
                strokeW = 0.9f;
            } else if ("neon".equals(gs)) {
                fillNorm = isActionPill ? Color.parseColor("#B8FFFFFF") : Color.parseColor("#D4FFFFFF");
                fillPress = Color.argb(75, Color.red(acc), Color.green(acc), Color.blue(acc));
                strokeNorm = Color.argb(isSpace ? 165 : 115, Color.red(acc), Color.green(acc), Color.blue(acc));
                strokeW = 1.0f;
            } else if ("smoked".equals(gs)) {
                fillNorm = isActionPill ? Color.parseColor("#C8EAECEF") : Color.parseColor("#E2EFF1F5");
                fillPress = Color.parseColor("#FFFFFFFF");
                strokeNorm = Color.parseColor("#20000000");
                strokeW = 0.6f;
            } else {
                fillNorm = isActionPill ? Color.parseColor("#D2FFFFFF") : Color.parseColor("#ECFFFFFF");
                fillPress = Color.parseColor("#FFFFFFFF");
                strokeNorm = Color.parseColor("#1C000000");
                strokeW = 0.65f;
            }
        }

        GradientDrawable dNorm = new GradientDrawable();
        dNorm.setColor(fillNorm);
        dNorm.setCornerRadius(radius);
        dNorm.setStroke(Math.max(1, dp(strokeW)), strokeNorm);

        GradientDrawable dPress = new GradientDrawable();
        dPress.setColor(fillPress);
        dPress.setCornerRadius(radius);
        dPress.setStroke(Math.max(1, dp(strokeW)), strokeNorm);

        StateListDrawable sld = new StateListDrawable();
        sld.addState(new int[]{android.R.attr.state_pressed}, dPress);
        sld.addState(new int[]{}, dNorm);
        return sld;
    }

    private StateListDrawable makeAccentDrawable(float radiusDp) {
        int acc = getAccentColor();
        int pressed = Color.argb(255, Math.max(0, Color.red(acc) - 35), Math.max(0, Color.green(acc) - 35), Math.max(0, Color.blue(acc) - 35));
        GradientDrawable dNorm = new GradientDrawable();
        dNorm.setColor(Color.argb(232, Color.red(acc), Color.green(acc), Color.blue(acc)));
        dNorm.setCornerRadius(dp(radiusDp));
        dNorm.setStroke(Math.max(1, dp(0.7f)), Color.parseColor("#55FFFFFF"));
        GradientDrawable dPress = new GradientDrawable();
        dPress.setColor(pressed);
        dPress.setCornerRadius(dp(radiusDp));
        StateListDrawable sld = new StateListDrawable();
        sld.addState(new int[]{android.R.attr.state_pressed}, dPress);
        sld.addState(new int[]{}, dNorm);
        return sld;
    }

    @Override
    public void onStartInputView(EditorInfo info, boolean restarting) {
        super.onStartInputView(info, restarting);
        isEmojiOpen = false;
        isSettingsOpen = false;
        isNumpadMode = isNumericInputType(info);
        handler.postDelayed(this::flushPendingVoiceText, 120);
        handler.postDelayed(this::checkAutoStartVoice, 220);
        numpadPersianDigits = false;
        applyRealLiquidGlassWindow();
        renderAll(false);
        refreshClipboardPill();
        updateSuggestions();

        rootView.animate().cancel();
        rootView.setAlpha(0f);
        rootView.setTranslationY(dp(22));
        rootView.setScaleY(0.97f);
        rootView.animate()
            .alpha(1f)
            .translationY(0f)
            .scaleY(1f)
            .setDuration(260)
            .setInterpolator(smoothInterpolator)
            .withLayer()
            .start();
    }

    private void setupBottomBar() {
        attachSpringTap(btnQuickSettings, () -> {
            playFeedback(btnQuickSettings, AudioManager.FX_KEYPRESS_STANDARD);
            isSettingsOpen = !isSettingsOpen;
            if (isSettingsOpen) {
                isEmojiOpen = false;
                isNumpadMode = false;
                renderAll(true);
                renderQuickSettingsPanel();
            } else {
                renderAll(true);
            }
        });

        attachSpringTap(btnEmoji, () -> {
            playFeedback(btnEmoji, AudioManager.FX_KEYPRESS_STANDARD);
            isNumpadMode = false;
            isSettingsOpen = false;
            isEmojiOpen = true;
            isEmojiSearchOpen = false;
            emojiFilterIndex = 0;
            renderAll(true);
            renderEmojiPanel();
        });

        attachSpringTap(btnEmojiBack, () -> {
            playFeedback(btnEmojiBack, AudioManager.FX_KEYPRESS_STANDARD);
            isEmojiOpen = false;
            isEmojiSearchOpen = false;
            emojiFilterIndex = 0;
            renderAll(true);
        });

        attachBackspaceTouch(btnEmojiBackspace);

        attachSpringTap(btnEmojiSearch, () -> {
            playFeedback(btnEmojiSearch, AudioManager.FX_KEYPRESS_STANDARD);
            isEmojiSearchOpen = !isEmojiSearchOpen;
            if (!isEmojiSearchOpen) emojiFilterIndex = 0;
            renderEmojiPanel();
        });
        attachSpringTap(btnQuickNumpad, () -> {
            playFeedback(btnQuickNumpad, AudioManager.FX_KEYPRESS_STANDARD);
            isEmojiOpen = false;
            isNumpadMode = !isNumpadMode;
            renderAll(true);
        });

        final boolean[] modeLongPressed = {false};
        final Runnable modeLongRun = () -> {
            modeLongPressed[0] = true;
            playFeedback(btnMode, AudioManager.FX_KEYPRESS_STANDARD);
            isEmojiOpen = false;
            isNumpadMode = !isNumpadMode;
            renderAll(true);
        };
        btnMode.setOnTouchListener((v, event) -> {
            switch (event.getAction()) {
                case MotionEvent.ACTION_DOWN:
                    modeLongPressed[0] = false;
                    v.setPressed(true);
                    animatePressDown(v, 0.92f);
                    handler.postDelayed(modeLongRun, 420);
                    return true;
                case MotionEvent.ACTION_UP:
                    handler.removeCallbacks(modeLongRun);
                    v.setPressed(false);
                    animateSpringRelease(v);
                    if (!modeLongPressed[0]) {
                        playFeedback(v, AudioManager.FX_KEYPRESS_STANDARD);
                        isEmojiOpen = false;
                        isNumpadMode = false;
                        currentMode = currentMode.equals("alpha") ? "num" : "alpha";
                        renderAll(true);
                    }
                    return true;
                case MotionEvent.ACTION_CANCEL:
                    handler.removeCallbacks(modeLongRun);
                    v.setPressed(false);
                    animateSpringRelease(v);
                    return true;
            }
            return false;
        });

        attachSpringTap(btnLang, () -> {
            playFeedback(btnLang, AudioManager.FX_KEYPRESS_STANDARD);
            isEmojiOpen = false;
            isNumpadMode = false;
            prefs.setLanguage(prefs.getLanguage().equals("fa") ? "en" : "fa");
            currentMode = "alpha";
            isShift = false;
            isCaps = false;
            renderAll(true);
            updateSuggestions();
        });

        final float[] startX = {0f};
        final boolean[] dragged = {false};
        btnSpace.setOnTouchListener((v, event) -> {
            switch (event.getAction()) {
                case MotionEvent.ACTION_DOWN:
                    startX[0] = event.getX();
                    dragged[0] = false;
                    v.setPressed(true);
                    animatePressDown(v, 0.97f);
                    triggerLightEffectForView(v);
                    return true;
                case MotionEvent.ACTION_MOVE:
                    float dx = event.getX() - startX[0];
                    if (Math.abs(dx) > 24f) {
                        dragged[0] = true;
                        int keyCode = dx > 0 ? KeyEvent.KEYCODE_DPAD_RIGHT : KeyEvent.KEYCODE_DPAD_LEFT;
                        InputConnection ic = getCurrentInputConnection();
                        if (ic != null) {
                            ic.sendKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, keyCode));
                            ic.sendKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, keyCode));
                        }
                        startX[0] = event.getX();
                    }
                    return true;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    v.setPressed(false);
                    animateSpringRelease(v);
                    if (!dragged[0] && event.getAction() == MotionEvent.ACTION_UP) {
                        playFeedback(v, AudioManager.FX_KEYPRESS_SPACEBAR);
                        InputConnection ic = getCurrentInputConnection();
                        if (ic != null) {
                            long now = System.currentTimeMillis();
                            CharSequence cs = ic.getTextBeforeCursor(2, 0);
                            String before = cs != null ? cs.toString() : "";
                            if (now - lastSpaceTime < 300 && before.endsWith(" ") && !before.trim().isEmpty()) {
                                ic.deleteSurroundingText(1, 0);
                                ic.commitText(". ", 1);
                            } else {
                                CharSequence prevChunk = ic.getTextBeforeCursor(64, 0);
                                String pStr = prevChunk != null ? prevChunk.toString() : "";
                                int spIdx = Math.max(pStr.lastIndexOf(' '), pStr.lastIndexOf(10));
                                String lastWord = spIdx >= 0 ? pStr.substring(spIdx + 1) : pStr;
                                String beforeLast = spIdx > 0 ? pStr.substring(0, spIdx).trim() : "";
                                int prevSpIdx = Math.max(beforeLast.lastIndexOf(' '), beforeLast.lastIndexOf(10));
                                String prevWordForLearn = prevSpIdx >= 0 ? beforeLast.substring(prevSpIdx + 1) : beforeLast;
                                boolean fa = prefs.getLanguage().equals("fa");
                                String committedWord = lastWord;
                                if (prefs.isAutocorrectEnabled()) {
                                    String fixed = WordEngine.getAutoCorrection(lastWord, fa);
                                    if (fixed != null && !fixed.equals(lastWord)) {
                                        ic.deleteSurroundingText(lastWord.length(), 0);
                                        ic.commitText(fixed + " ", 1);
                                        committedWord = fixed;
                                    } else {
                                        ic.commitText(" ", 1);
                                    }
                                } else {
                                    ic.commitText(" ", 1);
                                }
                                if (committedWord != null && !committedWord.trim().isEmpty()) {
                                    WordEngine.learnWord(this, prevWordForLearn, committedWord, fa);
                                }
                            }
                            lastSpaceTime = now;
                        }
                        updateSuggestions();
                    }
                    return true;
            }
            return false;
        });

        final boolean[] periodLongPressed = {false};
        final Runnable periodLongPressRun = () -> {
            periodLongPressed[0] = true;
            hideKeyPreview();
            boolean fa = prefs.getLanguage().equals("fa");
            String[] punc = fa
                ? new String[]{"،", "؟", "!", ":", "؛", "@"}
                : new String[]{",", "?", "!", "'", "@", "/"};
            showAlternatePopup(btnPeriod, punc);
        };
        btnPeriod.setOnTouchListener((v, event) -> {
            switch (event.getAction()) {
                case MotionEvent.ACTION_DOWN:
                    periodLongPressed[0] = false;
                    v.setPressed(true);
                    animatePressDown(v, 1.07f);
                    showKeyPreview(v, ".");
                    handler.postDelayed(periodLongPressRun, 380);
                    return true;
                case MotionEvent.ACTION_UP:
                    handler.removeCallbacks(periodLongPressRun);
                    v.setPressed(false);
                    animateSpringRelease(v);
                    hideKeyPreview();
                    if (!periodLongPressed[0]) {
                        playFeedback(v, AudioManager.FX_KEYPRESS_STANDARD);
                        InputConnection ic = getCurrentInputConnection();
                        if (ic != null) ic.commitText(".", 1);
                        updateSuggestions();
                    }
                    return true;
                case MotionEvent.ACTION_CANCEL:
                    handler.removeCallbacks(periodLongPressRun);
                    v.setPressed(false);
                    animateSpringRelease(v);
                    hideKeyPreview();
                    return true;
            }
            return false;
        });

        attachSpringTap(btnZwnj, () -> {
            playFeedback(btnZwnj, AudioManager.FX_KEYPRESS_STANDARD);
            InputConnection ic = getCurrentInputConnection();
            if (ic != null) ic.commitText("\u200C", 1);
            updateSuggestions();
        });

        attachSpringTap(btnVoice, () -> {
            playFeedback(btnVoice, AudioManager.FX_KEYPRESS_STANDARD);
            toggleVoiceTyping();
        });

        attachSpringTap(btnReturn, () -> performReturnAction(btnReturn));

        attachSpringTap(btnClipboardPaste, () -> {
            playFeedback(btnClipboardPaste, AudioManager.FX_KEYPRESS_STANDARD);
            if (clipboardManager != null && clipboardManager.hasPrimaryClip()) {
                ClipData clip = clipboardManager.getPrimaryClip();
                if (clip != null && clip.getItemCount() > 0) {
                    CharSequence text = clip.getItemAt(0).coerceToText(this);
                    if (text != null && text.length() > 0) {
                        InputConnection ic = getCurrentInputConnection();
                        if (ic != null) ic.commitText(text, 1);
                        updateSuggestions();
                    }
                }
            }
        });
    }

    private void handleSwipeWord(String rawPath) {
        if (!prefs.isSwipeEnabled() || !currentMode.equals("alpha")) return;
        boolean isFa = prefs.getLanguage().equals("fa");
        List<String> matches = WordEngine.matchSwipe(rawPath, isFa);
        if (matches.isEmpty()) return;

        String best = matches.get(0);
        if (!isFa && (isShift || isCaps) && best.length() > 0) {
            best = isCaps ? best.toUpperCase(Locale.US) : (Character.toUpperCase(best.charAt(0)) + best.substring(1));
        }

        InputConnection ic = getCurrentInputConnection();
        if (ic != null) {
            CharSequence before = ic.getTextBeforeCursor(64, 0);
            String bStr = before != null ? before.toString() : "";
            String prevWord = "";
            String trimmed = bStr.trim();
            if (!trimmed.isEmpty()) {
                int sp = Math.max(trimmed.lastIndexOf(' '), trimmed.lastIndexOf(10));
                prevWord = sp >= 0 ? trimmed.substring(sp + 1) : trimmed;
            }
            boolean needLeadSpace = !bStr.isEmpty() && !Character.isWhitespace(bStr.charAt(bStr.length() - 1));
            ic.commitText((needLeadSpace ? " " : "") + best + " ", 1);
            WordEngine.learnWord(this, prevWord, best, isFa);
            playFeedback(swipeOverlay, AudioManager.FX_KEYPRESS_STANDARD);
            if (!isFa && isShift && !isCaps) {
                isShift = false;
                renderAll(false);
            }
        }

        lastSwipeCommitted = best;
        lastSwipeAlts = matches.size() > 1 ? new ArrayList<>(matches.subList(1, matches.size())) : null;
        updateSuggestions();
    }

    private void flushPendingVoiceText() {
        String text = pendingVoiceText;
        if (text == null || text.isEmpty()) return;
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return;
        pendingVoiceText = null;
        CharSequence before = ic.getTextBeforeCursor(2, 0);
        String b = before != null ? before.toString() : "";
        boolean needSpace = !b.isEmpty() && !Character.isWhitespace(b.charAt(b.length() - 1));
        ic.commitText((needSpace ? " " : "") + text + " ", 1);
        updateSuggestions();
    }

    private void checkAutoStartVoice() {
        if (!pendingAutoStartVoice) return;
        pendingAutoStartVoice = false;
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
            startInlineVoiceListening();
        }
    }

    private void launchVoiceActivity(String mode) {
        try {
            boolean isFa = prefs.getLanguage().equals("fa");
            Intent vi = new Intent(this, VoiceInputActivity.class);
            vi.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_NO_ANIMATION);
            vi.putExtra("lang", isFa ? "fa-IR" : "en-US");
            vi.putExtra("mode", mode);
            startActivity(vi);
        } catch (Throwable t) {
            Toast.makeText(this, "سرویس تایپ صوتی در دسترس نیست", Toast.LENGTH_SHORT).show();
        }
    }

    private boolean triedExplicitVoiceService = false;

    private void toggleVoiceTyping() {
        if (isVoiceListening || (voiceGlowBar != null && voiceGlowBar.getVisibility() == View.VISIBLE)) {
            stopVoiceTyping();
            return;
        }
        boolean isFa = prefs.getLanguage().equals("fa");
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            showVoiceGlowBarUI(isFa ? "مجوز میکروفون لازم است • برنامه i keyboard را باز کنید" : "Mic permission needed • Open i keyboard");
            updateVoiceButtonUI();
            launchVoiceActivity("request_permission");
            return;
        }
        triedExplicitVoiceService = false;
        startInlineVoiceListening(false);
    }

    private void restartInlineVoiceListening() {
        if (speechRecognizer != null) {
            try { speechRecognizer.cancel(); } catch (Throwable ignored) {}
            try { speechRecognizer.destroy(); } catch (Throwable ignored) {}
            speechRecognizer = null;
        }
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            boolean isFa = prefs.getLanguage().equals("fa");
            showVoiceGlowBarUI(isFa ? "مجوز میکروفون لازم است • برنامه i keyboard را باز کنید" : "Mic permission needed • Open i keyboard");
            launchVoiceActivity("request_permission");
            return;
        }
        triedExplicitVoiceService = false;
        startInlineVoiceListening(false);
    }

    private android.content.ComponentName findBestRecognitionService() {
        try {
            java.util.List<android.content.pm.ResolveInfo> services = getPackageManager().queryIntentServices(
                    new Intent(android.speech.RecognitionService.SERVICE_INTERFACE), 0);
            if (services == null || services.isEmpty()) return null;
            android.content.pm.ResolveInfo fallback = services.get(0);
            for (android.content.pm.ResolveInfo ri : services) {
                if (ri.serviceInfo == null) continue;
                String pkg = ri.serviceInfo.packageName;
                if ("com.google.android.as".equals(pkg)
                        || "com.google.android.tts".equals(pkg)
                        || "com.google.android.googlequicksearchbox".equals(pkg)) {
                    return new android.content.ComponentName(pkg, ri.serviceInfo.name);
                }
            }
            if (fallback.serviceInfo != null) {
                return new android.content.ComponentName(fallback.serviceInfo.packageName, fallback.serviceInfo.name);
            }
        } catch (Throwable ignored) {}
        return null;
    }

    private void showVoiceGlowBarUI(String statusText) {
        if (voiceGlowBar == null) return;
        boolean dark = prefs.isEffectiveDark(this);
        boolean isFa = prefs.getLanguage().equals("fa");
        voiceGlowBar.applyStyle(dark, getActiveTypeface(isFa));
        voiceGlowBar.setStatusText(statusText);
        if (suggestionStrip != null) {
            suggestionStrip.setVisibility(View.GONE);
        }
        if (voiceGlowBar.getVisibility() != View.VISIBLE) {
            voiceGlowBar.setVisibility(View.VISIBLE);
            voiceGlowBar.setAlpha(0f);
            voiceGlowBar.setScaleX(0.95f);
            voiceGlowBar.setScaleY(0.88f);
            voiceGlowBar.setTranslationY(dp(6));
            voiceGlowBar.animate()
                    .alpha(1f)
                    .scaleX(1f)
                    .scaleY(1f)
                    .translationY(0f)
                    .setDuration(240)
                    .setInterpolator(smoothInterpolator)
                    .withLayer()
                    .start();
            voiceGlowBar.startGlowAnimation();
        }
    }

    private void hideVoiceGlowBarUI() {
        if (voiceGlowBar != null && voiceGlowBar.getVisibility() == View.VISIBLE) {
            voiceGlowBar.stopGlowAnimation();
            voiceGlowBar.animate().cancel();
            voiceGlowBar.animate()
                    .alpha(0f)
                    .scaleY(0.88f)
                    .setDuration(150)
                    .setInterpolator(iosPressInterpolator)
                    .withEndAction(() -> {
                        if (!isVoiceListening && voiceGlowBar != null) {
                            voiceGlowBar.setVisibility(View.GONE);
                            voiceGlowBar.setAlpha(1f);
                            voiceGlowBar.setScaleY(1f);
                            if (rootView != null && !isEmojiOpen && !isNumpadMode && !isSettingsOpen) {
                                boolean showSugg = prefs.isSuggestionsEnabled();
                                boolean showTop = prefs.isTopBarEnabled();
                                suggestionStrip.setVisibility((showTop || (showSugg && suggestionsContainer.getChildCount() > 0)) ? View.VISIBLE : View.GONE);
                                suggestionsContainer.setVisibility(showSugg ? View.VISIBLE : View.GONE);
                                updateSuggestions();
                            }
                        }
                    })
                    .start();
        } else if (rootView != null && !isEmojiOpen && !isNumpadMode && !isSettingsOpen) {
            boolean showSugg = prefs.isSuggestionsEnabled();
            boolean showTop = prefs.isTopBarEnabled();
            suggestionStrip.setVisibility((showTop || (showSugg && suggestionsContainer.getChildCount() > 0)) ? View.VISIBLE : View.GONE);
            suggestionsContainer.setVisibility(showSugg ? View.VISIBLE : View.GONE);
            updateSuggestions();
        }
    }

    private void startInlineVoiceListening() {
        startInlineVoiceListening(false);
    }

    private void startInlineVoiceListening(boolean useExplicitService) {
        boolean isFa = prefs.getLanguage().equals("fa");
        isVoiceListening = true;
        updateVoiceButtonUI();
        showVoiceGlowBarUI(isFa ? "حالا صحبت کنید" : "Speak Now");

        try {
            if (speechRecognizer != null) {
                try { speechRecognizer.destroy(); } catch (Throwable ignored) {}
                speechRecognizer = null;
            }
            if (useExplicitService || !SpeechRecognizer.isRecognitionAvailable(this)) {
                android.content.ComponentName cn = findBestRecognitionService();
                if (cn != null) {
                    speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this, cn);
                } else {
                    speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this);
                }
            } else {
                speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this);
            }

            speechRecognizer.setRecognitionListener(new RecognitionListener() {
                @Override public void onReadyForSpeech(Bundle params) {
                    if (voiceGlowBar != null) {
                        voiceGlowBar.setStatusText(isFa ? "حالا صحبت کنید" : "Speak Now");
                    }
                }
                @Override public void onBeginningOfSpeech() {}
                @Override public void onRmsChanged(float rmsdB) {
                    if (voiceGlowBar != null) {
                        voiceGlowBar.setVoiceLevel(rmsdB);
                    }
                }
                @Override public void onBufferReceived(byte[] buffer) {}
                @Override public void onEndOfSpeech() {
                    if (voiceGlowBar != null) {
                        voiceGlowBar.setStatusText(isFa ? "در حال پردازش..." : "Processing...");
                    }
                }
                @Override public void onError(int error) {
                    isVoiceListening = false;
                    if (speechRecognizer != null) {
                        try { speechRecognizer.destroy(); } catch (Throwable ignored) {}
                        speechRecognizer = null;
                    }
                    updateVoiceButtonUI();
                    if (error == SpeechRecognizer.ERROR_NO_MATCH || error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT) {
                        if (voiceGlowBar != null && voiceGlowBar.getVisibility() == View.VISIBLE) {
                            voiceGlowBar.setStatusText(isFa ? "صدایی شنیده نشد • لمس برای تکرار" : "Didn't hear that • Tap to retry");
                            voiceGlowBar.setVoiceLevel(-2f);
                        }
                    } else if (error == SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS) {
                        if (voiceGlowBar != null) {
                            voiceGlowBar.setStatusText(isFa ? "مجوز میکروفون در برنامه i keyboard فعال شود" : "Enable mic permission in i keyboard");
                        }
                    } else if (error == SpeechRecognizer.ERROR_NETWORK || error == SpeechRecognizer.ERROR_NETWORK_TIMEOUT) {
                        if (voiceGlowBar != null) {
                            voiceGlowBar.setStatusText(isFa ? "خطای اینترنت • لمس برای تکرار" : "Network error • Tap to retry");
                        }
                    } else if (!triedExplicitVoiceService) {
                        triedExplicitVoiceService = true;
                        startInlineVoiceListening(true);
                    } else if (voiceGlowBar != null) {
                        voiceGlowBar.setStatusText(isFa ? "سرویس گفتار گوگل فعال نیست • لمس برای تکرار" : "Speech service unavailable • Tap to retry");
                    }
                }
                @Override public void onResults(Bundle results) {
                    ArrayList<String> list = results != null ? results.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION) : null;
                    if (list != null && !list.isEmpty()) {
                        String spoken = list.get(0).trim();
                        if (!spoken.isEmpty()) {
                            InputConnection ic = getCurrentInputConnection();
                            if (ic != null) {
                                CharSequence before = ic.getTextBeforeCursor(2, 0);
                                String b = before != null ? before.toString() : "";
                                boolean needSpace = !b.isEmpty() && !Character.isWhitespace(b.charAt(b.length() - 1));
                                ic.commitText((needSpace ? " " : "") + spoken + " ", 1);
                            }
                        }
                    }
                    stopVoiceTyping();
                }
                @Override public void onPartialResults(Bundle partialResults) {
                    ArrayList<String> list = partialResults != null ? partialResults.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION) : null;
                    if (list != null && !list.isEmpty() && !list.get(0).trim().isEmpty()) {
                        if (voiceGlowBar != null) {
                            voiceGlowBar.setStatusText(list.get(0).trim());
                        }
                    }
                }
                @Override public void onEvent(int eventType, Bundle params) {}
            });

            Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
            intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
            String langTag = isFa ? "fa-IR" : "en-US";
            intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, langTag);
            intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, langTag);
            intent.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true);
            intent.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3);
            speechRecognizer.startListening(intent);
        } catch (Throwable t) {
            isVoiceListening = false;
            updateVoiceButtonUI();
            if (voiceGlowBar != null) {
                voiceGlowBar.setStatusText(isFa ? "خطا در شروع میکروفون • لمس برای تکرار" : "Mic error • Tap to retry");
            }
        }
    }

    private void stopVoiceTyping() {
        isVoiceListening = false;
        if (speechRecognizer != null) {
            try { speechRecognizer.stopListening(); } catch (Throwable ignored) {}
            try { speechRecognizer.destroy(); } catch (Throwable ignored) {}
            speechRecognizer = null;
        }
        updateVoiceButtonUI();
        hideVoiceGlowBarUI();
    }

    private void updateVoiceButtonUI() {
        if (btnVoice == null) return;
        boolean dark = prefs.isEffectiveDark(this);
        int iconTint = dark ? Color.WHITE : Color.parseColor("#1C1C1E");
        int floatBg = dark ? R.drawable.bg_floating_key_dark : R.drawable.bg_floating_key_light;
        if (isVoiceListening) {
            GradientDrawable glowBg = new GradientDrawable();
            glowBg.setShape(GradientDrawable.RECTANGLE);
            glowBg.setCornerRadius(dp(14));
            glowBg.setColor(Color.parseColor("#3800D4FF"));
            glowBg.setStroke(Math.round(dp(1.2f)), Color.parseColor("#AA38E8FF"));
            btnVoice.setBackground(glowBg);
            btnVoice.setColorFilter(Color.parseColor("#6CF2FF"));
        } else {
            btnVoice.setBackgroundResource(floatBg);
            btnVoice.setColorFilter(iconTint);
        }
    }

    private void performReturnAction(View v) {
        playFeedback(v, AudioManager.FX_KEYPRESS_RETURN);
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return;
        EditorInfo info = getCurrentInputEditorInfo();
        if (info == null) {
            ic.commitText(String.valueOf((char) 10), 1);
            return;
        }
        int action = info.imeOptions & EditorInfo.IME_MASK_ACTION;
        boolean noEnterAction = (info.imeOptions & EditorInfo.IME_FLAG_NO_ENTER_ACTION) != 0;
        boolean isMultiLine = (info.inputType & InputType.TYPE_TEXT_FLAG_MULTI_LINE) != 0;

        if (isMultiLine || noEnterAction || action == EditorInfo.IME_ACTION_NONE || action == EditorInfo.IME_ACTION_UNSPECIFIED) {
            ic.commitText(String.valueOf((char) 10), 1);
        } else {
            boolean handled = ic.performEditorAction(action);
            if (!handled) {
                ic.commitText(String.valueOf((char) 10), 1);
            }
        }
        updateSuggestions();
    }

    private void renderQuickSettingsPanel() {
        if (settingsPanel == null) return;
        settingsPanel.removeAllViews();

        boolean dark = prefs.isEffectiveDark(this);
        boolean isFa = prefs.getLanguage().equals("fa");
        int textColor = dark ? Color.WHITE : Color.parseColor("#1C1C1E");
        int subColor = dark ? Color.parseColor("#AEAEB2") : Color.parseColor("#636366");
        int iconTint = dark ? Color.WHITE : Color.parseColor("#1C1C1E");
        Typeface activeTf = getActiveTypeface(isFa);

        // Header: Title + Full Settings Pill + Close (<) button
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setLayoutDirection(isFa ? View.LAYOUT_DIRECTION_RTL : View.LAYOUT_DIRECTION_LTR);
        LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(34));
        hlp.bottomMargin = dp(6);
        header.setLayoutParams(hlp);

        TextView title = new TextView(this);
        title.setText(isFa ? "تنظیمات سریع کیبورد" : "Quick Settings");
        title.setTextColor(textColor);
        title.setTypeface(activeTf, Typeface.BOLD);
        title.setTextSize(14.5f);
        title.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        header.addView(title);

        TextView btnFull = new TextView(this);
        btnFull.setText(isFa ? "تنظیمات کامل" : "All Settings");
        btnFull.setTextColor(Color.WHITE);
        btnFull.setTypeface(activeTf);
        btnFull.setTextSize(12f);
        btnFull.setPadding(dp(11), dp(5), dp(11), dp(5));
        btnFull.setBackground(makeAccentDrawable(14f));
        LinearLayout.LayoutParams flp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        flp.setMargins(dp(6), 0, dp(6), 0);
        btnFull.setLayoutParams(flp);
        attachSpringTap(btnFull, () -> {
            playFeedback(btnFull, AudioManager.FX_KEYPRESS_STANDARD);
            try {
                Intent i = new Intent(this, MainActivity.class);
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(i);
            } catch (Throwable ignored) {}
        });
        header.addView(btnFull);

        TextView btnClose = new TextView(this);
        btnClose.setText("✕");
        btnClose.setTextColor(textColor);
        btnClose.setTextSize(15f);
        btnClose.setGravity(Gravity.CENTER);
        btnClose.setBackground(makeKeyGlassDrawable(dark, false, true));
        btnClose.setLayoutParams(new LinearLayout.LayoutParams(dp(30), dp(30)));
        attachSpringTap(btnClose, () -> {
            playFeedback(btnClose, AudioManager.FX_KEYPRESS_STANDARD);
            isSettingsOpen = false;
            renderAll(true);
        });
        header.addView(btnClose);
        settingsPanel.addView(header);

        // 12 Quick Settings Icon Tiles in a sleek 4x3 grid
        String themeMode = prefs.getThemeMode();
        String themeLabel = "auto".equals(themeMode) ? "تم: خودکار" : ("dark".equals(themeMode) ? "تم: تاریک" : "تم: روشن");
        String gs = prefs.getGlassStyle();
        String gsLabel = "crystal".equals(gs) ? "کریستالی" : ("neon".equals(gs) ? "نئون شیشه" : ("smoked".equals(gs) ? "دودی" : "مات کلاسیک"));
        String ls = prefs.getLayoutStyle();
        String lsLabel = "gboard".equals(ls) ? "Gboard" : ("samsung".equals(ls) ? "Samsung" : ("sony".equals(ls) ? "Sony" : "iOS 27"));
        boolean isIosFont = "ios".equals(prefs.getFontMode());

        int[] icons = {
            R.drawable.ic_qs_theme, R.drawable.ic_qs_palette, R.drawable.ic_qs_glass, R.drawable.ic_qs_layout,
            R.drawable.ic_qs_font, R.drawable.ic_qs_numbers, R.drawable.ic_qs_spell, R.drawable.ic_qs_suggest,
            R.drawable.ic_qs_swipe, R.drawable.ic_qs_sound, R.drawable.ic_qs_haptic, R.drawable.ic_numpad
        };
        String[] labels = {
            themeLabel, "رنگ شیشه", gsLabel, lsLabel,
            isIosFont ? "فونت iOS" : "فونت گوشی", "ردیف عددی", "تصحیح املا", "پیشنهاد کلمه",
            "تایپ کشیدنی", "صدای کلید", "لرزش لمسی", "شماره‌گیر"
        };
        boolean[] activeFlags = {
            true, true, !"frosted".equals(gs), !"ios".equals(ls),
            isIosFont, prefs.isNumberRowEnabled(), prefs.isAutocorrectEnabled(), prefs.isSuggestionsEnabled(),
            prefs.isSwipeEnabled(), prefs.isSoundEnabled(), prefs.isHapticEnabled(), isNumpadMode
        };
        Runnable[] actions = {
            () -> {
                String next = "auto".equals(themeMode) ? "dark" : ("dark".equals(themeMode) ? "light" : "auto");
                prefs.setThemeMode(next);
            },
            () -> {
                String[] cols = {"default", "ocean", "purple", "rose", "emerald", "amber", "aurora", "sunset", "mint", "obsidian"};
                String cur = prefs.getColorTheme();
                int idx = 0;
                for (int k = 0; k < cols.length; k++) if (cols[k].equals(cur)) idx = k;
                prefs.setColorTheme(cols[(idx + 1) % cols.length]);
            },
            () -> {
                String[] styles = {"frosted", "crystal", "neon", "smoked"};
                int idx = 0;
                for (int k = 0; k < styles.length; k++) if (styles[k].equals(gs)) idx = k;
                prefs.setGlassStyle(styles[(idx + 1) % styles.length]);
            },
            () -> {
                String[] layouts = {"ios", "gboard", "samsung", "sony"};
                int idx = 0;
                for (int k = 0; k < layouts.length; k++) if (layouts[k].equals(ls)) idx = k;
                prefs.setLayoutStyle(layouts[(idx + 1) % layouts.length]);
            },
            () -> prefs.setFontMode(isIosFont ? "system" : "ios"),
            () -> prefs.setNumberRowEnabled(!prefs.isNumberRowEnabled()),
            () -> prefs.setAutocorrectEnabled(!prefs.isAutocorrectEnabled()),
            () -> prefs.setSuggestionsEnabled(!prefs.isSuggestionsEnabled()),
            () -> prefs.setSwipeEnabled(!prefs.isSwipeEnabled()),
            () -> prefs.setSoundEnabled(!prefs.isSoundEnabled()),
            () -> prefs.setHapticEnabled(!prefs.isHapticEnabled()),
            () -> {
                isSettingsOpen = false;
                isNumpadMode = true;
                renderAll(true);
            }
        };

        for (int r = 0; r < 3; r++) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setLayoutDirection(isFa ? View.LAYOUT_DIRECTION_RTL : View.LAYOUT_DIRECTION_LTR);
            LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f);
            rlp.topMargin = dp(3);
            rlp.bottomMargin = dp(3);
            row.setLayoutParams(rlp);

            for (int c = 0; c < 4; c++) {
                final int idx = r * 4 + c;
                boolean on = activeFlags[idx];
                LinearLayout tile = new LinearLayout(this);
                tile.setOrientation(LinearLayout.VERTICAL);
                tile.setGravity(Gravity.CENTER);
                tile.setClickable(true);
                tile.setFocusable(true);
                tile.setPadding(dp(4), dp(5), dp(4), dp(5));
                tile.setBackground(on ? makeSuggestionPillDrawable(dark, true) : makeKeyGlassDrawable(dark, false, true));

                LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f);
                tlp.leftMargin = dp(3);
                tlp.rightMargin = dp(3);
                tile.setLayoutParams(tlp);

                ImageView iv = new ImageView(this);
                iv.setImageResource(icons[idx]);
                iv.setColorFilter(on ? getAccentColor() : iconTint);
                iv.setLayoutParams(new LinearLayout.LayoutParams(dp(21), dp(21)));
                tile.addView(iv);

                TextView tv = new TextView(this);
                tv.setText(labels[idx]);
                tv.setTextColor(on ? textColor : subColor);
                tv.setTypeface(activeTf, on ? Typeface.BOLD : Typeface.NORMAL);
                tv.setTextSize(10.5f);
                tv.setSingleLine(true);
                tv.setEllipsize(android.text.TextUtils.TruncateAt.END);
                tv.setGravity(Gravity.CENTER);
                LinearLayout.LayoutParams lbp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                lbp.topMargin = dp(4);
                tv.setLayoutParams(lbp);
                tile.addView(tv);

                attachSpringTap(tile, () -> {
                    playFeedback(tile, AudioManager.FX_KEYPRESS_STANDARD);
                    actions[idx].run();
                    if (isSettingsOpen) renderQuickSettingsPanel();
                });

                row.addView(tile);
            }
            settingsPanel.addView(row);
        }
    }

    private void renderEmojiPanel() {
        boolean dark = prefs.isEffectiveDark(this);
        boolean isFa = prefs.getLanguage().equals("fa");
        int textColor = dark ? Color.WHITE : Color.parseColor("#1C1C1E");
        int subTextColor = dark ? Color.parseColor("#B8FFFFFF") : Color.parseColor("#6A6F7D");
        Typeface activeTf = getActiveTypeface(isFa);

        ViewGroup.LayoutParams epLp = emojiPanel.getLayoutParams();
        epLp.height = dp(Math.round(296 * sizeScale()));
        emojiPanel.setLayoutParams(epLp);

        // Sleek full-width frosted search pill matching 2354.jpg
        GradientDrawable searchBg = new GradientDrawable();
        searchBg.setColor(dark ? Color.parseColor("#24FFFFFF") : Color.parseColor("#B8FFFFFF"));
        searchBg.setStroke(Math.max(1, dp(0.75f)), dark ? Color.parseColor("#26FFFFFF") : Color.parseColor("#DDFFFFFF"));
        searchBg.setCornerRadius(dp(19));
        btnEmojiSearch.setBackground(searchBg);
        ivEmojiSearchIcon.setColorFilter(subTextColor);
        tvEmojiSearchLabel.setText(isFa ? "جستجوی ایموجی..." : "Describe an Emoji");
        tvEmojiSearchLabel.setTextColor(subTextColor);
        tvEmojiSearchLabel.setTypeface(activeTf);

        // Optional quick filter chips when Search is active
        emojiFilterScroll.setVisibility(isEmojiSearchOpen ? View.VISIBLE : View.GONE);
        if (isEmojiSearchOpen) {
            emojiFilterRow.removeAllViews();
            String[] labels = isFa ? KeyboardLayouts.EMOJI_FILTER_FA : KeyboardLayouts.EMOJI_FILTER_EN;
            for (int i = 0; i < labels.length; i++) {
                final int fIdx = i;
                TextView chip = new TextView(this);
                chip.setText(labels[i]);
                chip.setTextSize(12.5f);
                chip.setTypeface(activeTf);
                chip.setGravity(Gravity.CENTER);
                chip.setPadding(dp(12), 0, dp(12), 0);
                boolean active = (fIdx == emojiFilterIndex);
                chip.setTextColor(active ? Color.WHITE : textColor);
                chip.setBackgroundResource(active
                    ? R.drawable.bg_pill_chip
                    : (dark ? R.drawable.bg_suggestion_pill_dark : R.drawable.bg_suggestion_pill_light));
                LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(26));
                clp.rightMargin = dp(6);
                chip.setLayoutParams(clp);
                chip.setClickable(true);
                chip.setOnClickListener(v -> {
                    playFeedback(v, AudioManager.FX_KEYPRESS_STANDARD);
                    emojiFilterIndex = fIdx;
                    renderEmojiPanel();
                    if (emojiScrollView != null) emojiScrollView.scrollTo(0, 0);
                });
                emojiFilterRow.addView(chip);
            }
        }

        // Seamless frosted surface (no heavy card border) + clean bottom strip (ABC | Categories | Backspace)
        emojiCardFrame.setBackground(null);
        emojiTabsDock.setBackground(null);
        btnEmojiBack.setText(isFa ? "ابج" : "ABC");
        btnEmojiBack.setTextColor(subTextColor);
        btnEmojiBack.setTypeface(activeTf);
        btnEmojiBack.setBackground(null);
        btnEmojiBackspace.setBackground(null);
        btnEmojiBackspace.setColorFilter(subTextColor);

        // Single-row category icons directly below the 8-col grid (matching 2354.jpg)
        emojiTabs.removeAllViews();
        int tabSize = dp(32);
        int tabMargin = dp(2);
        for (int i = 0; i < KeyboardLayouts.EMOJI_TAB_ICONS.length; i++) {
            final int idx = i;
            TextView tab = new TextView(this);
            tab.setText(KeyboardLayouts.EMOJI_TAB_ICONS[i]);
            tab.setTextSize(16.5f);
            tab.setGravity(Gravity.CENTER);
            boolean selected = (idx == emojiTabIndex && emojiFilterIndex == 0);
            tab.setAlpha(selected ? 1f : 0.62f);
            if (selected) {
                GradientDrawable activePill = new GradientDrawable();
                activePill.setShape(GradientDrawable.OVAL);
                activePill.setColor(dark ? Color.parseColor("#36FFFFFF") : Color.parseColor("#CCFFFFFF"));
                activePill.setStroke(Math.max(1, dp(0.6f)), dark ? Color.parseColor("#32FFFFFF") : Color.parseColor("#22000000"));
                tab.setBackground(activePill);
            } else {
                tab.setBackground(null);
            }
            LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(tabSize, tabSize);
            tlp.leftMargin = tabMargin;
            tlp.rightMargin = tabMargin;
            tab.setLayoutParams(tlp);
            tab.setClickable(true);
            tab.setOnClickListener(v -> {
                playFeedback(v, AudioManager.FX_KEYPRESS_STANDARD);
                emojiTabIndex = idx;
                emojiFilterIndex = 0;
                renderEmojiPanel();
                if (emojiScrollView != null) emojiScrollView.scrollTo(0, 0);
            });
            emojiTabs.addView(tab);
        }
        final int activeTabIdx = emojiTabIndex;
        emojiTabsDock.post(() -> {
            if (activeTabIdx < emojiTabs.getChildCount()) {
                View activeView = emojiTabs.getChildAt(activeTabIdx);
                int scrollX = activeView.getLeft() - (emojiTabsDock.getWidth() - activeView.getWidth()) / 2;
                emojiTabsDock.smoothScrollTo(Math.max(0, scrollX), 0);
            }
        });

        // 4-row horizontal scrolling emoji grid matching 2354.jpg (smooth left & right scroll!)
        emojiGrid.removeAllViews();
        emojiGrid.setOrientation(GridLayout.VERTICAL);
        emojiGrid.setRowCount(4);
        List<String> list = new ArrayList<>();
        if (isEmojiSearchOpen && emojiFilterIndex > 0 && KeyboardLayouts.EMOJI_FILTER_SETS[emojiFilterIndex] != null) {
            for (String e : KeyboardLayouts.EMOJI_FILTER_SETS[emojiFilterIndex]) list.add(e);
        } else if (emojiTabIndex == 0) {
            list.addAll(recentEmojis);
        } else {
            for (String e : KeyboardLayouts.EMOJI_CATS[emojiTabIndex]) list.add(e);
        }

        int screenW = getResources().getDisplayMetrics().widthPixels;
        int cellW = Math.max(dp(40), (screenW - dp(16)) / 8);
        int cellH = dp(Math.round(47 * Math.max(0.88f, Math.min(1.12f, sizeScale()))));
        float emojiSizeSp = 25.5f * Math.max(0.88f, Math.min(1.14f, sizeScale()));
        for (final String emoji : list) {
            TextView tv = new TextView(this);
            tv.setText(emoji);
            tv.setTextSize(emojiSizeSp);
            tv.setTextColor(textColor);
            tv.setGravity(Gravity.CENTER);
            tv.setPadding(0, 0, 0, 0);
            GridLayout.LayoutParams lp = new GridLayout.LayoutParams();
            lp.width = cellW;
            lp.height = cellH;
            tv.setLayoutParams(lp);
            tv.setClickable(true);
            tv.setFocusable(false);
            tv.setOnClickListener(v -> {
                v.animate().cancel();
                v.setScaleX(0.84f);
                v.setScaleY(0.84f);
                v.animate().scaleX(1f).scaleY(1f).setDuration(150).setInterpolator(springInterpolator).start();
                playFeedback(v, AudioManager.FX_KEYPRESS_STANDARD);
                InputConnection ic = getCurrentInputConnection();
                if (ic != null) ic.commitText(emoji, 1);
                recentEmojis.remove(emoji);
                recentEmojis.add(0, emoji);
                if (recentEmojis.size() > 36) recentEmojis.remove(recentEmojis.size() - 1);
            });
            emojiGrid.addView(tv);
        }
    }

    private void renderNumpad(boolean animateTransition) {
        boolean dark = prefs.isEffectiveDark(this);
        int textColor = dark ? Color.WHITE : Color.parseColor("#1C1C1E");
        int iconTint = dark ? Color.WHITE : Color.parseColor("#1C1C1E");
        int pillBg = dark ? R.drawable.bg_pill_key_dark : R.drawable.bg_pill_key_light;
        int floatBg = dark ? R.drawable.bg_floating_key_dark : R.drawable.bg_floating_key_light;

        float sc = sizeScale();
        float ks = keyHeightScale();
        float fs = fontScalePref();
        int keyHeight = dp(Math.round(52 * sc * Math.max(0.82f, Math.min(1.22f, ks))));
        int marginH = dp(Math.max(1.5f, 4.5f - (ks - 0.75f) * 5.0f));
        int marginV = dp(Math.max(1.5f, 4.5f - (ks - 0.75f) * 4.5f));

        String[][] rows = numpadPersianDigits ? KeyboardLayouts.NUMPAD_PERSIAN : KeyboardLayouts.NUMPAD_LATIN;
        numpadContainer.removeAllViews();

        for (String[] row : rows) {
            LinearLayout rowLayout = new LinearLayout(this);
            rowLayout.setOrientation(LinearLayout.HORIZONTAL);
            rowLayout.setMotionEventSplittingEnabled(true);
            rowLayout.setGravity(Gravity.CENTER);
            rowLayout.setClipChildren(false);
            rowLayout.setClipToPadding(false);
            LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            );
            rlp.topMargin = marginV;
            rlp.bottomMargin = marginV;
            rowLayout.setLayoutParams(rlp);

            for (final String key : row) {
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, keyHeight, 1f);
                lp.leftMargin = marginH;
                lp.rightMargin = marginH;

                if (key.equals("BACKSPACE")) {
                    ImageButton btn = createIconKey(lp, floatBg);
                    if (!"ios".equals(prefs.getLayoutStyle())) btn.setBackground(makeKeyGlassDrawable(dark, false, true));
                    btn.setImageResource(R.drawable.ic_backspace);
                    btn.setColorFilter(iconTint);
                    attachBackspaceTouch(btn);
                    rowLayout.addView(btn);
                } else if (key.equals("RETURN")) {
                    ImageButton btn = createIconKey(lp, R.drawable.bg_key_accent);
                    btn.setImageResource(R.drawable.ic_return);
                    btn.setColorFilter(Color.WHITE);
                    attachSpringTap(btn, () -> performReturnAction(btn));
                    rowLayout.addView(btn);
                } else {
                    Button btn = new Button(this);
                    btn.setAllCaps(false);
                    btn.setStateListAnimator(null);
                    btn.setPadding(0, 0, 0, 0);
                    btn.setTypeface(getActiveTypeface(numpadPersianDigits));
                    btn.setTextColor(textColor);
                    btn.setLayoutParams(lp);

                    if (key.equals("DIGIT_LANG")) {
                        btn.setBackgroundResource(floatBg);
                        btn.setTextSize(15f * fs);
                        btn.setText(numpadPersianDigits ? "123" : "۱۲۳");
                        attachSpringTap(btn, () -> {
                            playFeedback(btn, AudioManager.FX_KEYPRESS_STANDARD);
                            numpadPersianDigits = !numpadPersianDigits;
                            renderNumpad(false);
                        });
                    } else {
                        boolean isSymbol = key.equals("-") || key.equals("+") || key.equals(".");
                        btn.setBackgroundResource(isSymbol ? floatBg : pillBg);
                        btn.setTextSize((isSymbol ? 21f : 23f) * fs);
                        btn.setText(key);
                        btn.setOnTouchListener((v, event) -> {
                            switch (event.getAction()) {
                                case MotionEvent.ACTION_DOWN:
                                    v.setPressed(true);
                                    animatePressDown(v, 1.05f);
                                    triggerLightEffectForView(v);
                                    return true;
                                case MotionEvent.ACTION_UP:
                                    v.setPressed(false);
                                    animateSpringRelease(v);
                                    playFeedback(v, AudioManager.FX_KEYPRESS_STANDARD);
                                    InputConnection ic = getCurrentInputConnection();
                                    if (ic != null) ic.commitText(key, 1);
                                    return true;
                                case MotionEvent.ACTION_CANCEL:
                                    v.setPressed(false);
                                    animateSpringRelease(v);
                                    return true;
                            }
                            return false;
                        });
                    }
                    rowLayout.addView(btn);
                }
            }
            numpadContainer.addView(rowLayout);
        }

        if (animateTransition) {
            numpadContainer.setAlpha(0f);
            numpadContainer.setTranslationY(dp(8));
            numpadContainer.setScaleY(0.97f);
            numpadContainer.animate()
                .alpha(1f)
                .translationY(0f)
                .scaleY(1f)
                .setDuration(220)
                .setInterpolator(smoothInterpolator)
                .withLayer()
                .start();
        }
    }

    private void renderAll(boolean animateTransition) {
        boolean dark = prefs.isEffectiveDark(this);
        int textColor = dark ? Color.WHITE : Color.parseColor("#1C1C1E");
        int iconTint = dark ? Color.WHITE : Color.parseColor("#1C1C1E");
        int pillBg = dark ? R.drawable.bg_pill_key_dark : R.drawable.bg_pill_key_light;
        int spaceBg = dark ? R.drawable.bg_space_pill_dark : R.drawable.bg_space_pill_light;
        int floatBg = dark ? R.drawable.bg_floating_key_dark : R.drawable.bg_floating_key_light;

        float sc = sizeScale();
        float kh = keyHeightScale();
        float kw = keyWidthScale();
        float fs = fontScalePref();
        float combinedKeyH = sc * kh;
        int scaledKeyHeight = dp(Math.round(44 * combinedKeyH));
        int numRowHeight = dp(Math.round(35 * combinedKeyH));

        rootView.setBackground(makeTrayDrawable(dark));
        int glass = prefs.getGlassIntensity();
        int bgAlpha = Math.round(255 * (0.96f - (glass / 100f) * 0.44f));
        if (rootView.getBackground() != null) {
            rootView.getBackground().mutate().setAlpha(Math.max(115, Math.min(244, bgAlpha)));
        }

        // Top quick settings gear & numpad icons
        if (btnQuickSettings != null) {
            if (isSettingsOpen) btnQuickSettings.setBackground(makeAccentDrawable(14f));
            else btnQuickSettings.setBackgroundResource(floatBg);
            btnQuickSettings.setColorFilter(isSettingsOpen ? Color.WHITE : iconTint);
        }
        if (isNumpadMode) btnQuickNumpad.setBackground(makeAccentDrawable(14f)); else btnQuickNumpad.setBackgroundResource(floatBg);
        btnQuickNumpad.setImageResource(isNumpadMode ? R.drawable.ic_keyboard : R.drawable.ic_numpad);
        btnQuickNumpad.setColorFilter(isNumpadMode ? Color.WHITE : iconTint);



        // Scale bottom bar
        for (int i = 0; i < bottomBar.getChildCount(); i++) {
            View child = bottomBar.getChildAt(i);
            ViewGroup.LayoutParams clp = child.getLayoutParams();
            clp.height = scaledKeyHeight;
            child.setLayoutParams(clp);
        }

        boolean bottomBorders = prefs.isBottomRowBordersEnabled();
        if (bottomBorders) {
            btnMode.setBackground(makeKeyGlassDrawable(dark, false, true));
            btnEmoji.setBackground(makeKeyGlassDrawable(dark, false, true));
            btnLang.setBackground(makeKeyGlassDrawable(dark, false, true));
        } else {
            btnMode.setBackgroundResource(floatBg);
            btnEmoji.setBackgroundResource(floatBg);
            btnLang.setBackgroundResource(floatBg);
        }
        btnMode.setTextColor(textColor);
        btnEmoji.setColorFilter(iconTint);
        btnLang.setColorFilter(iconTint);

        for (int i = 0; i < bottomBar.getChildCount(); i++) {
            View child = bottomBar.getChildAt(i);
            if (child.getLayoutParams() instanceof LinearLayout.LayoutParams) {
                LinearLayout.LayoutParams blp = (LinearLayout.LayoutParams) child.getLayoutParams();
                int m = bottomBorders ? dp(2) : (child.getId() == R.id.btnSpace ? dp(2) : dp(1));
                blp.leftMargin = m;
                blp.rightMargin = m;
                child.setLayoutParams(blp);
            }
        }

        boolean isFa = prefs.getLanguage().equals("fa");
        Typeface activeTf = getActiveTypeface(isFa);
        float bottomFontScale = fs;

        btnMode.setTypeface(activeTf);
        btnMode.setTextSize(14.5f * bottomFontScale);
        String layoutStyle = prefs.getLayoutStyle();
        btnSpace.setBackground(makeKeyGlassDrawable(dark, true, false));
        btnSpace.setTextColor(textColor);
        btnSpace.setTypeface(activeTf);
        btnSpace.setTextSize(14f * bottomFontScale);

        btnZwnj.setVisibility(isFa ? View.VISIBLE : View.GONE);
        btnZwnj.setBackground(makeKeyGlassDrawable(dark, false, true));
        btnZwnj.setColorFilter(iconTint);

        if (bottomBorders) {
            btnPeriod.setBackground(makeKeyGlassDrawable(dark, false, false));
        } else {
            btnPeriod.setBackgroundResource(floatBg);
        }
        btnPeriod.setTextColor(textColor);
        btnPeriod.setTypeface(activeTf);
        btnPeriod.setTextSize(24f * bottomFontScale);

        if ("gboard".equals(layoutStyle)) {
            btnReturn.setBackground(makeAccentDrawable(18f));
            tvReturnLabel.setTextColor(Color.WHITE);
            ivReturnIcon.setColorFilter(Color.WHITE);
        } else if (bottomBorders || "samsung".equals(layoutStyle) || "sony".equals(layoutStyle)) {
            btnReturn.setBackground(makeKeyGlassDrawable(dark, false, true));
            tvReturnLabel.setTextColor(textColor);
            ivReturnIcon.setColorFilter(iconTint);
        } else {
            btnReturn.setBackgroundResource(floatBg);
            tvReturnLabel.setTextColor(textColor);
            ivReturnIcon.setColorFilter(iconTint);
        }
        tvReturnLabel.setVisibility(View.GONE);
        updateVoiceButtonUI();

        tvClipboardLabel.setTypeface(activeTf);

        btnMode.setText(currentMode.equals("alpha") ? (isFa ? "۱۲۳" : "A/a") : (isFa ? "ابپ" : "ABC"));
        btnSpace.setText(isFa ? "فاصله" : "space");

        if (isSettingsOpen) {
            suggestionStrip.setVisibility(View.VISIBLE);
            suggestionsContainer.setVisibility(View.INVISIBLE);
            btnQuickNumpad.setVisibility(View.GONE);
            if (swipeOverlay != null) swipeOverlay.setVisibility(View.GONE);
            rowsContainer.setVisibility(View.GONE);
            emojiPanel.setVisibility(View.GONE);
            numpadContainer.setVisibility(View.GONE);
            bottomBar.setVisibility(View.GONE);
            if (settingsPanel != null) {
                settingsPanel.setVisibility(View.VISIBLE);
                if (animateTransition) {
                    settingsPanel.setAlpha(0f);
                    settingsPanel.setTranslationY(dp(10));
                    settingsPanel.setScaleY(0.97f);
                    settingsPanel.animate().alpha(1f).translationY(0f).scaleY(1f).setDuration(220).setInterpolator(smoothInterpolator).withLayer().start();
                }
            }
            return;
        } else if (settingsPanel != null) {
            settingsPanel.setVisibility(View.GONE);
        }

        if (isNumpadMode) {
            suggestionStrip.setVisibility(View.VISIBLE);
            suggestionsContainer.setVisibility(View.INVISIBLE);
            btnQuickNumpad.setVisibility(View.VISIBLE);
            if (swipeOverlay != null) swipeOverlay.setVisibility(View.GONE);
            rowsContainer.setVisibility(View.GONE);
            emojiPanel.setVisibility(View.GONE);
            bottomBar.setVisibility(View.GONE);
            numpadContainer.setVisibility(View.VISIBLE);
            renderNumpad(animateTransition);
            return;
        } else {
            numpadContainer.setVisibility(View.GONE);
        }

        if (isEmojiOpen) {
            suggestionStrip.setVisibility(View.GONE);
            if (swipeOverlay != null) swipeOverlay.setVisibility(View.GONE);
            rowsContainer.setVisibility(View.GONE);
            bottomBar.setVisibility(View.GONE);
            emojiPanel.setVisibility(View.VISIBLE);
            if (animateTransition) {
                emojiPanel.setAlpha(0f);
                emojiPanel.setTranslationY(dp(10));
                emojiPanel.setScaleY(0.97f);
                emojiPanel.animate().alpha(1f).translationY(0f).scaleY(1f).setDuration(230).setInterpolator(smoothInterpolator).withLayer().start();
            }
            return;
        } else {
            boolean showSugg = prefs.isSuggestionsEnabled();
            boolean showTop = prefs.isTopBarEnabled();
            if (btnQuickSettings != null) btnQuickSettings.setVisibility(showTop ? View.VISIBLE : View.GONE);
            if (btnVoice != null) btnVoice.setVisibility(showTop ? View.VISIBLE : View.GONE);
            if (btnQuickNumpad != null) btnQuickNumpad.setVisibility(showTop ? View.VISIBLE : View.GONE);
            if (!showTop && btnClipboardPaste != null) btnClipboardPaste.setVisibility(View.GONE);
            suggestionsContainer.setVisibility(showSugg ? View.VISIBLE : View.GONE);
            boolean hasLiveSugg = showSugg && suggestionsContainer.getChildCount() > 0;
            suggestionStrip.setVisibility((showTop || hasLiveSugg) ? View.VISIBLE : View.GONE);
            if (swipeOverlay != null) swipeOverlay.setVisibility(View.VISIBLE);
            rowsContainer.setVisibility(View.VISIBLE);
            bottomBar.setVisibility(View.VISIBLE);
            emojiPanel.setVisibility(View.GONE);
        }

        rowsContainer.removeAllViews();
        float layoutGapFactor = "sony".equals(layoutStyle) ? 0.55f : ("gboard".equals(layoutStyle) ? 0.80f : 1.0f);
        // Horizontal width slider (kw: 0.70..1.25): higher kw -> wider keys & tighter gaps; lower kw -> narrower keys & more side breathing room
        float rawGapH = 2.6f + (1.0f - kw) * 9.5f;
        int marginH = dp(Math.max(0.4f, rawGapH * layoutGapFactor));
        int sideInset = kw < 1.0f ? dp((1.0f - kw) * 64f) : dp(Math.max(0f, (1.12f - kw) * 14f));
        rowsContainer.setPadding(sideInset, 0, sideInset, 0);
        int marginV = dp(Math.max(1.2f, 3.2f * sc * ("sony".equals(layoutStyle) ? 0.78f : 1.0f)));
        if (swipeOverlay != null) {
            swipeOverlay.setSwipeEnabled(prefs.isSwipeEnabled() && currentMode.equals("alpha"));
            swipeOverlay.setTrailColor(getAccentColor());
        }
        float fontScale = fs;

        // 1. Dedicated Number Row (if enabled and in alpha mode)
        if (prefs.isNumberRowEnabled() && currentMode.equals("alpha")) {
            String[] numRow = isFa ? KeyboardLayouts.NUMBER_ROW_FA : KeyboardLayouts.NUMBER_ROW_EN;
            LinearLayout numLayout = new LinearLayout(this);
            numLayout.setOrientation(LinearLayout.HORIZONTAL);
            numLayout.setGravity(Gravity.CENTER);
            numLayout.setClipChildren(false);
            numLayout.setClipToPadding(false);
            LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            );
            nlp.topMargin = dp(2);
            nlp.bottomMargin = marginV;
            numLayout.setLayoutParams(nlp);

            for (final String digit : numRow) {
                Button btn = new Button(this);
                btn.setAllCaps(false);
                btn.setStateListAnimator(null);
                btn.setPadding(0, 0, 0, 0);
                btn.setMinWidth(0);
                btn.setMinimumWidth(0);
                btn.setMinHeight(0);
                btn.setMinimumHeight(0);
                btn.setTypeface(activeTf);
                btn.setTextColor(textColor);
                btn.setBackgroundResource(pillBg);
                btn.setTextSize(15.5f * fontScale);
                btn.setText(digit);
                LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(0, numRowHeight, 1f);
                dlp.leftMargin = marginH;
                dlp.rightMargin = marginH;
                btn.setLayoutParams(dlp);

                btn.setOnTouchListener((v, event) -> {
                    switch (event.getAction()) {
                        case MotionEvent.ACTION_DOWN:
                            v.setPressed(true);
                            animatePressDown(v, 1.07f);
                            triggerLightEffectForView(v);
                            showKeyPreview(v, digit);
                            return true;
                        case MotionEvent.ACTION_UP:
                            v.setPressed(false);
                            animateSpringRelease(v);
                            hideKeyPreview();
                            playFeedback(v, AudioManager.FX_KEYPRESS_STANDARD);
                            InputConnection ic = getCurrentInputConnection();
                            if (ic != null) ic.commitText(digit, 1);
                            return true;
                        case MotionEvent.ACTION_CANCEL:
                            v.setPressed(false);
                            animateSpringRelease(v);
                            hideKeyPreview();
                            return true;
                    }
                    return false;
                });
                numLayout.addView(btn);
            }
            rowsContainer.addView(numLayout);
        }

        // 2. Main Letter / Symbol Rows
        String[][] rows;
        if (isFa) {
            if (currentMode.equals("alpha")) {
                if (isShift) {
                    rows = KeyboardLayouts.FA_ALPHA_SHIFT;
                } else if ("gboard".equals(layoutStyle)) {
                    rows = KeyboardLayouts.FA_ALPHA_GBOARD;
                } else if ("samsung".equals(layoutStyle)) {
                    rows = KeyboardLayouts.FA_ALPHA_SAMSUNG;
                } else if ("sony".equals(layoutStyle)) {
                    rows = KeyboardLayouts.FA_ALPHA_SONY;
                } else {
                    rows = KeyboardLayouts.FA_ALPHA;
                }
            } else if (currentMode.equals("num")) {
                rows = KeyboardLayouts.FA_NUM;
            } else {
                rows = KeyboardLayouts.FA_SYM;
            }
        } else {
            if (currentMode.equals("alpha")) {
                rows = KeyboardLayouts.EN_ALPHA;
            } else if (currentMode.equals("num")) {
                rows = KeyboardLayouts.EN_NUM;
            } else {
                rows = KeyboardLayouts.EN_SYM;
            }
        }

        for (int rowIndex = 0; rowIndex < rows.length; rowIndex++) {
            String[] row = rows[rowIndex];
            LinearLayout rowLayout = new LinearLayout(this);
            rowLayout.setOrientation(LinearLayout.HORIZONTAL);
            rowLayout.setGravity(Gravity.CENTER);
            rowLayout.setClipChildren(false);
            rowLayout.setClipToPadding(false);
            LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            );
            rowLp.topMargin = marginV;
            rowLp.bottomMargin = marginV;
            if (!isFa && currentMode.equals("alpha") && rowIndex == 1) {
                rowLp.leftMargin = dp(18);
                rowLp.rightMargin = dp(18);
            }
            rowLayout.setLayoutParams(rowLp);

            for (final String raw : row) {
                float weight = 1f;
                if (raw.equals("SHIFT") || raw.equals("BACKSPACE") || raw.equals("SYM") || raw.equals("NUM")) {
                    weight = 1.45f;
                } else if (raw.equals("ZWNJ")) {
                    weight = 1.35f;
                }

                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, scaledKeyHeight, weight);
                lp.leftMargin = marginH;
                lp.rightMargin = marginH;

                if (raw.equals("SHIFT")) {
                    // Clean Shift arrow: NO blue border/fill when touched or active; only the arrow color changes & arrow is slightly larger!
                    ImageButton btn = createIconKey(lp, floatBg);
                    if (!"ios".equals(layoutStyle)) {
                        btn.setBackground(makeKeyGlassDrawable(dark, false, true));
                    }
                    int shiftPad = dp(7);
                    btn.setPadding(shiftPad, shiftPad, shiftPad, shiftPad);
                    btn.setScaleType(ImageView.ScaleType.FIT_CENTER);
                    int resId = isCaps ? R.drawable.ic_capslock : (isShift ? R.drawable.ic_shift_fill : R.drawable.ic_shift);
                    btn.setImageResource(resId);
                    btn.setColorFilter((isShift || isCaps) ? getAccentColor() : iconTint);
                    attachSpringTap(btn, false, () -> {
                        playFeedback(btn, AudioManager.FX_KEYPRESS_STANDARD);
                        long now = System.currentTimeMillis();
                        if (!isFa && now - lastShiftTime < 350 && isShift) {
                            isCaps = true;
                        } else {
                            isShift = !isShift;
                            isCaps = false;
                        }
                        lastShiftTime = now;
                        renderAll(false);
                    });
                    rowLayout.addView(btn);
                } else if (raw.equals("BACKSPACE")) {
                    // Borderless floating Backspace SVG icon (like 2212.jpg!)
                    ImageButton btn = createIconKey(lp, floatBg);
                    if (!"ios".equals(layoutStyle)) btn.setBackground(makeKeyGlassDrawable(dark, false, true));
                    btn.setImageResource(R.drawable.ic_backspace);
                    btn.setColorFilter(iconTint);
                    attachBackspaceTouch(btn);
                    rowLayout.addView(btn);
                } else if (raw.equals("ZWNJ")) {
                    ImageButton btn = createIconKey(lp, pillBg);
                    btn.setImageResource(R.drawable.ic_zwnj);
                    btn.setColorFilter(iconTint);
                    attachSpringTap(btn, () -> {
                        playFeedback(btn, AudioManager.FX_KEYPRESS_STANDARD);
                        InputConnection ic = getCurrentInputConnection();
                        if (ic != null) ic.commitText("\u200C", 1);
                    });
                    rowLayout.addView(btn);
                } else {
                    Button btn = new Button(this);
                    btn.setAllCaps(false);
                    btn.setStateListAnimator(null);
                    btn.setPadding(0, 0, 0, 0);
                    btn.setMinWidth(0);
                    btn.setMinimumWidth(0);
                    btn.setMinHeight(0);
                    btn.setMinimumHeight(0);
                    btn.setTypeface(activeTf);
                    btn.setTextColor(textColor);
                    btn.setLayoutParams(lp);

                    if (raw.equals("SYM") || raw.equals("NUM")) {
                        btn.setBackgroundResource(floatBg);
                        btn.setTextSize(13.5f * fontScale);
                        btn.setText(raw.equals("SYM") ? "#+=" : (isFa ? "۱۲۳" : "123"));
                        attachSpringTap(btn, () -> {
                            playFeedback(btn, AudioManager.FX_KEYPRESS_STANDARD);
                            currentMode = raw.equals("SYM") ? "sym" : "num";
                            renderAll(true);
                        });
                    } else if (raw.equals("ZWNJ")) {
                        btn.setBackgroundResource(pillBg);
                        btn.setTextSize(11f * fontScale);
                        btn.setText("نیم‌فاصله");
                        attachSpringTap(btn, () -> {
                            playFeedback(btn, AudioManager.FX_KEYPRESS_STANDARD);
                            InputConnection ic = getCurrentInputConnection();
                            if (ic != null) ic.commitText("\\u200C", 1);
                        });
                    } else {
                        final String label = (!isFa && currentMode.equals("alpha") && (isShift || isCaps))
                            ? raw.toUpperCase(Locale.US)
                            : raw;
                        btn.setBackground(makeKeyGlassDrawable(dark, false, false));
                        btn.setTextSize((isFa ? 17.5f : 19f) * fontScale);
                        btn.setText(label);
                        if (currentMode.equals("alpha")) btn.setTag("SWIPE_KEY");

                        final String[] alts = KeyboardLayouts.ALTERNATES.get(raw);
                        final boolean[] longPressed = {false};
                        final String[] pendingSingleAlt = {null};
                        final Runnable lpRun = () -> {
                            if (alts != null) {
                                longPressed[0] = true;
                                if (alts.length == 1) {
                                    pendingSingleAlt[0] = alts[0];
                                    playFeedback(btn, AudioManager.FX_KEYPRESS_STANDARD);
                                    showKeyPreview(btn, alts[0]);
                                } else {
                                    hideKeyPreview();
                                    showAlternatePopup(btn, alts);
                                }
                            }
                        };

                        final float[] downXY = {0f, 0f};
                        btn.setOnTouchListener((v, event) -> {
                            switch (event.getActionMasked()) {
                                case MotionEvent.ACTION_DOWN:
                                    longPressed[0] = false;
                                    pendingSingleAlt[0] = null;
                                    downXY[0] = event.getX();
                                    downXY[1] = event.getY();
                                    v.setPressed(true);
                                    animatePressDown(v, 1.07f);
                                    playFeedback(v, AudioManager.FX_KEYPRESS_STANDARD);
                                    triggerLightEffectForView(v);
                                    showKeyPreview(v, label);
                                    if (alts != null) handler.postDelayed(lpRun, 320);
                                    return true;
                                case MotionEvent.ACTION_MOVE:
                                    if (Math.hypot(event.getX() - downXY[0], event.getY() - downXY[1]) > dp(12)) {
                                        handler.removeCallbacks(lpRun);
                                    }
                                    return true;
                                case MotionEvent.ACTION_UP:
                                    handler.removeCallbacks(lpRun);
                                    v.setPressed(false);
                                    animateSpringRelease(v);
                                    hideKeyPreview();
                                    if (pendingSingleAlt[0] != null) {
                                        InputConnection ic = getCurrentInputConnection();
                                        lastSwipeAlts = null;
                                        lastSwipeCommitted = null;
                                        if (ic != null) ic.commitText(pendingSingleAlt[0], 1);
                                        pendingSingleAlt[0] = null;
                                        updateSuggestions();
                                    } else if (!longPressed[0]) {
                                        InputConnection ic = getCurrentInputConnection();
                                        lastSwipeAlts = null;
                                        lastSwipeCommitted = null;
                                        if (ic != null) ic.commitText(label, 1);
                                        if (!isFa && isShift && !isCaps) {
                                            isShift = false;
                                            renderAll(false);
                                        }
                                        updateSuggestions();
                                    }
                                    return true;
                                case MotionEvent.ACTION_CANCEL:
                                    handler.removeCallbacks(lpRun);
                                    v.setPressed(false);
                                    animateSpringRelease(v);
                                    hideKeyPreview();
                                    return true;
                            }
                            return false;
                        });
                    }
                    rowLayout.addView(btn);
                }
            }
            rowsContainer.addView(rowLayout);
        }

        if (animateTransition) {
            rowsContainer.setAlpha(0f);
            rowsContainer.setTranslationY(dp(6));
            rowsContainer.setScaleY(0.98f);
            rowsContainer.animate()
                .alpha(1f)
                .translationY(0f)
                .scaleY(1f)
                .setDuration(210)
                .setInterpolator(smoothInterpolator)
                .withLayer()
                .start();
        }
    }

    private void attachBackspaceTouch(View btn) {
        btn.setOnTouchListener((v, event) -> {
            switch (event.getAction()) {
                case MotionEvent.ACTION_DOWN:
                    v.setPressed(true);
                    animatePressDown(v, 0.90f);
                    triggerLightEffectForView(v);
                    performDelete(v);
                    deleteRunnable = new Runnable() {
                        @Override
                        public void run() {
                            performDelete(v);
                            handler.postDelayed(this, 60);
                        }
                    };
                    handler.postDelayed(deleteRunnable, 360);
                    return true;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    v.setPressed(false);
                    animateSpringRelease(v);
                    if (deleteRunnable != null) handler.removeCallbacks(deleteRunnable);
                    return true;
            }
            return false;
        });
    }

    private ImageButton createIconKey(LinearLayout.LayoutParams lp, int bgRes) {
        ImageButton ib = new ImageButton(this);
        ib.setLayoutParams(lp);
        if (bgRes != 0) ib.setBackgroundResource(bgRes);
        ib.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        ib.setPadding(dp(10), dp(10), dp(10), dp(10));
        ib.setStateListAnimator(null);
        return ib;
    }

    private void performDelete(View v) {
        playFeedback(v, AudioManager.FX_KEYPRESS_DELETE);
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return;
        CharSequence sel = ic.getSelectedText(0);
        if (sel != null && sel.length() > 0) {
            ic.commitText("", 1);
        } else {
            ic.deleteSurroundingText(1, 0);
        }
        updateSuggestions();
    }

    private void showAlternatePopup(View anchor, String[] alts) {
        if (altPopup != null) altPopup.dismiss();
        boolean dark = prefs.isEffectiveDark(this);
        LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.HORIZONTAL);
        container.setBackgroundResource(dark ? R.drawable.bg_popup_glass_dark : R.drawable.bg_popup_glass_light);
        container.setPadding(dp(6), dp(4), dp(6), dp(4));

        int textColor = dark ? Color.WHITE : Color.parseColor("#1C1C1E");
        for (final String ch : alts) {
            TextView tv = new TextView(this);
            tv.setText(ch);
            tv.setTypeface(getActiveTypeface(prefs.getLanguage().equals("fa")));
            tv.setTextSize(20f);
            tv.setTextColor(textColor);
            tv.setGravity(Gravity.CENTER);
            tv.setPadding(dp(12), dp(6), dp(12), dp(6));
            tv.setOnClickListener(v -> {
                playFeedback(v, AudioManager.FX_KEYPRESS_STANDARD);
                InputConnection ic = getCurrentInputConnection();
                if (ic != null) ic.commitText(ch, 1);
                if (altPopup != null) altPopup.dismiss();
            });
            container.addView(tv);
        }

        altPopup = new PopupWindow(
            container,
            ViewGroup.LayoutParams.WRAP_CONTENT,
            ViewGroup.LayoutParams.WRAP_CONTENT,
            true
        );
        altPopup.setElevation(20f);
        container.setAlpha(0f);
        container.setScaleX(0.85f);
        container.setScaleY(0.85f);
        altPopup.showAsDropDown(anchor, -dp(16), -anchor.getHeight() - dp(54));
        container.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(110).setInterpolator(smoothInterpolator).start();
    }

    private void refreshClipboardPill() {
        if (!prefs.isTopBarEnabled()) {
            if (btnClipboardPaste != null) btnClipboardPaste.setVisibility(View.GONE);
            return;
        }
        boolean hasClip = false;
        if (clipboardManager != null && clipboardManager.hasPrimaryClip()) {
            ClipData clip = clipboardManager.getPrimaryClip();
            if (clip != null && clip.getItemCount() > 0) {
                CharSequence t = clip.getItemAt(0).coerceToText(this);
                hasClip = t != null && t.toString().trim().length() > 0;
            }
        }
        boolean dark = prefs.isEffectiveDark(this);
        btnClipboardPaste.setBackground(makeAccentDrawable(14f));
        if (ivClipboardIcon != null) ivClipboardIcon.setColorFilter(Color.WHITE);
        if (tvClipboardLabel != null) tvClipboardLabel.setVisibility(View.GONE);
        btnClipboardPaste.setVisibility(hasClip ? View.VISIBLE : View.GONE);
    }

    private StateListDrawable makeSuggestionPillDrawable(boolean dark, boolean primary) {
        int acc = getAccentColor();
        GradientDrawable norm = new GradientDrawable();
        norm.setCornerRadius(dp(14));
        if (primary) {
            int bg = dark
                ? Color.argb(66, Color.red(acc), Color.green(acc), Color.blue(acc))
                : Color.argb(42, Color.red(acc), Color.green(acc), Color.blue(acc));
            int stroke = dark
                ? Color.argb(120, Color.red(acc), Color.green(acc), Color.blue(acc))
                : Color.argb(95, Color.red(acc), Color.green(acc), Color.blue(acc));
            norm.setColor(bg);
            norm.setStroke(Math.max(1, dp(0.8f)), stroke);
        } else {
            norm.setColor(dark ? Color.parseColor("#24FFFFFF") : Color.parseColor("#B8FFFFFF"));
            norm.setStroke(Math.max(1, dp(0.6f)), dark ? Color.parseColor("#1FFFFFFF") : Color.parseColor("#22000000"));
        }

        GradientDrawable press = new GradientDrawable();
        press.setCornerRadius(dp(14));
        press.setColor(dark ? Color.parseColor("#44FFFFFF") : Color.parseColor("#E8FFFFFF"));

        StateListDrawable sld = new StateListDrawable();
        sld.addState(new int[]{android.R.attr.state_pressed}, press);
        sld.addState(new int[]{}, norm);
        return sld;
    }

    private void updateSuggestions() {
        if (suggestionsContainer == null || isVoiceListening) return;
        suggestionsContainer.removeAllViews();
        if (!prefs.isSuggestionsEnabled() || isEmojiOpen || isNumpadMode || isSettingsOpen) return;

        boolean dark = prefs.isEffectiveDark(this);
        boolean isFa = prefs.getLanguage().equals("fa");
        Typeface activeTf = getActiveTypeface(isFa);
        float fs = prefs.getFontSize() / 100f;

        String beforeText = "";
        InputConnection ic = getCurrentInputConnection();
        if (ic != null) {
            CharSequence cs = ic.getTextBeforeCursor(80, 0);
            if (cs != null) beforeText = cs.toString();
        }

        String currentWord = "";
        String prevWord = "";
        boolean endsWithSpace = beforeText.isEmpty() || Character.isWhitespace(beforeText.charAt(beforeText.length() - 1));
        boolean endsWithPunct = false;
        if (!endsWithSpace && !beforeText.isEmpty()) {
            char lastC = beforeText.charAt(beforeText.length() - 1);
            endsWithPunct = (lastC == '.' || lastC == ',' || lastC == '،' || lastC == '؟' || lastC == '?' || lastC == '!' || lastC == '؛' || lastC == ':');
        }

        if (endsWithSpace || endsWithPunct) {
            String trimmed = beforeText.trim();
            if (!trimmed.isEmpty()) {
                int sp = Math.max(trimmed.lastIndexOf(' '), trimmed.lastIndexOf(10));
                prevWord = sp >= 0 ? trimmed.substring(sp + 1) : trimmed;
            }
        } else {
            int sp = Math.max(beforeText.lastIndexOf(' '), beforeText.lastIndexOf(10));
            currentWord = sp >= 0 ? beforeText.substring(sp + 1) : beforeText;
            if (sp > 0) {
                String beforeCurr = beforeText.substring(0, sp).trim();
                int prevSp = Math.max(beforeCurr.lastIndexOf(' '), beforeCurr.lastIndexOf(10));
                prevWord = prevSp >= 0 ? beforeCurr.substring(prevSp + 1) : beforeCurr;
            }
        }

        List<String> suggestions;
        final boolean replacingSwipe = (currentWord.isEmpty() && lastSwipeAlts != null && !lastSwipeAlts.isEmpty() && lastSwipeCommitted != null && prevWord.equals(lastSwipeCommitted));
        if (replacingSwipe) {
            suggestions = new ArrayList<>(lastSwipeAlts);
            List<String> nextFill = WordEngine.getSuggestions("", prevWord, isFa);
            for (String nf : nextFill) {
                if (suggestions.size() >= 3) break;
                if (!suggestions.contains(nf)) suggestions.add(nf);
            }
        } else {
            lastSwipeAlts = null;
            lastSwipeCommitted = null;
            suggestions = WordEngine.getSuggestions(currentWord, prevWord, isFa);
        }
        if (suggestions.isEmpty()) {
            if (!prefs.isTopBarEnabled() && suggestionStrip != null) {
                suggestionStrip.setVisibility(View.GONE);
            }
            return;
        }
        if (suggestionStrip != null && !isVoiceListening) {
            suggestionStrip.setVisibility(View.VISIBLE);
        }

        final String finalCurr = currentWord;
        final String finalPrev = prevWord;
        final boolean needLeadingSpace = !beforeText.isEmpty() && endsWithPunct;
        int textColor = dark ? Color.parseColor("#F5F5F7") : Color.parseColor("#1C1C1E");

        // In RTL (Persian) show primary suggestion on the right, or natural reading order
        suggestionsContainer.setLayoutDirection(isFa ? View.LAYOUT_DIRECTION_RTL : View.LAYOUT_DIRECTION_LTR);

        for (int i = 0; i < suggestions.size(); i++) {
            final String word = suggestions.get(i);
            final boolean isPrimary = (i == 0 && !finalCurr.isEmpty());

            TextView pill = new TextView(this);
            pill.setText(word);
            pill.setTextColor(textColor);
            pill.setTypeface(activeTf, isPrimary ? Typeface.BOLD : Typeface.NORMAL);
            pill.setTextSize(Math.max(12f, Math.min(16.5f, 13.8f * fs)));
            pill.setGravity(Gravity.CENTER);
            pill.setSingleLine(true);
            pill.setEllipsize(android.text.TextUtils.TruncateAt.END);
            pill.setPadding(dp(8), 0, dp(8), 0);
            pill.setBackground(makeSuggestionPillDrawable(dark, isPrimary));
            pill.setClickable(true);
            pill.setFocusable(true);

            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(30), 1f);
            lp.setMargins(dp(3), 0, dp(3), 0);
            pill.setLayoutParams(lp);

            attachSpringTap(pill, () -> {
                playFeedback(pill, AudioManager.FX_KEYPRESS_STANDARD);
                InputConnection conn = getCurrentInputConnection();
                if (conn != null) {
                    if (replacingSwipe && lastSwipeAlts != null && lastSwipeAlts.contains(word) && lastSwipeCommitted != null) {
                        conn.deleteSurroundingText(lastSwipeCommitted.length() + 1, 0);
                        conn.commitText(word + " ", 1);
                        lastSwipeAlts = null;
                        lastSwipeCommitted = null;
                    } else if (!finalCurr.isEmpty()) {
                        conn.deleteSurroundingText(finalCurr.length(), 0);
                        conn.commitText(word + " ", 1);
                    } else if (needLeadingSpace) {
                        conn.commitText(" " + word + " ", 1);
                    } else {
                        conn.commitText(word + " ", 1);
                    }
                    WordEngine.learnWord(this, finalPrev, word, isFa);
                }
                updateSuggestions();
            });

            suggestionsContainer.addView(pill);
        }
    }

    private void playFeedback(View view, int soundFx) {
        if (prefs.isSoundEnabled() && audioManager != null
                && audioManager.getRingerMode() == AudioManager.RINGER_MODE_NORMAL) {
            int sid = sndTapId;
            if (soundFx == AudioManager.FX_KEYPRESS_DELETE) sid = sndDeleteId;
            else if (soundFx == AudioManager.FX_KEYPRESS_RETURN || soundFx == AudioManager.FX_KEYPRESS_SPACEBAR) sid = sndModId;
            if (iosSoundPool != null && sid != 0) {
                float rate = 0.985f + (float) (Math.random() * 0.03f);
                iosSoundPool.play(sid, 0.72f, 0.72f, 1, 0, rate);
            } else {
                audioManager.playSoundEffect(soundFx, 0.55f);
            }
        }
        if (prefs.isHapticEnabled()) {
            try {
                int strength = prefs.getHapticStrength();
                android.os.Vibrator vib = (android.os.Vibrator) getSystemService(Context.VIBRATOR_SERVICE);
                if (vib != null && vib.hasVibrator()) {
                    int dur = Math.round(7 + (strength / 100f) * 24f);
                    int amp = Math.max(25, Math.min(255, Math.round((strength / 100f) * 255f)));
                    vib.vibrate(android.os.VibrationEffect.createOneShot(dur, vib.hasAmplitudeControl() ? amp : android.os.VibrationEffect.DEFAULT_AMPLITUDE));
                } else {
                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
                }
            } catch (Throwable t) {
                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
            }
        }
    }

    private void triggerLightEffectForView(View keyView) {
        if (keyLightContainer == null || keyView == null) return;
        String fx = prefs.getTouchEffect();
        if (fx == null || "none".equals(fx)) return;
        try {
            int[] ovLoc = new int[2];
            int[] kLoc = new int[2];
            keyLightContainer.getLocationInWindow(ovLoc);
            keyView.getLocationInWindow(kLoc);
            float left = kLoc[0] - ovLoc[0];
            float top = kLoc[1] - ovLoc[1];
            float right = left + keyView.getWidth();
            float bottom = top + keyView.getHeight();
            float cornerR = resolveKeyCornerRadius(keyView);
            boolean underOnly = "under".equals(prefs.getLightEffectLayer());
            keyLightContainer.triggerKeyLightEffect(left, top, right, bottom, cornerR, getAccentColor(), fx, underOnly);

            // Keep key always visible (no alpha vanish/flicker) while glass cracks & 3D shards animate cleanly!
            if (keyView.getAlpha() < 1f) keyView.setAlpha(1f);
        } catch (Throwable ignored) {}
    }

    private float resolveKeyCornerRadius(View v) {
        float fallback = dp(getLayoutCornerRadiusDp());
        try {
            android.graphics.drawable.Drawable bg = v.getBackground();
            if (bg instanceof StateListDrawable) {
                android.graphics.drawable.Drawable cur = bg.getCurrent();
                if (cur != null) bg = cur;
            }
            if (bg instanceof GradientDrawable) {
                GradientDrawable gd = (GradientDrawable) bg;
                if (gd.getShape() == GradientDrawable.OVAL) {
                    return Math.min(v.getWidth(), v.getHeight()) * 0.5f;
                }
                if (Build.VERSION.SDK_INT >= 24) {
                    float r = gd.getCornerRadius();
                    if (r > 0f) return r;
                    float[] radii = gd.getCornerRadii();
                    if (radii != null && radii.length > 0 && radii[0] > 0f) return radii[0];
                }
            }
        } catch (Throwable ignored) {}
        return fallback;
    }

    private int dp(float value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
"""
}

def run(cmd):
    print("+", " ".join(str(c) for c in cmd))
    subprocess.run([str(c) for c in cmd], check=True)


def write_iphone_wav(path, duration_ms, f1, f2, f3, decay_ms, amp=0.88):
    import math, struct, wave
    sr = 44100
    n = int(sr * duration_ms / 1000.0)
    samples = []
    for i in range(n):
        t = i / float(sr)
        attack = min(1.0, t / 0.00035)
        env1 = math.exp(-t / (decay_ms / 1000.0))
        env2 = math.exp(-t / ((decay_ms * 0.45) / 1000.0))
        env3 = math.exp(-t / ((decay_ms * 0.70) / 1000.0))
        p1 = 2.0 * math.pi * f1 * t * (1.0 - 0.08 * min(1.0, t / 0.004))
        p2 = 2.0 * math.pi * f2 * t
        p3 = 2.0 * math.pi * f3 * t
        s = (0.58 * math.sin(p1) * env1
             + 0.28 * math.sin(p2) * env2
             + 0.24 * math.sin(p3) * env3)
        val = attack * s * amp
        val = max(-0.98, min(0.98, val))
        samples.append(int(val * 32767.0))
    path.parent.mkdir(parents=True, exist_ok=True)
    with wave.open(str(path), "wb") as wf:
        wf.setnchannels(1)
        wf.setsampwidth(2)
        wf.setframerate(sr)
        wf.writeframes(struct.pack("<" + "h" * len(samples), *samples))

def generate_iphone_sounds(res_raw_dir):
    write_iphone_wav(res_raw_dir / "ios_key_tap.wav", duration_ms=13.5, f1=1420.0, f2=3250.0, f3=470.0, decay_ms=2.3, amp=0.86)
    write_iphone_wav(res_raw_dir / "ios_key_delete.wav", duration_ms=15.0, f1=960.0, f2=2180.0, f3=360.0, decay_ms=2.7, amp=0.84)
    write_iphone_wav(res_raw_dir / "ios_key_mod.wav", duration_ms=14.5, f1=1140.0, f2=2580.0, f3=410.0, decay_ms=2.5, amp=0.88)

def main():
    if WORK.exists():
        shutil.rmtree(WORK)
    WORK.mkdir(parents=True, exist_ok=True)

    for rel, content in FILES.items():
        p = WORK / rel
        p.parent.mkdir(parents=True, exist_ok=True)
        p.write_text(content, encoding="utf-8")

    generate_iphone_sounds(WORK / "res/raw")
    compiled_dir = WORK / "compiled_res"
    compiled_dir.mkdir(exist_ok=True)
    gen_dir = WORK / "gen"
    gen_dir.mkdir(exist_ok=True)
    classes_dir = WORK / "classes"
    classes_dir.mkdir(exist_ok=True)
    dex_dir = WORK / "dex"
    dex_dir.mkdir(exist_ok=True)

    assets_fonts = WORK / "assets" / "fonts"
    assets_fonts.mkdir(parents=True, exist_ok=True)
    fonts_src = Path("artifacts/file_generation/ttl=63d/intermediate/fonts").resolve()
    shutil.copy2(fonts_src / "ios_font.ttf", assets_fonts / "ios_fa.ttf")
    shutil.copy2(fonts_src / "ios_en.ttf", assets_fonts / "ios_en.ttf")

    icons_src = Path("artifacts/file_generation/ttl=63d/intermediate/icons").resolve()
    (WORK / "res" / "drawable-nodpi").mkdir(parents=True, exist_ok=True)
    shutil.copy2(icons_src / "ic_app_icon.png", WORK / "res" / "drawable-nodpi" / "ic_app_icon.png")
    shutil.copy2(icons_src / "ic_launcher_v28_fg.png", WORK / "res" / "drawable-nodpi" / "ic_launcher_v28_fg.png")
    for dens in ["mdpi", "hdpi", "xhdpi", "xxhdpi", "xxxhdpi"]:
        mdir = WORK / "res" / f"mipmap-{dens}"
        mdir.mkdir(parents=True, exist_ok=True)
        shutil.copy2(icons_src / f"ic_launcher_v28_{dens}.png", mdir / "ic_launcher_ios27.png")

    run([AAPT2, "compile", "--dir", WORK / "res", "-o", compiled_dir / "res.zip"])

    unsigned_apk = WORK / "unsigned.apk"
    run([
        AAPT2, "link",
        "-I", ANDROID_JAR,
        "--manifest", WORK / "AndroidManifest.xml",
        "-A", WORK / "assets",
        "--java", gen_dir,
        "-o", unsigned_apk,
        compiled_dir / "res.zip",
        "--auto-add-overlay"
    ])

    java_files = list((WORK / "src").rglob("*.java")) + list(gen_dir.rglob("*.java"))
    run([
        "javac",
        "-source", "8", "-target", "8",
        "-classpath", ANDROID_JAR,
        "-d", classes_dir,
        *java_files
    ])

    class_files = list(classes_dir.rglob("*.class"))
    run([
        D8,
        "--min-api", "26",
        "--lib", ANDROID_JAR,
        "--output", dex_dir,
        *class_files
    ])

    with zipfile.ZipFile(unsigned_apk, "a", zipfile.ZIP_DEFLATED) as zf:
        zf.write(dex_dir / "classes.dex", "classes.dex")

    aligned_apk = WORK / "aligned.apk"
    run([ZIPALIGN, "-p", "-f", "4", unsigned_apk, aligned_apk])

    if not KEYSTORE.exists():
        run([
            "keytool", "-genkeypair", "-v",
            "-keystore", KEYSTORE,
            "-storepass", "android",
            "-alias", "ios27key",
            "-keypass", "android",
            "-keyalg", "RSA", "-keysize", "2048", "-validity", "10000",
            "-dname", "CN=iOS27Keyboard,OU=Dev,O=iOS27,L=Home,ST=CA,C=US"
        ])

    OUT_APK.parent.mkdir(parents=True, exist_ok=True)
    run([
        APKSIGNER, "sign",
        "--ks", KEYSTORE,
        "--ks-pass", "pass:android",
        "--key-pass", "pass:android",
        "--ks-key-alias", "ios27key",
        "--out", OUT_APK,
        aligned_apk
    ])

    run([APKSIGNER, "verify", "--print-certs", OUT_APK])

    with zipfile.ZipFile(OUT_ZIP, "w", zipfile.ZIP_DEFLATED) as zf:
        zf.write(OUT_APK, "i-keyboard-v38.apk")

    print("SUCCESS v35:", OUT_APK, OUT_APK.stat().st_size, "bytes | ZIP:", OUT_ZIP, OUT_ZIP.stat().st_size, "bytes")

if __name__ == "__main__":
    main()
