package com.example.kingdom.online

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class AllianceRank(val titleFa: String) {
    LEADER("رهبر اتحاد"),
    DEPUTY("معاون"),
    COMMANDER("فرمانده جنگ"),
    DIPLOMAT("دیپلمات"),
    TREASURER("خزانه‌دار"),
    OFFICER("افسر"),
    MEMBER("عضو");

    companion object {
        fun fromRaw(raw: String): AllianceRank =
            entries.firstOrNull { it.name == raw } ?: MEMBER
    }
}

enum class HelpResourceType(val titleFa: String) {
    GOLD("طلا"),
    WOOD("چوب"),
    STONE("سنگ"),
    IRON("آهن"),
    BREAD("نان");

    companion object {
        fun fromRaw(raw: String): HelpResourceType =
            entries.firstOrNull { it.name == raw } ?: GOLD
    }
}

@Keep
@IgnoreExtraProperties
data class PlayerProfile(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val displayName: String = "فرمانده",
    val kingdomName: String = "قلمرو نوین",
    val level: Int = 1,
    val powerScore: Int = 0,
    val allianceId: String = "",
    val allianceTag: String = "",
    val wins: Int = 0,
    val daysSurvived: Int = 0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class CloudSaveDoc(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val slotId: Int = 1,
    val title: String = "",
    val schemaVersion: Int = 1,
    val dayNumber: Int = 1,
    val population: Int = 0,
    val gold: Int = 0,
    val buildingsCount: Int = 0,
    val clientUpdatedAtMs: Long = 0L,
    val payloadJson: String = "{}",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class AllianceDoc(
    @DocumentId val id: String = "",
    val name: String = "",
    val tag: String = "",
    val description: String = "",
    val announcement: String = "",
    val leaderUid: String = "",
    val leaderName: String = "",
    val level: Int = 1,
    val treasuryGold: Int = 0,
    val warWins: Int = 0,
    val warLosses: Int = 0,
    val memberUids: List<String> = emptyList(),
    val memberCount: Int = 0,
    val maxMembers: Int = 20,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class AllianceMemberDoc(
    @DocumentId val id: String = "",
    val uid: String = "",
    val allianceId: String = "",
    val displayName: String = "",
    val kingdomName: String = "",
    val rank: String = AllianceRank.MEMBER.name,
    val powerScore: Int = 0,
    val donatedGold: Int = 0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class AllianceChatMessage(
    @DocumentId val id: String = "",
    val allianceId: String = "",
    val senderUid: String = "",
    val senderName: String = "",
    val senderRank: String = AllianceRank.MEMBER.name,
    val text: String = "",
    val kind: String = "CHAT",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ResourceHelpRequest(
    @DocumentId val id: String = "",
    val allianceId: String = "",
    val requesterUid: String = "",
    val requesterName: String = "",
    val resourceType: String = HelpResourceType.GOLD.name,
    val amountRequested: Int = 100,
    val amountFulfilled: Int = 0,
    val status: String = "OPEN",
    val lastDonorUid: String? = null,
    val dateKey: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class AllianceWarDoc(
    @DocumentId val id: String = "",
    val attackerAllianceId: String = "",
    val attackerAllianceName: String = "",
    val defenderAllianceId: String = "",
    val defenderAllianceName: String = "",
    val attackerScore: Int = 0,
    val defenderScore: Int = 0,
    val status: String = "ACTIVE",
    val objectiveFa: String = "",
    val winnerAllianceId: String? = null,
    val createdByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class TerritoryDoc(
    @DocumentId val id: String = "",
    val nameFa: String = "",
    val bonusFa: String = "",
    val ownerAllianceId: String = "",
    val ownerAllianceTag: String = "",
    val ownerAllianceName: String = "",
    val defensePoints: Int = 100,
    val mapX: Int = 50,
    val mapY: Int = 50,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

sealed interface OnlineStreamState<out T> {
    data object Loading : OnlineStreamState<Nothing>
    data class Success<T>(val data: T) : OnlineStreamState<T>
    data class Error(val messageFa: String) : OnlineStreamState<Nothing>
}
