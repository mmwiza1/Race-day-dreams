package org.racedaydreams.coach.application

/** One screen instance on a stack. Two visits to the same route are two entries. */
class IosEntry internal constructor(val id: Long, val route: IosRoute) {
    override fun toString() = "IosEntry($id, $route)"
}

/** Which native stack a screen lives in. */
sealed interface IosContext {
    data class Tab(val tab: IosTab) : IosContext

    data object Settings : IosContext

    data object Recording : IosContext
}

/**
 * One native navigation stack. The UIKit implementation reads [entries] from its
 * `UINavigationController` every time, so the native stack (including swipe-back, whether completed
 * or cancelled) is the single source of truth and no separate route list can drift from it.
 */
interface IosStackPort {
    val entries: List<IosEntry>

    fun push(entry: IosEntry)

    /** Pops every screen above [entry], leaving it on top. */
    fun popTo(entry: IosEntry)

    /** Replaces the whole stack with [entry] (used after a restore). */
    fun reset(entry: IosEntry)
}

/** The native containers around the stacks: tab bar, Settings sheet and recording modal. */
interface IosShellPort {
    /** The tab's stack, creating its root screen on first use. */
    fun stack(tab: IosTab): IosStackPort

    /** Tabs whose root screen exists. */
    val createdTabs: Set<IosTab>

    var selectedTab: IosTab

    fun scrollToTop(entry: IosEntry)

    /** The Settings sheet's stack while it is presented. */
    val settings: IosStackPort?

    fun presentSettings(root: IosEntry)

    fun dismissSettings(then: () -> Unit = {})

    /** The recording stack while it exists, whether presented or minimised. */
    val recording: IosStackPort?

    val recordingMinimised: Boolean

    fun presentRecording(root: IosEntry)

    fun restoreRecording()

    fun minimiseRecording()

    /** Dismisses and discards the recording screen. */
    fun closeRecording(then: () -> Unit = {})
}

/**
 * The one place that decides iOS navigation. Screens never change stacks themselves: they ask this
 * coordinator, which applies the change to the native containers. It never pops a screen it did not
 * identify (a stale or repeated Back is ignored), never pushes the same route twice in a row and
 * never discards another tab's stack when a tab is selected.
 */
