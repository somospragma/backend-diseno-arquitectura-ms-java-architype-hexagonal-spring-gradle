package co.com.pragma.accounts.infrastructure.bian;

import org.springframework.boot.SpringBootConfiguration;

/**
 * Config minima para las pruebas de slice de este modulo (@WebMvcTest): el modulo
 * no contiene la MainApplication (vive en app-service).
 */
@SpringBootConfiguration
class TestBootConfig {
}
