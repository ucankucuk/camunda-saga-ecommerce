package io.github.ucankucuk.saga.customer.adapter.in.web;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.ucankucuk.saga.customer.TestcontainersConfiguration;
import java.util.HashMap;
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

/** Acceptance tests for the customer REST API, running against the real application and PostgreSQL. */
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
@Import(TestcontainersConfiguration.class)
class CustomerApiTests {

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
    void registersACustomerAndReadsItBack() {
        var email = uniqueEmail();

        var created = register(request(email));

        assertThat(created.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        var body = created.getBody();
        assertThat(body)
                .containsEntry("fullName", "Ada Lovelace")
                .containsEntry("email", email)
                .containsEntry("status", "ACTIVE")
                .containsEntry("shippingAddress", ADDRESS);
        assertThat(body.get("creditLimit")).isEqualTo(Map.of("amount", "5000.00", "currency", "TRY"));
        var id = (String) body.get("id");
        assertThat(created.getHeaders().getLocation()).hasPath("/api/customers/" + id);

        var read = http.get().uri("/api/customers/{id}", id).retrieve().toEntity(JSON);

        assertThat(read.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(read.getBody()).isEqualTo(body);
    }

    @Test
    void storesTheEmailInLowerCase() {
        var email = uniqueEmail();

        var created = register(request(email.toUpperCase()));

        assertThat(created.getBody()).containsEntry("email", email);
    }

    @Test
    void blocksAndUnblocksACustomer() {
        var id = (String) register(request(uniqueEmail())).getBody().get("id");

        var blocked =
                http.post().uri("/api/customers/{id}/block", id).retrieve().toEntity(JSON);
        assertThat(blocked.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(blocked.getBody()).containsEntry("status", "BLOCKED");

        var unblocked =
                http.post().uri("/api/customers/{id}/unblock", id).retrieve().toEntity(JSON);
        assertThat(unblocked.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(unblocked.getBody()).containsEntry("status", "ACTIVE");
    }

    @Test
    void unknownCustomerIsNotFoundAsProblemDetail() {
        var get = http.get()
                .uri("/api/customers/{id}", UUID.randomUUID())
                .retrieve()
                .toEntity(JSON);
        var block = http.post()
                .uri("/api/customers/{id}/block", UUID.randomUUID())
                .retrieve()
                .toEntity(JSON);

        assertThat(get.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(get.getHeaders().getContentType()).isEqualTo(MediaType.APPLICATION_PROBLEM_JSON);
        assertThat(get.getBody()).containsEntry("status", 404).containsKey("detail");
        assertThat(block.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void duplicateEmailIsAConflict() {
        var email = uniqueEmail();
        register(request(email));

        var response = register(request(email.toUpperCase()));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(response.getHeaders().getContentType()).isEqualTo(MediaType.APPLICATION_PROBLEM_JSON);
    }

    @Test
    void invalidInputIsABadRequest() {
        var noEmail = request(uniqueEmail());
        noEmail.remove("email");
        var badEmail = request("not-an-email");
        var badCountry = request(uniqueEmail());
        var unknownCountry = new HashMap<>(ADDRESS);
        unknownCountry.put("countryCode", "XX");
        badCountry.put("shippingAddress", unknownCountry);
        var negativeLimit = request(uniqueEmail());
        negativeLimit.put("creditLimit", Map.of("amount", "-1", "currency", "TRY"));

        assertThat(register(noEmail).getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(register(badEmail).getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(register(badCountry).getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(register(negativeLimit).getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(http.get()
                        .uri("/api/customers/not-a-uuid")
                        .retrieve()
                        .toEntity(JSON)
                        .getStatusCode())
                .isEqualTo(HttpStatus.BAD_REQUEST);
    }

    private ResponseEntity<Map<String, Object>> register(Map<String, Object> request) {
        return http.post()
                .uri("/api/customers")
                .contentType(MediaType.APPLICATION_JSON)
                .body(request)
                .retrieve()
                .toEntity(JSON);
    }

    private static Map<String, Object> request(String email) {
        var request = new HashMap<String, Object>();
        request.put("fullName", "Ada Lovelace");
        request.put("email", email);
        request.put("shippingAddress", ADDRESS);
        request.put("creditLimit", Map.of("amount", "5000", "currency", "TRY"));
        return request;
    }

    private static String uniqueEmail() {
        return "user-" + UUID.randomUUID() + "@example.com";
    }
}
