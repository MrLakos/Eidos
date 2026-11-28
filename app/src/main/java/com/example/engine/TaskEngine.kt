package com.example.engine

import com.example.data.ConceptRepository
import com.example.model.ActiveTask
import com.example.model.Concept
import com.example.model.ConceptRelation
import com.example.model.DifficultyParams
import com.example.model.TargetLabelMode
import com.example.model.TargetZone
import com.example.model.TaskType
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Generates and manages the 3 core EIDOS task types inside one unified game field:
 * - HOLD (Удержание): perceive concept word + sensory marker while holding ball steadily in zone
 * - RECOGNITION (Узнавание): match cue concept among 2-3 target zones
 * - RELATION (Связь понятий): select the target concept matching a clear semantic relation
 */
class TaskEngine {

    private val sessionSequence: List<TaskType> = listOf(
        TaskType.HOLD,
        TaskType.RECOGNITION,
        TaskType.RELATION,
        TaskType.HOLD,
        TaskType.RECOGNITION,
        TaskType.RELATION,
        TaskType.HOLD,
        TaskType.RECOGNITION,
        TaskType.RELATION
    )

    private var conceptQueue: MutableList<Concept> = mutableListOf()
    private var relationQueue: MutableList<ConceptRelation> = mutableListOf()
    private val introducedConceptIds: MutableSet<String> = mutableSetOf()

    val totalTasksInSession: Int get() = sessionSequence.size

    fun startNewSession() {
        conceptQueue = ConceptRepository.concepts.shuffled().toMutableList()
        relationQueue = ConceptRepository.relations.shuffled().toMutableList()
        introducedConceptIds.clear()
    }

    fun nextTask(
        index: Int,
        difficulty: DifficultyParams,
        nowMs: Long
    ): ActiveTask? {
        if (index < 0 || index >= sessionSequence.size) return null
        val type = sessionSequence[index]
        return when (type) {
            TaskType.HOLD -> buildHoldTask(index, difficulty, nowMs)
            TaskType.RECOGNITION -> buildRecognitionTask(index, difficulty, nowMs)
            TaskType.RELATION -> buildRelationTask(index, difficulty, nowMs)
        }
    }

    private fun popConcept(): Concept {
        if (conceptQueue.isEmpty()) {
            conceptQueue = ConceptRepository.concepts.shuffled().toMutableList()
        }
        return conceptQueue.removeAt(0)
    }

    private fun popRelation(): ConceptRelation {
        if (relationQueue.isEmpty()) {
            relationQueue = ConceptRepository.relations.shuffled().toMutableList()
        }
        return relationQueue.removeAt(0)
    }

    private fun buildHoldTask(
        index: Int,
        difficulty: DifficultyParams,
        nowMs: Long
    ): ActiveTask {
        val concept = popConcept()
        introducedConceptIds.add(concept.id)

        // Place hold zone comfortably away from exact center so user actively guides the orb
        val angle = Random.nextFloat() * (2f * PI.toFloat())
        val dist = 0.44f + Random.nextFloat() * 0.14f
        val tx = (cos(angle) * dist).coerceIn(-0.62f, 0.62f)
        val ty = (sin(angle) * dist + 0.10f).coerceIn(-0.42f, 0.64f)

        val zone = TargetZone(
            id = "hold_${concept.id}_$index",
            concept = concept,
            normX = tx,
            normY = ty,
            radiusNorm = difficulty.targetRadiusNorm * 1.12f,
            isCorrect = true,
            labelMode = TargetLabelMode.BOTH
        )

        return ActiveTask(
            index = index,
            totalInSession = totalTasksInSession,
            type = TaskType.HOLD,
            focusConcept = concept,
            promptPrimary = "${concept.ru} / ${concept.en}",
            promptSecondary = concept.description,
            targets = listOf(zone),
            requiredHoldSec = difficulty.holdDurationSec,
            difficulty = difficulty,
            startedAtMs = nowMs
        )
    }

