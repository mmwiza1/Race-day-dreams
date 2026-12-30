@file:OptIn(
    kotlinx.cinterop.ExperimentalForeignApi::class,
    kotlin.experimental.ExperimentalNativeApi::class,
    kotlin.native.runtime.NativeRuntimeApi::class,
    androidx.compose.ui.ExperimentalComposeUiApi::class,
    kotlinx.cinterop.BetaInteropApi::class,
)

package org.racedaydreams.coach.application

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.uikit.OnFocusBehavior
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.ComposeUIViewController
import kotlin.concurrent.AtomicInt
import kotlin.native.ref.WeakReference
import kotlin.native.ref.createCleaner
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.reinterpret
import kotlinx.cinterop.sizeOf
import kotlinx.cinterop.useContents
import kotlinx.cinterop.value
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import org.racedaydreams.coach.*
import org.racedaydreams.coach.theme.DisciplineAppearance
import org.racedaydreams.coach.theme.SharedRaceDayTheme
import org.racedaydreams.coach.theme.roles
import org.racedaydreams.domain.UnitSystem
import org.racedaydreams.domain.settings.AccentColour
import org.racedaydreams.domain.settings.ColourDiscipline
import org.racedaydreams.domain.strength.TechniqueIllustrations
import org.racedaydreams.recording.RecordingFinalisation
import platform.CoreGraphics.CGRectMake
import platform.Foundation.NSProcessInfo
import platform.Foundation.NSTimer
import platform.Foundation.setValue
import platform.UIKit.*
import platform.darwin.*

/**
 * One screen on a native stack: a plain UIKit controller that owns the navigation item (title, bar
 * buttons) and hosts the route's shared Compose content in one child `ComposeUIViewController`.
 *
 * Compose Multiplatform keeps a hosted composition alive while its controller is still attached to
 * the window through its parents (screens under a pushed screen, other tabs' stacks) and disposes
 * it shortly after the controller leaves (popped, or a dismissed sheet). Popped screens are
 * therefore released; covered screens and other tabs keep their state and scroll position.
 */
internal class IosRouteHost(val entry: IosEntry, val context: IosContext) :
    UIViewController(nibName = null, bundle = null) {
    private var content: UIViewController? = null
    internal val scrollRequests = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    @Suppress("unused")
    private val releaseCounter =
        createCleaner(IosShellDiagnostics.hostsReleased) { it.incrementAndGet() }

    init {
        IosShellDiagnostics.hostsCreated.incrementAndGet()
        title = entry.route.title
        navigationItem.largeTitleDisplayMode =
            UINavigationItemLargeTitleDisplayMode.UINavigationItemLargeTitleDisplayModeNever
    }

    fun attach(child: UIViewController) {
        content = child
    }

    /** Tab roots: Settings (hidden during the first-run choice) and Record bar buttons. */
    var settingsItem: UIBarButtonItem? = null
    var recordItem: UIBarButtonItem? = null

    fun showSettings(visible: Boolean) {
        // The first item is the trailing one: Settings at the edge, Record beside it.
        setRightItems(listOfNotNull(settingsItem?.takeIf { visible }, recordItem))
    }

    /** The route's own trailing bar items; a Done item stands in for them while editing. */
    private var rightItems: List<UIBarButtonItem> = emptyList()
    private val editors = LinkedHashMap<Any, () -> Unit>()
    private var keyboardDoneItem: UIBarButtonItem? = null

    fun setRightItems(items: List<UIBarButtonItem>) {
        rightItems = items
        showRightItems()
    }

    /**
     * Part 6C keyboard control: while a text field in this route (or a full-screen dialog over it)
     * has focus, the trailing bar items become a system Done item that hides the keyboard. It keeps
     * every typed value and never saves; the route's own items return with focus.
     */
    fun editing(owner: Any, hide: (() -> Unit)?) {
        if (hide == null) editors.remove(owner) else editors[owner] = hide
        showRightItems()
    }

    private fun showRightItems() {
        val items =
            if (editors.isEmpty()) rightItems
            else listOf(keyboardDoneItem ?: newKeyboardDoneItem().also { keyboardDoneItem = it })
        if (navigationItem.rightBarButtonItems != items)
            navigationItem.setRightBarButtonItems(items, animated = false)
    }

    private fun newKeyboardDoneItem(): UIBarButtonItem {
        // Weak: the bar item must not keep its controller alive.
        val weak = WeakReference(this)
        return UIBarButtonItem(
                UIBarButtonSystemItem.UIBarButtonSystemItemDone,
                primaryAction =
                    UIAction.actionWithHandler { _ ->
                        weak.get()?.editors?.values?.toList()?.forEach { it() }
                    },
            )
            .also { it.accessibilityLabel = "Hide keyboard" }
    }

    override fun viewDidLoad() {
        super.viewDidLoad()
        view.backgroundColor = UIColor.systemBackgroundColor
        val child = content ?: return
        addChildViewController(child)
        child.view.setFrame(view.bounds)
        child.view.autoresizingMask =
            UIViewAutoresizingFlexibleWidth or UIViewAutoresizingFlexibleHeight
        view.addSubview(child.view)
        child.didMoveToParentViewController(this)
    }
}

