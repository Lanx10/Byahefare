package com.example

import com.example.domain.FareCalculationInput
import com.example.domain.FareCalculationResult
import com.example.domain.FareCalculatorEngine
import com.example.domain.RoundingMethod
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

class FareCalculatorEngineTest {

    private fun baseInput(
        originKm: String = "90.00",
        destKm: String = "220.00",
        originSeq: Int = 2,
        destSeq: Int = 5,
        rate: String = "1.50",
        minFare: String = "15.00",
        discountPct: String = "0.00",
        passengers: Int = 1,
        rounding: RoundingMethod = RoundingMethod.EXACT_CENTAVO
    ) = FareCalculationInput(
        routeId = 1L,
        routeName = "Pasay City – Lingayen",
        originPlaceId = 3L,
        originName = "Dau",
        originSequence = originSeq,
        originKm = BigDecimal(originKm),
        destinationPlaceId = 6L,
        destinationName = "Lingayen",
        destinationSequence = destSeq,
        destinationKm = BigDecimal(destKm),
        effectiveRatePerKm = BigDecimal(rate),
        usesCustomRouteRate = false,
        minimumFare = BigDecimal(minFare),
        roundingMethod = rounding,
        passengerCategoryName = if (discountPct == "0.00") "Regular" else "Discounted",
        discountPercent = BigDecimal(discountPct),
        passengerCount = passengers
    )

    @Test
    fun `dau to lingayen regular fare equals 195 pesos`() {
        val result = FareCalculatorEngine.calculate(baseInput()) as FareCalculationResult.Valid
        assertEquals(BigDecimal("130.00"), result.distanceKm)
        assertEquals(BigDecimal("195.00"), result.baseFarePerPassenger)
        assertEquals(BigDecimal("0.00"), result.discountAmountPerPassenger)
        assertEquals(BigDecimal("195.00"), result.finalFarePerPassenger)
        assertEquals(BigDecimal("195.00"), result.totalAmount)
    }

    @Test
    fun `student or senior 20 percent discount and multiple passengers`() {
        val result = FareCalculatorEngine.calculate(
            baseInput(discountPct = "20.00", passengers = 3)
        ) as FareCalculationResult.Valid
        assertEquals(BigDecimal("195.00"), result.baseFarePerPassenger)
        assertEquals(BigDecimal("39.00"), result.discountAmountPerPassenger)
        assertEquals(BigDecimal("156.00"), result.finalFarePerPassenger)
        assertEquals(BigDecimal("468.00"), result.totalAmount)
    }

    @Test
    fun `minimum fare floor applies for short trips`() {
        val result = FareCalculatorEngine.calculate(
            baseInput(originKm = "0", destKm = "5", originSeq = 1, destSeq = 2, rate = "1.50", minFare = "15.00")
        ) as FareCalculationResult.Valid
        assertTrue(result.minimumFareApplied)
        assertEquals(BigDecimal("7.50"), result.rawDistanceFare)
        assertEquals(BigDecimal("15.00"), result.baseFarePerPassenger)
        assertEquals(BigDecimal("15.00"), result.finalFarePerPassenger)
    }

    @Test
    fun `rounding methods apply accurately`() {
        // 13 KM * 1.35 = 17.55 -> 20% off = 14.04
        val ceilRes = FareCalculatorEngine.calculate(
            baseInput(originKm = "0", destKm = "13", originSeq = 1, destSeq = 2, rate = "1.35", discountPct = "20.00", rounding = RoundingMethod.CEIL_PESO)
        ) as FareCalculationResult.Valid
        assertEquals(BigDecimal("15.00"), ceilRes.finalFarePerPassenger)

        val quarterRes = FareCalculatorEngine.calculate(
            baseInput(originKm = "0", destKm = "13", originSeq = 1, destSeq = 2, rate = "1.35", discountPct = "20.00", rounding = RoundingMethod.NEAREST_QUARTER)
        ) as FareCalculationResult.Valid
        assertEquals(BigDecimal("14.00"), quarterRes.finalFarePerPassenger)
    }

    @Test
    fun `rejects destination before origin`() {
        val result = FareCalculatorEngine.calculate(
            baseInput(originSeq = 4, destSeq = 2)
        )
        assertTrue(result is FareCalculationResult.Invalid)
    }
}
