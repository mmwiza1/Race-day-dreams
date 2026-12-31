package org.racedaydreams.coach.application

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import org.racedaydreams.domain.time.CalendarDates

/** In-memory stand-ins for the UIKit stacks, so navigation decisions are tested without UIKit. */
internal class FakeStack : IosStackPort {
    val list = mutableListOf<IosEntry>()
    override val entries: List<IosEntry>
        get() = list.toList()

    override fun push(entry: IosEntry) {
        list += entry
    }

    override fun popTo(entry: IosEntry) {
        val index = list.indexOfFirst { it.id == entry.id }
        if (index >= 0) while (list.size > index + 1) list.removeAt(list.lastIndex)
    }

    override fun reset(entry: IosEntry) {
        list.clear()
        list += entry
    }

    val routes: List<IosRoute>
        get() = list.map { it.route }
}

internal class FakeShell : IosShellPort {
    lateinit var coordinator: IosNavigationCoordinator
    val tabStacks = mutableMapOf<IosTab, FakeStack>()
    val scrolled = mutableListOf<IosEntry>()
    var settingsStack: FakeStack? = null
    var recordingStack: FakeStack? = null
    var minimised = false
    var settingsPresentations = 0
    var recordingPresentations = 0

    override fun stack(tab: IosTab): FakeStack =
        tabStacks.getOrPut(tab) { FakeStack().also { it.reset(coordinator.entry(tab.root)) } }

    override val createdTabs: Set<IosTab>
        get() = tabStacks.keys

    override var selectedTab = IosTab.HOME

    override fun scrollToTop(entry: IosEntry) {
        scrolled += entry
    }

    override val settings: IosStackPort?
        get() = settingsStack

    override fun presentSettings(root: IosEntry) {
        settingsPresentations++
        settingsStack = FakeStack().also { it.reset(root) }
    }

    override fun dismissSettings(then: () -> Unit) {
        settingsStack = null
        then()
    }

    override val recording: IosStackPort?
        get() = recordingStack

    override val recordingMinimised: Boolean
        get() = minimised

    override fun presentRecording(root: IosEntry) {
        recordingPresentations++
        recordingStack = FakeStack().also { it.reset(root) }
        minimised = false
    }

    override fun restoreRecording() {
        minimised = false
    }

    override fun minimiseRecording() {
        minimised = true
    }

    override fun closeRecording(then: () -> Unit) {
        recordingStack = null
        minimised = false
        then()
    }
}

class IosNavigationCoordinatorTest {
    private val shell = FakeShell()
    private var recordingActive = false
    private val coordinator =
        IosNavigationCoordinator(shell) { recordingActive }.also { shell.coordinator = it }

    private fun tab(tab: IosTab) = IosContext.Tab(tab)

    private fun top(tab: IosTab) = shell.stack(tab).list.last()

    @Test
    fun everyFormerApplePageHasExactlyOneRouteKind() {
        val samples = IosRoute.samples(CalendarDates.of(2026, 12, 7))
        // 34 former pages, the two 0.24 Part 7D strength routes, 0.25 exercise progress and
        // 0.25 historical PBs; later additions are marked in the list. 0.32 added the health
        // overview and the page for one measure. 0.33 added strength goals, one goal and its form.
        // 0.35.1 added the running goal steps. 0.37 added the activity history.
        // 0.44 added the virtual journeys and one journey.
        assertEquals(54, IosRoute.legacyPages.size)
        assertEquals(IosRoute.legacyPages.toSet(), samples.map { it.legacyPage }.toSet())
        assertEquals(IosRoute.legacyPages.size, samples.size)
        for (route in samples) {
            assertTrue(route.title.isNotBlank(), "$route has no navigation title")
            if (route.presentation == IosPresentation.TAB_ROOT)
                assertEquals(route, IosNavigationCoordinator.tabOf(route).root)
        }
        // The five tabs, in Android's order and with Android's labels.
        assertEquals(
            listOf("Home", "Plan", "Calendar", "Progress", "Strength"),
            IosTab.entries.map { it.title },
        )
    }

