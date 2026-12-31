package com.example.kingdom.online

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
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
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

class OnlineRepository(context: Context) {
    private val appContext = context.applicationContext
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance(
        appContext.getString(R.string.firestore_database_id)
    )
    private val auth get() = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("برای استفاده از بخش آنلاین ابتدا با گوگل وارد شوید.")

    private fun todayDateKey(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    private fun extractFirestoreError(error: Throwable): FirebaseFirestoreException? =
        generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()

    private fun mapErrorFa(error: Throwable): String {
        val fs = extractFirestoreError(error)
        return when (fs?.code) {
            FirebaseFirestoreException.Code.PERMISSION_DENIED -> "دسترسی رد شد؛ عضویت یا نقش خود را بررسی کنید."
            FirebaseFirestoreException.Code.UNAVAILABLE -> "اتصال به سرور برقرار نشد؛ اینترنت خود را بررسی کنید."
            FirebaseFirestoreException.Code.NOT_FOUND -> "اطلاعات مورد نظر یافت نشد."
            else -> error.localizedMessage ?: "خطا در ارتباط با سرور آنلاین."
        }
    }

    // ---------- Profiles & Global Rankings ----------

    fun observePlayerProfile(uid: String): Flow<OnlineStreamState<PlayerProfile?>> =
        db.collection("players").document(uid)
            .snapshots()
            .map<DocumentSnapshot, OnlineStreamState<PlayerProfile?>> { snap ->
                val profile = if (snap.exists()) {
                    snap.toObject(PlayerProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                } else null
                OnlineStreamState.Success(profile)
            }
            .catch { error ->
                if (error is CancellationException && extractFirestoreError(error) == null) throw error
                emit(OnlineStreamState.Error(mapErrorFa(error)))
            }

    fun observeLeaderboard(limit: Long = 30L): Flow<OnlineStreamState<List<PlayerProfile>>> =
        db.collection("players")
            .orderBy("powerScore", Query.Direction.DESCENDING)
            .limit(limit.coerceIn(1L, 50L))
            .snapshots()
            .map<_, OnlineStreamState<List<PlayerProfile>>> { snap ->
                val list = snap.documents.mapNotNull {
                    it.toObject(PlayerProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                OnlineStreamState.Success(list)
            }
            .catch { error ->
                if (error is CancellationException && extractFirestoreError(error) == null) throw error
                emit(OnlineStreamState.Error(mapErrorFa(error)))
            }

    suspend fun upsertProfile(
        displayName: String,
        kingdomName: String,
        level: Int,
        powerScore: Int,
        wins: Int,
        daysSurvived: Int,
        allianceId: String = "",
        allianceTag: String = "",
    ): Result<Unit> {
        val path = runCatching { "players/${requireUserId()}" }.getOrNull()
        return try {
            val uid = requireUserId()
            val docRef = db.collection("players").document(uid)
            val snap = docRef.get().await()
            val cleanDisplay = displayName.trim().ifBlank { "فرمانده" }.take(40)
            val cleanKingdom = kingdomName.trim().ifBlank { "قلمرو نوین" }.take(40)
            val safeLevel = level.coerceIn(1, 200)
            val safePower = powerScore.coerceIn(0, 10_000_000)
            val safeWins = wins.coerceIn(0, 100_000)
            val safeDays = daysSurvived.coerceIn(0, 100_000)
            if (snap.exists()) {
                val updates = mapOf(
                    "displayName" to cleanDisplay,
                    "kingdomName" to cleanKingdom,
                    "level" to safeLevel,
                    "powerScore" to safePower,
                    "wins" to safeWins,
                    "daysSurvived" to safeDays,
                    "allianceId" to allianceId.take(64),
                    "allianceTag" to allianceTag.take(8),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                docRef.update(updates).await()
            } else {
                val payload = mapOf(
                    "ownerUid" to uid,
                    "displayName" to cleanDisplay,
                    "kingdomName" to cleanKingdom,
                    "level" to safeLevel,
                    "powerScore" to safePower,
                    "wins" to safeWins,
                    "daysSurvived" to safeDays,
                    "allianceId" to allianceId.take(64),
                    "allianceTag" to allianceTag.take(8),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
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

    // ---------- Cloud Saves ----------

    fun observeCloudSaves(uid: String): Flow<OnlineStreamState<List<CloudSaveDoc>>> =
        db.collection("players").document(uid).collection("cloudSaves")
            .snapshots()
            .map<_, OnlineStreamState<List<CloudSaveDoc>>> { snap ->
                val list = snap.documents.mapNotNull {
                    it.toObject(CloudSaveDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }.sortedBy { it.slotId }
                OnlineStreamState.Success(list)
            }
            .catch { error ->
                if (error is CancellationException && extractFirestoreError(error) == null) throw error
                emit(OnlineStreamState.Error(mapErrorFa(error)))
            }

    suspend fun uploadCloudSave(
        slotId: Int,
        title: String,
        schemaVersion: Int,
        dayNumber: Int,
        population: Int,
        gold: Int,
        buildingsCount: Int,
        payloadJson: String,
        clientUpdatedAtMs: Long,
    ): Result<Unit> {
        val safeSlot = slotId.coerceIn(1, 3)
        val path = runCatching { "players/${requireUserId()}/cloudSaves/slot_$safeSlot" }.getOrNull()
        return try {
            val uid = requireUserId()
            if (payloadJson.length > 450_000) {
                return Result.failure(IllegalArgumentException("حجم ذخیره بیش از حد مجاز ابری است."))
            }
            val ref = db.collection("players").document(uid).collection("cloudSaves").document("slot_$safeSlot")
            val snap = ref.get().await()
            if (snap.exists()) {
                val updates = mapOf(
                    "title" to title.trim().ifBlank { "ذخیره ابری $safeSlot" }.take(80),
                    "schemaVersion" to schemaVersion.coerceIn(1, 50),
                    "dayNumber" to dayNumber.coerceIn(1, 100_000),
                    "population" to population.coerceIn(0, 100_000),
                    "gold" to gold.coerceIn(0, 100_000_000),
                    "buildingsCount" to buildingsCount.coerceIn(0, 5000),
                    "clientUpdatedAtMs" to clientUpdatedAtMs.coerceAtLeast(1L),
                    "payloadJson" to payloadJson,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                ref.update(updates).await()
            } else {
                val payload = mapOf(
                    "ownerUid" to uid,
                    "slotId" to safeSlot,
                    "title" to title.trim().ifBlank { "ذخیره ابری $safeSlot" }.take(80),
                    "schemaVersion" to schemaVersion.coerceIn(1, 50),
                    "dayNumber" to dayNumber.coerceIn(1, 100_000),
                    "population" to population.coerceIn(0, 100_000),
                    "gold" to gold.coerceIn(0, 100_000_000),
                    "buildingsCount" to buildingsCount.coerceIn(0, 5000),
                    "clientUpdatedAtMs" to clientUpdatedAtMs.coerceAtLeast(1L),
                    "payloadJson" to payloadJson,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                ref.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // ---------- Alliances & Roster ----------

    fun observeAlliances(limit: Long = 30L): Flow<OnlineStreamState<List<AllianceDoc>>> =
        db.collection("alliances")
            .orderBy("warWins", Query.Direction.DESCENDING)
            .limit(limit.coerceIn(1L, 50L))
            .snapshots()
            .map<_, OnlineStreamState<List<AllianceDoc>>> { snap ->
                val list = snap.documents.mapNotNull {
                    it.toObject(AllianceDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                OnlineStreamState.Success(list)
            }
            .catch { error ->
                if (error is CancellationException && extractFirestoreError(error) == null) throw error
                emit(OnlineStreamState.Error(mapErrorFa(error)))
            }

    fun observeAllianceMembers(allianceId: String): Flow<OnlineStreamState<List<AllianceMemberDoc>>> =
        db.collection("alliances").document(allianceId).collection("members")
            .snapshots()
            .map<_, OnlineStreamState<List<AllianceMemberDoc>>> { snap ->
                val list = snap.documents.mapNotNull {
                    it.toObject(AllianceMemberDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                OnlineStreamState.Success(list)
            }
            .catch { error ->
                if (error is CancellationException && extractFirestoreError(error) == null) throw error
                emit(OnlineStreamState.Error(mapErrorFa(error)))
            }

    suspend fun createAlliance(
        name: String,
        tag: String,
        description: String,
        leaderName: String,
        kingdomName: String,
        powerScore: Int,
    ): Result<String> {
        val allianceId = "al_" + UUID.randomUUID().toString().replace("-", "").take(16)
        return try {
            val uid = requireUserId()
            val cleanName = name.trim().take(40)
            val cleanTag = tag.trim().uppercase().take(6)
            if (cleanName.length < 2 || cleanTag.length < 2) {
                return Result.failure(IllegalArgumentException("نام و تگ اتحاد باید حداقل ۲ نویسه باشند."))
            }
            val allianceRef = db.collection("alliances").document(allianceId)
            val memberRef = allianceRef.collection("members").document(uid)
            val playerRef = db.collection("players").document(uid)
            val playerExists = playerRef.get().await().exists()

            val batch = db.batch()
            batch.set(
                allianceRef,
                mapOf(
                    "name" to cleanName,
                    "tag" to cleanTag,
                    "description" to description.trim().take(200),
                    "announcement" to "به اتحاد $cleanName خوش آمدید!",
                    "leaderUid" to uid,
                    "leaderName" to leaderName.trim().ifBlank { "فرمانده" }.take(40),
                    "level" to 1,
                    "treasuryGold" to 0,
                    "warWins" to 0,
                    "warLosses" to 0,
                    "memberUids" to listOf(uid),
                    "memberCount" to 1,
                    "maxMembers" to 20,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            )
            batch.set(
                memberRef,
                mapOf(
                    "uid" to uid,
                    "allianceId" to allianceId,
                    "displayName" to leaderName.trim().ifBlank { "فرمانده" }.take(40),
                    "kingdomName" to kingdomName.trim().ifBlank { "قلمرو نوین" }.take(40),
                    "rank" to AllianceRank.LEADER.name,
                    "powerScore" to powerScore.coerceIn(0, 10_000_000),
                    "donatedGold" to 0,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            )
            if (playerExists) {
                batch.update(
                    playerRef,
                    mapOf(
                        "allianceId" to allianceId,
                        "allianceTag" to cleanTag,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
            } else {
                batch.set(
                    playerRef,
                    mapOf(
                        "ownerUid" to uid,
                        "displayName" to leaderName.trim().ifBlank { "فرمانده" }.take(40),
                        "kingdomName" to kingdomName.trim().ifBlank { "قلمرو نوین" }.take(40),
                        "level" to 1,
                        "powerScore" to powerScore.coerceIn(0, 10_000_000),
                        "wins" to 0,
                        "daysSurvived" to 1,
                        "allianceId" to allianceId,
                        "allianceTag" to cleanTag,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
            }
            batch.commit().await()
            Result.success(allianceId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "alliances/$allianceId")
            Result.failure(e)
        }
    }

    suspend fun joinAlliance(
        alliance: AllianceDoc,
        displayName: String,
        kingdomName: String,
        powerScore: Int,
    ): Result<Unit> {
        return try {
            val uid = requireUserId()
            if (uid in alliance.memberUids) return Result.success(Unit)
            if (alliance.memberCount >= alliance.maxMembers) {
                return Result.failure(IllegalStateException("ظرفیت این اتحاد تکمیل است."))
            }
            val allianceRef = db.collection("alliances").document(alliance.id)
            val memberRef = allianceRef.collection("members").document(uid)
            val playerRef = db.collection("players").document(uid)
            val playerExists = playerRef.get().await().exists()
            val newMembers = alliance.memberUids + uid

            val batch = db.batch()
            batch.update(
                allianceRef,
                mapOf(
                    "memberUids" to newMembers,
                    "memberCount" to newMembers.size,
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            )
            batch.set(
                memberRef,
                mapOf(
                    "uid" to uid,
                    "allianceId" to alliance.id,
                    "displayName" to displayName.trim().ifBlank { "فرمانده" }.take(40),
                    "kingdomName" to kingdomName.trim().ifBlank { "قلمرو نوین" }.take(40),
                    "rank" to AllianceRank.MEMBER.name,
                    "powerScore" to powerScore.coerceIn(0, 10_000_000),
                    "donatedGold" to 0,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            )
            if (playerExists) {
                batch.update(
                    playerRef,
                    mapOf(
                        "allianceId" to alliance.id,
                        "allianceTag" to alliance.tag.take(8),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
            } else {
                batch.set(
                    playerRef,
                    mapOf(
                        "ownerUid" to uid,
                        "displayName" to displayName.trim().ifBlank { "فرمانده" }.take(40),
                        "kingdomName" to kingdomName.trim().ifBlank { "قلمرو نوین" }.take(40),
                        "level" to 1,
                        "powerScore" to powerScore.coerceIn(0, 10_000_000),
                        "wins" to 0,
                        "daysSurvived" to 1,
                        "allianceId" to alliance.id,
                        "allianceTag" to alliance.tag.take(8),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "alliances/${alliance.id}")
            Result.failure(e)
        }
    }

    suspend fun leaveAlliance(alliance: AllianceDoc): Result<Unit> {
        return try {
            val uid = requireUserId()
            if (alliance.leaderUid == uid) {
                return Result.failure(IllegalStateException("رهبر اتحاد نمی‌تواند قبل از انحلال خارج شود."))
            }
            val allianceRef = db.collection("alliances").document(alliance.id)
            val playerRef = db.collection("players").document(uid)
            val playerExists = playerRef.get().await().exists()
            val newMembers = alliance.memberUids.filter { it != uid }
            val batch = db.batch()
            batch.update(
                allianceRef,
                mapOf(
                    "memberUids" to newMembers,
                    "memberCount" to newMembers.size,
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            )
            batch.delete(allianceRef.collection("members").document(uid))
            if (playerExists) {
                batch.update(
                    playerRef,
                    mapOf("allianceId" to "", "allianceTag" to "", "updatedAt" to FieldValue.serverTimestamp()),
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "alliances/${alliance.id}")
            Result.failure(e)
        }
    }

    suspend fun updateAnnouncement(allianceId: String, announcement: String): Result<Unit> {
        return try {
            requireUserId()
            db.collection("alliances").document(allianceId).update(
                mapOf(
                    "announcement" to announcement.trim().take(200),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "alliances/$allianceId")
            Result.failure(e)
        }
    }

    suspend fun donateTreasury(alliance: AllianceDoc, amount: Int): Result<Unit> {
        val safeAmount = amount.coerceIn(1, 50_000)
        return try {
            val uid = requireUserId()
            val allianceRef = db.collection("alliances").document(alliance.id)
            val memberRef = allianceRef.collection("members").document(uid)
            db.runTransaction { tx ->
                val aSnap = tx.get(allianceRef)
                val curGold = (aSnap.get("treasuryGold") as? Number)?.toInt() ?: 0
                val mSnap = tx.get(memberRef)
                val curDonated = (mSnap.get("donatedGold") as? Number)?.toInt() ?: 0
                tx.update(
                    allianceRef,
                    mapOf(
                        "treasuryGold" to curGold + safeAmount,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
                if (mSnap.exists()) {
                    tx.update(
                        memberRef,
                        mapOf(
                            "donatedGold" to curDonated + safeAmount,
                            "updatedAt" to FieldValue.serverTimestamp(),
                        ),
                    )
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "alliances/${alliance.id}")
            Result.failure(e)
        }
    }

    suspend fun updateMemberRank(allianceId: String, targetUid: String, newRank: AllianceRank): Result<Unit> {
        return try {
            requireUserId()
            if (newRank == AllianceRank.LEADER) {
                return Result.failure(IllegalArgumentException("انتقال رهبری از این بخش مجاز نیست."))
            }
            db.collection("alliances").document(allianceId)
                .collection("members").document(targetUid)
                .update(mapOf("rank" to newRank.name, "updatedAt" to FieldValue.serverTimestamp()))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "alliances/$allianceId/members/$targetUid")
            Result.failure(e)
        }
    }

    // ---------- Alliance Chat ----------

    fun observeMessages(allianceId: String): Flow<OnlineStreamState<List<AllianceChatMessage>>> =
        db.collection("alliances").document(allianceId).collection("messages")
            .orderBy("createdAt", Query.Direction.ASCENDING)
            .limitToLast(60)
            .snapshots()
            .map<_, OnlineStreamState<List<AllianceChatMessage>>> { snap ->
                val list = snap.documents.mapNotNull {
                    it.toObject(AllianceChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                OnlineStreamState.Success(list)
            }
            .catch { error ->
                if (error is CancellationException && extractFirestoreError(error) == null) throw error
                emit(OnlineStreamState.Error(mapErrorFa(error)))
            }

    suspend fun sendMessage(
        allianceId: String,
        senderName: String,
        senderRank: AllianceRank,
        text: String,
        kind: String = "CHAT",
    ): Result<Unit> {
        val msgId = "msg_" + UUID.randomUUID().toString().replace("-", "").take(16)
        return try {
            val uid = requireUserId()
            val clean = text.trim().take(400)
            if (clean.isEmpty()) return Result.failure(IllegalArgumentException("متن پیام خالی است."))
            db.collection("alliances").document(allianceId).collection("messages").document(msgId)
                .set(
                    mapOf(
                        "allianceId" to allianceId,
                        "senderUid" to uid,
                        "senderName" to senderName.trim().ifBlank { "فرمانده" }.take(40),
                        "senderRank" to senderRank.name,
                        "text" to clean,
                        "kind" to if (kind in setOf("CHAT", "SYSTEM", "WAR")) kind else "CHAT",
                        "createdAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "alliances/$allianceId/messages/$msgId")
            Result.failure(e)
        }
    }

    // ---------- Resource Help Requests ----------

    fun observeResourceRequests(allianceId: String): Flow<OnlineStreamState<List<ResourceHelpRequest>>> =
        db.collection("alliances").document(allianceId).collection("requests")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(30)
            .snapshots()
            .map<_, OnlineStreamState<List<ResourceHelpRequest>>> { snap ->
                val list = snap.documents.mapNotNull {
                    it.toObject(ResourceHelpRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                OnlineStreamState.Success(list)
            }
            .catch { error ->
                if (error is CancellationException && extractFirestoreError(error) == null) throw error
                emit(OnlineStreamState.Error(mapErrorFa(error)))
            }

    suspend fun createResourceRequest(
        allianceId: String,
        requesterName: String,
        type: HelpResourceType,
        amount: Int,
    ): Result<Unit> {
        val reqId = "req_" + UUID.randomUUID().toString().replace("-", "").take(16)
        return try {
            val uid = requireUserId()
            val safeAmount = amount.coerceIn(1, 500)
            db.collection("alliances").document(allianceId).collection("requests").document(reqId)
                .set(
                    mapOf(
                        "allianceId" to allianceId,
                        "requesterUid" to uid,
                        "requesterName" to requesterName.trim().ifBlank { "فرمانده" }.take(40),
                        "resourceType" to type.name,
                        "amountRequested" to safeAmount,
                        "amountFulfilled" to 0,
                        "status" to "OPEN",
                        "dateKey" to todayDateKey(),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "alliances/$allianceId/requests/$reqId")
            Result.failure(e)
        }
    }

    suspend fun fulfillResourceRequest(request: ResourceHelpRequest, sendAmount: Int): Result<Unit> {
        return try {
            val uid = requireUserId()
            if (request.requesterUid == uid) {
                return Result.failure(IllegalStateException("نمی‌توانید درخواست خودتان را تکمیل کنید."))
            }
            val ref = db.collection("alliances").document(request.allianceId)
                .collection("requests").document(request.id)
            db.runTransaction { tx ->
                val snap = tx.get(ref)
                val reqAmt = (snap.get("amountRequested") as? Number)?.toInt() ?: 0
                val cur = (snap.get("amountFulfilled") as? Number)?.toInt() ?: 0
                val next = (cur + sendAmount.coerceAtLeast(1)).coerceAtMost(reqAmt)
                tx.update(
                    ref,
                    mapOf(
                        "amountFulfilled" to next,
                        "status" to if (next >= reqAmt) "FULFILLED" else "OPEN",
                        "lastDonorUid" to uid,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "alliances/${request.allianceId}/requests/${request.id}")
            Result.failure(e)
        }
    }

    // ---------- Alliance Wars ----------

    fun observeWars(): Flow<OnlineStreamState<List<AllianceWarDoc>>> =
        db.collection("alliance_wars")
            .orderBy("updatedAt", Query.Direction.DESCENDING)
            .limit(30)
            .snapshots()
            .map<_, OnlineStreamState<List<AllianceWarDoc>>> { snap ->
                val list = snap.documents.mapNotNull {
                    it.toObject(AllianceWarDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                OnlineStreamState.Success(list)
            }
            .catch { error ->
                if (error is CancellationException && extractFirestoreError(error) == null) throw error
                emit(OnlineStreamState.Error(mapErrorFa(error)))
            }

    suspend fun declareWar(
        attacker: AllianceDoc,
        defender: AllianceDoc,
        objectiveFa: String,
    ): Result<Unit> {
        val warId = "war_" + UUID.randomUUID().toString().replace("-", "").take(16)
        return try {
            val uid = requireUserId()
            db.collection("alliance_wars").document(warId)
                .set(
                    mapOf(
                        "attackerAllianceId" to attacker.id,
                        "attackerAllianceName" to attacker.name.take(40),
                        "defenderAllianceId" to defender.id,
                        "defenderAllianceName" to defender.name.take(40),
                        "attackerScore" to 0,
                        "defenderScore" to 0,
                        "status" to "ACTIVE",
                        "objectiveFa" to objectiveFa.trim().ifBlank { "فتح قلعه و کسب برتری نظامی" }.take(120),
                        "createdByUid" to uid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "alliance_wars/$warId")
            Result.failure(e)
        }
    }

    suspend fun contributeWarScore(war: AllianceWarDoc, isAttackerSide: Boolean, points: Int): Result<Unit> {
        val safePts = points.coerceIn(1, 500)
        return try {
            requireUserId()
            val ref = db.collection("alliance_wars").document(war.id)
            db.runTransaction { tx ->
                val snap = tx.get(ref)
                val field = if (isAttackerSide) "attackerScore" else "defenderScore"
                val cur = (snap.get(field) as? Number)?.toInt() ?: 0
                tx.update(ref, mapOf(field to cur + safePts, "updatedAt" to FieldValue.serverTimestamp()))
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "alliance_wars/${war.id}")
            Result.failure(e)
        }
    }

    suspend fun updateWarStatus(war: AllianceWarDoc, newStatus: String, winnerAllianceId: String? = null): Result<Unit> {
        return try {
            requireUserId()
            val updates = mutableMapOf<String, Any>(
                "status" to newStatus,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (winnerAllianceId != null) {
                updates["winnerAllianceId"] = winnerAllianceId
            }
            db.collection("alliance_wars").document(war.id).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "alliance_wars/${war.id}")
            Result.failure(e)
        }
    }

    // ---------- Shared Strategic Territories ----------

    fun observeTerritories(): Flow<OnlineStreamState<List<TerritoryDoc>>> =
        db.collection("territories")
            .limit(20)
            .snapshots()
            .map<_, OnlineStreamState<List<TerritoryDoc>>> { snap ->
                val list = snap.documents.mapNotNull {
                    it.toObject(TerritoryDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                OnlineStreamState.Success(list)
            }
            .catch { error ->
                if (error is CancellationException && extractFirestoreError(error) == null) throw error
                emit(OnlineStreamState.Error(mapErrorFa(error)))
            }

    suspend fun seedDefaultTerritoriesIfMissing(): Result<Unit> {
        val defaults = listOf(
            "persepolis_pass" to mapOf(
                "nameFa" to "تنگه پارسه",
                "bonusFa" to "+۱۰٪ درآمد مالیات طلا",
                "ownerAllianceId" to "",
                "ownerAllianceTag" to "",
                "ownerAllianceName" to "بی‌طرف",
                "defensePoints" to 100,
                "mapX" to 52,
                "mapY" to 68,
            ),
            "sistan_oasis" to mapOf(
                "nameFa" to "واحه سیستان",
                "bonusFa" to "+۱۵٪ تولید غله و نان",
                "ownerAllianceId" to "",
                "ownerAllianceTag" to "",
                "ownerAllianceName" to "بی‌طرف",
                "defensePoints" to 120,
                "mapX" to 78,
                "mapY" to 58,
            ),
            "caspian_port" to mapOf(
                "nameFa" to "بندر کاسپین",
                "bonusFa" to "+۲۰٪ سود تجارت دریایی",
                "ownerAllianceId" to "",
                "ownerAllianceTag" to "",
                "ownerAllianceName" to "بی‌طرف",
                "defensePoints" to 140,
                "mapX" to 46,
                "mapY" to 24,
            ),
            "zagros_citadel" to mapOf(
                "nameFa" to "دژ زاگرس",
                "bonusFa" to "+۱۵٪ مقاومت دیوارها و برج‌ها",
                "ownerAllianceId" to "",
                "ownerAllianceTag" to "",
                "ownerAllianceName" to "بی‌طرف",
                "defensePoints" to 180,
                "mapX" to 26,
                "mapY" to 46,
            ),
        )
        return try {
            requireUserId()
            for ((id, fields) in defaults) {
                val ref = db.collection("territories").document(id)
                val snap = ref.get().await()
                if (!snap.exists()) {
                    ref.set(fields + ("updatedAt" to FieldValue.serverTimestamp())).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "territories")
            Result.failure(e)
        }
    }

    suspend fun claimTerritory(territory: TerritoryDoc, alliance: AllianceDoc): Result<Unit> {
        return try {
            requireUserId()
            db.collection("territories").document(territory.id)
                .update(
                    mapOf(
                        "ownerAllianceId" to alliance.id,
                        "ownerAllianceTag" to alliance.tag.take(8),
                        "ownerAllianceName" to alliance.name.take(40),
                        "defensePoints" to (territory.defensePoints + 50).coerceIn(0, 10_000),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "territories/${territory.id}")
            Result.failure(e)
        }
    }
}
