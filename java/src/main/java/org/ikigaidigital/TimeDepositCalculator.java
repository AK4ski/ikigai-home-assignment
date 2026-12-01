package org.ikigaidigital;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

public class TimeDepositCalculator {

    private static final double BASIC_ANNUAL_RATE = 0.01;
    private static final double STUDENT_ANNUAL_RATE = 0.03;
    private static final double PREMIUM_ANNUAL_RATE = 0.05;
    private static final int MONTHS_PER_YEAR = 12;

    private static final int DAYS_WITHOUT_INTEREST = 30;
    private static final int PREMIUM_DAYS_WITHOUT_INTEREST = 45;

    // TODO: currently there is no interest after 1 year
    private static final int STUDENT_LAST_DAY_WITH_INTEREST = 365;

    public void updateBalance(List<TimeDeposit> deposits) {
        deposits.forEach(this::addMonthlyInterest);
    }

    private void addMonthlyInterest(TimeDeposit deposit) {
        double interest = 0;

        if (deposit.getDays() > DAYS_WITHOUT_INTEREST) {
            if (deposit.getPlanType().equals("student")) {
                if (deposit.getDays() <= STUDENT_LAST_DAY_WITH_INTEREST) {
                    interest += deposit.getBalance() * STUDENT_ANNUAL_RATE / MONTHS_PER_YEAR;
                }
            } else if (deposit.getPlanType().equals("premium")) {
                if (deposit.getDays() > PREMIUM_DAYS_WITHOUT_INTEREST) {
                    interest += deposit.getBalance() * PREMIUM_ANNUAL_RATE / MONTHS_PER_YEAR;
                }
            } else if (deposit.getPlanType().equals("basic")) {
                interest += deposit.getBalance() * BASIC_ANNUAL_RATE / MONTHS_PER_YEAR;
            }
        }

        double roundedInterest = new BigDecimal(interest).setScale(2, RoundingMode.HALF_UP).doubleValue();
        deposit.setBalance(deposit.getBalance() + roundedInterest);
    }
}