    @Test
    fun routeArgumentsTravelWithTheRoute() {
        val date = CalendarDates.of(2026, 12, 7)
        assertEquals(IosPresentation.TAB_ROOT, IosRoute.Calendar().presentation)
        assertEquals(IosPresentation.PUSH, IosRoute.Calendar(workoutId = "w1").presentation)
        assertEquals(IosPresentation.PUSH, IosRoute.Calendar(strengthId = "gym-1").presentation)
        assertEquals("GYM", IosRoute.Gym().legacyPage)
        assertEquals("DATED_GYM", IosRoute.Gym(date).legacyPage)

        coordinator.open(tab(IosTab.PLAN), IosRoute.Calendar(workoutId = "w1"))
        assertEquals(IosRoute.Calendar(workoutId = "w1"), top(IosTab.PLAN).route)
        coordinator.open(tab(IosTab.PLAN), IosRoute.Activity("run-7"))
        assertEquals(IosRoute.Activity("run-7"), top(IosTab.PLAN).route)
        coordinator.back(tab(IosTab.PLAN), top(IosTab.PLAN))
        // Back restores the earlier screen with its own argument, not a shared variable.
        assertEquals(IosRoute.Calendar(workoutId = "w1"), top(IosTab.PLAN).route)
    }

    @Test
    fun backReturnsToTheTruePreviousScreenInsideSettings() {
        // N23-01: Settings › Body measurements › Back returned to Home in 0.22.
        coordinator.open(tab(IosTab.PROGRESS), IosRoute.Settings)
        val settings = checkNotNull(shell.settingsStack)
        coordinator.open(IosContext.Settings, IosRoute.Body)
        assertEquals(listOf(IosRoute.Settings, IosRoute.Body), settings.routes)
        coordinator.back(IosContext.Settings, settings.list.last())
        assertEquals(listOf(IosRoute.Settings), settings.routes)
        // The tab under the sheet was never touched.
        assertEquals(listOf<IosRoute>(IosRoute.Progress), shell.stack(IosTab.PROGRESS).routes)
        // Done (Back from the sheet's first screen) dismisses the sheet.
        coordinator.back(IosContext.Settings, settings.list.single())
        assertNull(shell.settingsStack)
    }

    @Test
    fun settingsIsOneSheetWithItsOwnStack() {
        coordinator.open(tab(IosTab.HOME), IosRoute.Settings)
        coordinator.open(tab(IosTab.HOME), IosRoute.Settings)
        assertEquals(1, shell.settingsPresentations)
        coordinator.open(IosContext.Settings, IosRoute.Shoes)
        assertEquals(
            listOf(IosRoute.Settings, IosRoute.Shoes),
            checkNotNull(shell.settingsStack).routes,
        )
        assertEquals(listOf<IosRoute>(IosRoute.Home), shell.stack(IosTab.HOME).routes)
    }

    @Test
    fun tabStacksAreIndependentAndKeptWhenSwitching() {
        coordinator.open(tab(IosTab.STRENGTH), IosRoute.Exercises)
        coordinator.select(IosTab.PLAN)
        coordinator.open(tab(IosTab.PLAN), IosRoute.Race)
        coordinator.select(IosTab.STRENGTH)
        assertEquals(IosTab.STRENGTH, shell.selectedTab)
        assertEquals(
            listOf(IosRoute.StrengthHome, IosRoute.Exercises),
            shell.stack(IosTab.STRENGTH).routes,
        )
        assertEquals(listOf(IosRoute.Plan, IosRoute.Race), shell.stack(IosTab.PLAN).routes)
    }

    @Test
    fun linksToAnotherTabSelectItWithoutClearingItsStack() {
        coordinator.open(tab(IosTab.PLAN), IosRoute.Race)
        coordinator.open(tab(IosTab.HOME), IosRoute.Plan)
        assertEquals(IosTab.PLAN, shell.selectedTab)
        assertEquals(listOf(IosRoute.Plan, IosRoute.Race), shell.stack(IosTab.PLAN).routes)
        // Nothing was pushed on Home for a tab link.
        assertEquals(listOf<IosRoute>(IosRoute.Home), shell.stack(IosTab.HOME).routes)
    }

