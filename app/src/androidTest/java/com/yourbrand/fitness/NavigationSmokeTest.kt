package com.yourbrand.fitness

import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.assertion.ViewAssertions.doesNotExist
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.ViewMatchers.isDisplayed
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.espresso.matcher.ViewMatchers.withText
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** Guards the bottom-nav behavior and sub-screen tab restore regression. */
@RunWith(AndroidJUnit4::class)
class NavigationSmokeTest {

    @Before
    fun resetLastTab() {
        InstrumentationRegistry.getInstrumentation().targetContext
            .getSharedPreferences("nrfit_nav_prefs", android.content.Context.MODE_PRIVATE)
            .edit().clear().commit()
    }

    @Test
    fun bottomNavTabsShowTheirRoots() {
        ActivityScenario.launch(MainActivity::class.java).use {
            onView(withText("TODAY'S BRIEF")).check(matches(isDisplayed()))

            onView(withId(R.id.programs)).perform(click())
            onView(withText("Training Splits")).check(matches(isDisplayed()))

            onView(withId(R.id.calories)).perform(click())
            onView(withText("NUTRITION & HYDRATION")).check(matches(isDisplayed()))

            onView(withId(R.id.home)).perform(click())
            onView(withText("TODAY'S BRIEF")).check(matches(isDisplayed()))
        }
    }

    @Test
    fun returningToHomeTabAfterWorkoutDoesNotRestoreWorkoutScreen() {
        ActivityScenario.launch(MainActivity::class.java).use {
            onView(withId(R.id.btnStartTodayWorkout)).perform(click())
            onView(withId(R.id.buttonPause)).check(matches(isDisplayed()))

            onView(withId(R.id.calories)).perform(click())
            onView(withText("NUTRITION & HYDRATION")).check(matches(isDisplayed()))

            onView(withId(R.id.home)).perform(click())
            onView(withText("TODAY'S BRIEF")).check(matches(isDisplayed()))
            onView(withId(R.id.buttonPause)).check(doesNotExist())
        }
    }

    @Test
    fun progressHubChildTabsRenderContent() {
        ActivityScenario.launch(MainActivity::class.java).use {
            onView(withId(R.id.progress)).perform(click())

            onView(withId(R.id.chipPRs)).perform(click())
            onView(withText("PERSONAL RECORDS")).check(matches(isDisplayed()))

            onView(withId(R.id.chipBody)).perform(click())
            onView(withText("Body Measurements")).check(matches(isDisplayed()))

            onView(withId(R.id.chipPhotos)).perform(click())
            onView(withText("PROGRESS PHOTOS")).check(matches(isDisplayed()))

            onView(withId(R.id.chipOverview)).perform(click())
            onView(withId(R.id.weightChart)).check(matches(isDisplayed()))
        }
    }

    @Test
    fun quickAddMealShowsCommonFoods() {
        ActivityScenario.launch(MainActivity::class.java).use {
            onView(withId(R.id.calories)).perform(click())
            onView(withId(R.id.btnQuickAddMeal)).perform(click())
            onView(withText("Banana")).check(matches(isDisplayed()))
        }
    }
}
