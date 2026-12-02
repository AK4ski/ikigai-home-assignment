package org.ikigaidigital.adapter.out.persistence;

import org.ikigaidigital.TimeDeposit;
import org.ikigaidigital.domain.TimeDepositDetails;
import org.ikigaidigital.domain.Withdrawal;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Component
class TimeDepositPersistenceMapper {

    private static final int DECIMALS_OF_STORED_BALANCE = 2;

    TimeDeposit toTimeDeposit(TimeDepositEntity entity) {
        return new TimeDeposit(entity.getId(), entity.getPlanType(), entity.getBalance().doubleValue(), entity.getDays());
    }

    TimeDepositDetails toDetails(TimeDepositEntity entity) {
        return new TimeDepositDetails(entity.getId(), entity.getPlanType(), entity.getBalance(), entity.getDays(),
                entity.getWithdrawals().stream().map(this::toWithdrawal).toList());
    }

    BigDecimal toStoredBalance(double balance) {
        return BigDecimal.valueOf(balance).setScale(DECIMALS_OF_STORED_BALANCE, RoundingMode.HALF_UP);
    }

    private Withdrawal toWithdrawal(WithdrawalEntity entity) {
        return new Withdrawal(entity.getId(), entity.getAmount(), entity.getDate());
    }
}
