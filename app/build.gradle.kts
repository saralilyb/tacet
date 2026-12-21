plugins {
	alias(libs.plugins.android.application)
	alias(libs.plugins.kotlin.android)
	alias(libs.plugins.compose.compiler)
}

android {
	namespace = "sh.slb.tacet"
	compileSdk = 35

	defaultConfig {
		applicationId = "sh.slb.tacet"
		minSdk = 26
		targetSdk = 35
		versionCode = 1
		versionName = "0.1.0"
	}

	signingConfigs {
		if (project.hasProperty("releaseStoreFile")) {
			create("release") {
				storeFile = file(project.property("releaseStoreFile") as String)
				storePassword = project.property("releaseStorePassword") as String
				keyAlias = project.property("releaseKeyAlias") as String
				keyPassword = project.property("releaseKeyPassword") as String
			}
		}
	}

	buildTypes {
		release {
			isMinifyEnabled = false
			signingConfig = signingConfigs.findByName("release")
		}
	}

	buildFeatures {
		compose = true
	}

	compileOptions {
		sourceCompatibility = JavaVersion.VERSION_17
		targetCompatibility = JavaVersion.VERSION_17
	}

	kotlin {
		compilerOptions {
			jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
		}
	}
}

dependencies {
	implementation(platform(libs.compose.bom))
	implementation(libs.compose.ui)
	implementation(libs.compose.material3)
	implementation(libs.activity.compose)
	testImplementation(kotlin("test"))
}
