package co.com.pragma.accounts.entrypoint;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import co.com.pragma.accounts.application.MainApplication;
import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/** Perfil BIAN (profile:bian): documento OpenAPI y peticiones ilegibles bajo /bian. */
@SpringBootTest(classes = MainApplication.class)
@AutoConfigureMockMvc
class BianOpenApiIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void shouldDocumentEveryBianRouteInOpenApi() throws Exception {
        MvcResult result = mockMvc.perform(get("/v3/api-docs"))
            .andExpect(status().isOk())
            .andReturn();
        JsonNode paths = objectMapper.readTree(result.getResponse().getContentAsString()).get("paths");
        Set<String> operations = new TreeSet<>();
        paths.properties().forEach(path -> path.getValue().propertyNames().forEach(
            method -> operations.add(method.toUpperCase(Locale.ROOT) + " " + path.getKey())));

        assertThat(operations.stream().filter(operation -> operation.contains(" /bian/")))
            .containsExactlyInAnyOrder(
                "POST /bian/v14/CurrentAccount/Initiate",
                "PUT /bian/v14/CurrentAccount/{currentaccountid}/Update",
                "PUT /bian/v14/CurrentAccount/{currentaccountid}/Control",
                "GET /bian/v14/CurrentAccount/{currentaccountid}/Retrieve");
    }

    @Test
    void shouldRejectMalformedJsonWith400() throws Exception {
        mockMvc.perform(post("/bian/v14/CurrentAccount/Initiate")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"AccountType\":"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.code").value("ACC-400-001"));
    }
}
