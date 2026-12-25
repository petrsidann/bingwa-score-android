package com.bingwascore.app.ui.home

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bingwascore.app.data.local.Customer
import com.bingwascore.app.data.local.DbNameHolder
import com.bingwascore.app.data.local.Transaction
import com.bingwascore.app.data.showcase.DemoCatalog
import com.bingwascore.app.data.local.Offer
import com.bingwascore.app.data.preferences.UserPreferences
import com.bingwascore.app.data.repository.CustomerRepository
import com.bingwascore.app.data.repository.OfferRepository
import com.bingwascore.app.data.repository.TransactionRepository
import com.bingwascore.app.domain.AppProcessingMode
import com.bingwascore.app.domain.CustomerBook
import com.bingwascore.app.domain.EngineState
import com.bingwascore.app.domain.PlanState
import com.bingwascore.app.domain.TransactionStatus
import com.bingwascore.app.domain.engine.TransactionPipeline
import com.bingwascore.app.services.BalanceReader
import com.bingwascore.app.services.EngineService
import com.bingwascore.app.util.formatCustomerName
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar
import javax.inject.Inject
import timber.log.Timber
import com.bingwascore.app.util.CrashHandler

@HiltViewModel
class HomeViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val transactionRepository: TransactionRepository,
    private val offerRepository: OfferRepository,
    private val customerRepository: CustomerRepository,
    val userPreferences: UserPreferences,
    private val transactionPipeline: TransactionPipeline
) : ViewModel() {

    companion object {
        /** O3 — default credits expiry offset (2d 15h 42m). */
        const val DEFAULT_CREDITS_OFFSET_MS = 229_320_000L

        /** R5 — shared logcat tag for the whole USSD surface. */
        const val USSD_TAG = BalanceReader.TAG

        /**
         * POLISH P1 — the balance is ALWAYS read from the network now. This is
         * the sentence the agent sees when `*144#` cannot be issued or parsed.
         */
        const val BALANCE_UNAVAILABLE = BalanceReader.UNAVAILABLE_MESSAGE
    }

    /** R5 — every USSD log line carries this tag: db logcat -s USSD. */
    private val ussdTag = Timber.tag(USSD_TAG)

    /** R5 — the SIM the agent picked, cached so the balance read can use it sync. */
    private val simSelection: StateFlow<String> = userPreferences.simSelection
        .stateIn(viewModelScope, SharingStarted.Eagerly, UserPreferences.SIM_1)

    private val _balance = MutableStateFlow<Double?>(null)
    val balance: StateFlow<Double?> = _balance.asStateFlow()

    private val _balanceLoading = MutableStateFlow(false)
    val balanceLoading: StateFlow<Boolean> = _balanceLoading.asStateFlow()

    /**
     * POLISH P1 — why the balance could not be read, or null when it is fine.
     *
     * The Home screen renders this as a dark bubble with no action: a missing
     * permission is resolved by the themed prompt *before* the read is even
     * attempted, so by the time a failure reaches the agent the network itself
     * is what let them down.
     */
    private val _balanceError = MutableStateFlow<String?>(null)
    val balanceError: StateFlow<String?> = _balanceError.asStateFlow()

    // Parity E — true until the first Room snapshot lands, so the stat tiles
    // shimmer instead of flashing 0 on cold start.
    private val _statsLoading = MutableStateFlow(true)
    val statsLoading: StateFlow<Boolean> = _statsLoading.asStateFlow()

    init {
        viewModelScope.launch {
            try {
                transactionRepository.liveTransactions.first()
            } catch (t: Throwable) {
                Timber.e(t, "Initial home stats load failed")
            }
            _statsLoading.value = false
        }
    }

    val userName: StateFlow<String> = userPreferences.userName
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), "Bingwa User")

    val advancedMode: StateFlow<Boolean> = userPreferences.processingMode
        .map { it == AppProcessingMode.ADVANCED }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

        val botPaused: StateFlow<Boolean> = userPreferences.engageBotActive
        .map { !it }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    /** Whether the foreground engine service is enabled (and therefore should be running). */
    val engineEnabled: StateFlow<Boolean> = userPreferences.engineEnabled
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), true)

    /** 3-state engine indicator: RUNNING / PAUSED / STOPPED. */
    val engineState: StateFlow<com.bingwascore.app.domain.EngineState> = userPreferences.engineState
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), com.bingwascore.app.domain.EngineState.RUNNING)

    /** One-shot flag surfaced as a glass dialog before Advanced Mode is turned on. */
    private val _showAdvancedExplanation = MutableStateFlow(false)
    val showAdvancedExplanation: StateFlow<Boolean> = _showAdvancedExplanation.asStateFlow()

    // Parity D — Home renders REAL Room data via the live (soft-delete-safe)
    // flow: every tile + recent list derives from liveTransactions.
    val successfulCount: StateFlow<Int> = transactionRepository
        .liveTransactions
        .map { list -> list.count { it.status == TransactionStatus.SUCCESSFUL.value } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    val failedCount: StateFlow<Int> = transactionRepository
        .liveTransactions
        .map { list ->
            list.count {
                it.status == TransactionStatus.FAILED.value ||
                    it.status == TransactionStatus.FAILED_ALREADY_RECOMMENDED.value
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    /** R2 — the third Home counter: everything still queued, dialing, scheduled or paused. */
    val pendingCount: StateFlow<Int> = transactionRepository
        .liveTransactions
        .map { list ->
            list.count {
                it.status == TransactionStatus.PENDING.value ||
                    it.status == TransactionStatus.PROCESSING.value ||
                    it.status == TransactionStatus.SCHEDULED.value ||
                    it.status == TransactionStatus.PAUSED.value
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    /** R1-COMPLETE — unmatched transactions (no matching offer found). */
    val unmatchedCount: StateFlow<Int> = transactionRepository
        .liveTransactions
        .map { list -> list.count { it.status == TransactionStatus.UNMATCHED.value } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    /** R1-COMPLETE — scheduled/awaiting transactions (separate from PENDING/PROCESSING). */
    val scheduledCount: StateFlow<Int> = transactionRepository
        .liveTransactions
        .map { list -> list.count { it.status == TransactionStatus.SCHEDULED.value } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    /** Stage P2F3 — paused transactions count (folded into Queued chip with violet ring). */
    val pausedCount: StateFlow<Int> = transactionRepository
        .liveTransactions
        .map { list -> list.count { it.status == TransactionStatus.PAUSED.value } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    val airtimeUsedToday: StateFlow<Double> = transactionRepository.liveTransactions
        .map { list ->
            val startOfDay = startOfDayMillis()
            list.filter {
                it.status == TransactionStatus.SUCCESSFUL.value && it.createdAt >= startOfDay
            }.sumOf { it.amount }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0.0)

    /** Commission per weekday (Monday-first, Mon..Sun) for the current calendar week. */
    val weeklyCommissionByDay: StateFlow<List<Double>> = transactionRepository.liveTransactions
        .map { list ->
            val weekStart = startOfWeekMillis()
            val cal = Calendar.getInstance()
            val buckets = DoubleArray(7)
            list.forEach { tx ->
                if (tx.status == TransactionStatus.SUCCESSFUL.value && tx.createdAt >= weekStart) {
                    cal.timeInMillis = tx.createdAt
                    buckets[(cal.get(Calendar.DAY_OF_WEEK) + 5) % 7] += tx.commission
                }
            }
            buckets.toList()
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), List(7) { 0.0 })

    // ── FINAL-A A5 — chart range + comparison series ───────────────────────

    enum class ChartRange(val label: String) { H24("24h"), D7("7d"), D30("30d"), MAX("Max") }

    private val _chartRange = MutableStateFlow(ChartRange.D7)
    val chartRange: StateFlow<ChartRange> = _chartRange.asStateFlow()

    fun setChartRange(range: ChartRange) {
        _chartRange.value = range
    }

    /** Bucket count per range: 24 hourly, 7/30 daily, Max weekly. */
    private fun bucketCount(range: ChartRange): Int = when (range) {
        ChartRange.H24 -> 24
        ChartRange.D7 -> 7
        ChartRange.D30 -> 30
        ChartRange.MAX -> 12
    }

    private fun bucketMillis(range: ChartRange): Long = when (range) {
        ChartRange.H24 -> 3_600_000L
        ChartRange.D7, ChartRange.D30 -> 86_400_000L
        ChartRange.MAX -> 7 * 86_400_000L
    }

    /** Window start; null for Max (whole ledger). */
    private fun rangeStart(range: ChartRange, now: Long): Long? = when (range) {
        ChartRange.H24 -> now - 24 * 3_600_000L
        ChartRange.D7 -> startOfDayMillis() - 6 * 86_400_000L
        ChartRange.D30 -> startOfDayMillis() - 29 * 86_400_000L
        ChartRange.MAX -> null
    }

    /** Commission buckets for the selected range, oldest first, ending now. */
    val commissionSeries: StateFlow<List<Double>> = combine(
        transactionRepository.liveTransactions,
        _chartRange
    ) { list, range ->
        val now = System.currentTimeMillis()
        val count = bucketCount(range)
        val width = bucketMillis(range)
        val end = if (range == ChartRange.H24) now else startOfDayMillis() + 86_400_000L
        val start = rangeStart(range, now) ?: list.minOfOrNull { it.createdAt }?.let { oldest ->
            end - (((end - oldest) / width) + 1).coerceAtMost(count.toLong()) * width
        } ?: (end - count * width)
        val buckets = DoubleArray(count)
        list.forEach { tx ->
            if (tx.status == TransactionStatus.SUCCESSFUL.value && tx.createdAt >= start && tx.createdAt < end) {
                val index = ((tx.createdAt - start) / width).toInt().coerceIn(0, count - 1)
                buckets[index] += tx.commission
            }
        }
        buckets.toList()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), List(7) { 0.0 })

    /** The preceding window of equal length — the dotted comparison curve. */
    val previousCommissionSeries: StateFlow<List<Double>> = combine(
        transactionRepository.liveTransactions,
        _chartRange
    ) { list, range ->
        val now = System.currentTimeMillis()
        val count = bucketCount(range)
        val width = bucketMillis(range)
        val end = if (range == ChartRange.H24) now else startOfDayMillis() + 86_400_000L
        val start = rangeStart(range, now) ?: return@combine List(count) { 0.0 }
        val prevStart = start - count * width
        val buckets = DoubleArray(count)
        list.forEach { tx ->
            if (tx.status == TransactionStatus.SUCCESSFUL.value && tx.createdAt >= prevStart && tx.createdAt < start) {
                val index = ((tx.createdAt - prevStart) / width).toInt().coerceIn(0, count - 1)
                buckets[index] += tx.commission
            }
        }
        buckets.toList()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), List(7) { 0.0 })

    /** X-axis labels aligned with [commissionSeries] buckets. */
    val commissionLabels: StateFlow<List<String>> = combine(
        transactionRepository.liveTransactions,
        _chartRange
    ) { list, range ->
        val now = System.currentTimeMillis()
        val count = bucketCount(range)
        val width = bucketMillis(range)
        val end = if (range == ChartRange.H24) now else startOfDayMillis() + 86_400_000L
        val start = rangeStart(range, now) ?: list.minOfOrNull { it.createdAt }?.let { oldest ->
            end - (((end - oldest) / width) + 1).coerceAtMost(count.toLong()) * width
        } ?: (end - count * width)
        val cal = Calendar.getInstance()
        val dayLetters = listOf("M", "T", "W", "T", "F", "S", "S")
        List(count) { i ->
            cal.timeInMillis = start + i * width
            when (range) {
                ChartRange.H24 -> String.format(java.util.Locale.US, "%02d", cal.get(Calendar.HOUR_OF_DAY))
                ChartRange.D7 -> dayLetters[(cal.get(Calendar.DAY_OF_WEEK) + 5) % 7]
                ChartRange.D30, ChartRange.MAX -> cal.get(Calendar.DAY_OF_MONTH).toString()
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), listOf("M", "T", "W", "T", "F", "S", "S"))

    /** Index of the bucket containing now — the lime pill. */
    val commissionTodayIndex: StateFlow<Int> = _chartRange.map { range ->
        when (range) {
            ChartRange.H24 -> 23
            ChartRange.D7 -> weekdayIndexMonFirst(Calendar.getInstance().get(Calendar.DAY_OF_WEEK))
            ChartRange.D30 -> 29
            ChartRange.MAX -> bucketCount(range) - 1
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 6)

    /** S68 — transactions completed today (hero big number). */
    val completedToday: StateFlow<Int> = transactionRepository.liveTransactions
        .map { list ->
            val startOfDay = startOfDayMillis()
            list.count { it.status == TransactionStatus.SUCCESSFUL.value && it.createdAt >= startOfDay }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    /** S68 — failed rows that have not been seen/cleared yet. */
    val unseenFailedCount: StateFlow<Int> = combine(
        transactionRepository.liveTransactions,
        userPreferences.lastClearedFailedAt
    ) { list, clearedAt ->
        list.count {
            (it.status == TransactionStatus.FAILED.value || it.status == TransactionStatus.FAILED_ALREADY_RECOMMENDED.value) &&
                it.createdAt > clearedAt
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    /** S68 — active offers for the Home Offers tab. */
    val activeOffers: StateFlow<List<Offer>> = offerRepository.activeOffers
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** S68 — cheapest active offer price for float guard. */
    val cheapestActiveOfferPrice: StateFlow<Double> = offerRepository.activeOffers
        .map { list -> list.minOfOrNull { it.price.toDouble() } ?: 0.0 }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0.0)

    /** S68 — active offers grouped by category. */
    val activeOffersByCategory: StateFlow<Map<String, List<com.bingwascore.app.data.local.Offer>>> = offerRepository.activeOffers
        .map { list -> list.groupBy { it.type } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    /** S68 — top repeat buyers by lifetime spend, computed from successful transactions so seeded demo rows are non-zero. */
    val repeatBuyers: StateFlow<List<com.bingwascore.app.data.local.Customer>> = combine(
        customerRepository.allCustomers,
        transactionRepository.liveTransactions
    ) { customers, transactions ->
        val spendByPhone = transactions
            .filter { it.status == TransactionStatus.SUCCESSFUL.value }
            .groupBy { it.phoneNumber }
            .mapValues { entry -> entry.value.sumOf { it.amount } to entry.value.size }
        customers.map { customer ->
            val (spend, count) = spendByPhone[customer.phoneNumber] ?: (0.0 to 0)
            customer.copy(totalSpent = spend, txCount = count)
        }.sortedByDescending { it.totalSpent }.take(3)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    // ── S68 — activation ladder flags ──
    val ladderEngineArmed: StateFlow<Boolean> = userPreferences.ladderEngineArmed
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)
    val ladderTestDriveDone: StateFlow<Boolean> = userPreferences.ladderTestDriveDone
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)
    val ladderImportBookDone: StateFlow<Boolean> = userPreferences.ladderImportBookDone
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)
    val ladderRecoverFailureDone: StateFlow<Boolean> = userPreferences.ladderRecoverFailureDone
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)
    val ladderHidden: StateFlow<Boolean> = userPreferences.ladderHidden
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    val weeklyCommission: StateFlow<Double> = weeklyCommissionByDay
        .map { it.sum() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0.0)

    /** O3 — credits expiry used by the home countdown. */
    val creditsExpiry: StateFlow<Long> = userPreferences.creditsExpiry
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), System.currentTimeMillis() + DEFAULT_CREDITS_OFFSET_MS)

    // ── POLISH P2 — credits + greeting ────────────────────────────────────────

    /**
     * POLISH P2 — one credit per **completed** bundle.
     *
     * Counted from live transactions rather than kept in a counter, so a credit
     * can never drift away from the sale that earned it (and deleting a
     * transaction, by mistake or on purpose, is reflected honestly).
     */
    val credits: StateFlow<Int> = transactionRepository.liveTransactions
        .map { list -> list.count { it.status == TransactionStatus.SUCCESSFUL.value } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    /** The ledger behind the credits bubble: the most recent completed sales. */
    val creditRows: StateFlow<List<CreditRow>> = transactionRepository.liveTransactions
        .map { list ->
            list.filter { it.status == TransactionStatus.SUCCESSFUL.value }
                .take(HomeChrome.MAX_CREDIT_ROWS)
                .map { tx ->
                    CreditRow(
                        // U5 — the credits ledger uses the same customer formatter.
                        title = formatCustomerName(tx.customerName).ifBlank { tx.phoneNumber },
                        subtitle = "${tx.offerName} · ${tx.phoneNumber}",
                        amount = tx.commission
                    )
                }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    // ── Stage 12 — plan-backed credits + Diplomatics ─────────────────────────

    /**
     * The active plan as the credits bubble reads it. Inactive (blank planId)
     * until Stage 13's purchase flow writes one; the bubble then falls back to
     * the earned-credit count.
     */
    val planState: StateFlow<PlanState> = userPreferences.planState
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PlanState())

    /**
     * What the credits bubble shows: the plan's REAL remaining (pulls left as a
     * count, or "N days" for unlimited plans), falling back to earned credits
     * when no plan is active.
     */
    val creditsLabel: StateFlow<String> = combine(planState, credits) { plan, earned ->
        plan.remainingLabel(System.currentTimeMillis()) ?: "$earned"
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), "0")

    /**
     * POLISH P2 — the greeting for this session.
     *
     * The rotation key is `dayOfYear + sessionIndex`: the line holds still for
     * the whole session (no flip on rotation, no flip on resume) and moves on
     * tomorrow, when it is a different day and deserves a different sentence.
     *
     * Stage 12 — Diplomatics: a pinned language always wins, and the cadence
     * (per session / per day) decides whether the session index counts.
     */
    private val _sessionIndex = MutableStateFlow(0)

    private val _pinnedLanguage = MutableStateFlow<Greetings.Language?>(null)
    private val _cadence = MutableStateFlow(Greetings.Cadence.SESSION)

    private val _greeting = MutableStateFlow(greetingForSession())
    val greeting: StateFlow<Pair<Greetings.Bucket, Greetings.Language>> = _greeting.asStateFlow()

    /** Called from the screen on resume so the bucket follows the clock. */
    fun refreshGreeting() {
        _greeting.value = Greetings.currentBucket() to currentLanguage()
    }

    private fun currentLanguage(): Greetings.Language = Greetings.languageFor(
        dayOfYear = Greetings.todayIndex(),
        sessionIndex = _sessionIndex.value,
        cadence = _cadence.value,
        pinned = _pinnedLanguage.value
    )

    private fun greetingForSession(): Pair<Greetings.Bucket, Greetings.Language> =
        Greetings.currentBucket() to currentLanguage()

    // Parity D — Recent Activity: last 5 live rows (DAO already ORDERs BY createdAt DESC).
    /**
     * POLISH P1 — reads the airtime balance from `*144#` and never lies about it.
     *
     * The manual "type the balance in" escape hatch is **gone**: a number the
     * agent typed is a number the network never confirmed, and one quietly wrong
     * balance is worse than an honest gap. [silent] is true for automatic passes
     * (foreground return, the 30-minute worker sweep) — those never raise a
     * toast, because a background refresh that complains is just noise.
     */
    fun refreshBalance(silent: Boolean = false) {
        // E1 — DemoEngine fake balance ONLY inside showcase DB (hard guard).
        if (DbNameHolder.showcaseMode) {
            simulatedBalanceRefresh()
            return
        }
        if (_balanceLoading.value) return
        _balanceLoading.value = true
        _balanceError.value = null

        // POLISH P1 — every read is silent *144# through the shared reader:
        // main looper, default-subscription fallback, exactly one retry.
        BalanceReader.read(context, simSelection.value) { outcome ->
            _balanceLoading.value = false
            when (outcome) {
                is BalanceReader.Outcome.Ok -> {
                    _balance.value = outcome.amount
                    viewModelScope.launch { userPreferences.setAirtimeBalance(outcome.amount) }
                }
                is BalanceReader.Outcome.Failed -> {
                    // E1 — NEVER a fake number: second failure leaves balance null,
                    // home shows "Balance unavailable - run Diagnostics" (link).
                    _balance.value = null
                    ussdTag.w("USSD: balance unavailable (%s)", outcome.reason)
                    _balanceError.value = outcome.reason
                }
            }
        }
    }

    /**
     * POLISH P1 — called when Home comes back to the foreground: the agent has
     * been selling bundles in another app (or on another screen) and the figure
     * on the money row must be the one that is true *now*.
     */
    fun onForeground() {
        // STAGE 46 — reaching Home alive clears the crash breaker. The amber
        // banner is latched for this composition, so it stays until the tap.
        CrashHandler.resetConsecutiveCrashes()
        refreshBalance(silent = true)
    }

    /** SHOWCASE S2 — simulated *144#: a short pause, then a random-walk balance. */
    private fun simulatedBalanceRefresh() {
        // E1 hard guard: fake balance ONLY when showcase DB is active.
        if (!DbNameHolder.showcaseMode) {
            _balance.value = null
            _balanceLoading.value = false
            return
        }
        if (_balanceLoading.value) return
        _balanceLoading.value = true
        viewModelScope.launch {
            delay(900)
            val next = DemoCatalog.simulatedBalance(_balance.value ?: 0.0, java.util.Random(System.nanoTime()))
            _balance.value = next
            _balanceLoading.value = false
            userPreferences.setAirtimeBalance(next)
        }
    }

    /** POLISH P1 - the agent has seen the dark balance bubble; drop it. */
    fun consumeBalanceError() {
        _balanceError.value = null
    }

    /** FINAL-A A4 — persisted privacy mask for BOTH balance-card values. */
    val balanceMasked: StateFlow<Boolean> = userPreferences.balanceMasked
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), true)

    fun toggleBalanceMasked() {
        viewModelScope.launch {
            userPreferences.setBalanceMasked(!balanceMasked.value)
        }
    }

    val recentTransactions: StateFlow<List<Transaction>> = transactionRepository.liveTransactions
        .map { it.take(5) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /**
     * R2 — the FULL activity list under the "Transactions" header, straight from
     * the live DAO (soft-deleted rows excluded), newest first, all the way back
     * to the oldest transaction the agent has.
     */
    val allTransactions: StateFlow<List<Transaction>> = transactionRepository.liveTransactions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    init {
        viewModelScope.launch {
            _balance.value = userPreferences.airtimeBalance.first()
        }
        // POLISH P2 — bump the greeting's session counter once per cold start, so
        // the line is stable while the agent works and moves on tomorrow.
        viewModelScope.launch {
            val next = runCatching { userPreferences.greetingSession.first() }.getOrDefault(0) + 1
            _sessionIndex.value = next
            userPreferences.setGreetingSession(next)
            // Stage 12 — Diplomatics: hydrate pin + cadence so the first line
            // already honours the agent's choice.
            _pinnedLanguage.value = runCatching { userPreferences.greetingPinnedLanguage.first() }
                .getOrDefault("")
                .ifBlank { null }
                ?.let { raw -> Greetings.Language.entries.firstOrNull { it.name == raw } }
            _cadence.value = runCatching { userPreferences.greetingCadence.first() }
                .getOrDefault(Greetings.Cadence.SESSION)
            refreshGreeting()
        }
    }

    fun openSystemSettings() {
        try {
            context.startActivity(
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                    data = Uri.fromParts("package", context.packageName, null)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            )
        } catch (_: Throwable) {
            try {
                context.startActivity(
                    Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            } catch (_: Throwable) {
                // No settings activity available — nothing else to do
            }
        }
    }

        fun toggleAdvanced() {
        viewModelScope.launch {
            val current = userPreferences.processingMode.first()
            if (current == AppProcessingMode.ADVANCED) {
                userPreferences.setProcessingMode(AppProcessingMode.EXPRESS)
            } else {
                // Turning Advanced on requires the accessibility service, so gate
                // it behind an explanation dialog that opens the system picker.
                _showAdvancedExplanation.value = true
            }
        }
    }

    /** Starts/stops the foreground engine service and persists the preference. */
    fun toggleEngine() {
        viewModelScope.launch {
            val current = userPreferences.engineEnabled.first()
            // STAGE 45 — crash circuit breaker: if 2+ consecutive crashes,
            // engine must stay OFF regardless of preference until user taps enable.
            if (CrashHandler.getConsecutiveCrashes() >= 2 && !current) {
                Timber.d("Engine toggle blocked — 2+ consecutive crashes, engine already OFF")
                return@launch
            }
            if (CrashHandler.getConsecutiveCrashes() >= 2 && current) {
                // User previously enabled engine despite crashes; allow toggle off
            }
            userPreferences.setEngineEnabled(!current)
            if (!current) {
                EngineService.start(context.applicationContext)
            } else {
                EngineService.stop(context.applicationContext)
            }
        }
    }

    /** Pause autopilot — engine stays alive, SMS accepted but no new dials. */
    fun pauseEngine() {
        viewModelScope.launch {
            userPreferences.setEngineState(com.bingwascore.app.domain.EngineState.PAUSED)
        }
    }

    /** Resume from paused state — replays backlog in arrival order, then live. */
    fun resumeEngine() {
        viewModelScope.launch {
            userPreferences.setEngineState(com.bingwascore.app.domain.EngineState.RUNNING)
            transactionPipeline.resumeFromPaused()
        }
    }

    /** Full stop — stops the foreground service and marks engine as STOPPED. */
    fun stopEngine() {
        viewModelScope.launch {
            userPreferences.setEngineState(com.bingwascore.app.domain.EngineState.STOPPED)
            EngineService.stop(context.applicationContext)
        }
    }

    /** Start engine from STOPPED — starts service, marks RUNNING and drains the backlog. */
    fun startEngine() {
        viewModelScope.launch {
            // STAGE 46 — explicit foreground start (banner tap or autopilot).
            // EngineService.start itself refuses a background process.
            CrashHandler.resetConsecutiveCrashes()
            userPreferences.setEngineEnabled(true)
            userPreferences.setEngineState(EngineState.RUNNING)
            EngineService.start(context.applicationContext)
            transactionPipeline.resumeFromPaused()
        }
    }

    fun dismissAdvancedExplanation() {
        _showAdvancedExplanation.value = false
    }

    /** Confirmed the explanation dialog: enable Advanced + open the accessibility picker. */
    fun enableAdvancedMode() {
        viewModelScope.launch { userPreferences.setProcessingMode(AppProcessingMode.ADVANCED) }
        openAccessibilitySettings()
    }

    private fun openAccessibilitySettings() {
        try {
            context.startActivity(
                Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        } catch (t: Throwable) {
            Timber.e(t, "Could not open accessibility settings")
        }
    }

    fun togglePause() {
        viewModelScope.launch {
            val active = userPreferences.engageBotActive.first()
            userPreferences.setEngageBotActive(!active)
        }
    }

    private fun startOfDayMillis(): Long = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    private fun startOfWeekMillis(): Long = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
        add(Calendar.DAY_OF_YEAR, -((get(Calendar.DAY_OF_WEEK) + 5) % 7))
    }.timeInMillis

    // ── S68 — activation ladder mutations ──
    fun setLadderEngineArmed(value: Boolean) {
        viewModelScope.launch { userPreferences.setLadderEngineArmed(value) }
    }

    fun setLadderTestDriveDone(value: Boolean) {
        viewModelScope.launch { userPreferences.setLadderTestDriveDone(value) }
    }

    fun setLadderImportBookDone(value: Boolean) {
        viewModelScope.launch { userPreferences.setLadderImportBookDone(value) }
    }

    fun setLadderRecoverFailureDone(value: Boolean) {
        viewModelScope.launch { userPreferences.setLadderRecoverFailureDone(value) }
    }

    fun setLadderHidden(value: Boolean) {
        viewModelScope.launch { userPreferences.setLadderHidden(value) }
    }

    fun clearUnseenFailures() {
        viewModelScope.launch { userPreferences.setLastClearedFailedAt(System.currentTimeMillis()) }
    }

    /** S68 — add an offer from the Home Offers tab. */
    fun addOffer(offer: Offer) {
        viewModelScope.launch { offerRepository.insert(offer) }
    }

    // ── FINAL-A A6 — focus-sheet actions on the Home recent rows ────────────

    /** Re-queue the transaction: back to PENDING with a bumped retry count. */
    fun retryTransaction(transaction: Transaction) {
        viewModelScope.launch {
            transactionRepository.update(
                transaction.copy(
                    status = TransactionStatus.PENDING.value,
                    retryCount = transaction.retryCount + 1,
                    errorMessage = null,
                    scheduledAt = null
                )
            )
        }
    }

    /** Manually mark the transaction as completed. */
    fun completeTransaction(transaction: Transaction) {
        viewModelScope.launch {
            transactionRepository.update(
                transaction.copy(
                    status = TransactionStatus.SUCCESSFUL.value,
                    errorMessage = null,
                    scheduledAt = null
                )
            )
        }
    }

    /** Push the transaction to tomorrow at 01:00. */
    fun scheduleTransaction(transaction: Transaction) {
        viewModelScope.launch {
            val cal = Calendar.getInstance().apply {
                add(Calendar.DAY_OF_YEAR, 1)
                set(Calendar.HOUR_OF_DAY, 1)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            transactionRepository.update(
                transaction.copy(
                    status = TransactionStatus.SCHEDULED.value,
                    scheduledAt = cal.timeInMillis,
                    errorMessage = null
                )
            )
        }
    }

    fun deleteTransaction(transaction: Transaction) {
        viewModelScope.launch { transactionRepository.deleteById(transaction.id) }
    }

    /** Corrects a mistyped USSD code from the focus sheet. */
    fun updateTransactionUssd(transaction: Transaction, code: String) {
        val clean = code.trim()
        if (clean.isEmpty() || clean == transaction.ussdCode) return
        viewModelScope.launch { transactionRepository.update(transaction.copy(ussdCode = clean)) }
    }

    /** Detail-sheet roll-up for one repeat buyer, from their SUCCESSFUL rows. */
    fun customerStats(phone: String): StateFlow<CustomerBook.Stats?> =
        transactionRepository.successfulByPhone(phone)
            .map { rows ->
                CustomerBook.stats(
                    rows.map {
                        CustomerBook.Sale(
                            phone = it.phoneNumber,
                            name = it.customerName,
                            offerName = it.offerName,
                            amount = it.amount,
                            at = it.createdAt
                        )
                    }
                )
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** Flips the customer's blacklist flag in Room. */
    fun toggleCustomerBlacklist(customer: Customer) {
        viewModelScope.launch {
            customerRepository.update(customer.copy(isBlacklisted = !customer.isBlacklisted))
        }
    }
}
