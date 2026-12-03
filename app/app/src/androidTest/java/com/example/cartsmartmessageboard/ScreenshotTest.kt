package com.example.cartsmartmessageboard

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodes
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import androidx.test.core.graphics.writeToTestStorage
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.platform.io.PlatformTestStorageRegistry
import com.example.cartsmartmessageboard.prices.data.productFrom
import com.google.android.gms.tasks.Tasks
import com.google.firebase.Firebase
import com.google.firebase.firestore.Source
import com.google.firebase.firestore.firestore
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource
import org.junit.runner.RunWith
import java.util.concurrent.TimeUnit

/**
 * Walks through every tab with live Firestore data, saves a screenshot of each, and writes what
 * Firestore held at that moment to summary.txt. This repo's "Android test" workflow runs it on a GitHub
 * emulator (Actions tab), with google-services.json from the GOOGLE_SERVICES_JSON secret.
 * In Android Studio: right-click this file > Run, with an emulator or phone connected.
 * It empties My list on that device first.
 */
@RunWith(AndroidJUnit4::class)
class ScreenshotTest {
    // Runs before the app starts. My list is saved on the device, so a second run would find milk
    // already added and no "Add to list" button (Dec 2 review).
    @get:Rule(order = 0)
    val emptyList = object : ExternalResource() {
        override fun before() {
            ApplicationProvider.getApplicationContext<Context>()
                .getSharedPreferences("shopping_list", Context.MODE_PRIVATE).edit().clear().commit()
        }
    }

    @get:Rule(order = 1)
    val rule = createAndroidComposeRule<MainActivity>()

    private fun shot(name: String) {
        rule.waitForIdle()
        Thread.sleep(2_500) // product photos load after the text
        val bmp: Bitmap? = InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot()
        bmp?.writeToTestStorage(name)
    }

    private fun waitForTag(tag: String) =
        rule.waitUntil(60_000) { rule.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty() }

    private fun addFirstMatch(term: String) {
        rule.onNodeWithTag("search").performTextClearance()
        rule.onNodeWithTag("search").performTextInput(term)
        // Only an "Add" button. A "Remove" button means that item is already on the list.
        val add = hasTestTag("addButton") and hasText("Add")
        rule.waitUntil(60_000) { rule.onAllNodes(add).fetchSemanticsNodes().isNotEmpty() }
        rule.onAllNodes(add).onFirst().performClick()
    }

    @Test
    fun walkThroughScreens() {
        waitForTag("product")
        shot("1_prices")

        rule.onNodeWithTag("search").performTextInput("milk")
        waitForTag("product")
        shot("2_search_milk")

        rule.onAllNodesWithTag("product").onFirst().performClick()
        waitForTag("listing")
        shot("3_detail_milk")
        rule.onNodeWithTag("addToList").performClick()
        rule.onNodeWithContentDescription("Back").performClick()

        addFirstMatch("eggs")
        addFirstMatch("bread")
        addFirstMatch("peanut butter")
        addFirstMatch("bananas")
        addFirstMatch("spaghetti")
        rule.onNodeWithTag("search").performTextClearance()

        rule.onNodeWithTag("tab_list").performClick()
        waitForTag("totals")
        shot("4_my_list")

        // Only looks at the board. The test never posts, so it leaves no messages behind.
        rule.onNodeWithTag("tab_board").performClick()
        shot("5_board")

        writeSummary()
    }

    /** The same numbers the screenshots show, read straight from the server, for the write-up. */
    private fun writeSummary() {
        val snap = Tasks.await(Firebase.firestore.collection("products").get(Source.SERVER), 60, TimeUnit.SECONDS)
        val products = snap.documents.filter { it.id != "productID" }.map { productFrom(it.id, it.data.orEmpty()) }
        assertTrue("expected the job's product list, got ${products.size}", products.size >= 30)
        val text = buildString {
            appendLine("Products in Firestore: ${products.size}")
            appendLine("Newest product update: ${products.mapNotNull { it.updatedAt }.maxOrNull()}")
            for (p in products.sortedBy { it.name }) {
                val best = p.best.joinToString("; ") { "${it.store} ${it.price} ${it.unitPriceText ?: ""}".trim() }
                appendLine("${p.id} | ${p.verdict} | $best")
            }
        }
        PlatformTestStorageRegistry.getInstance().openOutputFile("summary.txt").use { it.write(text.toByteArray()) }
    }
}
