package org.ikigaidigital;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureRestTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.servlet.client.RestTestClient;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.util.List;

@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
@AutoConfigureRestTestClient
@Testcontainers
class DemoDataIT {

    @Container
    @ServiceConnection
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:17-alpine");

    @Autowired
    private RestTestClient restTestClient;

    // One test, because the update changes the demo data: first the fresh rows, then the same rows after one update.
    @Test
    void aFreshDatabaseHoldsTheDemoDepositsAndOneBalanceUpdateShowsEveryPlanRule() {
        restTestClient.get().uri("/time-deposits").exchange()
                .expectStatus().isOk()
                .expectBody().json("""
                        [
                          {"id": 1, "planType": "basic", "balance": 10000.00, "days": 30, "withdrawals": []},
                          {"id": 2, "planType": "basic", "balance": 10000.00, "days": 31, "withdrawals": [
                            {"id": 1, "amount": 100.00, "date": "2026-01-15"},
                            {"id": 2, "amount": 250.00, "date": "2026-02-10"}
                          ]},
                          {"id": 3, "planType": "student", "balance": 10000.00, "days": 365, "withdrawals": []},
                          {"id": 4, "planType": "student", "balance": 10000.00, "days": 366, "withdrawals": []},
                          {"id": 5, "planType": "premium", "balance": 10000.00, "days": 45, "withdrawals": []},
                          {"id": 6, "planType": "premium", "balance": 10000.00, "days": 46, "withdrawals": [
                            {"id": 3, "amount": 500.00, "date": "2026-03-01"}
                          ]}
                        ]
                        """, JsonCompareMode.STRICT);

        restTestClient.post().uri("/time-deposits/balance-updates").exchange()
                .expectStatus().isNoContent();

        restTestClient.get().uri("/time-deposits").exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$[*].balance").isEqualTo(List.of(10000.00, 10008.33, 10025.00, 10000.00, 10000.00, 10041.67));
    }
}