    @Test
    fun reselectingATabPopsToItsRootThenScrollsToTop() {
        coordinator.open(tab(IosTab.PROGRESS), IosRoute.RunningTrends)
        coordinator.open(tab(IosTab.PROGRESS), IosRoute.Results)
        coordinator.reselect(IosTab.PROGRESS)
        assertEquals(listOf<IosRoute>(IosRoute.Progress), shell.stack(IosTab.PROGRESS).routes)
        assertTrue(shell.scrolled.isEmpty())
        coordinator.reselect(IosTab.PROGRESS)
        assertEquals(listOf(shell.stack(IosTab.PROGRESS).list.single()), shell.scrolled)
    }

    @Test
    fun repeatedOrLateBackIsIgnored() {
        coordinator.open(tab(IosTab.STRENGTH), IosRoute.Bouldering)
        coordinator.open(tab(IosTab.STRENGTH), IosRoute.BoulderingHistory)
        val history = top(IosTab.STRENGTH)
        coordinator.back(tab(IosTab.STRENGTH), history)
        // A second callback from the popped screen (for example a native Back and a shared Back
        // arriving together) must not pop Bouldering too.
        coordinator.back(tab(IosTab.STRENGTH), history)
        assertEquals(
            listOf(IosRoute.StrengthHome, IosRoute.Bouldering),
            shell.stack(IosTab.STRENGTH).routes,
        )
        // Back from a tab's first screen does nothing.
        coordinator.back(tab(IosTab.STRENGTH), shell.stack(IosTab.STRENGTH).list.first())
        assertEquals(
            listOf(IosRoute.StrengthHome, IosRoute.Bouldering),
            shell.stack(IosTab.STRENGTH).routes,
        )
    }

    @Test
    fun confirmedStrengthDeletionPopsTheEditAndItsMatchingDetailOnce() {
        val context = tab(IosTab.STRENGTH)
        val detail = IosRoute.StrengthRecord("deleted-workout")
        coordinator.open(context, IosRoute.StrengthRecords)
        coordinator.open(context, detail)
        coordinator.open(context, IosRoute.StrengthLog(detail.activityId))
        val edit = top(IosTab.STRENGTH)

        coordinator.back(context, edit, skipPrevious = detail)
        coordinator.back(context, edit, skipPrevious = detail)
        assertEquals(
            listOf(IosRoute.StrengthHome, IosRoute.StrengthRecords),
            shell.stack(IosTab.STRENGTH).routes,
        )
    }

    @Test
    fun backKeepsAnUnrelatedWorkoutDetail() {
        val context = tab(IosTab.STRENGTH)
        val detail = IosRoute.StrengthRecord("another-workout")
        coordinator.open(context, detail)
        coordinator.open(context, IosRoute.StrengthLog("deleted-workout"))

        coordinator.back(
            context,
            top(IosTab.STRENGTH),
            skipPrevious = IosRoute.StrengthRecord("deleted-workout"),
        )
        assertEquals(listOf(IosRoute.StrengthHome, detail), shell.stack(IosTab.STRENGTH).routes)
    }

    @Test
    fun backFromACoveredScreenPopsEverythingAboveIt() {
        coordinator.open(tab(IosTab.HOME), IosRoute.Baseline)
        val baseline = top(IosTab.HOME)
        coordinator.open(tab(IosTab.HOME), IosRoute.ManualBaseline)
        coordinator.back(tab(IosTab.HOME), baseline)
        assertEquals(listOf<IosRoute>(IosRoute.Home), shell.stack(IosTab.HOME).routes)
    }

    @Test
    fun aRepeatedTapDoesNotPushTheSameScreenTwice() {
        coordinator.open(tab(IosTab.STRENGTH), IosRoute.Gym())
        coordinator.open(tab(IosTab.STRENGTH), IosRoute.Gym())
        assertEquals(
            listOf(IosRoute.StrengthHome, IosRoute.Gym()),
            shell.stack(IosTab.STRENGTH).routes,
        )
    }

