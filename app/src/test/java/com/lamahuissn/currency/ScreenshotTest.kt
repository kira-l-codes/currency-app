package com.lamahuissn.currency

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.test.core.app.ApplicationProvider
import com.lamahuissn.currency.data.CountCodec
import com.lamahuissn.currency.data.CountState
import com.lamahuissn.currency.data.Metals
import com.lamahuissn.currency.data.Tick
import com.lamahuissn.currency.ui.ChartScreen
import com.lamahuissn.currency.ui.ChartUi
import com.lamahuissn.currency.ui.ConvertScreen
import com.lamahuissn.currency.ui.ConvertUi
import com.lamahuissn.currency.ui.MetalMotion
import com.lamahuissn.currency.ui.CountScreen
import com.lamahuissn.currency.ui.CurrencyTheme
import com.lamahuissn.currency.ui.KeypadSheet
import com.lamahuissn.currency.ui.MetalsSheet
import com.lamahuissn.currency.ui.NavTab
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.unit.dp
import java.io.File
import java.io.FileOutputStream

/**
 * The screens, rendered on the JVM and saved as PNGs.
 *
 * This exists because the app has no emulator in its build environment: every visual question used to
 * end with "install it and look". Robolectric renders the same composables the phone renders, so a
 * layout change shows up as a picture in CI — and a screenshot that changes unexpectedly is a
 * conversation, not a surprise release.
 *
 * The screens are fed fixed state, so these tests never touch the network.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w411dp-h891dp-xxhdpi")
class ScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    private val output: File
        get() = File(System.getProperty("screens.dir") ?: "build/outputs/screens").apply { mkdirs() }

    private fun shoot(name: String, settleMs: Long = 1_500) {
        // Let the entrance animations settle before the frame is taken.
        compose.mainClock.advanceTimeBy(settleMs)
        val bitmap = compose.onRoot().captureToImage().asAndroidBitmap()
        FileOutputStream(File(output, "$name.png")).use { stream ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
        }
    }

    /** A rate table in the app's own shape: units of that currency per 1 USD. */
    private val rates = mapOf(
        "USD" to 1.0,
        "LBP" to 89_550.64,
        "EGP" to 53.899,
        "TRY" to 50.063,
        "EUR" to 0.8905,
        "INR" to 94.469,
        "GBP" to 0.742,
        "SYP" to 13_002.0,
        "XAU" to Metals.perUsd(4037.80),
        "XAG" to Metals.perUsd(51.62),
    )

    private fun convertState() = ConvertUi(
        base = "USD",
        amount = 100.0,
        targets = listOf("LBP", "EGP", "TRY", "EUR", "INR", "GBP", "SYP", "XAU", "XAG"),
        pinned = listOf("LBP"),
        soundOn = true,
        usdTo = rates,
        updatedAt = 1_760_000_000_000,
        metalsAt = 1_760_000_000_000,
    )

    @Test
    fun convert() {
        compose.setContent {
            CurrencyTheme {
                ConvertScreen(
                    state = convertState(),
                    onRowTap = {},
                    onAdd = {},
                    onRemove = {},
                    onPin = {},
                    onMove = { _, _ -> },
                    onSort = {},
                    onReset = {},
                    onRefresh = {},
                    onToggleSound = {},
                    onSelectTab = {},
                )
            }
        }
        shoot("01-convert")
    }

    @Test
    fun count() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val seeded = CountState(
            bag = listOf("USD", "GBP", "LBP"),
            counts = mapOf(
                "USD" to mapOf(100L to 7, 20L to 4, 1L to 1),
                "GBP" to mapOf(50L to 3),
                "LBP" to mapOf(100_000L to 40),
            ),
            expected = 1_000.0,
            savedFingerprint = "",
        )
        context.getSharedPreferences("currency_count", Context.MODE_PRIVATE).edit()
            .putString("bag", seeded.bag.joinToString(","))
            .putString("counts", CountCodec.encodeStacks(seeded.counts))
            .putFloat("expected", seeded.expected.toFloat())
            .apply()

        compose.setContent {
            CurrencyTheme {
                CountScreen(
                    rates = rates,
                    ratesLive = true,
                    ratesUpdatedAt = 1_760_000_000_000,
                    onSelectTab = { _: NavTab -> },
                )
            }
        }
        shoot("02-count")
    }

    @Test
    fun goldSheet() {
        compose.setContent {
            CurrencyTheme {
                MetalsSheet(
                    code = "XAU",
                    rates = rates,
                    publishedAt = System.currentTimeMillis() - 20_000,
                    onDismiss = {},
                )
            }
        }
        shoot("03-gold")
    }

    @Test
    fun keypad() {
        compose.setContent {
            CurrencyTheme {
                KeypadSheet(
                    code = "USD",
                    initialAmount = 4_500.0,
                    onDismiss = {},
                    onConvert = {},
                )
            }
        }
        shoot("04-keypad")
    }

    /**
     * The gold row one moment after a publication moved it: the pill is tinted, the arrow is up, and
     * every other row is where it always was. This is the visual half of `PriceMotionTest`.
     */
    @Test
    fun metalFlash() {
        val now = System.currentTimeMillis()
        val state = convertState().copy(
            // The row draws from the table and the motion record describes the same publication.
            usdTo = rates + ("XAU" to Metals.perUsd(4041.10)),
            metalMotion = mapOf(
                "XAU" to MetalMotion(
                    ounceUsd = 4041.10,
                    atMs = now,
                    receivedAt = now,
                    tick = Tick.Up,
                    seq = 2,
                ),
            ),
        )
        compose.setContent {
            CurrencyTheme {
                ConvertScreen(
                    state = state,
                    onRowTap = {},
                    onAdd = {},
                    onRemove = {},
                    onPin = {},
                    onMove = { _, _ -> },
                    onSort = {},
                    onReset = {},
                    onRefresh = {},
                    onToggleSound = {},
                    onSelectTab = {},
                )
            }
        }
        // Long enough for the flash to start, short enough to be inside its 900 ms window.
        shoot("06-metal-flash", settleMs = 260)
    }

    @Test
    fun chart() {
        val points = (0 until 90).map { day ->
            com.lamahuissn.currency.data.Point(
                at = 1_752_000_000_000L + day * 86_400_000L,
                value = 1.08 + kotlin.math.sin(day / 9.0) * 0.02,
            )
        }
        compose.setContent {
            CurrencyTheme {
                ChartScreen(
                    state = ChartUi(base = "EUR", quote = "USD", period = "3M", points = points),
                    onPeriod = {},
                    onSwap = {},
                    onPickBase = {},
                    onPickQuote = {},
                    onSelectTab = {},
                )
            }
        }
        shoot("05-chart")
    }

    private val offer = com.lamahuissn.currency.data.ReleaseInfo(
        "1.9.8",
        "- Update from inside the app, no trip to GitHub\n- A card on the list when a new version is out\n- An Updates sheet in the list menu",
        "https://github.com/kira-l-codes/currency-app/releases/download/v1.9.8/app-release.apk", 1_526_784, null,
    )
    private val checked = java.time.LocalDateTime.of(2026, 11, 28, 9, 41).atZone(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()

    private fun sheet(state: com.lamahuissn.currency.data.UpdateUiState, name: String) {
        compose.setContent {
            CurrencyTheme {
                androidx.compose.foundation.layout.Box(androidx.compose.ui.Modifier.fillMaxSize()) {
                    ConvertScreen(
                        state = convertState(), onRowTap = {}, onAdd = {}, onRemove = {}, onPin = {}, onMove = { _, _ -> },
                        onSort = {}, onReset = {}, onRefresh = {}, onToggleSound = {}, onSelectTab = {},
                    )
                    com.lamahuissn.currency.ui.UpdateSheet(
                        state = state, auto = true, currentVersion = "1.9.7",
                        onAuto = {}, onCheck = {}, onInstall = {}, onCancel = {}, onDismiss = {},
                    )
                }
            }
        }
        shoot(name)
    }

    @Test
    fun updateBanner() {
        compose.setContent {
            CurrencyTheme {
                androidx.compose.foundation.layout.Box(androidx.compose.ui.Modifier.fillMaxSize()) {
                    ConvertScreen(
                        state = convertState(), onRowTap = {}, onAdd = {}, onRemove = {}, onPin = {}, onMove = { _, _ -> },
                        onSort = {}, onReset = {}, onRefresh = {}, onToggleSound = {}, onSelectTab = {},
                    )
                    com.lamahuissn.currency.ui.UpdateBanner(
                        info = offer, onUpdate = {}, onLater = {},
                        modifier = androidx.compose.ui.Modifier.align(androidx.compose.ui.Alignment.BottomCenter)
                            .padding(bottom = 112.dp),
                    )
                }
            }
        }
        shoot("10-update-banner")
    }

    @Test fun updatesFound() = sheet(com.lamahuissn.currency.data.UpdateUiState(com.lamahuissn.currency.data.UpdatePhase.AVAILABLE, offer, lastCheckedMs = checked), "11-updates-found")
    @Test fun updatesDownloading() = sheet(com.lamahuissn.currency.data.UpdateUiState(com.lamahuissn.currency.data.UpdatePhase.DOWNLOADING, offer, 838_861, 1_526_784, lastCheckedMs = checked), "12-updates-downloading")
    @Test fun updatesUpToDate() = sheet(com.lamahuissn.currency.data.UpdateUiState(com.lamahuissn.currency.data.UpdatePhase.UP_TO_DATE, null, lastCheckedMs = checked), "13-updates-up-to-date")

    @Test
    fun settings() {
        compose.setContent {
            CurrencyTheme {
                com.lamahuissn.currency.ui.SettingsScreen(
                    soundOn = true, onSound = {}, lbpManual = 89_500.0, onLbpSwitch = {}, onEditLbp = {}, onRestore = {},
                    updates = com.lamahuissn.currency.data.UpdateUiState(com.lamahuissn.currency.data.UpdatePhase.UP_TO_DATE, null, lastCheckedMs = checked),
                    auto = true, onAuto = {}, onCheck = {}, onOpenUpdates = {}, currentVersion = "1.9.7", onBack = {},
                )
            }
        }
        shoot("14-settings")
    }

    @Test
    fun menu() {
        compose.setContent {
            CurrencyTheme {
                androidx.compose.foundation.layout.Box(androidx.compose.ui.Modifier.fillMaxSize()) {
                    ConvertScreen(
                        state = convertState(), onRowTap = {}, onAdd = {}, onRemove = {}, onPin = {}, onMove = { _, _ -> },
                        onSort = {}, onReset = {}, onRefresh = {}, onToggleSound = {}, onSelectTab = {},
                    )
                    com.lamahuissn.currency.ui.OptionsSheet(
                        onDismiss = {},
                        options = listOf<Pair<String, () -> Unit>>("Reorder currencies" to {}, "Sort A \u2192 Z" to {}, "Sort by value" to {}, "Refresh rates" to {}, "Settings" to {}),
                    )
                }
            }
        }
        shoot("15-menu")
    }
}
