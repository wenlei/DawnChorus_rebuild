package com.dawnchorus.model

import kotlin.random.Random

/**
 * Central bird registry aggregating modular [BirdPack] definitions
 * ([NorthAmericanBirdPack] and [EastAsianBirdPack]).
 */
object BirdCatalog {

    val packs: List<BirdPack> = listOf(
        NorthAmericanBirdPack.pack,
        EastAsianBirdPack.pack
    )

    val birds: List<Bird> = packs.flatMap { it.birds }

    private val byUuid: Map<String, Bird> = birds.associateBy { it.uuid }

    fun findByUuid(uuid: String): Bird? = byUuid[uuid]

    fun resolveBirds(uuids: List<String>): List<Bird> =
        uuids.mapNotNull { byUuid[it] }

    fun randomBirds(count: Int = 3): List<Bird> =
        birds.shuffled(Random(System.currentTimeMillis())).take(count)
}
