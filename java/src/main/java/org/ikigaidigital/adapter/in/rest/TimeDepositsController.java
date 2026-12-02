package org.ikigaidigital.adapter.in.rest;

import org.ikigaidigital.adapter.in.rest.generated.TimeDepositResponse;
import org.ikigaidigital.adapter.in.rest.generated.TimeDepositsApi;
import org.ikigaidigital.application.port.in.ListTimeDepositsUseCase;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
class TimeDepositsController implements TimeDepositsApi {

    private final ListTimeDepositsUseCase listTimeDepositsUseCase;
    private final TimeDepositResponseMapper mapper;

    TimeDepositsController(ListTimeDepositsUseCase listTimeDepositsUseCase, TimeDepositResponseMapper mapper) {
        this.listTimeDepositsUseCase = listTimeDepositsUseCase;
        this.mapper = mapper;
    }

    @Override
    public ResponseEntity<List<TimeDepositResponse>> listTimeDeposits() {
        return ResponseEntity.ok(listTimeDepositsUseCase.listTimeDeposits().stream().map(mapper::toResponse).toList());
    }
}
