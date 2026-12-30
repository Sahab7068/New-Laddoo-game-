package com.example.game

object LevelCatalog {
    val levels: List<LevelDefinition> = listOf(
        LevelDefinition(
            number = 1,
            title = "Marigold Dawn",
            moves = 18,
            targetScore = 1_200,
            twoStarScore = 1_900,
            threeStarScore = 2_700,
            sweetVariety = 5,
            goals = listOf(
                LevelGoal.CollectSweet(SweetType.LADDOO, 12),
                LevelGoal.ReachScore(1_200)
            ),
            coinReward = 60
        ),
        LevelDefinition(
            number = 2,
            title = "Pistachio Breeze",
            moves = 20,
            targetScore = 1_800,
            twoStarScore = 2_600,
            threeStarScore = 3_600,
            sweetVariety = 5,
            goals = listOf(
                LevelGoal.CollectSweet(SweetType.PISTA_BARFI, 16)
            ),
            coinReward = 70
        ),
        LevelDefinition(
            number = 3,
            title = "Saffron Lane",
            moves = 20,
            targetScore = 2_200,
            twoStarScore = 3_100,
            threeStarScore = 4_200,
            sweetVariety = 5,
            goals = listOf(
                LevelGoal.CollectSweet(SweetType.LADDOO, 14),
                LevelGoal.CollectSweet(SweetType.GULAB_JAMUN, 14)
            ),
            coinReward = 80
        ),
        LevelDefinition(
            number = 4,
            title = "Rose Courtyard",
            moves = 22,
            targetScore = 2_600,
            twoStarScore = 3_600,
            threeStarScore = 4_900,
            sweetVariety = 5,
            goals = listOf(
                LevelGoal.CollectSweet(SweetType.ROSE_KATLI, 20)
            ),
            coinReward = 90
        ),
        LevelDefinition(
            number = 5,
            title = "Jalebi Twist",
            moves = 22,
            targetScore = 3_000,
            twoStarScore = 4_100,
            threeStarScore = 5_500,
            sweetVariety = 6,
            goals = listOf(
                LevelGoal.CollectSweet(SweetType.MANGO_JALEBI, 18),
                LevelGoal.ReachScore(3_000)
            ),
            coinReward = 100
        ),
        LevelDefinition(
            number = 6,
            title = "Silver Vark",
            moves = 24,
            targetScore = 3_400,
            twoStarScore = 4_600,
            threeStarScore = 6_200,
            sweetVariety = 6,
            goals = listOf(
                LevelGoal.CollectSweet(SweetType.PISTA_BARFI, 16),
                LevelGoal.CollectSweet(SweetType.COCONUT_MODAK, 16)
            ),
            coinReward = 110
        ),
        LevelDefinition(
            number = 7,
            title = "Lantern Walk",
            moves = 22,
            targetScore = 3_800,
            twoStarScore = 5_200,
            threeStarScore = 6_800,
            sweetVariety = 6,
            goals = listOf(
                LevelGoal.CollectSweet(SweetType.GULAB_JAMUN, 24)
            ),
            coinReward = 120
        ),
        LevelDefinition(
            number = 8,
            title = "Cardamom Square",
            moves = 24,
            targetScore = 4_200,
            twoStarScore = 5_600,
            threeStarScore = 7_400,
            sweetVariety = 6,
            goals = listOf(
                LevelGoal.CollectSweet(SweetType.LADDOO, 18),
                LevelGoal.CollectSweet(SweetType.MANGO_JALEBI, 18)
            ),
            coinReward = 130
        ),
        LevelDefinition(
            number = 9,
            title = "Modak Mandir",
            moves = 23,
            targetScore = 4_600,
            twoStarScore = 6_100,
            threeStarScore = 8_000,
            sweetVariety = 6,
            goals = listOf(
                LevelGoal.CollectSweet(SweetType.COCONUT_MODAK, 22),
                LevelGoal.ReachScore(4_600)
            ),
            coinReward = 140
        ),
        LevelDefinition(
            number = 10,
            title = "Thali Feast",
            moves = 25,
            targetScore = 5_200,
            twoStarScore = 6_900,
            threeStarScore = 9_000,
            sweetVariety = 6,
            goals = listOf(
                LevelGoal.CollectSweet(SweetType.ROSE_KATLI, 20),
                LevelGoal.CollectSweet(SweetType.PISTA_BARFI, 20)
            ),
            coinReward = 160
        ),
        LevelDefinition(
            number = 11,
            title = "Golden Diya",
            moves = 24,
            targetScore = 5_600,
            twoStarScore = 7_400,
            threeStarScore = 9_600,
            sweetVariety = 6,
            goals = listOf(
                LevelGoal.CollectSweet(SweetType.LADDOO, 28)
            ),
            coinReward = 170
        ),
        LevelDefinition(
            number = 12,
            title = "Festive Bazaar",
            moves = 26,
            targetScore = 6_000,
            twoStarScore = 8_000,
            threeStarScore = 10_400,
            sweetVariety = 6,
            goals = listOf(
                LevelGoal.CollectSweet(SweetType.GULAB_JAMUN, 22),
                LevelGoal.CollectSweet(SweetType.MANGO_JALEBI, 22)
            ),
            coinReward = 180
        ),
        LevelDefinition(
            number = 13,
            title = "Royal Mithai",
            moves = 25,
            targetScore = 6_500,
            twoStarScore = 8_600,
            threeStarScore = 11_200,
            sweetVariety = 6,
            goals = listOf(
                LevelGoal.CollectSweet(SweetType.ROSE_KATLI, 24),
                LevelGoal.ReachScore(6_500)
            ),
            coinReward = 190
        ),
        LevelDefinition(
            number = 14,
            title = "Sugar Spark",
            moves = 26,
            targetScore = 7_000,
            twoStarScore = 9_200,
            threeStarScore = 12_000,
            sweetVariety = 6,
            goals = listOf(
                LevelGoal.CollectSweet(SweetType.PISTA_BARFI, 24),
                LevelGoal.CollectSweet(SweetType.COCONUT_MODAK, 24)
            ),
            coinReward = 210
        ),
        LevelDefinition(
            number = 15,
            title = "Grand Utsav",
            moves = 28,
            targetScore = 8_000,
            twoStarScore = 10_500,
            threeStarScore = 13_500,
            sweetVariety = 6,
            goals = listOf(
                LevelGoal.CollectSweet(SweetType.LADDOO, 24),
                LevelGoal.CollectSweet(SweetType.MANGO_JALEBI, 24),
                LevelGoal.ReachScore(8_000)
            ),
            coinReward = 300
        )
    )

    val bonusChallenge: LevelDefinition = LevelDefinition(
        number = 99,
        title = "Golden Bonus Thali",
        moves = 20,
        targetScore = 3_500,
        twoStarScore = 5_000,
        threeStarScore = 7_000,
        sweetVariety = 5,
        goals = listOf(
            LevelGoal.CollectSweet(SweetType.LADDOO, 20),
            LevelGoal.CollectSweet(SweetType.MANGO_JALEBI, 18)
        ),
        coinReward = 250,
        isBonusChallenge = true
    )

    fun byNumber(number: Int): LevelDefinition {
        if (number == bonusChallenge.number) return bonusChallenge
        return levels.firstOrNull { it.number == number } ?: levels.first()
    }
}
