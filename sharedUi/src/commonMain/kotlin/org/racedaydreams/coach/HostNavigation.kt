package org.racedaydreams.coach

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.staticCompositionLocalOf
import kotlinx.coroutines.flow.Flow

/**
 * True when the host draws native navigation around this screen (the iOS navigation bar with its
 * system Back button and swipe-back). Shared screens then leave out an in-content control that only
 * returns to the previous screen, so iOS does not show two Back buttons.
 *
 * The default is false, so Android and any host that does not opt in keep every existing control.
 * Controls that move between sections inside one screen ("Back to Gym Now", "Saved drafts") are not
 * host navigation and stay visible on every platform.
 */
val LocalHostProvidesNavigation = staticCompositionLocalOf { false }

/**
 * Scroll-to-top requests from the host, for example when the person taps the tab they are already
 * on while it shows its first screen. Null (the default, and always on Android) means no requests.
 */
val LocalHostScrollToTopRequests = staticCompositionLocalOf<Flow<Unit>?> { null }

/** Scrolls [state] back to the top on each host request. Does nothing without a host flow. */
@Composable
internal fun HostScrollToTop(state: ScrollState) {
    val requests = LocalHostScrollToTopRequests.current ?: return
    LaunchedEffect(requests, state) { requests.collect { state.animateScrollTo(0) } }
}

/** [HostScrollToTop] for a lazy list. */
@Composable
internal fun HostScrollToTop(state: LazyListState) {
    val requests = LocalHostScrollToTopRequests.current ?: return
    LaunchedEffect(requests, state) { requests.collect { state.animateScrollToItem(0) } }
}
