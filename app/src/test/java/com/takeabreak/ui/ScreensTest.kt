package com.takeabreak.ui

import android.app.Application
import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import com.takeabreak.domain.model.BreakSession
import com.takeabreak.domain.model.BreakStatus
import com.takeabreak.domain.model.BusinessCategory
import com.takeabreak.domain.model.RedemptionStatus
import com.takeabreak.domain.model.Reward
import com.takeabreak.domain.usecase.GetHomeSummary
import com.takeabreak.domain.usecase.GetRedemptions
import com.takeabreak.domain.usecase.GetRewards
import com.takeabreak.domain.usecase.SetGoal
import com.takeabreak.presentation.code.CodeViewModel
import com.takeabreak.presentation.explore.ExploreViewModel
import com.takeabreak.presentation.home.HomeViewModel
import com.takeabreak.presentation.redemptions.RedemptionsViewModel
import com.takeabreak.presentation.reward.RewardDetailViewModel
import com.takeabreak.testing.FakeBreakRepository
import com.takeabreak.testing.FakeNetworkMonitor
import com.takeabreak.testing.FakePointsRepository
import com.takeabreak.testing.FakeRedemptionRepository
import com.takeabreak.testing.FakeRewardRepository
import com.takeabreak.testing.FakeSettingsRepository
import com.takeabreak.testing.redemption
import com.takeabreak.testing.reward
import com.takeabreak.ui.screens.CodeScreen
import com.takeabreak.ui.screens.ExploreScreen
import com.takeabreak.ui.screens.HomeScreen
import com.takeabreak.ui.screens.RedemptionsScreen
import com.takeabreak.ui.screens.RewardDetailScreen
import com.takeabreak.ui.theme.TakeABreakTheme
import java.io.File
import kotlinx.coroutines.flow.flowOf
import java.time.Instant
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

// Pantallas del rediseño (frames 08, 13, 17, 20 y 26) con ViewModels reales y repositorios falsos.
// Cada test deja una captura en app/build/outputs/screens para revisar el diseño sin emulador
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
// Application vacía: la real arranca WorkManager y acá cada pantalla recibe su ViewModel con fakes
@Config(sdk = [35], qualifiers = "w360dp-h800dp-xxhdpi", application = Application::class)
class ScreensTest {

    @get:Rule
    val compose = createComposeRule()

    private val today = LocalDate.now()
    private val breaks = FakeBreakRepository()
    private val rewards = FakeRewardRepository()
    private val redemptions = FakeRedemptionRepository()
    private val settings = FakeSettingsRepository()
    private val points = FakePointsRepository()
    private val network = FakeNetworkMonitor()
    private val home = GetHomeSummary(breaks, redemptions, rewards, settings, points, today = { today })

    private fun item(id: String, title: String, business: String, category: BusinessCategory, points: Int): Reward =
        reward(id, points).let { it.copy(title = title, business = it.business.copy(name = business, category = category)) }

    private val cafe = item("cafe", "Café + medialuna", "Café Pausa", BusinessCategory.COFFEE, 120)
    private val helado = item("helado", "Cucurucho simple", "Heladería Fría", BusinessCategory.ICE_CREAM, 90)
    private val yoga = item("yoga", "Clase de prueba", "Yoga Calma", BusinessCategory.WELLNESS, 400)
    private val libro = item("libro", "10 % en un libro", "Librería Hoja", BusinessCategory.BOOKS, 180)

    private fun withBalance(balance: Int) {
        rewards.rewards.value = listOf(cafe, helado, yoga, libro)
        points.lastKnownBalance.value = balance
        val start = today.atTime(15, 0)
        breaks.sessions.value = listOf(BreakSession(start, start.plusMinutes(60), 60, 60, BreakStatus.VALID))
        points.reportedDays.value = mapOf(today to 60)
    }

    private fun show(name: String, content: @Composable () -> Unit) {
        compose.setContent { TakeABreakTheme { content() } }
        compose.waitForIdle()
        save(name)
    }

