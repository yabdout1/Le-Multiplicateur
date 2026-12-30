package com.example.domain

import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.random.Random

data class MultiplicationQuestion(
    val a: Int,
    val b: Int,
    val options: List<Int>,
    val ruleLabel: String
) {
    val answer: Int get() = a * b
}

data class MultiplicationExplanation(
    val equation: String,
    val repeatedAddition: String,
    val ruleTitle: String,
    val ruleDetail: String
)

enum class MathRuleType(
    val title: String,
    val shortFormula: String,
    val summary: String
) {
    COMMUTATIVITY(
        title = "Commutativité",
        shortFormula = "a × b = b × a",
        summary = "L'ordre des facteurs ne change pas le résultat."
    ),
    MULTIPLY_BY_ONE(
        title = "Multiplication par 1",
        shortFormula = "a × 1 = a",
        summary = "1 est l'élément neutre : multiplier par 1 ne change pas le nombre."
    ),
    MULTIPLY_BY_ZERO(
        title = "Multiplication par 0",
        shortFormula = "a × 0 = 0",
        summary = "0 est l'élément absorbant : tout nombre multiplié par 0 donne toujours 0."
    ),
    ASSOCIATIVITY(
        title = "Associativité",
        shortFormula = "(a × b) × c = a × (b × c)",
        summary = "On peut regrouper les facteurs différemment sans changer le produit."
    ),
    DISTRIBUTIVITY(
        title = "Distributivité",
        shortFormula = "a × (b + c) = (a × b) + (a × c)",
        summary = "On peut décomposer un grand nombre pour calculer mentalement plus vite."
    ),
    POWERS_OF_TEN(
        title = "Multiplier par 10, 100 et 1 000",
        shortFormula = "a × 10, a × 100, a × 1 000",
        summary = "Pour multiplier un entier par 10, 100 ou 1 000, on ajoute respectivement 1, 2 ou 3 zéros."
    )
}

data class LevelInfo(
    val levelNumber: Int,
    val title: String,
    val minPoints: Int,
    val nextLevelPoints: Int?,
    val progressFraction: Float
)

data class BadgeInfo(
    val id: String,
    val title: String,
    val description: String,
    val unlocked: Boolean,
    val progressLabel: String
)

object MathEngine {

    fun formatFrenchNumber(number: Int): String {
        val sign = if (number < 0) "-" else ""
        val digits = abs(number).toString()
        if (digits.length <= 3) return "$sign$digits"
        val sb = StringBuilder()
        val rem = digits.length % 3
        for (i in digits.indices) {
            if (i > 0 && (i - rem) % 3 == 0) {
                sb.append('\u00A0')
            }
            sb.append(digits[i])
        }
        return "$sign$sb"
    }

    fun generateTableRows(table: Int, maxMultiplier: Int): List<Pair<Int, Int>> {
        val upper = maxMultiplier.coerceIn(1, 20)
        return (1..upper).map { multiplier -> multiplier to (table * multiplier) }
    }

    fun generateQuestion(
        selectedTables: Set<Int>,
        maxMultiplier: Int = 12,
        includeSpecialRules: Boolean = false,
        previousPair: Pair<Int, Int>? = null,
        random: Random = Random.Default
    ): MultiplicationQuestion {
        val tables = if (selectedTables.isEmpty()) (1..12).toList() else selectedTables.sorted()
        val upperMultiplier = maxMultiplier.coerceIn(1, 20)

        var chosenA = tables[random.nextInt(tables.size)]
        var chosenB = random.nextInt(1, upperMultiplier + 1)
        var ruleLabel = "Table de $chosenA"

        if (includeSpecialRules && random.nextInt(100) < 35) {
            var attempts = 0
            do {
                when (random.nextInt(3)) {
                    0 -> {
                        chosenA = random.nextInt(1, 21)
                        chosenB = listOf(10, 100, 1000)[random.nextInt(3)]
                        ruleLabel = "Multiplication par ${formatFrenchNumber(chosenB)}"
                    }
                    1 -> {
                        chosenA = random.nextInt(1, 21)
                        chosenB = 0
                        ruleLabel = "Multiplication par 0"
                    }
                    else -> {
                        chosenA = random.nextInt(1, 21)
                        chosenB = 1
                        ruleLabel = "Multiplication par 1"
                    }
                }
                attempts++
            } while (previousPair != null && (chosenA to chosenB) == previousPair && attempts < 10)
        } else {
            var attempts = 0
            while (previousPair != null && (chosenA to chosenB) == previousPair && attempts < 10) {
                chosenA = tables[random.nextInt(tables.size)]
                chosenB = random.nextInt(1, upperMultiplier + 1)
                attempts++
            }
            ruleLabel = when {
                chosenA == 0 || chosenB == 0 -> "Multiplication par 0"
                chosenA == 1 || chosenB == 1 -> "Multiplication par 1"
                chosenB == 10 || chosenA == 10 -> "Multiplication par 10"
                else -> "Table de $chosenA"
            }
        }

        return MultiplicationQuestion(
            a = chosenA,
            b = chosenB,
            options = generateOptions(chosenA, chosenB, random),
            ruleLabel = ruleLabel
        )
    }