/** A native navigation stack. Its entries are always read back from UIKit. */
internal class UIKitStack(
    val nav: UINavigationController,
    private val make: (IosEntry) -> UIViewController,
) : IosStackPort {
    override val entries: List<IosEntry>
        get() = nav.viewControllers.mapNotNull { (it as? IosRouteHost)?.entry }

    override fun push(entry: IosEntry) = whenIdle {
        nav.pushViewController(make(entry), animated = true)
    }

    override fun popTo(entry: IosEntry) = whenIdle {
        val target =
            nav.viewControllers.firstOrNull { (it as? IosRouteHost)?.entry?.id == entry.id }
        if (target != null && nav.topViewController != target)
            nav.popToViewController(target as UIViewController, animated = true)
    }

    override fun reset(entry: IosEntry) {
        nav.setViewControllers(listOf(make(entry)), animated = false)
    }

    fun host(entry: IosEntry): IosRouteHost? =
        nav.viewControllers.firstOrNull { (it as? IosRouteHost)?.entry?.id == entry.id }
            as? IosRouteHost

    /** Never change a stack mid-transition (for example during a swipe-back): wait for it. */
    private fun whenIdle(action: () -> Unit) {
        val transition = nav.transitionCoordinator
        if (transition == null) action()
        else transition.animateAlongsideTransition(null) { _ -> action() }
    }
}

/** UI-test-only lifecycle evidence (N23-14). Never shown or exposed in ordinary launches. */
object IosShellDiagnostics {
    val hostsCreated = AtomicInt(0)
    val hostsReleased = AtomicInt(0)
    val compositionsActive = AtomicInt(0)

    /** Native destructive alerts and date-picker sheets presented (Part 6C). */
    val confirmationsPresented = AtomicInt(0)
    val datePickersPresented = AtomicInt(0)

    /** Short native notices presented, such as an unavailable reminder workout (Part 6D). */
    val noticesPresented = AtomicInt(0)

    /** The process memory footprint in MB (`phys_footprint`, as Xcode's memory gauge), or -1. */
    fun footprintMegabytes(): Long = memScoped {
        val info = alloc<task_vm_info_data_t>()
        val count = alloc<mach_msg_type_number_tVar>()
        count.value = (sizeOf<task_vm_info_data_t>() / sizeOf<natural_tVar>()).toUInt()
        val result =
            task_info(mach_task_self_, TASK_VM_INFO.toUInt(), info.ptr.reinterpret(), count.ptr)
        if (result == KERN_SUCCESS) info.phys_footprint.toLong() / (1024 * 1024) else -1
    }
}

/**
 * The native iOS shell (Part 6B): one `UITabBarController` with five `UINavigationController`s,
 * created once, plus the Settings page sheet and the full-screen recording screen. Liquid Glass
 * comes from these system bars on iOS 26 and later; earlier versions show the standard bars.
 */
