package com.example.data

import com.example.model.Concept
import com.example.model.ConceptRelation
import com.example.model.ConceptShape
import com.example.model.RelationType

/**
 * Built-in Nature concept dataset (12 concepts + intuitive causal/semantic relations).
 * Designed so new concepts and relations can be appended without altering game logic.
 */
object ConceptRepository {

    val concepts: List<Concept> = listOf(
        Concept(
            id = "water",
            ru = "ВОДА",
            en = "WATER",
            description = "Жидкое вещество, основа жизни",
            category = "Стихия",
            colorHex = 0xFF38BDF8,
            shape = ConceptShape.CIRCLE,
            iconKey = "water",
            soundHz = 392.0f
        ),
        Concept(
            id = "tree",
            ru = "ДЕРЕВО",
            en = "TREE",
            description = "Многолетнее растение со стволом и кроной",
            category = "Живое",
            colorHex = 0xFF34D399,
            shape = ConceptShape.TRIANGLE,
            iconKey = "tree",
            soundHz = 329.6f
        ),
        Concept(
            id = "plant",
            ru = "РАСТЕНИЕ",
            en = "PLANT",
            description = "Живой организм, растущий на свету и воде",
            category = "Живое",
            colorHex = 0xFF4ADE80,
            shape = ConceptShape.TRIANGLE,
            iconKey = "plant",
            soundHz = 349.2f
        ),
        Concept(
            id = "sun",
            ru = "СОЛНЦЕ",
            en = "SUN",
            description = "Источник света и тепла",
            category = "Энергия",
            colorHex = 0xFFFBBF24,
            shape = ConceptShape.CIRCLE,
            iconKey = "sun",
            soundHz = 523.3f
        ),
        Concept(
            id = "fire",
            ru = "ОГОНЬ",
            en = "FIRE",
            description = "Горение, дающее жар и пламя",
            category = "Энергия",
            colorHex = 0xFFFB923C,
            shape = ConceptShape.DIAMOND,
            iconKey = "fire",
            soundHz = 493.9f
        ),
        Concept(
            id = "stone",
            ru = "КАМЕНЬ",
            en = "STONE",
            description = "Твёрдая природная порода",
            category = "Материя",
            colorHex = 0xFF94A3B8,
            shape = ConceptShape.SQUARE,
            iconKey = "stone",
            soundHz = 261.6f
        ),
        Concept(
            id = "rain",
            ru = "ДОЖДЬ",
            en = "RAIN",
            description = "Капли воды, падающие из облаков",
            category = "Явление",
            colorHex = 0xFF60A5FA,
            shape = ConceptShape.DIAMOND,
            iconKey = "rain",
            soundHz = 440.0f
        ),
        Concept(
            id = "river",
            ru = "РЕКА",
            en = "RIVER",
            description = "Постоянный природный поток воды",
            category = "Стихия",
            colorHex = 0xFF2DD4BF,
            shape = ConceptShape.HEXAGON,
            iconKey = "river",
            soundHz = 415.3f
        ),
        Concept(
            id = "ice",
            ru = "ЛЁД",
            en = "ICE",
            description = "Твёрдое состояние замёрзшей воды",
            category = "Состояние",
            colorHex = 0xFFA5F3FC,
            shape = ConceptShape.HEXAGON,
            iconKey = "ice",
            soundHz = 587.3f
        ),
        Concept(
            id = "cloud",
            ru = "ОБЛАКО",
            en = "CLOUD",
            description = "Скопление капель влаги в небе",
            category = "Явление",
            colorHex = 0xFFC4B5FD,
            shape = ConceptShape.CIRCLE,
            iconKey = "cloud",
            soundHz = 466.2f
        ),
        Concept(
            id = "grow",
            ru = "РАСТИ",
            en = "GROW",
            description = "Увеличиваться и развиваться со временем",
            category = "Действие",
            colorHex = 0xFFA3E635,
            shape = ConceptShape.TRIANGLE,
            iconKey = "grow",
            soundHz = 369.9f
        ),
        Concept(
            id = "drink",
            ru = "ПИТЬ",
            en = "DRINK",
            description = "Утолять жажду жидкостью",
            category = "Действие",
            colorHex = 0xFF22D3EE,
            shape = ConceptShape.SQUARE,
            iconKey = "drink",
            soundHz = 311.1f
        )
    )

    val relations: List<ConceptRelation> = listOf(
        ConceptRelation(
            fromId = "water",
            toId = "plant",
            relation = RelationType.NEEDS,
            promptRu = "Что нуждается в воде для роста?"
        ),
        ConceptRelation(
            fromId = "water",
            toId = "ice",
            relation = RelationType.TRANSFORMS_INTO,
            promptRu = "Во что превращается вода на морозе?"
        ),
        ConceptRelation(
            fromId = "sun",
            toId = "plant",
            relation = RelationType.NEEDS,
            promptRu = "Кому нужен свет солнца для роста?"
        ),
        ConceptRelation(
            fromId = "cloud",
            toId = "rain",
            relation = RelationType.CAUSES,
            promptRu = "Что выпадает из тёмного облака?"
        ),
        ConceptRelation(
            fromId = "water",
            toId = "drink",
            relation = RelationType.USED_FOR,
            promptRu = "Какое действие связано с водой?"
        ),
        ConceptRelation(
            fromId = "tree",
            toId = "grow",
            relation = RelationType.GROWS,
            promptRu = "Что делает дерево со временем?"
        ),
        ConceptRelation(
            fromId = "ice",
            toId = "water",
            relation = RelationType.TRANSFORMS_INTO,
            promptRu = "Во что превращается тающий лёд?"
        ),
        ConceptRelation(
            fromId = "rain",
            toId = "river",
            relation = RelationType.FOUND_IN,
            promptRu = "Что наполняется потоками дождя?"
        ),
        ConceptRelation(
            fromId = "fire",
            toId = "ice",
            relation = RelationType.CAUSES,
            promptRu = "Что быстро тает от жара огня?"
        ),
        ConceptRelation(
            fromId = "sun",
            toId = "cloud",
            relation = RelationType.FOUND_IN,
            promptRu = "Что находится рядом с солнцем в небе?"
        )
    )

    private val byId: Map<String, Concept> = concepts.associateBy { it.id }

    fun getById(id: String): Concept? = byId[id]

    fun getDistractors(
        excludeIds: Set<String>,
        count: Int
    ): List<Concept> {
        return concepts
            .filter { it.id !in excludeIds }
            .shuffled()
            .take(count)
    }
}
