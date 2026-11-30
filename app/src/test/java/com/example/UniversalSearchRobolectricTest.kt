package com.example

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.example.data.repository.OfflineContentRepository
import com.example.search.MatchType
import com.example.search.SearchCategory
import com.example.search.UniversalSearchRepository
import com.example.ui.viewmodel.MainViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class UniversalSearchRobolectricTest {

    private fun createRepo(): Pair<Application, UniversalSearchRepository> {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val contentRepo = OfflineContentRepository(app)
        return app to UniversalSearchRepository(app, contentRepo = contentRepo)
    }

    @Test
    fun `shahadat and typo variants return fast multi-category results with zero timeout`() = runTest {
        val (_, searchRepo) = createRepo()
        val count = searchRepo.ensureIndexBuilt()
        assertTrue("Expected > 6500 indexed documents, got $count", count > 6500)

        val variants = listOf("shahadat", "shadat", "shehadat", "shahaadat", "شہادت")
        for (q in variants) {
            val t0 = System.currentTimeMillis()
            val resp = searchRepo.search(q)
            val wallMs = System.currentTimeMillis() - t0
            println("SEARCH_TEST query='$q' results=${resp.results.size} elapsedMs=${resp.elapsedMs} wallMs=$wallMs cats=${resp.categoryCounts}")

            assertNull("Unexpected error for '$q': ${resp.errorMessage}", resp.errorMessage)
            assertTrue("Expected non-empty results for '$q'", resp.results.isNotEmpty())
            assertTrue("Expected Quran results for '$q'", resp.results.any { it.category == SearchCategory.QURAN_AYAT })
            assertTrue(
                "Expected Dua or Ziyarat results for '$q'",
                resp.results.any { it.category == SearchCategory.DUAS || it.category == SearchCategory.ZIARAT }
            )
            assertTrue(
                "Expected Masumeen or Karbala or Namaz/Amaal results for '$q'",
                resp.results.any {
                    it.category == SearchCategory.MASUMEEN ||
                        it.category == SearchCategory.SHUHADA_KARBALA ||
                        it.category == SearchCategory.NAMAZ ||
                        it.category == SearchCategory.AMAAL
                }
            )
            assertTrue("Search took too long ($wallMs ms) for '$q'", wallMs < 1500L)
            assertTrue(resp.results.all { it.referenceLabel.isNotBlank() && it.matchedTerms.isNotEmpty() })
        }
    }

    @Test
    fun `sbr sabar sabr patience queries find quran duas ziyarat namaz and hadith`() = runTest {
        val (_, searchRepo) = createRepo()
        searchRepo.ensureIndexBuilt()

        val patienceQueries = listOf("sbr", "sabar", "sabr", "صبر", "patience")
        for (q in patienceQueries) {
            val resp = searchRepo.search(q)
            println("PATIENCE_TEST query='$q' results=${resp.results.size} elapsedMs=${resp.elapsedMs} cats=${resp.categoryCounts}")

            assertNull("Unexpected error for '$q': ${resp.errorMessage}", resp.errorMessage)
            assertTrue("Expected >= 10 results for '$q', got ${resp.results.size}", resp.results.size >= 10)
            assertTrue("Expected Quran Ayat results for '$q'", resp.results.any { it.category == SearchCategory.QURAN_AYAT })
            assertTrue(
                "Expected Dua or Ziyarat results for '$q'",
                resp.results.any { it.category == SearchCategory.DUAS || it.category == SearchCategory.ZIARAT }
            )
            val quranHit = resp.results.first { it.category == SearchCategory.QURAN_AYAT }
            assertTrue("Expected Arabic text on Quran hit for '$q'", quranHit.arabicText.isNotBlank())
            assertTrue("Expected Urdu or English translation on Quran hit for '$q'", quranHit.urduTranslation.isNotBlank() || quranHit.englishTranslation.isNotBlank())
        }
    }

    @Test
    fun `all 15 core multilingual queries return non-empty accurate offline results`() = runTest {
        val (_, searchRepo) = createRepo()
        searchRepo.ensureIndexBuilt()

        val queries = listOf(
            "gham", "غم", "sadness", "sorrow", "حزن",
            "pareshani", "پریشانی", "sabr", "صبر", "rizq",
            "رزق", "karbala", "کربلا", "dua", "دعا"
        )
        for (q in queries) {
            val resp = searchRepo.search(q)
            println("CORE15_TEST query='$q' results=${resp.results.size} elapsedMs=${resp.elapsedMs} cats=${resp.categoryCounts}")
            assertNull("Error on '$q': ${resp.errorMessage}", resp.errorMessage)
            assertTrue("Expected non-empty results for '$q'", resp.results.isNotEmpty())
            assertEquals("Duplicate docKeys in results for '$q'", resp.results.size, resp.results.map { it.docKey }.distinct().size)
        }
    }

    @Test
    fun `misspelled partial mixed-script and diacritic-variant arabic queries succeed`() = runTest {
        val (_, searchRepo) = createRepo()
        searchRepo.ensureIndexBuilt()

        val typoQueries = listOf(
            "kumeil", "tawasul", "shahaadat", "preshani",
            "rizaq", "sabar", "sbr", "husain", "magfirat"
        )
        for (q in typoQueries) {
            val resp = searchRepo.search(q)
            println("TYPO_TEST query='$q' results=${resp.results.size} elapsedMs=${resp.elapsedMs}")
            assertNull(resp.errorMessage)
            assertTrue("Expected typo-tolerant results for '$q'", resp.results.isNotEmpty())
        }

        val partialQueries = listOf("kumay", "tawass", "ashur", "masoom", "shahad")
        for (q in partialQueries) {
            val resp = searchRepo.search(q)
            println("PARTIAL_TEST query='$q' results=${resp.results.size} elapsedMs=${resp.elapsedMs}")
            assertNull(resp.errorMessage)
            assertTrue("Expected partial match results for '$q'", resp.results.isNotEmpty())
        }

        val mixedQueries = listOf("dua for غم", "امام حسین karbala", "sabr aur صبر")
        for (q in mixedQueries) {
            val resp = searchRepo.search(q)
            println("MIXED_TEST query='$q' results=${resp.results.size} elapsedMs=${resp.elapsedMs}")
            assertNull(resp.errorMessage)
            assertTrue("Expected mixed-script results for '$q'", resp.results.isNotEmpty())
        }

        val arabicDiacriticPairs = listOf(
            "ٱلصَّبْرِ" to "الصبر",
            "تَحْزَنْ" to "تحزن",
            "الشُّهَدَاء" to "شهدا"
        )
        for ((withTashkeel, plain) in arabicDiacriticPairs) {
            val r1 = searchRepo.search(withTashkeel)
            val r2 = searchRepo.search(plain)
            println("ARABIC_TEST '$withTashkeel'=${r1.results.size} '$plain'=${r2.results.size}")
            assertNull(r1.errorMessage)
            assertNull(r2.errorMessage)
            assertTrue("Expected results for diacritic Arabic '$withTashkeel'", r1.results.isNotEmpty())
            assertTrue("Expected results for plain Arabic '$plain'", r2.results.isNotEmpty())
        }

        val multiWordQueries = listOf("gham aur pareshani", "dua for sadness and grief")
        for (q in multiWordQueries) {
            val resp = searchRepo.search(q)
            println("MULTI_WORD_TEST query='$q' results=${resp.results.size} elapsedMs=${resp.elapsedMs}")
            assertNull(resp.errorMessage)
            assertTrue("Expected results for multi-word query '$q'", resp.results.isNotEmpty())
        }
    }

    @Test
    fun `empty queries and ranking order behave deterministically`() = runTest {
        val (_, searchRepo) = createRepo()
        searchRepo.ensureIndexBuilt()

        val emptyResp = searchRepo.search("")
        assertNull(emptyResp.errorMessage)
        assertTrue(emptyResp.results.isEmpty())

        val blankResp = searchRepo.search("   ")
        assertNull(blankResp.errorMessage)
        assertTrue(blankResp.results.isEmpty())

        val refResp = searchRepo.search("2:255")
        assertTrue(refResp.results.isNotEmpty())
        assertEquals(MatchType.QURAN_REFERENCE, refResp.results.first().matchType)

        // Verify relevance descending order
        val kumaylResp = searchRepo.search("Dua Kumayl")
        assertTrue(kumaylResp.results.isNotEmpty())
        assertEquals(MatchType.EXACT_PHRASE, kumaylResp.results.first().matchType)
        val scores = kumaylResp.results.map { it.relevanceScore }
        assertEquals("Expected scores sorted descending", scores.sortedDescending(), scores)
    }

    @Test
    fun `mainViewModel rapid search queries never time out or fail`() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = MainViewModel(app)
        val collectJob = launch(kotlinx.coroutines.Dispatchers.Unconfined) {
            vm.searchUiState.collect {}
        }
        try {
            // Rapidly type partial -> misspelled -> full queries
            vm.updateSearchQuery("s")
            vm.updateSearchQuery("sh")
            vm.updateSearchQuery("shadat")
            vm.submitSearchQuery("shahadat")

            var state = vm.searchUiState.value
            var attempts = 0
            while ((state.isSearching || state.response.query != "shahadat") && attempts < 120) {
                org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
                delay(50L)
                state = vm.searchUiState.value
                attempts++
            }
            org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
            state = vm.searchUiState.value

            assertNull("ViewModel search must never error: ${state.response.errorMessage}", state.response.errorMessage)
            assertEquals("shahadat", state.response.query)
            assertTrue("Expected ViewModel search results for shahadat", state.response.results.isNotEmpty())

            // Now submit 'sbr' immediately after
            vm.submitSearchQuery("sbr")
            attempts = 0
            state = vm.searchUiState.value
            while ((state.isSearching || state.response.query != "sbr") && attempts < 120) {
                org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
                delay(50L)
                state = vm.searchUiState.value
                attempts++
            }
            org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
            state = vm.searchUiState.value
            assertNull("ViewModel search must never error for sbr: ${state.response.errorMessage}", state.response.errorMessage)
            assertEquals("sbr", state.response.query)
            assertTrue("Expected ViewModel search results for sbr", state.response.results.isNotEmpty())
        } finally {
            collectJob.cancel()
        }
    }
}
