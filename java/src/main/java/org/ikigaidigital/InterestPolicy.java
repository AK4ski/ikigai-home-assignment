package org.ikigaidigital;

@FunctionalInterface
interface InterestPolicy {

    /** The interest for one month, not yet rounded, or 0 when the deposit earns nothing. */
    double monthlyInterest(TimeDeposit deposit);
}
