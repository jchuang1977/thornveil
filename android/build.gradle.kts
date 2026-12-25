plugins { id("com.android.application"); kotlin("android") }
android {
    namespace = "com.jchua.thornveil"
    compileSdk = 36
    defaultConfig {
        applicationId = "com.jchua.thornveil"
        minSdk = 23
        targetSdk = 35
        versionCode = 1
        versionName = "0.1.0"
    }
    sourceSets["main"].assets.srcDir("../assets")
    sourceSets["main"].jniLibs.srcDir("src/main/jniLibs")
    buildTypes { getByName("release") { isMinifyEnabled=false; signingConfig=signingConfigs.getByName("debug") } }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    kotlinOptions { jvmTarget = "17" }
}
val natives by configurations.creating
dependencies {
    implementation(project(":core"))
    implementation("com.badlogicgames.gdx:gdx:1.14.2")
    implementation("com.badlogicgames.gdx:gdx-backend-android:1.14.2")
    listOf("armeabi-v7a", "arm64-v8a", "x86", "x86_64").forEach { abi ->
        natives("com.badlogicgames.gdx:gdx-platform:1.14.2:natives-$abi")
    }
}
val extractNatives by tasks.registering {
    inputs.files(natives)
    outputs.dir("src/main/jniLibs")
    doLast {
        natives.files.forEach { jar ->
            val abi = jar.name.substringAfter("natives-").substringBefore(".jar")
            copy { from(zipTree(jar)); into("src/main/jniLibs/$abi"); include("*.so") }
        }
    }
}
tasks.named("preBuild") { dependsOn(extractNatives) }
