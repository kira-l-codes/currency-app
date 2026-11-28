package com.lamahuissn.currency

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.unit.dp
import com.lamahuissn.currency.data.UpdateController
import com.lamahuissn.currency.data.UpdatePhase
import com.lamahuissn.currency.data.UpdateStore
import com.lamahuissn.currency.ui.UpdateBanner
import com.lamahuissn.currency.ui.UpdateSheet
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import com.lamahuissn.currency.data.CurrencyCatalog
import com.lamahuissn.currency.ui.AddCurrencyScreen
import com.lamahuissn.currency.ui.AppViewModel
import com.lamahuissn.currency.ui.ChartScreen
import com.lamahuissn.currency.ui.ConvertScreen
import com.lamahuissn.currency.ui.CountScreen
import com.lamahuissn.currency.ui.CurrencyTheme
import com.lamahuissn.currency.ui.KeypadSheet
import com.lamahuissn.currency.ui.NavTab
import com.lamahuissn.currency.ui.PairPickerScreen
import com.lamahuissn.currency.ui.Sfx
import com.lamahuissn.currency.ui.SplashOverlay
import com.lamahuissn.currency.ui.markSplashSeen
import com.lamahuissn.currency.ui.rememberSplashVisible

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        Sfx.init(this)
        UpdateController.start(applicationContext)
        setContent {
            CurrencyTheme {
                Root()
            }
        }
    }

    /**
     * While the app is on screen, gold and silver tick live — those are the two numbers that move
     * during the day. The same instance the Compose tree uses, so the list updates in place; the
     * ticker is cancelled in onPause, so a pocketed phone polls nothing.
     */
    override fun onResume() {
        super.onResume()
        UpdateController.resumed(this)
        ViewModelProvider(this)[AppViewModel::class.java].startMetalsTicker()
    }

    override fun onPause() {
        super.onPause()
        ViewModelProvider(this)[AppViewModel::class.java].stopMetalsTicker()
    }
}

