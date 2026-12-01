package org.ikigaidigital;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

import static org.ikigaidigital.InterestPolicies.*;

public class TimeDepositCalculator {

    public void updateBalance(List<TimeDeposit> deposits) {
        deposits.forEach(this::addMonthlyInterest);
    }

    private void addMonthlyInterest(TimeDeposit deposit) {
        double interest = forPlanType(deposit.getPlanType()).monthlyInterest(deposit);
        deposit.setBalance(deposit.getBalance() + roundToCents(interest));
    }

    private double roundToCents(double amount) {
        return new BigDecimal(amount).setScale(2, RoundingMode.HALF_UP).doubleValue();
    }
}
