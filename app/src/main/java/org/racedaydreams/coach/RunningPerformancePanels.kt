package org.racedaydreams.coach

import org.racedaydreams.domain.activity.RecordedResult

internal fun rankedRunningResults(results: List<RecordedResult>, code: String) =
    sharedRankedRunningResults(results, code)
