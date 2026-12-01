package org.ikigaidigital;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.*;
import java.util.stream.Stream;

import static java.util.stream.IntStream.*;
import static org.assertj.core.api.Assertions.assertThat;

public class TimeDepositCalculatorTest {

    @Nested
    class CompareWithOriginal {

        private static final int MISMATCHES_TO_REPORT = 5;
        private static final int DAY_WITH_INTEREST_ON_EVERY_PLAN = 100;
        private static final List<String> KNOWN_PLANS = List.of("basic", "student", "premium");
        private static final List<String> KNOWN_AND_UNKNOWN_PLANS = List.of("basic", "student", "premium", "Basic", "gold");

        private final TimeDepositCalculator calculator = new TimeDepositCalculator();
        private final OriginalTimeDepositCalculator original = new OriginalTimeDepositCalculator();

        @Test
        void everyDayFromZeroToFourHundredGivesTheOriginalBalance() {
            List<Input> inputs = KNOWN_AND_UNKNOWN_PLANS.stream()
                    .flatMap(planType -> rangeClosed(0, 400)
                            .mapToObj(days -> new Input(planType, 10_000.00, days)))
                    .toList();

            assertSameResultAsOriginal(inputs);
        }

        @Test
        void everyWholeBalanceUpToTwentyThousandGivesTheOriginalBalance() {
            List<Input> inputs = KNOWN_PLANS.stream()
                    .flatMap(planType -> rangeClosed(1, 20_000)
                            .mapToObj(balance -> new Input(planType, balance, DAY_WITH_INTEREST_ON_EVERY_PLAN)))
                    .toList();

            assertSameResultAsOriginal(inputs);
        }

        @Test
        void everyCentAmountUpToTwoHundredGivesTheOriginalBalance() {
            List<Input> inputs = KNOWN_PLANS.stream()
                    .flatMap(planType -> rangeClosed(1, 20_000)
                            .mapToObj(cents -> new Input(planType, cents / 100.0, DAY_WITH_INTEREST_ON_EVERY_PLAN)))
                    .toList();

            assertSameResultAsOriginal(inputs);
        }

        @Test
        void depositsOfDifferentPlansInOneCallGiveTheOriginalBalances() {
            assertSameResultAsOriginal(List.of(
                    new Input("basic", 1_234_567.00, 45),
                    new Input("student", 10_000.00, 365),
                    new Input("premium", 10_000.00, 46),
                    new Input("gold", 10_000.00, 100),
                    new Input("student", 10_000.00, 366),
                    new Input("premium", 10_000.00, 45),
                    new Input("basic", 10_000.00, 30)));
        }

        @Test
        void anEmptyListIsAcceptedLikeTheOriginal() {
            assertSameResultAsOriginal(List.of());
        }

        private void assertSameResultAsOriginal(final List<Input> inputs) {
            final List<TimeDeposit> actual = toDeposits(inputs);
            final List<TimeDeposit> expected = toDeposits(inputs);

            calculator.updateBalance(actual);
            original.updateBalance(expected);

            final List<String> mismatches = range(0, inputs.size())
                    .filter(i -> !sameState(actual.get(i), expected.get(i)))
                    .mapToObj(i -> inputs.get(i) + ": expected " + describe(expected.get(i))
                            + " but was " + describe(actual.get(i)))
                    .toList();

            assertThat(mismatches.stream().limit(MISMATCHES_TO_REPORT))
                    .as("%d of %d deposits differ from the original calculator; the first ones are listed",
                            mismatches.size(), inputs.size())
                    .isEmpty();
        }

        private List<TimeDeposit> toDeposits(List<Input> inputs) {
            return range(0, inputs.size())
                    .mapToObj(i -> inputs.get(i).toDeposit(i + 1))
                    .toList();
        }

        private boolean sameState(TimeDeposit actual, TimeDeposit expected) {
            return actual.getId() == expected.getId()
                    && actual.getPlanType().equals(expected.getPlanType())
                    && actual.getDays() == expected.getDays()
                    && Double.doubleToLongBits(actual.getBalance()) == Double.doubleToLongBits(expected.getBalance());
        }

        private String describe(TimeDeposit deposit) {
            return "[id " + deposit.getId() + ", " + deposit.getPlanType() + ", " + deposit.getDays() + " days, balance "
                    + deposit.getBalance() + "]";
        }

        private record Input(String planType, double balance, int days) {

