package io.github.ucankucuk.saga.inventory.adapter.in.web;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.ucankucuk.saga.inventory.TestcontainersConfiguration;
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

/** Acceptance tests for the stock REST API, running against the real application and PostgreSQL. */
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
@Import(TestcontainersConfiguration.class)
class StockItemApiTests {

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
    void registersAStockItemAndReadsItBack() {
        var productId = UUID.randomUUID().toString();

        var created = register(productId, 10);

        assertThat(created.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(created.getHeaders().getLocation()).hasPath("/api/stock-items/" + productId);
        assertThat(created.getBody())
                .containsEntry("productId", productId)
                .containsEntry("quantityOnHand", 10)
                .containsEntry("reservedQuantity", 0)
                .containsEntry("availableQuantity", 10)
                .containsEntry("reservations", List.of());

        var read = get(productId);

        assertThat(read.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(read.getBody()).isEqualTo(created.getBody());
    }

    @Test
    void registeringTheSameProductTwiceIsAConflict() {
        var productId = UUID.randomUUID().toString();
        register(productId, 1);

        var response = register(productId, 1);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(response.getHeaders().getContentType()).isEqualTo(MediaType.APPLICATION_PROBLEM_JSON);
    }

    @Test
    void receivesGoods() {
        var productId = UUID.randomUUID().toString();
        register(productId, 10);

        var response = http.post()
                .uri("/api/stock-items/{id}/receipts", productId)
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("quantity", 5))
                .retrieve()
                .toEntity(JSON);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).containsEntry("quantityOnHand", 15);
    }

    @Test
    void reservesAndReleasesStockForAnOrder() {
        var productId = UUID.randomUUID().toString();
        var orderId = UUID.randomUUID().toString();
        register(productId, 10);

        var reserved = reserve(productId, orderId, 4);

        assertThat(reserved.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(reserved.getBody())
                .containsEntry("reservedQuantity", 4)
                .containsEntry("availableQuantity", 6)
                .containsEntry("reservations", List.of(Map.of("orderId", orderId, "quantity", 4)));

        var released = release(productId, orderId);

        assertThat(released.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
        assertThat(get(productId).getBody()).containsEntry("availableQuantity", 10);
    }

    @Test
    void reservationAndReleaseCanBeRepeatedSafely() {
        var productId = UUID.randomUUID().toString();
        var orderId = UUID.randomUUID().toString();
        register(productId, 10);

        reserve(productId, orderId, 4);
        var again = reserve(productId, orderId, 4);

        assertThat(again.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(again.getBody()).containsEntry("reservedQuantity", 4);

        release(productId, orderId);
        assertThat(release(productId, orderId).getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
    }

    @Test
    void insufficientStockIsAConflict() {
        var productId = UUID.randomUUID().toString();
        register(productId, 3);

        var response = reserve(productId, UUID.randomUUID().toString(), 4);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(response.getHeaders().getContentType()).isEqualTo(MediaType.APPLICATION_PROBLEM_JSON);
        assertThat(response.getBody()).containsEntry("availableQuantity", 3).containsEntry("requestedQuantity", 4);
    }

    @Test
    void changingTheQuantityOfAnExistingReservationIsAConflict() {
        var productId = UUID.randomUUID().toString();
        var orderId = UUID.randomUUID().toString();
        register(productId, 10);
        reserve(productId, orderId, 4);

        assertThat(reserve(productId, orderId, 5).getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
    }

    @Test
    void unknownStockItemIsNotFound() {
        var unknown = UUID.randomUUID().toString();

        var response = get(unknown);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(response.getHeaders().getContentType()).isEqualTo(MediaType.APPLICATION_PROBLEM_JSON);
        assertThat(reserve(unknown, UUID.randomUUID().toString(), 1).getStatusCode())
                .isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void invalidInputIsABadRequest() {
        var productId = UUID.randomUUID().toString();
        register(productId, 10);

        assertThat(register(UUID.randomUUID().toString(), -1).getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(register("not-a-uuid", 1).getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(reserve(productId, UUID.randomUUID().toString(), 0).getStatusCode())
                .isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(reserve(productId, "not-a-uuid", 1).getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(get("not-a-uuid").getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    private ResponseEntity<Map<String, Object>> register(String productId, int quantity) {
        return http.post()
                .uri("/api/stock-items")
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("productId", productId, "quantity", quantity))
                .retrieve()
                .toEntity(JSON);
    }

    private ResponseEntity<Map<String, Object>> get(String productId) {
        return http.get().uri("/api/stock-items/{id}", productId).retrieve().toEntity(JSON);
    }

    private ResponseEntity<Map<String, Object>> reserve(String productId, String orderId, int quantity) {
        return http.put()
                .uri("/api/stock-items/{id}/reservations/{orderId}", productId, orderId)
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("quantity", quantity))
                .retrieve()
                .toEntity(JSON);
    }

    private ResponseEntity<Map<String, Object>> release(String productId, String orderId) {
        return http.delete()
                .uri("/api/stock-items/{id}/reservations/{orderId}", productId, orderId)
                .retrieve()
                .toEntity(JSON);
    }
}
