package com.example.dj_ms

import com.example.dj_ms.manager.HighDemandPredictionModel
import com.example.dj_ms.manager.PopularBeverageAnalyzer
import com.example.dj_ms.model.BarItem
import com.example.dj_ms.model.BarOrderLog
import com.example.dj_ms.model.BeverageSpotlightSource
import com.example.dj_ms.model.GuestLanguage
import com.example.dj_ms.model.PartyPhase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PopularBeverageAnalyzerTest {

    private val predictionModel = HighDemandPredictionModel()
    private val analyzer = PopularBeverageAnalyzer(predictionModel)

    @Test
    fun highDemandModelPicksMostAbundantHostStashInFridge() {
        val fridge = listOf(
            BarItem(id = "1", name = "Pepsi Max", stockCount = 4),
            BarItem(id = "2", name = "Tuborg Grøn", stockCount = 24),
            BarItem(id = "3", name = "Shots", stockCount = 0) // Sold out!
        )

        val pick = predictionModel.predictBestFridgePick(
            barItems = fridge,
            barOrders = emptyList(),
            partyPhase = PartyPhase.PARTY_LIVE
        )

        assertNotNull(pick)
        assertEquals("Tuborg Grøn", pick!!.displayTitle)
        assertEquals(BeverageSpotlightSource.HIGH_DEMAND_HOST_STASH, pick.source)
        assertTrue("Duration should be within 3..60 mins", pick.suggestedDurationMinutes in 3..60)
    }

    @Test
    fun highDemandModelHighlightsGenerousGuestContribution() {
        val fridge = listOf(
            BarItem(id = "1", name = "Cola", stockCount = 10),
            BarItem(id = "2", name = "Somersby Cider (fra Sofie)", stockCount = 10)
        )

        val pick = predictionModel.predictBestFridgePick(
            barItems = fridge,
            barOrders = emptyList(),
            partyPhase = PartyPhase.PARTY_LIVE
        )

        assertNotNull(pick)
        assertEquals("Somersby Cider", pick!!.displayTitle)
        assertEquals("Sofie", pick.contributorName)
        assertEquals(BeverageSpotlightSource.HIGH_DEMAND_GUEST_CONTRIBUTION, pick.source)
    }

    @Test
    fun popularBeverageMilestoneTriggersAndTracksTakers() {
        val now = 1_700_000_000_000L
        val fridge = listOf(
            BarItem(id = "coca", name = "Coca Cola", stockCount = 8),
            BarItem(id = "beer", name = "Pilsner", stockCount = 12)
        )
        val orders = listOf(
            BarOrderLog(id = "o1", timestampMs = now - 60_000L, guestName = "Emil", itemName = "Coca Cola", quantity = 1),
            BarOrderLog(id = "o2", timestampMs = now - 30_000L, guestName = "Sofie", itemName = "Coca Cola", quantity = 1),
            BarOrderLog(id = "o3", timestampMs = now - 5_000L, guestName = "Maja", itemName = "Coca Cola", quantity = 1)
        )

        val result = analyzer.evaluate(
            barItems = fridge,
            barOrders = orders,
            currentSpotlight = null,
            lastMilestoneCountsByItem = emptyMap(),
            partyPhase = PartyPhase.PARTY_LIVE,
            nowMs = now
        )

        assertNotNull("Expected popularity milestone to trigger", result.newlyTriggeredSpotlight)
        val spotlight = result.newlyTriggeredSpotlight!!
        assertEquals("Coca Cola", spotlight.itemName)
        assertEquals(3, spotlight.totalTaken)
        assertEquals(listOf("Emil", "Sofie", "Maja"), spotlight.topTakers)
        assertTrue(spotlight.durationMinutes in 3..60)
        assertTrue("Expected positive limited toast batch", spotlight.limitedOfferAmount in 1..8)

        val calloutEn = analyzer.buildSpeakerCalloutText(spotlight, GuestLanguage.ENGLISH)
        assertTrue(calloutEn.contains("Partygoers! You seem to love Coca Cola, let there be toasts with"))
        assertTrue(calloutEn.contains("ATTENTION PARTYPEEPS!"))
        assertTrue(calloutEn.contains("reserve this from the tablet"))

        val calloutDa = analyzer.buildSpeakerCalloutText(spotlight, GuestLanguage.DANISH)
        assertTrue(calloutDa.contains("Festgæster! I ser ud til at elske Coca Cola"))
        assertTrue(calloutDa.contains("lad os skåle med"))
    }

    @Test
    fun lowStashShrinksWindowAndZeroStockExpiresSpotlight() {
        val now = 1_700_000_000_000L
        val shortWindow = predictionModel.computeDynamicDurationMinutes(
            remainingStock = 2,
            recentDemandCount = 3,
            totalTaken = 5
        )
        val longWindow = predictionModel.computeDynamicDurationMinutes(
            remainingStock = 24,
            recentDemandCount = 0,
            totalTaken = 0
        )
        assertTrue("Low stash should have shorter window ($shortWindow < $longWindow)", shortWindow < longWindow)
        assertTrue(shortWindow in 3..10)
        assertTrue(longWindow in 40..60)

        val active = analyzer.createSpotlightFromPrediction(
            prediction = predictionModel.predictBestFridgePick(
                barItems = listOf(BarItem(id = "b1", name = "Fanta", stockCount = 2)),
                barOrders = emptyList(),
                nowMs = now
            )!!,
            barOrders = emptyList(),
            nowMs = now
        )

        // When stash hits 0, spotlight must expire immediately
        val afterSoldOut = analyzer.evaluate(
            barItems = listOf(BarItem(id = "b1", name = "Fanta", stockCount = 0)),
            barOrders = emptyList(),
            currentSpotlight = active,
            lastMilestoneCountsByItem = emptyMap(),
            nowMs = now + 30_000L
        )
        assertNull("Sold-out spotlight must expire immediately", afterSoldOut.snapshot.activeSpotlight)
    }
}
