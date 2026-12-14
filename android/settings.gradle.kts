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
        mavenCentral()
        // مكتبة قراءة النص
        maven("https://jitpack.io")
    }
}

rootProject.name = "CAPro"
include(":app")