internal class IosShell(
    private val runtime: IosAppRuntime<AppleCoachSession<Unit>>,
    private val services: IosShellServices,
    private val uiTest: Boolean,
) : IosShellPort {
    lateinit var coordinator: IosNavigationCoordinator
    val root = IosShellRootController()
    private val tabs = UITabBarController()
    private val navs = IosTab.entries.associateWith { UINavigationController() }
    private val stacks =
        navs.mapValues { (tab, nav) -> UIKitStack(nav) { host(it, IosContext.Tab(tab)) } }
    private val tabDelegate = TabDelegate(this)
    private val navigationDelegate = NavigationDelegate(this)
    private var settingsStack: UIKitStack? = null
    private var recordingStack: UIKitStack? = null
    private var minimised = false
    private var diagnosticsTimer: NSTimer? = null
    private var diagnosticsTicks = 0

    /**
     * Bumped after Settings or the recording is presented, minimised or closed (once the animation
     * has finished), so waiting work such as a reminder tap can check again.
     */
    val changes = MutableStateFlow(0)

    private fun changed() {
        changes.value++
    }

    init {
        for ((tab, nav) in navs) {
            nav.tabBarItem =
                UITabBarItem(
                    tab.title,
                    symbol(tab.symbol, tab.fallbackSymbol),
                    tab.ordinal.toLong(),
                )
            nav.tabBarItem.accessibilityLabel = tab.title
            nav.navigationBar.prefersLargeTitles = false
            nav.delegate = navigationDelegate
            tab.barDiscipline?.let { nav.navigationBar.tintColor = accentColour(it, null) }
        }
        tabs.setViewControllers(IosTab.entries.map { navs.getValue(it) }, animated = false)
        tabs.delegate = tabDelegate
        root.tabs = tabs
        root.onReturnToRecording = {
            coordinator.open(IosContext.Tab(selectedTab), IosRoute.Recording())
        }
        if (uiTest) {
            root.showDiagnostics = true
            // Cheap reads only; a collection is requested (not forced on the main thread) every
            // fourth tick so released hosts are counted without stalling the UI tests.
            diagnosticsTimer =
                NSTimer.scheduledTimerWithTimeInterval(3.0, repeats = true) { _ ->
                    if (++diagnosticsTicks % 4 == 0) kotlin.native.runtime.GC.schedule()
                    refreshDiagnostics()
                }
            diagnosticsTimer?.tolerance = 1.0
        }
    }

    /** Creates the first tab's root; the other tabs build theirs when first selected. */
    fun start() {
        stack(IosTab.HOME)
        selectedTab = IosTab.HOME
    }

    // IosShellPort.

    override fun stack(tab: IosTab): IosStackPort {
        val stack = stacks.getValue(tab)
        if (stack.nav.viewControllers.isEmpty()) stack.reset(coordinator.entry(tab.root))
        return stack
    }

    override val createdTabs: Set<IosTab>
        get() = stacks.filterValues { it.nav.viewControllers.isNotEmpty() }.keys

    override var selectedTab: IosTab
        get() = IosTab.entries[tabs.selectedIndex.toInt().coerceIn(0, IosTab.entries.lastIndex)]
        set(value) {
            tabs.selectedIndex = value.ordinal.toULong()
        }

    override fun scrollToTop(entry: IosEntry) {
        stacks.values.firstNotNullOfOrNull { it.host(entry) }?.scrollRequests?.tryEmit(Unit)
    }

    override val settings: IosStackPort?
        get() = settingsStack

    override fun presentSettings(root: IosEntry) {
        val nav = UINavigationController()
        val stack = UIKitStack(nav) { host(it, IosContext.Settings) }
        stack.reset(root)
        nav.navigationBar.prefersLargeTitles = false
        nav.navigationBar.tintColor = accentColour(ColourDiscipline.SETTINGS, null)
        nav.modalPresentationStyle = UIModalPresentationPageSheet
        // Done is the way out. A swipe-down on scrolling Compose content must never close
        // Settings by accident (for example during a backup restore).
        nav.modalInPresentation = true
        settingsStack = stack
        presenter().presentViewController(nav, animated = true) { changed() }
    }

    override fun dismissSettings(then: () -> Unit) {
        val stack = settingsStack ?: return then()
        settingsStack = null
        val done = {
            then()
            changed()
        }
        stack.nav.presentingViewController?.dismissViewControllerAnimated(true) { done() } ?: done()
    }

    override val recording: IosStackPort?
        get() = recordingStack

    override val recordingMinimised: Boolean
        get() = minimised

    override fun presentRecording(root: IosEntry) {
        val nav = UINavigationController()
        val stack = UIKitStack(nav) { host(it, IosContext.Recording) }
        stack.reset(root)
        nav.navigationBar.prefersLargeTitles = false
        nav.modalPresentationStyle = UIModalPresentationFullScreen
        nav.modalInPresentation = true
        recordingStack = stack
        minimised = false
        presenter().presentViewController(nav, animated = true) { changed() }
    }

    override fun minimiseRecording() {
        val nav = recordingStack?.nav ?: return
        if (minimised) return
        minimised = true
        nav.presentingViewController?.dismissViewControllerAnimated(true) {
            // Keep the recording screen attached to the app (not on screen) so its composition,
            // including any command it is running, stays alive until the person returns to it.
            if (recordingStack?.nav == nav && minimised) {
                root.addChildViewController(nav)
                nav.didMoveToParentViewController(root)
                setBannerVisible(true)
            }
            changed()
        }
    }

    override fun restoreRecording() {
        val nav = recordingStack?.nav ?: return
        if (!minimised) return
        nav.willMoveToParentViewController(null)
        nav.removeFromParentViewController()
        minimised = false
        presenter().presentViewController(nav, animated = true) {
            // The control goes once the recording covers it. Removing it while it was still
            // answering the tap could leave an animation running for good (REL-03).
            if (!minimised) setBannerVisible(false)
            changed()
        }
    }

    override fun closeRecording(then: () -> Unit) {
        val nav = recordingStack?.nav ?: return then()
        recordingStack = null
        if (minimised) {
            minimised = false
            nav.willMoveToParentViewController(null)
            nav.removeFromParentViewController()
            setBannerVisible(false)
            then()
            changed()
        } else {
            val done = {
                then()
                changed()
            }
            nav.presentingViewController?.dismissViewControllerAnimated(true) { done() } ?: done()
        }
    }

    /** An informational alert with OK, from the topmost controller (it never closes anything). */
    fun presentNotice(title: String, message: String) {
        val alert =
            UIAlertController.alertControllerWithTitle(title, message, UIAlertControllerStyleAlert)
        alert.addAction(UIAlertAction.actionWithTitle("OK", UIAlertActionStyleDefault, null))
        // A reminder that launched the app can be shown before the shell is in its window; UIKit
        // would then drop the alert, so it waits for the shell to appear.
        root.whenVisible {
            IosShellDiagnostics.noticesPresented.incrementAndGet()
            presentWhenSettled(alert)
        }
    }

    /**
     * UIKit drops an alert shown on a screen that is closing. A file picker or a confirmation can
     * still be closing when the work it started has already finished, so wait for it to go.
     */
    private fun presentWhenSettled(alert: UIAlertController) {
        val top = presenter()
        if (!top.isBeingDismissed() && top !is UIDocumentPickerViewController)
            top.presentViewController(alert, animated = true, completion = null)
        else
            dispatch_after(
                dispatch_time(DISPATCH_TIME_NOW, 100 * NSEC_PER_MSEC.toLong()),
                dispatch_get_main_queue(),
            ) {
                presentWhenSettled(alert)
            }
    }

    // Hosting.

    /** The controller that presents sheets: the topmost presented controller above the shell. */
    private fun presenter(): UIViewController {
        var top: UIViewController = root
        while (true) top = top.presentedViewController ?: return top
    }

    private fun host(entry: IosEntry, context: IosContext): UIViewController {
        val host = IosRouteHost(entry, context)
        val weakHost = WeakReference(host)
        val chrome = HostChrome(weakHost, context)
        val nav = IosScreenNavigator(coordinator, context, entry)
        val bound = (runtime.state.value as? IosAppRuntime.State.Ready)?.generation
        configureBar(host, entry, context)
        host.attach(
            ComposeUIViewController(
                configure = {
                    enableBackGesture = false
                    // The content already keeps clear of the keyboard through its safe-drawing
                    // insets. The default also slid the whole view up, which under a native bar
                    // left the end of a form (such as Save step) unreachable behind the keyboard.
                    onFocusBehavior = OnFocusBehavior.DoNothing
                }
            ) {
                IosHostedRoute(runtime, entry, nav, bound, services, chrome, weakHost)
            }
        )
        return host
    }

    private fun configureBar(host: IosRouteHost, entry: IosEntry, context: IosContext) {
        val item = host.navigationItem
        when {
            context is IosContext.Settings && entry.route == IosRoute.Settings ->
                host.setRightItems(
                    listOf(
                        UIBarButtonItem(
                            UIBarButtonSystemItem.UIBarButtonSystemItemDone,
                            primaryAction =
                                UIAction.actionWithHandler { _ -> coordinator.back(context, entry) },
                        )
                    )
                )
            context is IosContext.Recording && entry.route is IosRoute.Recording ->
                item.leftBarButtonItem = recordingItem(active = false, busy = false, entry)
            entry.route.presentation == IosPresentation.TAB_ROOT && context is IosContext.Tab -> {
                host.settingsItem =
                    UIBarButtonItem(
                            primaryAction =
                                UIAction.actionWithTitle(
                                    "Settings",
                                    image = UIImage.systemImageNamed("gearshape"),
                                    identifier = null,
                                ) { _ ->
                                    coordinator.open(context, IosRoute.Settings)
                                }
                        )
                        .also { it.accessibilityLabel = "Settings" }
                host.recordItem =
                    UIBarButtonItem(
                            primaryAction =
                                UIAction.actionWithTitle(
                                    "Record",
                                    image = null,
                                    identifier = null,
                                ) { _ ->
                                    coordinator.open(context, IosRoute.Recording())
                                }
                        )
                        .also { it.accessibilityLabel = "Record" }
                host.showSettings(true)
            }
        }
    }

    internal fun recordingItem(active: Boolean, busy: Boolean, entry: IosEntry): UIBarButtonItem {
        val title = if (active) "Minimise" else "Close"
        val action =
            UIAction.actionWithTitle(title, image = null, identifier = null) { _ ->
                coordinator.back(IosContext.Recording, entry)
            }
        return UIBarButtonItem(primaryAction = action).also {
            it.image = UIImage.systemImageNamed(if (active) "chevron.down" else "xmark")
            it.accessibilityLabel = if (active) "Minimise recording" else "Close"
            // Finishing or saving runs in this screen: it cannot be minimised or closed meanwhile.
            it.enabled = !busy
        }
    }

    private var accessoryUpdates: Job? = null

    /** Which return control is showing: "native" (iOS 26 accessory), "banner" or "none". */
    internal var returnControl = "none"
        private set

    private fun setBannerVisible(visible: Boolean) {
        val native = IosRecordingAccessories.native
        if (native != null) {
            setAccessoryVisible(native, visible)
            return
        }
        returnControl = if (visible) "banner" else "none"
        root.setRecordingBannerVisible(visible)
        val extra = if (visible) BANNER_SPACE else 0.0
        for (nav in navs.values) nav.additionalSafeAreaInsets =
            UIEdgeInsetsMake(0.0, 0.0, extra, 0.0)
    }

    /**
     * The iOS 26 accessory replaces the banner. Its content follows the recorder's published status
     * (updated by the recorder's own once-a-second tick): no timer or location request of its own.
     * The tab bar controller lays out the accessory and the tabs' safe areas itself.
     */
    private fun setAccessoryVisible(native: IosRecordingAccessory, visible: Boolean) {
        accessoryUpdates?.cancel()
        accessoryUpdates = null
        if (!visible) {
            if (returnControl == "native") native.hide(tabs)
            returnControl = "none"
            return
        }
        val session = runtime.session
        val recorder = session?.recording
        native.show(tabs) { root.onReturnToRecording() }
        returnControl = "native"
        if (recorder == null) return
        accessoryUpdates =
            IosAppRuntime.mainScope().launch {
                combine(
                        recorder.status,
                        recorder.finalisation.state,
                        session.services.operations.state,
                    ) { status, finalisation, state ->
                        RecordingAccessoryContent.of(
                            status,
                            finalisation is RecordingFinalisation.State.Finishing,
                            state.profile?.preferences()?.units() == UnitSystem.IMPERIAL,
                        )
                    }
                    .distinctUntilChanged()
                    .collect {
                        native.update(
                            it.title,
                            it.detail,
                            it.accessibilityLabel,
                            it.accessibilityValue,
                        )
                    }
            }
    }

    private fun finalisationLabel(): String =
        when (runtime.session?.recording?.finalisation?.state?.value) {
            is RecordingFinalisation.State.Finishing -> "finishing"
            is RecordingFinalisation.State.Saved -> "saved"
            is RecordingFinalisation.State.Failed -> "failed"
            else -> "idle"
        }

    internal fun tabOf(controller: UIViewController): IosTab? =
        navs.entries.firstOrNull { it.value == controller }?.key

    internal fun refreshDiagnostics() {
        if (!uiTest) return
        val created = IosShellDiagnostics.hostsCreated.value
        val released = IosShellDiagnostics.hostsReleased.value
        val onStacks =
            (stacks.values + listOfNotNull(settingsStack, recordingStack)).sumOf {
                it.nav.viewControllers.size
            }
        root.setDiagnostics(
            "rdd sessions=${runtime.opened} closed=${runtime.closed} hosts=${created - released} " +
                "onStacks=$onStacks compositions=${IosShellDiagnostics.compositionsActive.value} " +
                "footprintMB=${IosShellDiagnostics.footprintMegabytes()} minimised=$minimised " +
                "returnControl=$returnControl " +
                "finalisation=${finalisationLabel()} " +
                "hrSources=${org.racedaydreams.recording.AppleHeartRateSources.created.value} " +
                "alerts=${IosShellDiagnostics.confirmationsPresented.value} " +
                "datePickers=${IosShellDiagnostics.datePickersPresented.value} " +
                "notices=${IosShellDiagnostics.noticesPresented.value}"
        )
    }

    private class TabDelegate(private val shell: IosShell) :
        NSObject(), UITabBarControllerDelegateProtocol {
        override fun tabBarController(
            tabBarController: UITabBarController,
            shouldSelectViewController: UIViewController,
        ): Boolean {
            val tab = shell.tabOf(shouldSelectViewController) ?: return true
            if (shouldSelectViewController == tabBarController.selectedViewController) {
                // Reselecting: pop to the tab's first screen, or scroll it to the top there.
                shell.coordinator.reselect(tab)
                return false
            }
            shell.stack(tab)
            return true
        }
    }

    private class NavigationDelegate(private val shell: IosShell) :
        NSObject(), UINavigationControllerDelegateProtocol {
        override fun navigationController(
            navigationController: UINavigationController,
            didShowViewController: UIViewController,
            animated: Boolean,
        ) {
            shell.refreshDiagnostics()
        }
    }

    companion object {
        fun symbol(name: String, fallback: String): UIImage? =
            UIImage.systemImageNamed(name) ?: UIImage.systemImageNamed(fallback)
    }
}

