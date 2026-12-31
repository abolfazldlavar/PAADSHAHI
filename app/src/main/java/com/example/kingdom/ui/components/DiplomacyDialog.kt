package com.example.kingdom.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.Public
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.kingdom.diplomacy.DiplomacyAction
import com.example.kingdom.diplomacy.DiplomacySystem
import com.example.kingdom.diplomacy.DiplomaticStatus
import com.example.kingdom.ui.GameUiState
import com.example.ui.theme.AlertRed
import com.example.ui.theme.BrightGold
import com.example.ui.theme.CrimsonBanner
import com.example.ui.theme.HealthyGreen
import com.example.ui.theme.ObsidianWood
import com.example.ui.theme.ParchmentCream
import com.example.ui.theme.ParchmentMuted
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.StoneBorder
import com.example.ui.theme.WalnutSurface

@Composable
fun DiplomacyDialog(
    state: GameUiState,
    onAction: (String, DiplomacyAction) -> Unit,
    onDismiss: () -> Unit,
) {
    val tradeBonus = DiplomacySystem.tradeGoldBonus(state.neighborKingdoms)
    val raidMult = DiplomacySystem.raidIntervalMultiplier(state.neighborKingdoms)

    KingdomDialogFrame(title = "دیپلماسی و همسایگان", onDismiss = onDismiss) {
        // Active seasonal event banner if any
        state.activeWorldEvent?.let { ev ->
            Surface(
                color = if (ev.type.isPositive) Color(0xFF1F3623) else Color(0xFF3E1F1D),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, if (ev.type.isPositive) HealthyGreen else AlertRed),
                modifier = Modifier.fillMaxWidth().testTag("active_world_event_card"),
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "رویداد فعال (${ev.daysRemaining} روز): ${ev.type.titleFa}",
                        style = MaterialTheme.typography.titleSmall,
                        color = if (ev.type.isPositive) HealthyGreen else AlertRed,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = ev.type.descriptionFa,
                        style = MaterialTheme.typography.bodySmall,
                        color = ParchmentCream,
                    )
                }
            }
        }

        // Summary line
        Surface(
            color = Color(0xFF1D1610),
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, StoneBorder),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Filled.Public, contentDescription = null, tint = BrightGold, modifier = Modifier.size(18.dp))
                    Text("درآمد تجارت: +$tradeBonus طلا", style = MaterialTheme.typography.labelMedium, color = BrightGold)
                }
                Text(
                    text = "فاصله یورش: ${(raidMult * 100).toInt()}٪",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (raidMult >= 1f) HealthyGreen else AlertRed,
                    fontWeight = FontWeight.Bold,
                )
            }
        }

        state.neighborKingdoms.forEach { k ->
            val statusColor = when (k.status) {
                DiplomaticStatus.ALLY -> HealthyGreen
                DiplomaticStatus.PEACE -> BrightGold
                DiplomaticStatus.TRUCE -> Color(0xFF8FB8F0)
                DiplomaticStatus.WAR -> AlertRed
            }
            val relProgress = ((k.relation + 100) / 200f).coerceIn(0f, 1f)

            Surface(
                color = WalnutSurface.copy(alpha = 0.96f),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, statusColor.copy(alpha = 0.7f)),
                modifier = Modifier.fillMaxWidth().testTag("kingdom_card_${k.id}"),
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text(k.nameFa, style = MaterialTheme.typography.titleMedium, color = BrightGold, fontWeight = FontWeight.Bold)
                            Text("${k.rulerFa} • ${k.specialtyFa}", style = MaterialTheme.typography.labelSmall, color = ParchmentMuted)
                        }
                        Surface(
                            color = statusColor.copy(alpha = 0.18f),
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, statusColor),
                        ) {
                            Text(
                                text = k.status.titleFa,
                                style = MaterialTheme.typography.labelMedium,
                                color = statusColor,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("روابط", style = MaterialTheme.typography.labelSmall, color = ParchmentCream)
                        Text(
                            text = if (k.relation >= 0) "+${k.relation}" else "${k.relation}",
                            style = MaterialTheme.typography.labelSmall,
                            color = statusColor,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    LinearProgressIndicator(
                        progress = { relProgress },
                        color = statusColor,
                        trackColor = Color(0xFF1A140F),
                        modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Button(
                            onClick = { onAction(k.id, DiplomacyAction.GIFT) },
                            colors = ButtonDefaults.buttonColors(containerColor = RoyalGold, contentColor = ObsidianWood),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("diplomacy_gift_${k.id}"),
                        ) {
                            Text("هدیه", maxLines = 1, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        }
                        if (k.status == DiplomaticStatus.WAR) {
                            OutlinedButton(
                                onClick = { onAction(k.id, DiplomacyAction.TRUCE) },
                                border = BorderStroke(1.dp, Color(0xFF8FB8F0)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFF8FB8F0)),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("diplomacy_truce_${k.id}"),
                            ) {
                                Text("آتش‌بس", maxLines = 1, style = MaterialTheme.typography.labelSmall)
                            }
                        } else {
                            OutlinedButton(
                                onClick = { onAction(k.id, DiplomacyAction.TRADE_PACT) },
                                border = BorderStroke(1.dp, BrightGold),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = BrightGold),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("diplomacy_trade_${k.id}"),
                            ) {
                                Text("تجارت", maxLines = 1, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                        if (k.status != DiplomaticStatus.ALLY && k.status != DiplomaticStatus.WAR) {
                            OutlinedButton(
                                onClick = { onAction(k.id, DiplomacyAction.ALLIANCE) },
                                border = BorderStroke(1.dp, HealthyGreen),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = HealthyGreen),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("diplomacy_ally_${k.id}"),
                            ) {
                                Icon(Icons.Filled.Handshake, contentDescription = null, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(2.dp))
                                Text("اتحاد", maxLines = 1, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        OutlinedButton(
                            onClick = { onAction(k.id, DiplomacyAction.DEMAND_TRIBUTE) },
                            border = BorderStroke(1.dp, StoneBorder),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = ParchmentCream),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("diplomacy_tribute_${k.id}"),
                        ) {
                            Text("مطالبه خراج", maxLines = 1, style = MaterialTheme.typography.labelSmall)
                        }
                        if (k.status != DiplomaticStatus.WAR) {
                            OutlinedButton(
                                onClick = { onAction(k.id, DiplomacyAction.DECLARE_WAR) },
                                border = BorderStroke(1.dp, CrimsonBanner),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = AlertRed),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("diplomacy_war_${k.id}"),
                            ) {
                                Text("اعلام جنگ", maxLines = 1, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
        }
    }
}
