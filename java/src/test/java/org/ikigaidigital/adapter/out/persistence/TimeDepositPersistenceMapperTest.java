package org.ikigaidigital.adapter.out.persistence;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class TimeDepositPersistenceMapperTest {

    private final TimeDepositPersistenceMapper mapper = new TimeDepositPersistenceMapper();

    @Test
    void aBalanceThatDoubleArithmeticLeftJustBelowACentIsStoredAsThatCent() {
        assertThat(mapper.toStoredBalance(6.029999999999999)).isEqualTo(new BigDecimal("6.03"));
    }

    @Test
    void aBalanceInWholeCentsIsStoredUnchanged() {
        assertThat(mapper.toStoredBalance(1_235_595.81)).isEqualTo(new BigDecimal("1235595.81"));
    }
}
