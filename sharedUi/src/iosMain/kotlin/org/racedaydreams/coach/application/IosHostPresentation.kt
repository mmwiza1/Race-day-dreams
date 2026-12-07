@file:OptIn(kotlin.experimental.ExperimentalNativeApi::class)

package org.racedaydreams.coach.application

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlin.native.ref.WeakReference
import org.racedaydreams.coach.CoachTextInput
import org.racedaydreams.coach.HostConfirmationRequest
import org.racedaydreams.coach.HostConfirmations
import org.racedaydreams.coach.HostDateInput
import org.racedaydreams.coach.LocalHostDateInput
import org.racedaydreams.coach.isoDateOrNull
import org.racedaydreams.coach.isoDateText
import org.racedaydreams.domain.time.CalendarDates
import platform.Foundation.NSCalendar
import platform.Foundation.NSCalendarIdentifierGregorian
import platform.Foundation.NSCalendarUnitDay
import platform.Foundation.NSCalendarUnitMonth
import platform.Foundation.NSCalendarUnitYear
import platform.Foundation.NSDate
import platform.Foundation.NSDateComponents
import platform.Foundation.NSDateFormatter
import platform.Foundation.NSDateFormatterMediumStyle
import platform.Foundation.NSDateFormatterNoStyle
import platform.Foundation.NSLocale
import platform.Foundation.NSTimeZone
import platform.Foundation.currentLocale
import platform.Foundation.localTimeZone
import platform.Foundation.timeZoneForSecondsFromGMT
import platform.UIKit.*

/** The controller to present from: the topmost controller already presented above [base]. */
internal fun topmostPresenter(base: UIViewController): UIViewController {
    var top = base
    while (true) {
        val next = top.presentedViewController ?: return top
        // A controller on its way out cannot present; stay on the one beneath it.
        if (next.isBeingDismissed()) return top
        top = next
    }
}

/**
 * Destructive confirmations as UIAlertController, presented from the topmost controller above the
 * route's host. The host is held weakly so a pending alert never keeps a popped screen alive.
 */
internal class IosConfirmations(private val host: WeakReference<UIViewController>) :
    HostConfirmations {
    override fun present(
        request: HostConfirmationRequest,
        onConfirm: () -> Unit,
        onCancel: () -> Unit,
    ): () -> Unit {
        val once = IosOnce()
        val alert =
            UIAlertController.alertControllerWithTitle(
                request.title,
                request.message,
                UIAlertControllerStyleAlert,
            )
        alert.addAction(
            UIAlertAction.actionWithTitle(request.cancel, UIAlertActionStyleCancel) { _ ->
                once.run(onCancel)
            }
        )
        alert.addAction(
            UIAlertAction.actionWithTitle(request.confirm, UIAlertActionStyleDestructive) { _ ->
                once.run(onConfirm)
            }
        )
        val base = host.get()
        if (base?.viewIfLoaded?.window == null) {
            // Not on screen (a covered tab or a screen being removed): nothing can be confirmed.
            once.run(onCancel)
        } else {
            IosShellDiagnostics.confirmationsPresented.incrementAndGet()
            topmostPresenter(base).presentViewController(alert, animated = true, completion = null)
        }
        return {
            // Withdrawn while still unanswered (the screen left): close it without either action.
            if (once.claim() && alert.presentingViewController != null && !alert.isBeingDismissed())
                alert.dismissViewControllerAnimated(false, completion = null)
        }
    }
}

/** Lets exactly one of several callbacks run, once. Only used on the main thread. */
internal class IosOnce {
    private var done = false

    /** True the first time only. */
    fun claim(): Boolean {
        if (done) return false
        done = true
        return true
    }

    fun run(action: () -> Unit) {
        if (claim()) action()
    }
}

/**
 * Date-only values for UIKit. The picker works in UTC on the Gregorian calendar, so a stored
 * `YYYY-MM-DD` is shown and returned as exactly that day whatever the device's time zone or a
 * daylight-saving change; the device locale still decides how the date reads.
 */
internal object IosDateOnly {
    val utc: NSTimeZone = NSTimeZone.timeZoneForSecondsFromGMT(0)

    fun calendar(zone: NSTimeZone = utc): NSCalendar =
        NSCalendar(calendarIdentifier = NSCalendarIdentifierGregorian)!!.also { it.timeZone = zone }

    /** Noon UTC on the ISO day, or null when [iso] is not one valid date. */
    fun toDate(iso: String): NSDate? {
        val date = isoDateOrNull(iso) ?: return null
        val parts = NSDateComponents()
        parts.year = date.getYear().toLong()
        parts.month = date.getMonthValue().toLong()
        parts.day = date.getDayOfMonth().toLong()
        parts.hour = 12
        return calendar().dateFromComponents(parts)
    }

