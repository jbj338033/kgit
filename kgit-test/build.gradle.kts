dependencies {
    api(project(":kgit-core"))
    api(project(":kgit-api"))

    api(kotlin("test"))
    api("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.8.0")
    api("app.cash.turbine:turbine:1.0.0")
}
