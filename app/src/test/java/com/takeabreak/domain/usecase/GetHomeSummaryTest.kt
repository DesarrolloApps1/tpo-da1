package com.takeabreak.domain.usecase

import com.takeabreak.domain.model.BreakSession
import com.takeabreak.domain.model.BreakStatus
import com.takeabreak.domain.model.RedemptionStatus
import com.takeabreak.testing.FakeBreakRepository
import com.takeabreak.testing.FakePointsRepository
import com.takeabreak.testing.FakeRedemptionRepository
import com.takeabreak.testing.FakeRewardRepository
import com.takeabreak.testing.FakeSettingsRepository
import com.takeabreak.testing.redemption
import com.takeabreak.testing.reward
import java.time.LocalDate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class GetHomeSummaryTest {

    private val today = LocalDate.parse("2026-11-12")
    private val breaks = FakeBreakRepository()
    private val points = FakePointsRepository()
    private val rewards = FakeRewardRepository()
    private val redemptions = FakeRedemptionRepository()
    private val getHomeSummary = GetHomeSummary(
        breaks, redemptions, rewards, FakeSettingsRepository(), points, today = { today },
    )

    private fun session(daysAgo: Long, points: Int) = today.minusDays(daysAgo).atTime(15, 0).let {
        BreakSession(it, it.plusMinutes(points.toLong()), points, points, if (points > 0) BreakStatus.VALID else BreakStatus.TOO_SHORT)
    }

    @Test
    fun `sin sincronizar el saldo se calcula en el telefono y todo queda por confirmar`() = runTest {
        breaks.sessions.value = listOf(session(0, 60), session(1, 40))

        val summary = getHomeSummary().first()

        assertEquals(100, summary.balance)
        assertEquals(100, summary.pendingPoints)
        assertEquals(0, summary.spendable)
    }

    @Test
    fun `el saldo es el del servidor mas lo que todavia no se informo`() = runTest {
        breaks.sessions.value = listOf(session(1, 40), session(0, 60))
        points.lastKnownBalance.value = 300
        points.reportedDays.value = mapOf(today.minusDays(1) to 40, today to 20)

        val summary = getHomeSummary().first()

        assertEquals(40, summary.pendingPoints) // hoy: 60 ganados, 20 informados
        assertEquals(300, summary.spendable)
        assertEquals(340, summary.balance)
    }

    @Test
    fun `lo que alcanza se calcula con el saldo confirmado`() = runTest {
        rewards.rewards.value = listOf(reward("cafe", points = 100), reward("yoga", points = 300))
        breaks.sessions.value = listOf(session(0, 200))
        points.lastKnownBalance.value = 150

        val summary = getHomeSummary().first()

        assertEquals(listOf("cafe"), summary.affordable.map { it.id })
    }

    @Test
    fun `puntos de hoy y racha`() = runTest {
        breaks.sessions.value = listOf(session(0, 60), session(0, 0), session(1, 30), session(2, 45), session(4, 50))

        val summary = getHomeSummary().first()

        assertEquals(60, summary.pointsToday)
        assertEquals(3, summary.streakDays)
    }

    @Test
    fun `sin sincronizar un canje devuelto vuelve al saldo`() = runTest {
        breaks.sessions.value = listOf(session(1, 200))
        redemptions.redemptions.value = listOf(
            redemption("usado", points = 50, status = RedemptionStatus.USED),
            redemption("devuelto", points = 80, status = RedemptionStatus.REFUNDED),
        )

        assertEquals(150, getHomeSummary().first().balance)
    }

    @Test
    fun `sin meta elegida se sugiere el premio mas barato que todavia no alcanza`() = runTest {
        rewards.rewards.value = listOf(reward("cafe", points = 100), reward("libro", points = 400), reward("yoga", points = 300))
        points.lastKnownBalance.value = 150

        val summary = getHomeSummary().first()

        assertEquals("yoga", summary.goal?.id)
        assertEquals(true, summary.goalSuggested)
    }

    @Test
    fun `la meta elegida tiene prioridad sobre la sugerida`() = runTest {
        rewards.rewards.value = listOf(reward("cafe", points = 100), reward("yoga", points = 300))
        val settings = FakeSettingsRepository().apply { goalRewardId.value = "cafe" }
        val withGoal = GetHomeSummary(breaks, redemptions, rewards, settings, points, today = { today })

        val summary = withGoal().first()

        assertEquals("cafe", summary.goal?.id)
        assertEquals(false, summary.goalSuggested)
    }

    @Test
    fun `minutos de la semana desde el lunes`() = runTest {
        // 2026-11-12 es jueves: cuentan jueves, miércoles y lunes, no el domingo anterior
        breaks.sessions.value = listOf(session(0, 60), session(1, 30), session(3, 20), session(4, 50))

        assertEquals(110, getHomeSummary().first().weekMinutes)
    }
}
