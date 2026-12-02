package com.bappi.planningpocket.data.local

import androidx.room.TypeConverter
import com.bappi.planningpocket.data.local.entity.PaymentMethod
import com.bappi.planningpocket.data.local.entity.TransactionType

/**
 * Enums are saved by NAME ("EXPENSE"), never by position, so reordering or adding
 * enum values later can't silently change what old rows mean.
 */
class Converters {
    @TypeConverter
    fun transactionTypeToString(value: TransactionType): String = value.name

    @TypeConverter
    fun stringToTransactionType(value: String): TransactionType = TransactionType.valueOf(value)

    @TypeConverter
    fun paymentMethodToString(value: PaymentMethod): String = value.name

    @TypeConverter
    fun stringToPaymentMethod(value: String): PaymentMethod = PaymentMethod.valueOf(value)
}
