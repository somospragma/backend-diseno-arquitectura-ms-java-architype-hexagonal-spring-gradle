// Perfil ISO 20022 (opcional, borrable): adaptador camt.053 (v13 por defecto, v08) (capa anticorrupcion).
// Para quitarlo: borrar este modulo y su linea en settings.gradle.kts (ver docs/profiles.md).
import org.springframework.boot.gradle.tasks.bundling.BootJar

apply(plugin = "java-library")
apply(plugin = "org.springframework.boot")
apply(plugin = "io.spring.dependency-management")

tasks.named<BootJar>("bootJar") { enabled = false }
tasks.named<Jar>("jar") { enabled = true }

dependencies {
    implementation(project(":domain:model"))
    implementation(project(":domain:ports"))
    implementation(libs.boot.starter)
    // Modelo de mensajes ISO 20022 (Apache-2.0). Version en gradle/libs.versions.toml.
    // Prowide trae com.sun.xml.bind:jaxb-impl/jaxb-core y Spring MVC ya trae la implementacion de Glassfish:
    // dos jaxb-core-4.0.x.jar con el mismo nombre rompen el bootJar (duplicate entry). Se usa una sola: Glassfish.
    implementation(libs.prowide.iso20022) {
        exclude(group = "com.sun.xml.bind")
    }
    runtimeOnly("org.glassfish.jaxb:jaxb-runtime")

    testImplementation(platform(libs.junit.bom))
    testImplementation(libs.boot.starter.test)
    testImplementation(libs.jqwik)
    testRuntimeOnly(libs.junit.platform.launcher)
}

// XSD oficiales de camt.053 (v13 y v08): se copian de contracts/iso20022 (fuente unica, con sha256 en
// contracts/iso20022/SOURCE) al classpath del modulo bajo iso20022/xsd/. No se duplican en src/main/resources.
tasks.named<ProcessResources>("processResources") {
    from(rootProject.layout.projectDirectory.dir("contracts/iso20022")) {
        include("camt.053.001.*.xsd")
        into("iso20022/xsd")
    }
}
