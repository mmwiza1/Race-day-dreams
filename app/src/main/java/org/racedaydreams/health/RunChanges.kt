package org.racedaydreams.health

import androidx.health.connect.client.changes.Change
import androidx.health.connect.client.changes.DeletionChange
import androidx.health.connect.client.changes.UpsertionChange
import androidx.health.connect.client.records.DistanceRecord
import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.records.HeartRateRecord
import java.time.Instant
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

    fun resetForSnapshot(metrics: Set<RunMetric>) {
        observations.clear()
        // Expiry or a scope change can hide edits to any retained measurement. Full history
        // authorization can repair older rows; otherwise the obligation stays in the checkpoint.
        untyped.addAll(metrics)
    }

    fun apply(change: Change, now: Instant) {
        when (change) {
            is DeletionChange -> {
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
                    is ExerciseSessionRecord -> session(record, now)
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
        check(writer.isNotBlank() && (knownWriter == null || knownWriter == writer)) {
            "Health Connect workout writer changed or is unavailable."
        }
        sessions.remove(id)
        deferred.remove(id)
        if (
            writer == "org.racedaydreams" ||
                record.exerciseType !in
                    setOf(
                        ExerciseSessionRecord.EXERCISE_TYPE_RUNNING,
                        ExerciseSessionRecord.EXERCISE_TYPE_RUNNING_TREADMILL,
                    )
        ) {
            if (id in existing) deleted.add(id)
        } else if (record.endTime > now) {
            deferred[id] = record.endTime
            check(deferred.size <= HealthConnectRunCheckpoint.MAX_DEFERRED)
        } else {
            sessions[id] = record
            deleted.remove(id)
        }
    }

    private fun metric(id: String, observation: MetricObservation) {
        check(observation.writer.isNotBlank() && observation.end > observation.start)
        val prior = observations.remove(id)
        if (prior == null) {
            // The feed cannot distinguish an insert from an edit to an older unknown interval.
            // Never assume the old measurement was inside its new interval.
            unlocated.getOrPut(observation.writer) { mutableSetOf() }.add(observation.metric)
        } else {
            check(prior.writer == observation.writer && prior.metric == observation.metric)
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
