plugins {
    id("com.gradleup.nmcp.settings") version "1.6.2"
}

val centralPortalUsername = providers.gradleProperty("mavenCentralUsername").orElse("").get()
val centralPortalPassword = providers.gradleProperty("mavenCentralPassword").orElse("").get()

nmcpSettings {
    centralPortal {
        username = centralPortalUsername
        password = centralPortalPassword
        publishingType = "USER_MANAGED"
    }
}

rootProject.name = "redis-fencing-lock"

include(
    "redis-fencing-lock-core",
    "redis-fencing-lock-spring",
    "redis-fencing-lock-starter",
    "redis-fencing-lock-test",
)