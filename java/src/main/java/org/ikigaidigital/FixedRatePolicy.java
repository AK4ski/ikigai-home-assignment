package org.ikigaidigital;

import static java.lang.Integer.*;

record FixedRatePolicy(double annualRate, int daysWithoutInterest, int lastDayWithInterest) implements InterestPolicy {

    static final int NO_LAST_DAY = MAX_VALUE;

    private static final int MONTHS_PER_YEAR = 12;

    @Override
    public double monthlyInterest(TimeDeposit deposit) {
        return earnsInterestOn(deposit.getDays()) ? deposit.getBalance() * annualRate / MONTHS_PER_YEAR : 0;
    }

    private boolean earnsInterestOn(int days) {
        return days > daysWithoutInterest && days <= lastDayWithInterest;
    }
}