/** Bar changes requested by a screen. Holds its host weakly so content never keeps it alive. */
private class HostChrome(
    private val host: WeakReference<IosRouteHost>,
    private val context: IosContext,
) : IosChrome {
    override fun setSettingsAvailable(available: Boolean) {
        host.get()?.showSettings(available)
    }

    override fun setRecordingState(active: Boolean, busy: Boolean) {
        val target = host.get() ?: return
        val shell = IosShellHolder.shell ?: return
        if (context is IosContext.Recording)
            target.navigationItem.leftBarButtonItem =
                shell.recordingItem(active, busy, target.entry)
    }

    fun applyAccents(colours: Map<ColourDiscipline, AccentColour>) {
        val target = host.get() ?: return
        val discipline =
            when (context) {
                IosContext.Settings -> ColourDiscipline.SETTINGS
                is IosContext.Tab -> context.tab.barDiscipline
                IosContext.Recording -> null
            } ?: return
        target.navigationController?.navigationBar?.tintColor =
            accentColour(discipline, colours[discipline])
    }
}

/** The shell, for the few UIKit callbacks that need it (one shell per process). */
internal object IosShellHolder {
    var shell: IosShell? = null
}

/** Bar tint for [discipline]: the person's chosen accent, else its default, in light and dark. */
internal fun accentColour(discipline: ColourDiscipline, chosen: AccentColour?): UIColor {
    val colour =
        chosen
            ?: when (discipline) {
                ColourDiscipline.PROGRESS -> AccentColour.GREEN
                ColourDiscipline.SETTINGS -> AccentColour.AMBER
                ColourDiscipline.STRENGTH -> AccentColour.VIOLET
                ColourDiscipline.BOULDERING -> AccentColour.PLUM
                ColourDiscipline.RUNNING -> AccentColour.BLUE
            }
    val light = colour.roles(dark = false).primary.toUIColor()
    val dark = colour.roles(dark = true).primary.toUIColor()
    return UIColor.colorWithDynamicProvider { traits ->
        if (traits?.userInterfaceStyle == UIUserInterfaceStyle.UIUserInterfaceStyleDark) dark
        else light
    }
}

