package com.worship.nityamandir

import com.worship.nityamandir.data.FlowerAssets
import com.worship.nityamandir.data.ShrineSelection
import com.worship.nityamandir.engine.DailyTemples
import com.worship.nityamandir.engine.IdolPlacement
import com.worship.nityamandir.engine.OfferedFlowerStorage
import com.worship.nityamandir.engine.TempleOccasions
import com.worship.nityamandir.engine.TemplePoint
import com.worship.nityamandir.engine.TempleSceneLayout
import com.worship.nityamandir.engine.FlowerOffering
import org.junit.Assert.*
import org.junit.Test
import java.io.File

class ShrineSelectionTest {
    @Test fun unlockingSelectsItemsWithoutRemovingChosenFlowers() {
        val selected=ShrineSelection(mapOf("flowers" to "rose,orchid"))
        assertEquals(listOf("rose","orchid"),selected.selectItem("flowers","rose").flowerIds)
        assertEquals(listOf("rose","orchid","azalea"),selected.selectItem("flowers","azalea").flowerIds)
        assertEquals("marble",selected.selectItem("shrine","marble")["shrine"])
        assertEquals(selected.flowerIds,selected.selectItem("shrine","marble").flowerIds)
    }
    @Test fun allFlowerVarietiesCanBeSelectedAndRestored() {
        val ids=listOf("original","orchid","rose","azalea","bouquet")
        val selection=ids.drop(1).fold(ShrineSelection()) {s,id -> s.toggleFlower(id)}
        assertEquals(ids,ShrineSelection(selection.values).flowerIds)
        assertEquals(ids-"rose",selection.toggleFlower("rose").flowerIds)
        assertEquals(listOf("original"),ShrineSelection().toggleFlower("original").flowerIds)
        assertEquals(listOf("rose"),ShrineSelection(mapOf("flowers" to "rose")).flowerIds)
    }
    @Test fun effectsAndOfferingsFollowEveryIdolAndAltar() {
        val standardShrines=listOf("original","marble","diwali","ivory","carved","swarna")
        val bigIdolShrines=listOf("divya_darshan","kamal_peeth","swarna_peeth")
        for(shrine in standardShrines + bigIdolShrines) {
            for(idol in listOf("original","ganesh_hanuman","radha_krishna","shiva","lakshmi","durga","ram_darbar","hanuman","shanidev")) {
                val selection=ShrineSelection(mapOf("shrine" to shrine,"idols" to idol))
                val baseline=IdolPlacement(ShrineSelection(mapOf("shrine" to "marble","idols" to idol)))
                val placement=IdolPlacement(selection)
                assertEquals(selection.deityCount,placement.heads.size)
                if (shrine in standardShrines) {
                    assertTrue("Standard arched shrine $shrine should display a garland", placement.space.showGarland)
                    assertEquals(baseline.left,placement.left,.0001f)
                    assertEquals(baseline.top,placement.top,.0001f)
                    assertEquals(baseline.width,placement.width,.0001f)
                    assertEquals(baseline.height,placement.height,.0001f)
                    assertEquals(baseline.space.lamp,placement.space.lamp)
                } else {
                    assertFalse("Big-idol shrine $shrine should omit the garland", placement.space.showGarland)
                    assertTrue("Big-idol shrine $shrine/$idol should be significantly wider than standard",
                        placement.width > baseline.width * 1.35f)
                    assertTrue("Big-idol shrine $shrine/$idol should be significantly taller than standard",
                        placement.height > baseline.height * 1.35f)
                }
                assertEquals(TempleSceneLayout.aartiRest,placement.aartiPosition(0f))
                assertEquals(TempleSceneLayout.aartiRest,placement.aartiPosition(1f))
                assertEquals(TempleSceneLayout.prasadRest,placement.prasadPosition(0f))
                assertEquals(placement.prasadFloor.y,placement.prasadPosition(1f).y,.0001f)
                assertEquals(placement.space.lamp.y,placement.prasadFloor.y,.0001f)
                assertEquals(.50f,placement.prasadFloor.x,.0001f)
                assertTrue(placement.prasadFloor.y>placement.space.floorY)
                assertTrue(TempleSceneLayout.incense.y>placement.space.floorY)
                assertTrue(TempleSceneLayout.incense.x<placement.left || TempleSceneLayout.incense.y>placement.bottom)
                // Algorithmic constraint: every idol's crown stays below the upper arch hanging bells
                assertTrue("Idol top (${placement.top}) must be >= bellCeilingY (${placement.space.bellCeilingY}) for $shrine/$idol",
                    placement.top >= placement.space.bellCeilingY - .0001f)
                // Algorithmic constraint: Bell and Incense stand never overlap horizontally
                val bellRight = TempleSceneLayout.bell.x + TempleSceneLayout.BELL_DISPLAY_WIDTH / 2f
                val incenseLeft = placement.space.incense.x - TempleSceneLayout.INCENSE_WIDTH / 2f
                assertTrue("Bell right ($bellRight) must be < Incense left ($incenseLeft)", bellRight < incenseLeft)
                placement.heads.forEachIndexed {i,head ->
                    assertTrue(head.x in placement.left..(placement.left+placement.width))
                    assertTrue(head.y in placement.top..placement.bottom)
                    assertEquals(head.x,placement.offering(i,0).x,.0001f)
                    assertTrue(placement.crowns[i].y < head.y)
                    assertTrue(placement.bathSource(i).y < placement.crowns[i].y)
                    assertEquals(placement.crowns[i].x,placement.bathSource(i).x,.0001f)
                    assertTrue(placement.space.lamp.y > placement.bottom)
                    assertTrue(
                        "Main diya stand right edge must stay comfortably inside visible screen",
                        placement.space.lamp.x + TempleSceneLayout.STANDING_LAMP_WIDTH / 2f < .78f
                    )
                    // Dhoop, Lota, and Main Diya share a harmonized floor baseline and consistent spacing
                    assertEquals(placement.space.incense.y, TempleSceneLayout.waterLota.y, .0001f)
                    assertEquals(placement.space.lamp.y, TempleSceneLayout.waterLota.y, .0001f)
                    val dhoopToLota = TempleSceneLayout.waterLota.x - placement.space.incense.x
                    val lotaToDiya = placement.space.lamp.x - TempleSceneLayout.waterLota.x
                    assertEquals(
                        "Dhoop, lota, and diya must be evenly spaced in harmony",
                        dhoopToLota,
                        lotaToDiya,
                        .001f
                    )
                    assertEquals(placement.bottom+.008f,placement.offering(i,0).y,.0001f)
                }
            }
        }
    }

