package com.munzo.storepoint

import com.munzo.storepoint.data.StoreConfig
import com.munzo.storepoint.data.User
import com.munzo.storepoint.data.effectiveHasGCash
import com.munzo.storepoint.data.effectiveHasLoad
import com.munzo.storepoint.data.effectiveHasMaya
import com.munzo.storepoint.data.hasAnyDigitalService
import com.munzo.storepoint.ui.screens.LoginAccountLookupResult
import com.munzo.storepoint.ui.screens.LoginStageResolver
import com.munzo.storepoint.ui.screens.OnboardingTermsGate
import com.munzo.storepoint.ui.screens.SetupFormData
import com.munzo.storepoint.ui.screens.SetupStage
import com.munzo.storepoint.ui.screens.SetupStageValidator
import com.munzo.storepoint.util.SecurityHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LoginAndSetupFlowTest {

    // =========================================================================
    // 1. Two-Stage Login Resolver Tests
    // =========================================================================

    @Test
    fun loginStageResolver_rejectsBlankAndUnknownUsernames() {
        val users = listOf(
            User(username = "admin", pinHash = SecurityHelper.hashPin("7492"), role = "ADMIN", biometricEnrolled = true)
        )

        assertTrue(LoginStageResolver.resolve("   ", users) is LoginAccountLookupResult.BlankUsername)
        assertTrue(LoginStageResolver.resolve("ghost_cashier", users) is LoginAccountLookupResult.NotFound)
    }

    @Test
    fun loginStageResolver_matchesCaseInsensitivelyAndReturnsAccountMetadata() {
        val users = listOf(
            User(username = "CashierMaria", pinHash = SecurityHelper.hashPin("4829"), role = "CASHIER", biometricEnrolled = true)
        )

        val result = LoginStageResolver.resolve("  cashiermaria ", users)
        assertTrue(result is LoginAccountLookupResult.Ready)
        val ready = result as LoginAccountLookupResult.Ready
        assertEquals("CashierMaria", ready.username)
        assertEquals("CASHIER", ready.role)
        assertTrue(ready.biometricEnrolled)
    }

    @Test
    fun loginStageResolver_flagsPinResetRequiredAccounts() {
        val users = listOf(
            User(
                username = "cashier2",
                pinHash = SecurityHelper.hashPin("4829"),
                role = "CASHIER",
                biometricEnrolled = false,
                pinResetRequired = true
            )
        )

        val result = LoginStageResolver.resolve("cashier2", users)
        assertTrue(result is LoginAccountLookupResult.PinResetRequired)
        assertEquals("cashier2", (result as LoginAccountLookupResult.PinResetRequired).user.username)
    }

    // =========================================================================
    // 2. Five-Stage Initial Setup Wizard Validation & VAT Tests
    // =========================================================================

    @Test
    fun setupWizard_validatesAllFiveStagesIndependently() {
        val empty = SetupFormData()

        // Stage 1: Store
        assertFalse(SetupStageValidator.isStageValid(SetupStage.STORE, empty, isDeviceAdminActive = false))
        val withStore = empty.copy(storeName = "Mabuhay Mini Mart")
        assertTrue(SetupStageValidator.isStageValid(SetupStage.STORE, withStore, isDeviceAdminActive = false))

        // Stage 2: Tax
        assertTrue(SetupStageValidator.isStageValid(SetupStage.TAX, withStore, isDeviceAdminActive = false))
        assertFalse(SetupStageValidator.isStageValid(SetupStage.TAX, withStore.copy(taxPercentageStr = "-5"), isDeviceAdminActive = false))
        assertFalse(SetupStageValidator.isStageValid(SetupStage.TAX, withStore.copy(taxPercentageStr = "150"), isDeviceAdminActive = false))

        // Stage 3: Services — skips invalid fees when service is disabled
        val disabledBadFees = withStore.copy(
            hasGCash = false,
            gcashFeeStr = "invalid",
            hasMaya = false,
            mayaFeeStr = "",
            hasLoad = false,
            smartLoadBalStr = "abc"
        )
        assertTrue(SetupStageValidator.isStageValid(SetupStage.SERVICES, disabledBadFees, isDeviceAdminActive = false))
        assertFalse(
            SetupStageValidator.isStageValid(
                SetupStage.SERVICES,
                disabledBadFees.copy(hasGCash = true),
                isDeviceAdminActive = false
            )
        )

        // Stage 4: Admin — rejects weak PINs like 1234, accepts strong 4-digit PIN
        val weakAdmin = withStore.copy(adminUsername = "owner", adminPassword = "1234")
        assertFalse(SetupStageValidator.isStageValid(SetupStage.ADMIN, weakAdmin, isDeviceAdminActive = false))
        val validAdmin = weakAdmin.copy(adminPassword = "7492")
        assertTrue(SetupStageValidator.isStageValid(SetupStage.ADMIN, validAdmin, isDeviceAdminActive = false))

        // Stage 5: Security — requires Device Admin active + all previous stages valid
        assertFalse(SetupStageValidator.isStageValid(SetupStage.SECURITY, validAdmin, isDeviceAdminActive = false))
        assertTrue(SetupStageValidator.isStageValid(SetupStage.SECURITY, validAdmin, isDeviceAdminActive = true))
    }

    @Test
    fun setupWizard_inclusiveVatSampleCalculatesTwelvePercentAccurately() {
        val sample = SetupStageValidator.computeInclusiveVatSample(grossAmount = 112.0, taxPercent = 12.0)
        assertEquals(112.0, sample.grossAmount, 0.001)
        assertEquals(100.0, sample.netAmount, 0.001)
        assertEquals(12.0, sample.vatAmount, 0.001)

        val zeroVat = SetupStageValidator.computeInclusiveVatSample(grossAmount = 100.0, taxPercent = 0.0)
        assertEquals(100.0, zeroVat.netAmount, 0.001)
        assertEquals(0.0, zeroVat.vatAmount, 0.001)
    }

    @Test
    fun setupWizard_stageJumpAllowsBacktrackingButBlocksSkippingIncompleteStages() {
        val partial = SetupFormData(storeName = "Corner Store")
        assertTrue(SetupStageValidator.canJumpToStage(SetupStage.STORE, SetupStage.TAX, partial, false))
        assertTrue(SetupStageValidator.canJumpToStage(SetupStage.TAX, SetupStage.STORE, partial, false))
        // Cannot jump to SECURITY when ADMIN stage is still empty
        assertFalse(SetupStageValidator.canJumpToStage(SetupStage.SECURITY, SetupStage.STORE, partial, true))
    }

    @Test
    fun setupWizard_andStoreConfig_hideDigitalServicesOutsidePhilippines() {
        val usForm = SetupFormData(
            storeName = "Main Street Market",
            countryCode = "US",
            hasGCash = true,
            gcashFeeStr = "invalid",
            hasMaya = true,
            hasLoad = true
        )
        assertFalse(SetupStageValidator.visibleStages(usForm).contains(SetupStage.SERVICES))
        assertEquals(SetupStage.ADMIN, SetupStageValidator.nextVisibleStage(SetupStage.TAX, usForm))
        assertEquals(SetupStage.TAX, SetupStageValidator.previousVisibleStage(SetupStage.ADMIN, usForm))
        assertTrue(SetupStageValidator.isStageValid(SetupStage.SERVICES, usForm, isDeviceAdminActive = false))
        assertFalse(SetupStageValidator.canJumpToStage(SetupStage.SERVICES, SetupStage.TAX, usForm, isDeviceAdminActive = false))

        val phForm = usForm.copy(countryCode = "PH")
        assertTrue(SetupStageValidator.visibleStages(phForm).contains(SetupStage.SERVICES))
        assertEquals(SetupStage.SERVICES, SetupStageValidator.nextVisibleStage(SetupStage.TAX, phForm))

        val usConfig = StoreConfig(
            storeName = "Main Street Market",
            currencySymbol = "$",
            countryCode = "US",
            hasGCash = true,
            hasMaya = true,
            hasLoad = true
        )
        assertFalse(usConfig.effectiveHasGCash)
        assertFalse(usConfig.effectiveHasMaya)
        assertFalse(usConfig.effectiveHasLoad)
        assertFalse(usConfig.hasAnyDigitalService)

        val phConfig = usConfig.copy(countryCode = "PH")
        assertTrue(phConfig.effectiveHasGCash)
        assertTrue(phConfig.effectiveHasMaya)
        assertTrue(phConfig.effectiveHasLoad)
        assertTrue(phConfig.hasAnyDigitalService)
    }

    // =========================================================================
    // 3. Onboarding Scroll-to-Accept Terms Gate Tests
    // =========================================================================

    @Test
    fun onboardingTermsGate_unlocksOnlyAtBottomAndStaysUnlocked() {
        // Not scrolled enough yet
        assertFalse(OnboardingTermsGate.hasReachedBottom(scrollValue = 120, maxValue = 600, previouslyReached = false))
        assertEquals(0.2f, OnboardingTermsGate.readingProgress(120, 600, reachedBottom = false), 0.01f)
        assertFalse(OnboardingTermsGate.canProceed(hasReachedBottom = false, termsAccepted = true))

        // Within bottom threshold (24px)
        assertTrue(OnboardingTermsGate.hasReachedBottom(scrollValue = 580, maxValue = 600, previouslyReached = false))
        assertTrue(OnboardingTermsGate.canProceed(hasReachedBottom = true, termsAccepted = true))
        assertFalse(OnboardingTermsGate.canProceed(hasReachedBottom = true, termsAccepted = false))

        // Scrolling back up after reaching bottom remains unlocked
        assertTrue(OnboardingTermsGate.hasReachedBottom(scrollValue = 0, maxValue = 600, previouslyReached = true))
        assertEquals(1f, OnboardingTermsGate.readingProgress(0, 600, reachedBottom = true), 0.001f)

        // Tall screen where terms fit without scrolling (maxValue == 0) unlocks immediately
        assertTrue(OnboardingTermsGate.hasReachedBottom(scrollValue = 0, maxValue = 0, previouslyReached = false))
    }
}
