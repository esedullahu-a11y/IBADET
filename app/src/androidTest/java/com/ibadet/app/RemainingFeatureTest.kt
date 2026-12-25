package com.ibadet.app

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RemainingFeatureTest {
    @Test fun everyPrayerNameCanBeEditedAndRestoredIndependently() {
        val context=InstrumentationRegistry.getInstrumentation().targetContext
        val keys=PrayerCardThemes.displayOrder
        val old=keys.associateWith { PrayerCardNames.load(context,it) }
        try {
            keys.forEachIndexed { index,key -> PrayerCardNames.save(context,key,"Deneme "+index) }
            keys.forEachIndexed { index,key ->
                assertEquals("DENEME "+index,PrayerCardNames.load(context,key))
                assertEquals("DENEME "+index,PrayerCardNames.all(context)[key])
            }
            PrayerCardNames.save(context,keys.first(),"")
            assertNull(PrayerCardNames.load(context,keys.first()))
            assertEquals("DENEME 1",PrayerCardNames.load(context,keys[1]))
        } finally { old.forEach { (key,value) -> PrayerCardNames.save(context,key,value.orEmpty()) } }
    }

    @Test fun everyAnnualPageHasThirtyDistinctConsecutiveNumbers() {
        for(page in 0..12) {
            val numbers=dhikrYearNumbers(page).toList()
            assertEquals(30,numbers.size)
            assertEquals(page*30+1,numbers.first())
            assertEquals((page+1)*30,numbers.last())
            assertEquals(30,numbers.toSet().size)
        }
    }
}
