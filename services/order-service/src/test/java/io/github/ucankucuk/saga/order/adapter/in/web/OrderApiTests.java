package io.github.ucankucuk.saga.order.adapter.in.web;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.ucankucuk.saga.order.FakeGrpcServers;
import io.github.ucankucuk.saga.order.TestcontainersConfiguration;
import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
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
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.web.client.RestClient;

/**
 * Acceptance tests for the order REST API: the real application with PostgreSQL, talking over gRPC to
 * fake catalog and customer services.
 */
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
@Import(TestcontainersConfiguration.class)
class OrderApiTests {

    private static final ParameterizedTypeReference<Map<String, Object>> JSON = new ParameterizedTypeReference<>() {};

    @DynamicPropertySource
    static void grpcTargets(DynamicPropertyRegistry registry) {
        registry.add("spring.grpc.client.channel.catalog.target", FakeGrpcServers::target);
        registry.add("spring.grpc.client.channel.customer.target", FakeGrpcServers::target);
        registry.add("order.clients.catalog.deadline", () -> "1s");
        registry.add("order.clients.customer.deadline", () -> "1s");
    }

    @LocalServerPort
    private int port;

    private RestClient http;
    private String customer;
    private String keyboard;
    private String mouse;

    @BeforeEach
    void setUp() {
        FakeGrpcServers.reset();
        http = RestClient.builder()
                .baseUrl("http://localhost:" + port)
                .defaultStatusHandler(status -> true, (request, response) -> {})
                .build();
        customer = FakeGrpcServers.customer(true);
        keyboard = FakeGrpcServers.product("KB-1", "Keyboard", 129990);
        mouse = FakeGrpcServers.product("MS-1", "Mouse", 25000);
    }

    @AfterEach
    void tearDown() {
        FakeGrpcServers.reset();
    }

    @Test
    void placesAnOrderWithCatalogPricesAndTheCustomersAddress() {
        var response = place(key(), customer, Map.of(keyboard, 1, mouse, 2));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        var body = response.getBody();
        assertThat(body)
                .containsEntry("customerId", customer)
                .containsEntry("status", "PENDING")
                .containsEntry("rejectionReason", null)
                .containsEntry("total", Map.of("amount", "1799.90", "currency", "TRY"));
        assertThat(body.get("shippingAddress"))
                .asInstanceOf(org.assertj.core.api.InstanceOfAssertFactories.MAP)
                .containsEntry("city", "İstanbul");
        assertThat(body.get("lines"))
                .asInstanceOf(org.assertj.core.api.InstanceOfAssertFactories.LIST)
                .contains(Map.of(
                        "productId",
                        keyboard,
                        "sku",
                        "KB-1",
                        "name",
                        "Keyboard",
                        "unitPrice",
                        Map.of("amount", "1299.90", "currency", "TRY"),
                        "quantity",
                        1,
                        "lineTotal",
                        Map.of("amount", "1299.90", "currency", "TRY")));
        var id = (String) body.get("id");
        assertThat(response.getHeaders().getLocation()).hasPath("/api/orders/" + id);
        assertThat(http.get()
                        .uri("/api/orders/{id}", id)
                        .retrieve()
                        .toEntity(JSON)
                        .getBody())
                .isEqualTo(body);
    }

    @Test
    void usesAnotherShippingAddressWhenGiven() {
        var address = Map.of(
                "recipient", "Grace Hopper",
                "street", "Atatürk Blv. 5",
                "city", "Ankara",
                "postalCode", "06100",
                "countryCode", "TR");

        var response = place(
                key(), Map.of("customerId", customer, "lines", lines(Map.of(keyboard, 1)), "shippingAddress", address));

        assertThat(response.getBody()).containsEntry("shippingAddress", address);
    }

