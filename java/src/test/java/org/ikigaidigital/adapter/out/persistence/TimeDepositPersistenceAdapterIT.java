package org.ikigaidigital.adapter.out.persistence;

import org.ikigaidigital.TimeDeposit;
import org.ikigaidigital.domain.TimeDepositDetails;
import org.ikigaidigital.domain.Withdrawal;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;


@DataJpaTest(properties = "spring.flyway.locations=classpath:db/migration")
@Transactional(propagation = Propagation.NOT_SUPPORTED)
@Import({TimeDepositPersistenceAdapter.class, TimeDepositPersistenceMapper.class})
@Testcontainers
class TimeDepositPersistenceAdapterIT {

    @Container
    @ServiceConnection
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:17-alpine");

    @Autowired
    private TimeDepositPersistenceAdapter adapter;

    @Autowired
    private JdbcClient jdbcClient;

    @AfterEach
    void deleteAllRows() {
        jdbcClient.sql("DELETE FROM withdrawals").update();
        jdbcClient.sql("DELETE FROM time_deposits").update();
    }

    @Test
    void theMigrationCreatesTheTwoTablesWithTheirColumns() {
        assertThat(columnsOf("time_deposits")).containsExactlyInAnyOrder("id", "plan_type", "days", "balance");
        assertThat(columnsOf("withdrawals")).containsExactlyInAnyOrder("id", "time_deposit_id", "amount", "date");
    }

    @Test
    @Sql(statements = """
            INSERT INTO time_deposits (id, plan_type, days, balance) VALUES
                (2, 'premium', 46, 1234.56),
                (1, 'basic', 31, 10000.00);
            """)
    void storedDepositsAreReadAsTimeDepositsInIdOrder() {
        assertThat(adapter.findAll())
                .extracting(TimeDeposit::getId, TimeDeposit::getPlanType, TimeDeposit::getBalance, TimeDeposit::getDays)
                .containsExactly(
                        tuple(1, "basic", 10_000.00, 31),
                        tuple(2, "premium", 1_234.56, 46));
    }

    @Test
    @Sql(statements = """
            INSERT INTO time_deposits (id, plan_type, days, balance) VALUES
                (1, 'basic', 31, 6.02),
                (2, 'basic', 45, 1234567.00);
            """)
    void savedBalancesAreStoredRoundedToCents() {
        adapter.saveBalances(List.of(
                new TimeDeposit(1, "basic", 6.029999999999999, 31),
                new TimeDeposit(2, "basic", 1_235_595.81, 45)));

        assertThat(jdbcClient.sql("SELECT balance FROM time_deposits ORDER BY id").query(BigDecimal.class).list())
                .containsExactly(new BigDecimal("6.03"), new BigDecimal("1235595.81"));
    }

    @Test
    @Sql(statements = """
            INSERT INTO time_deposits (id, plan_type, days, balance) VALUES (1, 'basic', 31, 10000.00);
            INSERT INTO withdrawals (id, time_deposit_id, amount, date) VALUES (1, 1, 100.00, '2026-01-15');
            """)
    void savingABalanceLeavesThePlanTheDaysAndTheWithdrawalsAsTheyWere() {
        adapter.saveBalances(List.of(new TimeDeposit(1, "premium", 10_008.33, 99)));

        assertThat(adapter.findAllWithWithdrawals()).containsExactly(
                new TimeDepositDetails(1, "basic", new BigDecimal("10008.33"), 31, List.of(
                        new Withdrawal(1, new BigDecimal("100.00"), LocalDate.of(2026, 1, 15)))));
    }

    @Test
    @Sql(statements = """
            INSERT INTO time_deposits (id, plan_type, days, balance) VALUES
                (2, 'student', 100, 500.00),
                (1, 'basic', 31, 10000.00);
            INSERT INTO withdrawals (id, time_deposit_id, amount, date) VALUES
                (3, 1, 75.00, '2026-02-01'),
                (4, 2, 20.00, '2026-03-05'),
                (2, 1, 50.00, '2026-01-10'),
                (1, 1, 100.00, '2026-02-01');
            """)
    void eachDepositIsListedInIdOrderWithItsOwnWithdrawalsOrderedByDateThenId() {
        assertThat(adapter.findAllWithWithdrawals()).containsExactly(
                new TimeDepositDetails(1, "basic", new BigDecimal("10000.00"), 31, List.of(
                        new Withdrawal(2, new BigDecimal("50.00"), LocalDate.of(2026, 1, 10)),
                        new Withdrawal(1, new BigDecimal("100.00"), LocalDate.of(2026, 2, 1)),
                        new Withdrawal(3, new BigDecimal("75.00"), LocalDate.of(2026, 2, 1)))),
                new TimeDepositDetails(2, "student", new BigDecimal("500.00"), 100, List.of(
                        new Withdrawal(4, new BigDecimal("20.00"), LocalDate.of(2026, 3, 5)))));
    }

    @Test
    @Sql(statements = """
            INSERT INTO time_deposits (id, plan_type, days, balance) VALUES (1, 'basic', 31, 10000.00);
            """)
    void aDepositWithoutWithdrawalsIsListedWithAnEmptyList() {
        assertThat(adapter.findAllWithWithdrawals()).containsExactly(
                new TimeDepositDetails(1, "basic", new BigDecimal("10000.00"), 31, List.of()));
    }

    private List<String> columnsOf(String table) {
        return jdbcClient.sql("SELECT column_name FROM information_schema.columns WHERE table_name = ?")
                .param(table)
                .query(String.class)
                .list();
    }
}
