package com.example.data.firebase

import android.content.Context
import com.example.R
import com.example.model.BetTicketRecord
import com.example.model.BetTicketStatus
import com.example.model.Currency
import com.example.model.DemoUserProfile
import com.example.model.WalletTransaction
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class MonBetFirestoreRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    private fun checkMatchesSignedInUser(userId: String) {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user changed; refusing cross-user Firestore operation." }
    }

    fun observeUserProfile(userId: String): Flow<CloudUserProfile?> = flow {
        val uid = requireUserId()
        if (uid != userId) return@flow
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(
                        CloudUserProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeTickets(userId: String): Flow<List<CloudBetTicket>> = flow {
        val uid = requireUserId()
        if (uid != userId) return@flow
        val path = "users/$uid/tickets"
        emitAll(
            db.collection("users").document(uid).collection("tickets")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(25)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CloudBetTicket::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeTransactions(userId: String): Flow<List<CloudWalletTransaction>> = flow {
        val uid = requireUserId()
        if (uid != userId) return@flow
        val path = "users/$uid/transactions"
        emitAll(
            db.collection("users").document(uid).collection("transactions")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(25)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CloudWalletTransaction::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun ensureUserProfile(
        userId: String,
        displayName: String,
        email: String,
        profile: DemoUserProfile,
        selectedCurrency: Currency,
        balanceCdf: Double,
        balanceUsd: Double,
        bonusBalanceCdf: Double,
        bonusBalanceUsd: Double
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            checkMatchesSignedInUser(userId)
            val docRef = db.collection("users").document(userId)
            val existing = docRef.get().await()
            if (!existing.exists()) {
                val payload = mapOf(
                    "userId" to userId,
                    "displayName" to displayName.take(80),
                    "email" to email.take(120),
                    "countryIso" to profile.countryIso.take(4).ifBlank { "CD" },
                    "phoneNumber" to profile.phoneNumber.take(20),
                    "usedPromoCode" to profile.usedPromoCode.take(30),
                    "personalReferralCode" to profile.personalReferralCode.take(30).ifBlank { "MB-RDC26" },
                    "invitedCount" to profile.invitedCount.coerceIn(0, 1_000_000),
                    "selectedCurrency" to selectedCurrency.code,
                    "balanceCdf" to balanceCdf.coerceIn(0.0, 1_000_000_000.0),
                    "balanceUsd" to balanceUsd.coerceIn(0.0, 1_000_000.0),
                    "bonusBalanceCdf" to bonusBalanceCdf.coerceIn(0.0, 1_000_000_000.0),
                    "bonusBalanceUsd" to bonusBalanceUsd.coerceIn(0.0, 1_000_000.0),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateUserProfileAndBalances(
        userId: String,
        displayName: String? = null,
        email: String? = null,
        profile: DemoUserProfile? = null,
        selectedCurrency: Currency? = null,
        balanceCdf: Double? = null,
        balanceUsd: Double? = null,
        bonusBalanceCdf: Double? = null,
        bonusBalanceUsd: Double? = null
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            checkMatchesSignedInUser(userId)
            val updates = mutableMapOf<String, Any>(
                "updatedAt" to FieldValue.serverTimestamp()
            )
            displayName?.let { updates["displayName"] = it.take(80) }
            email?.let { updates["email"] = it.take(120) }
            profile?.let {
                updates["countryIso"] = it.countryIso.take(4).ifBlank { "CD" }
                updates["phoneNumber"] = it.phoneNumber.take(20)
                updates["usedPromoCode"] = it.usedPromoCode.take(30)
                updates["personalReferralCode"] = it.personalReferralCode.take(30).ifBlank { "MB-RDC26" }
                updates["invitedCount"] = it.invitedCount.coerceIn(0, 1_000_000)
            }
            selectedCurrency?.let { updates["selectedCurrency"] = it.code }
            balanceCdf?.let { updates["balanceCdf"] = it.coerceIn(0.0, 1_000_000_000.0) }
            balanceUsd?.let { updates["balanceUsd"] = it.coerceIn(0.0, 1_000_000.0) }
            bonusBalanceCdf?.let { updates["bonusBalanceCdf"] = it.coerceIn(0.0, 1_000_000_000.0) }
            bonusBalanceUsd?.let { updates["bonusBalanceUsd"] = it.coerceIn(0.0, 1_000_000.0) }

            db.collection("users").document(userId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun createTicket(userId: String, ticket: BetTicketRecord): Result<Unit> {
        val safeDocId = ticket.ticketId.filter { it.isLetterOrDigit() || it == '_' || it == '-' }.take(20)
        val path = "users/$userId/tickets/$safeDocId"
        return try {
            checkMatchesSignedInUser(userId)
            require(safeDocId.length >= 3) { "Ticket code must be at least 3 valid characters" }
            require(ticket.picksSummary.isNotEmpty()) { "Ticket must contain at least one pick" }

            val payload = mapOf(
                "userId" to userId,
                "ticketCode" to safeDocId,
                "createdAtLabel" to ticket.createdAt.take(40),
                "status" to BetTicketStatus.PENDING.name,
                "currency" to ticket.currency.code,
                "stakeAmount" to ticket.stakeAmount.coerceIn(0.01, 10_000_000.0),
                "combinedOdds" to ticket.combinedOdds.coerceIn(1.0, 1_000_000.0),
                "potentialGain" to ticket.potentialGain.coerceIn(0.01, 100_000_000.0),
                "picksSummary" to ticket.picksSummary.take(20).map { it.take(200) },
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("users").document(userId)
                .collection("tickets").document(safeDocId)
                .set(payload)
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateTicketStatus(
        userId: String,
        ticketId: String,
        newStatus: BetTicketStatus
    ): Result<Unit> {
        val safeDocId = ticketId.filter { it.isLetterOrDigit() || it == '_' || it == '-' }.take(20)
        val path = "users/$userId/tickets/$safeDocId"
        return try {
            checkMatchesSignedInUser(userId)
            require(newStatus != BetTicketStatus.PENDING) { "Ticket status transition must be terminal" }
            db.collection("users").document(userId)
                .collection("tickets").document(safeDocId)
                .update(
                    mapOf(
                        "status" to newStatus.name,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun createTransaction(userId: String, tx: WalletTransaction): Result<Unit> {
        val safeId = tx.id.filter { it.isLetterOrDigit() || it == '_' || it == '-' }.take(128)
        val path = "users/$userId/transactions/$safeId"
        return try {
            checkMatchesSignedInUser(userId)
            require(safeId.isNotEmpty()) { "Transaction ID must not be blank" }
            val payload = mapOf(
                "userId" to userId,
                "type" to tx.type.name,
                "label" to tx.label.take(160).ifBlank { tx.type.name },
                "amount" to tx.amount.coerceIn(0.01, 100_000_000.0),
                "currency" to tx.currency.code,
                "timestampLabel" to tx.timestampLabel.take(40),
                "createdAt" to FieldValue.serverTimestamp()
            )
            db.collection("users").document(userId)
                .collection("transactions").document(safeId)
                .set(payload)
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun clearUserSimulationData(
        userId: String,
        balanceCdfDefault: Double,
        balanceUsdDefault: Double
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            checkMatchesSignedInUser(userId)
            val userRef = db.collection("users").document(userId)
            val ticketsSnap = userRef.collection("tickets").limit(100).get().await()
            val txsSnap = userRef.collection("transactions").limit(100).get().await()
            val batch = db.batch()
            ticketsSnap.documents.forEach { batch.delete(it.reference) }
            txsSnap.documents.forEach { batch.delete(it.reference) }
            batch.update(
                userRef,
                mapOf(
                    "balanceCdf" to balanceCdfDefault,
                    "balanceUsd" to balanceUsdDefault,
                    "bonusBalanceCdf" to 0.0,
                    "bonusBalanceUsd" to 0.0,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }
}
