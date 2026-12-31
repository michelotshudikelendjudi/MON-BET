package com.example.data.firebase

import androidx.annotation.Keep
import com.example.model.BetTicketRecord
import com.example.model.BetTicketStatus
import com.example.model.Currency
import com.example.model.DemoUserProfile
import com.example.model.WalletOperationType
import com.example.model.WalletTransaction
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class CloudUserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val countryIso: String = "CD",
    val phoneNumber: String = "",
    val usedPromoCode: String = "",
    val personalReferralCode: String = "MB-RDC26",
    val invitedCount: Long = 0L,
    val selectedCurrency: String = Currency.CDF.code,
    val balanceCdf: Double = Currency.CDF.defaultDemoBalance,
    val balanceUsd: Double = Currency.USD.defaultDemoBalance,
    val bonusBalanceCdf: Double = 0.0,
    val bonusBalanceUsd: Double = 0.0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toDomainProfile(): DemoUserProfile = DemoUserProfile(
        isRegistered = true,
        countryIso = countryIso.ifBlank { "CD" },
        phoneNumber = phoneNumber,
        usedPromoCode = usedPromoCode,
        personalReferralCode = personalReferralCode.ifBlank { "MB-RDC26" },
        invitedCount = invitedCount.toInt().coerceAtLeast(0)
    )

    fun toDomainCurrency(): Currency =
        Currency.entries.firstOrNull { it.code == selectedCurrency } ?: Currency.CDF
}

@Keep
@IgnoreExtraProperties
data class CloudBetTicket(
    @DocumentId val id: String = "",
    val userId: String = "",
    val ticketCode: String = "",
    val createdAtLabel: String = "",
    val status: String = BetTicketStatus.PENDING.name,
    val currency: String = Currency.CDF.code,
    val stakeAmount: Double = 0.0,
    val combinedOdds: Double = 1.0,
    val potentialGain: Double = 0.0,
    val picksSummary: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toDomain(): BetTicketRecord = BetTicketRecord(
        ticketId = ticketCode.ifBlank { id },
        createdAt = createdAtLabel,
        status = enumValues<BetTicketStatus>().firstOrNull { it.name == status }
            ?: BetTicketStatus.PENDING,
        currency = Currency.entries.firstOrNull { it.code == currency } ?: Currency.CDF,
        stakeAmount = stakeAmount,
        combinedOdds = combinedOdds,
        potentialGain = potentialGain,
        picksSummary = picksSummary
    )
}

@Keep
@IgnoreExtraProperties
data class CloudWalletTransaction(
    @DocumentId val id: String = "",
    val userId: String = "",
    val type: String = WalletOperationType.DEPOSIT.name,
    val label: String = "",
    val amount: Double = 0.0,
    val currency: String = Currency.CDF.code,
    val timestampLabel: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    fun toDomain(): WalletTransaction = WalletTransaction(
        id = id,
        type = enumValues<WalletOperationType>().firstOrNull { it.name == type }
            ?: WalletOperationType.DEPOSIT,
        label = label,
        amount = amount,
        currency = Currency.entries.firstOrNull { it.code == currency } ?: Currency.CDF,
        timestampLabel = timestampLabel
    )
}