            TimeDeposit toDeposit(int id) {
                return new TimeDeposit(id, planType, balance, days);
            }
        }
    }

    @Nested
    class InterestRules {

        private static final double BALANCE = 10_000.00;
        private final TimeDepositCalculator calculator = new TimeDepositCalculator();

        @Test
        void basicEarnsOnePercentAYearAfterThirtyDays() {
            assertThat(balanceAfterUpdate("basic", 29)).isEqualTo(10_000.00);
            assertThat(balanceAfterUpdate("basic", 30)).isEqualTo(10_000.00);
            assertThat(balanceAfterUpdate("basic", 31)).isEqualTo(10_008.33);
        }

        @Test
        void studentEarnsThreePercentAYearAfterThirtyDays() {
            assertThat(balanceAfterUpdate("student", 29)).isEqualTo(10_000.00);
            assertThat(balanceAfterUpdate("student", 30)).isEqualTo(10_000.00);
            assertThat(balanceAfterUpdate("student", 31)).isEqualTo(10_025.00);
        }

        @Test
        void studentEarnsNothingAfterOneYear() {
            assertThat(balanceAfterUpdate("student", 364)).isEqualTo(10_025.00);
            assertThat(balanceAfterUpdate("student", 365)).isEqualTo(10_025.00);
            assertThat(balanceAfterUpdate("student", 366)).isEqualTo(10_000.00);
        }

        @Test
        void premiumEarnsFivePercentAYearAfterFortyFiveDays() {
            assertThat(balanceAfterUpdate("premium", 29)).isEqualTo(10_000.00);
            assertThat(balanceAfterUpdate("premium", 30)).isEqualTo(10_000.00);
            assertThat(balanceAfterUpdate("premium", 31)).isEqualTo(10_000.00);
            assertThat(balanceAfterUpdate("premium", 44)).isEqualTo(10_000.00);
            assertThat(balanceAfterUpdate("premium", 45)).isEqualTo(10_000.00);
            assertThat(balanceAfterUpdate("premium", 46)).isEqualTo(10_041.67);
        }

        @Test
        void misspelledAndUnknownPlansEarnNothing() {
            Stream.of("Basic", "Student", "Premium", "basic ", "student ", "premium ", "gold")
                    .forEach(planType -> assertThat(balanceAfterUpdate(planType, 100)).as(planType).isEqualTo(10_000.00));
        }

        @Test
        void everyDepositInTheListIsUpdated() {
            TimeDeposit basic = new TimeDeposit(1, "basic", BALANCE, 31);
            TimeDeposit student = new TimeDeposit(2, "student", BALANCE, 31);
            TimeDeposit premium = new TimeDeposit(3, "premium", BALANCE, 46);

            calculator.updateBalance(List.of(basic, student, premium));

            assertThat(basic.getBalance()).isEqualTo(10_008.33);
            assertThat(student.getBalance()).isEqualTo(10_025.00);
            assertThat(premium.getBalance()).isEqualTo(10_041.67);
        }

        @Test
        void onlyTheBalanceChanges() {
            TimeDeposit deposit = new TimeDeposit(7, "basic", BALANCE, 31);

            calculator.updateBalance(List.of(deposit));

            assertThat(deposit.getId()).isEqualTo(7);
            assertThat(deposit.getPlanType()).isEqualTo("basic");
            assertThat(deposit.getDays()).isEqualTo(31);
        }

        @Test
        void theExampleDepositOfTheKataEarnsOneMonthOfBasicInterest() {
            assertThat(balanceAfterUpdate("basic", 1_234_567.00, 45)).isEqualTo(1_235_595.81);
        }

        @Test
        void anExactHalfCentOfInterestIsRoundedDown() {
            assertThat(balanceAfterUpdate("basic", 1_002.00, 100)).isEqualTo(1_002.83);
            assertThat(balanceAfterUpdate("student", 1_002.00, 100)).isEqualTo(1_004.50);
            assertThat(balanceAfterUpdate("premium", 1_002.00, 100)).isEqualTo(1_006.17);
        }

        private double balanceAfterUpdate(String planType, int days) {
            return balanceAfterUpdate(planType, BALANCE, days);
        }

        private double balanceAfterUpdate(String planType, double balance, int days) {
            TimeDeposit deposit = new TimeDeposit(1, planType, balance, days);
            calculator.updateBalance(List.of(deposit));
            return deposit.getBalance();
        }
    }
}