    fun generateQuizQuestions(
        count: Int,
        selectedTables: Set<Int>,
        maxMultiplier: Int = 12,
        includeSpecialRules: Boolean = false,
        random: Random = Random.Default
    ): List<MultiplicationQuestion> {
        val list = mutableListOf<MultiplicationQuestion>()
        var prev: Pair<Int, Int>? = null
        val seenPairs = mutableSetOf<Pair<Int, Int>>()
        val targetCount = count.coerceIn(1, 50)

        repeat(targetCount) {
            var q = generateQuestion(
                selectedTables = selectedTables,
                maxMultiplier = maxMultiplier,
                includeSpecialRules = includeSpecialRules,
                previousPair = prev,
                random = random
            )
            var tries = 0
            while (seenPairs.contains(q.a to q.b) && tries < 15) {
                q = generateQuestion(
                    selectedTables = selectedTables,
                    maxMultiplier = maxMultiplier,
                    includeSpecialRules = includeSpecialRules,
                    previousPair = prev,
                    random = random
                )
                tries++
            }
            seenPairs.add(q.a to q.b)
            prev = q.a to q.b
            list.add(q)
        }
        return list
    }

    fun generateOptions(a: Int, b: Int, random: Random = Random.Default): List<Int> {
        val correct = a * b
        val candidates = linkedSetOf<Int>()

        if (b in setOf(100, 1000) || a in setOf(100, 1000)) {
            val power = if (b in setOf(100, 1000)) b else a
            val base = if (b in setOf(100, 1000)) a else b
            candidates.add(base * (power / 10))
            candidates.add(base * power * 10)
            candidates.add((base + 1) * power)
            candidates.add((base - 1).coerceAtLeast(0) * power)
            candidates.add(correct + power / 10)
        } else if (correct == 0) {
            candidates.add(a.coerceAtLeast(1))
            candidates.add(b.coerceAtLeast(1))
            candidates.add(a + b + 1)
            candidates.add(1)
            candidates.add(2)
        } else if (b == 10 || a == 10) {
            val base = if (b == 10) a else b
            val pool = listOf(
                (base + 1) * 10,
                (base - 1).coerceAtLeast(0) * 10,
                base * 10 + base,
                (base * 10 - base).coerceAtLeast(1),
                base * 10 + 1,
                base * 100
            ).filter { it >= 0 && it != correct }
            candidates.addAll(pool.shuffled(random))
        } else {
            val rawPool = listOf(
                a * (b + 1),
                a * (b - 1),
                (a + 1) * b,
                (a - 1) * b,
                correct + a.coerceAtLeast(1),
                correct - a.coerceAtLeast(1),
                correct + b.coerceAtLeast(1),
                correct - b.coerceAtLeast(1),
                correct + 1,
                correct - 1,
                correct + 2,
                correct + 10
            ).filter { it >= 0 && it != correct }
            candidates.addAll(rawPool.shuffled(random))
        }

        val distractors = candidates.filter { it >= 0 && it != correct }.take(3).toMutableList()
        var offset = 1
        while (distractors.size < 3) {
            val candidate = correct + offset
            if (candidate != correct && candidate !in distractors) {
                distractors.add(candidate)
            }
            offset++
        }

        return (distractors + correct).shuffled(random)
    }

    fun buildVisualAdditionText(groups: Int, itemsPerGroup: Int): String {
        val result = groups * itemsPerGroup
        return when {
            groups == 0 -> "0 × ${formatFrenchNumber(itemsPerGroup)} = 0 (aucun groupe)"
            itemsPerGroup == 0 -> "$groups × 0 = 0 ($groups groupes vides)"
            groups == 1 -> "1 × ${formatFrenchNumber(itemsPerGroup)} = ${formatFrenchNumber(result)}"
            else -> {
                val sumExpr = List(groups) { formatFrenchNumber(itemsPerGroup) }.joinToString(" + ")
                "$groups × ${formatFrenchNumber(itemsPerGroup)} = $sumExpr = ${formatFrenchNumber(result)}"
            }
        }
    }

