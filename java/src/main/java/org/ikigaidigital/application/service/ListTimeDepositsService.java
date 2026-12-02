package org.ikigaidigital.application.service;

import org.ikigaidigital.application.port.in.ListTimeDepositsUseCase;
import org.ikigaidigital.application.port.out.TimeDepositDetailsReader;
import org.ikigaidigital.domain.TimeDepositDetails;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
class ListTimeDepositsService implements ListTimeDepositsUseCase {

    private final TimeDepositDetailsReader timeDepositDetailsReader;

    ListTimeDepositsService(TimeDepositDetailsReader timeDepositDetailsReader) {
        this.timeDepositDetailsReader = timeDepositDetailsReader;
    }

    @Override
    public List<TimeDepositDetails> listTimeDeposits() {
        return timeDepositDetailsReader.findAllWithWithdrawals();
    }
}
