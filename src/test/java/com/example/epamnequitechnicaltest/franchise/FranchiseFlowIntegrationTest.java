package com.example.epamnequitechnicaltest.franchise;

import com.example.epamnequitechnicaltest.EpamNequiTechnicalTestApplication;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webtestclient.autoconfigure.AutoConfigureWebTestClient;
import org.springframework.http.MediaType;
import org.springframework.test.web.reactive.server.EntityExchangeResult;
import org.springframework.test.web.reactive.server.WebTestClient;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * End-to-end integration test of the full franchise lifecycle over real HTTP:
 * boots the whole application on a random port against the in-memory H2
 * datasource (the test {@code application.yaml} plus the {@code schema-h2.sql}
 * initializer registered by component scan), and drives the franchise ->
 * branch -> product flow through the public REST API with a bound
 * {@link WebTestClient}. Boot 4's {@code @AutoConfigureWebTestClient} binds
 * the client to the running server when the context uses a real port.
 * <p>
 * Every identifier is captured from the creation response: the test never
 * assumes id values, so it keeps working no matter how the identity columns
 * evolve. One ordered {@code @Test} walks the lifecycle because the steps are
 * causally chained (a branch needs the franchise id, a product needs the
 * branch id, the top-stock report needs the products); splitting it would
 * require either fixed ids or per-step fixtures.
 */
