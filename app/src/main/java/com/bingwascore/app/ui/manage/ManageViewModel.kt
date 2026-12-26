package com.bingwascore.app.ui.manage

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bingwascore.app.data.local.Customer
import com.bingwascore.app.data.local.Offer
import com.bingwascore.app.data.preferences.UserPreferences
import com.bingwascore.app.data.repository.CustomerRepository
import com.bingwascore.app.data.repository.OfferRepository
import com.bingwascore.app.data.repository.TransactionRepository
import com.bingwascore.app.domain.CustomerBook
import com.bingwascore.app.domain.TransactionStatus
import com.bingwascore.app.util.formatPhoneToTenDigits
import com.bingwascore.app.util.isTenDigitPhone
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import timber.log.Timber
import java.util.Calendar
import javax.inject.Inject

enum class ManageTab {
    OVERVIEW, OFFERS, CUSTOMERS, RENEWALS, REPLIES
}

@HiltViewModel
class ManageViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val userPreferences: UserPreferences,
    private val offerRepository: OfferRepository,
    private val customerRepository: CustomerRepository,
    private val transactionRepository: TransactionRepository
) : ViewModel() {

    private val _selectedTab = MutableStateFlow(ManageTab.OVERVIEW)
    val selectedTab: StateFlow<ManageTab> = _selectedTab.asStateFlow()

    fun selectTab(tab: ManageTab) {
        _selectedTab.value = tab
    }

    // ── MICRO-B B1 — the Overview blocks read the same sources Home did ──────

    val activeOffers: StateFlow<List<Offer>> = offerRepository.activeOffers
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val weeklyCommission: StateFlow<Double> = transactionRepository.liveTransactions
        .map { rows ->
            val weekStart = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
                add(Calendar.DAY_OF_YEAR, -((get(Calendar.DAY_OF_WEEK) + 5) % 7))
            }.timeInMillis
            rows.filter {
                it.status == TransactionStatus.SUCCESSFUL.value && it.createdAt >= weekStart
            }.sumOf { it.commission }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0.0)

    val repeatBuyers: StateFlow<List<Customer>> = combine(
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

    // ── MICRO-B B2 — activation ladder flags + their four ACTIONs ───────────

    val ladderEngineArmed: StateFlow<Boolean> = userPreferences.ladderEngineArmed
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)
    val ladderTestDriveDone: StateFlow<Boolean> = userPreferences.ladderTestDriveDone
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)
    val ladderImportBookDone: StateFlow<Boolean> = userPreferences.ladderImportBookDone
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)
    val ladderRecoverFailureDone: StateFlow<Boolean> = userPreferences.ladderRecoverFailureDone
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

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

    private val _importResult = MutableStateFlow<String?>(null)
    val importResult: StateFlow<String?> = _importResult.asStateFlow()

    /**
     * Reads a `phone,name` CSV into the customer book. Rows whose phone is not a
     * canonical ten-digit number are skipped rather than minting junk rows.
     */
    fun importBookCsv(uri: android.net.Uri) {
        viewModelScope.launch {
            try {
                val text = context.contentResolver.openInputStream(uri)?.use { stream ->
                    stream.bufferedReader().readText()
                } ?: run {
                    _importResult.value = "Could not open that file"
                    return@launch
                }
                var imported = 0
                text.lineSequence().forEach { line ->
                    if (line.isBlank()) return@forEach
                    val cells = line.split(',').map { it.trim().trim('"') }
                    // A header row ("phone,name") fails the ten-digit check, so it
                    // is skipped by the same guard as any other junk row.
                    val phone = formatPhoneToTenDigits(cells.firstOrNull().orEmpty())
                    if (!isTenDigitPhone(phone)) return@forEach
                    val name = cells.getOrNull(1)?.takeIf { it.isNotBlank() }
                    val existing = customerRepository.getCustomerOnce(phone)
                    val now = System.currentTimeMillis()
                    customerRepository.insert(
                        Customer(
                            phoneNumber = phone,
                            name = name ?: existing?.name,
                            isBlacklisted = existing?.isBlacklisted ?: false,
                            createdAt = existing?.createdAt ?: now,
                            lastActivityAt = existing?.lastActivityAt ?: now,
                            lastOfferName = existing?.lastOfferName,
                            totalSpent = existing?.totalSpent ?: 0.0,
                            txCount = existing?.txCount ?: 0,
                            firstPurchaseAt = existing?.firstPurchaseAt ?: 0L
                        )
                    )
                    imported++
                }
                _importResult.value = if (imported > 0) "Imported $imported customer(s)" else "No valid rows in that CSV"
                if (imported > 0) setLadderImportBookDone(true)
            } catch (t: Throwable) {
                Timber.e(t, "CSV import failed")
                _importResult.value = "Import failed: ${t.message}"
            }
        }
    }

    /** Recover-a-failure ACTION: re-queue every FAILED row, then mark the step done. */
    fun retryQueuedTransactions() {
        viewModelScope.launch {
            val rows = transactionRepository.liveTransactions.first().filter {
                it.status == TransactionStatus.FAILED.value ||
                    it.status == TransactionStatus.PENDING.value
            }
            rows.forEach { row ->
                transactionRepository.update(
                    row.copy(
                        status = TransactionStatus.PENDING.value,
                        retryCount = row.retryCount + 1,
                        errorMessage = null,
                        scheduledAt = null
                    )
                )
            }
            setLadderRecoverFailureDone(true)
        }
    }

    // ── MICRO-B B1 — repeat-buyer row tap opens the customer detail sheet ───

    private val _selectedCustomer = MutableStateFlow<Customer?>(null)
    val selectedCustomer: StateFlow<Customer?> = _selectedCustomer.asStateFlow()

    val selectedCustomerStats: StateFlow<CustomerBook.Stats?> =
        _selectedCustomer.flatMapLatest { customer ->
            if (customer == null) {
                MutableStateFlow(null)
            } else {
                transactionRepository.successfulByPhone(customer.phoneNumber).map { rows ->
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
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun openCustomerDetail(customer: Customer) {
        _selectedCustomer.value = customer
    }

    fun closeCustomerDetail() {
        _selectedCustomer.value = null
    }

    fun toggleBlacklisted(customer: Customer) {
        viewModelScope.launch {
            val updated = customer.copy(isBlacklisted = !customer.isBlacklisted)
            customerRepository.update(updated)
            _selectedCustomer.value = updated
        }
    }

    fun toggleOfferActive(offer: Offer) {
        viewModelScope.launch { offerRepository.update(offer.copy(isActive = !offer.isActive)) }
    }
}
