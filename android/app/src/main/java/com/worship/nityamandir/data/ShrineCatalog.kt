package com.worship.nityamandir.data

import android.content.Context
import org.json.JSONObject

data class ShrineOption(val id:String,val en:String,val hi:String,val path:String,val kind:String,val thumbnail:String)
data class ShrineCategory(val id:String,val en:String,val hi:String,val options:List<ShrineOption>)
data class ShrineSelection(val values:Map<String,String> = emptyMap()) {
    operator fun get(category:String)=values[category]?.takeIf { category != "shrine" || (it != "original" && it != "wood") } ?: if(category=="shrine") "marble" else "original"
    fun with(category:String,id:String)=copy(values=values+(category to id))
    /** Choosing an unlocked flower adds it without toggling an existing choice off. */
    fun selectItem(category:String,id:String)=if(category=="flowers")
        with(category,(flowerIds+id).distinct().joinToString(",")) else with(category,id)
    // Comma-separated IDs preserve the existing string-valued account wire format.
    val flowerIds get()=this["flowers"].split(',').filter {it.isNotBlank()}.distinct().ifEmpty {listOf("original")}
    fun toggleFlower(id:String):ShrineSelection {
        val ids=flowerIds
        val next=if(id in ids) ids-id else ids+id
        return if(next.isEmpty()) this else with("flowers",next.joinToString(","))
    }
    val original get()=values.values.all {it=="original" || it=="marble"}
    // Measured altar surfaces in the prepared portrait backgrounds, in image-width units.
    val altarOffset get()=when(this["shrine"]) {"marble","ivory","carved","swarna","diwali" -> -.040f; else -> -.040f}
    val deityCount get()=if(this["idols"] in listOf("original","ganesh_hanuman","radha_krishna")) 2 else 1
    fun deityNames(hindi:Boolean):List<String> = when(this["idols"]) {
        "ganesh_hanuman" -> if(hindi) listOf("गणेश जी","हनुमान जी") else listOf("Ganesha","Hanuman")
        "radha_krishna" -> if(hindi) listOf("राधा जी","कृष्ण जी") else listOf("Radha","Krishna")
        "shiva" -> listOf(if(hindi) "शिव जी" else "Shiva")
        "lakshmi" -> listOf(if(hindi) "लक्ष्मी जी" else "Lakshmi")
        "durga" -> listOf(if(hindi) "दुर्गा माँ" else "Durga")
        "ram_darbar" -> listOf(if(hindi) "राम दरबार" else "Ram Darbar")
        "hanuman" -> listOf(if(hindi) "हनुमान जी" else "Hanuman")
        "shanidev" -> listOf(if(hindi) "शनिदेव महाराज" else "Shani Dev")
        else -> if(hindi) listOf("गणेश जी","लक्ष्मी जी") else listOf("Ganesha","Lakshmi")
    }
}
object FlowerAssets {
    const val MARIGOLD_ORANGE = "shrine/flowers/sunflower.webp"
    const val MARIGOLD_YELLOW = "shrine/flowers/marigold_yellow.webp"
    const val HIBISCUS_RED = "shrine/flowers/peony.webp"
    const val ROSE = "shrine/flowers/rose.webp"
    const val MOGRA = "shrine/flowers/mogra_flower.webp"
    const val ORCHID = "shrine/flowers/orchid.webp"
    const val LOTUS_PINK = "shrine/flowers/azalea.webp"
    const val LILY_WHITE = "shrine/flowers/bouquet.webp"

    val ALL_FRESH: List<String> = listOf(
        MARIGOLD_ORANGE,
        MARIGOLD_YELLOW,
        HIBISCUS_RED,
        ROSE,
        MOGRA,
        ORCHID,
        LOTUS_PINK,
        LILY_WHITE
    )

    /** Traditional free temple flowers used to keep every puja thali a vibrant multi-flower mix. */
    private val MIX_COMPANIONS: List<String> = listOf(
        MARIGOLD_ORANGE,
        MARIGOLD_YELLOW,
        HIBISCUS_RED,
        MOGRA,
        ROSE
    )

    private const val MIN_MIX_VARIETIES = 3

    fun weatheredPath(freshPath: String): String {
        val fileName = freshPath.substringAfterLast('/').ifBlank { "sunflower.webp" }
        return "shrine/flowers/weathered/$fileName"
    }

    fun spritePathsForOptionId(id: String): List<String> = when (id) {
        "original" -> listOf(MARIGOLD_ORANGE, MARIGOLD_YELLOW, HIBISCUS_RED)
        "rose" -> listOf(ROSE)
        "orchid" -> listOf(ORCHID)
        "azalea" -> listOf(LOTUS_PINK)
        "bouquet" -> listOf(LILY_WHITE)
        "mogra_flower" -> listOf(MOGRA)
        else -> emptyList()
    }