    @Test fun ritualItemsPreserveScalesAndConsistentBoundsAcrossLayouts() {
        assertEquals(1.15f, TempleSceneLayout.CONCH_SCALE, 0.0001f)
        assertEquals(.26f * 1.15f, TempleSceneLayout.CONCH_SIZE, 0.0001f)
        assertEquals(.16f * 1.15f, TempleSceneLayout.CONCH_WIDTH, 0.0001f)
        assertEquals(.20f * 1.15f, TempleSceneLayout.CONCH_HEIGHT, 0.0001f)

        assertEquals(1.25f, TempleSceneLayout.AARTI_SCALE, 0.0001f)
        assertEquals(.15f * 1.25f, TempleSceneLayout.AARTI_WIDTH, 0.0001f)
        assertEquals(.135f * 1.25f, TempleSceneLayout.AARTI_HEIGHT, 0.0001f)

        assertEquals(.22f, TempleSceneLayout.bell.x, 0.0001f)
        assertEquals(.93f, TempleSceneLayout.bell.y, 0.0001f)
        assertEquals(.625f, TempleSceneLayout.conch.x, 0.0001f)
        assertEquals(1.125f, TempleSceneLayout.conch.y, 0.0001f)
        assertEquals(.50f, TempleSceneLayout.prasadFloor.x, 0.0001f)
        assertEquals(.88f, TempleSceneLayout.prasadFloor.y, 0.0001f)
        assertEquals(.155f, TempleSceneLayout.PRASAD_SIZE, 0.0001f)

        // Verify bell and main diya stand stay fully inside viewport even on an ultra-tall 21:9 display
        val tallViewport = com.worship.nityamandir.engine.TempleViewport(1080f, 2520f)
        val bellPixel = tallViewport.pixel(TempleSceneLayout.bell)
        val bellRadiusPixels = tallViewport.imageWidth * TempleSceneLayout.bellHalfWidth
        assertTrue("Bell left edge must be inside screen", bellPixel.x - bellRadiusPixels > 0f)
        val lampPoint = com.worship.nityamandir.engine.ShrineSpace.forId("divya_darshan").lamp
        val lampPixel = tallViewport.pixel(lampPoint)
        val lampHalfPixels = tallViewport.imageWidth * TempleSceneLayout.STANDING_LAMP_WIDTH / 2f
        assertTrue("Main diya stand right edge must stay inside 21:9 screen", lampPixel.x + lampHalfPixels < tallViewport.width - 24f)

        // Verify phone viewports keep headroom above the shrine and balanced floor margin below the thali
        val phoneViewport = com.worship.nityamandir.engine.TempleViewport(1080f, 2400f)
        assertTrue("Top headroom must exist above shrine", phoneViewport.top >= phoneViewport.height * 0.06f)
        val thaliBottom = phoneViewport.top + phoneViewport.imageWidth * com.worship.nityamandir.engine.TempleViewport.PLATE_BOTTOM_FACTOR
        assertTrue("Thali must stay clear of the bottom edge", thaliBottom <= phoneViewport.height - 80f)
        val platePixel = phoneViewport.pixel(TempleSceneLayout.plate)
        val roundTrip = phoneViewport.point(platePixel.x, platePixel.y)
        assertEquals(TempleSceneLayout.plate.x, roundTrip.x, 0.0001f)
        assertEquals(TempleSceneLayout.plate.y, roundTrip.y, 0.0001f)
    }

