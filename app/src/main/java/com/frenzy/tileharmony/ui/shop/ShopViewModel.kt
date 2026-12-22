package com.frenzy.tileharmony.ui.shop

import android.app.Activity
import android.app.Application
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.frenzy.tileharmony.app
import com.frenzy.tileharmony.billing.ShopItem
import com.frenzy.tileharmony.billing.ShopState
import com.frenzy.tileharmony.ui.common.ProgressViewModel
import kotlinx.coroutines.launch

class ShopViewModel(application: Application) : ProgressViewModel(application) {

    private val purchases = application.app.purchases

    private val _shop = MutableLiveData(purchases.state.value)
    val shop: LiveData<ShopState> = _shop

    init {
        viewModelScope.launch { purchases.state.collect { _shop.value = it } }
        purchases.loadPrices()
    }

    /** Prices and purchases may have changed while the shop was in the background. */
    fun refresh() {
        purchases.purchaseDialogClosed()
        purchases.sync()
    }

    fun loadPrices() = purchases.loadPrices()

    fun buy(activity: Activity, item: ShopItem) = purchases.buy(activity, item)

    fun restore() = purchases.restore()

    fun messageShown() = purchases.messageShown()
}