    @Test
    fun finishedFlowsReplaceWithBackToTheirStart() {
        coordinator.open(tab(IosTab.STRENGTH), IosRoute.Bouldering)
        coordinator.open(tab(IosTab.STRENGTH), IosRoute.BoulderingSession)
        coordinator.open(tab(IosTab.STRENGTH), IosRoute.BoulderingReview)
        coordinator.replace(
            tab(IosTab.STRENGTH),
            top(IosTab.STRENGTH),
            IosRoute.Bouldering,
            IosRoute.BoulderingDetail("s1"),
        )
        assertEquals(
            listOf(IosRoute.StrengthHome, IosRoute.Bouldering, IosRoute.BoulderingDetail("s1")),
            shell.stack(IosTab.STRENGTH).routes,
        )
        // Assessment opened from Home finishes on the baseline summary, as in 0.22.
        coordinator.open(tab(IosTab.HOME), IosRoute.Assessment)
        coordinator.replace(
            tab(IosTab.HOME),
            top(IosTab.HOME),
            IosRoute.Baseline,
            IosRoute.Baseline,
        )
        assertEquals(listOf(IosRoute.Home, IosRoute.Baseline), shell.stack(IosTab.HOME).routes)
    }

    @Test
    fun recordingMinimisesOnlyWhileActiveAndNeverOpensASecondScreen() {
        coordinator.open(tab(IosTab.HOME), IosRoute.Recording())
        assertEquals(1, shell.recordingPresentations)
        val root = checkNotNull(shell.recordingStack).list.single()

        // No run in progress: the leading button closes the screen.
        coordinator.back(IosContext.Recording, root)
        assertNull(shell.recordingStack)

        coordinator.open(tab(IosTab.CALENDAR), IosRoute.Recording(workoutId = "w2"))
        recordingActive = true
        val active = checkNotNull(shell.recordingStack).list.single()
        coordinator.back(IosContext.Recording, active)
        assertTrue(shell.minimised)
        assertEquals(active.id, checkNotNull(shell.recordingStack).list.single().id)

        // Record (or the return banner) while a run is active returns to the same screen.
        coordinator.open(tab(IosTab.PROGRESS), IosRoute.Recording())
        assertFalse(shell.minimised)
        assertEquals(2, shell.recordingPresentations)
        assertEquals(active.id, checkNotNull(shell.recordingStack).list.single().id)
    }

    @Test
    fun aSavedRunClosesRecordingAndOpensOnTheCurrentTab() {
        coordinator.select(IosTab.CALENDAR)
        coordinator.open(tab(IosTab.CALENDAR), IosRoute.Recording())
        coordinator.open(IosContext.Recording, IosRoute.Activity("saved"))
        assertNull(shell.recordingStack)
        assertEquals(
            listOf(IosRoute.Calendar(), IosRoute.Activity("saved")),
            shell.stack(IosTab.CALENDAR).routes,
        )
    }

    @Test
    fun restoreRebuildsEveryCreatedStackOnItsRoot() {
        coordinator.open(tab(IosTab.HOME), IosRoute.Weekly)
        coordinator.open(tab(IosTab.STRENGTH), IosRoute.Exercises)
        coordinator.open(tab(IosTab.HOME), IosRoute.Settings)
        val before = shell.stack(IosTab.HOME).list.first().id
        // The restore result is shown after Settings has gone, on the rebuilt screens.
        var shownOver: Any? = "not called"
        coordinator.resetAfterRestore { shownOver = shell.settingsStack }
        assertNull(shownOver)
        assertNull(shell.settingsStack)
        assertEquals(listOf<IosRoute>(IosRoute.Home), shell.stack(IosTab.HOME).routes)
        assertEquals(listOf<IosRoute>(IosRoute.StrengthHome), shell.stack(IosTab.STRENGTH).routes)
        // New screens (new entries), so none keeps the closed session.
        assertTrue(shell.stack(IosTab.HOME).list.single().id != before)
        assertEquals(setOf(IosTab.HOME, IosTab.STRENGTH), shell.createdTabs)
    }
}