    private fun buildRecognitionTask(
        index: Int,
        difficulty: DifficultyParams,
        nowMs: Long
    ): ActiveTask {
        // Favor recently introduced concepts so Hold directly feeds Recognition, or draw fresh
        val concept = if (introducedConceptIds.isNotEmpty() && Random.nextFloat() < 0.6f) {
            ConceptRepository.getById(introducedConceptIds.random()) ?: popConcept()
        } else {
            popConcept()
        }
        introducedConceptIds.add(concept.id)

        val optionCount = difficulty.optionCount.coerceIn(2, 3)
        val distractors = ConceptRepository.getDistractors(setOf(concept.id), optionCount - 1)
        val options = (listOf(concept) + distractors).shuffled()

        // Higher adaptation reduces bilingual redundancy to test genuine recall
        val askInEnglish = !difficulty.wordDisplayFull && Random.nextBoolean()
        val promptPrimary = if (difficulty.wordDisplayFull) {
            "${concept.ru} / ${concept.en}"
        } else if (askInEnglish) {
            concept.en
        } else {
            concept.ru
        }
        val promptSecondary = if (difficulty.wordDisplayFull) {
            "Найдите соответствующее понятие на поле"
        } else if (askInEnglish) {
            "Направьте шарик к русскому соответствию"
        } else {
            "Направьте шарик к английскому соответствию"
        }

        val targetLabelMode = when {
            difficulty.wordDisplayFull -> TargetLabelMode.RU_ONLY
            askInEnglish -> TargetLabelMode.RU_ONLY
            else -> TargetLabelMode.EN_ONLY
        }

        val positions = computeOptionPositions(options.size)
        val targets = options.mapIndexed { idx, opt ->
            TargetZone(
                id = "rec_${opt.id}_${index}_$idx",
                concept = opt,
                normX = positions[idx].first,
                normY = positions[idx].second,
                radiusNorm = difficulty.targetRadiusNorm,
                isCorrect = opt.id == concept.id,
                labelMode = targetLabelMode
            )
        }

        return ActiveTask(
            index = index,
            totalInSession = totalTasksInSession,
            type = TaskType.RECOGNITION,
            focusConcept = concept,
            promptPrimary = promptPrimary,
            promptSecondary = promptSecondary,
            targets = targets,
            requiredHoldSec = difficulty.confirmDwellSec,
            difficulty = difficulty,
            startedAtMs = nowMs
        )
    }

    private fun buildRelationTask(
        index: Int,
        difficulty: DifficultyParams,
        nowMs: Long
    ): ActiveTask {
        val rel = popRelation()
        val fromConcept = ConceptRepository.getById(rel.fromId) ?: ConceptRepository.concepts.first()
        val toConcept = ConceptRepository.getById(rel.toId) ?: ConceptRepository.concepts.last()
        introducedConceptIds.add(fromConcept.id)
        introducedConceptIds.add(toConcept.id)

        val optionCount = difficulty.optionCount.coerceIn(2, 3)
        val distractors = ConceptRepository.getDistractors(
            excludeIds = setOf(fromConcept.id, toConcept.id),
            count = optionCount - 1
        )
        val options = (listOf(toConcept) + distractors).shuffled()

        val positions = computeOptionPositions(options.size)
        val targets = options.mapIndexed { idx, opt ->
            TargetZone(
                id = "rel_${opt.id}_${index}_$idx",
                concept = opt,
                normX = positions[idx].first,
                normY = positions[idx].second,
                radiusNorm = difficulty.targetRadiusNorm,
                isCorrect = opt.id == toConcept.id,
                labelMode = if (difficulty.wordDisplayFull) TargetLabelMode.BOTH else TargetLabelMode.RU_ONLY
            )
        }

        return ActiveTask(
            index = index,
            totalInSession = totalTasksInSession,
            type = TaskType.RELATION,
            focusConcept = fromConcept,
            promptPrimary = "${fromConcept.ru} / ${fromConcept.en}",
            promptSecondary = rel.promptRu,
            targets = targets,
            requiredHoldSec = difficulty.confirmDwellSec,
            difficulty = difficulty,
            startedAtMs = nowMs
        )
    }

    /**
     * Clean, readable non-overlapping spatial layouts in normalized coordinates [-1..1].
     * Leaves the upper-center clear for the concept prompt header and keeps center free for the orb.
     */
    private fun computeOptionPositions(count: Int): List<Pair<Float, Float>> {
        val jitterX = (Random.nextFloat() - 0.5f) * 0.08f
        val jitterY = (Random.nextFloat() - 0.5f) * 0.06f
        return if (count == 2) {
            listOf(
                (-0.54f + jitterX) to (0.30f + jitterY),
                (0.54f + jitterX) to (0.30f - jitterY)
            )
        } else {
            listOf(
                (-0.58f + jitterX * 0.5f) to (0.44f + jitterY),
                (0.58f - jitterX * 0.5f) to (0.44f - jitterY),
                (jitterX) to (-0.42f + jitterY * 0.5f)
            )
        }
    }
}
