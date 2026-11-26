package com.worship.nityamandir.engine

/** Measured surfaces in each portrait; all coordinates are image-width fractions. */
data class ShrineSpace(
    val altarY: Float,
    val left: Float,
    val right: Float,
    val archTop: Float,
    val floorY: Float,
    val lamp: TemplePoint,
    val idolWidth: Float,
    val idolHeight: Float,
    val singleIdolWidth: Float = .37f,
    val bellCeilingY: Float = .285f,
    val incense: TemplePoint = TempleSceneLayout.incense,
    val garlandSpec: FloatArray = floatArrayOf(.145f, .025f, .855f, .655f, .088f, .165f),
    val showGarland: Boolean = true
) {
    val ledgeY get() = altarY + .016f
    fun contains(point: TemplePoint) = point.x in left..right && point.y in archTop..(altarY + .04f)
    companion object {
        fun forId(id: String) = when (id) {
            "divya_darshan", "kamal_peeth", "swarna_peeth" -> ShrineSpace(
                altarY = .702f,
                left = .15f,
                right = .85f,
                archTop = .04f,
                floorY = .82f,
                lamp = TemplePoint(.692f, .896f),
                idolWidth = .790f,
                idolHeight = .645f,
                singleIdolWidth = .660f,
                bellCeilingY = .057f,
                incense = TempleSceneLayout.incense,
                garlandSpec = floatArrayOf(.065f, .005f, .935f, .645f, .072f, .105f),
                showGarland = false
            )
            "carved" -> ShrineSpace(
                altarY = .704f,
                left = .23f,
                right = .77f,
                archTop = .11f,
                floorY = .82f,
                lamp = TemplePoint(.692f, .896f),
                idolWidth = .575f,
                idolHeight = .472f,
                singleIdolWidth = .480f,
                bellCeilingY = .232f,
                incense = TempleSceneLayout.incense,
                garlandSpec = floatArrayOf(.140f, .025f, .860f, .655f, .088f, .165f)
            )
            "marble", "ivory", "swarna", "diwali" -> ShrineSpace(
                altarY = .704f,
                left = .23f,
                right = .77f,
                archTop = .11f,
                floorY = .82f,
                lamp = TemplePoint(.692f, .896f),
                idolWidth = .575f,
                idolHeight = .472f,
                singleIdolWidth = .480f,
                bellCeilingY = .232f,
                incense = TempleSceneLayout.incense,
                garlandSpec = floatArrayOf(.145f, .025f, .855f, .655f, .088f, .165f)
            )
            else -> ShrineSpace(
                altarY = .704f,
                left = .23f,
                right = .77f,
                archTop = .11f,
                floorY = .82f,
                lamp = TemplePoint(.692f, .896f),
                idolWidth = .575f,
                idolHeight = .472f,
                singleIdolWidth = .480f,
                bellCeilingY = .232f,
                incense = TempleSceneLayout.incense,
                garlandSpec = floatArrayOf(.145f, .025f, .855f, .655f, .088f, .165f)
            )
        }
    }
}
