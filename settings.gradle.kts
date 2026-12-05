pluginManagement {
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "Seaside"
include(":app")
include(":benchmark")

// Keep every module's build output on D: — the system drive only has a few GB free.
gradle.beforeProject {
    layout.buildDirectory.set(file("D:/seabuild/${project.name}"))
}