@Composable
private fun Root(viewModel: AppViewModel = viewModel()) {
    val convert by viewModel.convert.collectAsState()
    val chart by viewModel.chart.collectAsState()

    // Only the app's own switch decides now: gating on the phone's "Touch sounds" setting is what
    // silenced the tick, because that switch is off by default.
    LaunchedEffect(convert.soundOn) {
        Sfx.setEnabled(convert.soundOn)
    }

    // The splash plays on a cold start only: a resume should land on the list, not on a logo again.
    val firstRun = rememberSplashVisible()
    var splashVisible by remember { mutableStateOf(firstRun) }
    LaunchedEffect(Unit) {
        if (splashVisible) {
            // Long enough to read the mark, short enough that it never feels like a toll gate.
            kotlinx.coroutines.delay(1250)
            splashVisible = false
            markSplashSeen()
        }
    }

    // One scroll position per tab, held here: AnimatedContent disposes a screen when it changes, so
    // a state kept inside the screen would send the list back to the top on every visit.
    val convertList = androidx.compose.foundation.lazy.rememberLazyListState()
    val countList = androidx.compose.foundation.lazy.rememberLazyListState()

    var tab by remember { mutableStateOf(NavTab.Convert) }
    var addingCurrency by remember { mutableStateOf(false) }
    var keypadFor by remember { mutableStateOf<String?>(null) }
    var editingLbp by remember { mutableStateOf(false) }
    var pickingPair by remember { mutableStateOf<String?>(null) }
    val appContext = LocalContext.current.applicationContext
    val updates = UpdateController.state
    var updatesOpen by remember { mutableStateOf(false) }
    var settingsOpen by remember { mutableStateOf(false) }
    var laterAtOpen by remember { mutableStateOf(-1) }
    val bannerHidden = laterAtOpen == UpdateController.opens
    var updateAuto by remember { mutableStateOf(UpdateStore.auto(appContext)) }

    // The sheets keep their last subject while sliding out, so an exit animation has something to
    // draw instead of an empty frame.
    var lastKeypad by remember { mutableStateOf<String?>(null) }
    var lastPicker by remember { mutableStateOf<String?>(null) }
    SideEffect {
        if (keypadFor != null) lastKeypad = keypadFor
        if (pickingPair != null) lastPicker = pickingPair
    }

    // Back dismisses what is open — sheet first, splash second — and only then leaves the app.
    BackHandler(
        enabled = splashVisible || updatesOpen || settingsOpen || editingLbp || keypadFor != null || addingCurrency || pickingPair != null,
    ) {
        when {
            updatesOpen -> updatesOpen = false
            editingLbp -> editingLbp = false
            settingsOpen -> settingsOpen = false
            keypadFor != null -> keypadFor = null
            addingCurrency -> addingCurrency = false
            pickingPair != null -> pickingPair = null
            splashVisible -> {
                splashVisible = false
                markSplashSeen()
            }
        }
    }

    Box(Modifier.fillMaxSize()) {
        AnimatedContent(
            targetState = tab,
            transitionSpec = {
                (fadeIn(tween(220)) + slideInHorizontally(tween(260)) { it / 14 }) togetherWith fadeOut(tween(120))
            },
            label = "tab",
        ) { current ->
            if (current == NavTab.Convert) {
                ConvertScreen(
                    state = convert,
                    onRowTap = { code -> keypadFor = code },
                    onAdd = { addingCurrency = true },
                    onRemove = { code -> viewModel.removeTarget(code) },
                    onPin = { code -> viewModel.togglePin(code) },
                    onMove = { from, to -> viewModel.moveTarget(from, to) },
                    onSort = { byValue -> viewModel.sortTargets(byValue) },
                    onReset = { viewModel.resetTargets() },
                    onRefresh = { viewModel.refresh() },
                    onToggleSound = { viewModel.toggleSound() },
                    onManualLbp = { editingLbp = true },
                    onClearManualLbp = { viewModel.setLbpManual(null) },
                    updatesLabel = if (updates.info != null && updates.phase != UpdatePhase.UP_TO_DATE) "Updates: ${updates.info?.version} available" else "Updates",
                    onUpdates = { updatesOpen = true },
                    onSettings = { settingsOpen = true },
                    onSelectTab = { selected ->
                        tab = selected
                        if (selected == NavTab.Chart) viewModel.setChartPair(chart.base, chart.quote)
                    },
                    listState = convertList,
                )
            } else if (current == NavTab.Chart) {
                ChartScreen(
                    state = chart,
                    onPeriod = { viewModel.setChartPeriod(it) },
                    onSwap = { viewModel.swapChartPair() },
                    onPickBase = { pickingPair = "base" },
                    onPickQuote = { pickingPair = "quote" },
                    onSelectTab = { tab = it },
                )
            } else {
                CountScreen(
                    rates = convert.rates,
                    // A failed refresh leaves the cached table in place: the Count tab must say so
                    // rather than pretend a stale rate is today's.
                    ratesLive = convert.error == null && convert.usdTo.isNotEmpty(),
                    ratesUpdatedAt = convert.updatedAt,
                    onSelectTab = { tab = it },
                    listState = countList,
                )
            }
        }

        val offer = updates.info
        AnimatedVisibility(
            visible = offer != null && updates.phase == UpdatePhase.AVAILABLE && !bannerHidden && !updatesOpen && !settingsOpen && !splashVisible,
            enter = fadeIn(tween(200)) + slideInVertically(tween(240)) { it / 2 },
            exit = fadeOut(tween(160)),
            modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 92.dp),
        ) {
            if (offer != null) {
                UpdateBanner(
                    info = offer,
                    onUpdate = { updatesOpen = true; UpdateController.install(appContext) },
                    onLater = { laterAtOpen = UpdateController.opens },
                )
            }
        }

        AnimatedVisibility(
            visible = settingsOpen,
            enter = fadeIn(tween(160)) + slideInHorizontally(tween(240)) { it / 8 },
            exit = fadeOut(tween(160)),
        ) {
            com.lamahuissn.currency.ui.SettingsScreen(
                soundOn = convert.soundOn, onSound = { viewModel.toggleSound() },
                lbpManual = convert.lbpManual,
                onLbpSwitch = { on -> if (on) editingLbp = true else viewModel.setLbpManual(null) },
                onEditLbp = { editingLbp = true },
                onRestore = { viewModel.resetTargets() },
                updates = updates, auto = updateAuto,
                onAuto = { on -> updateAuto = on; UpdateStore.saveAuto(appContext, on) },
                onCheck = { UpdateController.check(appContext, manual = true) },
                onOpenUpdates = { updatesOpen = true },
                currentVersion = BuildConfig.VERSION_NAME,
                onBack = { settingsOpen = false },
            )
        }

        if (updatesOpen) {
            UpdateSheet(
                state = updates, auto = updateAuto, currentVersion = BuildConfig.VERSION_NAME,
                onAuto = { on -> updateAuto = on; UpdateStore.saveAuto(appContext, on) },
                onCheck = { UpdateController.check(appContext, manual = true) },
                onInstall = { UpdateController.install(appContext) },
                onCancel = { UpdateController.cancelDownload() },
                onDismiss = { updatesOpen = false },
            )
        }

        if (editingLbp) {
            KeypadSheet(
                code = "LBP",
                title = "LBP per 1 USD",
                initialAmount = convert.lbpManual ?: convert.usdTo["LBP"]?.let { Math.round(it).toDouble() } ?: 90_000.0,
                onDismiss = { editingLbp = false },
                onConvert = { rate ->
                    if (rate > 0.0) viewModel.setLbpManual(rate)
                    editingLbp = false
                },
            )
        }

        AnimatedVisibility(
            visible = keypadFor != null,
            enter = slideInVertically(tween(260)) { it } + fadeIn(tween(160)),
            exit = slideOutVertically(tween(220)) { it } + fadeOut(tween(160)),
        ) {
            val code = keypadFor ?: lastKeypad ?: convert.base
            KeypadSheet(
                code = code,
                initialAmount = if (code == convert.base) {
                    convert.amount
                } else {
                    convert.converted(code) ?: 1.0
                },
                onDismiss = { keypadFor = null },
                onConvert = { amount ->
                    // Entering an amount for another currency re-bases the whole list on it.
                    viewModel.setBaseAndAmount(code, amount)
                    keypadFor = null
                },
            )
        }

        AnimatedVisibility(
            visible = addingCurrency,
            enter = slideInVertically(tween(280)) { it } + fadeIn(tween(160)),
            exit = slideOutVertically(tween(220)) { it } + fadeOut(tween(160)),
        ) {
            AddCurrencyScreen(
                // The base counts as chosen, and cannot be added to its own list.
                selected = (convert.rows + convert.base).distinct(),
                baseCode = convert.base,
                onToggle = { code ->
                    if (code == convert.base) {
                        // Nothing to do: the input line already is this currency.
                    } else if (convert.targets.contains(code)) {
                        viewModel.removeTarget(code)
                    } else {
                        viewModel.addTarget(code)
                    }
                },
                onClose = { addingCurrency = false },
            )
        }

        AnimatedVisibility(
            visible = splashVisible,
            enter = fadeIn(tween(200)),
            exit = fadeOut(tween(340)) + scaleOut(tween(340), targetScale = 1.03f),
        ) {
            SplashOverlay(version = com.lamahuissn.currency.BuildConfig.VERSION_NAME)
        }

        AnimatedVisibility(
            visible = pickingPair != null,
            enter = slideInVertically(tween(260)) { it } + fadeIn(tween(160)),
            exit = slideOutVertically(tween(220)) { it } + fadeOut(tween(160)),
        ) {
            val which = pickingPair ?: lastPicker ?: "base"
            val baseIsPicking = which == "base"
            val options = (listOf(convert.base) + convert.rows)
                .distinct()
                .map { CurrencyCatalog.of(it) }
            PairPickerScreen(
                title = if (baseIsPicking) "Chart currency" else "Chart against",
                options = options,
                selected = if (baseIsPicking) chart.base else chart.quote,
                onPick = { code ->
                    if (baseIsPicking) viewModel.setChartPair(code, chart.quote)
                    else viewModel.setChartPair(chart.base, code)
                    pickingPair = null
                },
                onClose = { pickingPair = null },
            )
        }
    }
}