class IosNavigationCoordinator(
    private val shell: IosShellPort,
    /** True while a run is being recorded (it may then be minimised, not closed). */
    private val recordingActive: () -> Boolean,
) {
    private var nextId = 1L

    fun entry(route: IosRoute) = IosEntry(nextId++, route)

    private fun stackOf(context: IosContext): IosStackPort? =
        when (context) {
            is IosContext.Tab -> shell.stack(context.tab)
            IosContext.Settings -> shell.settings
            IosContext.Recording -> shell.recording
        }

    /** Opens [route] from a screen in [from]. */
    fun open(from: IosContext, route: IosRoute) {
        when (route.presentation) {
            IosPresentation.SETTINGS_SHEET ->
                if (shell.settings == null) shell.presentSettings(entry(route))
            IosPresentation.FULL_SCREEN -> openRecording(route as IosRoute.Recording)
            IosPresentation.TAB_ROOT -> leave(from) { select(tabOf(route)) }
            IosPresentation.PUSH ->
                when (from) {
                    IosContext.Settings -> shell.settings?.let { pushOnce(it, route) }
                    // Recording opens one thing: the run it just saved. The run is over, so close
                    // the recording screen and show the saved run on the current tab.
                    IosContext.Recording ->
                        shell.closeRecording { pushOnce(shell.stack(shell.selectedTab), route) }
                    is IosContext.Tab -> pushOnce(shell.stack(from.tab), route)
                }
        }
    }

    /**
     * Back from [entry]: pops it (and anything above it). If [skipPrevious] is the immediate
     * parent, pops that too, keeping the stack root. Ignored if [entry] has already been removed.
     */
    fun back(from: IosContext, entry: IosEntry, skipPrevious: IosRoute? = null) {
        val stack = stackOf(from) ?: return
        val entries = stack.entries
        val index = entries.indexOfFirst { it.id == entry.id }
        if (index < 0) return
        if (index > 0) {
            val previous = entries[index - 1]
            val target =
                if (index > 1 && previous.route == skipPrevious) entries[index - 2] else previous
            stack.popTo(target)
            return
        }
        when (from) {
            IosContext.Settings -> shell.dismissSettings()
            IosContext.Recording -> closeOrMinimiseRecording()
            is IosContext.Tab -> Unit // A tab's first screen has nowhere to go back to.
        }
    }

    /**
     * Leaves [entry] for [route], returning to the nearest [returnTo] screen below it first, so
     * Back from [route] goes there. Used where a flow finishes on a new screen (a saved bouldering
     * session opens its detail with Back to Bouldering). Ignored if [entry] is no longer on a
     * stack.
     */
    fun replace(from: IosContext, entry: IosEntry, returnTo: IosRoute, route: IosRoute) {
        val stack = stackOf(from) ?: return
        val entries = stack.entries
        val index = entries.indexOfFirst { it.id == entry.id }
        if (index < 0) return
        val target = entries.subList(0, index).lastOrNull { it.route == returnTo }
        stack.popTo(target ?: entries[maxOf(index - 1, 0)])
        pushOnce(stack, route)
    }

    /** The person tapped the tab that is already selected. */
    fun reselect(tab: IosTab) {
        val stack = shell.stack(tab)
        val entries = stack.entries
        if (entries.size > 1) stack.popTo(entries.first())
        else entries.firstOrNull()?.let(shell::scrollToTop)
    }

    /** The person tapped another tab: select it. Its own stack is kept as it was. */
    fun select(tab: IosTab) {
        shell.stack(tab)
        shell.selectedTab = tab
    }

    fun minimiseRecording() {
        if (recordingActive()) shell.minimiseRecording() else shell.closeRecording()
    }

    fun closeOrMinimiseRecording() = minimiseRecording()

    /**
     * Whether a reminder can be shown now without covering or closing what the person is using: the
     * Settings sheet (which may hold unsaved edits) is closed and a recording, if any, is
     * minimised. Otherwise the reminder waits until they close Settings or minimise the run.
     */
    fun canOpenReminder(): Boolean =
        shell.settings == null && (shell.recording == null || shell.recordingMinimised)

    /**
     * Opens a reminder's workout on Home, above whatever Home already shows (nothing is popped, so
     * an editor underneath keeps its draft and Back returns to it), or only selects Home when the
     * workout is [available] no longer. Opening never starts, completes or changes the workout.
     * Returns false, doing nothing, when [canOpenReminder] is false.
     */
    fun openReminder(workoutId: String, available: Boolean): Boolean {
        if (!canOpenReminder()) return false
        select(IosTab.HOME)
        if (available) pushOnce(shell.stack(IosTab.HOME), IosRoute.Calendar(workoutId = workoutId))
        return true
    }

    /**
     * After a restore replaced the session: every screen is rebuilt on the new session. [then] runs
     * once Settings has closed, so an alert it shows is not closed with it.
     */
    fun resetAfterRestore(then: () -> Unit = {}) {
        val reset = {
            if (shell.recording != null) shell.closeRecording()
            for (tab in shell.createdTabs) shell.stack(tab).reset(entry(tab.root))
            then()
        }
        if (shell.settings != null) shell.dismissSettings(reset) else reset()
    }

    private fun openRecording(route: IosRoute.Recording) {
        val existing = shell.recording
        if (existing != null) {
            if (!shell.recordingMinimised) return
            // Never start a second recorder screen while a run is active: return to it.
            if (recordingActive() || existing.entries.firstOrNull()?.route == route) {
                shell.restoreRecording()
                return
            }
            shell.closeRecording { presentRecordingNow(route) }
            return
        }
        presentRecordingNow(route)
    }

    private fun presentRecordingNow(route: IosRoute.Recording) {
        if (shell.settings != null) shell.dismissSettings { shell.presentRecording(entry(route)) }
        else shell.presentRecording(entry(route))
    }

    private fun leave(from: IosContext, then: () -> Unit) =
        when (from) {
            IosContext.Settings -> shell.dismissSettings(then)
            IosContext.Recording -> {
                minimiseRecording()
                then()
            }
            is IosContext.Tab -> then()
        }

    private fun pushOnce(stack: IosStackPort, route: IosRoute) {
        if (stack.entries.lastOrNull()?.route == route) return
        stack.push(entry(route))
    }

    companion object {
        fun tabOf(route: IosRoute): IosTab =
            when (route) {
                IosRoute.Home -> IosTab.HOME
                IosRoute.Plan -> IosTab.PLAN
                IosRoute.Progress -> IosTab.PROGRESS
                IosRoute.StrengthHome -> IosTab.STRENGTH
                is IosRoute.Calendar -> IosTab.CALENDAR
                else -> error("$route is not a tab root")
            }
    }
}
