package com.example.domain

import java.math.BigDecimal
import java.math.RoundingMode

object FareCalculatorEngine {

    private val QUARTER = BigDecimal("0.25")

    fun calculate(input: FareCalculationInput): FareCalculationResult {
        if (input.passengerCount <= 0) {
            return FareCalculationResult.Invalid("Passenger count must be at least 1.")
        }
        if (input.originSequence == input.destinationSequence) {
            return FareCalculationResult.Invalid("Origin and destination cannot be the same stop.")
        }
        if (input.destinationSequence <= input.originSequence) {
            return FareCalculationResult.Invalid("Destination must come after Origin in the route sequence.")
        }

        val distanceKm = input.destinationKm.subtract(input.originKm).abs()
        if (distanceKm <= BigDecimal.ZERO) {
            return FareCalculationResult.Invalid(
                "Invalid kilometer positions: origin KM (${input.originKm}) and destination KM (${input.destinationKm}) cannot be identical."
            )
        }
        if (input.effectiveRatePerKm <= BigDecimal.ZERO) {
            return FareCalculationResult.Invalid("Peso per Kilometer rate must be greater than zero.")
        }
        if (input.minimumFare < BigDecimal.ZERO) {
            return FareCalculationResult.Invalid("Minimum fare cannot be negative.")
        }
        if (input.minimumKm < BigDecimal.ZERO) {
            return FareCalculationResult.Invalid("Minimum KM cannot be negative.")
        }
        if (input.discountPerKm < BigDecimal.ZERO) {
            return FareCalculationResult.Invalid("Discount per KM cannot be negative.")
        }

        val rawDistanceFare = distanceKm
            .multiply(input.effectiveRatePerKm)
            .setScale(2, RoundingMode.HALF_UP)

        val minimumFareNormalized = input.minimumFare.setScale(2, RoundingMode.HALF_UP)
        val minimumKmNormalized = input.minimumKm.setScale(2, RoundingMode.HALF_UP)
        val withinMinimumKm = minimumKmNormalized > BigDecimal.ZERO && distanceKm <= minimumKmNormalized
        val minimumFareApplied = withinMinimumKm || rawDistanceFare < minimumFareNormalized
        val baseFarePerPassenger = if (minimumFareApplied) minimumFareNormalized else rawDistanceFare

        val appliedDiscountPerKm = if (input.isDiscountApplied) {
            input.discountPerKm.min(input.effectiveRatePerKm)
        } else {
            BigDecimal.ZERO
        }

        val effectiveRateAfterDiscount = input.effectiveRatePerKm
            .subtract(appliedDiscountPerKm)
            .max(BigDecimal.ZERO)
            .setScale(2, RoundingMode.HALF_UP)

        val discountReferenceKm = if (withinMinimumKm) minimumKmNormalized else distanceKm
        val discountAmountPerPassenger = if (input.isDiscountApplied && appliedDiscountPerKm > BigDecimal.ZERO) {
            discountReferenceKm
                .multiply(appliedDiscountPerKm)
                .setScale(2, RoundingMode.HALF_UP)
                .min(baseFarePerPassenger)
        } else {
            BigDecimal.ZERO.setScale(2)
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
            isOriginExpressKm = input.isOriginExpressKm,
            destinationName = input.destinationName,
            destinationKm = input.destinationKm.setScale(2, RoundingMode.HALF_UP),
            isDestinationExpressKm = input.isDestinationExpressKm,
            distanceKm = distanceKm.setScale(2, RoundingMode.HALF_UP),
            ratePerKm = input.effectiveRatePerKm.setScale(2, RoundingMode.HALF_UP),
            effectiveRatePerKmAfterDiscount = effectiveRateAfterDiscount,
            usesCustomRouteRate = input.usesCustomRouteRate,
            rawDistanceFare = rawDistanceFare,
            baseFarePerPassenger = baseFarePerPassenger,
            minimumFareApplied = minimumFareApplied,
            minimumKm = minimumKmNormalized,
            passengerCategoryName = if (input.isDiscountApplied) "Discounted" else "Regular",
            isDiscountApplied = input.isDiscountApplied,
            discountPerKmAmount = appliedDiscountPerKm.setScale(2, RoundingMode.HALF_UP),
            discountAmountPerPassenger = discountAmountPerPassenger,
            isExpressMode = input.isExpressMode,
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
