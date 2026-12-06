pluginManagement {
    repositories {
        // Mirrors for networks where dl.google.com and some Maven hosts are
        // unavailable. Huawei mirrors both Google Maven and Maven Central;
        // Aliyun and standard repositories remain as fallbacks.
        maven("https://repo.huaweicloud.com/repository/maven/")
        maven("https://maven.aliyun.com/repository/google")
        mavenCentral()
        gradlePluginPortal()
        google()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        maven("https://repo.huaweicloud.com/repository/maven/")
        maven("https://maven.aliyun.com/repository/google")
        mavenCentral()
        google()
    }
}

rootProject.name = "MatheyBoard"
include(":app")
