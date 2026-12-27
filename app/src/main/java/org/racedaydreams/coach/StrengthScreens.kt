package org.racedaydreams.coach

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import java.time.*
import java.util.UUID
import org.racedaydreams.coach.strength.StrengthRowState
import org.racedaydreams.coach.strength.StrengthSetTable
import org.racedaydreams.domain.strength.*

@Composable fun StrengthScreen(state:CoachUiState,model:CoachViewModel,planned:String?=null, section:String="log", sourceId:String?=null, onLeave:(()->Unit)?=null, openExercise:((String)->Unit)?=null){
    var routineDate by rememberSaveable(planned){mutableStateOf(planned)}
    val plannedDate=routineDate?.let{runCatching{LocalDate.parse(it)}.getOrNull()}
    var logging by rememberSaveable(planned){mutableStateOf(plannedDate!=null)};var historical by rememberSaveable{mutableStateOf(false)}

    val draftState = rememberSaveableStateHolder()
    var draftPending by rememberSaveable { mutableStateOf(false) }
    BackHandler(enabled = section == "log" && !logging && draftPending) { logging = true }
    var savedWorkout by rememberSaveable { mutableStateOf(false) }
    val progression=remember(state.strengthSessions){StrengthAnalytics.progression(state.strengthSessions)}
    val timeline=remember(state.strengthSessions,state.historicalStrength){StrengthProgression.timeline(state.strengthSessions,state.historicalStrength)}
    // 0.25 Part 8G (F25-31): a workout's "New personal best" badge uses the same rule as Today,
    // Strength and Progress: a headline record that beats an earlier workout of its own history.
    // Computed off the main thread (F25-33): the whole record history is read for the badges.
    val pbsByWorkout=org.racedaydreams.coach.strength.rememberWorkoutPbs(state.strengthSessions)
    fun mass(kg:Double)="${decimal(state.massUnit.fromKilograms(kg))} ${state.massUnit.name.lowercase()}"
    CoachPage{
        if (!logging || section != "log") CoachHeading("Strength")
        if (section != "log" || !logging)
            Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){org.racedaydreams.domain.body.MassUnit.entries.forEach{u->CoachFilterChip(selected=state.massUnit==u,onClick={model.settings.setting("mass.unit",u.name)},label={Text(u.name.lowercase())})}}
        if(plannedDate!=null)Text("Planned strength · ${friendlyDate(plannedDate)}. Log what you actually did.")
        if(section=="log" && !logging) {
            // UX26-004: a chosen weekday is not a workout, so it is never offered as one to log.
            val today=LocalDate.now()
            val upcoming=(0L..6L).map{today.plusDays(it)}.firstOrNull { state.intendedStrengthDay(it, today) }
            upcoming?.let { day -> CoachCard { Text("Next strength day · ${friendlyDate(day)}");Text("You chose this day during setup, but there is no programme yet. Create one from the Strength page, or log what you do below.") } }
        }
        if(section=="log"){
        if (logging) {
            val draftKey = "log:${plannedDate ?: "free"}"
            draftState.SaveableStateProvider(draftKey) {
                StrengthForm(state, model, plannedDate, onLeave = onLeave, onDraftChanged = { draftPending = it }) {
                    draftState.removeState(draftKey)
                    draftPending = false
                    logging = false
                    routineDate = null
                    savedWorkout = true
                }
            }
            TextButton(onClick = { logging = false }, enabled = !state.busy, modifier = Modifier.heightIn(min = CoachSpace.Touch)) {
                Text("Hide workout form")
            }
        } else {
            if (savedWorkout) StrengthSavedNotice()
            CoachButton("Log strength workout") {
                if (!draftPending) routineDate = null
                savedWorkout = false
                logging = true
            }
        }
        }
        if(section=="pbs"){
        OutlinedButton(onClick={historical=!historical},modifier=Modifier.heightIn(min=48.dp)){Text("Add historical PB")}
        if(historical)HistoricalForm(state,model){historical=false}
        CoachHeading("Exercise progress and PB history")
        if(progression.isEmpty()&&state.historicalStrength.isEmpty())Text("Log working sets or add a historical record. No maximal test is needed.")
        state.exercises.filter{e->timeline.any{it.exerciseId()==e.id()}}.forEach{e->CoachCard{
            Text(e.name(),style=MaterialTheme.typography.titleMedium)
            val categories=timeline.filter{it.exerciseId()==e.id()}.map{requireNotNull(it.category())}.distinct()
            var selectedCategory by rememberSaveable(e.id()){mutableStateOf(categories.firstOrNull{it=="Load × 5"}?:categories.first())}
            var choose by remember{mutableStateOf(false)}
            val category=selectedCategory.takeIf{it in categories}?:categories.first()
            Box{OutlinedButton(onClick={choose=true},modifier=Modifier.heightIn(min=48.dp)){Text(org.racedaydreams.domain.presentation.AthleteLanguage.recordLabel(category))};DropdownMenu(expanded=choose,onDismissRequest={choose=false}){categories.forEach{c->DropdownMenuItem(text={Text(org.racedaydreams.domain.presentation.AthleteLanguage.recordLabel(c))},onClick={selectedCategory=c;choose=false})}}}
            val best=StrengthProgression.best(timeline,e.id(),category)
            best?.let{if(category!="Estimated 1RM")PbCelebration(state,model,"strength:"+it.id()+":"+category);Text(if(category.startsWith("Duration"))"Current PB: ${StrengthMeasurements.duration(it.value().toLong())}"else if(category.startsWith("Distance"))"Current PB: ${decimal(it.value())} m"else if(category=="Estimated 1RM")"Estimated maximum for one repetition: ~${kotlin.math.round(state.massUnit.fromKilograms(it.value())).toInt()} ${state.massUnit.name.lowercase()}"else if(category=="Bodyweight reps")"Current PB: ${it.reps()} reps"else "Current PB: ${mass(it.kilograms())} × ${it.reps()}",style=MaterialTheme.typography.titleLarge);Text(requireNotNull(it.provenance()),style=MaterialTheme.typography.labelMedium)}
            if(category=="Estimated 1RM")WhyDetails("Epley estimate from eligible working sets of at most 10 reps. This is approximate and does not require maximal testing.","How was this estimated?")
            var expanded by rememberSaveable(e.id()){mutableStateOf(false)}
            TextButton(onClick={expanded=!expanded},modifier=Modifier.heightIn(min=48.dp)){Text(if(expanded)"Hide progression"else "View progression")}
            if(expanded){val history=timeline.filter{it.exerciseId()==e.id()&&it.category()==category}
                StrengthTrend(history,state)
                history.forEach{r->
                    Column(verticalArrangement=Arrangement.spacedBy(4.dp)){
                        HorizontalDivider()
                        Text(when(r.precision()){HistoricalStrengthRecord.DatePrecision.UNKNOWN->"Date unknown · not placed in chronology";HistoricalStrengthRecord.DatePrecision.APPROXIMATE->"Around ${shortDate(requireNotNull(r.date()))}";else->shortDate(requireNotNull(r.date()))},style=MaterialTheme.typography.titleSmall)
                        Text(if(category.startsWith("Duration"))StrengthMeasurements.duration(r.value().toLong())else if(category.startsWith("Distance"))"${decimal(r.value())} m"else if(category=="Estimated 1RM")"~${kotlin.math.round(state.massUnit.fromKilograms(r.value())).toInt()} ${state.massUnit.name.lowercase()} · estimated"else if(category=="Bodyweight reps")"${r.reps()} reps"else "${mass(r.kilograms())} × ${r.reps()}")
                        Text(requireNotNull(r.provenance()),style=MaterialTheme.typography.labelMedium)
                        var details by rememberSaveable(r.id(),category){mutableStateOf(false)}
                        if(r.sessionId()==null||!r.notes().isNullOrBlank())TextButton(onClick={details=!details},modifier=Modifier.heightIn(min=48.dp)){Text(if(details)"Hide record details"else "Record details")}
                        if(details){
                            if(r.sessionId()==null){var edit by rememberSaveable(r.id()){mutableStateOf(false)};TextButton(onClick={edit=!edit}){Text("Edit historical PB")};if(edit)state.historicalStrength.firstOrNull{it.id()==r.id()}?.let{HistoricalForm(state,model,it){edit=false}}}
                            r.notes()?.takeIf{it.isNotBlank()}?.let{Text(it)};if(r.sessionId()==null)TextButton(onClick={model.strength.deleteHistorical(requireNotNull(r.id()))}){Text("Delete historical entry")}}
                    }
                }
            }
        }}
        }
        if(section=="history"){
        CoachHeading("Latest sessions")
        if (savedWorkout) StrengthSavedNotice()
        var historyLimit by rememberSaveable{mutableIntStateOf(20)}
        if(state.strengthSessions.isEmpty())Text("No strength workouts yet. Log your first workout from Strength.")
        state.strengthSessions.filter{sourceId==null||it.id()==sourceId}.sortedByDescending{it.startedAt()}.take(historyLimit).forEach{s->CoachCard{
            Text(friendlyDate(s.startedAt().atOffset(s.offset()).toLocalDate()) + if (s.hasRecordedDuration()) " · ${s.duration().toMinutes()} min" else "")
            state.strengthPlannedDates[s.id()]?.let{Text("Planned for ${friendlyDate(it)}",style=MaterialTheme.typography.bodyMedium,color=MaterialTheme.colorScheme.onSurfaceVariant) }
            state.gymLinks[s.id()]?.let{Text("From your programme",style=MaterialTheme.typography.bodyMedium,color=MaterialTheme.colorScheme.onSurfaceVariant)}
            org.racedaydreams.coach.strength.WorkoutPbBadge(pbsByWorkout[s.id()])
            // How the workout was classified for recovery and run planning: available on request.
            val context=StrengthAnalytics.context(s)
            WhyDetails((listOf("${requireNotNull(context.region()).name.lowercase().replace('_',' ').replaceFirstChar{it.uppercase()}} · ${context.effort()} · lower-body load ${requireNotNull(context.lowerBody()).name.lowercase()}")+requireNotNull(context.reasons())).joinToString("\n"),"Why this strength context?")
            SectionTitle("Recorded sets")
            s.exercises().forEach{b->
                Text(b.exercise().name(),style=MaterialTheme.typography.titleMedium)
                Text("${b.sets().size} sets",style=MaterialTheme.typography.labelMedium)
                // 0.25 Part 8F.4: the exercise's performance history from the workout it was in.
                if(openExercise!=null&&state.exercises.any{it.id()==b.exercise().id()})
                    TextButton(onClick={openExercise(b.exercise().id())},modifier=Modifier.heightIn(min=48.dp)){Text("${b.exercise().name()} progress ›")}
                StrengthSetTable(
                    b.exercise(), state.massUnit, b.sets(), StrengthRowState.SAVED,
                    yards = state.profile?.preferences()?.units() == org.racedaydreams.domain.UnitSystem.IMPERIAL,
                    badges = org.racedaydreams.coach.strength.pastSetBadges(pbsByWorkout[s.id()]),
                )
            }
            org.racedaydreams.coach.strength.WorkoutBlockResults(s.blocks())
            if(s.notes().isNotBlank())Text(s.notes())
            var editing by rememberSaveable(s.id()){mutableStateOf(sourceId==s.id())}
            TextButton(onClick={editing=!editing; if (editing) savedWorkout = false}){Text("Edit source workout")}
            if(editing)key(s.id()){
                draftState.SaveableStateProvider("edit:${s.id()}") {
                    StrengthForm(state,model,state.strengthPlannedDates[s.id()],s,onLeave=onLeave){
                        draftState.removeState("edit:${s.id()}")
                        editing=false
                        savedWorkout = true
                    }
                }
            }
            var deleteMenu by remember { mutableStateOf(false) }
            var confirmDelete by remember { mutableStateOf(false) }
            Box {
                TextButton(onClick = { deleteMenu = true }) { Text("Workout options") }
                DropdownMenu(deleteMenu, { deleteMenu = false }) {
                    DropdownMenuItem(
                        text = { Text("Delete workout") },
                        onClick = { deleteMenu = false; confirmDelete = true },
                    )
                }
            }
            if (confirmDelete) AlertDialog(
                onDismissRequest = { confirmDelete = false },
                title = { Text("Delete this workout?") },
                text = { Text("The recorded sets will be removed and personal bests recalculated.") },
                confirmButton = {
                    TextButton(onClick = {
                        confirmDelete = false
                        model.strength.deleteStrength(s.id())
                    }) { Text("Delete workout") }
                },
                dismissButton = {
                    TextButton(onClick = { confirmDelete = false }) { Text("Cancel") }
                },
            )
        }}
        if(state.strengthSessions.size>historyLimit)TextButton(onClick={historyLimit+=20}){Text("Load more workouts")}
        }
    }
}
@Composable
private fun StrengthSavedNotice() {
    SemanticCard(Tile.Progress) {
        Text("Workout saved", modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
    }
}

@Composable private fun HistoricalForm(s:CoachUiState,model:CoachViewModel,existing:HistoricalStrengthRecord?=null,done:()->Unit) =
    org.racedaydreams.coach.strength.HistoricalPbForm(
        existing,
        s.exercises,
        s.massUnit,
        LocalDate.now(),
        dateField = { value, change -> DateInput("PB date", value, change) },
        decimal = ::decimal,
        newId = { UUID.randomUUID().toString() },
        busy = s.busy,
        save = { model.strength.saveHistorical(it, done) },
        cancel = done,
    )
