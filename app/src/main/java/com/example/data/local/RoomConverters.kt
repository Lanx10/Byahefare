package com.example.data.local

import androidx.room.TypeConverter
import com.example.domain.DiscountType
import com.example.domain.RoundingMethod
import java.math.BigDecimal

class RoomConverters {
    @TypeConverter
    fun fromBigDecimal(value: BigDecimal?): String? = value?.toPlainString()

    @TypeConverter
    fun toBigDecimal(value: String?): BigDecimal? = value?.let {
        runCatching { BigDecimal(it) }.getOrNull()
    }

    @TypeConverter
    fun fromRoundingMethod(method: RoundingMethod?): String? = method?.name

    @TypeConverter
    fun toRoundingMethod(name: String?): RoundingMethod? = name?.let {
        runCatching { RoundingMethod.valueOf(it) }.getOrDefault(RoundingMethod.NEAREST_PESO)
    }

    @TypeConverter
    fun fromDiscountType(type: DiscountType?): String? = type?.name

    @TypeConverter
    fun toDiscountType(name: String?): DiscountType? = name?.let {
        runCatching { DiscountType.valueOf(it) }.getOrDefault(DiscountType.PERCENTAGE)
    }
}