    /**
     * Returns cumulative steps for animating repeated addition:
     * e.g. for 3 x 4 -> listOf(4, 8, 12).
     */
    fun repeatedAdditionSteps(groups: Int, itemsPerGroup: Int): List<Int> {
        if (groups <= 0) return emptyList()
        return (1..groups).map { step -> step * itemsPerGroup }
    }

    fun spokenQuestionPrompt(a: Int, b: Int): String {
        return "Combien font ${formatFrenchNumber(a)} fois ${formatFrenchNumber(b)} ?"
    }

    fun generateSmartReviewQuestion(
        prioritizedPairs: List<Pair<Int, Int>>,
        fallbackTables: Set<Int> = (2..12).toSet(),
        previousPair: Pair<Int, Int>? = null,
        random: Random = Random.Default
    ): MultiplicationQuestion {
        val candidates = prioritizedPairs
            .filter { (a, b) -> a >= 0 && b >= 0 }
            .distinct()
        if (candidates.isNotEmpty()) {
            val nonRepeating = candidates.filter { it != previousPair }
            val pool = if (nonRepeating.isNotEmpty()) nonRepeating else candidates
            // Strongly favor top-priority missed facts (first 3 items) while still rotating
            val topPool = pool.take(3)
            val chosen = if (topPool.size == 1 || random.nextInt(100) < 75) {
                topPool[random.nextInt(topPool.size)]
            } else {
                pool[random.nextInt(pool.size)]
            }
            return MultiplicationQuestion(
                a = chosen.first,
                b = chosen.second,
                options = generateOptions(chosen.first, chosen.second, random),
                ruleLabel = "Révision ciblée • Table de ${chosen.first}"
            )
        }
        return generateQuestion(
            selectedTables = fallbackTables,
            maxMultiplier = 12,
            includeSpecialRules = false,
            previousPair = previousPair,
            random = random
        )
    }

    fun buildErrorExplanation(a: Int, b: Int): MultiplicationExplanation {
        val result = a * b
        val eq = "${formatFrenchNumber(a)} × ${formatFrenchNumber(b)} = ${formatFrenchNumber(result)}"

        return when {
            a == 0 || b == 0 -> MultiplicationExplanation(
                equation = eq,
                repeatedAddition = "$eq (multiplier par 0 donne toujours 0)",
                ruleTitle = "Règle du 0",
                ruleDetail = "Tout nombre multiplié par 0 est égal à 0."
            )
            a == 1 || b == 1 -> MultiplicationExplanation(
                equation = eq,
                repeatedAddition = eq,
                ruleTitle = "Règle du 1",
                ruleDetail = "Multiplier un nombre par 1 ne change pas sa valeur."
            )
            b in setOf(10, 100, 1000) -> {
                val zeros = when (b) {
                    10 -> "un zéro"
                    100 -> "deux zéros"
                    else -> "trois zéros"
                }
                MultiplicationExplanation(
                    equation = eq,
                    repeatedAddition = "${formatFrenchNumber(a)} × ${formatFrenchNumber(b)} = ${formatFrenchNumber(result)}",
                    ruleTitle = "Astuce ×${formatFrenchNumber(b)}",
                    ruleDetail = "On garde ${formatFrenchNumber(a)} et on ajoute $zeros à droite."
                )
            }
            a in setOf(10, 100, 1000) -> {
                val zeros = when (a) {
                    10 -> "un zéro"
                    100 -> "deux zéros"
                    else -> "trois zéros"
                }
                MultiplicationExplanation(
                    equation = eq,
                    repeatedAddition = "${formatFrenchNumber(a)} × ${formatFrenchNumber(b)} = ${formatFrenchNumber(result)}",
                    ruleTitle = "Astuce ×${formatFrenchNumber(a)}",
                    ruleDetail = "Par commutativité, on garde ${formatFrenchNumber(b)} et on ajoute $zeros à droite."
                )
            }
            b <= 12 -> {
                val repeated = List(b) { formatFrenchNumber(a) }.joinToString(" + ")
                MultiplicationExplanation(
                    equation = eq,
                    repeatedAddition = "$a × $b = $repeated = ${formatFrenchNumber(result)}",
                    ruleTitle = "Addition répétée & Commutativité",
                    ruleDetail = "C'est $a additionné $b fois (et grâce à la commutativité, $a × $b = $b × $a)."
                )
            }
            else -> {
                val tens = (b / 10) * 10
                val units = b % 10
                if (units == 0) {
                    val factorOfTen = b / 10
                    val step1 = a * factorOfTen
                    MultiplicationExplanation(
                        equation = eq,
                        repeatedAddition = "$a × $b = ($a × $factorOfTen) × 10 = ${formatFrenchNumber(step1)} × 10 = ${formatFrenchNumber(result)}",
                        ruleTitle = "Associativité & ×10",
                        ruleDetail = "On calcule d'abord $a × $factorOfTen = ${formatFrenchNumber(step1)}, puis on multiplie par 10."
                    )
                } else {
                    val part1 = a * tens
                    val part2 = a * units
                    MultiplicationExplanation(
                        equation = eq,
                        repeatedAddition = "$a × $b = ($a × $tens) + ($a × $units) = ${formatFrenchNumber(part1)} + ${formatFrenchNumber(part2)} = ${formatFrenchNumber(result)}",
                        ruleTitle = "Distributivité",
                        ruleDetail = "On décompose $b en $tens + $units pour calculer plus facilement."
                    )
                }
            }
        }
    }

