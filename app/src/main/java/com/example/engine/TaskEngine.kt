package com.example.engine

import com.example.data.ConceptRepository
import com.example.model.ActiveTask
import com.example.model.AnchorNode
import com.example.model.Concept
import com.example.model.ConceptRelation
import com.example.model.DifficultyParams
import com.example.model.TargetLabelMode
import com.example.model.TargetZone
import com.example.model.TaskType
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

/**
 * Generates and manages the 3 visually & interactively distinct EIDOS task modes:
 * - HOLD (Удержание): single resonance sanctuary placed safely away from the current ball position
 * - RECOGNITION (Узнавание): precision selection among 2-3 radar-spaced targets away from the ball
 * - RELATION (Связь понятий): illuminated central Anchor Node with constellation tethers to candidates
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
        nowMs: Long,
        ballNormX: Float = 0f,
        ballNormY: Float = 0f
    ): ActiveTask? {
        if (index < 0 || index >= sessionSequence.size) return null
        val type = sessionSequence[index]
        return when (type) {
            TaskType.HOLD -> buildHoldTask(index, difficulty, nowMs, ballNormX, ballNormY)
            TaskType.RECOGNITION -> buildRecognitionTask(index, difficulty, nowMs, ballNormX, ballNormY)
            TaskType.RELATION -> buildRelationTask(index, difficulty, nowMs, ballNormX, ballNormY)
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
        nowMs: Long,
        ballX: Float,
        ballY: Float
    ): ActiveTask {
        val concept = popConcept()
        introducedConceptIds.add(concept.id)

        // Pick a comfortable sanctuary position guaranteed FAR from the current ball location
        // so a new Hold target NEVER spawns underneath the ball!
        val candidates = (0 until 16).map { i ->
            val angle = (i * (2.0 * PI / 16.0) + Random.nextDouble(-0.12, 0.12))
            val dist = 0.44f + Random.nextFloat() * 0.16f
            val tx = (cos(angle) * dist).toFloat().coerceIn(-0.58f, 0.58f)
            val ty = (sin(angle) * dist).toFloat().coerceIn(-0.56f, 0.56f)
            tx to ty
        }
        val farCandidates = candidates.filter { (tx, ty) ->
            hypot((tx - ballX).toDouble(), (ty - ballY).toDouble()) >= 0.72
        }
        val (tx, ty) = if (farCandidates.isNotEmpty()) {
            farCandidates.random()
        } else {
            candidates.maxBy { (cx, cy) -> hypot((cx - ballX).toDouble(), (cy - ballY).toDouble()) }
        }

        val zone = TargetZone(
            id = "hold_${concept.id}_$index",
            concept = concept,
            normX = tx,
            normY = ty,
            radiusNorm = difficulty.targetRadiusNorm * 1.15f,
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
            anchorNode = null,
            requiredHoldSec = difficulty.holdDurationSec,
            difficulty = difficulty,
            startedAtMs = nowMs
        )
    }

    private fun buildRecognitionTask(
        index: Int,
        difficulty: DifficultyParams,
        nowMs: Long,
        ballX: Float,
        ballY: Float
    ): ActiveTask {
        val concept = if (introducedConceptIds.isNotEmpty() && Random.nextFloat() < 0.6f) {
            ConceptRepository.getById(introducedConceptIds.random()) ?: popConcept()
        } else {
            popConcept()
        }
        introducedConceptIds.add(concept.id)

        val optionCount = difficulty.optionCount.coerceIn(2, 3)
        val distractors = ConceptRepository.getDistractors(setOf(concept.id), optionCount - 1)
        val options = (listOf(concept) + distractors).shuffled()

        val askInEnglish = !difficulty.wordDisplayFull && Random.nextBoolean()
        val promptPrimary = if (difficulty.wordDisplayFull) {
            "${concept.ru} / ${concept.en}"
        } else if (askInEnglish) {
            concept.en
        } else {
            concept.ru
        }
        val promptSecondary = if (difficulty.wordDisplayFull) {
            "Найдите соответствующий образ на поле"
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

        val positions = computeSafeRecognitionPositions(
            count = options.size,
            ballX = ballX,
            ballY = ballY
        )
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
            anchorNode = null,
            requiredHoldSec = difficulty.confirmDwellSec,
            difficulty = difficulty,
            startedAtMs = nowMs
        )
    }

    private fun buildRelationTask(
        index: Int,
        difficulty: DifficultyParams,
        nowMs: Long,
        ballX: Float,
        ballY: Float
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

        // Place the Relation Anchor Node on the opposite vertical half from the ball when helpful,
        // keeping a clean constellation triangle/fan layout away from the ball.
        val anchorOnTop = ballY <= 0.18f
        val anchorY = if (anchorOnTop) -0.46f else 0.46f
        val anchor = AnchorNode(
            concept = fromConcept,
            normX = 0f,
            normY = anchorY,
            radiusNorm = 0.118f
        )

        val positions = computeSafeRelationPositions(
            count = options.size,
            anchorOnTop = anchorOnTop,
            ballX = ballX,
            ballY = ballY
        )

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
            anchorNode = anchor,
            requiredHoldSec = difficulty.confirmDwellSec,
            difficulty = difficulty,
            startedAtMs = nowMs
        )
    }

    /**
     * Evaluates candidate spatial constellations and picks the one with maximum clearance
     * from the current ball position so no target spawns under the orb.
     */
    private fun computeSafeRecognitionPositions(
        count: Int,
        ballX: Float,
        ballY: Float
    ): List<Pair<Float, Float>> {
        val candidateLayouts: List<List<Pair<Float, Float>>> = if (count == 2) {
            listOf(
                listOf(-0.54f to -0.34f, 0.54f to 0.34f),
                listOf(0.54f to -0.34f, -0.54f to 0.34f),
                listOf(-0.56f to 0.36f, 0.56f to 0.36f),
                listOf(-0.56f to -0.36f, 0.56f to -0.36f),
                listOf(0f to -0.52f, 0f to 0.50f)
            )
        } else {
            listOf(
                listOf(-0.58f to 0.42f, 0.58f to 0.42f, 0f to -0.46f),
                listOf(-0.58f to -0.42f, 0.58f to -0.42f, 0f to 0.46f),
                listOf(-0.56f to -0.44f, 0.58f to 0.04f, -0.42f to 0.50f),
                listOf(0.56f to -0.44f, -0.58f to 0.04f, 0.42f to 0.50f)
            )
        }

        // Maximize the minimum distance between the ball and ANY spawned target
        return candidateLayouts.maxBy { layout ->
            layout.minOf { (px, py) -> hypot((px - ballX).toDouble(), (py - ballY).toDouble()) }
        }.shuffled()
    }

    private fun computeSafeRelationPositions(
        count: Int,
        anchorOnTop: Boolean,
        ballX: Float,
        ballY: Float
    ): List<Pair<Float, Float>> {
        val sign = if (anchorOnTop) 1f else -1f
        val candidateLayouts: List<List<Pair<Float, Float>>> = if (count == 2) {
            listOf(
                listOf(-0.54f to (0.34f * sign), 0.54f to (0.34f * sign)),
                listOf(-0.52f to (0.18f * sign), 0.52f to (0.48f * sign)),
                listOf(-0.52f to (0.48f * sign), 0.52f to (0.18f * sign))
            )
        } else {
            listOf(
                listOf(-0.58f to (0.18f * sign), 0.58f to (0.18f * sign), 0f to (0.58f * sign)),
                listOf(-0.58f to (0.46f * sign), 0.58f to (0.46f * sign), 0f to (0.12f * sign))
            )
        }

        return candidateLayouts.maxBy { layout ->
            layout.minOf { (px, py) -> hypot((px - ballX).toDouble(), (py - ballY).toDouble()) }
        }.shuffled()
    }
}
