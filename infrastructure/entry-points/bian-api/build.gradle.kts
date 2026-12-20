// Perfil BIAN v14 (opcional, borrable): entry point del Service Domain CurrentAccount.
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
    implementation(project(":domain:usecases"))
    implementation(project(":infrastructure:helpers"))
    implementation(libs.boot.starter.web)
    implementation(libs.boot.starter.validation)
    implementation(libs.mapstruct)

    testImplementation(platform(libs.junit.bom))
    testImplementation(libs.boot.starter.test)
    testImplementation(libs.boot.starter.webmvc.test)
    // ApiExceptionHandler (RFC 7807) del entry point REST: se reutiliza el mismo mecanismo de errores.
    testImplementation(project(":infrastructure:entry-points:rest"))
    testImplementation(libs.snakeyaml)
    testRuntimeOnly(libs.junit.platform.launcher)
}
