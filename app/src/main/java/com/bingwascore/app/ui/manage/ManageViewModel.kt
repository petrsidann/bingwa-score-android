package com.bingwascore.app.ui.manage

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bingwascore.app.data.preferences.UserPreferences
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject

enum class ManageTab {
    OVERVIEW, OFFERS, CUSTOMERS, RENEWALS, REPLIES
}

@HiltViewModel
class ManageViewModel @Inject constructor(
    private val userPreferences: UserPreferences
) : ViewModel() {

    private val _selectedTab = MutableStateFlow(ManageTab.OVERVIEW)
    val selectedTab: StateFlow<ManageTab> = _selectedTab.asStateFlow()

    fun selectTab(tab: ManageTab) {
        _selectedTab.value = tab
    }
}
