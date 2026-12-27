package io.github.ucankucuk.saga.shipping.adapter.in.web;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.ucankucuk.saga.shipping.TestcontainersConfiguration;
import java.util.HashMap;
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

/** Acceptance tests for the shipment REST API, running against the real application and PostgreSQL. */
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
@Import(TestcontainersConfiguration.class)
class ShipmentApiTests {

    private static final ParameterizedTypeReference<Map<String, Object>> JSON = new ParameterizedTypeReference<>() {};

    private static final Map<String, Object> ADDRESS = Map.of(
            "recipient", "Ada Lovelace",
            "street", "Bağdat Cd. 1",
            "city", "İstanbul",
            "postalCode", "34710",
            "countryCode", "TR");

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
    void createsAShipmentAndReadsItBack() {
        var orderId = UUID.randomUUID().toString();

        var created = create(orderId, ADDRESS);

        assertThat(created.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        var body = created.getBody();
        assertThat(body)
                .containsEntry("orderId", orderId)
                .containsEntry("address", ADDRESS)
                .containsEntry("status", "CREATED")
                .containsEntry("trackingNumber", null);
        var id = (String) body.get("id");
        assertThat(created.getHeaders().getLocation()).hasPath("/api/shipments/" + id);

        assertThat(http.get()
                        .uri("/api/shipments/{id}", id)
                        .retrieve()
                        .toEntity(JSON)
                        .getBody())
                .isEqualTo(body);
    }

    @Test
    void creatingTheSameShipmentAgainReturnsTheExistingOne() {
        var orderId = UUID.randomUUID().toString();
        var first = create(orderId, ADDRESS);

        var again = create(orderId, ADDRESS);

        assertThat(again.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(again.getBody()).isEqualTo(first.getBody());
    }

    @Test
    void anotherAddressForTheSameOrderIsAConflict() {
        var orderId = UUID.randomUUID().toString();
        create(orderId, ADDRESS);
        var other = new HashMap<>(ADDRESS);
        other.put("city", "Ankara");

        var response = create(orderId, other);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(response.getHeaders().getContentType()).isEqualTo(MediaType.APPLICATION_PROBLEM_JSON);
    }

    @Test
    void findsTheShipmentOfAnOrder() {
        var orderId = UUID.randomUUID().toString();
        var id = create(orderId, ADDRESS).getBody().get("id");

        var response = http.get()
                .uri("/api/shipments?orderId={orderId}", orderId)
                .retrieve()
                .toEntity(new ParameterizedTypeReference<List<Map<String, Object>>>() {});

        assertThat(response.getBody())
                .extracting(shipment -> shipment.get("id"))
                .containsExactly(id);
    }

    @Test
    void dispatchesAndDeliversAShipment() {
        var id =
                (String) create(UUID.randomUUID().toString(), ADDRESS).getBody().get("id");

        var dispatched = action(id, "dispatch");
        assertThat(dispatched.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(dispatched.getBody()).containsEntry("status", "DISPATCHED");
        var tracking = (String) dispatched.getBody().get("trackingNumber");
        assertThat(tracking).startsWith("SAGA-");

        assertThat(action(id, "dispatch").getBody()).containsEntry("trackingNumber", tracking);
        assertThat(action(id, "deliver").getBody()).containsEntry("status", "DELIVERED");
    }

    @Test
    void cancelsAShipmentThatIsNotDispatchedYet() {
        var id =
                (String) create(UUID.randomUUID().toString(), ADDRESS).getBody().get("id");

        assertThat(action(id, "cancel").getBody()).containsEntry("status", "CANCELLED");
    }

    @Test
    void aDispatchedShipmentCannotBeCancelled() {
        var id =
                (String) create(UUID.randomUUID().toString(), ADDRESS).getBody().get("id");
        action(id, "dispatch");

        var response = action(id, "cancel");

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(response.getHeaders().getContentType()).isEqualTo(MediaType.APPLICATION_PROBLEM_JSON);
        assertThat(response.getBody()).containsEntry("currentStatus", "DISPATCHED");
    }

    @Test
    void unknownShipmentIsNotFound() {
        var unknown = UUID.randomUUID().toString();

        assertThat(http.get()
                        .uri("/api/shipments/{id}", unknown)
                        .retrieve()
                        .toEntity(JSON)
                        .getStatusCode())
                .isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(action(unknown, "dispatch").getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void invalidInputIsABadRequest() {
        var badCountry = new HashMap<>(ADDRESS);
        badCountry.put("countryCode", "XX");
        var noCity = new HashMap<>(ADDRESS);
        noCity.remove("city");

        assertThat(create("not-a-uuid", ADDRESS).getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(create(UUID.randomUUID().toString(), badCountry).getStatusCode())
                .isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(create(UUID.randomUUID().toString(), noCity).getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    private ResponseEntity<Map<String, Object>> create(String orderId, Map<String, Object> address) {
        return http.post()
                .uri("/api/shipments")
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("orderId", orderId, "address", address))
                .retrieve()
                .toEntity(JSON);
    }

    private ResponseEntity<Map<String, Object>> action(String shipmentId, String action) {
        return http.post()
                .uri("/api/shipments/{id}/{action}", shipmentId, action)
                .retrieve()
                .toEntity(JSON);
    }
}