private fun Color.toUIColor(): UIColor =
    UIColor.colorWithRed(red.toDouble(), green.toDouble(), blue.toDouble(), alpha.toDouble())

/** The Compose content of one hosted route, bound to the runtime's session. */
@Composable
private fun IosHostedRoute(
    runtime: IosAppRuntime<AppleCoachSession<Unit>>,
    entry: IosEntry,
    nav: IosScreenNavigator,
    bound: Int?,
    services: IosShellServices,
    chrome: HostChrome,
    host: WeakReference<IosRouteHost>,
) {
    DisposableEffect(Unit) {
        IosShellDiagnostics.compositionsActive.incrementAndGet()
        onDispose { IosShellDiagnostics.compositionsActive.decrementAndGet() }
    }
    SharedRaceDayTheme {
        val runtimeState by runtime.state.collectAsState()
        Surface(Modifier.fillMaxSize()) {
            // The native bars are outside Compose: keep content clear of them, the status bar,
            // the home indicator and the keyboard, as the 0.22 root did for its own chrome.
            Box(Modifier.fillMaxSize().safeDrawingPadding()) {
                when (val current = runtimeState) {
                    is IosAppRuntime.State.Ready -> {
                        val presenter = host.get()
                        if ((bound != null && current.generation != bound) || presenter == null) {
                            // A screen from before a restore never touches the replaced session.
                            CoachPage { Text("Opening restored data…") }
                        } else {
                            val session = current.session
                            val state by session.services.operations.state.collectAsState()
                            LaunchedEffect(state.disciplineColours) {
                                chrome.applyAccents(state.disciplineColours)
                            }
                            DisciplineAppearance(
                                state.disciplineColours,
                                entry.route.discipline,
                                Modifier.fillMaxSize(),
                            ) {
                                val presentation =
                                    remember(presenter) {
                                        val weak = WeakReference<UIViewController>(presenter)
                                        Triple(
                                            IosConfirmations(weak),
                                            IosDateInput(weak),
                                            IosKeyboardEditing(WeakReference(presenter)),
                                        )
                                    }
                                CompositionLocalProvider(
                                    LocalHostProvidesNavigation provides true,
                                    LocalTypedDrafts provides AppleTypedDrafts,
                                    org.racedaydreams.coach.LocalExerciseThumbnail provides
                                        { exercise ->
                                            AppleGuidanceImage(
                                                TechniqueIllustrations.forExercise(exercise),
                                                Modifier.size(56.dp),
                                                decorative = true,
                                            ) {}
                                        },
                                    LocalHostScrollToTopRequests provides presenter.scrollRequests,
                                    LocalHostConfirmations provides presentation.first,
                                    LocalHostDateInput provides presentation.second,
                                    LocalHostKeyboardEditing provides presentation.third,
                                ) {
                                    // Focus in the route turns on the native Done bar item;
                                    // the layout is exactly the route's own.
                                    Box(Modifier.fillMaxSize().hostKeyboardDone()) {
                                        IosRouteScreen(
                                            entry.route,
                                            session,
                                            nav,
                                            presenter,
                                            services,
                                            chrome,
                                        )
                                    }
                                }
                            }
                        }
                    }
                    IosAppRuntime.State.Opening ->
                        CoachPage {
                            CoachHeading("Race Day Dreams")
                            Text("Opening local training data…")
                        }
                    is IosAppRuntime.State.Failed ->
                        CoachPage {
                            CoachHeading("Race Day Dreams")
                            Text(current.message)
                            CoachButton("Try again") { runtime.retry() }
                        }
                    IosAppRuntime.State.Restoring -> CoachPage { Text("Restoring app data…") }
                    IosAppRuntime.State.Deleting -> CoachPage { Text("Deleting app data…") }
                }
            }
        }
    }
}

