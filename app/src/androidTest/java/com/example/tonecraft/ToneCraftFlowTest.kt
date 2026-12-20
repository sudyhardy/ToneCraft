package com.example.tonecraft

import android.app.Activity
import android.app.Instrumentation
import android.content.Intent
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.IdlingRegistry
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.action.ViewActions.closeSoftKeyboard
import androidx.test.espresso.action.ViewActions.typeText
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.intent.Intents
import androidx.test.espresso.intent.Intents.intended
import androidx.test.espresso.intent.Intents.intending
import androidx.test.espresso.intent.matcher.IntentMatchers.hasAction
import androidx.test.espresso.intent.matcher.IntentMatchers.hasComponent
import androidx.test.espresso.intent.matcher.IntentMatchers.hasExtra
import androidx.test.espresso.intent.matcher.IntentMatchers.hasType
import androidx.test.espresso.matcher.ViewMatchers.isChecked
import androidx.test.espresso.matcher.ViewMatchers.isDisplayed
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.espresso.matcher.ViewMatchers.withText
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.LargeTest
import com.example.tonecraft.ai.FakeRewriterService
import com.example.tonecraft.ui.CompareActivity
import com.example.tonecraft.ui.DraftActivity
import com.example.tonecraft.util.AppContainer
import com.example.tonecraft.util.EspressoIdlingHelper
import org.hamcrest.Matchers.allOf
import org.hamcrest.Matchers.containsString
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
@LargeTest
class ToneCraftFlowTest {

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        AppContainer.resetForTests(context, FakeRewriterService(delayMs = 50L))
        EspressoIdlingHelper.getIdlingResource()?.let { resource ->
            if (resource is androidx.test.espresso.IdlingResource) {
                IdlingRegistry.getInstance().register(resource)
            }
        }
        Intents.init()
        intending(hasAction(Intent.ACTION_CHOOSER))
            .respondWith(Instrumentation.ActivityResult(Activity.RESULT_OK, null))
    }

    @After
    fun tearDown() {
        EspressoIdlingHelper.getIdlingResource()?.let { resource ->
            if (resource is androidx.test.espresso.IdlingResource) {
                IdlingRegistry.getInstance().unregister(resource)
            }
        }
        Intents.release()
    }

    @Test
    fun emptyDraft_showsInlineError_andStaysOnDraftScreen() {
        ActivityScenario.launch(DraftActivity::class.java).use {
            onView(withId(R.id.btnRewrite)).perform(click())
            onView(withText(R.string.error_empty_draft)).check(matches(isDisplayed()))
            onView(withId(R.id.etDraft)).check(matches(isDisplayed()))
        }
    }

    @Test
    fun samplePromptPill_populatesEditor() {
        ActivityScenario.launch(DraftActivity::class.java).use {
            onView(withId(R.id.chipExampleAwkward)).perform(click())
            onView(withId(R.id.etDraft))
                .check(matches(withText(containsString("cant come"))))
        }
    }

    @Test
    fun toneAndLengthControls_updateSelection() {
        ActivityScenario.launch(DraftActivity::class.java).use {
            onView(withId(R.id.chipConcise)).perform(click())
            onView(withId(R.id.chipConcise)).check(matches(isChecked()))
            onView(withId(R.id.tvLengthLabel)).check(matches(withText(containsString("Balanced"))))
        }
    }

    @Test
    fun counterUpdates_whenTyping() {
        ActivityScenario.launch(DraftActivity::class.java).use {
            onView(withId(R.id.etDraft)).perform(typeText("hello"), closeSoftKeyboard())
            onView(withId(R.id.tvCharCounter)).check(matches(withText(containsString("5"))))
        }
    }

    @Test
    fun validDraft_opensCompareAndSharesViaChooser() {
        ActivityScenario.launch(DraftActivity::class.java).use {
            onView(withId(R.id.etDraft))
                .perform(typeText("hey i cant come tomorrow sorry"), closeSoftKeyboard())
            onView(withId(R.id.chipPoliteDecline)).perform(click())
            onView(withId(R.id.btnRewrite)).perform(click())

            onView(withId(R.id.tvRewritten))
                .check(matches(withText(containsString("unable to make it"))))

            onView(withId(R.id.btnShare)).perform(click())
            intended(
                allOf(
                    hasAction(Intent.ACTION_CHOOSER),
                    hasExtra(
                        Intent.EXTRA_INTENT,
                        allOf(
                            hasAction(Intent.ACTION_SEND),
                            hasType("text/plain"),
                            hasExtra(Intent.EXTRA_TEXT, containsString("unable to make it"))
                        )
                    )
                )
            )
        }
    }

    @Test
    fun rewrite_navigatesToCompareComponent() {
        ActivityScenario.launch(DraftActivity::class.java).use {
            onView(withId(R.id.etDraft))
                .perform(typeText("please review this draft"), closeSoftKeyboard())
            onView(withId(R.id.btnRewrite)).perform(click())
            intended(hasComponent(CompareActivity::class.java.name))
        }
    }

    @Test
    fun copy_showsConfirmationSnackbar() {
        ActivityScenario.launch(DraftActivity::class.java).use {
            onView(withId(R.id.chipExampleAwkward)).perform(click())
            onView(withId(R.id.btnRewrite)).perform(click())
            onView(withId(R.id.tvRewritten)).check(matches(isDisplayed()))
            onView(withId(R.id.btnCopy)).perform(click())
            onView(withText(R.string.copied)).check(matches(isDisplayed()))
        }
    }
}
