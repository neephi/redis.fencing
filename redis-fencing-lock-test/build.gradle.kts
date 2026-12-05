plugins {
    `java-test-fixtures`
}

dependencies {
    api(project(":redis-fencing-lock-core"))
    implementation(platform("org.junit:junit-bom:5.12.2"))
    implementation("org.junit.jupiter:junit-jupiter")
    testFixturesApi("org.testcontainers:testcontainers:1.21.3")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}