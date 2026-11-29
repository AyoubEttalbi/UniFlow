package com.uniflow.backend.group.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class ContributionCalculator {

    private static final int SCALE = 4;

    private final ContributionWeights weights;

    public ContributionCalculator(ContributionWeights weights) {
        if (weights == null) {
            throw new IllegalArgumentException("Contribution weights are required");
        }
        this.weights = weights;
    }

    public Result calculate(List<MemberInput> members, List<PeerInput> peers, List<EvaluationInput> evaluations) {
        if (members == null || members.isEmpty()) {
            return new Result(List.of(), List.of(), BigDecimal.ZERO.setScale(4, RoundingMode.HALF_UP));
        }

        Map<UUID, BigDecimal> effortByMember = new LinkedHashMap<>();
        Map<UUID, Long> deliverablesByMember = new LinkedHashMap<>();
        for (MemberInput member : members) {
            effortByMember.put(member.memberId(), value(member.approvedEffortHours()));
            deliverablesByMember.put(member.memberId(), member.approvedDeliverables());
        }

        Map<UUID, BigDecimal> peerSums = new LinkedHashMap<>();
        Map<UUID, Integer> peerCounts = new LinkedHashMap<>();
        if (peers != null) {
            for (PeerInput peer : peers) {
                if (!effortByMember.containsKey(peer.revieweeMemberId())) {
                    continue;
                }
                peerSums.merge(peer.revieweeMemberId(), value(peer.score()), BigDecimal::add);
                peerCounts.merge(peer.revieweeMemberId(), 1, Integer::sum);
            }
        }
        Map<UUID, BigDecimal> peerByMember = new LinkedHashMap<>();
        for (UUID memberId : effortByMember.keySet()) {
            int count = peerCounts.getOrDefault(memberId, 0);
            peerByMember.put(memberId, count == 0
                    ? BigDecimal.ZERO
                    : peerSums.get(memberId).divide(BigDecimal.valueOf(count), 8, RoundingMode.HALF_UP));
        }

        Map<UUID, BigDecimal> evaluationSums = new LinkedHashMap<>();
        Map<UUID, Integer> evaluationCounts = new LinkedHashMap<>();
        if (evaluations != null) {
            for (EvaluationInput evaluation : evaluations) {
                if (!effortByMember.containsKey(evaluation.memberId())) {
                    continue;
                }
                BigDecimal max = value(evaluation.maxScore());
                if (max.signum() <= 0) {
                    continue;
                }
                BigDecimal normalized = value(evaluation.score())
                        .multiply(BigDecimal.valueOf(100))
                        .divide(max, 8, RoundingMode.HALF_UP);
                evaluationSums.merge(evaluation.memberId(), normalized, BigDecimal::add);
                evaluationCounts.merge(evaluation.memberId(), 1, Integer::sum);
            }
        }
        Map<UUID, BigDecimal> evaluationByMember = new LinkedHashMap<>();
        for (UUID memberId : effortByMember.keySet()) {
            int count = evaluationCounts.getOrDefault(memberId, 0);
            evaluationByMember.put(memberId, count == 0
                    ? BigDecimal.ZERO
                    : evaluationSums.get(memberId).divide(BigDecimal.valueOf(count), 8, RoundingMode.HALF_UP));
        }

        BigDecimal effortTotal = sum(effortByMember.values());
        BigDecimal deliverablesTotal = sum(deliverablesByMember.values().stream()
                .map(BigDecimal::valueOf).toList());
        BigDecimal peerTotal = sum(peerByMember.values());
        BigDecimal evaluationTotal = sum(evaluationByMember.values());

        List<String> active = new ArrayList<>();
        if (effortTotal.signum() > 0) {
            active.add("ACCEPTED_EFFORT");
        }
        if (deliverablesTotal.signum() > 0) {
            active.add("DELIVERABLES");
        }
        if (peerTotal.signum() > 0) {
            active.add("PEER_REVIEW");
        }
        if (evaluationTotal.signum() > 0) {
            active.add("TEACHER_EVALUATION");
        }

        BigDecimal weightTotal = BigDecimal.ZERO;
        if (effortTotal.signum() > 0) {
            weightTotal = weightTotal.add(weights.acceptedEffort());
        }
        if (deliverablesTotal.signum() > 0) {
            weightTotal = weightTotal.add(weights.deliverables());
        }
        if (peerTotal.signum() > 0) {
            weightTotal = weightTotal.add(weights.peerReview());
        }
        if (evaluationTotal.signum() > 0) {
            weightTotal = weightTotal.add(weights.teacherEvaluation());
        }

        List<MemberResult> results = new ArrayList<>();
        for (MemberInput member : members) {
            BigDecimal effortShare = share(effortByMember.get(member.memberId()), effortTotal);
            BigDecimal deliverablesShare = share(
                    BigDecimal.valueOf(deliverablesByMember.get(member.memberId())), deliverablesTotal);
            BigDecimal peerShare = share(peerByMember.get(member.memberId()), peerTotal);
            BigDecimal evaluationShare = share(evaluationByMember.get(member.memberId()), evaluationTotal);

            BigDecimal contribution = BigDecimal.ZERO;
            if (weightTotal.signum() > 0) {
                if (effortTotal.signum() > 0) {
                    contribution = contribution.add(weights.acceptedEffort()
                            .multiply(effortShare)
                            .divide(weightTotal, 8, RoundingMode.HALF_UP));
                }
                if (deliverablesTotal.signum() > 0) {
                    contribution = contribution.add(weights.deliverables()
                            .multiply(deliverablesShare)
                            .divide(weightTotal, 8, RoundingMode.HALF_UP));
                }
                if (peerTotal.signum() > 0) {
                    contribution = contribution.add(weights.peerReview()
                            .multiply(peerShare)
                            .divide(weightTotal, 8, RoundingMode.HALF_UP));
                }
                if (evaluationTotal.signum() > 0) {
                    contribution = contribution.add(weights.teacherEvaluation()
                            .multiply(evaluationShare)
                            .divide(weightTotal, 8, RoundingMode.HALF_UP));
                }
            }

            results.add(new MemberResult(
                    member.memberId(),
                    member.label(),
                    scale(contribution),
                    scale(effortShare),
                    scale(deliverablesShare),
                    scale(peerShare),
                    scale(evaluationShare),
                    scale(effortByMember.get(member.memberId())),
                    deliverablesByMember.get(member.memberId())));
        }
        return new Result(results, List.copyOf(active), scale(sum(results.stream()
                .map(MemberResult::contribution).toList())));
    }

    private BigDecimal share(BigDecimal value, BigDecimal total) {
        if (total == null || total.signum() == 0 || value == null) {
            return BigDecimal.ZERO;
        }
        return value.divide(total, 8, RoundingMode.HALF_UP);
    }

    private BigDecimal sum(Collection<BigDecimal> values) {
        return values.stream().reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private BigDecimal value(BigDecimal source) {
        return source == null || source.signum() < 0 ? BigDecimal.ZERO : source;
    }

    private BigDecimal scale(BigDecimal source) {
        return source.setScale(SCALE, RoundingMode.HALF_UP);
    }

    public record MemberInput(
            UUID memberId,
            String label,
            BigDecimal approvedEffortHours,
            long approvedDeliverables
    ) {
    }

    public record PeerInput(UUID reviewerMemberId, UUID revieweeMemberId, BigDecimal score) {
    }

    public record EvaluationInput(UUID memberId, BigDecimal score, BigDecimal maxScore) {
    }

    public record MemberResult(
            UUID memberId,
            String label,
            BigDecimal contribution,
            BigDecimal acceptedEffortShare,
            BigDecimal deliverablesShare,
            BigDecimal peerReviewShare,
            BigDecimal teacherEvaluationShare,
            BigDecimal approvedEffortHours,
            long approvedDeliverables
    ) {
    }

    public record Result(List<MemberResult> members, List<String> activeComponents, BigDecimal totalContribution) {
        public Result {
            members = List.copyOf(members);
            activeComponents = List.copyOf(activeComponents);
        }
    }
}
