package pl.edu.vistula.firstrestapi;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import pl.edu.vistula.firstrestapi.product.domain.Product;
import pl.edu.vistula.firstrestapi.product.repository.ProductRepository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class ProductApiTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ProductRepository repository;

    @Autowired
    private JdbcTemplate jdbc;

    @BeforeEach
    void resetProducts() {
        repository.deleteAll();
    }

    @Test
    void fullCrudLifecycleChangesTheActualH2Table() throws Exception {
        String response = mockMvc.perform(post("/api/v1/products")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"First product\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("First product"))
                .andReturn().getResponse().getContentAsString();
        long id = ((Number) JsonPath.read(response, "$.id")).longValue();
        assertThat(jdbc.queryForObject("SELECT NAME FROM PRODUCTS WHERE ID = ?", String.class, id))
                .isEqualTo("First product");
        mockMvc.perform(get("/api/v1/products/{id}", id))
                .andExpect(status().isOk()).andExpect(jsonPath("$.id").value(id));
        mockMvc.perform(put("/api/v1/products/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Updated product\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.name").value("Updated product"));
        assertThat(jdbc.queryForObject("SELECT NAME FROM PRODUCTS WHERE ID = ?", String.class, id))
                .isEqualTo("Updated product");
        mockMvc.perform(get("/api/v1/products/{id}", id))
                .andExpect(status().isOk()).andExpect(jsonPath("$.name").value("Updated product"));
        mockMvc.perform(get("/api/v1/products"))
                .andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(1)));
        mockMvc.perform(delete("/api/v1/products/{id}", id))
                .andExpect(status().isNoContent()).andExpect(content().string(""));
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM PRODUCTS", Long.class)).isZero();
        mockMvc.perform(get("/api/v1/products/{id}", id))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Product with " + id + " not found"));
    }

    @Test
    void emptyRepositoryReturnsAnEmptyJsonArray() throws Exception {
        mockMvc.perform(get("/api/v1/products"))
                .andExpect(status().isOk()).andExpect(content().json("[]"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"GET", "PUT", "DELETE"})
    void missingProductReturns404WithAClearMessage(String method) throws Exception {
        mockMvc.perform(request(HttpMethod.valueOf(method), "/api/v1/products/999999")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Missing\"}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Product with 999999 not found"));
        assertThat(repository.count()).isZero();
    }

    @ParameterizedTest
    @ValueSource(strings = {"{}", "{\"name\":\"\"}", "{\"name\":\"   \"}", "{\"name\":null}", "{broken", "null"})
    void invalidCreateDoesNotInsertARow(String body) throws Exception {
        mockMvc.perform(post("/api/v1/products").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.message").isString());
        assertThat(repository.count()).isZero();
    }

    @Test
    void invalidUpdateDoesNotChangeTheExistingProduct() throws Exception {
        Product saved = repository.save(new Product("Keep this name"));
        mockMvc.perform(put("/api/v1/products/{id}", saved.getId())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\" \"}"))
                .andExpect(status().isBadRequest());
        assertThat(repository.findById(saved.getId()).orElseThrow().getName()).isEqualTo("Keep this name");
    }

    @Test
    void oversizedNameIsRejectedBeforeItReachesTheDatabase() throws Exception {
        String body = "{\"name\":\"" + "x".repeat(256) + "\"}";
        mockMvc.perform(post("/api/v1/products").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest());
        assertThat(repository.count()).isZero();
    }

    @Test
    void multipleCreatedProductsReceiveDistinctIdsAndAreListed() throws Exception {
        Product first = repository.save(new Product("Keyboard"));
        Product second = repository.save(new Product("Mouse"));
        assertThat(first.getId()).isNotEqualTo(second.getId());
        mockMvc.perform(get("/api/v1/products"))
                .andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(2)));
    }

    @Test
    void invalidPathIdReturns400() throws Exception {
        mockMvc.perform(get("/api/v1/products/abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Product id must be a whole number"));
    }

    @Test
    void openApiDescribesEveryCrudOperation() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.info.title").value("Products API for Vistula"))
                .andExpect(jsonPath("$.paths['/api/v1/products'].post").exists())
                .andExpect(jsonPath("$.paths['/api/v1/products'].get").exists())
                .andExpect(jsonPath("$.paths['/api/v1/products/{id}'].get").exists())
                .andExpect(jsonPath("$.paths['/api/v1/products/{id}'].put").exists())
                .andExpect(jsonPath("$.paths['/api/v1/products/{id}'].delete").exists());
    }

    @Test
    void swaggerUiStaticPageIsAvailable() throws Exception {
        mockMvc.perform(get("/swagger-ui/index.html"))
                .andExpect(status().isOk()).andExpect(content().contentTypeCompatibleWith(MediaType.TEXT_HTML));
    }
}
