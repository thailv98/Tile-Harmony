package com.frenzy.tileharmony.ui.shop

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.Toast
import androidx.activity.viewModels
import androidx.annotation.StringRes
import androidx.appcompat.app.AppCompatActivity
import com.frenzy.tileharmony.R
import com.frenzy.tileharmony.app
import com.frenzy.tileharmony.audio.Sound
import com.frenzy.tileharmony.billing.ShopItem
import com.frenzy.tileharmony.billing.ShopMessage
import com.frenzy.tileharmony.billing.ShopState
import com.frenzy.tileharmony.databinding.ActivityShopBinding
import com.frenzy.tileharmony.databinding.ItemCoinPackBinding
import com.frenzy.tileharmony.engine.GameEngine
import com.frenzy.tileharmony.progress.ProgressRules
import com.frenzy.tileharmony.ui.common.applyEdgeToEdge
import com.frenzy.tileharmony.ui.common.onTap

/** Sells Premium and coin packs. Everything here is optional; all levels can be played without. */
class ShopActivity : AppCompatActivity() {

    private val viewModel: ShopViewModel by viewModels()
    private lateinit var binding: ActivityShopBinding
    private val priceButtons = mutableMapOf<ShopItem, Button>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityShopBinding.inflate(layoutInflater)
        setContentView(binding.root)
        applyEdgeToEdge(binding.root)
        binding.lifecycleOwner = this
        binding.viewModel = viewModel

        binding.tvPremiumBenefits.text =
            getString(R.string.premium_benefits, GameEngine.PREMIUM_USES, GameEngine.FREE_USES)
        binding.tvCoinsUse.text = getString(R.string.coins_use, ProgressRules.EXTRA_USE_PRICE)
        priceButtons[ShopItem.PREMIUM] = binding.btnPremium
        ShopItem.COIN_PACKS.forEach { pack ->
            val row = ItemCoinPackBinding.inflate(layoutInflater, binding.coinPacks, true)
            row.tvCoins.text = getString(R.string.coins_description, pack.coins)
            priceButtons[pack] = row.btnPrice
        }
        priceButtons.forEach { (item, button) -> button.onTap { viewModel.buy(this, item) } }
        binding.btnRetry.onTap { viewModel.loadPrices() }
        binding.btnRestore.onTap { viewModel.restore() }
        binding.btnBack.onTap { finish() }

        viewModel.shop.observe(this) { state ->
            render()
            state.message?.let(::showMessage)
        }
        viewModel.progress.observe(this) { render() }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refresh()
    }

    private fun render() {
        val state = viewModel.shop.value ?: return
        val premium = viewModel.progress.value?.premium == true
        priceButtons.forEach { (item, button) ->
            val owned = item == ShopItem.PREMIUM && premium
            val price = state.prices[item]
            button.text = if (owned) getString(R.string.premium_active) else price ?: getString(R.string.no_price)
            button.isEnabled = !owned && price != null && !state.purchasing
            button.alpha = if (button.isEnabled || owned) 1f else DISABLED_ALPHA
        }
        binding.loading.visibility = visibleIf(state.loading)
        binding.unavailable.visibility = visibleIf(!state.loading && state.prices.isEmpty())
    }

    private fun visibleIf(condition: Boolean) = if (condition) View.VISIBLE else View.GONE

    private fun showMessage(message: ShopMessage) {
        viewModel.messageShown()
        if (message == ShopMessage.PREMIUM_BOUGHT || message == ShopMessage.COINS_BOUGHT) {
            app.audio.play(Sound.REWARD)
        }
        Toast.makeText(this, message.text, Toast.LENGTH_LONG).show()
    }

    private val ShopMessage.text: Int
        @StringRes get() = when (this) {
            ShopMessage.PREMIUM_BOUGHT -> R.string.shop_premium_bought
            ShopMessage.COINS_BOUGHT -> R.string.shop_coins_bought
            ShopMessage.PENDING -> R.string.shop_pending
            ShopMessage.CANCELLED -> R.string.shop_cancelled
            ShopMessage.FAILED -> R.string.shop_failed
            ShopMessage.OFFLINE -> R.string.shop_offline
            ShopMessage.RESTORED -> R.string.shop_restored
            ShopMessage.NOTHING_TO_RESTORE -> R.string.shop_nothing_to_restore
        }

    companion object {
        private const val DISABLED_ALPHA = 0.4f

        fun newIntent(context: Context) = Intent(context, ShopActivity::class.java)
    }
}
