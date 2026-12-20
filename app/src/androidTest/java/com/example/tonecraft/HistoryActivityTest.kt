package com.example.tonecraft

import android.content.Intent
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.contrib.RecyclerViewActions
import androidx.test.espresso.matcher.ViewMatchers.isDisplayed
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.espresso.matcher.ViewMatchers.withText
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.LargeTest
import com.example.tonecraft.ai.FakeRewriterService
import com.example.tonecraft.data.LengthLevel
import com.example.tonecraft.data.RewriteResult
import com.example.tonecraft.data.Tone
import com.example.tonecraft.ui.HistoryActivity
import com.example.tonecraft.ui.HistoryAdapter
import com.example.tonecraft.util.AppContainer
import org.hamcrest.Matchers.containsString
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
@LargeTest
class HistoryActivityTest {

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        AppContainer.resetForTests(context, FakeRewriterService(delayMs = 10L))
        AppContainer.historyStore.add(
            RewriteResult(
                id = "hist-1",
                originalText = "hey i cant come tomorrow sorry",
                rewrittenText = "I am unable to make it tomorrow.",
                tone = Tone.POLITE_DECLINE,
                lengthLevel = LengthLevel.SHORTER,
                createdAtMillis = System.currentTimeMillis()
            )
        )
    }

    @Test
    fun deleteAndUndo_restoresItem() {
        val intent = Intent(
            ApplicationProvider.getApplicationContext(),
            HistoryActivity::class.java
        )
        ActivityScenario.launch<HistoryActivity>(intent).use {
            onView(withId(R.id.rvHistory)).check(matches(isDisplayed()))
            onView(withId(R.id.rvHistory)).perform(
                RecyclerViewActions.actionOnItemAtPosition<HistoryAdapter.Holder>(
                    0,
                    clickOnDelete()
                )
            )
            onView(withText(R.string.history_deleted)).check(matches(isDisplayed()))
            onView(withText(R.string.undo)).perform(click())
            onView(withId(R.id.rvHistory)).check(matches(isDisplayed()))
            onView(withText(containsString("unable to make it"))).check(matches(isDisplayed()))
        }
    }

    private fun clickOnDelete() = object : androidx.test.espresso.ViewAction {
        override fun getConstraints() =
            androidx.test.espresso.matcher.ViewMatchers.isAssignableFrom(android.view.View::class.java)

        override fun getDescription() = "Click delete on history row"

        override fun perform(
            uiController: androidx.test.espresso.UiController,
            view: android.view.View
        ) {
            view.findViewById<android.view.View>(R.id.btnDelete).performClick()
        }
    }
}
