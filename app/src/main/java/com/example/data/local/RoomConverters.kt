package com.example.data.local

import androidx.room.TypeConverter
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
        runCatching { RoundingMethod.valueOf(it) }.getOrDefault(RoundingMethod.EXACT_CENTAVO)
    }
}
