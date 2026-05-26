package com.sportygroup.jackpotservice.model.entity;

import com.sportygroup.jackpotservice.model.enums.ContributionType;
import com.sportygroup.jackpotservice.model.enums.RewardType;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.UuidGenerator;

import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "jackpots")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Jackpot {

    @Id
    @UuidGenerator
    private UUID id;

    @Column(nullable = false)
    private String name;

    // Pool
    @Column(nullable = false, precision = 19, scale = 4)
    private BigDecimal initialPoolValue;

    @Column(nullable = false, precision = 19, scale = 4)
    private BigDecimal currentPoolValue;

    // Contribution config
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ContributionType contributionType;

    // Fixed: flat percentage e.g. 5.0 means 5%
    @Column(precision = 5, scale = 2)
    private BigDecimal fixedContributionPercentage;

    // Variable: starting percentage, decreases as pool grows
    @Column(precision = 5, scale = 2)
    private BigDecimal variableContributionInitialPercentage;

    @Column(precision = 10, scale = 6)
    private BigDecimal variableContributionDecayRate; // rate at which % decreases

    // Reward config
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private RewardType rewardType;

    // Fixed reward chance e.g. 10.0 means 10% chance
    @Column(precision = 5, scale = 2)
    private BigDecimal fixedRewardChancePercentage;

    // Variable reward: grows as pool grows, hits 100% at poolLimit
    @Column(precision = 5, scale = 2)
    private BigDecimal variableRewardInitialChancePercentage;

    @Column(precision = 19, scale = 4)
    private BigDecimal variableRewardPoolLimit; // pool value at which chance = 100%
}
