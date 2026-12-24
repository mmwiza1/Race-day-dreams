package org.racedaydreams.health

import androidx.health.connect.client.changes.Change
import androidx.health.connect.client.changes.DeletionChange
import androidx.health.connect.client.changes.UpsertionChange
import androidx.health.connect.client.records.DistanceRecord
import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.records.HeartRateRecord
import java.time.Instant
import org.racedaydreams.domain.health.HealthExports
import org.racedaydreams.domain.activity.ActivityRecord

/** Ordered changes behind a single staged transaction. No provider I/O occurs here. */
internal class RunChanges(
    previous: HealthConnectRunCheckpoint?,
    private val existing: Map<String, ActivityRecord>,
) {
    val sessions = linkedMapOf<String, ExerciseSessionRecord>()
    val deleted = linkedSetOf<String>()
    val observations = previous?.observations.orEmpty().toMutableMap()
    val deferred = previous?.deferredSessions.orEmpty().toMutableMap()
    private val changed = mutableMapOf<String, MutableSet<MetricObservation>>()
    private val unlocated = mutableMapOf<String, MutableSet<RunMetric>>()
    private val untyped = mutableSetOf<RunMetric>()

    /**
     * Provider records this import could not use, by sanitised reason. Since 0.26.1 a malformed or
     * unexpected record is skipped and counted rather than failing the whole import: one record
     * must never block every later check (USER-BUG-001).
     */
    val rejections = linkedMapOf<String, Int>()
    val counts = linkedMapOf<String, Int>()

    private fun reject(reason: String) {
        rejections[reason] = (rejections[reason] ?: 0) + 1
    }

    private fun count(name: String) {
        counts[name] = (counts[name] ?: 0) + 1
    }

    fun resetForSnapshot(metrics: Set<RunMetric>) {
        observations.clear()
        // Expiry or a scope change can hide edits to any retained measurement. Full history
        // authorization can repair older rows; otherwise the obligation stays in the checkpoint.
        untyped.addAll(metrics)
    }

    fun apply(change: Change, now: Instant) {
        when (change) {
            is DeletionChange -> {
                count("deletionChanges")
                val id = change.recordId
                val stagedWorkout = sessions.remove(id)
                val futureWorkout = deferred.remove(id)
                val observation = observations.remove(id)
                if (id in existing) deleted.add(id)
                else if (observation != null) markChanged(observation)
                else if (stagedWorkout == null && futureWorkout == null)
                    untyped.addAll(RunMetric.entries)
            }
            is UpsertionChange ->
                when (val record = change.record) {
                    is ExerciseSessionRecord -> {
                        count("sessionChanges")
                        session(record, now)
                    }
                    is DistanceRecord ->
                        metric(
                            record.metadata.id,
                            MetricObservation(
                                RunMetric.DISTANCE,
                                record.metadata.dataOrigin.packageName,
                                record.startTime,
                                record.endTime,
                            ),
                        )
                    is HeartRateRecord ->
                        metric(
                            record.metadata.id,
                            MetricObservation(
                                RunMetric.HEART_RATE,
                                record.metadata.dataOrigin.packageName,
                                record.startTime,
                                record.endTime,
                            ),
                        )
                }
        }
    }

    fun session(record: ExerciseSessionRecord, now: Instant) {
        val id = record.metadata.id
        val writer = record.metadata.dataOrigin.packageName
        val knownWriter = existing[id]?.source()?.originPackage()?.takeIf { it.isNotBlank() }
        count("sessionsSeen")
        if (writer.isBlank()) {
            // Without a writer the run cannot be matched to its own distance or heart rate.
            reject("session-without-writer")
            return
        }
        if (knownWriter != null && knownWriter != writer) {
            // Keep the previously imported run unchanged rather than adopting another writer.
            reject("session-writer-changed")
            return
        }
        sessions.remove(id)
        deferred.remove(id)
        if (
            writer == "org.racedaydreams" ||
                HealthExports.owns(record.metadata.clientRecordId) ||
                record.exerciseType !in
                    setOf(
                        ExerciseSessionRecord.EXERCISE_TYPE_RUNNING,
                        ExerciseSessionRecord.EXERCISE_TYPE_RUNNING_TREADMILL,
                    )
        ) {
            count(if (writer == "org.racedaydreams") "ownSessionsIgnored" else "otherExerciseTypes")
            if (id in existing) deleted.add(id)
        } else if (record.endTime > now) {
            if (deferred.size >= HealthConnectRunCheckpoint.MAX_DEFERRED) {
                reject("deferred-limit")
                return
            }
            count("runsEndingInFuture")
            deferred[id] = record.endTime
        } else {
            count("runningSessions")
            sessions[id] = record
            deleted.remove(id)
        }
    }

    private fun metric(id: String, observation: MetricObservation) {
        count(if (observation.metric == RunMetric.DISTANCE) "distanceChanges" else "heartRateChanges")
        if (observation.writer.isBlank()) {
            // Cannot belong to any imported run: run metrics are always matched by writer.
            reject("metric-without-writer")
            return
        }
        // Health Connect permits a heart-rate series whose single sample has start == end
        // (distance intervals must be positive). 0.21–0.26 rejected these and failed every
        // later import; they are valid and overlap a run when the instant falls inside it.
        val instant = observation.end == observation.start
        if (instant && observation.metric == RunMetric.HEART_RATE) count("instantHeartRate")
        if (observation.end < observation.start || instant && observation.metric != RunMetric.HEART_RATE) {
            reject("metric-invalid-interval")
            // Its location is unknown, so refresh this metric for the writer's affected runs.
            unlocated.getOrPut(observation.writer) { mutableSetOf() }.add(observation.metric)
            return
        }
        val prior = observations.remove(id)
        if (prior == null) {
            // The feed cannot distinguish an insert from an edit to an older unknown interval.
            // Never assume the old measurement was inside its new interval.
            unlocated.getOrPut(observation.writer) { mutableSetOf() }.add(observation.metric)
        } else {
            if (prior.writer != observation.writer || prior.metric != observation.metric)
                reject("metric-identity-changed")
            markChanged(prior)
        }
        markChanged(observation)
        observations[id] = observation
        if (observations.size > HealthConnectRunCheckpoint.MAX_OBSERVATIONS)
            observations.remove(observations.keys.first())
    }

    private fun markChanged(observation: MetricObservation) {
        changed.getOrPut(observation.writer) { mutableSetOf() }.add(observation)
    }

    fun affectedMetrics(run: ActivityRecord): Set<RunMetric> = buildSet {
        addAll(untyped)
        val writer = run.source().originPackage()
        addAll(unlocated[writer].orEmpty())
        for (observation in changed[writer].orEmpty()) {
            if (observation.metric !in this && observation.overlaps(run)) add(observation.metric)
        }
    }
}
