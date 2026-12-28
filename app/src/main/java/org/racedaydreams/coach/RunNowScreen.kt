@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
package org.racedaydreams.coach

import androidx.compose.foundation.layout.*
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import kotlinx.coroutines.*
import org.racedaydreams.data.*
import org.racedaydreams.domain.polish.CustomWorkout
import org.racedaydreams.domain.execution.WorkoutExecutionEngine.Step
import org.racedaydreams.domain.WorkoutSegment
import org.json.*

@Composable fun RunNowScreen(
    state: CoachUiState? = null,
    preparation: org.racedaydreams.coach.application.PreparationSettingsCoordinator? = null,
    openExercise: ((String) -> Unit)? = null,
    /** The treadmill form. It needs no location and saves time, distance and effort only. */
    treadmill: (@Composable () -> Unit)? = null,
    start:(String?)->Unit,
){    val form=rememberFormState();val stepForm=rememberFormState()

    val context=LocalContext.current;val scope=rememberCoroutineScope()
    var section by rememberSaveable{mutableStateOf("Overview")}
    BackHandler(enabled=section!="Overview"){section="Overview"}
    var previous by remember{mutableStateOf<List<CustomWorkout>>(emptyList())};var saved by remember{mutableStateOf<List<CustomWorkout>>(emptyList())};var title by rememberSaveable{mutableStateOf("My workout")}
    var encoded by rememberSaveable{mutableStateOf("[]")};var message by remember{mutableStateOf<String?>(null)}
    var repeatGroupEdit by rememberSaveable{mutableIntStateOf(-1)};var editGroup by rememberSaveable{mutableIntStateOf(-1)};var editStep by rememberSaveable{mutableIntStateOf(0)};var showEditor by rememberSaveable{mutableStateOf(false)}
    var kind by rememberSaveable{mutableStateOf("RUN")};var target by rememberSaveable{mutableStateOf("Distance")};var amount by rememberSaveable{mutableStateOf("800")};var intensity by rememberSaveable{mutableStateOf("None")};var fast by rememberSaveable{mutableStateOf("4:40")};var slow by rememberSaveable{mutableStateOf("4:50")};var rpe by rememberSaveable{mutableStateOf("7")};var repeat by rememberSaveable{mutableStateOf("6")};var quick by rememberSaveable{mutableStateOf("5")};var duration by rememberSaveable{mutableStateOf("30")}
    val groups=remember(encoded){val a=JSONArray(encoded);(0 until a.length()).map{val j=a.getJSONObject(it);CustomWorkout.Group(j.getInt("repeats"),SupportStore.steps(j))}}
    fun setGroups(g:List<CustomWorkout.Group>){val a=JSONArray();g.forEach{group->a.put(JSONObject().put("repeats",group.repeats()).put("steps",JSONArray().also{b->group.steps().forEach{b.put(SupportStore.step(it))}}))};encoded=a.toString()}
    fun build()=CustomWorkout(java.util.UUID.randomUUID().toString(),title.trim(),groups)
    fun begin(w:CustomWorkout,mode:String){start(Release08Store.snapshot(w,mode).toString())}
    LaunchedEffect(Unit){saved=withContext(Dispatchers.IO){Release08Store(context).workouts()};previous=withContext(Dispatchers.IO){Release08Store(context).previous()}}
    CoachPage{
        // The run-now hub shares the running identity of Record a run; each option is one row.
        ScreenHeader(Discipline.RUNNING, if(section=="Overview")Glyph.PLAY else Glyph.RUN, if(section=="Overview")"Running" else "Run now", if(section=="Overview")"Run now" else section)
        if(section!="Overview")TextButton(onClick={section="Overview"},modifier=Modifier.heightIn(min=48.dp)){Text("Back to Run Now")}
        if(section=="Overview"){
        HeroSurface(Discipline.RUNNING, Glyph.PLAY, "Outdoors · uses GPS"){
            Text("Your run, your way",style=MaterialTheme.typography.headlineSmall,fontWeight=FontWeight.Bold,modifier=Modifier.semantics{heading()})
            Text("No programme or target required. Spontaneous runs stay separate from planned training.",style=MaterialTheme.typography.bodyLarge)
            HeroPrimaryAction(Discipline.RUNNING,"Free run"){start(null)}
        }
        if(treadmill!=null)ActionGroup("Indoors",glyph=Glyph.TIMER,hue=ChartHue.BLUE){
            ActionRow("Treadmill run","Enter time and distance · no GPS or location needed"){section="Treadmill run"}
        }
        // 0.26 Part 9E: optional easy-run preparation for an unplanned run, keyed by today's date.
        if(state!=null&&preparation!=null)RunningPreparationPanel(
            preparation,
            org.racedaydreams.domain.preparation.RunNowPreparation.key(java.time.LocalDate.now().toString()),
            org.racedaydreams.domain.preparation.RunningPreparationSignals.unplanned(),
            state.activities,
            state.strengthSessions,
            onGuide=openExercise,
        )
        ActionGroup("Run with a target",glyph=Glyph.FLAG,hue=ChartHue.BLUE){
            ActionRow("Quick run","Choose a distance or time"){section="Quick run"}
            ActionRow("Custom workout","Build steps, recoveries and repeats"){section="Custom workout"}
        }
        ActionGroup("Saved structures",glyph=Glyph.LIST,hue=ChartHue.BLUE){
            ActionRow("Favourite workouts","Repeat a saved custom workout"){section="Favourite workouts"}
            ActionRow("Repeat previous workout","Run a recent structured workout again"){section="Repeat previous workout"}
        }
        }
        if(section=="Treadmill run")treadmill?.invoke()
        if(section=="Quick run"){
        CoachHeading("Choose a target")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(CoachSpace.Chip), verticalArrangement = Arrangement.spacedBy(CoachSpace.Chip)){listOf(3,5,10).forEach{km->OutlinedButton(onClick={begin(CustomWorkout("quick","$km km quick run",listOf(CustomWorkout.Group(1,listOf(Step("$km km · run by comfortable effort",WorkoutSegment.Kind.RUN,km*1000.0,null,null,null,null))))),"quick")}){Text("$km km")}}}
        CoachForm(form){CoachTextInput("Custom distance (km)",quick,{quick=it},true)};TextButton(onClick={form.submit("Enter 0.1–100 km."){val m=numberIn("Custom distance (km)",quick,"Enter 0.1–100 km.")*1000;if(m !in 100.0..100000.0)throw FieldProblem("Custom distance (km)","Enter 0.1–100 km.");begin(CustomWorkout("quick","Quick distance",listOf(CustomWorkout.Group(1,listOf(Step("Distance target",WorkoutSegment.Kind.RUN,m,null,null,null,null))))),"quick")}}){Text("Start distance target")}
        FlowRow(horizontalArrangement = Arrangement.spacedBy(CoachSpace.Chip), verticalArrangement = Arrangement.spacedBy(CoachSpace.Chip)){listOf(20,30,45,60).forEach{min->TextButton(onClick={duration=min.toString()}){Text("$min min")}}}
        CoachForm(form){CoachTextInput("Duration (minutes)",duration,{duration=it},true)};TextButton(onClick={form.submit("Enter 1–360 minutes."){val ms=(numberIn("Duration (minutes)",duration,"Enter 1–360 minutes.")*60000).toLong();if(ms !in 60000..21600000)throw FieldProblem("Duration (minutes)","Enter 1–360 minutes.");begin(CustomWorkout("quick","Quick duration",listOf(CustomWorkout.Group(1,listOf(Step("Duration target",WorkoutSegment.Kind.RUN,null,ms,null,null,null))))),"quick")}}){Text("Start duration target")}
        }
        if(section=="Custom workout"){
        CoachTextInput("Workout name",title,{title=it})
        groups.forEachIndexed{g,group->SemanticCard(Tile.Planned){Text(if(group.repeats()>1)"Repeat ${group.repeats()} times"else"Step ${g+1}",style=MaterialTheme.typography.titleMedium);group.steps().forEachIndexed{s,step->Text("${step.label()} · ${step.metres()?.let{"${decimal(it)} m"}?:step.millis()?.let{"${it/60000.0} min"}?:"Open · advance manually"}");TextButton(onClick={editGroup=g;editStep=s;kind=step.kind().name;target=if(step.metres()!=null)"Distance"else if(step.millis()!=null)"Time"else"Open";amount=(step.metres()?:step.millis()?.div(60000.0)?:0).toString();intensity=if(step.fastPace()!=null)"Pace"else if(step.rpe()!=null)"RPE"else"None";fast=step.fastPace()?.let(::formatPaceSeconds)?:"4:40";slow=step.slowPace()?.let(::formatPaceSeconds)?:"4:50";rpe=(step.rpe()?:7).toString();showEditor=true}){Text("Edit step ${s+1}")}}
            FlowRow(horizontalArrangement = Arrangement.spacedBy(CoachSpace.Chip), verticalArrangement = Arrangement.spacedBy(CoachSpace.Chip)){if(group.steps().size>1||group.repeats()>1)TextButton(onClick={repeat=group.repeats().toString();repeatGroupEdit=g}){Text("Edit repeats")};TextButton(enabled=g>0,onClick={val list=groups.toMutableList();java.util.Collections.swap(list,g,g-1);setGroups(list)}){Text("Move up")};TextButton(enabled=g<groups.lastIndex,onClick={val list=groups.toMutableList();java.util.Collections.swap(list,g,g+1);setGroups(list)}){Text("Move down")};TextButton(onClick={setGroups(groups.toMutableList().also{it.add(g+1,group)})}){Text("Duplicate")};TextButton(onClick={setGroups(groups.filterIndexed{i,_->i!=g})}){Text("Delete")}}}}
        OutlinedButton(onClick={editGroup=-1;kind="RUN";target="Distance";amount="800";intensity="None";showEditor=true}){Text("Add step")}
        CoachForm(form){CoachTextInput("Repeat count (1–100)",repeat,{repeat=it},true)};TextButton(enabled=groups.size>=2,onClick={runCatching{val count=wholeIn("Repeat count (1–100)",repeat,"Choose 1–100 repeats.");if(count !in 1..100)throw FieldProblem("Repeat count (1–100)","Choose 1–100 repeats.");val last=groups.takeLast(2);require(last.all{it.repeats()==1});setGroups(groups.dropLast(2)+CustomWorkout.Group(count,last.flatMap{it.steps()}))}.onFailure{form.show(if(it is FieldProblem)it.message else "The last two groups must be single steps.",(it as? FieldProblem)?.field)}}){Text("Group last two steps as repeats")}
        if(groups.isNotEmpty()){val totals=runCatching{build().totals()}.getOrNull();totals?.let{Text("Preview: ${groups.sumOf{it.repeats()*it.steps().size}} steps · ${decimal(it.knownMetres()/1000)} known km · ${it.knownMillis()/60000} known min. Mixed/open targets do not imply an exact total duration.")};CoachButton("Start custom workout"){runCatching{begin(build(),"custom")}.onFailure{message=it.message}};OutlinedButton(onClick={runCatching{build()}.onSuccess{w->scope.launch{withContext(Dispatchers.IO){Release08Store(context).save(w)};saved=saved+w;message="Saved to favourite workouts."}}.onFailure{message=it.message}}){Text("Save favourite workout")}}
        }
        if(section=="Repeat previous workout"){if(previous.isEmpty()){Text("No completed structured recording yet. Build a custom workout or use Live Coach to retain a prescription for later.");TextButton(onClick={section="Custom workout"}){Text("Create custom workout")}};if(previous.isNotEmpty()){CoachHeading("Recent structured runs");previous.take(10).forEach{w->TextButton(onClick={begin(w,"repeat")}){Text("Repeat ${w.title()} · ${w.flattened().size} steps")}}}
        }
        if(section=="Favourite workouts"){
        if(saved.isEmpty())Text("Save a custom workout to repeat its exact structure later.")
        saved.forEach{w->SemanticCard(Tile.Progress){Text(w.title(),style=MaterialTheme.typography.titleMedium);Text("${w.flattened().size} steps");TextButton(onClick={begin(w,"repeat")}){Text("Repeat workout")};TextButton(onClick={title=w.title();setGroups(w.groups());section="Custom workout"}){Text("Use in editor")};TextButton(onClick={scope.launch{withContext(Dispatchers.IO){Release08Store(context).removeWorkout(w.id())};saved=saved.filter{it.id()!=w.id()}}}){Text("Remove favourite")}}}
        if(saved.size>=20)TextButton(onClick={scope.launch{val more=withContext(Dispatchers.IO){Release08Store(context).workouts(saved.size)};saved=(saved+more).distinctBy{it.id()};if(more.isEmpty())message="All saved workouts loaded."}}){Text("Load more saved workouts")}
        }
        FormMessage(form);message?.let{Text(it)}
    }
    if(repeatGroupEdit>=0)AlertDialog(onDismissRequest={repeatGroupEdit=-1},title={Text("Repeat group")},text={Column{CoachForm(form){CoachTextInput("Repeat count (1–100)",repeat,{repeat=it},true)}}},confirmButton={TextButton(onClick={runCatching{val list=groups.toMutableList();list[repeatGroupEdit]=CustomWorkout.Group(wholeIn("Repeat count (1–100)",repeat,"Choose 1–100 repeats."),list[repeatGroupEdit].steps());val candidate=CustomWorkout("preview",title.ifBlank{"Workout"},list);setGroups(candidate.groups());repeatGroupEdit=-1}.onFailure{form.show("Choose 1–100 repeats, and at most 500 steps in all.","Repeat count (1–100)")}}){Text("Save repeats")}},dismissButton={TextButton(onClick={repeatGroupEdit=-1}){Text("Cancel")}})
    if(showEditor)AlertDialog(onDismissRequest={showEditor=false},title={Text("Workout step")},text={Column(Modifier.heightIn(max=450.dp).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(6.dp)){
        FlowRow(horizontalArrangement = Arrangement.spacedBy(CoachSpace.Chip), verticalArrangement = Arrangement.spacedBy(CoachSpace.Chip)){listOf("WARM_UP","RUN","RECOVERY","COOL_DOWN").forEach{k->CoachFilterChip(selected=kind==k,onClick={kind=k},label={Text(k.lowercase().replace('_',' '))})}}
        FlowRow(horizontalArrangement = Arrangement.spacedBy(CoachSpace.Chip), verticalArrangement = Arrangement.spacedBy(CoachSpace.Chip)){listOf("Distance","Time","Open").forEach{v->CoachFilterChip(selected=target==v,onClick={target=v},label={Text(v)})}}
        CoachForm(stepForm){if(target!="Open")CoachTextInput(if(target=="Distance")"Distance (metres)" else "Time (minutes)",amount,{amount=it},true)}
        FlowRow(horizontalArrangement = Arrangement.spacedBy(CoachSpace.Chip), verticalArrangement = Arrangement.spacedBy(CoachSpace.Chip)){listOf("None","Pace","RPE").forEach{v->CoachFilterChip(selected=intensity==v,onClick={intensity=v},label={Text(v)})}}
        CoachForm(stepForm){if(intensity=="Pace"){CoachTextInput("Fast end (m:ss/km)",fast,{fast=it});CoachTextInput("Slow end (m:ss/km)",slow,{slow=it})};if(intensity=="RPE")CoachTextInput("Target effort (RPE 1–10)",rpe,{rpe=it},true)}
        FormMessage(stepForm)
    }},confirmButton={TextButton(onClick={stepForm.submit("Check the target."){val step=Step(kind.lowercase().replace('_',' '),WorkoutSegment.Kind.valueOf(kind),if(target=="Distance")aboveZeroIn("Distance (metres)",amount,"Enter the distance in metres.")else null,if(target=="Time")(aboveZeroIn("Time (minutes)",amount,"Enter the time in minutes.")*60000).toLong()else null,if(intensity=="Pace")paceIn("Fast end (m:ss/km)",fast)else null,if(intensity=="Pace")paceIn("Slow end (m:ss/km)",slow)else null,if(intensity=="RPE")numberIn("Target effort (RPE 1–10)",rpe,"Enter a number from 1 to 10.").also{if(it !in 1.0..10.0)throw FieldProblem("Target effort (RPE 1–10)","Enter a number from 1 to 10.")}else null);val list=groups.toMutableList();if(editGroup<0)list.add(CustomWorkout.Group(1,listOf(step)))else{val g=list[editGroup];list[editGroup]=CustomWorkout.Group(g.repeats(),g.steps().toMutableList().also{it[editStep]=step})};setGroups(list);showEditor=false}}){Text("Save step")}},dismissButton={TextButton(onClick={showEditor=false}){Text("Cancel")}})
}

private fun paceIn(label: String, text: String): Double {
    val parts = text.trim().split(":").map { it.toIntOrNull() ?: -1 }
    if (parts.size != 2 || parts[0] < 0 || parts[1] !in 0..59)
        throw FieldProblem(label, "Enter a pace such as 4:40.")
    return parts[0] * 60.0 + parts[1]
}

private fun aboveZeroIn(label: String, text: String, message: String): Double {
    val value = numberIn(label, text, message)
    if (value <= 0) throw FieldProblem(label, message)
    return value
}