    /**
     * Resolves a colorful, balanced mix of flower sprites for every slot on the Puja Thali.
     * Even when a single flower option is selected, complementary traditional temple blossoms
     * are mixed around it so the plate always holds a rich assortment of flowers.
     */
    fun plateFlowerSlots(
        selection: ShrineSelection,
        slotCount: Int = com.worship.nityamandir.engine.TempleSceneLayout.FLOWER_COUNT,
        optionPathResolver: (String) -> List<String> = ::spritePathsForOptionId
    ): List<String> {
        if (slotCount <= 0) return emptyList()
        val selected = selection.flowerIds
            .flatMap(optionPathResolver)
            .distinct()
            .ifEmpty { listOf(MARIGOLD_ORANGE, MARIGOLD_YELLOW, HIBISCUS_RED) }

        val palette = buildList {
            addAll(selected)
            for (companion in MIX_COMPANIONS) {
                if (size >= MIN_MIX_VARIETIES && (selected.size >= 2 || size >= 4)) break
                if (companion !in this) add(companion)
            }
        }

        // Default marigold + hibiscus selection preserves the classic saffron-gold crescent
        // crowned with crimson hibiscus while mixing in vibrant blooms across the thali.
        if (selection.flowerIds == listOf("original")) {
            val classic = listOf(
                MARIGOLD_ORANGE,
                MARIGOLD_ORANGE,
                MARIGOLD_YELLOW,
                MARIGOLD_ORANGE,
                MOGRA,
                MARIGOLD_YELLOW,
                MARIGOLD_ORANGE,
                MARIGOLD_YELLOW,
                MARIGOLD_YELLOW,
                HIBISCUS_RED
            )
            return List(slotCount) { idx -> classic[idx % classic.size] }
        }

        // Single-flower selection: feature the chosen bloom prominently (including the hero slot)
        // interspersed with complementary companion blossoms so no adjacent slots look repetitive.
        if (selected.size == 1 && palette.size >= 4) {
            val primary = palette[0]
            val c1 = palette[1]
            val c2 = palette[2]
            val c3 = palette[3]
            val pattern = listOf(c1, primary, c2, c3, c1, primary, primary, c2, c3, primary)
            return List(slotCount) { idx -> pattern[idx % pattern.size] }
        }

        // Multi-flower selection: distribute all varieties evenly across the crescent
        // and place the lead blossom (or crimson hibiscus when "original" is lead) on the hero slot.
        val hero = if (selection.flowerIds.firstOrNull() == "original" && HIBISCUS_RED in palette) {
            HIBISCUS_RED
        } else {
            palette.first()
        }
        val crescentPalette = if (palette.size > 3 && hero == HIBISCUS_RED) {
            palette.filterNot { it == HIBISCUS_RED } + HIBISCUS_RED
        } else {
            palette
        }
        return List(slotCount) { idx ->
            if (idx == slotCount - 1) hero else crescentPalette[idx % crescentPalette.size]
        }
    }
}

class ShrineCatalog(context:Context) {
    val categories:List<ShrineCategory>
    init {
        val array=JSONObject(context.assets.open("shrine/catalog.json").bufferedReader().use {it.readText()}).getJSONArray("categories")
        categories=(0 until array.length()).map {i -> val c=array.getJSONObject(i);val options=c.getJSONArray("options")
            ShrineCategory(c.getString("id"),c.getString("label_en"),c.getString("label_hi"),(0 until options.length()).map {j -> val o=options.getJSONObject(j)
                ShrineOption(o.getString("id"),o.getString("label_en"),o.getString("label_hi"),o.getString("path"),o.getString("kind"),o.getString("thumbnail"))
            })
        }
    }
    fun option(category:String,selection:ShrineSelection):ShrineOption {
        val c=categories.first {it.id==category}
        return c.options.firstOrNull {it.id==selection[category]} ?: c.options.first()
    }
    fun visibleOptions(
        category: ShrineCategory,
        activeOccasion: com.worship.nityamandir.engine.TempleOccasion? = null,
        currentSelection: ShrineSelection = ShrineSelection()
    ): List<ShrineOption> =
        if (category.id == "shrine") {
            category.options.filter {
                com.worship.nityamandir.engine.TempleOccasions.isShrineVisible(it.id, activeOccasion, currentSelection)
            }
        } else {
            category.options
        }
    fun flowerSpritePaths(selection:ShrineSelection):List<String> {
        val options=categories.first {it.id=="flowers"}.options
        return selection.flowerIds.flatMap {id ->
            if(id=="original") listOf(
                FlowerAssets.MARIGOLD_ORANGE,
                FlowerAssets.MARIGOLD_YELLOW,
                FlowerAssets.HIBISCUS_RED
            )
            else options.firstOrNull {it.id==id}?.let {listOf(it.thumbnail)} ?: emptyList()
        }.distinct()
    }
    fun plateFlowerSlots(
        selection: ShrineSelection,
        slotCount: Int = com.worship.nityamandir.engine.TempleSceneLayout.FLOWER_COUNT
    ): List<String> {
        val options = categories.first { it.id == "flowers" }.options
        return FlowerAssets.plateFlowerSlots(selection, slotCount) { id ->
            if (id == "original") listOf(
                FlowerAssets.MARIGOLD_ORANGE,
                FlowerAssets.MARIGOLD_YELLOW,
                FlowerAssets.HIBISCUS_RED
            ) else options.firstOrNull { it.id == id }?.let { listOf(it.thumbnail) } ?: emptyList()
        }
    }
    fun normalize(selection:ShrineSelection)=ShrineSelection(categories.associate {category ->
        category.id to if(category.id=="flowers") {
            selection.flowerIds.filter {id -> category.options.any {it.id==id}}.ifEmpty {listOf("original")}.joinToString(",")
        } else option(category.id,selection).id
    })
}
