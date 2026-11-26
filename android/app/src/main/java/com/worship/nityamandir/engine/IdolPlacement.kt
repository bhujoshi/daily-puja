package com.worship.nityamandir.engine

import com.worship.nityamandir.data.ShrineSelection
import kotlin.math.min

/** The same fitted image rectangle drives drawing, ritual effects and touch targets. */
class IdolPlacement(selection:ShrineSelection) {
    private val id=selection["idols"]
    val space=ShrineSpace.forId(selection["shrine"])
    // True visible aspect ratios after stripping alpha < 24 edge noise (AssetImageCache.trimmedIdol)
    private val aspect=when(id) {
        "ganesh_hanuman" -> 927f/799f
        "original" -> 923f/841f
        "radha_krishna" -> 850f/1034f
        "shiva" -> 675f/883f
        "lakshmi" -> 726f/908f
        "durga" -> 859f/1020f
        "ram_darbar" -> 879f/987f
        "hanuman" -> 608f/821f
        "shanidev" -> 687f/893f
        else -> 879f/987f
    }
    private val maxWidth=if(selection.deityCount==1) min(space.singleIdolWidth,space.idolWidth) else space.idolWidth
    private val maxHeight=min(space.idolHeight,space.altarY-space.bellCeilingY)
    val width=min(maxWidth,maxHeight*aspect)
    val height=width/aspect
    val bottom=space.altarY
    val left=.5f-width/2
    val top=bottom-height
    private fun map(point:TemplePoint)=TemplePoint(left+point.x*width,top+point.y*height)
    // Landmarks measured on each alpha>=24 cropped idol (sitting deities keep compact foot-level aasans; standing deities rest directly on the temple surface).
    private val foreheads=when(id) {
        "original" -> listOf(TemplePoint(.304f,.234f),TemplePoint(.715f,.246f))
        "ganesh_hanuman" -> listOf(TemplePoint(.268f,.256f),TemplePoint(.768f,.241f))
        "radha_krishna" -> listOf(TemplePoint(.342f,.248f),TemplePoint(.660f,.214f))
        "shiva" -> listOf(TemplePoint(.488f,.233f))
        "lakshmi" -> listOf(TemplePoint(.500f,.233f))
        "durga" -> listOf(TemplePoint(.504f,.210f))
        "ram_darbar" -> listOf(TemplePoint(.505f,.210f))
        "hanuman" -> listOf(TemplePoint(.502f,.253f))
        "shanidev" -> listOf(TemplePoint(.504f,.225f))
        else -> listOf(TemplePoint(.505f,.210f))
    }
    val heads=foreheads.map(::map)
    val crowns=foreheads.mapIndexed {index,p -> map(p.copy(y=when(id) {
        "original" -> if(index==0) .030f else .074f
        "ganesh_hanuman" -> if(index==0) .033f else .045f
        "radha_krishna" -> if(index==0) .140f else .042f
        "shiva" -> .031f
        "lakshmi" -> .030f
        "durga" -> .026f
        "ram_darbar" -> .026f
        "hanuman" -> .033f
        "shanidev" -> .031f
        else -> .026f
    }))}
    fun bathSource(deity:Int)=crowns[deity].let {TemplePoint(it.x,it.y-.080f)}
    fun aartiPosition(progress:Float):TemplePoint {
        val base=TempleSceneLayout.aartiPosition(progress)
        val shift=(top+height*.60f)-.58f
        return base.copy(y=base.y+shift*TempleSceneLayout.pickup(progress))
    }
    val prasadFloor = TemplePoint(
        .50f,
        space.lamp.y
    )
    fun prasadPosition(progress:Float):TemplePoint {
        val base=TempleSceneLayout.prasadPosition(progress)
        val p=progress.coerceIn(0f,1f)
        val rise=(p/.22f).coerceIn(0f,1f)
        val settle=((p-.78f)/.22f).coerceIn(0f,1f)
        val altarShift=top+height*.60f-.56f
        val targetX=base.x+(prasadFloor.x-TempleSceneLayout.prasadFloor.x)*settle
        val targetY=base.y+altarShift*rise*(1-settle)+(prasadFloor.y-TempleSceneLayout.prasadFloor.y)*settle
        return TemplePoint(targetX,targetY)
    }
    fun offering(deity:Int,count:Int):TemplePoint {
        val base=TempleSceneLayout.offeredFlower(deity,count)
        val oldCenter=if(deity==0) .395f else .615f
        val slot=count%TempleSceneLayout.OFFERED_FLOWER_SLOTS
        val spread=if(slot!=0 && heads.size==2 && heads[1].x-heads[0].x<.15f) {
            if(deity==0) -.045f else .045f
        } else 0f
        return TemplePoint(base.x-oldCenter+heads[deity].x+spread,bottom+.008f+(base.y-.685f))
    }
}
