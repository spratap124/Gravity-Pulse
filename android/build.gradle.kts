plugins {
    id("com.android.application")
    kotlin("android")
}

val natives by configurations.creating

android {
    namespace = "com.kiwigamez.grvitypulse"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.kiwigamez.grvitypulse"
        minSdk = 26
        targetSdk = 35
        versionCode = 3
        versionName = "0.1.2"
        // Google sample App ID for development. Replace in release with your real App ID from AdMob.
        manifestPlaceholders["admobAppId"] = "ca-app-pub-3940256099942544~3347511713"
    }

    buildTypes {
        getByName("release") {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    buildFeatures {
        buildConfig = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    sourceSets {
        getByName("main") {
            jniLibs.srcDirs("src/main/jniLibs")
        }
    }
}

tasks.register("copyNatives") {
    doLast {
        val jniLibsDir = file("src/main/jniLibs")
        jniLibsDir.mkdirs()
        natives.files.forEach { jar ->
            val abi = when {
                jar.name.contains("arm64-v8a") -> "arm64-v8a"
                jar.name.contains("armeabi-v7a") -> "armeabi-v7a"
                jar.name.contains("x86_64") -> "x86_64"
                jar.name.contains("x86") -> "x86"
                else -> null
            }
            if (abi != null) {
                copy {
                    from(zipTree(jar))
                    into(file("$jniLibsDir/$abi"))
                    include("*.so")
                }
            }
        }
    }
}

tasks.matching { it.name == "preBuild" }.configureEach {
    dependsOn("copyNatives")
}

dependencies {
    implementation(project(":core"))
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("com.google.android.gms:play-services-ads:23.6.0")
    implementation("com.badlogicgames.gdx:gdx-backend-android:1.14.0")
    natives("com.badlogicgames.gdx:gdx-platform:1.14.0:natives-armeabi-v7a")
    natives("com.badlogicgames.gdx:gdx-platform:1.14.0:natives-arm64-v8a")
    natives("com.badlogicgames.gdx:gdx-platform:1.14.0:natives-x86")
    natives("com.badlogicgames.gdx:gdx-platform:1.14.0:natives-x86_64")
    implementation("com.badlogicgames.gdx:gdx-box2d:1.14.0")
    natives("com.badlogicgames.gdx:gdx-box2d-platform:1.14.0:natives-armeabi-v7a")
    natives("com.badlogicgames.gdx:gdx-box2d-platform:1.14.0:natives-arm64-v8a")
    natives("com.badlogicgames.gdx:gdx-box2d-platform:1.14.0:natives-x86")
    natives("com.badlogicgames.gdx:gdx-box2d-platform:1.14.0:natives-x86_64")
    implementation("com.badlogicgames.gdx:gdx-freetype:1.14.0")
    natives("com.badlogicgames.gdx:gdx-freetype-platform:1.14.0:natives-armeabi-v7a")
    natives("com.badlogicgames.gdx:gdx-freetype-platform:1.14.0:natives-arm64-v8a")
    natives("com.badlogicgames.gdx:gdx-freetype-platform:1.14.0:natives-x86")
    natives("com.badlogicgames.gdx:gdx-freetype-platform:1.14.0:natives-x86_64")
}
