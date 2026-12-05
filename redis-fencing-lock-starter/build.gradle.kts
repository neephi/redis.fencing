dependencies {
    api(project(":redis-fencing-lock-spring"))
    api("org.springframework.boot:spring-boot-starter-data-redis:3.4.5")
    api("org.springframework.boot:spring-boot-starter-aop:3.4.5")

    testImplementation(platform("org.junit:junit-bom:5.12.2"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testImplementation("org.assertj:assertj-core:3.26.3")
    testImplementation("org.springframework.boot:spring-boot-test:3.4.5")
    testImplementation(testFixtures(project(":redis-fencing-lock-test")))
    testImplementation("org.testcontainers:junit-jupiter:1.21.3")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}