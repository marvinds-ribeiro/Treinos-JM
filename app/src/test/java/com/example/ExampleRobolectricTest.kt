package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.GeminiTutorService
import com.example.domain.BiologicalSex
import com.example.domain.CustomEquipmentItem
import com.example.domain.DeliveryType
import com.example.domain.DiastasisProtectionLevel
import com.example.domain.EquipmentVectorType
import com.example.domain.GymEquipmentCatalog
import com.example.domain.StudentProfile
import com.example.domain.WorkoutIntensity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `read string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Treinos JM", appName)
    }

    @Test
    fun `all 17 catalog equipment items have distinct unified vector illustrations`() {
        val items = GymEquipmentCatalog.items
        assertEquals(17, items.size)
        val vectorTypes = items.map { it.vectorType }.toSet()
        assertEquals(17, vectorTypes.size)
        assertFalse(EquipmentVectorType.CUSTOM_GENERIC in vectorTypes)

        // Verify lookup by key & Portuguese fallback names
        assertEquals(EquipmentVectorType.LEG_PRESS, GymEquipmentCatalog.vectorTypeForKey("leg_press", "Leg Press 45"))
        assertEquals(EquipmentVectorType.LEG_EXTENSION, GymEquipmentCatalog.vectorTypeForKey("unknown", "Cadeira Extensora"))
        assertEquals(EquipmentVectorType.BARBELL_PLATES, GymEquipmentCatalog.vectorTypeForKey("unknown", "Barra livre de supino"))
        assertEquals(
            EquipmentVectorType.LEG_PRESS,
            GymEquipmentCatalog.vectorTypeForCustom(
                CustomEquipmentItem(id = "custom_hack", name = "Hack Squat 45", category = "Pernas & Glúteos")
            )
        )
    }

    @Test
    fun `workout json parser handles fenced fallback json and audits postpartum safety`() {
        val service = GeminiTutorService()
        val profile = StudentProfile(
            id = "prof_wife",
            name = "Maria",
            sex = BiologicalSex.FEMALE.name,
            age = 31,
            heightCm = 165,
            weightKg = 62.0,
            postpartumFilterEnabled = true,
            deliveryType = DeliveryType.CESAREAN.name,
            monthsPostpartum = 5,
            diastasisProtectionLevel = DiastasisProtectionLevel.STRICT_PROTECTIVE.name
        )

        val fencedJson = """
            ```json
            {
              "title": "Treino Seguro de Costas e Glúteos",
              "safetySummary": "Foco em postura neutra e expiração no esforço.",
              "exercises": [
                {
                  "name": "Remada Baixa Sentada na Polia",
                  "phase": "MAIN",
                  "equipmentName": "Polia baixa da Estação Multifuncional com triângulo",
                  "equipmentKey": "multistation_athletic",
                  "sets": 3,
                  "reps": "12 reps",
                  "restSeconds": 60,
                  "suggestedLoad": "15 kg",
                  "primaryMuscles": ["mid_back", "dorsal"],
                  "executionSteps": ["Sente com coluna neutra", "Expire ao puxar o triângulo", "Retorne devagar"],
                  "postureCues": ["Peito aberto", "Ombros longe das orelhas"],
                  "muscleActivationCue": "Aperte as escápulas no final",
                  "breathingCue": "Expire ao puxar e inspire no retorno"
                },
                {
                  "name": "Abdominal Crunch Tradicional",
                  "phase": "MAIN",
                  "equipmentName": "Colchonete",
                  "equipmentKey": "mat_bands",
                  "sets": 3,
                  "reps": "15 reps",
                  "restSeconds": 45,
                  "suggestedLoad": "Peso corporal",
                  "primaryMuscles": ["abdomen"],
                  "executionSteps": ["Flexione o tronco"],
                  "postureCues": ["Olhe para cima"],
                  "muscleActivationCue": "Contraia o abdômen",
                  "breathingCue": "Expire ao subir"
                }
              ]
            }
            ```
        """.trimIndent()

        val plan = service.parseWorkoutPlanJson(
            rawJson = fencedJson,
            profile = profile,
            focus = "Superiores",
            durationMinutes = 40,
            intensity = WorkoutIntensity.MODERATE
        )

        assertEquals("prof_wife", plan.profileId)
        assertEquals("Treino Seguro de Costas e Glúteos", plan.title)
        assertEquals(2, plan.exercises.size)
        assertTrue(plan.exercises[0].safetyVerified)
        assertTrue("mid_back" in plan.exercises[0].primaryMuscles)
        assertTrue("lats" in plan.exercises[0].primaryMuscles)
        // DiastasisSafetyEngine must flag the traditional crunch automatically
        assertFalse(plan.exercises[1].safetyVerified)
        assertNotEquals("", plan.exercises[1].postpartumSafetyNote)
    }
}
