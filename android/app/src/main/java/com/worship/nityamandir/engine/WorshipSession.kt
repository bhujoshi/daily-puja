package com.worship.nityamandir.engine

/** Explicit ritual order: flowers are a separate fourth step with independent deity completion. */
enum class WorshipStep(val hi: String, val en: String) {
    LIGHT("दीप प्रज्वलन", "Light the oil lamp"),
    BATH("देव स्नान", "Sacred bathing"),
    TILAK("तिलक अर्पण", "Apply tilak"),
    FLOWERS("पुष्प अर्पण", "Offer flowers"),
    CONCH("शंख नाद", "Sound the conch"),
    PRASAD("प्रसाद अर्पण", "Offer prasad"),
    AARTI("दीप से आरती", "Aarti with the diya")
}

data class FlowerOffering(
    val flowerIndex: Int,
    val deity: Int,
    val position: TemplePoint,
    val rotation: Float = kotlin.random.Random.nextFloat() * 360f,
    val flowerPath: String? = null
)

object OfferedFlowerStorage {
    const val PREFS_KEY = "last_offered_flowers"

    fun encode(offerings: List<FlowerOffering>): String =
        offerings.joinToString(";") { o ->
            val base = "${o.flowerIndex},${o.deity},${o.position.x},${o.position.y},${o.rotation}"
            val safePath = o.flowerPath?.takeIf { it.isNotBlank() && ',' !in it && ';' !in it }
            if (safePath != null) "$base,$safePath" else base
        }

    fun decode(raw: String?, deityCount: Int): List<FlowerOffering> {
        if (raw.isNullOrBlank()) return emptyList()
        return raw.split(";").mapNotNull { entry ->
            val parts = entry.split(",")
            if (parts.size != 5 && parts.size != 6) return@mapNotNull null
            val flowerIndex = parts[0].toIntOrNull() ?: return@mapNotNull null
            val deity = parts[1].toIntOrNull() ?: return@mapNotNull null
            val x = parts[2].toFloatOrNull() ?: return@mapNotNull null
            val y = parts[3].toFloatOrNull() ?: return@mapNotNull null
            val rotation = parts[4].toFloatOrNull() ?: return@mapNotNull null
            val flowerPath = parts.getOrNull(5)?.takeIf { it.isNotBlank() }
            if (deity !in 0 until deityCount) return@mapNotNull null
            FlowerOffering(flowerIndex, deity, TemplePoint(x, y), rotation, flowerPath)
        }
    }
}

data class WorshipSession(
    val step: WorshipStep = WorshipStep.LIGHT,
    val deityCount: Int = 2,
    val lit: Boolean = false,
    val bathed: Set<Int> = emptySet(),
    val tilak: Set<Int> = emptySet(),
    val flowers: Set<Int> = emptySet(),
    val offeredFlowers: List<FlowerOffering> = emptyList(),
    val bellRung: Boolean = false,
    val conchBlown: Boolean = false,
    val prasadOffered: Boolean = false,
    val aartiLit: Boolean = false,
    val aartiComplete: Boolean = false,
    val complete: Boolean = false
) {
    fun offerFlower(
        index: Int,
        deity: Int,
        position: TemplePoint,
        rotation: Float = kotlin.random.Random.nextFloat() * 360f,
        flowerPath: String? = null
    ) = copy(
        flowers = flowers + deity,
        offeredFlowers = offeredFlowers + FlowerOffering(index, deity, position, rotation, flowerPath)
    )

    val canContinue: Boolean get() = when(step) {
        WorshipStep.LIGHT -> lit
        WorshipStep.BATH -> bathed.containsAll((0 until deityCount).toList())
        WorshipStep.TILAK -> tilak.containsAll((0 until deityCount).toList())
        WorshipStep.FLOWERS -> flowers.containsAll((0 until deityCount).toList())
        WorshipStep.CONCH -> conchBlown
        WorshipStep.PRASAD -> prasadOffered
        WorshipStep.AARTI -> aartiComplete
    }
    fun next(): WorshipSession = if(!canContinue || complete) this else if(step==WorshipStep.AARTI) copy(complete=true)
        else copy(step=WorshipStep.values()[step.ordinal+1])
}
