package co.com.pragma.accounts.entrypoint;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import co.com.pragma.accounts.application.MainApplication;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.http.HttpMethod;
import java.util.TreeSet;
import java.util.Set;
import java.util.Locale;
import java.util.List;
import static org.assertj.core.api.Assertions.assertThat;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

/**
 * Test de integracion que levanta el contexto completo (Spring MVC + JPA sobre
 * H2). Ejercita el flujo real create -> get -> list -> delete y verifica el
 * formato RFC 7807, el enmascarado de PII y los headers de seguridad de punta a punta.
 */
@SpringBootTest(classes = MainApplication.class)
@AutoConfigureMockMvc
class AccountIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private String createAccount() throws Exception {
        String body = """
            {"holderName":"Jane Doe","email":"jane@example.com","accountType":"SAVINGS","initialBalance":0}
            """;
        MvcResult result = mockMvc.perform(post("/api/v1/accounts")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.status").value("ACTIVE"))
            .andExpect(jsonPath("$.email").value("****@example.com"))
            .andExpect(header().string("X-Content-Type-Options", "nosniff"))
            .andExpect(header().exists("X-Request-ID"))
            .andReturn();
        JsonNode node = objectMapper.readTree(result.getResponse().getContentAsString());
        return node.get("id").asText();
    }

    @Test
    void shouldCreateGetListAndDelete() throws Exception {
        String id = createAccount();

        mockMvc.perform(get("/api/v1/accounts/{id}", id))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.holderName").value("Jane Doe"));

        // Otros tests comparten la base en memoria: el listado no garantiza que la cuenta nueva sea la primera.
        mockMvc.perform(get("/api/v1/accounts").param("size", "100"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[*].id", org.hamcrest.Matchers.hasItem(id)));

        mockMvc.perform(delete("/api/v1/accounts/{id}", id))
            .andExpect(status().isNoContent());
    }

    @Test
    void shouldReturn404ProblemDetailForUnknownId() throws Exception {
        mockMvc.perform(get("/api/v1/accounts/{id}", "does-not-exist"))
            .andExpect(status().isNotFound())
            .andExpect(header().string("Content-Type",
                org.hamcrest.Matchers.containsString("application/problem+json")))
            .andExpect(jsonPath("$.code").value("ACC-404-001"))
            .andExpect(jsonPath("$.traceId").exists());
    }

    @Test
    void shouldRejectInvalidPayloadWith400() throws Exception {
        String bad = """
            {"holderName":"","email":"nope","accountType":"","initialBalance":null}
            """;
        mockMvc.perform(post("/api/v1/accounts")
                .contentType(MediaType.APPLICATION_JSON)
                .content(bad))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.code").value("ACC-400-001"));
    }
    @Test
    void shouldPatchStatusAndRejectUnknownStatusWith400() throws Exception {
        String id = createAccount();

        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch("/api/v1/accounts/{id}", id)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"FROZEN\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("FROZEN"));

        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch("/api/v1/accounts/{id}", id)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"WEIRD\"}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.code").value("ACC-400-001"));
    }

    @Test
    void shouldReplaceAccountWithPutKeepingStatus() throws Exception {
        String id = createAccount();
        String body = """
            {"holderName":"Jane Roe","email":"roe@example.com","accountType":"CHECKING","initialBalance":12.5}
            """;

        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put("/api/v1/accounts/{id}", id)
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.holderName").value("Jane Roe"))
            .andExpect(jsonPath("$.status").value("ACTIVE"))
            .andExpect(jsonPath("$.balance").value(12.5));
    }

    @Test
    void shouldDocumentEveryRestRouteInOpenApi() throws Exception {
        MvcResult result = mockMvc.perform(get("/v3/api-docs"))
            .andExpect(status().isOk())
            .andReturn();
        JsonNode paths = objectMapper.readTree(result.getResponse().getContentAsString()).get("paths");
        Set<String> operations = new TreeSet<>();
        paths.properties().forEach(path -> path.getValue().propertyNames().forEach(
            method -> operations.add(method.toUpperCase(Locale.ROOT) + " " + path.getKey())));

        // QUERY /api/v1/accounts/search no esta: OpenAPI no tiene una operacion para ese metodo.
        assertThat(operations.stream().filter(operation -> operation.contains(" /api/")))
            .containsExactlyInAnyOrder(
                "GET /api/v1/accounts",
                "POST /api/v1/accounts",
                "GET /api/v1/accounts/{id}",
                "PUT /api/v1/accounts/{id}",
                "PATCH /api/v1/accounts/{id}",
                "DELETE /api/v1/accounts/{id}",
                "GET /api/v1/accounts/{id}/credit-score");
    }

    @Test
    void shouldRejectMalformedJsonWith400() throws Exception {
        List<MockHttpServletRequestBuilder> requests = List.of(
            post("/api/v1/accounts"),
            org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put("/api/v1/accounts/acc-1"),
            org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch("/api/v1/accounts/acc-1"),
            org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                .request(HttpMethod.valueOf("QUERY"), "/api/v1/accounts/search"));

        for (MockHttpServletRequestBuilder request : requests) {
            mockMvc.perform(request.contentType(MediaType.APPLICATION_JSON).content("{\"holderName\":"))
                .andExpect(status().isBadRequest())
                .andExpect(header().string("Content-Type",
                    org.hamcrest.Matchers.containsString("application/problem+json")))
                .andExpect(jsonPath("$.code").value("ACC-400-001"));
        }
    }

    @Test
    void shouldRejectNonNumericPaginationWith400() throws Exception {
        for (String parameter : List.of("page", "size")) {
            mockMvc.perform(get("/api/v1/accounts").param(parameter, "abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("ACC-400-001"))
                .andExpect(jsonPath("$.metadata." + parameter).exists());
        }
    }
}