@SpringBootTest(
        classes = EpamNequiTechnicalTestApplication.class,
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureWebTestClient
class FranchiseFlowIntegrationTest {

    private static final String FRANCHISES = "/api/v1/franchises";
    private static final String BRANCHES = "/api/v1/branches";
    private static final String PRODUCTS = "/api/v1/products";

    @Autowired
    private WebTestClient webTestClient;

    @Test
    @DisplayName("A valid request sequence completes the full franchise lifecycle end to end")
    void shouldCompleteTheFullFranchiseLifecycleWhenRequestsAreValid() {
        // 1. Create the franchise; capture its generated id.
        long franchiseId = extractId(createFranchise("Main Franchise"));

        // 2. Create two branches under the franchise.
        long branch1Id = extractId(createBranch(franchiseId, "Branch North"));
        long branch2Id = extractId(createBranch(franchiseId, "Branch South"));

        // 3. Create products in both branches with different stock levels.
        long product1Id = extractId(createProduct(branch1Id, "Product A", 10L));
        long product2Id = extractId(createProduct(branch1Id, "Product B", 50L));
        long product3Id = extractId(createProduct(branch2Id, "Product C", 30L));

        // 4. PUT a new stock value and assert it took effect.
        webTestClient.put().uri(PRODUCTS + "/{id}/stock", product2Id)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("stock", 75))
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.id").isEqualTo(product2Id)
                .jsonPath("$.stock").isEqualTo(75);

        // 5. The franchise listing contains the created franchise.
        webTestClient.get().uri(FRANCHISES)
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$[?(@.id == %d)]".formatted(franchiseId)).exists()
                .jsonPath("$[?(@.id == %d)].name".formatted(franchiseId))
                .isEqualTo(List.of("Main Franchise"));

        // 6. Branch listing filtered by franchise returns exactly the two branches.
        webTestClient.get().uri(BRANCHES + "?franchiseId={id}", franchiseId)
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.length()").isEqualTo(2)
                .jsonPath("$[?(@.id == %d)]".formatted(branch1Id)).exists()
                .jsonPath("$[?(@.id == %d)]".formatted(branch2Id)).exists();

        // 7. Product listing filtered by branch returns that branch's products.
        webTestClient.get().uri(PRODUCTS + "?branchId={id}", branch1Id)
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.length()").isEqualTo(2)
                .jsonPath("$[?(@.id == %d)]".formatted(product1Id)).exists()
                .jsonPath("$[?(@.id == %d)]".formatted(product2Id)).exists();

        // 8. branchId AND franchiseId is an intersection: the same products come back.
        webTestClient.get().uri(PRODUCTS + "?branchId={branchId}&franchiseId={franchiseId}",
                        branch1Id, franchiseId)
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.length()").isEqualTo(2)
                .jsonPath("$[?(@.id == %d)]".formatted(product1Id)).exists()
                .jsonPath("$[?(@.id == %d)]".formatted(product2Id)).exists();

        // 9. Top-stock report: one row per branch with products, each the
        // highest-stock product of that branch (branch 1 -> Product B at 75
        // after the stock update in step 4; branch 2 -> Product C at 30).
        webTestClient.get().uri(FRANCHISES + "/{id}/top-stock-products", franchiseId)
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.length()").isEqualTo(2)
                .jsonPath("$[?(@.branchId == %d)].branchName".formatted(branch1Id))
                .isEqualTo(List.of("Branch North"))
                .jsonPath("$[?(@.branchId == %d)].productId".formatted(branch1Id))
                .isEqualTo(List.of((int) product2Id))
                .jsonPath("$[?(@.branchId == %d)].productName".formatted(branch1Id))
                .isEqualTo(List.of("Product B"))
                .jsonPath("$[?(@.branchId == %d)].stock".formatted(branch1Id))
                .isEqualTo(List.of(75))
                .jsonPath("$[?(@.branchId == %d)].branchName".formatted(branch2Id))
                .isEqualTo(List.of("Branch South"))
                .jsonPath("$[?(@.branchId == %d)].productId".formatted(branch2Id))
                .isEqualTo(List.of((int) product3Id))
                .jsonPath("$[?(@.branchId == %d)].productName".formatted(branch2Id))
                .isEqualTo(List.of("Product C"))
                .jsonPath("$[?(@.branchId == %d)].stock".formatted(branch2Id))
                .isEqualTo(List.of(30));

        // 10. Renames: the new names stick and the stock is untouched.
        webTestClient.put().uri(FRANCHISES + "/{id}", franchiseId)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("name", "Renamed Franchise"))
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.id").isEqualTo(franchiseId)
                .jsonPath("$.name").isEqualTo("Renamed Franchise");

        webTestClient.put().uri(BRANCHES + "/{id}", branch1Id)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("name", "Renamed Branch"))
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.id").isEqualTo(branch1Id)
                .jsonPath("$.name").isEqualTo("Renamed Branch");

        webTestClient.put().uri(PRODUCTS + "/{id}", product1Id)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("name", "Renamed Product"))
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.id").isEqualTo(product1Id)
                .jsonPath("$.name").isEqualTo("Renamed Product")
                .jsonPath("$.stock").isEqualTo(10);

        // 11. Delete a product: 204 and it no longer appears in the listings.
        webTestClient.delete().uri(PRODUCTS + "/{id}", product3Id)
                .exchange()
                .expectStatus().isNoContent();

        webTestClient.get().uri(PRODUCTS + "?branchId={id}", branch2Id)
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.length()").isEqualTo(0);
    }

    private EntityExchangeResult<byte[]> createFranchise(String name) {
        return webTestClient.post().uri(FRANCHISES)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("name", name))
                .exchange()
                .expectStatus().isCreated()
                .expectHeader().contentTypeCompatibleWith(MediaType.APPLICATION_JSON)
                .expectBody()
                .jsonPath("$.name").isEqualTo(name)
                .returnResult();
    }

    private EntityExchangeResult<byte[]> createBranch(long franchiseId, String name) {
        return webTestClient.post().uri(BRANCHES)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("franchiseId", franchiseId, "name", name))
                .exchange()
                .expectStatus().isCreated()
                .expectBody()
                .jsonPath("$.franchiseId").isEqualTo(franchiseId)
                .jsonPath("$.name").isEqualTo(name)
                .returnResult();
    }

    private EntityExchangeResult<byte[]> createProduct(long branchId, String name, long stock) {
        return webTestClient.post().uri(PRODUCTS)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("branchId", branchId, "name", name, "stock", stock))
                .exchange()
                .expectStatus().isCreated()
                .expectBody()
                .jsonPath("$.branchId").isEqualTo(branchId)
                .jsonPath("$.name").isEqualTo(name)
                .jsonPath("$.stock").isEqualTo(stock)
                .returnResult();
    }

    /**
     * Reads the generated {@code id} out of a creation response body and
     * asserts it is present and positive, so a parse failure can never be
     * mistaken for a passing step.
     */
    private long extractId(EntityExchangeResult<byte[]> creationResult) {
        String json = new String(creationResult.getResponseBody(), StandardCharsets.UTF_8);
        String marker = "\"id\":";
        int start = json.indexOf(marker);
        assertThat(start)
                .as("Creation response must carry an id: %s", json)
                .isNotNegative();
        int from = start + marker.length();
        int end = from;
        while (end < json.length() && Character.isDigit(json.charAt(end))) {
            end++;
        }
        long id = Long.parseLong(json.substring(from, end));
        assertThat(id).isPositive();
        return id;
    }
}