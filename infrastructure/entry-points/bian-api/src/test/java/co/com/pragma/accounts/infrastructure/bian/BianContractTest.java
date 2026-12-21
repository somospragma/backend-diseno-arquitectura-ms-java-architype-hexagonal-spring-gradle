package co.com.pragma.accounts.infrastructure.bian;

import static org.assertj.core.api.Assertions.assertThat;

import co.com.pragma.accounts.model.accounts.account.event.AccountDeleted;
import co.com.pragma.accounts.model.accounts.account.event.AccountOpened;
import co.com.pragma.accounts.model.accounts.account.event.AccountUpdated;
import co.com.pragma.accounts.model.shared.DomainEvent;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.io.IOException;
import java.io.Reader;
import java.lang.reflect.Method;
import java.lang.reflect.RecordComponent;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.Yaml;

/**
 * Test de contrato del perfil BIAN (FIN-O-002, FIN-O-003, FIN-O-005): los
 * contratos oficiales fijados en contracts/bian/ son la fuente de verdad.
 */
class BianContractTest {

    private static Path contractsDir;
    private static Map<String, Object> openApi;
    private static Map<String, Object> asyncApi;

    @BeforeAll
    static void loadContracts() throws IOException {
        contractsDir = locateContractsDir();
        openApi = loadYaml(contractsDir.resolve("CurrentAccount.yaml"));
        asyncApi = loadYaml(contractsDir.resolve("asyncapi/CurrentAccount.yaml"));
    }

    /** Sube desde el directorio de trabajo hasta encontrar contracts/bian/SOURCE (raiz del arquetipo). */
    private static Path locateContractsDir() {
        Path current = Path.of("").toAbsolutePath();
        while (current != null) {
            Path candidate = current.resolve("contracts/bian");
            if (Files.exists(candidate.resolve("SOURCE"))) {
                return candidate;
            }
            current = current.getParent();
        }
        throw new IllegalStateException("contracts/bian/SOURCE not found above " + Path.of("").toAbsolutePath());
    }

    private static Map<String, Object> loadYaml(Path path) throws IOException {
        LoaderOptions options = new LoaderOptions();
        options.setCodePointLimit(Integer.MAX_VALUE);
        options.setMaxAliasesForCollections(1000);
        try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            @SuppressWarnings("unchecked")
            Map<String, Object> loaded = (Map<String, Object>) new Yaml(options).load(reader);
            return loaded;
        }
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> map(Object value) {
        return (Map<String, Object>) value;
    }

    // ---- 1. Checksum (FIN-O-002) ------------------------------------------------

