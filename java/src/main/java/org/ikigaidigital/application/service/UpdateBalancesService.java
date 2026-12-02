package org.ikigaidigital.application.service;

import org.ikigaidigital.TimeDeposit;
import org.ikigaidigital.TimeDepositCalculator;
import org.ikigaidigital.application.port.in.UpdateBalancesUseCase;
import org.ikigaidigital.application.port.out.TimeDepositRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
class UpdateBalancesService implements UpdateBalancesUseCase {

    private final TimeDepositRepository timeDepositRepository;
    private final TimeDepositCalculator timeDepositCalculator;

    UpdateBalancesService(TimeDepositRepository timeDepositRepository, TimeDepositCalculator timeDepositCalculator) {
        this.timeDepositRepository = timeDepositRepository;
        this.timeDepositCalculator = timeDepositCalculator;
    }

    @Override
    public void updateBalances() {
        List<TimeDeposit> deposits = timeDepositRepository.findAll();
        timeDepositCalculator.updateBalance(deposits);
        timeDepositRepository.saveBalances(deposits);
    }
}
