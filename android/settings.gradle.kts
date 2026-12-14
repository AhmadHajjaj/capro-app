// CAPro – أندرويد
// Ahmed A A Hajjaj

pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        // نسخة Google من Maven Central، أسرع وما تتزحم
        maven("https://maven-central.storage-download.googleapis.com/maven2/")
        mavenCentral()
        // مكتبة قراءة النص
        maven("https://jitpack.io")
    }
}

rootProject.name = "CAPro"
include(":app")
