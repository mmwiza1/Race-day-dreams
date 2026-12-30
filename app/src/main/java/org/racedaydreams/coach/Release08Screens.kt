package org.racedaydreams.coach
import android.content.Context
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.*
import org.racedaydreams.data.*
import org.racedaydreams.domain.activity.ActivityRecord
import org.racedaydreams.domain.settings.PrimaryFocus
import org.racedaydreams.domain.support.DreamRoutes
import java.time.*

@Composable
fun SpontaneousAssociation(state: CoachUiState, model: CoachViewModel, activity: ActivityRecord) {
    if (activity.source().provider() != "rdd") return
    val context = LocalContext.current
    val recorded by produceState<String?>(null, activity.id()) {
        value = withContext(Dispatchers.IO) {
            SupportStore(context).recordingMode(activity.source().recordId())
        }
    }
    val mode = recorded ?: return
    SharedSpontaneousAssociation(
        state,
        activity,
        mode,
        activity.start().atZone(ZoneId.systemDefault()).toLocalDate(),
        LocalDate.now(),
        ::friendlyDate,
        model.runningPlan::chooseEasy,
        { id, version, workout -> model.runningEvidence.linkRun(id, version, workout) },
    )
}

@Composable fun DreamPreferences(){
    val context=LocalContext.current;val scope=rememberCoroutineScope();var loaded by remember{mutableStateOf(false)};var enabled by remember{mutableStateOf(true)};var cities by remember{mutableStateOf<Set<String>>(emptySet())};var error by remember{mutableStateOf<String?>(null)}
    LaunchedEffect(Unit){val p=withContext(Dispatchers.IO){Release08Store(context).dreamPreferences()};enabled=p.enabled;cities=p.cities;loaded=true}
    SemanticCard(Tile.Race){Text("Dream Routes",style=MaterialTheme.typography.titleLarge);if(loaded){CheckRow("Dream Routes",enabled){enabled=it};DreamRoutes.routes().forEach{r->CheckRow(r.name(),r.id() in cities){checked->cities=if(checked)cities+r.id()else cities-r.id()}};Text("Future assignments only. Existing run assignments never reroll. No city selected uses standard activity presentation.");CoachButton("Save Dream Route choices"){scope.launch{try{withContext(Dispatchers.IO){Release08Store(context).saveDreamPreferences(enabled,cities)};error="Choices saved."}catch(_:Exception){error="Choices could not be saved."}}};error?.let{Text(it)}}}
}

@Composable fun StartingPath(model:CoachViewModel,choose:(String)->Unit)=SharedStartingPath(
    {model.settings.startingPath("record"){choose("home")}},
    {model.settings.startingPath("race"){choose("baseline")}},
    // Strength focus lands on Home in the tabbed shell (C-05); its hero opens the gym programme.
    {model.settings.primaryFocus(PrimaryFocus.STRENGTH){choose("home")}},
    {model.settings.startingPath("hybrid"){choose("baseline")}},
    // PA26-009: climbing needs no running or gym setup; Home then keeps Bouldering one tap away.
    {model.settings.primaryFocus(PrimaryFocus.STRENGTH){choose("home");choose("bouldering")}},
    // C1-41: restoring lives in Settings; Back returns to these choices.
    {choose("settings")},
)

@Composable
fun RaceWeekChecklist(goal: org.racedaydreams.domain.RaceGoal) {
    val context = LocalContext.current
    val store = remember(context) { Release08Store(context) }
    SharedRaceChecklist(
        goal,
        load = { id -> withContext(Dispatchers.IO) { store.checked(id) } },
        save = { id, label, checked ->
            withContext(Dispatchers.IO) {
                store.saveChecked(id, label, checked)
            }
        },
    )
}

@Composable fun SchedulePreferences(){
    val form=rememberFormState()
    val context=LocalContext.current;val scope=rememberCoroutineScope();var minutes by remember{mutableStateOf("60")};var distribution by remember{mutableStateOf("BALANCED")};var unavailable by remember{mutableStateOf<List<String>>(emptyList())};var date by remember{mutableStateOf(LocalDate.now().toString())};var message by remember{mutableStateOf<String?>(null)}
    LaunchedEffect(Unit){val saved=withContext(Dispatchers.IO){Release08Store(context).schedule()};saved?.let{minutes=it.maximumMinutes.toString();distribution=it.distribution;unavailable=it.unavailable.sorted().map{date->date.toString()}}}
    SemanticCard(Tile.Planned){Text("Session preferences",style=MaterialTheme.typography.titleLarge);Text("Normal run days, preferred long run and gym days remain in Edit goals. These preferences apply only when you explicitly generate/rebuild a programme.");CoachForm(form){CoachTextInput("Usual session budget (minutes)",minutes,{minutes=it},true)};listOf("FEWER_LONGER" to "Fewer, longer sessions","BALANCED" to "Balanced","MORE_SHORTER" to "More, shorter sessions").forEach{(value,label)->CoachFilterChip(selected=distribution==value,onClick={distribution=value},label={Text(label)})};CoachDateField("One-off unavailable date",date,{date=it});TextButton(onClick={if(date !in unavailable)unavailable=unavailable+date}){Text("Add unavailable date")};unavailable.forEach{d->TextButton(onClick={unavailable=unavailable-d}){Text("${friendlyDate(LocalDate.parse(d))} · Remove")}};Text("Race day ignores normal training weekdays, but an explicit unavailable race date is a genuine conflict. Distance-only sessions cannot promise an exact duration without knowing your pace; the plan explains this trade-off.");FormMessage(form);CoachButton("Save future planning preferences"){message=null;form.submit("Check the minutes."){val budget=wholeIn("Usual session budget (minutes)",minutes,"Enter 15 to 360 minutes.");if(budget !in 15..360)throw FieldProblem("Usual session budget (minutes)","Enter 15 to 360 minutes.");scope.launch{message=try{withContext(Dispatchers.IO){Release08Store(context).saveSchedule(org.racedaydreams.storage.SqliteRunningSupportArchives.SchedulePreferences(budget,distribution,unavailable.map(LocalDate::parse).toSet()))};"Saved. Existing programme is unchanged; review and rebuild explicitly from Plan."}catch(_:Exception){"These preferences could not be saved."}}}};message?.let{Text(it)}}
}