/**
 * The window's root: holds the tab bar controller and, while a recording is minimised, keeps the
 * recording screen attached (off screen) and shows the "Return to recording" banner.
 */
internal class IosShellRootController : UIViewController(nibName = null, bundle = null) {
    var tabs: UITabBarController? = null
    var onReturnToRecording: () -> Unit = {}
    var showDiagnostics = false
    private val banner = UIButton.buttonWithType(UIButtonTypeSystem)
    private val diagnostics = UILabel()
    private val bannerTarget = BannerTarget { onReturnToRecording() }
    private val untilVisible = mutableListOf<() -> Unit>()

    /** Runs [action] now if the shell is in a window, otherwise once it first appears. */
    fun whenVisible(action: () -> Unit) {
        if (isViewLoaded() && view.window != null) action() else untilVisible += action
    }

    override fun viewDidLoad() {
        super.viewDidLoad()
        view.backgroundColor = UIColor.systemBackgroundColor
        val tabs = checkNotNull(tabs)
        addChildViewController(tabs)
        tabs.view.setFrame(view.bounds)
        tabs.view.autoresizingMask =
            UIViewAutoresizingFlexibleWidth or UIViewAutoresizingFlexibleHeight
        view.addSubview(tabs.view)
        tabs.didMoveToParentViewController(this)

        banner.setTitle("Recording in progress · Return", forState = UIControlStateNormal)
        banner.titleLabel?.font = UIFont.preferredFontForTextStyle(UIFontTextStyleHeadline)
        banner.titleLabel?.adjustsFontForContentSizeCategory = true
        banner.setTitleColor(UIColor.whiteColor, forState = UIControlStateNormal)
        // White headline text on systemRed is about 3.5:1. Apple's increased-contrast red
        // (#D70015) gives 5.4:1 in light and dark, above the 4.5:1 that 17 pt text needs.
        banner.backgroundColor =
            UIColor.colorWithRed(red = 0xD7 / 255.0, green = 0.0, blue = 0x15 / 255.0, alpha = 1.0)
        banner.layer.cornerRadius = 14.0
        banner.accessibilityLabel = "Return to recording"
        banner.accessibilityHint = "A run is being recorded."
        banner.hidden = true
        banner.addTarget(
            bannerTarget,
            platform.objc.sel_registerName("tap"),
            UIControlEventTouchUpInside,
        )
        view.addSubview(banner)

        if (showDiagnostics) {
            diagnostics.alpha = 0.02
            diagnostics.setFrame(CGRectMake(0.0, 0.0, 2.0, 2.0))
            // UIView adopts the identification protocol in an Objective-C category, which the
            // Kotlin cast does not see (the cast threw at launch): set it by key-value coding.
            diagnostics.setValue("rdd-shell-diagnostics", forKey = "accessibilityIdentifier")
            diagnostics.isAccessibilityElement = true
            view.addSubview(diagnostics)
        }
    }

