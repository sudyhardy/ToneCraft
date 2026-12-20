package com.example.tonecraft

import android.app.Activity
import android.app.Instrumentation
import android.content.Intent
import android.net.Uri
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.IdlingRegistry
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.intent.Intents
import androidx.test.espresso.intent.Intents.intended
import androidx.test.espresso.intent.Intents.intending
import androidx.test.espresso.intent.matcher.IntentMatchers.hasAction
import androidx.test.espresso.intent.matcher.IntentMatchers.hasData
import androidx.test.espresso.intent.matcher.IntentMatchers.hasExtra
import androidx.test.espresso.matcher.ViewMatchers.isDisplayed
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.espresso.matcher.ViewMatchers.withText
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.LargeTest
import com.example.tonecraft.ai.FakeRewriterService
import com.example.tonecraft.data.LengthLevel
import com.example.tonecraft.data.RewriteRequest
import com.example.tonecraft.data.Tone
import com.example.tonecraft.ui.CompareActivity
import com.example.tonecraft.util.AppContainer
import com.example.tonecraft.util.EspressoIdlingHelper
import org.hamcrest.Matchers.containsString
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
@LargeTest
class CompareActivityTest {

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        AppContainer.resetForTests(context, FakeRewriterService(delayMs = 40L))
        EspressoIdlingHelper.getIdlingResource()?.let { resource ->
            if (resource is androidx.test.espresso.IdlingResource) {
                IdlingRegistry.getInstance().register(resource)
            }
        }
        Intents.init()
        intending(hasAction(Intent.ACTION_CHOOSER))
            .respondWith(Instrumentation.ActivityResult(Activity.RESULT_OK, null))
        intending(hasAction(Intent.ACTION_SENDTO))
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
    fun rewriteAndDiffToggle_updatesText() {
        val intent = CompareActivity.createIntent(
            ApplicationProvider.getApplicationContext(),
            RewriteRequest(
                originalText = "hey i cant come tomorrow sorry",
                tone = Tone.POLITE_DECLINE,
                lengthLevel = LengthLevel.BALANCED
            )
        )
        ActivityScenario.launch<CompareActivity>(intent).use {
            onView(withId(R.id.tvRewritten))
                .check(matches(withText(containsString("unable to make it"))))
            onView(withId(R.id.switchShowChanges)).perform(click())
            onView(withId(R.id.tvRewritten)).check(matches(isDisplayed()))
        }
    }

    @Test
    fun emailIntent_usesMailto() {
        val intent = CompareActivity.createIntent(
            ApplicationProvider.getApplicationContext(),
            RewriteRequest(
                originalText = "hey i cant come tomorrow sorry",
                tone = Tone.POLITE_DECLINE,
                lengthLevel = LengthLevel.BALANCED
            )
        )
        ActivityScenario.launch<CompareActivity>(intent).use {
            onView(withId(R.id.tvRewritten)).check(matches(isDisplayed()))
            onView(withId(R.id.btnEmail)).perform(click())
            intended(hasAction(Intent.ACTION_SENDTO))
            intended(hasData(Uri.parse("mailto:")))
            intended(hasExtra(Intent.EXTRA_TEXT, containsString("unable to make it")))
        }
    }

    @Test
    fun retryRecoversFromForcedError() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val fake = FakeRewriterService(delayMs = 30L)
        fake.shouldFail = true
        AppContainer.resetForTests(context, fake)

        val intent = CompareActivity.createIntent(
            context,
            RewriteRequest(
                originalText = "need a quick rewrite please",
                tone = Tone.FRIENDLY,
                lengthLevel = LengthLevel.SHORTER
            )
        )
        ActivityScenario.launch<CompareActivity>(intent).use {
            // First attempt fails; retry should recover.
            onView(withId(R.id.btnRetry)).perform(click())
            onView(withId(R.id.tvRewritten)).check(matches(isDisplayed()))
        }
    }
}
