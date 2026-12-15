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
    val pbExercisesByWorkout by produceState(emptyMap<String,Int>(),state.strengthSessions){value=kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default){StrengthAchievements.byWorkout(state.strengthSessions)}}
    fun mass(kg:Double)="${decimal(state.massUnit.fromKilograms(kg))} ${state.massUnit.name.lowercase()}"
    CoachPage{
        if (!logging || section != "log") CoachHeading("Strength")
        if (section != "log" || !logging)
            Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){org.racedaydreams.domain.body.MassUnit.entries.forEach{u->CoachFilterChip(selected=state.massUnit==u,onClick={model.settings.setting("mass.unit",u.name)},label={Text(u.name.lowercase())})}}
        if(plannedDate!=null)Text("Planned strength · ${friendlyDate(plannedDate)}. Log what you actually did.")
        if(section=="log" && !logging) {
            val today=LocalDate.now()
            val upcoming=(0L..6L).map{today.plusDays(it)}.firstOrNull { day -> state.profile?.preferences()?.gymDays()?.contains(day.dayOfWeek)==true && state.strengthSessions.none{it.startedAt().atOffset(it.offset()).toLocalDate()==day} && state.strengthPlannedDates.values.none{it==day} }
            upcoming?.let { day -> CoachCard { Text("Next routine strength · ${friendlyDate(day)}");Text("From your normal strength days; actual exercises and effort have not been recorded.");OutlinedButton(onClick={routineDate=day.toString();logging=true},modifier=Modifier.heightIn(min=48.dp)){Text("Log planned strength")}} }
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
            val count=pbExercisesByWorkout[s.id()]?:0
            if(count>0){
                Row(horizontalArrangement=Arrangement.spacedBy(8.dp),verticalAlignment=androidx.compose.ui.Alignment.CenterVertically){
                    GlyphIcon(Glyph.TROPHY,MaterialTheme.colorScheme.primary,18.dp)
                    Text(if(count==1)"New personal best" else "New personal bests in $count exercises",style=MaterialTheme.typography.titleSmall,color=MaterialTheme.colorScheme.primary)
                }
            }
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
                )
            }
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

