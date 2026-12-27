package com.lucas.amorimscore.engine

import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

/**
 * Motor estatistico de futebol.
 * Usa Poisson com forca de ataque/defesa derivada dos ultimos jogos reais.
 * Nao usa odds de casas de aposta.
 */
object FootballEngine {

    data class TeamForm(
        val matches: Int,
        val goalsFor: Double,
        val goalsAgainst: Double,
        val homeGoalsFor: Double,
        val homeGoalsAgainst: Double,
        val awayGoalsFor: Double,
        val awayGoalsAgainst: Double,
        val cornersAvg: Double,
        val cardsAvg: Double,
        val shotsAvg: Double,
        val shotsOnTargetAvg: Double,
        val possessionAvg: Double
    )

    data class MatchProbabilities(
        val homeWin: Double,
        val draw: Double,
        val awayWin: Double,
        val over05: Double,
        val over15: Double,
        val over25: Double,
        val over35: Double,
        val btts: Double,
        val expectedHomeGoals: Double,
        val expectedAwayGoals: Double,
        val cornersOver95: Double,
        val cardsOver45: Double,
        val homeGoals1stHalf: Double,
        val awayGoals1stHalf: Double,
        val sampleHome: Int,
        val sampleAway: Int,
        val reliable: Boolean
    )

    private const val MIN_SAMPLE = 5
    private const val MAX_GOALS = 10

    fun analyze(home: TeamForm, away: TeamForm): MatchProbabilities? {
        if (home.matches < MIN_SAMPLE || away.matches < MIN_SAMPLE) return null

        // Forca de ataque/defesa relativa a media da liga (aproximada 1.35 gols/time)
        val leagueAvg = 1.35
        val homeAttack = (home.goalsFor / home.matches) / leagueAvg
        val homeDefense = (home.goalsAgainst / home.matches) / leagueAvg
        val awayAttack = (away.goalsFor / away.matches) / leagueAvg
        val awayDefense = (away.goalsAgainst / away.matches) / leagueAvg

        // Vantagem de casa: usa desempenho em casa do mandante e fora do visitante
        val homeAdv = if (home.matches > 0) (home.homeGoalsFor / home.matches) / max(home.goalsFor / home.matches, 0.1) else 1.0
        val awayAdv = if (away.matches > 0) (away.awayGoalsFor / away.matches) / max(away.goalsFor / away.matches, 0.1) else 1.0

        val lambdaHome = max(0.2, leagueAvg * homeAttack * awayDefense * min(1.4, max(0.7, homeAdv)))
        val lambdaAway = max(0.2, leagueAvg * awayAttack * homeDefense * min(1.3, max(0.7, awayAdv)))

        // Matriz Poisson
        val pHome = DoubleArray(MAX_GOALS + 1) { poisson(it, lambdaHome) }
        val pAway = DoubleArray(MAX_GOALS + 1) { poisson(it, lambdaAway) }

        var homeWin = 0.0
        var draw = 0.0
        var awayWin = 0.0
        var over05 = 0.0
        var over15 = 0.0
        var over25 = 0.0
        var over35 = 0.0
        var btts = 0.0

        for (i in 0..MAX_GOALS) {
            for (j in 0..MAX_GOALS) {
                val p = pHome[i] * pAway[j]
                val total = i + j
                if (i > j) homeWin += p
                else if (i == j) draw += p
                else awayWin += p
                if (total > 0) over05 += p
                if (total > 1) over15 += p
                if (total > 2) over25 += p
                if (total > 3) over35 += p
                if (i > 0 && j > 0) btts += p
            }
        }

        // Normaliza (truncamento em 10 gols)
        val sum = homeWin + draw + awayWin
        homeWin /= sum; draw /= sum; awayWin /= sum

        // Escanteios e cartoes: aproximacao por media combinada com Poisson
        val cornersAvg = (home.cornersAvg + away.cornersAvg) / 2.0
        val cardsAvg = (home.cardsAvg + away.cardsAvg) / 2.0
        val cornersOver95 = 1.0 - poissonCdf((cornersAvg * 2).coerceIn(0.0, 30.0), 9)
        val cardsOver45 = 1.0 - poissonCdf(cardsAvg.coerceIn(0.0, 12.0), 4)

        // Gols no 1o tempo: ~45% do total esperado
        val home1st = lambdaHome * 0.45
        val away1st = lambdaAway * 0.45

        return MatchProbabilities(
            homeWin = homeWin, draw = draw, awayWin = awayWin,
            over05 = over05, over15 = over15, over25 = over25, over35 = over35,
            btts = btts,
            expectedHomeGoals = lambdaHome, expectedAwayGoals = lambdaAway,
            cornersOver95 = cornersOver95, cardsOver45 = cardsOver45,
            homeGoals1stHalf = home1st, awayGoals1stHalf = away1st,
            sampleHome = home.matches, sampleAway = away.matches,
            reliable = home.matches >= 10 && away.matches >= 10
        )
    }

    private fun poisson(k: Int, lambda: Double): Double {
        if (lambda <= 0.0) return if (k == 0) 1.0 else 0.0
        return exp(-lambda) * lambda.pow(k.toDouble()) / factorial(k)
    }

    private fun poissonCdf(lambda: Double, maxK: Int): Double {
        var sum = 0.0
        for (k in 0..maxK) sum += poisson(k, lambda)
        return sum
    }

    private fun factorial(n: Int): Double {
        var r = 1.0
        for (i in 2..n) r *= i
        return r
    }
}