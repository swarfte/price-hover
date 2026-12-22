package xyz.izadi.exploratu.currencies

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import xyz.izadi.exploratu.R
import xyz.izadi.exploratu.currencies.data.models.Currencies
import xyz.izadi.exploratu.currencies.data.models.Exchanges
import xyz.izadi.exploratu.currencies.data.models.OfflineRates
import xyz.izadi.exploratu.currencies.others.Utils.updateCurrencyViews
import xyz.izadi.exploratu.databinding.FragmentExchangeRatesDialogBinding
import xyz.izadi.exploratu.databinding.ItemExchangeRateBinding

/**
 * Lets the user set the exchange rates. MOP is the base and always 1, the other
 * fields are the amount of that currency which 1 MOP buys.
 */
@AndroidEntryPoint
class ExchangeRatesDialogFragment : BottomSheetDialogFragment() {

    private var _binding: FragmentExchangeRatesDialogBinding? = null

    // This property is only valid between onCreateView and
    // onDestroyView.
    private val binding
        get() = _binding

    private val vm by viewModels<CurrenciesViewModel>()

    private var currencies: Currencies? = null

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View = FragmentExchangeRatesDialogBinding.inflate(inflater, container, false).apply {
        _binding = this
    }.root

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding?.apply {
            setUpRows()
            setUpButtons()

            vm.currencies.onEach {
                currencies = it
                setUpRows()
            }.launchIn(viewLifecycleOwner.lifecycleScope)

            vm.rates.onEach { showRates(it.rates) }.launchIn(viewLifecycleOwner.lifecycleScope)
        }
    }

    // keeps the fields above the keyboard, see the style's windowSoftInputMode
    override fun getTheme(): Int = R.style.ThemeOverlay_MyTheme_BottomSheetDialog_Input

    override fun onStart() {
        super.onStart()
        (binding?.root?.parent as? View)?.let {
            BottomSheetBehavior.from(it).state = BottomSheetBehavior.STATE_EXPANDED
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private fun FragmentExchangeRatesDialogBinding.setUpRows() {
        showCurrency(OfflineRates.BASE_CODE, rowMop)
        showCurrency("CNY", rowCny)
        showCurrency("TWD", rowTwd)

        // MOP is what every rate is measured against, so its value never changes
        rowMop.etRate.setText("1")
        rowMop.tilRate.isEnabled = false
    }

    private fun showCurrency(code: String, row: ItemExchangeRateBinding) {
        val currency = currencies?.getCurrency(code) ?: return
        row.root.context.updateCurrencyViews(
            currency = currency,
            flagIv = row.ivCurrencyFlag,
            codeTv = row.tvCurrencyCode,
            descTv = row.tvCurrencyDesc
        )
    }

    private fun FragmentExchangeRatesDialogBinding.setUpButtons() {
        btReset.setOnClickListener {
            rowCny.tilRate.error = null
            rowTwd.tilRate.error = null
            rowCny.etRate.setText(formatRate(OfflineRates.DEFAULT_CNY_PER_MOP))
            rowTwd.etRate.setText(formatRate(OfflineRates.DEFAULT_TWD_PER_MOP))
        }
        btSave.setOnClickListener { saveRates() }

        rowCny.etRate.doAfterTextChanged { rowCny.tilRate.error = null }
        rowTwd.etRate.doAfterTextChanged { rowTwd.tilRate.error = null }
    }

    private fun FragmentExchangeRatesDialogBinding.showRates(rates: Exchanges?) {
        rates ?: return
        rowCny.etRate.setText(formatRate(rates.CNY))
        rowTwd.etRate.setText(formatRate(rates.TWD))
    }

    private fun FragmentExchangeRatesDialogBinding.saveRates() {
        val cnyPerMop = readRate(rowCny)
        val twdPerMop = readRate(rowTwd)
        if (cnyPerMop == null || twdPerMop == null) return

        // wait for the save before closing: the ViewModel goes away with this dialog
        viewLifecycleOwner.lifecycleScope.launch {
            vm.saveRates(cnyPerMop, twdPerMop).join()
            dismiss()
        }
    }

    // null when the field is not a number over 0, which is then flagged
    private fun readRate(row: ItemExchangeRateBinding): Float? =
        row.etRate.text?.toString()?.trim()?.replace(',', '.')?.toFloatOrNull()
            ?.takeIf { it > 0f }
            ?: run {
                row.tilRate.error = getString(R.string.exchange_rate_invalid)
                null
            }

    private fun formatRate(rate: Float) = rate.toString().removeSuffix(".0")
}
