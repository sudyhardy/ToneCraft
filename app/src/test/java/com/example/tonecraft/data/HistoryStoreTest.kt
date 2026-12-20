package com.example.tonecraft.data

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class HistoryStoreTest {

    private lateinit var store: HistoryStore

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        context.getSharedPreferences(HistoryStore.PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()
        store = HistoryStore(context, maxItems = 3)
    }

    @Test
    fun newestFirstAndCap() {
        val a = sample("a")
        val b = sample("b")
        val c = sample("c")
        val d = sample("d")
        store.add(a)
        store.add(b)
        store.add(c)
        store.add(d)
        val all = store.getAll()
        assertEquals(3, all.size)
        assertEquals("d", all[0].id)
        assertEquals("c", all[1].id)
        assertEquals("b", all[2].id)
    }

    @Test
    fun deleteAndUndoRestore() {
        val a = sample("a")
        val b = sample("b")
        store.add(a)
        store.add(b)
        val removed = store.delete("b")
        assertEquals("b", removed?.id)
        assertEquals(1, store.size())
        assertNull(store.delete("missing"))

        store.restore(removed!!, 0)
        assertEquals("b", store.getAll()[0].id)
        assertEquals(2, store.size())
    }

    @Test
    fun encodeDecodeRoundTrip() {
        val item = sample("x")
        val json = HistoryStore.encodeList(listOf(item))
        val decoded = HistoryStore.decodeList(json)
        assertEquals(1, decoded.size)
        assertEquals(item, decoded[0])
        assertTrue(json.contains("rewrittenText"))
    }

    private fun sample(id: String) = RewriteResult(
        id = id,
        originalText = "original $id",
        rewrittenText = "rewritten $id",
        tone = Tone.FRIENDLY,
        lengthLevel = LengthLevel.BALANCED,
        createdAtMillis = 1_700_000_000_000L + id.hashCode()
    )
}
