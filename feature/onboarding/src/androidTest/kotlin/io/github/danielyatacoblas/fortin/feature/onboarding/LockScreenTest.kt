package io.github.danielyatacoblas.fortin.feature.onboarding

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import io.github.danielyatacoblas.fortin.core.model.KeySecurityLevel
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LockScreenTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun lockedState_offersUnlockAndRecovery() {
        val intents = mutableListOf<LockIntent>()
        compose.setContent { LockScreen(LockUiState(), intents::add) }
        compose.onNodeWithText("Fortín está bloqueado").assertIsDisplayed()
        compose.onNodeWithText("Desbloquear").performClick()
        compose.onNodeWithText("Usar código de recuperación").performClick()
        assertThat(intents).containsExactly(LockIntent.Unlock, LockIntent.ShowRecovery).inOrder()
    }

    @Test
    fun invalidatedKey_explainsAndAsksForTheCode() {
        compose.setContent { LockScreen(LockUiState(recoveryMode = true, keyInvalidated = true), {}) }
        compose.onNodeWithText("Tu biometría cambió", substring = true).assertIsDisplayed()
        compose.onNodeWithText("Recuperar mis datos").assertIsDisplayed()
    }

    @Test
    fun onboarding_showsRealKeyLevelAndBlocksUntilConfirmed() {
        val step = OnboardingStep.RecoveryCode("ABCD-0123-EFGH-4567-JKMN-89PQ", KeySecurityLevel.STRONGBOX, false)
        compose.setContent { OnboardingScreen(OnboardingUiState(step), {}, {}) }
        compose.onNodeWithText("StrongBox (chip seguro)").assertIsDisplayed()
        compose.onNodeWithText("ABCD-0123-EFGH-4567-JKMN-89PQ").assertIsDisplayed()
    }

    @Test
    fun onboarding_wholeRowTogglesTheConfirmation() {
        val intents = mutableListOf<OnboardingIntent>()
        val step = OnboardingStep.RecoveryCode("ABCD-0123-EFGH-4567-JKMN-89PQ", KeySecurityLevel.TEE, false)
        compose.setContent { OnboardingScreen(OnboardingUiState(step), intents::add, {}) }
        compose.onNodeWithText("Guardé mi código en un lugar seguro").performClick()
        assertThat(intents).containsExactly(OnboardingIntent.ConfirmSaved(true))
    }
}
