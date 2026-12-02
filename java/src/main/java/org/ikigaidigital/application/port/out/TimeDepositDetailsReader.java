package org.ikigaidigital.application.port.out;

import org.ikigaidigital.domain.TimeDepositDetails;

import java.util.List;

public interface TimeDepositDetailsReader {

    List<TimeDepositDetails> findAllWithWithdrawals();
}