    @Test
    void theSameIdempotencyKeyReturnsTheSameOrder() {
        var key = key();
        var first = place(key, customer, Map.of(keyboard, 1));

        var again = place(key, customer, Map.of(keyboard, 1));

        assertThat(again.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(again.getBody()).isEqualTo(first.getBody());
    }

    @Test
    void reusingAKeyForAnotherOrderIsAConflict() {
        var key = key();
        place(key, customer, Map.of(keyboard, 1));

        var response = place(key, customer, Map.of(keyboard, 5));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(response.getHeaders().getContentType()).isEqualTo(MediaType.APPLICATION_PROBLEM_JSON);
    }

    @Test
    void unknownOrBlockedCustomersCannotOrder() {
        var unknown = place(key(), UUID.randomUUID().toString(), Map.of(keyboard, 1));
        var blocked = place(key(), FakeGrpcServers.customer(false), Map.of(keyboard, 1));

        assertThat(unknown.getStatusCode()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(unknown.getBody()).containsEntry("reason", "UNKNOWN_CUSTOMER");
        assertThat(blocked.getStatusCode()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(blocked.getBody()).containsEntry("reason", "CUSTOMER_BLOCKED");
    }

    @Test
    void unknownAndInactiveProductsAreNamed() {
        var unknownProduct = UUID.randomUUID().toString();
        var unknown = place(key(), customer, Map.of(keyboard, 1, unknownProduct, 1));
        FakeGrpcServers.deactivate(mouse);
        var inactive = place(key(), customer, Map.of(mouse, 1));

        assertThat(unknown.getStatusCode()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(unknown.getBody())
                .containsEntry("reason", "UNKNOWN_PRODUCTS")
                .containsEntry("productIds", List.of(unknownProduct));
        assertThat(inactive.getBody())
                .containsEntry("reason", "INACTIVE_PRODUCTS")
                .containsEntry("productIds", List.of(mouse));
    }

    @Test
    void aSlowDependencyFailsFastWithServiceUnavailable() {
        FakeGrpcServers.CATALOG.delay = Duration.ofSeconds(3);

        var started = System.nanoTime();
        var response = place(key(), customer, Map.of(keyboard, 1));
        var took = Duration.ofNanos(System.nanoTime() - started);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
        assertThat(response.getHeaders().getFirst("Retry-After")).isEqualTo("1");
        assertThat(response.getBody()).containsEntry("dependency", "catalog-service");
        assertThat(took).isLessThan(Duration.ofMillis(2500));
    }

    @Test
    void aFailedPlacementCanBeRetriedWithTheSameKey() {
        var key = key();
        FakeGrpcServers.CUSTOMERS.failure = io.grpc.Status.UNAVAILABLE;
        assertThat(place(key, customer, Map.of(keyboard, 1)).getStatusCode()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);

        FakeGrpcServers.reset();

        assertThat(place(key, customer, Map.of(keyboard, 1)).getStatusCode()).isEqualTo(HttpStatus.CREATED);
    }

    @Test
    void findsTheOrdersOfACustomer() {
        var id = place(key(), customer, Map.of(keyboard, 1)).getBody().get("id");

        var response = http.get()
                .uri("/api/orders?customerId={customerId}", customer)
                .retrieve()
                .toEntity(new ParameterizedTypeReference<List<Map<String, Object>>>() {});

        assertThat(response.getBody()).extracting(order -> order.get("id")).containsExactly(id);
    }

    @Test
    void recordsTheOutcomeOfTheSaga() {
        var confirmed =
                (String) place(key(), customer, Map.of(keyboard, 1)).getBody().get("id");
        var rejected =
                (String) place(key(), customer, Map.of(keyboard, 1)).getBody().get("id");

        assertThat(post("/api/orders/{id}/confirm", confirmed, null).getBody()).containsEntry("status", "CONFIRMED");
        assertThat(post("/api/orders/{id}/reject", rejected, Map.of("reason", "out of stock"))
                        .getBody())
                .containsEntry("status", "REJECTED")
                .containsEntry("rejectionReason", "out of stock");

        var tooLate = post("/api/orders/{id}/reject", confirmed, Map.of("reason", "too late"));
        assertThat(tooLate.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(tooLate.getBody()).containsEntry("currentStatus", "CONFIRMED");
    }

    @Test
    void invalidRequestsAreBadRequests() {
        var noKey = http.post()
                .uri("/api/orders")
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("customerId", customer, "lines", lines(Map.of(keyboard, 1))))
                .retrieve()
                .toEntity(JSON);
        var duplicateLine = new HashMap<String, Object>();
        duplicateLine.put("customerId", customer);
        duplicateLine.put(
                "lines",
                List.of(Map.of("productId", keyboard, "quantity", 1), Map.of("productId", keyboard, "quantity", 2)));

        assertThat(noKey.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(place(key(), customer, Map.of(keyboard, 0)).getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(place(key(), customer, Map.of()).getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(place(key(), "not-a-uuid", Map.of(keyboard, 1)).getStatusCode())
                .isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(place(key(), duplicateLine).getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(http.get()
                        .uri("/api/orders/{id}", UUID.randomUUID())
                        .retrieve()
                        .toEntity(JSON)
                        .getStatusCode())
                .isEqualTo(HttpStatus.NOT_FOUND);
    }

    private static String key() {
        return "checkout-" + UUID.randomUUID();
    }

    private static List<Map<String, Object>> lines(Map<String, Integer> quantities) {
        return quantities.entrySet().stream()
                .map(e -> Map.<String, Object>of("productId", e.getKey(), "quantity", e.getValue()))
                .toList();
    }

    private ResponseEntity<Map<String, Object>> place(String key, String customerId, Map<String, Integer> quantities) {
        return place(key, Map.of("customerId", customerId, "lines", lines(quantities)));
    }

    private ResponseEntity<Map<String, Object>> place(String key, Map<String, Object> body) {
        return http.post()
                .uri("/api/orders")
                .header("Idempotency-Key", key)
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .toEntity(JSON);
    }

    private ResponseEntity<Map<String, Object>> post(String uri, String id, Object body) {
        var request = http.post().uri(uri, id);
        if (body != null) {
            request.contentType(MediaType.APPLICATION_JSON).body(body);
        }
        return request.retrieve().toEntity(JSON);
    }
}
