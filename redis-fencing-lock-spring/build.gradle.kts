dependencies {
    api(project(":redis-fencing-lock-core"))
    api("org.springframework:spring-context:6.2.6")
    api("org.springframework:spring-expression:6.2.6")
    api("org.springframework.data:spring-data-redis:3.4.5")
    api("org.springframework.boot:spring-boot-autoconfigure:3.4.5")
    implementation("org.aspectj:aspectjweaver:1.9.24")
    annotationProcessor("org.springframework.boot:spring-boot-configuration-processor:3.4.5")

    testImplementation(platform("org.junit:junit-bom:5.12.2"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testImplementation("org.springframework.boot:spring-boot-starter-data-redis:3.4.5")
    testImplementation(testFixtures(project(":redis-fencing-lock-test")))
    testImplementation("org.testcontainers:junit-jupiter:1.21.3")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}