package io.github.ucankucuk.saga.payment.adapter.in.web;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.ucankucuk.saga.payment.TestcontainersConfiguration;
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

/**
 * Acceptance tests for the payment REST API, running against the real application and PostgreSQL. The
 * fake payment gateway approves amounts up to {@code payment.fake-gateway.approval-limit}.
 */
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT, properties = "payment.fake-gateway.approval-limit=1000")
@Import(TestcontainersConfiguration.class)
class PaymentApiTests {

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
    void authorizesAPaymentAndReadsItBack() {
        var orderId = UUID.randomUUID().toString();
        var customerId = UUID.randomUUID().toString();

        var created = authorize(orderId, customerId, "249.90");

        assertThat(created.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        var body = created.getBody();
        assertThat(body)
                .containsEntry("orderId", orderId)
                .containsEntry("customerId", customerId)
                .containsEntry("status", "AUTHORIZED")
                .containsEntry("declineReason", null);
        assertThat(body.get("amount")).isEqualTo(Map.of("amount", "249.90", "currency", "TRY"));
        assertThat((String) body.get("authorizationCode")).startsWith("AUTH-");
        var id = (String) body.get("id");
        assertThat(created.getHeaders().getLocation()).hasPath("/api/payments/" + id);

        var read = http.get().uri("/api/payments/{id}", id).retrieve().toEntity(JSON);
        assertThat(read.getBody()).isEqualTo(body);
    }

    @Test
    void recordsADeclinedPayment() {
        var response = authorize(UUID.randomUUID().toString(), UUID.randomUUID().toString(), "1500.00");

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(response.getBody()).containsEntry("status", "DECLINED").containsEntry("authorizationCode", null);
        assertThat((String) response.getBody().get("declineReason")).isNotBlank();
    }

    @Test
    void authorizingTheSameOrderAgainReturnsTheExistingPayment() {
        var orderId = UUID.randomUUID().toString();
        var customerId = UUID.randomUUID().toString();
        var first = authorize(orderId, customerId, "100.00");

        var again = authorize(orderId, customerId, "100.00");

        assertThat(again.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(again.getBody()).isEqualTo(first.getBody());
    }

    @Test
    void anotherAmountForTheSameOrderIsAConflict() {
        var orderId = UUID.randomUUID().toString();
        var customerId = UUID.randomUUID().toString();
        authorize(orderId, customerId, "100.00");

        var response = authorize(orderId, customerId, "120.00");

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(response.getHeaders().getContentType()).isEqualTo(MediaType.APPLICATION_PROBLEM_JSON);
    }

    @Test
    void findsThePaymentOfAnOrder() {
        var orderId = UUID.randomUUID().toString();
        var id = authorize(orderId, UUID.randomUUID().toString(), "10.00")
                .getBody()
                .get("id");

        var response = http.get()
                .uri("/api/payments?orderId={orderId}", orderId)
                .retrieve()
                .toEntity(new ParameterizedTypeReference<List<Map<String, Object>>>() {});

        assertThat(response.getBody()).extracting(payment -> payment.get("id")).containsExactly(id);
    }

    @Test
    void capturesAndRefundsAPayment() {
        var id = (String)
                authorize(UUID.randomUUID().toString(), UUID.randomUUID().toString(), "10.00")
                        .getBody()
                        .get("id");

        assertThat(action(id, "capture").getBody()).containsEntry("status", "CAPTURED");
        assertThat(action(id, "capture").getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(action(id, "refund").getBody()).containsEntry("status", "REFUNDED");
    }

    @Test
    void cancelsAnAuthorizedPayment() {
        var id = (String)
                authorize(UUID.randomUUID().toString(), UUID.randomUUID().toString(), "10.00")
                        .getBody()
                        .get("id");

        assertThat(action(id, "cancel").getBody()).containsEntry("status", "CANCELLED");
    }

    @Test
    void aTransitionTheStateMachineDoesNotAllowIsAConflict() {
        var id = (String)
                authorize(UUID.randomUUID().toString(), UUID.randomUUID().toString(), "10.00")
                        .getBody()
                        .get("id");

        var response = action(id, "refund");

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(response.getHeaders().getContentType()).isEqualTo(MediaType.APPLICATION_PROBLEM_JSON);
        assertThat(response.getBody()).containsEntry("currentStatus", "AUTHORIZED");
    }

    @Test
    void unknownPaymentIsNotFound() {
        var unknown = UUID.randomUUID().toString();

        assertThat(http.get()
                        .uri("/api/payments/{id}", unknown)
                        .retrieve()
                        .toEntity(JSON)
                        .getStatusCode())
                .isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(action(unknown, "capture").getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void invalidInputIsABadRequest() {
        var customerId = UUID.randomUUID().toString();

        assertThat(authorize("not-a-uuid", customerId, "10.00").getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(authorize(UUID.randomUUID().toString(), customerId, "0").getStatusCode())
                .isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(authorize(UUID.randomUUID().toString(), customerId, "-5").getStatusCode())
                .isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(http.get().uri("/api/payments/x").retrieve().toEntity(JSON).getStatusCode())
                .isEqualTo(HttpStatus.BAD_REQUEST);
    }

    private ResponseEntity<Map<String, Object>> authorize(String orderId, String customerId, String amount) {
        return http.post()
                .uri("/api/payments")
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of(
                        "orderId", orderId,
                        "customerId", customerId,
                        "amount", Map.of("amount", amount, "currency", "TRY")))
                .retrieve()
                .toEntity(JSON);
    }

    private ResponseEntity<Map<String, Object>> action(String paymentId, String action) {
        return http.post()
                .uri("/api/payments/{id}/{action}", paymentId, action)
                .retrieve()
                .toEntity(JSON);
    }
}
