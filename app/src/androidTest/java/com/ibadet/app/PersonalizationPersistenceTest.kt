package com.ibadet.app

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PersonalizationPersistenceTest {
    @Test fun countersAreIndependentPerSectionAndCanBeEditedAndRemoved() {
        val context=InstrumentationRegistry.getInstrumentation().targetContext
        val scope1="Vakit: SEHER"
        val scope2="Namazlarım"
        val a=PersonalizationStore.add(context,scope1,"Test sayaç A",10)
        val b=PersonalizationStore.add(context,scope2,"Test sayaç B",5,2)
        try {
            PersonalizationStore.adjust(context,a.id,3)
            PersonalizationStore.edit(context,a.id,"Yeni ad",20,4)
            assertEquals(4,PersonalizationStore.counters(context).first { it.id==a.id }.value)
            assertEquals("Yeni ad",PersonalizationStore.counters(context).first { it.id==a.id }.name)
            assertEquals(20,PersonalizationStore.counters(context).first { it.id==a.id }.target)
            assertEquals(2,PersonalizationStore.counters(context).first { it.id==b.id }.value)
            PersonalizationStore.adjust(context,b.id,-50)
            assertEquals(0,PersonalizationStore.counters(context).first { it.id==b.id }.value)
            PersonalizationStore.remove(context,a.id)
            assertFalse(PersonalizationStore.counters(context).any { it.id==a.id })
            assertTrue(PersonalizationStore.counters(context).any { it.id==b.id })
        } finally { PersonalizationStore.remove(context,a.id);PersonalizationStore.remove(context,b.id) }
    }

    @Test fun displayNamesDoNotChangeStableSectionKeys() {
        val context=InstrumentationRegistry.getInstrumentation().targetContext
        val key="Namazlarım"
        val prior=PersonalizationStore.label(context,key)
        try {
            PersonalizationStore.saveLabel(context,key,"Özel Namazlarım")
            assertEquals("Özel Namazlarım",PersonalizationStore.label(context,key))
            assertTrue(key in PersonalizationStore.counterScopes)
            assertFalse("Özel Namazlarım" in PersonalizationStore.counterScopes)
            PersonalizationStore.saveLabel(context,key,"")
            assertEquals(key,PersonalizationStore.label(context,key))
        } finally { PersonalizationStore.saveLabel(context,key,if(prior==key) "" else prior) }
    }
}
