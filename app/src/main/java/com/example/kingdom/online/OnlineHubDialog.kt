package com.example.kingdom.online

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.kingdom.save.KingdomSaveDto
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
import com.example.ui.theme.WalnutElevated
import com.example.ui.theme.WalnutSurface
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.launch

private enum class OnlineTab(val titleFa: String, val icon: ImageVector) {
    PROFILE("پروفایل و ابر", Icons.Filled.Person),
    RANKING("رتبه‌بندی", Icons.Filled.EmojiEvents),
    ALLIANCE("اتحاد و چت", Icons.Filled.Groups),
    HELP("کمک منابع", Icons.Filled.VolunteerActivism),
    WAR("جنگ و قلمرو", Icons.Filled.Flag),
}

@Composable
fun OnlineHubDialog(
    gameState: GameUiState,
    buildCurrentSaveDto: () -> KingdomSaveDto?,
    onImportCloudSave: (KingdomSaveDto) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val onlineConfigured = remember(context) { isFirebaseOnlineConfigured(context) }
    var currentUser by remember(onlineConfigured) {
        mutableStateOf<FirebaseUser?>(
            if (onlineConfigured) runCatching { Firebase.auth.currentUser }.getOrNull() else null
        )
    }
    var authBusy by remember { mutableStateOf(false) }
    var authErrorFa by remember { mutableStateOf<String?>(null) }
    var skipAutoSignIn by remember { mutableStateOf(false) }

    LaunchedEffect(onlineConfigured, currentUser, skipAutoSignIn) {
        if (onlineConfigured && currentUser == null && !skipAutoSignIn) {
            authBusy = true
            attemptSilentGoogleSignIn(context)
            authBusy = false
        }
    }

    DisposableEffect(onlineConfigured) {
        if (!onlineConfigured) {
            onDispose { }
        } else {
            val listener = FirebaseAuth.AuthStateListener { fa -> currentUser = fa.currentUser }
            runCatching { Firebase.auth.addAuthStateListener(listener) }
            onDispose { runCatching { Firebase.auth.removeAuthStateListener(listener) } }
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = WalnutSurface,
            border = BorderStroke(1.8.dp, RoyalGold),
            tonalElevation = 12.dp,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 410.dp)
                .testTag("online_hub_dialog"),
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Filled.Public, contentDescription = null, tint = BrightGold, modifier = Modifier.size(22.dp))
                        Text(
                            "دنیای آنلاین پادشاهی",
                            style = MaterialTheme.typography.titleMedium,
                            color = BrightGold,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (currentUser != null) {
                            IconButton(
                                onClick = {
                                    skipAutoSignIn = true
                                    scope.launch { signOutGoogleSafely(context) }
                                },
                                modifier = Modifier.testTag("online_sign_out_button"),
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Filled.Logout,
                                    contentDescription = "خروج از حساب",
                                    tint = AlertRed,
                                )
                            }
                        }
                        IconButton(onClick = onDismiss, modifier = Modifier.testTag("online_close_button")) {
                            Icon(Icons.Filled.Close, contentDescription = "بستن", tint = ParchmentCream)
                        }
                    }
                }
                HorizontalDivider(color = StoneBorder, modifier = Modifier.padding(vertical = 5.dp))

                val user = currentUser
                if (!onlineConfigured || user == null) {
                    Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                        GoogleSignInCard(
                            busy = authBusy,
                            errorFa = authErrorFa,
                            isConfigured = onlineConfigured,
                            onSignInClick = {
                                authBusy = true
                                authErrorFa = null
                                scope.launch {
                                    val res = signInWithGoogleCredentialManager(context)
                                    authBusy = false
                                    res.onFailure { authErrorFa = it.message ?: "ورود ناموفق بود." }
                                }
                            },
                        )
                    }
                } else {
                    key(user.uid) {
                        AuthenticatedOnlineContent(
                            user = user,
                            gameState = gameState,
                            buildCurrentSaveDto = buildCurrentSaveDto,
                            onImportCloudSave = onImportCloudSave,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AuthenticatedOnlineContent(
    user: FirebaseUser,
    gameState: GameUiState,
    buildCurrentSaveDto: () -> KingdomSaveDto?,
    onImportCloudSave: (KingdomSaveDto) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val repo = remember(context) { OnlineRepository(context) }
    val moshi = remember { Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build() }
    val saveAdapter = remember(moshi) { moshi.adapter(KingdomSaveDto::class.java) }

    var activeTab by remember { mutableStateOf(OnlineTab.PROFILE) }
    var statusFa by remember { mutableStateOf<String?>(null) }

    val profileState by repo.observePlayerProfile(user.uid)
        .collectAsStateWithLifecycle(OnlineStreamState.Loading)
    val cloudSavesState by repo.observeCloudSaves(user.uid)
        .collectAsStateWithLifecycle(OnlineStreamState.Loading)
    val leaderboardState by repo.observeLeaderboard(30)
        .collectAsStateWithLifecycle(OnlineStreamState.Loading)
    val alliancesState by repo.observeAlliances(30)
        .collectAsStateWithLifecycle(OnlineStreamState.Loading)
    val warsState by repo.observeWars()
        .collectAsStateWithLifecycle(OnlineStreamState.Loading)
    val territoriesState by repo.observeTerritories()
        .collectAsStateWithLifecycle(OnlineStreamState.Loading)

    val myProfile = (profileState as? OnlineStreamState.Success)?.data
    val allAlliances = (alliancesState as? OnlineStreamState.Success)?.data.orEmpty()
    val myAlliance = allAlliances.firstOrNull { user.uid in it.memberUids }
    val computedPower = remember(gameState) {
        (gameState.stats.honour * 2) +
            (gameState.stats.population * 12) +
            (gameState.stats.soldiers * 35) +
            (gameState.buildings.size * 25) +
            (gameState.stats.enemyWavesDefeated * 100)
    }

    LaunchedEffect(user.uid) {
        repo.seedDefaultTerritoriesIfMissing()
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // Tabs
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            OnlineTab.entries.forEach { tab ->
                val selected = tab == activeTab
                Surface(
                    onClick = { activeTab = tab; statusFa = null },
                    shape = RoundedCornerShape(8.dp),
                    color = if (selected) CrimsonBanner else WalnutElevated,
                    border = BorderStroke(1.dp, if (selected) BrightGold else StoneBorder),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("online_tab_${tab.name.lowercase()}"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(tab.icon, contentDescription = null, tint = BrightGold, modifier = Modifier.size(16.dp))
                        Text(
                            tab.titleFa,
                            style = MaterialTheme.typography.labelMedium,
                            color = ParchmentCream,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        )
                    }
                }
            }
        }

        statusFa?.let { msg ->
            Surface(
                color = ObsidianWood,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, BrightGold),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    msg,
                    style = MaterialTheme.typography.labelSmall,
                    color = BrightGold,
                    modifier = Modifier.padding(8.dp),
                )
            }
        }

        Column(
            modifier = Modifier
                .heightIn(max = 265.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            when (activeTab) {
                OnlineTab.PROFILE -> {
                    var displayName by remember(myProfile?.displayName) {
                        mutableStateOf(myProfile?.displayName ?: user.displayName ?: "فرمانده")
                    }
                    var kingdomName by remember(myProfile?.kingdomName) {
                        mutableStateOf(myProfile?.kingdomName ?: "پادشاهی من")
                    }
                    var pendingRestoreSlot by remember { mutableStateOf<Pair<Int, KingdomSaveDto>?>(null) }

                    Surface(
                        color = ObsidianWood.copy(alpha = 0.72f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, StoneBorder),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                "پروفایل آنلاین — قدرت فعلی: $computedPower",
                                style = MaterialTheme.typography.labelLarge,
                                color = BrightGold,
                                fontWeight = FontWeight.Bold,
                            )
                            OutlinedTextField(
                                value = displayName,
                                onValueChange = { displayName = it.take(40) },
                                label = { Text("نام فرمانده") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            OutlinedTextField(
                                value = kingdomName,
                                onValueChange = { kingdomName = it.take(40) },
                                label = { Text("نام قلمرو") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Button(
                                onClick = {
                                    scope.launch {
                                        val res = repo.upsertProfile(
                                            displayName = displayName,
                                            kingdomName = kingdomName,
                                            level = (1 + gameState.stats.enemyWavesDefeated / 2).coerceIn(1, 200),
                                            powerScore = computedPower,
                                            wins = gameState.stats.enemyWavesDefeated,
                                            daysSurvived = gameState.stats.dayNumber,
                                            allianceId = myAlliance?.id.orEmpty(),
                                            allianceTag = myAlliance?.tag.orEmpty(),
                                        )
                                        statusFa = if (res.isSuccess) "پروفایل آنلاین و رتبه شما همگام‌سازی شد."
                                        else "خطا در ذخیره پروفایل: ${res.exceptionOrNull()?.localizedMessage ?: ""}"
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = RoyalGold, contentColor = ObsidianWood),
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("online_save_profile_button"),
                            ) {
                                Text("ثبت پروفایل و به‌روزرسانی رتبه", fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    // Cloud Saves
                    Text("ذخیره ابری (۳ اسلات خصوصی)", style = MaterialTheme.typography.titleSmall, color = BrightGold)
                    val cloudSaves = (cloudSavesState as? OnlineStreamState.Success)?.data.orEmpty().associateBy { it.slotId }
                    for (slot in 1..3) {
                        val existing = cloudSaves[slot]
                        Surface(
                            color = WalnutElevated,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, StoneBorder),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        existing?.title ?: "اسلات ابری $slot (خالی)",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = ParchmentCream,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    if (existing != null) {
                                        Text(
                                            "روز ${existing.dayNumber} • جمعیت ${existing.population} • طلا ${existing.gold}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = ParchmentMuted,
                                        )
                                    }
                                }
                                OutlinedButton(
                                    onClick = {
                                        val dto = buildCurrentSaveDto()
                                        if (dto == null) {
                                            statusFa = "برای ذخیره ابری ابتدا وارد یک بازی شوید."
                                            return@OutlinedButton
                                        }
                                        val json = saveAdapter.toJson(dto)
                                        scope.launch {
                                            val res = repo.uploadCloudSave(
                                                slotId = slot,
                                                title = "${gameState.selectedMode.titleFa} • روز ${dto.dayNumber}",
                                                schemaVersion = dto.schemaVersion,
                                                dayNumber = dto.dayNumber,
                                                population = dto.population,
                                                gold = dto.resources.gold,
                                                buildingsCount = dto.buildings.size,
                                                payloadJson = json,
                                                clientUpdatedAtMs = System.currentTimeMillis(),
                                            )
                                            statusFa = if (res.isSuccess) "اسلات $slot در فضای ابری ذخیره شد."
                                            else "آپلود ذخیره ابری ناموفق بود."
                                        }
                                    },
                                    modifier = Modifier.heightIn(min = 48.dp).testTag("cloud_upload_$slot"),
                                ) {
                                    Icon(Icons.Filled.CloudUpload, contentDescription = "آپلود", modifier = Modifier.size(16.dp))
                                }
                                OutlinedButton(
                                    enabled = existing != null,
                                    onClick = {
                                        val raw = existing?.payloadJson ?: return@OutlinedButton
                                        val parsed = runCatching { saveAdapter.fromJson(raw) }.getOrNull()
                                        if (parsed != null) {
                                            if (gameState.hasActiveMatch) {
                                                pendingRestoreSlot = slot to parsed
                                            } else {
                                                onImportCloudSave(parsed)
                                                statusFa = "ذخیره ابری اسلات $slot بارگذاری شد."
                                            }
                                        } else {
                                            statusFa = "خواندن فایل ذخیره ابری ناموفق بود."
                                        }
                                    },
                                    modifier = Modifier.heightIn(min = 48.dp).testTag("cloud_download_$slot"),
                                ) {
                                    Icon(Icons.Filled.CloudDownload, contentDescription = "دانلود", modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }

                    pendingRestoreSlot?.let { (slotNum, dto) ->
                        Surface(
                            color = ObsidianWood,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.2.dp, BrightGold),
                            modifier = Modifier.fillMaxWidth().testTag("cloud_restore_confirm_card"),
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    "آیا مطمئن هستید که ذخیره ابری اسلات $slotNum (روز ${dto.dayNumber}) جایگزین بازی فعلی (روز ${gameState.stats.dayNumber}) شود؟",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ParchmentCream,
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    OutlinedButton(
                                        onClick = { pendingRestoreSlot = null },
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                    ) { Text("انصراف") }
                                    Button(
                                        onClick = {
                                            onImportCloudSave(dto)
                                            pendingRestoreSlot = null
                                            statusFa = "ذخیره ابری اسلات $slotNum جایگزین بازی فعلی شد."
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = RoyalGold, contentColor = ObsidianWood),
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("cloud_restore_confirm_button"),
                                    ) { Text("تأیید بازیابی", fontWeight = FontWeight.Bold) }
                                }
                            }
                        }
                    }
                }

                OnlineTab.RANKING -> {
                    when (val st = leaderboardState) {
                        OnlineStreamState.Loading -> Text("در حال دریافت رتبه‌بندی جهانی...", color = ParchmentMuted)
                        is OnlineStreamState.Error -> Text(st.messageFa, color = AlertRed)
                        is OnlineStreamState.Success -> {
                            if (st.data.isEmpty()) {
                                Text("هنوز بازیکنی رتبه خود را ثبت نکرده است.", color = ParchmentMuted)
                            } else {
                                st.data.forEachIndexed { idx, p ->
                                    Surface(
                                        color = if (p.ownerUid == user.uid) RoyalGold.copy(alpha = 0.22f) else WalnutElevated,
                                        shape = RoundedCornerShape(8.dp),
                                        border = BorderStroke(1.dp, if (idx == 0) BrightGold else StoneBorder),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                Text(
                                                    "#${idx + 1}",
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = BrightGold,
                                                    fontWeight = FontWeight.Bold,
                                                )
                                                Column {
                                                    Text(
                                                        buildString {
                                                            if (p.allianceTag.isNotBlank()) append("[${p.allianceTag}] ")
                                                            append(p.displayName)
                                                        },
                                                        style = MaterialTheme.typography.labelLarge,
                                                        color = ParchmentCream,
                                                        fontWeight = FontWeight.Bold,
                                                    )
                                                    Text(
                                                        "${p.kingdomName} • سطح ${p.level}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = ParchmentMuted,
                                                    )
                                                }
                                            }
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                Icon(Icons.Filled.MilitaryTech, contentDescription = null, tint = BrightGold, modifier = Modifier.size(16.dp))
                                                Text("${p.powerScore}", color = BrightGold, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                OnlineTab.ALLIANCE -> {
                    if (myAlliance == null) {
                        var newName by remember { mutableStateOf("") }
                        var newTag by remember { mutableStateOf("") }
                        var newDesc by remember { mutableStateOf("") }
                        Surface(
                            color = ObsidianWood.copy(alpha = 0.72f),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, RoyalGold),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("ساخت اتحاد جدید", style = MaterialTheme.typography.labelLarge, color = BrightGold, fontWeight = FontWeight.Bold)
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    OutlinedTextField(
                                        value = newName,
                                        onValueChange = { newName = it.take(40) },
                                        label = { Text("نام اتحاد") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1.6f),
                                    )
                                    OutlinedTextField(
                                        value = newTag,
                                        onValueChange = { newTag = it.take(6) },
                                        label = { Text("تگ") },
                                        singleLine = true,
                                        modifier = Modifier.weight(0.9f),
                                    )
                                }
                                OutlinedTextField(
                                    value = newDesc,
                                    onValueChange = { newDesc = it.take(200) },
                                    label = { Text("توضیحات") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                Button(
                                    onClick = {
                                        scope.launch {
                                            val res = repo.createAlliance(
                                                name = newName,
                                                tag = newTag,
                                                description = newDesc,
                                                leaderName = myProfile?.displayName ?: user.displayName ?: "فرمانده",
                                                kingdomName = myProfile?.kingdomName ?: "پادشاهی من",
                                                powerScore = computedPower,
                                            )
                                            statusFa = if (res.isSuccess) "اتحاد جدید با موفقیت تأسیس شد!"
                                            else "ساخت اتحاد ناموفق: ${res.exceptionOrNull()?.localizedMessage ?: ""}"
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = RoyalGold, contentColor = ObsidianWood),
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("create_alliance_button"),
                                ) {
                                    Text("تأسیس اتحاد", fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        Text("اتحادهای فعال", style = MaterialTheme.typography.titleSmall, color = BrightGold)
                        allAlliances.forEach { al ->
                            Surface(
                                color = WalnutElevated,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, StoneBorder),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("[${al.tag}] ${al.name}", color = BrightGold, fontWeight = FontWeight.Bold)
                                        Text("${al.memberCount}/${al.maxMembers} عضو • سطح ${al.level}", style = MaterialTheme.typography.labelSmall, color = ParchmentMuted)
                                    }
                                    Button(
                                        onClick = {
                                            scope.launch {
                                                val res = repo.joinAlliance(
                                                    alliance = al,
                                                    displayName = myProfile?.displayName ?: user.displayName ?: "فرمانده",
                                                    kingdomName = myProfile?.kingdomName ?: "پادشاهی من",
                                                    powerScore = computedPower,
                                                )
                                                statusFa = if (res.isSuccess) "به اتحاد «${al.name}» پیوستید!"
                                                else "خطا در عضویت: ${res.exceptionOrNull()?.localizedMessage ?: ""}"
                                            }
                                        },
                                        modifier = Modifier.heightIn(min = 48.dp),
                                    ) {
                                        Text("عضویت")
                                    }
                                }
                            }
                        }
                    } else {
                        AllianceDashboardSection(
                            repo = repo,
                            alliance = myAlliance,
                            myUid = user.uid,
                            myName = myProfile?.displayName ?: user.displayName ?: "فرمانده",
                            onStatus = { statusFa = it },
                        )
                    }
                }

                OnlineTab.HELP -> {
                    if (myAlliance == null) {
                        Text("برای درخواست و ارسال کمک منابع ابتدا به یک اتحاد بپیوندید.", color = ParchmentMuted)
                    } else {
                        ResourceHelpSection(
                            repo = repo,
                            alliance = myAlliance,
                            myUid = user.uid,
                            myName = myProfile?.displayName ?: user.displayName ?: "فرمانده",
                            onStatus = { statusFa = it },
                        )
                    }
                }

                OnlineTab.WAR -> {
                    WarsAndTerritoriesSection(
                        repo = repo,
                        myAlliance = myAlliance,
                        allAlliances = allAlliances,
                        warsState = warsState,
                        territoriesState = territoriesState,
                        onStatus = { statusFa = it },
                    )
                }
            }
        }
    }
}

@Composable
private fun AllianceDashboardSection(
    repo: OnlineRepository,
    alliance: AllianceDoc,
    myUid: String,
    myName: String,
    onStatus: (String) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val membersState by repo.observeAllianceMembers(alliance.id)
        .collectAsStateWithLifecycle(OnlineStreamState.Loading)
    val messagesState by repo.observeMessages(alliance.id)
        .collectAsStateWithLifecycle(OnlineStreamState.Loading)
    val members = (membersState as? OnlineStreamState.Success)?.data.orEmpty()
    val myRank = AllianceRank.fromRaw(members.firstOrNull { it.uid == myUid }?.rank ?: AllianceRank.MEMBER.name)
    var chatText by remember { mutableStateOf("") }

    Surface(
        color = ObsidianWood.copy(alpha = 0.78f),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, BrightGold),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("[${alliance.tag}] ${alliance.name} (سطح ${alliance.level})", color = BrightGold, fontWeight = FontWeight.Bold)
                Text("${alliance.memberCount}/${alliance.maxMembers} عضو", style = MaterialTheme.typography.labelSmall, color = ParchmentMuted)
            }
            Text("اعلان: ${alliance.announcement}", style = MaterialTheme.typography.bodySmall, color = ParchmentCream)
            Text("خزانه اتحاد: ${alliance.treasuryGold} طلا • برد جنگ: ${alliance.warWins}", style = MaterialTheme.typography.labelSmall, color = HealthyGreen)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(
                    onClick = {
                        scope.launch {
                            val res = repo.donateTreasury(alliance, 100)
                            onStatus(if (res.isSuccess) "۱۰۰ طلا به خزانه اتحاد اهدا شد." else "اهدای طلا ناموفق بود.")
                        }
                    },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) { Text("اهدای ۱۰۰ طلا") }
                if (alliance.leaderUid != myUid) {
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                val res = repo.leaveAlliance(alliance)
                                onStatus(if (res.isSuccess) "از اتحاد خارج شدید." else "خروج ناموفق بود.")
                            }
                        },
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) { Text("خروج", color = AlertRed) }
                }
            }
        }
    }

    Text("چت اختصاصی اتحاد", style = MaterialTheme.typography.titleSmall, color = BrightGold)
    val messages = (messagesState as? OnlineStreamState.Success)?.data.orEmpty()
    if (messages.isEmpty()) {
        Text("هنوز پیامی ثبت نشده است.", style = MaterialTheme.typography.labelSmall, color = ParchmentMuted)
    } else {
        messages.takeLast(12).forEach { msg ->
            Surface(
                color = WalnutElevated,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(0.6.dp, StoneBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)) {
                    Text(
                        "${msg.senderName} (${AllianceRank.fromRaw(msg.senderRank).titleFa})",
                        style = MaterialTheme.typography.labelSmall,
                        color = BrightGold,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(msg.text, style = MaterialTheme.typography.bodySmall, color = ParchmentCream)
                }
            }
        }
    }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        OutlinedTextField(
            value = chatText,
            onValueChange = { chatText = it.take(400) },
            label = { Text("پیام...") },
            singleLine = true,
            modifier = Modifier.weight(1f),
        )
        Button(
            onClick = {
                val textToSend = chatText
                chatText = ""
                scope.launch {
                    val res = repo.sendMessage(alliance.id, myName, myRank, textToSend)
                    if (res.isFailure) onStatus("ارسال پیام ناموفق بود.")
                }
            },
            modifier = Modifier.heightIn(min = 48.dp).testTag("alliance_send_chat_button"),
        ) {
            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "ارسال")
        }
    }
}

@Composable
private fun ResourceHelpSection(
    repo: OnlineRepository,
    alliance: AllianceDoc,
    myUid: String,
    myName: String,
    onStatus: (String) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val requestsState by repo.observeResourceRequests(alliance.id)
        .collectAsStateWithLifecycle(OnlineStreamState.Loading)
    var selectedType by remember { mutableStateOf(HelpResourceType.GOLD) }

    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        HelpResourceType.entries.forEach { rt ->
            Surface(
                onClick = { selectedType = rt },
                shape = RoundedCornerShape(8.dp),
                color = if (selectedType == rt) RoyalGold else WalnutElevated,
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Text(
                    rt.titleFa,
                    color = if (selectedType == rt) ObsidianWood else ParchmentCream,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
    Button(
        onClick = {
            scope.launch {
                val res = repo.createResourceRequest(alliance.id, myName, selectedType, 100)
                onStatus(if (res.isSuccess) "درخواست ۱۰۰ ${selectedType.titleFa} ثبت شد." else "ثبت درخواست ناموفق بود.")
            }
        },
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
    ) {
        Text("ثبت درخواست کمک (۱۰۰ ${selectedType.titleFa})")
    }

    val requests = (requestsState as? OnlineStreamState.Success)?.data.orEmpty()
    requests.forEach { req ->
        Surface(
            color = WalnutElevated,
            shape = RoundedCornerShape(8.dp),
            border = BorderStroke(1.dp, if (req.status == "FULFILLED") HealthyGreen else StoneBorder),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "${req.requesterName} — ${HelpResourceType.fromRaw(req.resourceType).titleFa}",
                        color = ParchmentCream,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        "${req.amountFulfilled}/${req.amountRequested} تأمین شده (${if (req.status == "FULFILLED") "تکمیل" else "باز"})",
                        style = MaterialTheme.typography.labelSmall,
                        color = ParchmentMuted,
                    )
                }
                if (req.status == "OPEN" && req.requesterUid != myUid) {
                    Button(
                        onClick = {
                            scope.launch {
                                val res = repo.fulfillResourceRequest(req, 50)
                                onStatus(if (res.isSuccess) "۵۰ واحد کمک ارسال شد!" else "ارسال کمک ناموفق بود.")
                            }
                        },
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) { Text("ارسال ۵۰") }
                }
            }
        }
    }
}

@Composable
private fun WarsAndTerritoriesSection(
    repo: OnlineRepository,
    myAlliance: AllianceDoc?,
    allAlliances: List<AllianceDoc>,
    warsState: OnlineStreamState<List<AllianceWarDoc>>,
    territoriesState: OnlineStreamState<List<TerritoryDoc>>,
    onStatus: (String) -> Unit,
) {
    val scope = rememberCoroutineScope()
    Text("قلمروهای راهبردی مشترک", style = MaterialTheme.typography.titleSmall, color = BrightGold)
    val territories = (territoriesState as? OnlineStreamState.Success)?.data.orEmpty()
    territories.forEach { t ->
        Surface(
            color = WalnutElevated,
            shape = RoundedCornerShape(8.dp),
            border = BorderStroke(1.dp, StoneBorder),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(t.nameFa, color = BrightGold, fontWeight = FontWeight.Bold)
                    Text("${t.bonusFa} • کنترل: ${t.ownerAllianceName.ifBlank { "بی‌طرف" }}", style = MaterialTheme.typography.labelSmall, color = ParchmentMuted)
                }
                if (myAlliance != null && t.ownerAllianceId != myAlliance.id) {
                    Button(
                        onClick = {
                            scope.launch {
                                val res = repo.claimTerritory(t, myAlliance)
                                onStatus(if (res.isSuccess) "قلمرو «${t.nameFa}» به نام اتحاد ثبت شد!" else "تصرف ناموفق بود.")
                            }
                        },
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) { Text("تصرف") }
                }
            }
        }
    }

    Text("جنگ‌های اتحاد", style = MaterialTheme.typography.titleSmall, color = BrightGold)
    if (myAlliance != null) {
        val rival = allAlliances.firstOrNull { it.id != myAlliance.id }
        if (rival != null) {
            OutlinedButton(
                onClick = {
                    scope.launch {
                        val res = repo.declareWar(myAlliance, rival, "نبرد بر سر برتری مرزی")
                        onStatus(if (res.isSuccess) "جنگ با «${rival.name}» اعلام شد!" else "اعلام جنگ ناموفق بود (فقط افسر/رهبر).")
                    }
                },
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            ) { Text("اعلام جنگ به [${rival.tag}] ${rival.name}", color = AlertRed) }
        }
    }
    val wars = (warsState as? OnlineStreamState.Success)?.data.orEmpty()
    if (wars.isEmpty()) {
        Text("در حال حاضر جنگ فعالی ثبت نشده است.", style = MaterialTheme.typography.labelSmall, color = ParchmentMuted)
    } else {
        wars.forEach { w ->
            val isAtt = myAlliance?.id == w.attackerAllianceId
            val isDef = myAlliance?.id == w.defenderAllianceId
            Surface(
                color = ObsidianWood.copy(alpha = 0.8f),
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, if (w.status == "ACTIVE") AlertRed else StoneBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("${w.attackerAllianceName} (${w.attackerScore}) ⚔ (${w.defenderScore}) ${w.defenderAllianceName}", color = BrightGold, fontWeight = FontWeight.Bold)
                    Text("${w.objectiveFa} • وضعیت: ${w.status}", style = MaterialTheme.typography.labelSmall, color = ParchmentMuted)
                    if (w.status == "ACTIVE" && (isAtt || isDef)) {
                        Button(
                            onClick = {
                                scope.launch {
                                    val res = repo.contributeWarScore(w, isAtt, 25)
                                    onStatus(if (res.isSuccess) "+۲۵ امتیاز جنگی برای اتحاد ثبت شد!" else "ثبت امتیاز ناموفق بود.")
                                }
                            },
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) { Text("افزودن +۲۵ امتیاز نبرد") }
                    }
                }
            }
        }
    }
}