    /** The ISO day of [date] as the picker shows it. */
    fun toIso(date: NSDate): String = dayIn(calendar(), date)

    /** Today on the device's own calendar day (or [zone]'s), as ISO text. */
    fun today(zone: NSTimeZone = NSTimeZone.localTimeZone, now: NSDate = NSDate()): String =
        dayIn(calendar(zone), now)

    /** The date as the device's locale writes it (medium style), or null when not a valid date. */
    fun label(iso: String, locale: NSLocale = NSLocale.currentLocale): String? {
        val date = toDate(iso) ?: return null
        val formatter = NSDateFormatter()
        formatter.calendar = calendar()
        formatter.timeZone = utc
        formatter.locale = locale
        formatter.dateStyle = NSDateFormatterMediumStyle
        formatter.timeStyle = NSDateFormatterNoStyle
        return formatter.stringFromDate(date)
    }

    private fun dayIn(calendar: NSCalendar, date: NSDate): String {
        val parts =
            calendar.components(
                NSCalendarUnitYear or NSCalendarUnitMonth or NSCalendarUnitDay,
                date,
            )
        return CalendarDates.of(parts.year.toInt(), parts.month.toInt(), parts.day.toInt())
            .isoDateText()
    }
}

/**
 * Date fields as a Compose button that opens a native UIDatePicker sheet with Cancel and Done (and
 * Clear for optional dates). Only Done or Clear change the value; Cancel and swiping the sheet away
 * leave it as it was.
 */
internal class IosDateInput(private val host: WeakReference<UIViewController>) : HostDateInput {
    @Composable
    override fun Field(
        label: String,
        value: String,
        onChange: (String) -> Unit,
        optional: Boolean,
        enabled: Boolean,
    ) {
        val change by rememberUpdatedState(onChange)
        val sheet = remember { IosDateSheetSlot() }
        val focus = LocalFocusManager.current
        val shown = IosDateOnly.label(value) ?: value.ifBlank { "Not set" }
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            OutlinedButton(
                onClick = {
                    focus.clearFocus()
                    val base = host.get() ?: return@OutlinedButton
                    sheet.present(base, label, value, optional) { change(it) }
                },
                enabled = enabled,
                modifier =
                    Modifier.fillMaxWidth().heightIn(min = 48.dp).semantics {
                        contentDescription = "$label, $shown"
                    },
            ) {
                // VoiceOver reads the button's description once, not the visible text as well.
                Text("$label: $shown", modifier = Modifier.fillMaxWidth().clearAndSetSemantics {})
            }
            if (optional && value.isNotBlank() && enabled)
                TextButton(onClick = { change("") }, modifier = Modifier.heightIn(min = 44.dp)) {
                    Text("Clear date")
                }
        }
    }
}

/** One field's picker sheet: never presented twice while it is showing. */
private class IosDateSheetSlot {
    private var showing: WeakReference<UIViewController>? = null

