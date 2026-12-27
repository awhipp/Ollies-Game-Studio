import com.google.gms.googleservices.GoogleServicesPlugin.MissingGoogleServicesStrategy
import java.time.Duration
import org.gradle.api.tasks.testing.Test

plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.kotlin.compose)
  alias(libs.plugins.google.devtools.ksp)
  alias(libs.plugins.secrets)
  alias(libs.plugins.google.services)
}

android {
  namespace = "com.example"
  compileSdk { version = release(37) { minorApiLevel = 0 } }

  val ciVersionCode = providers.gradleProperty("versionCode").orNull?.toIntOrNull()
  val ciVersionName = providers.gradleProperty("versionName").orNull?.takeIf { it.isNotBlank() }

  defaultConfig {
    applicationId = "com.aistudio.olliesgamestudio.kqxjmv"
    minSdk = 24
    // Intentionally pinned to API 35 (Android 15) so sensorLandscape stays enforced on tablets
    // running Android 16/17+, which ignore orientation locks for apps targeting API 36+.
    targetSdk = 35
    versionCode = ciVersionCode ?: 1
    versionName = ciVersionName ?: "0.1.0"

    testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
  }

  val releaseKeystorePath =
    providers.environmentVariable("KEYSTORE_PATH").orNull?.takeIf { it.isNotBlank() }
  val releaseStorePassword =
    providers.environmentVariable("STORE_PASSWORD").orNull?.takeIf { it.isNotBlank() }
  val releaseKeyAlias =
    providers.environmentVariable("KEY_ALIAS").orNull?.takeIf { it.isNotBlank() } ?: "upload"
  val releaseKeyPassword =
    providers.environmentVariable("KEY_PASSWORD").orNull?.takeIf { it.isNotBlank() }
  val releaseKeystoreFile = releaseKeystorePath?.let { file(it) }
  val hasReleaseSigning =
    releaseKeystoreFile != null &&
      releaseKeystoreFile.exists() &&
      releaseStorePassword != null &&
      releaseKeyPassword != null

  signingConfigs {
    if (hasReleaseSigning) {
      create("release") {
        storeFile = releaseKeystoreFile
        storePassword = releaseStorePassword
        keyAlias = releaseKeyAlias
        keyPassword = releaseKeyPassword
      }
    }
  }

  buildTypes {
    release {
      isCrunchPngs = false
      isMinifyEnabled = false
      proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
      if (hasReleaseSigning) {
        signingConfig = signingConfigs.getByName("release")
      }
    }
  }
  compileOptions {
    sourceCompatibility = JavaVersion.VERSION_11
    targetCompatibility = JavaVersion.VERSION_11
  }
  buildFeatures {
    compose = true
    buildConfig = true
  }
  testOptions { unitTests { isIncludeAndroidResources = true } }
  dependenciesInfo {
    includeInApk = false
    includeInBundle = true
  }
}

// Configure the Secrets Gradle Plugin to use .env and .env.example files
// to match the convention used in Web projects.
secrets {
  propertiesFileName = ".env"
  defaultPropertiesFileName = ".env.example"
  ignoreList.add("FIREBASE_APPCHECK_DEBUG_TOKEN")
}

googleServices { missingGoogleServicesStrategy = MissingGoogleServicesStrategy.WARN }

tasks.withType<Test>().configureEach {
  timeout.set(Duration.ofMinutes(4))
  // Robolectric's MavenDependencyResolver ignores settings.gradle.kts and hits repo1.maven.org
  // directly from the forked test JVM, which can trigger Sonatype HTTP 429 limits on shared CI/VM IPs.
  val robolectricRepoUrl =
    providers.gradleProperty("robolectric.dependency.repo.url").orNull?.takeIf { it.isNotBlank() }
      ?: providers.systemProperty("robolectric.dependency.repo.url").orNull?.takeIf { it.isNotBlank() }
      ?: "https://maven-central.storage-download.googleapis.com/maven2"
  systemProperty("robolectric.dependency.repo.url", robolectricRepoUrl)
  val mavenLocal = providers.systemProperty("maven.repo.local").orNull?.takeIf { it.isNotBlank() }
  if (mavenLocal != null) {
    systemProperty("maven.repo.local", mavenLocal)
  }
}

// Some unused dependencies are commented out below instead of being removed.
// This makes it easy to add them back in the future if needed.
dependencies {
  implementation(platform(libs.androidx.compose.bom))
  // implementation(platform(libs.firebase.bom))
  // implementation(libs.accompanist.permissions)
  implementation(libs.androidx.activity.compose)
  // implementation(libs.androidx.camera.camera2)
  // implementation(libs.androidx.camera.core)
  // implementation(libs.androidx.camera.lifecycle)
  // implementation(libs.androidx.camera.view)
  implementation(libs.androidx.compose.material.icons.core)
  implementation(libs.androidx.compose.material.icons.extended)
  implementation(libs.androidx.compose.material3)
  implementation(libs.androidx.compose.ui)
  implementation(libs.androidx.compose.ui.graphics)
  implementation(libs.androidx.compose.ui.tooling.preview)
  implementation(libs.androidx.core.ktx)
  // implementation(libs.androidx.datastore.preferences)
  implementation(libs.androidx.lifecycle.runtime.compose)
  implementation(libs.androidx.lifecycle.runtime.ktx)
  implementation(libs.androidx.lifecycle.viewmodel.compose)
  // implementation(libs.androidx.navigation.compose)
  // implementation(libs.androidx.room.ktx)
  // implementation(libs.androidx.room.runtime)
  implementation(libs.coil.compose)
  // implementation(libs.converter.moshi)
  // implementation(libs.firebase.ai)
  // Uncomment to use Firestore:
  // implementation(libs.firebase.firestore)

  // Uncomment ALL FOUR of the following dependencies together to use Firebase Auth and Google
  // Sign-In via Credential Manager:
  // implementation(libs.firebase.auth)
  // implementation(libs.androidx.credentials)
  // implementation(libs.androidx.credentials.play.services)
  // implementation(libs.googleid)
  // implementation(libs.firebase.appcheck.recaptcha)
  // implementation(libs.firebase.appcheck.debug)
  implementation(libs.kotlinx.coroutines.android)
  implementation(libs.kotlinx.coroutines.core)
  // implementation(libs.logging.interceptor)
  // implementation(libs.moshi.kotlin)
  // implementation(libs.okhttp)
  // implementation(libs.play.services.location)
  // implementation(libs.retrofit)
  testImplementation(libs.androidx.compose.ui.test.junit4)
  testImplementation(libs.androidx.core)
  testImplementation(libs.androidx.junit)
  testImplementation(libs.junit)
  testImplementation(libs.kotlinx.coroutines.test)
  testImplementation(libs.robolectric)
  androidTestImplementation(platform(libs.androidx.compose.bom))
  androidTestImplementation(libs.androidx.compose.ui.test.junit4)
  androidTestImplementation(libs.androidx.espresso.core)
  androidTestImplementation(libs.androidx.junit)
  androidTestImplementation(libs.androidx.runner)
  debugImplementation(libs.androidx.compose.ui.test.manifest)
  debugImplementation(libs.androidx.compose.ui.tooling)
  // "ksp"(libs.androidx.room.compiler)
  // "ksp"(libs.moshi.kotlin.codegen)
}
