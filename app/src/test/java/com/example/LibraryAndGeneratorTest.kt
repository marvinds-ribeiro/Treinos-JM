package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.domain.BiologicalSex
import com.example.domain.DeliveryType
import com.example.domain.DiastasisProtectionLevel
import com.example.domain.ExerciseLibrary
import com.example.domain.ExerciseMedia
import com.example.domain.FitnessLevel
import com.example.domain.GeneratorInput
import com.example.domain.GymEquipmentCatalog
import com.example.domain.GymEquipmentConfig
import com.example.domain.MuscleGroupId
import com.example.domain.PostpartumSafety
import com.example.domain.StudentProfile
import com.example.domain.TrainingGoal
import com.example.domain.WorkoutFocus
import com.example.domain.WorkoutGenerator
import com.example.domain.WorkoutIntensity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LibraryAndGeneratorTest {

    private val context: Context get() = ApplicationProvider.getApplicationContext()

    private val him = StudentProfile(
        id = "p_him", name = "Marvin", sex = BiologicalSex.MALE.name, age = 36, heightCm = 178, weightKg = 82.0,
        fitnessLevel = FitnessLevel.INTERMEDIATE.name, goal = TrainingGoal.HYPERTROPHY.name
    )

    private val her = StudentProfile(
        id = "p_her", name = "Júlia", sex = BiologicalSex.FEMALE.name, age = 33, heightCm = 165, weightKg = 64.0,
        fitnessLevel = FitnessLevel.BEGINNER.name, goal = TrainingGoal.POSTPARTUM_RECOVERY.name,
        postpartumFilterEnabled = true, deliveryType = DeliveryType.CESAREAN.name, monthsPostpartum = 5,
        diastasisProtectionLevel = DiastasisProtectionLevel.ACTIVE_RECOVERY.name
    )

    @Test
    fun `library loads with valid references`() {
        val library = ExerciseLibrary.all(context)
        assertTrue("biblioteca pequena demais: ${library.size}", library.size >= 100)
        assertEquals(library.size, library.map { it.id }.toSet().size)

        val catalogIds = GymEquipmentCatalog.items.map { it.id }.toSet()
        library.forEach { exercise ->
            exercise.equipment.flatMap { it.split('|') }.forEach { id ->
                assertTrue("${exercise.id}: aparelho desconhecido $id", id in catalogIds)
            }
            (exercise.primary + exercise.secondary).forEach { muscle ->
                assertTrue("${exercise.id}: músculo desconhecido $muscle", MuscleGroupId.fromId(muscle) != null)
            }
            assertTrue("${exercise.id}: sem passos", exercise.steps.size >= 3)
        }
        assertTrue(library.count { it.media == ExerciseMedia.VIDEO } >= 90)
    }

    @Test
    fun `generator builds a full workout instantly for every focus`() {
        val library = ExerciseLibrary.all(context)
        val gym = GymEquipmentConfig()
        val selected = WorkoutGenerator.selectedEquipment(gym)

        WorkoutFocus.entries.forEach { focus ->
            val started = System.nanoTime()
            val plan = WorkoutGenerator.generate(
                library,
                GeneratorInput(him, gym, focus, 40, WorkoutIntensity.MODERATE, seed = 11L)
            )
            val elapsedMs = (System.nanoTime() - started) / 1_000_000
            assertTrue("$focus demorou $elapsedMs ms", elapsedMs < 500)
            assertTrue("$focus: poucos exercícios (${plan.exercises.size})", plan.exercises.size >= 4)
            assertEquals(plan.exercises.size, plan.exercises.map { it.libraryId }.toSet().size)
            plan.exercises.forEach { exercise ->
                val source = library.first { it.id == exercise.libraryId }
                assertTrue("${exercise.name} exige aparelho não marcado", source.isAvailableWith(selected))
                assertTrue(exercise.executionSteps.isNotEmpty())
                assertTrue(exercise.sets in 1..6)
            }
        }
    }

    @Test
    fun `postpartum profile never receives blocked or cautioned exercises`() {
        val library = ExerciseLibrary.all(context)
        val gym = GymEquipmentConfig()
        WorkoutFocus.entries.forEach { focus ->
            repeat(8) { round ->
                val plan = WorkoutGenerator.generate(
                    library,
                    GeneratorInput(her, gym, focus, 40, WorkoutIntensity.MODERATE, seed = 100L + round)
                )
                assertTrue(plan.postpartumSafeApplied)
                assertEquals("diaphragmatic-breathing", plan.exercises.first().libraryId)
                plan.exercises.forEach { exercise ->
                    val source = library.first { it.id == exercise.libraryId }
                    assertEquals("${source.id} não é liberado no pós-parto", PostpartumSafety.SAFE, source.postpartum)
                    assertTrue(exercise.postpartumSafetyNote.isNotBlank())
                }
            }
        }
    }

    @Test
    fun `swap suggestions keep the same muscle and avoid repeats`() {
        val library = ExerciseLibrary.all(context)
        val gym = GymEquipmentConfig()
        val plan = WorkoutGenerator.generate(
            library,
            GeneratorInput(him, gym, WorkoutFocus.UPPER, 50, WorkoutIntensity.MODERATE, seed = 5L)
        )
        val target = plan.exercises.first { !it.isWarmup }
        val used = plan.exercises.map { it.libraryId }.toSet()
        val options = WorkoutGenerator.alternatives(library, target, used, him, gym)
        assertTrue("sem alternativas para ${target.name}", options.isNotEmpty())
        options.forEach { option ->
            assertFalse(option.id in used)
            assertTrue(option.primary.any { it in target.primaryMuscles } || option.pattern.name == target.movementPattern)
        }
        val replacement = WorkoutGenerator.replacement(options.first(), target, him, gym, WorkoutIntensity.MODERATE, emptyMap())
        assertEquals(target.exerciseId, replacement.exerciseId)
        assertEquals(options.first().id, replacement.libraryId)
    }

    @Test
    fun `last recorded load becomes the starting load`() {
        val library = ExerciseLibrary.all(context)
        val gym = GymEquipmentConfig()
        val plan = WorkoutGenerator.generate(
            library,
            GeneratorInput(
                him, gym, WorkoutFocus.UPPER, 40, WorkoutIntensity.MODERATE,
                lastLoads = library.associate { it.id to 9.0 }, seed = 3L
            )
        )
        val loaded = plan.exercises.filter { it.usesLoad }
        assertTrue(loaded.isNotEmpty())
        loaded.forEach { assertTrue("${it.name}: ${it.suggestedLoad}", it.suggestedLoad.startsWith("9 kg")) }
    }
}