    fun present(
        base: UIViewController,
        label: String,
        value: String,
        optional: Boolean,
        choose: (String) -> Unit,
    ) {
        if (showing?.get()?.presentingViewController != null) return
        if (base.viewIfLoaded?.window == null) return
        val once = IosOnce()
        val picker = UIDatePicker()
        picker.datePickerMode = UIDatePickerMode.UIDatePickerModeDate
        picker.preferredDatePickerStyle = UIDatePickerStyle.UIDatePickerStyleInline
        picker.calendar = IosDateOnly.calendar()
        picker.timeZone = IosDateOnly.utc
        picker.locale = NSLocale.currentLocale
        picker.date = IosDateOnly.toDate(value) ?: IosDateOnly.toDate(IosDateOnly.today())!!
        picker.accessibilityLabel = label
        picker.translatesAutoresizingMaskIntoConstraints = false

        val content = UIViewController(nibName = null, bundle = null)
        content.title = label
        val view = content.view
        view.backgroundColor = UIColor.systemBackgroundColor
        // Scrolls when Dynamic Type or a short window needs more room than the sheet has.
        val scroll = UIScrollView()
        scroll.translatesAutoresizingMaskIntoConstraints = false
        view.addSubview(scroll)
        val stack = UIStackView()
        stack.axis = UILayoutConstraintAxisVertical
        stack.spacing = 12.0
        stack.translatesAutoresizingMaskIntoConstraints = false
        scroll.addSubview(stack)
        stack.addArrangedSubview(picker)
        val nav = UINavigationController(rootViewController = content)
        fun close(then: () -> Unit) {
            if (!once.claim()) return
            nav.presentingViewController?.dismissViewControllerAnimated(true, completion = null)
            then()
        }
        if (optional && value.isNotBlank()) {
            val clear =
                UIButton.systemButtonWithPrimaryAction(
                    UIAction.actionWithTitle("Clear date", image = null, identifier = null) { _ ->
                        close { choose("") }
                    }
                )
            clear.tintColor = UIColor.systemRedColor
            stack.addArrangedSubview(clear)
        }
        val guide = view.safeAreaLayoutGuide
        NSLayoutConstraint.activateConstraints(
            listOf(
                scroll.topAnchor.constraintEqualToAnchor(guide.topAnchor),
                scroll.bottomAnchor.constraintEqualToAnchor(guide.bottomAnchor),
                scroll.leadingAnchor.constraintEqualToAnchor(guide.leadingAnchor),
                scroll.trailingAnchor.constraintEqualToAnchor(guide.trailingAnchor),
                stack.topAnchor.constraintEqualToAnchor(
                    scroll.contentLayoutGuide.topAnchor,
                    constant = 8.0,
                ),
                stack.bottomAnchor.constraintEqualToAnchor(
                    scroll.contentLayoutGuide.bottomAnchor,
                    constant = -16.0,
                ),
                stack.leadingAnchor.constraintEqualToAnchor(
                    scroll.frameLayoutGuide.leadingAnchor,
                    constant = 16.0,
                ),
                stack.trailingAnchor.constraintEqualToAnchor(
                    scroll.frameLayoutGuide.trailingAnchor,
                    constant = -16.0,
                ),
            )
        )
        content.navigationItem.leftBarButtonItem =
            UIBarButtonItem(
                UIBarButtonSystemItem.UIBarButtonSystemItemCancel,
                primaryAction = UIAction.actionWithHandler { _ -> close {} },
            )
        content.navigationItem.rightBarButtonItem =
            UIBarButtonItem(
                UIBarButtonSystemItem.UIBarButtonSystemItemDone,
                primaryAction =
                    UIAction.actionWithHandler { _ ->
                        val chosen = IosDateOnly.toIso(picker.date)
                        close { choose(chosen) }
                    },
            )
        nav.modalPresentationStyle = UIModalPresentationPageSheet
        nav.sheetPresentationController?.let {
            it.detents =
                listOf(
                    UISheetPresentationControllerDetent.mediumDetent(),
                    UISheetPresentationControllerDetent.largeDetent(),
                )
            it.prefersGrabberVisible = true
        }
        showing = WeakReference(nav)
        IosShellDiagnostics.datePickersPresented.incrementAndGet()
        topmostPresenter(base).presentViewController(nav, animated = true, completion = null)
    }
}

/** Provided to full-screen dialogs (one stable instance, so providing it never recomposes). */
internal val iosKeyboardDone: @Composable () -> Unit = { IosKeyboardDoneBar() }

/**
 * A date-only field on an iOS screen: the native picker inside a hosted route, or the typed
 * `YYYY-MM-DD` field ([typedLabel]) anywhere without a host.
 */
@Composable
internal fun AppleDateField(
    label: String,
    typedLabel: String,
    value: String,
    onChange: (String) -> Unit,
    optional: Boolean = false,
    enabled: Boolean = true,
) {
    val host = LocalHostDateInput.current
    if (host == null) CoachTextInput(typedLabel, value, onChange)
    else host.Field(label, value, onChange, optional, enabled)
}

/**
 * The keyboard's Done control: a bar right above the keyboard while it is showing. Compose
 * Multiplatform 1.8 cannot attach a UIKit input accessory view to its text fields, so this is the
 * smallest reliable equivalent. It hides the keyboard and keeps every typed value; it never saves.
 */
@Composable
internal fun IosKeyboardDoneBar() {
    // State, not timing: the bar exists exactly while the keyboard occupies the window.
    if (WindowInsets.ime.getBottom(LocalDensity.current) == 0) return
    val focus = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    Surface(color = MaterialTheme.colorScheme.surfaceContainer) {
        Column {
            HorizontalDivider()
            Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), Arrangement.End) {
                TextButton(
                    onClick = {
                        focus.clearFocus()
                        keyboard?.hide()
                    },
                    modifier =
                        Modifier.heightIn(min = 44.dp).semantics {
                            contentDescription = "Hide keyboard"
                        },
                ) {
                    Text("Done")
                }
            }
        }
    }
}
