package `in`.raahi.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class DigitalGloveboxStoreTest {

    @Test
    fun `computeExpiryStatus classifies valid, expiring soon, expired, and missing`() {
        val today = LocalDate.of(2026, 12, 19)

        assertEquals(DocExpiryStatus.MISSING to null, DigitalGloveboxStore.computeExpiryStatus("", 30, today))
        assertEquals(DocExpiryStatus.MISSING to null, DigitalGloveboxStore.computeExpiryStatus("bad-date", 30, today))
        assertEquals(DocExpiryStatus.EXPIRED to -5L, DigitalGloveboxStore.computeExpiryStatus("2026-12-14", 30, today))
        assertEquals(DocExpiryStatus.EXPIRING_SOON to 10L, DigitalGloveboxStore.computeExpiryStatus("2026-12-29", 30, today))
        assertEquals(DocExpiryStatus.VALID to 40L, DigitalGloveboxStore.computeExpiryStatus("2027-01-28", 30, today))
    }

    @Test
    fun `isValidIsoDate accepts blank or real ISO date only`() {
        assertTrue(DigitalGloveboxStore.isValidIsoDate(""))
        assertTrue(DigitalGloveboxStore.isValidIsoDate("2027-08-15"))
        assertFalse(DigitalGloveboxStore.isValidIsoDate("15-08-2027"))
        assertFalse(DigitalGloveboxStore.isValidIsoDate("2027-02-30"))
    }
}
