package com.superplanner.app.ui.next

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.superplanner.app.ui.theme.SuperPlannerTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class NextActionCardTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun readyState_showsActionAndStartsIt() {
        var started = false

        composeRule.setContent {
            SuperPlannerTheme {
                NextActionCard(
                    model = NextActionUiModel(
                        title = "Estudar francês",
                        durationMinutes = 30,
                    ),
                    onStart = { started = true },
                )
            }
        }

        composeRule.onNodeWithText("O que faço agora?").assertIsDisplayed()
        composeRule.onNodeWithText("Estudar francês").assertIsDisplayed()
        composeRule.onNodeWithText("Fazer agora").performClick()

        assertTrue(started)
    }

    @Test
    fun emptyState_explainsThatThereIsNoNextAction() {
        composeRule.setContent {
            SuperPlannerTheme {
                NextActionCard(
                    model = NextActionUiModel(
                        title = "",
                        state = NextActionState.Empty,
                    ),
                )
            }
        }

        composeRule.onNodeWithText("Nada precisa de uma decisão agora.").assertIsDisplayed()
        composeRule.onNodeWithText("Você tem coisas pendentes, mas nenhuma opção cabe bem neste momento. Se quiser, veja seu dia ou escolha outra atividade.").assertIsDisplayed()
    }
}