    @Test
    void contractsMatchTheChecksumsPinnedInSource() throws IOException, NoSuchAlgorithmException {
        Map<String, String> pinned = new HashMap<>();
        String local = null;
        for (String line : Files.readAllLines(contractsDir.resolve("SOURCE"))) {
            String trimmed = line.trim();
            if (trimmed.startsWith("local:")) {
                local = trimmed.substring("local:".length()).trim();
            } else if (trimmed.startsWith("sha256:") && local != null) {
                pinned.put(local, trimmed.substring("sha256:".length()).trim());
            }
        }

        assertThat(pinned).containsOnlyKeys("CurrentAccount.yaml", "asyncapi/CurrentAccount.yaml");
        for (Map.Entry<String, String> entry : pinned.entrySet()) {
            byte[] content = Files.readAllBytes(contractsDir.resolve(entry.getKey()));
            String actual = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(content));
            assertThat(actual).as("sha256 of " + entry.getKey()).isEqualTo(entry.getValue());
        }
    }

    // ---- 2. Rutas (FIN-O-003) ----------------------------------------------------

    private record Route(String method, String path, String operationId) {
    }

    private static List<Route> exposedRoutes() {
        List<Route> routes = new ArrayList<>();
        for (Method method : CurrentAccountController.class.getDeclaredMethods()) {
            RequestMapping mapping = AnnotatedElementUtils.findMergedAnnotation(method, RequestMapping.class);
            if (mapping == null) {
                continue;
            }
            BianOperation operation = method.getAnnotation(BianOperation.class);
            assertThat(operation).as("handler " + method.getName() + " must declare @BianOperation").isNotNull();
            for (RequestMethod requestMethod : mapping.method()) {
                for (String path : mapping.path()) {
                    routes.add(new Route(requestMethod.name(), path, operation.value()));
                }
            }
        }
        return routes;
    }

    @Test
    void exposedRoutesExistInTheOfficialOpenApiAndNoneIsExtra() {
        Map<String, Object> paths = map(openApi.get("paths"));
        Set<String> official = new TreeSet<>();
        for (Map.Entry<String, Object> pathEntry : paths.entrySet()) {
            for (Map.Entry<String, Object> opEntry : map(pathEntry.getValue()).entrySet()) {
                if (opEntry.getValue() instanceof Map<?, ?> operation) {
                    official.add(opEntry.getKey().toUpperCase(Locale.ROOT) + " " + pathEntry.getKey().trim()
                        + " " + operation.get("operationId"));
                }
            }
        }

        List<Route> exposed = exposedRoutes();

        assertThat(exposed).hasSize(4);
        for (Route route : exposed) {
            assertThat(official).contains(route.method() + " " + route.path() + " " + route.operationId());
        }
        assertThat(exposed).extracting(Route::operationId).containsExactlyInAnyOrder(
            "CurrentAccountFacility/Initiate", "CurrentAccountFacility/Update",
            "CurrentAccountFacility/Control", "CurrentAccountFacility/Retrieve");
    }

    @Test
    void mountPrefixIsTheOnlyNonOfficialPartOfTheRoute() {
        RequestMapping classMapping =
            AnnotatedElementUtils.findMergedAnnotation(CurrentAccountController.class, RequestMapping.class);

        assertThat(classMapping).isNotNull();
        assertThat(classMapping.path()).containsExactly("/bian/v14");
        assertThat(CurrentAccountController.MOUNT_PREFIX).isEqualTo("/bian/v14");
    }

    // ---- 3. Schemas (FIN-O-003) --------------------------------------------------

    @Test
    void everyDtoPropertyExistsInTheOfficialSchema() {
        Map<String, Object> schemas = map(map(openApi.get("components")).get("schemas"));
        List<Class<?>> dtos = List.of(
            AccountIdentificationDto.class, CustomerReferenceDto.class, AccountTypeDto.class,
            AccountStatusDto.class, InitiateCurrentAccountFacilityRequest.class,
            UpdateCurrentAccountFacilityRequest.class, ControlCurrentAccountFacilityRequest.class,
            RetrieveCurrentAccountFacilityResponse.class);

        for (Class<?> dto : dtos) {
            BianSchema schemaRef = dto.getAnnotation(BianSchema.class);
            assertThat(schemaRef).as(dto.getSimpleName() + " must declare @BianSchema").isNotNull();
            assertThat(schemas).as("official schema " + schemaRef.value()).containsKey(schemaRef.value());
            Set<String> officialProperties = map(map(schemas.get(schemaRef.value())).get("properties")).keySet();

            for (RecordComponent component : dto.getRecordComponents()) {
                JsonProperty json = component.getAccessor().getAnnotation(JsonProperty.class);
                assertThat(json).as(dto.getSimpleName() + "." + component.getName() + " needs @JsonProperty").isNotNull();
                assertThat(officialProperties)
                    .as(dto.getSimpleName() + "." + json.value() + " vs schema " + schemaRef.value())
                    .contains(json.value());
            }
        }
    }

    // ---- 4. Eventos (FIN-O-005) --------------------------------------------------

    @Test
    void mappedEventChannelsExistInTheOfficialAsyncApi() {
        Set<String> channels = map(asyncApi.get("channels")).keySet();
        List<DomainEvent> events = List.of(
            AccountOpened.of("acc-1"), AccountUpdated.of("acc-1"), AccountDeleted.of("acc-1"));

        List<String> mapped = new ArrayList<>();
        for (DomainEvent event : events) {
            Optional<String> channel = BianEventChannels.channelFor(event);
            channel.ifPresent(mapped::add);
        }

        assertThat(mapped).containsExactly("CurrentAccountFacility/Created", "CurrentAccountFacility/Updated");
        assertThat(channels).containsAll(mapped);
    }
}