    @Test fun plateAlwaysDisplaysMixOfFlowersAndEveryFlowerHasRealWeatheredAsset() {
        val singleChoices = listOf("original", "rose", "orchid", "azalea", "bouquet", "mogra_flower")
        for (id in singleChoices) {
            val selection = ShrineSelection(mapOf("flowers" to id))
            val slots = FlowerAssets.plateFlowerSlots(selection, TempleSceneLayout.FLOWER_COUNT)
            assertEquals(TempleSceneLayout.FLOWER_COUNT, slots.size)
            assertTrue("Selection '$id' must show a mix of >= 3 flowers on the plate, got $slots", slots.distinct().size >= 3)
            val expectedPrimary = FlowerAssets.spritePathsForOptionId(id).first()
            assertTrue("Selection '$id' must still include its chosen flower on the plate", expectedPrimary in slots)
        }

        // Every weekday temple and festival occasion preset must also produce a rich multi-flower mix.
        for (temple in DailyTemples.all) {
            val slots = FlowerAssets.plateFlowerSlots(temple.presetSelection, TempleSceneLayout.FLOWER_COUNT)
            assertTrue("Daily temple ${temple.id} must have a mix of >= 3 flowers on plate", slots.distinct().size >= 3)
        }
        for (occasion in TempleOccasions.all) {
            val slots = FlowerAssets.plateFlowerSlots(occasion.presetSelection, TempleSceneLayout.FLOWER_COUNT)
            assertTrue("Occasion ${occasion.id} must have a mix of >= 3 flowers on plate", slots.distinct().size >= 3)
        }

        // Every bundled fresh flower must have a corresponding bundled real weathered flower asset.
        val assetsRoot = listOf(File("src/main/assets"), File("android/app/src/main/assets")).first { it.isDirectory }
        for (freshPath in FlowerAssets.ALL_FRESH) {
            val freshFile = File(assetsRoot, freshPath)
            assertTrue("Missing fresh flower asset: $freshPath", freshFile.isFile)
            val weatheredPath = FlowerAssets.weatheredPath(freshPath)
            val weatheredFile = File(assetsRoot, weatheredPath)
            assertTrue("Missing real weathered flower asset: $weatheredPath", weatheredFile.isFile)
            assertTrue("Weathered flower asset must be non-empty: $weatheredPath", weatheredFile.length() > 1000L)
        }

        // OfferedFlowerStorage round-trips both flowerPath-aware and legacy 5-field entries.
        val offerings = listOf(
            FlowerOffering(0, 0, TemplePoint(0.4f, 0.7f), 45f, FlowerAssets.ROSE),
            FlowerOffering(9, 1, TemplePoint(0.6f, 0.7f), 120f, FlowerAssets.HIBISCUS_RED)
        )
        val decoded = OfferedFlowerStorage.decode(OfferedFlowerStorage.encode(offerings), deityCount = 2)
        assertEquals(2, decoded.size)
        assertEquals(FlowerAssets.ROSE, decoded[0].flowerPath)
        assertEquals(FlowerAssets.HIBISCUS_RED, decoded[1].flowerPath)
        val legacyDecoded = OfferedFlowerStorage.decode("2,0,0.4,0.7,90.0", deityCount = 2)
        assertEquals(1, legacyDecoded.size)
        assertNull(legacyDecoded[0].flowerPath)
    }
}
