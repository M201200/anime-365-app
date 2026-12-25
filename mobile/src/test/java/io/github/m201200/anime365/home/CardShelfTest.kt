package io.github.m201200.anime365.home

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Test

class CardShelfTest {
    @Test
    fun nextCardIsCutOffAtTheEdge() {
        assertVisibleCards(3.3f, shelfWidth = 344.dp, minWidth = 88.dp)
        assertVisibleCards(3.3f, shelfWidth = 395.dp, minWidth = 88.dp)
        assertVisibleCards(4.3f, shelfWidth = 704.dp, minWidth = 140.dp)
        assertVisibleCards(1.3f, shelfWidth = 200.dp, minWidth = 140.dp)
        assertVisibleCards(1.1f, shelfWidth = 368.dp, minWidth = 300.dp, nextCardShare = 0.1f)
        assertVisibleCards(3.1f, shelfWidth = 1184.dp, minWidth = 300.dp, nextCardShare = 0.1f)
    }

    private fun assertVisibleCards(expected: Float, shelfWidth: Dp, minWidth: Dp, nextCardShare: Float = 0.3f) {
        val cardWidth = shelfCardWidth(shelfWidth, minWidth, nextCardShare)
        val wholeCards = expected.toInt()
        val nextCardStart = sectionPadding + (cardWidth + cardSpacing) * wholeCards
        assertEquals(expected, wholeCards + (shelfWidth - nextCardStart) / cardWidth, 0.01f)
    }
}
