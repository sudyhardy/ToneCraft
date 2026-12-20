package com.example.tonecraft

import android.content.Intent
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.ViewMatchers.isDisplayed
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.espresso.matcher.ViewMatchers.withText
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.LargeTest
import com.example.tonecraft.ai.FakeRewriterService
import com.example.tonecraft.ui.DraftActivity
import com.example.tonecraft.util.AppContainer
import org.hamcrest.Matchers.containsString
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
@LargeTest
class DraftActivityTest {

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        AppContainer.resetForTests(context, FakeRewriterService(delayMs = 20L))
    }

    @Test
    fun incomingShare_prefillsDraft() {
        val intent = Intent(ApplicationProvider.getApplicationContext(), DraftActivity::class.java)
            .setAction(Intent.ACTION_SEND)
            .setType("text/plain")
            .putExtra(Intent.EXTRA_TEXT, "shared message from notes")

        ActivityScenario.launch<DraftActivity>(intent).use {
            onView(withId(R.id.etDraft))
                .check(matches(withText(containsString("shared message from notes"))))
        }
    }

    @Test
    fun emptyHistory_showsEmptyState() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        AppContainer.historyStore.clear()
        val intent = Intent(context, com.example.tonecraft.ui.HistoryActivity::class.java)
        ActivityScenario.launch<com.example.tonecraft.ui.HistoryActivity>(intent).use {
            onView(withId(R.id.tvEmptyHistory)).check(matches(isDisplayed()))
            onView(withText(containsString("No saved rewrites"))).check(matches(isDisplayed()))
        }
    }

    @Test
    fun tryExample_thenRewriteButtonVisible() {
        ActivityScenario.launch(DraftActivity::class.java).use {
            onView(withId(R.id.chipExampleLate)).perform(click())
            onView(withId(R.id.btnRewrite)).check(matches(isDisplayed()))
            onView(withId(R.id.etDraft)).check(matches(withText(containsString("late"))))
        }
    }
}
