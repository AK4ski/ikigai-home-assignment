package org.ikigaidigital;

import java.util.Map;

import static org.ikigaidigital.FixedRatePolicy.NO_LAST_DAY;

/** The catalogue of plans: which interest policy applies to which plan type. */
final class InterestPolicies {

    private static final double BASIC_ANNUAL_RATE = 0.01;
    private static final double STUDENT_ANNUAL_RATE = 0.03;
    private static final double PREMIUM_ANNUAL_RATE = 0.05;

    private static final int DAYS_WITHOUT_INTEREST = 30;
    private static final int PREMIUM_DAYS_WITHOUT_INTEREST = 45;

    // TODO: current assumption is no interest after an year
    private static final int STUDENT_LAST_DAY_WITH_INTEREST = 365;

    private static final InterestPolicy NO_INTEREST = deposit -> 0;

    private static final Map<String, InterestPolicy> POLICIES_BY_PLAN_TYPE = Map.of(
            "basic", new FixedRatePolicy(BASIC_ANNUAL_RATE, DAYS_WITHOUT_INTEREST, NO_LAST_DAY),
            "premium", new FixedRatePolicy(PREMIUM_ANNUAL_RATE, PREMIUM_DAYS_WITHOUT_INTEREST, NO_LAST_DAY),
            "student", new FixedRatePolicy(STUDENT_ANNUAL_RATE, DAYS_WITHOUT_INTEREST, STUDENT_LAST_DAY_WITH_INTEREST));

    private InterestPolicies() {
    }

    static InterestPolicy forPlanType(String planType) {
        return POLICIES_BY_PLAN_TYPE.getOrDefault(planType, NO_INTEREST);
    }
}
