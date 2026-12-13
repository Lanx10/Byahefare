package com.example

import com.example.domain.FareCalculationInput
import com.example.domain.FareCalculationResult
import com.example.domain.FareCalculatorEngine
import com.example.domain.GitHubUpdateChecker
import com.example.domain.MoneyFormatter
import com.example.domain.RoundingMethod
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
        isDiscountApplied: Boolean = false,
        discountPerKm: String = "0.30",
        passengers: Int = 1,
        rounding: RoundingMethod = RoundingMethod.NEAREST_PESO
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
        passengerCategoryName = if (isDiscountApplied) "Discounted" else "Regular",
        isDiscountApplied = isDiscountApplied,
        discountPerKm = BigDecimal(discountPerKm),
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
    fun `single peso per km discount reduces fare per km accurately`() {
        val result = FareCalculatorEngine.calculate(
            baseInput(
                isDiscountApplied = true,
                discountPerKm = "0.30",
                passengers = 2
            )
        ) as FareCalculationResult.Valid
        assertEquals(BigDecimal("1.20"), result.effectiveRatePerKmAfterDiscount)
        assertEquals(BigDecimal("39.00"), result.discountAmountPerPassenger)
        assertEquals(BigDecimal("156.00"), result.finalFarePerPassenger)
        assertEquals(BigDecimal("312.00"), result.totalAmount)
    }

    @Test
    fun `discount toggle off ignores configured discount per km`() {
        val result = FareCalculatorEngine.calculate(
            baseInput(
                isDiscountApplied = false,
                discountPerKm = "0.30",
                passengers = 1
            )
        ) as FareCalculationResult.Valid
        assertEquals(BigDecimal("1.50"), result.effectiveRatePerKmAfterDiscount)
        assertEquals(BigDecimal("0.00"), result.discountAmountPerPassenger)
        assertEquals(BigDecimal("195.00"), result.totalAmount)
    }

    @Test
    fun `standard peso rounding rounds 50 to 99 up and 00 to 49 down`() {
        // 10 KM * 1.54 = 15.40 -> rounds DOWN to 15.00
        val downRes = FareCalculatorEngine.calculate(
            baseInput(originKm = "00", destKm = "10", originSeq = 1, destSeq = 2, rate = "1.54")
        ) as FareCalculationResult.Valid
        assertEquals(BigDecimal("15.00"), downRes.finalFarePerPassenger)

        // 10 KM * 1.549 = 15.49 -> rounds DOWN to 15.00
        val down49Res = FareCalculatorEngine.calculate(
            baseInput(originKm = "00", destKm = "10", originSeq = 1, destSeq = 2, rate = "1.549")
        ) as FareCalculationResult.Valid
        assertEquals(BigDecimal("15.00"), down49Res.finalFarePerPassenger)

        // 10 KM * 1.55 = 15.50 -> rounds UP to 16.00
        val up50Res = FareCalculatorEngine.calculate(
            baseInput(originKm = "00", destKm = "10", originSeq = 1, destSeq = 2, rate = "1.55")
        ) as FareCalculationResult.Valid
        assertEquals(BigDecimal("16.00"), up50Res.finalFarePerPassenger)

        // 10 KM * 1.59 = 15.90 -> rounds UP to 16.00
        val up90Res = FareCalculatorEngine.calculate(
            baseInput(originKm = "00", destKm = "10", originSeq = 1, destSeq = 2, rate = "1.59")
        ) as FareCalculationResult.Valid
        assertEquals(BigDecimal("16.00"), up90Res.finalFarePerPassenger)
    }

    @Test
    fun `zero km formats as 00 KM`() {
        assertEquals("00 KM", MoneyFormatter.formatKm(BigDecimal("00")))
        assertEquals("00 KM", MoneyFormatter.formatKm(BigDecimal("0.00")))
        assertEquals("130 KM", MoneyFormatter.formatKm(BigDecimal("130.00")))
    }

    @Test
    fun `github repo normalization and version comparison work`() {
        assertEquals("user/byahefare", GitHubUpdateChecker.normalizeRepoSlug("https://github.com/user/byahefare.git"))
        assertEquals("user/byahefare", GitHubUpdateChecker.normalizeRepoSlug("user/byahefare"))
        assertTrue(GitHubUpdateChecker.isRemoteNewer("1.0", "v1.1"))
        assertFalse(GitHubUpdateChecker.isRemoteNewer("1.0", "v1.0"))
    }

    @Test
    fun `rejects destination before origin`() {
        val result = FareCalculatorEngine.calculate(
            baseInput(originSeq = 4, destSeq = 2)
        )
        assertTrue(result is FareCalculationResult.Invalid)
    }

    @Test
    fun `minimum 60 pesos in 21 km with 2_78 regular and 2_22 discounted calculates accurately`() {
        fun jobInput(distKm: String, discounted: Boolean) = FareCalculationInput(
            routeId = 1L,
            routeName = "Job Route",
            originPlaceId = 1L,
            originName = "Origin",
            originSequence = 1,
            originKm = BigDecimal("00"),
            destinationPlaceId = 2L,
            destinationName = "Dest",
            destinationSequence = 2,
            destinationKm = BigDecimal(distKm),
            effectiveRatePerKm = BigDecimal("2.78"),
            usesCustomRouteRate = false,
            minimumFare = BigDecimal("60.00"),
            minimumKm = BigDecimal("21.00"),
            roundingMethod = RoundingMethod.NEAREST_PESO,
            passengerCategoryName = if (discounted) "Discounted" else "Regular",
            isDiscountApplied = discounted,
            discountPerKm = BigDecimal("0.56"),
            passengerCount = 1
        )

        // Within 21 KM (10 KM and 21 KM): Regular = 60.00, Discounted = 48.00
        val reg10 = FareCalculatorEngine.calculate(jobInput("10", false)) as FareCalculationResult.Valid
        assertTrue(reg10.minimumFareApplied)
        assertEquals(BigDecimal("60.00"), reg10.totalAmount)

        val reg21 = FareCalculatorEngine.calculate(jobInput("21", false)) as FareCalculationResult.Valid
        assertTrue(reg21.minimumFareApplied)
        assertEquals(BigDecimal("60.00"), reg21.totalAmount)

        val disc10 = FareCalculatorEngine.calculate(jobInput("10", true)) as FareCalculationResult.Valid
        assertTrue(disc10.minimumFareApplied)
        assertEquals(BigDecimal("48.00"), disc10.totalAmount)

        val disc21 = FareCalculatorEngine.calculate(jobInput("21", true)) as FareCalculationResult.Valid
        assertTrue(disc21.minimumFareApplied)
        assertEquals(BigDecimal("48.00"), disc21.totalAmount)

        // Above 21 KM (22 KM): 22 * 2.78 = 61.16 -> 61.00; 22 * 2.22 = 48.84 -> 49.00
        val reg22 = FareCalculatorEngine.calculate(jobInput("22", false)) as FareCalculationResult.Valid
        assertFalse(reg22.minimumFareApplied)
        assertEquals(BigDecimal("61.00"), reg22.totalAmount)

        val disc22 = FareCalculatorEngine.calculate(jobInput("22", true)) as FareCalculationResult.Valid
        assertFalse(disc22.minimumFareApplied)
        assertEquals(BigDecimal("49.00"), disc22.totalAmount)

        // 50 KM: 50 * 2.78 = 139.00; 50 * 2.22 = 111.00
        val reg50 = FareCalculatorEngine.calculate(jobInput("50", false)) as FareCalculationResult.Valid
        assertEquals(BigDecimal("139.00"), reg50.totalAmount)

        val disc50 = FareCalculatorEngine.calculate(jobInput("50", true)) as FareCalculationResult.Valid
        assertEquals(BigDecimal("111.00"), disc50.totalAmount)
    }
}


