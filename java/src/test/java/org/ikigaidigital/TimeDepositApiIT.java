package org.ikigaidigital;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureRestTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.servlet.client.RestTestClient;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT, properties = "spring.flyway.locations=classpath:db/migration")
@AutoConfigureRestTestClient
@Testcontainers
class TimeDepositApiIT {

    private static final String ONE_DEPOSIT_PER_PLAN = """
            INSERT INTO time_deposits (id, plan_type, days, balance) VALUES
                (1, 'basic', 31, 10000.00),
                (2, 'premium', 45, 10000.00),
                (3, 'student', 366, 10000.00);
            """;

    @Container
    @ServiceConnection
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:17-alpine");

    @Autowired
    private RestTestClient restTestClient;

    @Autowired
    private JdbcClient jdbcClient;

    @AfterEach
    void deleteAllRows() {
        jdbcClient.sql("DELETE FROM withdrawals").update();
        jdbcClient.sql("DELETE FROM time_deposits").update();
    }

    @Test
    @Sql(statements = """
            INSERT INTO time_deposits (id, plan_type, days, balance) VALUES
                (2, 'student', 100, 500.00),
                (1, 'basic', 31, 10000.00);
            INSERT INTO withdrawals (id, time_deposit_id, amount, date) VALUES
                (1, 1, 100.00, '2026-02-01'),
                (2, 1, 50.00, '2026-01-10');
            """)
    void everyDepositIsListedInIdOrderWithItsFiveFieldsAndItsWithdrawals() {
        restTestClient.get().uri("/time-deposits").exchange()
                .expectStatus().isOk()
                .expectBody().json("""
                        [
                          {
                            "id": 1, "planType": "basic", "balance": 10000.00, "days": 31,
                            "withdrawals": [
                              {"id": 2, "amount": 50.00, "date": "2026-01-10"},
                              {"id": 1, "amount": 100.00, "date": "2026-02-01"}
                            ]
                          },
                          {"id": 2, "planType": "student", "balance": 500.00, "days": 100, "withdrawals": []}
                        ]
                        """, JsonCompareMode.STRICT);
    }

    @Test
    @Sql(statements = """
            INSERT INTO time_deposits (id, plan_type, days, balance) VALUES (1, 'basic', 30, 12345678901234567.89);
            """)
    void aBalanceWithMoreDigitsThanADoubleHoldsIsListedExactly() {
        restTestClient.get().uri("/time-deposits").exchange()
                .expectStatus().isOk()
                .expectBody(String.class)
                .value(body -> assertThat(body).contains("\"balance\":12345678901234567.89"));
    }

    @Test
    @Sql(statements = ONE_DEPOSIT_PER_PLAN)
    void aBalanceUpdateAddsOneMonthOfInterestToTheDepositsThatEarnIt() {
        restTestClient.post().uri("/time-deposits/balance-updates").exchange()
                .expectStatus().isNoContent();

        restTestClient.get().uri("/time-deposits").exchange()
                .expectStatus().isOk()
                .expectBody().json("""
                        [
                          {"id": 1, "planType": "basic", "balance": 10008.33, "days": 31, "withdrawals": []},
                          {"id": 2, "planType": "premium", "balance": 10000.00, "days": 45, "withdrawals": []},
                          {"id": 3, "planType": "student", "balance": 10000.00, "days": 366, "withdrawals": []}
                        ]
                        """, JsonCompareMode.STRICT);
    }

    @Test
    @Sql(statements = ONE_DEPOSIT_PER_PLAN)
    void aSecondBalanceUpdateAddsAnotherMonthOfInterestToTheStoredBalance() {
        restTestClient.post().uri("/time-deposits/balance-updates").exchange()
                .expectStatus().isNoContent();
        restTestClient.post().uri("/time-deposits/balance-updates").exchange()
                .expectStatus().isNoContent();

        restTestClient.get().uri("/time-deposits").exchange()
                .expectStatus().isOk()
                .expectBody().json("""
                        [
                          {"id": 1, "planType": "basic", "balance": 10016.67, "days": 31, "withdrawals": []},
                          {"id": 2, "planType": "premium", "balance": 10000.00, "days": 45, "withdrawals": []},
                          {"id": 3, "planType": "student", "balance": 10000.00, "days": 366, "withdrawals": []}
                        ]
                        """, JsonCompareMode.STRICT);
    }

    @Test
    @Sql(statements = """
            INSERT INTO time_deposits (id, plan_type, days, balance) VALUES
                (1, 'basic', 31, 10000.00),
                (2, 'basic', 31, 99999999999999999.99);
            """)
    void aBalanceUpdateThatFailsForOneDepositChangesNoBalance() {
        restTestClient.post().uri("/time-deposits/balance-updates").exchange()
                .expectStatus().is5xxServerError();

        assertThat(jdbcClient.sql("SELECT balance FROM time_deposits ORDER BY id").query(BigDecimal.class).list())
                .containsExactly(new BigDecimal("10000.00"), new BigDecimal("99999999999999999.99"));
    }
}
