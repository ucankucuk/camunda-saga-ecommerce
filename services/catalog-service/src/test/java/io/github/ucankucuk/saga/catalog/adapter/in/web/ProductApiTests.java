package io.github.ucankucuk.saga.catalog.adapter.in.web;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.ucankucuk.saga.catalog.TestcontainersConfiguration;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.client.RestClient;

/** Acceptance tests for the product REST API, running against the real application and PostgreSQL. */
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
@Import(TestcontainersConfiguration.class)
class ProductApiTests {

    private static final ParameterizedTypeReference<Map<String, Object>> JSON = new ParameterizedTypeReference<>() {};

    @LocalServerPort
    private int port;

    private RestClient http;

    @BeforeEach
    void setUp() {
        http = RestClient.builder()
                .baseUrl("http://localhost:" + port)
                .defaultStatusHandler(status -> true, (request, response) -> {})
                .build();
    }

    @Test
    void createsAProductAndReadsItBack() {
        var created = create(uniqueSku(), "Red T-Shirt", "19.99", "EUR");

        assertThat(created.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        var body = created.getBody();
        assertThat(body).containsEntry("name", "Red T-Shirt").containsEntry("active", true);
        assertThat(body.get("price")).isEqualTo(Map.of("amount", "19.99", "currency", "EUR"));
        var id = (String) body.get("id");
        assertThat(created.getHeaders().getLocation()).hasPath("/api/products/" + id);

        var read = http.get().uri("/api/products/{id}", id).retrieve().toEntity(JSON);

        assertThat(read.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(read.getBody()).isEqualTo(body);
    }

    @Test
    void returnsOnlyExistingProductsWhenSearchingByIds() {
        var first =
                (String) create(uniqueSku(), "First", "1.00", "EUR").getBody().get("id");
        var second =
                (String) create(uniqueSku(), "Second", "2.00", "EUR").getBody().get("id");
        var unknown = UUID.randomUUID().toString();

        var response = http.get()
                .uri("/api/products?ids={a},{b},{c}", first, second, unknown)
                .retrieve()
                .toEntity(new ParameterizedTypeReference<List<Map<String, Object>>>() {});

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody())
                .extracting(product -> product.get("id"))
                .containsExactlyInAnyOrder(first, second);
    }

    @Test
    void unknownProductIsNotFoundAsProblemDetail() {
        var response = http.get()
                .uri("/api/products/{id}", UUID.randomUUID())
                .retrieve()
                .toEntity(JSON);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(response.getHeaders().getContentType()).isEqualTo(MediaType.APPLICATION_PROBLEM_JSON);
        assertThat(response.getBody()).containsEntry("status", 404).containsKey("detail");
    }

    @Test
    void duplicateSkuIsAConflict() {
        var sku = uniqueSku();
        create(sku, "Original", "5.00", "EUR");

        var response = create(sku, "Copy", "5.00", "EUR");

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(response.getHeaders().getContentType()).isEqualTo(MediaType.APPLICATION_PROBLEM_JSON);
    }

    @Test
    void invalidInputIsABadRequest() {
        assertThat(create("lower-case", "Name", "5.00", "EUR").getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(create(uniqueSku(), "", "5.00", "EUR").getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(create(uniqueSku(), "Name", "-1", "EUR").getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(create(uniqueSku(), "Name", "1.999", "EUR").getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(create(uniqueSku(), "Name", "5.00", "euro").getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    private ResponseEntity<Map<String, Object>> create(String sku, String name, String amount, String currency) {
        return http.post()
                .uri("/api/products")
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("sku", sku, "name", name, "price", Map.of("amount", amount, "currency", currency)))
                .retrieve()
                .toEntity(JSON);
    }

    private static String uniqueSku() {
        return "SKU-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    }
}
