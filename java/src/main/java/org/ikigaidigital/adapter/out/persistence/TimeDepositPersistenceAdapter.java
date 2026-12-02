package org.ikigaidigital.adapter.out.persistence;

import org.ikigaidigital.TimeDeposit;
import org.ikigaidigital.application.port.out.TimeDepositDetailsReader;
import org.ikigaidigital.application.port.out.TimeDepositRepository;
import org.ikigaidigital.domain.TimeDepositDetails;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
class TimeDepositPersistenceAdapter implements TimeDepositRepository, TimeDepositDetailsReader {

    private final TimeDepositJpaRepository jpaRepository;
    private final TimeDepositPersistenceMapper mapper;

    TimeDepositPersistenceAdapter(TimeDepositJpaRepository jpaRepository, TimeDepositPersistenceMapper mapper) {
        this.jpaRepository = jpaRepository;
        this.mapper = mapper;
    }

    @Override
    public List<TimeDeposit> findAll() {
        return jpaRepository.findAllByOrderById().stream().map(mapper::toTimeDeposit).toList();
    }

    @Override
    public void saveBalances(List<TimeDeposit> deposits) {
        deposits.forEach(deposit ->
                jpaRepository.updateBalance(deposit.getId(), mapper.toStoredBalance(deposit.getBalance())));
    }

    @Override
    public List<TimeDepositDetails> findAllWithWithdrawals() {
        return jpaRepository.findAllWithWithdrawals().stream().map(mapper::toDetails).toList();
    }
}