    fun calculateLevel(points: Int): LevelInfo {
        val tiers = listOf(
            0 to "Apprenti Curieux",
            100 to "Explorateur des Tables",
            300 to "Calculateur Agile",
            650 to "Virtuose des Nombres",
            1200 to "Maître Multiplicateur",
            2000 to "Légende des Maths"
        )
        var currentIndex = 0
        for (i in tiers.indices) {
            if (points >= tiers[i].first) {
                currentIndex = i
            }
        }
        val (minPts, title) = tiers[currentIndex]
        val nextPts = tiers.getOrNull(currentIndex + 1)?.first
        val fraction = if (nextPts == null) {
            1f
        } else {
            ((points - minPts).toFloat() / (nextPts - minPts).toFloat()).coerceIn(0f, 1f)
        }
        return LevelInfo(
            levelNumber = currentIndex + 1,
            title = title,
            minPoints = minPts,
            nextLevelPoints = nextPts,
            progressFraction = fraction
        )
    }

    fun calculateAccuracyPercent(correct: Int, total: Int): Int {
        if (total <= 0) return 0
        return ((correct.coerceIn(0, total) * 100f) / total.toFloat()).roundToInt()
    }

    fun calculateStarsForAccuracy(accuracyPercent: Int): Int = when {
        accuracyPercent >= 90 -> 3
        accuracyPercent >= 75 -> 2
        accuracyPercent >= 50 -> 1
        else -> 0
    }

    fun calculateStarsForChallenge(correctCount: Int): Int = when {
        correctCount >= 20 -> 3
        correctCount >= 10 -> 2
        correctCount >= 5 -> 1
        else -> 0
    }

    fun formatDuration(seconds: Int): String {
        val safe = seconds.coerceAtLeast(0)
        val min = safe / 60
        val sec = safe % 60
        return "%02d:%02d".format(min, sec)
    }

    fun encouragingMessage(accuracyPercent: Int, isNewRecord: Boolean = false): String = when {
        isNewRecord -> "Incroyable ! Nouveau record personnel battu !"
        accuracyPercent == 100 -> "Score parfait ! Tu maîtrises tes tables comme un champion !"
        accuracyPercent >= 85 -> "Bravo ! Excellent travail, continue sur cette lancée !"
        accuracyPercent >= 70 -> "Très bien joué ! Encore un petit effort pour atteindre la perfection."
        accuracyPercent >= 50 -> "Bon début ! Revois les quelques erreurs et tu vas vite progresser."
        else -> "Ne lâche rien ! Chaque erreur t'aide à mieux mémoriser tes tables."
    }

    fun instantCorrectPraise(streak: Int): String = when {
        streak >= 10 -> "Série de $streak ! Tu es inarrêtable !"
        streak >= 5 -> "Super série de $streak bonnes réponses !"
        streak >= 3 -> "Génial ! $streak d'affilée !"
        else -> listOf(
            "Bravo, c'est exact !",
            "Bien joué !",
            "Parfait !",
            "Excellent calcul !"
        )[streak.coerceAtLeast(0) % 4]
    }
}
