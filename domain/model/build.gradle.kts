// domain/model — Java puro + JSpecify (sin Lombok, sin Spring, sin JPA).
plugins {
    `java-library`
}

dependencies {
    api(libs.jspecify)

    testImplementation(platform(libs.junit.bom))
    testImplementation(libs.junit.jupiter)
    testImplementation(libs.jqwik)
    testRuntimeOnly(libs.junit.platform.launcher)
}