@Composable
internal fun ExercisePicker(
    state: CoachUiState,
    selected: String,
    onSelect: (String) -> Unit,
    buttonLabel: String? = null,
    showExclusionNotice: Boolean = buttonLabel == null,
    modifier: Modifier = Modifier.fillMaxWidth(),
    chip: Boolean = false,
    eligible: (StrengthExercise) -> Boolean = { true },
) {
    var menu by remember { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }
    val label = buttonLabel ?: state.exercises.firstOrNull { it.id() == selected }?.name() ?: "Choose exercise"
    // A compact chip inside the exercise card; a full-width button elsewhere.
    if (chip) org.racedaydreams.coach.strength.StrengthChipAction(label, Glyph.SWAP, { menu = true }, modifier = modifier)
    else OutlinedButton(onClick = { menu = true }, modifier = modifier.heightIn(min = 48.dp)) { Text(label) }
    if (showExclusionNotice && state.exerciseExclusions.any { it.exerciseId() == selected }) {
        Text("Excluded from recommendations. Existing actuals remain editable; search to choose it explicitly.", style = MaterialTheme.typography.bodySmall)
    }
    if (menu) AlertDialog(
        onDismissRequest = { menu = false },
        title = { Text("Choose exercise") },
        text = {
            Column {
                CoachExerciseSearch(query, { query = it })
                val rows = exerciseMatches(state, query).filter(eligible)
                Text("${rows.size} matching exercises")
                androidx.compose.foundation.lazy.LazyColumn(Modifier.heightIn(max = 320.dp)) {
                    items(rows.size) { index ->
                        val exercise = rows[index]
                        TextButton(onClick = { onSelect(exercise.id()); menu = false }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                            Column {
                                Text(exercise.name())
                                if (state.exerciseExclusions.any { it.exerciseId() == exercise.id() }) {
                                    Text("Excluded from recommendations · explicit selection", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { menu = false }) { Text("Cancel") } },
    )
}
@Composable private fun HistoricalForm(s:CoachUiState,model:CoachViewModel,existing:HistoricalStrengthRecord?=null,done:()->Unit){
    var exercise by rememberSaveable{mutableStateOf(existing?.exercise()?.id()?:s.exercises.first { ExerciseCatalog.countsTowardsStrengthAnalytics(it.id()) }.id())};var kg by rememberSaveable{mutableStateOf(existing?.kilograms()?.let{s.massUnit.fromKilograms(it).toString()}?:"")};var reps by rememberSaveable{mutableStateOf(existing?.let{it.durationSeconds()?.toString()?:it.distanceMetres()?.toString()?:it.reps().toString()}?:"")};var notes by rememberSaveable{mutableStateOf(existing?.notes()?:"")};var precision by rememberSaveable{mutableStateOf(existing?.precision()?.name?:"UNKNOWN")};var date by rememberSaveable{mutableStateOf((existing?.date()?:LocalDate.now()).toString())};var error by rememberSaveable{mutableStateOf<String?>(null)}
    var enteredUnit by rememberSaveable{mutableStateOf(s.massUnit.name)}
    LaunchedEffect(s.massUnit){if(enteredUnit!=s.massUnit.name){kg=kg.toDoubleOrNull()?.let{s.massUnit.fromKilograms(org.racedaydreams.domain.body.MassUnit.valueOf(enteredUnit).toKilograms(it)).toString()}?:kg;enteredUnit=s.massUnit.name}}
    CoachCard{Text("Historical strength PB");ExercisePicker(s,exercise,{next->if(s.exercises.first{it.id()==exercise}.measurement()!=s.exercises.first{it.id()==next}.measurement()){reps="";kg=""};exercise=next}, eligible = {
        ExerciseCatalog.countsTowardsStrengthAnalytics(it.id()) || it.id() == existing?.exercise()?.id()
    });val selected=s.exercises.first{it.id()==exercise};val profile=selected.measurement();if(profile.usesLoad())CoachInput("Load (${s.massUnit.name.lowercase()}; added load for weighted bodyweight)",kg,{kg=it},true);if(profile.usesReps())CoachInput("Reps",reps,{reps=it},true);if(profile.usesDuration())CoachInput("Duration (seconds or m:ss)",reps,{reps=it});if(profile.usesDistance())CoachInput("Distance (metres)",reps,{reps=it},true)
        HistoricalStrengthRecord.DatePrecision.values().forEach{p->CoachFilterChip(selected=precision==p.name,onClick={precision=p.name},label={Text(p.name.lowercase())})};if(precision!="UNKNOWN")DateInput("PB date",date,{date=it});CoachInput("Notes (optional)",notes,{notes=it});error?.let{Text(it)}
        if (org.racedaydreams.domain.strength.ExerciseConfigurations.of(exercise).isNotEmpty() &&
            existing?.exercise()?.id() != exercise
        ) Text("Log this result as a past workout to record its equipment configuration.")
        CoachButton("Save historical PB",{try{
            require(org.racedaydreams.domain.strength.ExerciseConfigurations.of(exercise).isEmpty() ||
                existing?.exercise()?.id() == exercise) {
                "Log a past workout to record the equipment configuration."
            }
            model.strength.saveHistorical(HistoricalStrengthRecord(existing?.id()?:UUID.randomUUID().toString(),s.exercises.first{it.id()==exercise},if(profile.usesLoad())s.massUnit.toKilograms(kg.toDouble())else 0.0,if(profile.usesReps())reps.toInt()else 0,if(precision=="UNKNOWN")null else LocalDate.parse(date),HistoricalStrengthRecord.DatePrecision.valueOf(precision),notes,if(profile.usesDuration())StrengthMeasurements.seconds(reps)else null,if(profile.usesDistance())reps.toDouble()else null),done)}catch(e:Exception){error=e.message?:"Check record values."}})
    }
}
