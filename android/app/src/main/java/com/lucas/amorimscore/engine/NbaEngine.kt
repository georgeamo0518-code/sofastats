package com.lucas.amorimscore.engine

import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.sqrt

/**
 * Motor estatistico de NBA.
 * Projeta estatisticas de jogador a partir dos ultimos jogos reais.
 * Usa media ponderada recente + desvio padrao para probabilidade de linha.
 */
object NbaEngine {

    data class PlayerGame(
        val points: Int,
        val rebounds: Int,
        val assists: Int,
        val threes: Int,
        val steals: Int,
        val blocks: Int,
        val minutes: Double,
        val isHome: Boolean
    )

    data class PlayerProjection(
        val pointsAvg5: Double,
        val pointsAvg10: Double,
        val pointsSeason: Double,
        val reboundsAvg5: Double,
        val reboundsAvg10: Double,
        val assistsAvg5: Double,
        val assistsAvg10: Double,
        val threesAvg5: Double,
        val stealsAvg5: Double,
        val blocksAvg5: Double,
        val praAvg5: Double,
        val minutesAvg: Double,
        val homeAvg: Double,
        val awayAvg: Double,
        val projectedPoints: Double,
        val projectedRebounds: Double,
        val projectedAssists: Double,
        val sample: Int,
        val reliable: Boolean,
        val lineProbabilities: Map<Double, Double>
    )

    private const val MIN_SAMPLE = 3

    fun project(games: List<PlayerGame>, line: Double = 19.5): PlayerProjection? {
        if (games.size < MIN_SAMPLE) return null
        val recent = games.takeLast(10)
        val last5 = recent.takeLast(5)

        val pts5 = last5.map { it.points }.average()
        val pts10 = recent.map { it.points }.average()
        val ptsSeason = games.map { it.points }.average()
        val reb5 = last5.map { it.rebounds }.average()
        val reb10 = recent.map { it.rebounds }.average()
        val ast5 = last5.map { it.assists }.average()
        val ast10 = recent.map { it.assists }.average()
        val threes5 = last5.map { it.threes }.average()
        val steals5 = last5.map { it.steals }.average()
        val blocks5 = last5.map { it.blocks }.average()
        val pra5 = last5.map { it.points + it.rebounds + it.assists }.average()
        val minutesAvg = recent.map { it.minutes }.average()

        val homeGames = recent.filter { it.isHome }
        val awayGames = recent.filter { !it.isHome }
        val homeAvg = if (homeGames.isNotEmpty()) homeGames.map { it.points }.average() else pts10
        val awayAvg = if (awayGames.isNotEmpty()) awayGames.map { it.points }.average() else pts10

        // Projecao: 60% ultimos 5 + 30% ultimos 10 + 10% temporada
        val projectedPoints = pts5 * 0.6 + pts10 * 0.3 + ptsSeason * 0.1
        val projectedRebounds = reb5 * 0.6 + reb10 * 0.4
        val projectedAssists = ast5 * 0.6 + ast10 * 0.4

        // Desvio padrao dos pontos (ultimos 10)
        val mean = pts10
        val variance = recent.map { (it.points - mean) * (it.points - mean) }.average()
        val sd = sqrt(variance.coerceAtLeast(0.01))

        // Probabilidade aproximada de superar linhas usando normal
        val lines = listOf(line - 5.0, line, line + 5.0, line + 10.0)
        val probs = lines.associateWith { l ->
            val z = (projectedPoints - l) / sd
            normalCdf(z)
        }

        return PlayerProjection(
            pointsAvg5 = pts5, pointsAvg10 = pts10, pointsSeason = ptsSeason,
            reboundsAvg5 = reb5, reboundsAvg10 = reb10,
            assistsAvg5 = ast5, assistsAvg10 = ast10,
            threesAvg5 = threes5, stealsAvg5 = steals5, blocksAvg5 = blocks5,
            praAvg5 = pra5, minutesAvg = minutesAvg,
            homeAvg = homeAvg, awayAvg = awayAvg,
            projectedPoints = projectedPoints,
            projectedRebounds = projectedRebounds,
            projectedAssists = projectedAssists,
            sample = recent.size,
            reliable = recent.size >= 10,
            lineProbabilities = probs
        )
    }

    private fun normalCdf(z: Double): Double {
        // Aproximacao de Abramowitz-Stegun
        val t = 1.0 / (1.0 + 0.2316419 * abs(z))
        val d = 0.3989423 * exp(-z * z / 2.0)
        val p = d * t * (0.3193815 + t * (-0.3565638 + t * (1.781478 + t * (-1.821256 + t * 1.330274))))
        return if (z > 0) 1.0 - p else p
    }
}