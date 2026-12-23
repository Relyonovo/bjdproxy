rootProject.name = "bjdproxy"
include("csharpsup", "development-sdk", "cipher", "interceptors", "plugin-base12111", "plugin-heypixel", "host")

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories { mavenCentral() }
}
