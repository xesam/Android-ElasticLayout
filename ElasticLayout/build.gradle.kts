plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.android)
    id("com.vanniktech.maven.publish") version "0.34.0"
    id("signing")
}

android {
    namespace = "io.github.xesam.android.elastic"
    compileSdk = 36

    defaultConfig {
        minSdk = 21
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_1_8
        targetCompatibility = JavaVersion.VERSION_1_8
    }
    kotlinOptions {
        jvmTarget = "1.8"
    }
}

dependencies {
    testImplementation(libs.junit)
    testImplementation("org.robolectric:robolectric:4.14.1")
}

mavenPublishing {
    coordinates("io.github.xesam", "android-elastic", "0.0.2")

    pom {
        name.set("Android ElasticLayout")
        description.set("A custom Android ViewGroup for elastic and follower area width allocation.")
        url.set("https://github.com/xesam/Android-ElasticLayout")

        licenses {
            license {
                name.set("The Apache License, Version 2.0")
                url.set("https://www.apache.org/licenses/LICENSE-2.0.txt")
            }
        }

        developers {
            developer {
                id.set("xesam")
                name.set("xesam")
            }
        }

        scm {
            connection.set("scm:git:git://github.com/xesam/Android-ElasticLayout.git")
            developerConnection.set("scm:git:ssh://github.com/xesam/Android-ElasticLayout.git")
            url.set("https://github.com/xesam/Android-ElasticLayout")
        }
    }

    publishToMavenCentral()
    signAllPublications()
}
