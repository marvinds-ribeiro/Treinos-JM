package com.example

import android.graphics.Bitmap
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.test.espresso.Espresso
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.io.FileOutputStream

/**
 * Teste de fumaça no aparelho (ou emulador): percorre o caminho principal sem conta,
 * do primeiro acesso até o cronômetro de descanso, e guarda capturas de tela reais.
 */
@RunWith(AndroidJUnit4::class)
class SmokeFlowTest {

    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    private fun waitForTag(tag: String, timeoutMs: Long = 20_000) {
        compose.waitUntil(timeoutMs) { compose.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty() }
    }

    private fun shot(name: String) {
        compose.waitForIdle()
        val raw = InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot() ?: return
        val bitmap = raw.copy(Bitmap.Config.ARGB_8888, false) ?: raw
        val dir = File(compose.activity.getExternalFilesDir(null), "smoke").apply { mkdirs() }
        FileOutputStream(File(dir, "$name.png")).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun firstRun_buildsWorkout_playsExercise_andStartsRestTimer() {
        // Entrada: usar sem conta.
        waitForTag("use_local_button")
        shot("1_entrada")
        compose.onNodeWithTag("use_local_button").performClick()

        // Primeiro perfil.
        waitForTag("train_create_profile_cta")
        compose.onNodeWithTag("train_create_profile_cta").performClick()
        waitForTag("add_profile_button")
        compose.onNodeWithTag("add_profile_button").performClick()
        waitForTag("profile_name_field")
        compose.onNodeWithTag("profile_name_field").performTextInput("Marvin")
        compose.onNodeWithTag("profile_sex_male").performClick()
        compose.onNodeWithTag("profile_age_field").performTextInput("36")
        compose.onNodeWithTag("profile_height_field").performTextInput("178")
        compose.onNodeWithTag("profile_weight_field").performTextInput("82")
        Espresso.closeSoftKeyboard()
        compose.onNodeWithTag("save_profile_button").performScrollTo().performClick()

        // Treino montado na hora.
        waitForTag("nav_tab_train")
        compose.onNodeWithTag("nav_tab_train").performClick()
        waitForTag("workout_builder")
        shot("2_treinar")
        compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasTestTag("workout_builder"))
        compose.onNodeWithTag("generate_workout_button").performScrollTo().performClick()
        waitForTag("start_workout_button")
        shot("3_treino")

        // Aquecimento e, em seguida, o primeiro exercício de força.
        compose.onNodeWithTag("start_workout_button").performClick()
        waitForTag("exercise_title")
        compose.onNodeWithTag("next_exercise_button").performClick()
        waitForTag("exercise_title")
        // Tempo para o vídeo chegar e começar a tocar.
        Thread.sleep(12_000)
        shot("4_exercicio_video")

        // Concluir a primeira série abre o descanso.
        compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasTestTag("sets_panel"))
        compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasTestTag("set_checkbox_1"))
        shot("5_series")
        compose.onNodeWithTag("set_checkbox_1").performClick()
        waitForTag("rest_timer_panel")
        Thread.sleep(1_500)
        shot("6_descanso")
    }
}
