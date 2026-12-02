package org.ikigaidigital.adapter.out.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

interface TimeDepositJpaRepository extends JpaRepository<TimeDepositEntity, Integer> {

    List<TimeDepositEntity> findAllByOrderById();

    @Query("""
            select deposit
            from TimeDepositEntity deposit
            left join fetch deposit.withdrawals withdrawal
            order by deposit.id, withdrawal.date, withdrawal.id
            """)
    List<TimeDepositEntity> findAllWithWithdrawals();

    @Transactional
    @Modifying
    @Query("update TimeDepositEntity deposit set deposit.balance = :balance where deposit.id = :id")
    void updateBalance(@Param("id") Integer id, @Param("balance") BigDecimal balance);
}
