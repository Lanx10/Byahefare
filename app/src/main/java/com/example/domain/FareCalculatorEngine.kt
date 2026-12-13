package com.example.domain

import java.math.BigDecimal
import java.math.RoundingMode

object FareCalculatorEngine {

    private val ONE_HUNDRED = BigDecimal("100")
    private val QUARTER = BigDecimal("0.25")

    fun calculate(input: FareCalculationInput): FareCalculationResult {
        if (input.passengerCount <= 0) {
            return FareCalculationResult.Invalid("Passenger count must be at least 1.")
        }
        if (input.originPlaceId == input.destinationPlaceId || input.originSequence == input.destinationSequence) {
            return FareCalculationResult.Invalid("Origin and destination cannot be the same stop.")
        }
        if (input.destinationSequence <= input.originSequence) {
            return FareCalculationResult.Invalid("Destination must come after Origin in the route sequence.")
        }

        val distanceKm = input.destinationKm.subtract(input.originKm)
        if (distanceKm <= BigDecimal.ZERO) {
            return FareCalculationResult.Invalid(
                "Invalid kilometer positions: destination KM (${input.destinationKm}) must be greater than origin KM (${input.originKm})."
            )
        }
        if (input.effectiveRatePerKm <= BigDecimal.ZERO) {
            return FareCalculationResult.Invalid("Peso per Kilometer rate must be greater than zero.")
        }
        if (input.minimumFare < BigDecimal.ZERO) {
            return FareCalculationResult.Invalid("Minimum fare cannot be negative.")
        }
        if (input.discountPercent < BigDecimal.ZERO || input.discountPercent > ONE_HUNDRED) {
            return FareCalculationResult.Invalid("Discount percentage must be between 0% and 100%.")
        }
        if (input.discountPerKm < BigDecimal.ZERO) {
            return FareCalculationResult.Invalid("Discount per KM cannot be negative.")
        }

        val rawDistanceFare = distanceKm
            .multiply(input.effectiveRatePerKm)
            .setScale(2, RoundingMode.HALF_UP)

        val minimumFareNormalized = input.minimumFare.setScale(2, RoundingMode.HALF_UP)
        val minimumFareApplied = rawDistanceFare < minimumFareNormalized
        val baseFarePerPassenger = if (minimumFareApplied) minimumFareNormalized else rawDistanceFare

        val effectiveRateAfterDiscount: BigDecimal
        val discountPerKmAmount: BigDecimal
        val discountAmountPerPassenger: BigDecimal

        when (input.discountType) {
            DiscountType.PERCENTAGE -> {
                discountPerKmAmount = input.effectiveRatePerKm
                    .multiply(input.discountPercent)
                    .divide(ONE_HUNDRED, 4, RoundingMode.HALF_UP)
                effectiveRateAfterDiscount = input.effectiveRatePerKm
                    .subtract(discountPerKmAmount)
                    .max(BigDecimal.ZERO)
                    .setScale(2, RoundingMode.HALF_UP)
                discountAmountPerPassenger = baseFarePerPassenger
                    .multiply(input.discountPercent)
                    .divide(ONE_HUNDRED, 2, RoundingMode.HALF_UP)
            }

            DiscountType.PESO_PER_KM -> {
                discountPerKmAmount = input.discountPerKm.min(input.effectiveRatePerKm)
                effectiveRateAfterDiscount = input.effectiveRatePerKm
                    .subtract(discountPerKmAmount)
                    .max(BigDecimal.ZERO)
                    .setScale(2, RoundingMode.HALF_UP)
                val rawPerKmDiscountTotal = distanceKm
                    .multiply(discountPerKmAmount)
                    .setScale(2, RoundingMode.HALF_UP)
                discountAmountPerPassenger = rawPerKmDiscountTotal.min(baseFarePerPassenger)
            }
        }

        val discountedFare = baseFarePerPassenger
            .subtract(discountAmountPerPassenger)
            .max(BigDecimal.ZERO)

        val finalFarePerPassenger = applyRounding(discountedFare, input.roundingMethod)
            .setScale(2, RoundingMode.HALF_UP)

        val totalAmount = finalFarePerPassenger
            .multiply(BigDecimal(input.passengerCount))
            .setScale(2, RoundingMode.HALF_UP)

        return FareCalculationResult.Valid(
            routeId = input.routeId,
            routeName = input.routeName,
            originName = input.originName,
            originKm = input.originKm.setScale(2, RoundingMode.HALF_UP),
            destinationName = input.destinationName,
            destinationKm = input.destinationKm.setScale(2, RoundingMode.HALF_UP),
            distanceKm = distanceKm.setScale(2, RoundingMode.HALF_UP),
            ratePerKm = input.effectiveRatePerKm.setScale(2, RoundingMode.HALF_UP),
            effectiveRatePerKmAfterDiscount = effectiveRateAfterDiscount,
            usesCustomRouteRate = input.usesCustomRouteRate,
            rawDistanceFare = rawDistanceFare,
            baseFarePerPassenger = baseFarePerPassenger,
            minimumFareApplied = minimumFareApplied,
            passengerCategoryName = input.passengerCategoryName,
            discountType = input.discountType,
            discountPercent = input.discountPercent.setScale(2, RoundingMode.HALF_UP),
            discountPerKmAmount = discountPerKmAmount.setScale(2, RoundingMode.HALF_UP),
            discountAmountPerPassenger = discountAmountPerPassenger,
            finalFarePerPassenger = finalFarePerPassenger,
            passengerCount = input.passengerCount,
            totalAmount = totalAmount,
            roundingMethod = input.roundingMethod,
            currencySymbol = input.currencySymbol
        )
    }

    fun applyRounding(amount: BigDecimal, method: RoundingMethod): BigDecimal {
        return when (method) {
            RoundingMethod.EXACT_CENTAVO -> amount.setScale(2, RoundingMode.HALF_UP)
            // .50 to .99 rounds UP; .00 to .49 rounds DOWN
            RoundingMethod.NEAREST_PESO -> amount.setScale(0, RoundingMode.HALF_UP).setScale(2)
            RoundingMethod.CEIL_PESO -> amount.setScale(0, RoundingMode.CEILING).setScale(2)
            RoundingMethod.FLOOR_PESO -> amount.setScale(0, RoundingMode.FLOOR).setScale(2)
            RoundingMethod.NEAREST_QUARTER -> {
                val quarters = amount.divide(QUARTER, 0, RoundingMode.HALF_UP)
                quarters.multiply(QUARTER).setScale(2, RoundingMode.HALF_UP)
            }
        }
    }
}
