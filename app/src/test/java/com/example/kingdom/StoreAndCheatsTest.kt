package com.example.kingdom

import androidx.test.core.app.ApplicationProvider
import com.example.kingdom.store.CheatCode
import com.example.kingdom.store.PaymentGateway
import com.example.kingdom.store.StoreCatalog
import com.example.kingdom.store.StoreCategory
import com.example.kingdom.store.StoreState
import com.example.kingdom.ui.GameViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class StoreAndCheatsTest {

    @Test
    fun catalogIncludesAllRequiredCategoriesAndUpgrades() {
        assertTrue(StoreCatalog.byCategory(StoreCategory.COINS).size >= 3)
        assertTrue(StoreCatalog.byCategory(StoreCategory.CHESTS).size >= 3)
        assertTrue(StoreCatalog.byCategory(StoreCategory.PACKS).size >= 3)
        assertNotNull(StoreCatalog.bySku(StoreCatalog.SKU_REMOVE_ADS))
        assertNotNull(StoreCatalog.bySku(StoreCatalog.SKU_UNLOCK_CHEATS))
        assertEquals("49٬000 تومان", StoreCatalog.formatToman(49_000))
    }

    @Test
    fun cheatCodeLookupHandlesCaseAndWhitespace() {
        assertEquals(8, CheatCode.entries.size)
        for (code in CheatCode.entries) {
            assertEquals(code, CheatCode.find("  ${code.code.lowercase()}  "))
        }
        assertNull(CheatCode.find("INVALID_CODE"))
    }

    @Test
    fun storeStateTracksOwnedNonConsumables() {
        val initial = StoreState()
        assertFalse(initial.isOwned(StoreCatalog.SKU_REMOVE_ADS))
        assertFalse(initial.isOwned(StoreCatalog.SKU_UNLOCK_CHEATS))
        val unlocked = initial.copy(adsRemoved = true, cheatsUnlocked = true)
        assertTrue(unlocked.isOwned(StoreCatalog.SKU_REMOVE_ADS))
        assertTrue(unlocked.isOwned(StoreCatalog.SKU_UNLOCK_CHEATS))
    }

    @Test
    fun paymentGatewayIsBazaarOnlyAndTracksTokens() {
        assertEquals(listOf(PaymentGateway.BAZAAR), PaymentGateway.entries)
        assertEquals("com.farsitel.bazaar", PaymentGateway.BAZAAR.packageName)
        val state = StoreState(processedPurchaseTokens = setOf("tok_abc"))
        assertTrue(state.hasProcessedToken("tok_abc"))
        assertFalse(state.hasProcessedToken("tok_new"))
    }

    @Test
    fun cheatCodesStrictlyRejectedWhileLocked() {
        val app = ApplicationProvider.getApplicationContext<android.app.Application>()
        val vm = GameViewModel(app)
        vm.startNewGame()
        val goldBefore = vm.uiState.value.resources.gold
        val (ok, msg) = vm.applyCheatCode("GOLD500")
        assertFalse("Cheat must not execute before purchase", ok)
        assertTrue(msg.contains("قفل"))
        assertEquals(goldBefore, vm.uiState.value.resources.gold)
    }
}
