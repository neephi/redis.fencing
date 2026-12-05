allprojects {
    group = "io.github.neffee"
    version = "1.0.0"

    repositories {
        mavenCentral()
    }
}

subprojects {
    apply(plugin = "java-library")

    extensions.configure<org.gradle.api.plugins.JavaPluginExtension> {
        toolchain {
            languageVersion.set(JavaLanguageVersion.of(17))
        }
    }

    if (name != "redis-fencing-lock-test") {
        extensions.configure<org.gradle.api.plugins.JavaPluginExtension> {
            withSourcesJar()
            withJavadocJar()
        }

        apply(plugin = "maven-publish")
        apply(plugin = "signing")

        extensions.configure<org.gradle.api.publish.PublishingExtension> {
            publications {
                create<org.gradle.api.publish.maven.MavenPublication>("mavenJava") {
                    from(components["java"])
                    artifactId = project.name
                    pom {
                        name.set("Redis Fencing Lock - ${project.name}")
                        description.set("Redis 7+ distributed fencing lock library (${project.name} module).")
                        url.set("https://github.com/manonworldrepository/redis.fencing")
                        licenses {
                            license {
                                name.set("Apache License, Version 2.0")
                                url.set("https://www.apache.org/licenses/LICENSE-2.0.txt")
                                distribution.set("repo")
                            }
                        }
                        developers {
                            developer {
                                id.set("neffee")
                                name.set("neffee")
                                url.set("https://github.com/neffee")
                            }
                        }
                        scm {
                            connection.set("scm:git:https://github.com/manonworldrepository/redis.fencing.git")
                            developerConnection.set("scm:git:ssh://git@github.com/manonworldrepository/redis.fencing.git")
                            url.set("https://github.com/manonworldrepository/redis.fencing")
                        }
                    }
                }
            }
        }

        val signingKey = providers.gradleProperty("signingKey").orNull
        if (signingKey != null) {
            val signingKeyId = providers.gradleProperty("signingKeyId").orNull
            val signingPassword = providers.gradleProperty("signingPassword").orNull
            val publishing = extensions.getByType<org.gradle.api.publish.PublishingExtension>()
            extensions.configure<org.gradle.plugins.signing.SigningExtension> {
                useInMemoryPgpKeys(signingKeyId, signingKey, signingPassword)
                sign(publishing.publications)
            }
        }
    }

    tasks.withType<JavaCompile>().configureEach {
        options.encoding = "UTF-8"
        options.compilerArgs.add("-parameters")
    }

    tasks.withType<Test>().configureEach {
        useJUnitPlatform()
    }
}