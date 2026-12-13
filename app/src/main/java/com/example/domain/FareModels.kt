package com.example.domain

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

enum class RoundingMethod(val label: String, val description: String) {
    EXACT_CENTAVO("Exact Centavo (₱0.01)", "Standard 2-decimal Philippine Peso rounding"),
    NEAREST_PESO("Nearest Peso (₱1.00)", "Round to nearest whole Peso (half-up)"),
    CEIL_PESO("Round Up Peso (₱1.00)", "Always round up to the next whole Peso"),
    FLOOR_PESO("Round Down Peso (₱1.00)", "Always round down to the lower whole Peso"),
    NEAREST_QUARTER("Nearest ₱0.25", "Round to the nearest 25 centavos")
}

data class FareCalculationInput(
    val routeId: Long,
    val routeName: String,
    val originPlaceId: Long,
    val originName: String,
    val originSequence: Int,
    val originKm: BigDecimal,
    val destinationPlaceId: Long,
    val destinationName: String,
    val destinationSequence: Int,
    val destinationKm: BigDecimal,
    val effectiveRatePerKm: BigDecimal,
    val usesCustomRouteRate: Boolean,
    val minimumFare: BigDecimal,
    val roundingMethod: RoundingMethod,
    val passengerCategoryName: String,
    val discountPercent: BigDecimal,
    val passengerCount: Int,
    val currencySymbol: String = "₱"
)

sealed interface FareCalculationResult {
    data class Valid(
        val routeId: Long,
        val routeName: String,
        val originName: String,
        val originKm: BigDecimal,
        val destinationName: String,
        val destinationKm: BigDecimal,
        val distanceKm: BigDecimal,
        val ratePerKm: BigDecimal,
        val usesCustomRouteRate: Boolean,
        val rawDistanceFare: BigDecimal,
        val baseFarePerPassenger: BigDecimal,
        val minimumFareApplied: Boolean,
        val passengerCategoryName: String,
        val discountPercent: BigDecimal,
        val discountAmountPerPassenger: BigDecimal,
        val finalFarePerPassenger: BigDecimal,
        val passengerCount: Int,
        val totalAmount: BigDecimal,
        val roundingMethod: RoundingMethod,
        val currencySymbol: String
    ) : FareCalculationResult

    data class Invalid(val reason: String) : FareCalculationResult
}

object MoneyFormatter {
    private val currencySymbols = DecimalFormatSymbols(Locale.US).apply {
        groupingSeparator = ','
        decimalSeparator = '.'
    }

    fun formatCurrency(amount: BigDecimal, symbol: String = "₱"): String {
        val scaled = amount.setScale(2, RoundingMode.HALF_UP)
        val formatter = DecimalFormat("#,##0.00", currencySymbols)
        return "$symbol${formatter.format(scaled)}"
    }

    fun formatKm(km: BigDecimal): String {
        val stripped = km.stripTrailingZeros()
        val text = if (stripped.scale() <= 0) {
            stripped.setScale(0, RoundingMode.UNNECESSARY).toPlainString()
        } else {
            km.setScale(2, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()
        }
        return "$text KM"
    }

    fun formatDecimalPlain(value: BigDecimal, scale: Int = 2): String {
        return value.setScale(scale, RoundingMode.HALF_UP).toPlainString()
    }
}
