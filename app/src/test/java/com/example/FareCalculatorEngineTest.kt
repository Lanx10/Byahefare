package com.example

import com.example.domain.DiscountType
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
        discountType: DiscountType = DiscountType.PERCENTAGE,
        discountPct: String = "0.00",
        discountPerKm: String = "0.00",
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
        passengerCategoryName = if (discountPct == "0.00" && discountPerKm == "0.00") "Regular" else "Discounted",
        discountType = discountType,
        discountPercent = BigDecimal(discountPct),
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
    fun `student or senior 20 percent discount and multiple passengers`() {
        val result = FareCalculatorEngine.calculate(
            baseInput(discountPct = "20.00", passengers = 3)
        ) as FareCalculationResult.Valid
        assertEquals(BigDecimal("195.00"), result.baseFarePerPassenger)
        assertEquals(BigDecimal("39.00"), result.discountAmountPerPassenger)
        assertEquals(BigDecimal("1.20"), result.effectiveRatePerKmAfterDiscount)
        assertEquals(BigDecimal("156.00"), result.finalFarePerPassenger)
        assertEquals(BigDecimal("468.00"), result.totalAmount)
    }

    @Test
    fun `peso per km discount reduces fare per km accurately`() {
        val result = FareCalculatorEngine.calculate(
            baseInput(
                discountType = DiscountType.PESO_PER_KM,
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
}
