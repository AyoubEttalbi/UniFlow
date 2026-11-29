package com.uniflow.backend.group;

import com.uniflow.backend.group.domain.ContributionCalculator;
import com.uniflow.backend.group.domain.ContributionWeights;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class ContributionCalculatorTest {

    private final ContributionWeights weights = new ContributionWeights(
            new BigDecimal("0.50"), new BigDecimal("0.20"),
            new BigDecimal("0.15"), new BigDecimal("0.15"));

    @Test
    void reproducesMemberAtFivePercentWhenEffortIsTheOnlyEvidence() {
        UUID a = UUID.randomUUID();
        UUID b = UUID.randomUUID();
        UUID c = UUID.randomUUID();
        List<ContributionCalculator.MemberInput> members = List.of(
                new ContributionCalculator.MemberInput(a, "Member A", new BigDecimal("18"), 0),
                new ContributionCalculator.MemberInput(b, "Member B", new BigDecimal("1"), 0),
                new ContributionCalculator.MemberInput(c, "Member C", new BigDecimal("1"), 0));

        ContributionCalculator.Result result = new ContributionCalculator(weights).calculate(members, List.of(), List.of());

        assertThat(result.activeComponents()).containsExactly("ACCEPTED_EFFORT");
        assertThat(result.members()).extracting(ContributionCalculator.MemberResult::contribution)
                .containsExactly(new BigDecimal("0.9000"), new BigDecimal("0.0500"), new BigDecimal("0.0500"));
        assertThat(result.totalContribution()).isEqualByComparingTo("1.0000");
    }

    @Test
    void manyTinyTasksCannotInflateContributionPastTheEffortWeight() {
        UUID a = UUID.randomUUID();
        UUID b = UUID.randomUUID();
        List<ContributionCalculator.MemberInput> members = List.of(
                new ContributionCalculator.MemberInput(a, "Member A", new BigDecimal("10"), 1),
                new ContributionCalculator.MemberInput(b, "Member B", new BigDecimal("10"), 10));

        ContributionCalculator.Result result = new ContributionCalculator(weights).calculate(members, List.of(), List.of());

        assertThat(result.members().get(0).deliverablesShare()).isEqualByComparingTo("0.0909");
        assertThat(result.members().get(1).deliverablesShare()).isEqualByComparingTo("0.9091");
        assertThat(result.members().get(0).acceptedEffortShare()).isEqualByComparingTo("0.5000");
        assertThat(result.members().get(1).contribution()).isLessThan(new BigDecimal("0.6500"));
    }

    @Test
    void inactiveComponentsAreExcludedAndWeightsAreRedistributed() {
        UUID a = UUID.randomUUID();
        UUID b = UUID.randomUUID();
        List<ContributionCalculator.MemberInput> members = List.of(
                new ContributionCalculator.MemberInput(a, "Member A", BigDecimal.ZERO, 0),
                new ContributionCalculator.MemberInput(b, "Member B", BigDecimal.ZERO, 0));
        List<ContributionCalculator.PeerInput> peers = List.of(
                new ContributionCalculator.PeerInput(a, b, new BigDecimal("90")),
                new ContributionCalculator.PeerInput(b, a, new BigDecimal("10")));

        ContributionCalculator.Result result = new ContributionCalculator(weights).calculate(members, peers, List.of());

        assertThat(result.activeComponents()).containsExactly("PEER_REVIEW");
        assertThat(result.members().get(0).contribution()).isEqualByComparingTo("0.1000");
        assertThat(result.members().get(1).contribution()).isEqualByComparingTo("0.9000");
    }

    @Test
    void emptyGroupReturnsZeroContribution() {
        ContributionCalculator.Result result = new ContributionCalculator(weights).calculate(List.of(), List.of(), List.of());

        assertThat(result.members()).isEmpty();
        assertThat(result.activeComponents()).isEmpty();
        assertThat(result.totalContribution()).isEqualByComparingTo("0.0000");
    }
}
