package org.racedaydreams.coach

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import org.racedaydreams.domain.coaching.PlanVersion

/**
 * H22-02: a scheduled-workout reminder opens that workout.
 *
 * Each workout has its own explicit activity intent. Android ignores extras when it matches
 * pending intents, so the workout identity is carried in the intent data, which is part of the
 * match; the request code is also per workout. The activity consumes the request once, and
 * [route] resolves it against the current plan only after the app state has loaded. A reminder
 * never starts recording, completes a workout or changes the plan.
 */
object ReminderNavigation {
    const val ACTION_OPEN_WORKOUT = "org.racedaydreams.OPEN_WORKOUT_REMINDER"
    private const val SCHEME = "rdd-reminder-open"
    private const val AUTHORITY = "workout"

    /** The existing workout destination route; also used by Today, Plan and Calendar. */
    fun workoutRoute(workoutId: String) = "workout/${Uri.encode(workoutId)}"

    @JvmStatic
    fun intent(context: Context, workoutId: String): Intent =
        Intent(context, CoachActivity::class.java)
            .setAction(ACTION_OPEN_WORKOUT)
            .setData(Uri.Builder().scheme(SCHEME).authority(AUTHORITY).appendPath(workoutId).build())
            // Delivered to the existing activity (onNewIntent) instead of stacking a second one.
            .addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
            )

    /** The notification's content intent: distinct and immutable for each workout. */
    @JvmStatic
    fun pendingIntent(context: Context, workoutId: String): PendingIntent =
        PendingIntent.getActivity(
            context,
            workoutId.hashCode(),
            intent(context, workoutId),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

    /**
     * The requested workout ID, once. The intent is neutralised so a recreated activity or an
     * ordinary later foreground transition does not replay it.
     */
    @JvmStatic
    fun consume(intent: Intent?): String? {
        if (intent == null || intent.action != ACTION_OPEN_WORKOUT) return null
        val data = intent.data
        val id =
            data
                ?.takeIf { it.scheme == SCHEME && it.authority == AUTHORITY }
                ?.pathSegments
                ?.singleOrNull()
                ?.takeIf { it.isNotBlank() }
        intent.action = Intent.ACTION_MAIN
        intent.data = null
        return id
    }

    /**
     * The workout's current destination when the active plan still contains it (it may have been
     * completed, moved or adjusted; the destination shows its current state), or null when it was
     * replaced or removed, so the caller falls back to Today. Never another workout.
     */
    fun route(plan: PlanVersion?, workoutId: String): String? =
        plan?.plan()?.workouts()?.firstOrNull { it.id() == workoutId }?.let { workoutRoute(it.id()) }

    const val UNAVAILABLE =
        "The workout from that reminder is no longer in your current plan. Here is today instead."
}
