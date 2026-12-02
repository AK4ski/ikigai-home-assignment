package org.ikigaidigital.adapter.in.rest;

import org.ikigaidigital.adapter.in.rest.generated.TimeDepositResponse;
import org.ikigaidigital.adapter.in.rest.generated.WithdrawalResponse;
import org.ikigaidigital.domain.TimeDepositDetails;
import org.ikigaidigital.domain.Withdrawal;
import org.springframework.stereotype.Component;

@Component
class TimeDepositResponseMapper {

    TimeDepositResponse toResponse(TimeDepositDetails deposit) {
        return new TimeDepositResponse(deposit.id(), deposit.planType(), deposit.balance(), deposit.days(),
                deposit.withdrawals().stream().map(this::toWithdrawalResponse).toList());
    }

    private WithdrawalResponse toWithdrawalResponse(Withdrawal withdrawal) {
        return new WithdrawalResponse(withdrawal.id(), withdrawal.amount(), withdrawal.date());
    }
}
