plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "0.8.0"
}
rootProject.name = "kgit"

include("kgit-core")
include("kgit-api")
include("kgit-test")