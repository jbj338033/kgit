plugins {
    kotlin("jvm") version "2.2.20" apply false
    kotlin("plugin.serialization") version "2.2.20" apply false
    id("org.jetbrains.kotlinx.kover") version "0.7.5"
}

group = "kr.jmo.kgit"
version = "0.1.0-SNAPSHOT"

repositories {
    mavenCentral()
}

kover {
}

koverReport {
    defaults {
        html {
            onCheck = true
        }
        xml {
            onCheck = true
        }
        verify {
            rule {
                minBound(80)
            }
        }
    }
}

subprojects {
    group = rootProject.group
    version = rootProject.version

    apply(plugin = "org.jetbrains.kotlin.jvm")
    apply(plugin = "maven-publish")
    apply(plugin = "signing")

    repositories {
        mavenCentral()
    }

    tasks.withType<Test> {
        useJUnitPlatform()
    }

    extensions.configure<org.jetbrains.kotlin.gradle.dsl.KotlinJvmProjectExtension> {
        jvmToolchain(21)
    }

    extensions.configure<PublishingExtension> {
        publications {
            create<MavenPublication>("mavenJava") {
                from(components["java"])

                pom {
                    name.set("${project.group}:${project.name}")
                    description.set("Type-safe, idiomatic Kotlin library for Git operations")
                    url.set("https://github.com/jmoutte/kgit")

                    licenses {
                        license {
                            name.set("The Apache License, Version 2.0")
                            url.set("http://www.apache.org/licenses/LICENSE-2.0.txt")
                        }
                    }

                    developers {
                        developer {
                            id.set("jmoutte")
                            name.set("JMO")
                            email.set("jmo@example.com")
                        }
                    }

                    scm {
                        connection.set("scm:git:git://github.com/jmoutte/kgit.git")
                        developerConnection.set("scm:git:ssh://github.com/jmoutte/kgit.git")
                        url.set("https://github.com/jmoutte/kgit")
                    }
                }
            }
        }

        repositories {
            maven {
                name = "central"
                val releasesRepoUrl = uri("https://ossrh-staging-api.central.sonatype.com/service/local/staging/deploy/maven2/")
                val snapshotsRepoUrl = uri("https://ossrh-staging-api.central.sonatype.com/content/repositories/snapshots/")
                url = if (version.toString().endsWith("SNAPSHOT")) snapshotsRepoUrl else releasesRepoUrl

                credentials {
                    username = findProperty("centralPortalUsername")?.toString()
                        ?: findProperty("ossrhUsername")?.toString()
                        ?: System.getenv("CENTRAL_PORTAL_USERNAME")
                        ?: System.getenv("OSSRH_USERNAME")
                    password = findProperty("centralPortalPassword")?.toString()
                        ?: findProperty("ossrhPassword")?.toString()
                        ?: System.getenv("CENTRAL_PORTAL_PASSWORD")
                        ?: System.getenv("OSSRH_PASSWORD")
                }
            }

            maven {
                name = "local"
                url = uri(layout.buildDirectory.dir("repo"))
            }
        }
    }

    afterEvaluate {
        extensions.findByType<SigningExtension>()?.apply {
            val publishing = extensions.getByType<PublishingExtension>()
            sign(publishing.publications["mavenJava"])

            isRequired = !version.toString().endsWith("SNAPSHOT") &&
                        (findProperty("signing.keyId") != null ||
                         findProperty("signing.gnupg.keyName") != null)
        }
    }

    extensions.configure<JavaPluginExtension> {
        withSourcesJar()
        withJavadocJar()
    }
}