    private fun save(name: String) {
        val dir = File("build/outputs/screens").apply { mkdirs() }
        File(dir, "$name.png").outputStream().use {
            compose.onRoot().captureToImage().asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, it)
        }
    }

    @Test
    fun `inicio muestra el saldo, la meta sugerida, la racha y lo que alcanza`() {
        withBalance(340)

        show("08-inicio") { HomeScreen(onRewardClick = {}, viewModel = HomeViewModel(home, network)) }

        compose.onNodeWithText("Tus puntos", substring = true, useUnmergedTree = true).assertExists()
        compose.onNodeWithText("Próxima meta").assertIsDisplayed()
        compose.onNodeWithText("Clase de prueba · Yoga Calma").assertIsDisplayed()
        compose.onNodeWithText("Faltan 60 pts ≈ 1 h de break").assertIsDisplayed()
        compose.onNodeWithText("Racha").assertIsDisplayed()
        compose.onNodeWithText("Te alcanza hoy").assertIsDisplayed()
    }

    @Test
    fun `detalle con saldo dice cuanto queda y fija la meta desde la bandera`() {
        withBalance(340)
        val vm = RewardDetailViewModel("cafe", GetRewards(rewards), home, SetGoal(settings), network)

        show("17-detalle") { RewardDetailScreen(onRedeem = {}, viewModel = vm) }

        compose.onNodeWithText("Te alcanza").assertIsDisplayed()
        compose.onNodeWithText("Después del canje te quedan 220 pts").assertIsDisplayed()
        compose.onNodeWithText("Canjear por 120 pts").assertIsEnabled()

        compose.onNodeWithContentDescription("Fijar como meta").performClick()
        compose.waitForIdle()
        assertEquals("cafe", settings.goalRewardId.value)
    }

    @Test
    fun `detalle sin saldo dice cuanto falta y no deja canjear`() {
        withBalance(340)
        val vm = RewardDetailViewModel("yoga", GetRewards(rewards), home, SetGoal(settings), network)

        show("18-detalle-insuficiente") { RewardDetailScreen(onRedeem = {}, viewModel = vm) }

        compose.onNodeWithText("Faltan 60 pts").assertIsDisplayed()
        compose.onNodeWithText("Canjear por 400 pts").assertIsNotEnabled()
    }

    @Test
    fun `codigo activo con QR, cuenta regresiva y aviso de brillo`() {
        withBalance(340)
        val active = redemption("a").copy(rewardId = "cafe", code = "K7QM2X", expiresAt = Instant.now().plusSeconds(582))
        redemptions.redemptions.value = listOf(active)
        val vm = CodeViewModel("a", GetRedemptions(redemptions), GetRewards(rewards), network)
        // La cuenta regresiva y el punto que late no terminan nunca: el reloj se avanza a mano
        compose.mainClock.autoAdvance = false

        compose.setContent { TakeABreakTheme { CodeScreen(onDeliver = {}, onDone = {}, viewModel = vm) } }
        compose.mainClock.advanceTimeBy(500)
        save("20-codigo")

        compose.onNodeWithText("K7Q·M2X").assertExists()
        compose.onNodeWithContentDescription("Código QR del canje K7QM2X").assertExists()
        compose.onNodeWithText("Vence en", substring = true).assertExists()
        compose.onNodeWithText("Subimos el brillo para que se lea bien").assertExists()
    }

    @Test
    fun `mis canjes separa activos y anteriores y Mostrar abre el codigo`() {
        withBalance(340)
        val active = redemption("a").copy(rewardId = "cafe", code = "K7QM2X", expiresAt = Instant.now().plusSeconds(490))
        val used = redemption("u", status = RedemptionStatus.USED).copy(rewardId = "libro")
        val refunded = redemption("r", status = RedemptionStatus.REFUNDED).copy(rewardId = "yoga")
        redemptions.redemptions.value = listOf(used, active, refunded)
        var shown: String? = null
        compose.mainClock.autoAdvance = false

        compose.setContent {
            TakeABreakTheme {
                RedemptionsScreen(
                    onShowClick = { shown = it },
                    viewModel = RedemptionsViewModel(GetRedemptions(redemptions), GetRewards(rewards), network),
                )
            }
        }
        compose.mainClock.advanceTimeBy(500)
        save("26-mis-canjes")

        compose.onNodeWithText("ACTIVOS").assertExists()
        compose.onNodeWithText("ANTERIORES").assertExists()
        compose.onNodeWithText("Usado").assertExists()
        compose.onNodeWithText("Devuelto").assertExists()
        compose.onNodeWithText("Mostrar").performClick()
        compose.mainClock.advanceTimeBy(100)
        assertEquals("a", shown)
    }

    @Test
    fun `explorar busca sin tildes y filtra por tipo de comercio`() {
        withBalance(340)
        val vm = ExploreViewModel(GetRewards(rewards), network, spendable = flowOf(340))

        show("13-explorar") { ExploreScreen(onRewardClick = {}, viewModel = vm) }

        compose.onNodeWithText("4 premios cerca").assertIsDisplayed()
        compose.onNodeWithText("Librerías").performClick()
        compose.onNodeWithText("1 premio cerca").assertIsDisplayed()

        compose.onNodeWithText("Todo").performClick()
        compose.onNode(hasSetTextAction()).performTextInput("cafe")
        compose.waitForIdle()
        compose.onNodeWithText("Café + medialuna").assertIsDisplayed()
        compose.onNodeWithText("Clase de prueba").assertDoesNotExist()
    }
}
