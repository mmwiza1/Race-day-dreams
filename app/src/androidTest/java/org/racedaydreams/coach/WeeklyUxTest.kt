package org.racedaydreams.coach

import android.content.Context
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import java.time.*
import java.util.EnumSet
import org.junit.*
import org.junit.runner.RunWith
import org.racedaydreams.data.*
import org.racedaydreams.domain.*
import org.racedaydreams.reminders.EveningReminders

@RunWith(AndroidJUnit4::class)
class WeeklyUxTest {
    @get:Rule val compose=createEmptyComposeRule()
    private val context:Context get()=ApplicationProvider.getApplicationContext()
    private var scenario:ActivityScenario<CoachActivity>?=null
    @Before fun setup(){EveningReminders(context,FeatureStore(context)).cancelAllScheduled();SqliteUserPreferencesRepository(context).clear();SqliteUserPreferencesRepository(context).save(UserProfile(RaceGoal(RaceDistance.GENERAL_FITNESS,"",null,GoalMode.FINISH,null),TrainingPreferences(TrainingStrategy.ZONE_2,EnumSet.allOf(DayOfWeek::class.java),3,DayOfWeek.SUNDAY,EnumSet.of(DayOfWeek.WEDNESDAY),ScheduleType.FLEXIBLE,UnitSystem.METRIC),false));FeatureStore(context).putSetting("baseline.reviewed","true")}
    @After fun clear(){scenario?.close();EveningReminders(context,FeatureStore(context)).cancelAllScheduled();SqliteUserPreferencesRepository(context).clear()}
    private fun launch(){scenario=ActivityScenario.launch(CoachActivity::class.java);await("Today")}
    private fun await(text:String){compose.waitUntil(20000){compose.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()};compose.waitForIdle()}
    private fun enter(label:String,value:String){compose.onNodeWithText(label).performScrollTo().performTextReplacement(value)}
    @Test fun calendarViewsPersistAndProvideVisibleLegend(){launch();compose.onNodeWithText("Calendar").performClick();await("Training calendar");compose.onNodeWithText("Calendar key ⓘ").performClick();compose.onNodeWithText("Legend:",substring=true).assertExists();compose.onNodeWithText("Month").performClick();compose.waitUntil(10000){FeatureStore(context).getSetting("calendar.view")=="Month"};scenario!!.recreate();await("Training calendar");compose.onNodeWithText("Legend:",substring=true).assertExists();compose.onNodeWithText("List").performClick();await("Activity calendar")}
    @Test fun primaryStrengthSupportsUnknownHistoricalPbWithoutInventingWorkout(){launch();compose.onNodeWithText("Strength").performClick();await("PBs & progression");compose.onNodeWithText("PBs & progression").performScrollTo().performClick();await("Strength records");compose.onNodeWithText("Historical entries & full PB history").performScrollTo().performClick();await("Add historical PB");compose.onNodeWithText("Add historical PB").performScrollTo().performClick();compose.onNodeWithText("Find an exercise").performScrollTo().performClick();compose.onNodeWithTag("exercise-search").performTextInput("Back Squat");compose.onNodeWithTag("exercise-choice-back-squat").performClick();compose.onNodeWithText("Save historical PB").performScrollTo().performClick();compose.onNodeWithText("Enter the load.").assertExists();enter("Load (kg)","105");enter("Reps","5");compose.onNodeWithText("Save historical PB").performScrollTo().performClick();compose.waitUntil(10000){DevelopmentStore(context).historical().size==1};Assert.assertNull(DevelopmentStore(context).historical()[0].date());Assert.assertTrue(CoachingStore(context).strength().isEmpty())}
    @Test
    fun progressRecordsWeightWithNoHealthPermissionOrFakeActivity() {
        launch()
        compose.onNodeWithText("Progress").performClick()
        await("Body weight")
        compose.onNodeWithText("Body weight").performScrollTo().performClick()
        await("Record a measurement")
        compose.onNodeWithText("Record a measurement").performScrollTo().performClick()
        enter("Weight (kg)", "80")
        // Let the resized CoachPage viewport settle before sending the tap.
        androidx.test.espresso.Espresso.closeSoftKeyboard()
        compose.onNodeWithText("Add weight").performScrollTo().assertIsEnabled().performClick()
        compose.waitUntil(10_000) { DevelopmentStore(context).weights().size == 1 }
        Assert.assertEquals(80.0, DevelopmentStore(context).weights()[0].kilograms(), .00001)
        Assert.assertTrue(FeatureStore(context).activities().isEmpty())
        compose.waitUntil(10_000) {
            compose.onAllNodesWithText("Latest:", substring = true).fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithText("Latest:", substring = true).performScrollTo().assertIsDisplayed()
    }
    @Test fun settingsIsDiscoverableOutsideBottomNavigation(){launch();compose.onNodeWithText("Settings").performClick();compose.openSettingsSection("settings-health");await("Activity data source");compose.onNodeWithText("Activity data source").performScrollTo().assertExists();compose.onNodeWithText("Samsung Health — experimental").assertDoesNotExist()}

    @Test fun optionalPurchaseDateCanStillBeClearedAfterPickerMigration(){
        FeatureStore(context).saveShoe(org.racedaydreams.domain.activity.Shoe("dated","Brand","Daily trainer",LocalDate.now().minusDays(10),0.0,false,"",true))
        launch();compose.onNodeWithText("Settings").performClick();compose.openSettingsSection("settings-training");await("Shoes and mileage");compose.onNodeWithText("Shoes and mileage").performScrollTo().performClick();await("Your shoes");compose.onNodeWithText("Edit shoes").performScrollTo().performClick();compose.onNodeWithText("Clear date").performScrollTo().performClick();compose.onNodeWithText("Save shoes").performScrollTo().performClick();compose.waitUntil(10000){FeatureStore(context).shoes().first().purchaseDate()==null};Assert.assertEquals("dated",FeatureStore(context).shoes().first().id())
    }
}