    override fun viewDidLayoutSubviews() {
        super.viewDidLayoutSubviews()
        val tabBar = tabs?.tabBar ?: return
        val bounds = view.bounds.useContents { size.width to size.height }
        val barTop = tabBar.convertRect(tabBar.bounds, toView = view).useContents { origin.y }
        val bottomInset = view.safeAreaInsets.useContents { bottom }
        // iPhone: just above the tab bar. iPad (tab bar at the top): above the home indicator.
        val bottom = if (barTop > bounds.second / 2) barTop else bounds.second - bottomInset
        val height = 48.0
        banner.setFrame(CGRectMake(16.0, bottom - height - 8.0, bounds.first - 32.0, height))
    }

    override fun viewDidAppear(animated: Boolean) {
        super.viewDidAppear(animated)
        val waiting = untilVisible.toList()
        untilVisible.clear()
        waiting.forEach { it() }
        // UI tests only: capture review screenshots in dark mode. A home-screen launch never has
        // this environment, so the person's own appearance setting is always followed.
        if (
            showDiagnostics &&
                NSProcessInfo.processInfo.environment["RDD_UI_TEST_APPEARANCE"] == "dark"
        ) {
            view.window?.overrideUserInterfaceStyle = UIUserInterfaceStyle.UIUserInterfaceStyleDark
        }
    }

    fun setRecordingBannerVisible(visible: Boolean) {
        banner.hidden = !visible
        view.setNeedsLayout()
        UIAccessibilityPostNotification(
            UIAccessibilityLayoutChangedNotification,
            if (visible) banner else null,
        )
    }

    fun setDiagnostics(text: String) {
        if (diagnostics.text == text) return
        diagnostics.text = text
        diagnostics.accessibilityLabel = text
    }
}

/** Content space kept clear for the recording banner while it shows. */
internal const val BANNER_SPACE = 56.0

/** Target-action receiver for the banner (UIControl needs an Objective-C selector). */
private class BannerTarget(private val action: () -> Unit) : NSObject() {
    @kotlinx.cinterop.ObjCAction fun tap() = action()
}

/** True in UI-test launches only (the test names a separate database through the environment). */
internal fun isUiTestLaunch(): Boolean =
    NSProcessInfo.processInfo.environment["RDD_UI_TEST_DATABASE"] != null
