package com.ibadet.app

import org.junit.Assert.*
import org.junit.Test

class WorshipProgressTest {
    @Test fun turkeyCuzCountsAndOutOfOrderCompletion() {
        val all=(1..30).flatMap { HatimProgress.pages(true,it).toList() }
        assertEquals((1..600).toList(),all)
        assertTrue((1..30).all { HatimProgress.pages(true,it).count()==20 })
        val last=HatimProgress.pages(true,30).toSet()
        assertEquals(listOf(30),HatimProgress.completedJuz(true,last))
        assertFalse(HatimProgress.complete(true,last))
        assertFalse(HatimProgress.complete(true,(1..599).toSet()))
        assertTrue(HatimProgress.complete(true,all.toSet()))
    }
    @Test fun oldPageRecordsStillCoverAll604Pages() {
        val all=(1..30).flatMap{HatimProgress.pages(false,it).toList()}
        assertEquals((1..604).toList(),all)
        assertEquals(21,HatimProgress.pages(false,1).count())
        assertTrue(HatimProgress.complete(false,all.toSet()))
    }
    @Test fun requestedLabelsAreCorrect() {
        assertEquals("NAMAZLARIM",WorshipGoals.noun("Namazlarım"))
        assertEquals("ZİKİRLERİM",WorshipGoals.noun("Zikirlerim"))
        assertEquals("HATİMLERİM",WorshipGoals.noun("Hatimlerim"))
    }
}
