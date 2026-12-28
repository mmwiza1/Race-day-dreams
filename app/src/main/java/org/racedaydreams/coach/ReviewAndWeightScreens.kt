package org.racedaydreams.coach

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import java.time.*
import org.racedaydreams.domain.body.MassUnit

@Composable fun WeeklyReviewScreen(s:CoachUiState,model:CoachViewModel,editRoutine:()->Unit = {})=CoachPage{
    ScreenHeader(Discipline.RUNNING, Glyph.CALENDAR, "Coaching", "Weekly coaching review")
    val r=s.weeklyReview
    if(r==null)WeeklyReviewWithoutPlan(s,AndroidCoachCalendarDates.today()){formatDistance(it,s)} else{
        SharedWeeklyReviewContent(
            r, s.currentPlan?.plan(), s.weeklyDecision, s.busy, editRoutine,
            model.runningPlan::weeklyDecision, ::friendlyDate, ::shortDate, ::decimal,
            { workoutSummary(it, s) },
            DisplayUnits.imperial(s),
            s.recentCheckInNote(AndroidCoachCalendarDates.today()),
        )
    }
    var report by rememberSaveable{mutableStateOf(false)}
    TextButton(onClick={report=!report}){Text("Report a training break")}
    if(report){var from by rememberSaveable{mutableStateOf(LocalDate.now().minusWeeks(2).toString())};var returned by rememberSaveable{mutableStateOf(LocalDate.now().toString())};var reason by rememberSaveable{mutableStateOf("Life / travel")}
        CoachDateField("Break began",from,{from=it});CoachDateField("Returning",returned,{returned=it});CoachTextInput("Reason",reason,{reason=it});Text("This is return-to-training guidance, not medical clearance. If you have symptoms or injury concerns, seek appropriate advice.")
        CoachButton("Review my return",{model.runningPlan.reportInterruption(LocalDate.parse(from),LocalDate.parse(returned),reason);report=false})
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable fun WeightSection(s:CoachUiState,model:CoachViewModel){
    var range by rememberSaveable{mutableStateOf("Month")};var value by rememberSaveable{mutableStateOf("")};var date by rememberSaveable{mutableStateOf(LocalDate.now().toString())};var editId by rememberSaveable{mutableStateOf<String?>(null)};val form=rememberFormState();var question by rememberSaveable{mutableStateOf<String?>(null)};var deleting by rememberSaveable{mutableStateOf<String?>(null)}
    CoachHeading("Body weight")
    Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){MassUnit.entries.forEach{u->CoachFilterChip(selected=s.massUnit==u,onClick={model.settings.setting("mass.unit",u.name)},label={Text(u.name.lowercase())})}}
    FlowRow(Modifier.fillMaxWidth(),horizontalArrangement = Arrangement.spacedBy(CoachSpace.Chip), verticalArrangement = Arrangement.spacedBy(CoachSpace.Chip)){listOf("Week","Month","3 Months","Year","All").forEach{r->CoachFilterChip(selected=range==r,onClick={range=r},modifier=Modifier.heightIn(min=48.dp),label={Text(r)})}}
    val graph=remember(s.weights,range,s.massUnit){org.racedaydreams.domain.presentation.WeightGraphData.of(s.weights,LocalDate.now(),range,s.massUnit)}
    val points=requireNotNull(graph.points())
    var selectedId by rememberSaveable(range){mutableStateOf<String?>(null)}
    val selected=points.firstOrNull{it.id()==selectedId}
    val latest=s.weights.maxByOrNull{it.at()};latest?.let{Text("Latest: ${decimal(s.massUnit.fromKilograms(it.kilograms()))} ${s.massUnit.name.lowercase()} · ${friendlyDate(it.at().atOffset(it.offset()).toLocalDate())}")}
    Text("$range · ${points.size} recorded measurements",style=MaterialTheme.typography.titleSmall)
    if(points.size>=2)Text("Change in selected period: ${decimal(s.massUnit.fromKilograms(points.last().kilograms()-points.first().kilograms()))} ${s.massUnit.name.lowercase()}")
    val description=if(points.isEmpty())"No measurements in this range."else points.joinToString("; "){"${shortDate(it.at().atOffset(it.offset()).toLocalDate())}: ${decimal(s.massUnit.fromKilograms(it.kilograms()))} ${s.massUnit.name.lowercase()}"}
    val colour=MaterialTheme.colorScheme.primary;val grid=MaterialTheme.colorScheme.outlineVariant
    if(points.isEmpty())Text(description)else{
        Row(Modifier.fillMaxWidth().height(168.dp)){
            Column(Modifier.width(60.dp).fillMaxHeight(),verticalArrangement=Arrangement.SpaceBetween){listOf(graph.maximum(),(graph.maximum()+graph.minimum())/2,graph.minimum()).forEach{Text(decimal(it),style=MaterialTheme.typography.labelSmall)}}
            Canvas(Modifier.weight(1f).fillMaxHeight().pointerInput(graph){detectTapGestures{tap->selectedId=graph.nearest(((tap.x-8f)/(size.width-16).coerceAtLeast(1)).toDouble(),((tap.y-8f)/(size.height-16).coerceAtLeast(1)).toDouble())?.id()}}.semantics{
                // A24-05: long ranges are summarised, and each point can be reached with actions.
                val spoken=if(points.size<=8)description else "${points.size} measurements from ${decimal(s.massUnit.fromKilograms(points.first().kilograms()))} to ${decimal(s.massUnit.fromKilograms(points.last().kilograms()))} ${s.massUnit.name.lowercase()}"
                contentDescription="Weight graph in ${s.massUnit.name.lowercase()}. $spoken. Tap to inspect a recorded point. Lines connect actual measurements, not daily estimates."
                val index=points.indexOfFirst{it.id()==selectedId}
                selected?.let{stateDescription="Selected ${shortDate(it.at().atOffset(it.offset()).toLocalDate())}, ${decimal(s.massUnit.fromKilograms(it.kilograms()))} ${s.massUnit.name.lowercase()}"}
                customActions=listOf(
                    androidx.compose.ui.semantics.CustomAccessibilityAction("Next point"){selectedId=points[(index+1).coerceAtMost(points.lastIndex)].id();true},
                    androidx.compose.ui.semantics.CustomAccessibilityAction("Previous point"){selectedId=points[(if(index<0)points.lastIndex else index-1).coerceAtLeast(0)].id();true},
                )
            }){
                listOf(8f,size.height/2,size.height-8f).forEach{y->drawLine(grid,Offset(8f,y),Offset(size.width-8f,y),1.dp.toPx())}
                val coords=points.indices.map{Offset(8f+(size.width-16)*graph.x(it).toFloat(),8f+(size.height-16)*graph.y(it).toFloat())}
                coords.zipWithNext().forEach{(a,b)->drawLine(colour.copy(alpha=.5f),a,b,2.dp.toPx())}
                coords.forEachIndexed{i,at->drawCircle(colour,if(points[i].id()==selectedId)7.dp.toPx()else 4.dp.toPx(),at)}
            }
        }
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){Text(shortDate(points.first().at().atOffset(points.first().offset()).toLocalDate()),style=MaterialTheme.typography.labelSmall);Text(shortDate(points.last().at().atOffset(points.last().offset()).toLocalDate()),style=MaterialTheme.typography.labelSmall)}
        Text("${s.massUnit.name.lowercase()} · Tap a point for details",style=MaterialTheme.typography.labelSmall)
        selected?.let{CoachCard{Text("Recorded measurement",style=MaterialTheme.typography.titleSmall);Text("${shortDate(it.at().atOffset(it.offset()).toLocalDate())} · ${decimal(s.massUnit.fromKilograms(it.kilograms()))} ${s.massUnit.name.lowercase()}")}}
    }
    WhyDetails(description,"Recorded measurements")
    Text("Weight is a neutral personal trend. It does not determine your coaching recommendations.")
    var adding by rememberSaveable{mutableStateOf(false)}
    TextButton(onClick={adding=!adding}){Text(if(adding)"Hide weight form" else "Record a measurement")}
    if(adding){
        val weightLabel="Weight (${s.massUnit.name.lowercase()})"
        val keep={model.progress.saveWeight(requireNotNull(org.racedaydreams.domain.presentation.EntryNumbers.decimal(value)),LocalDate.parse(date),editId);value="";editId=null;question=null}
        CoachForm(form){
            CoachDateField("Measurement date",date,{date=it},latest=LocalDate.now())
            CoachTextInput(weightLabel,value,{value=it},true)
        }
        FormMessage(form)
        CoachButton(if(editId==null)"Add weight" else "Save measurement",{form.submit("Check the weight."){
            val kilograms=org.racedaydreams.coach.body.bodyWeightIn(weightLabel,value,s.massUnit)
            question=org.racedaydreams.domain.body.MeasurementPlausibility.weightQuestion(kilograms,s.weights.filter{it.id()!=editId}.maxByOrNull{it.at()}?.kilograms(),s.massUnit)
            if(question==null)keep()
        }})
        question?.let{ConfirmValueDialog(it,save=keep,change={question=null})}
    }
    points.takeLast(3).reversed().forEach{w->CoachCard{Text("${friendlyDate(w.at().atOffset(w.offset()).toLocalDate())} · ${decimal(s.massUnit.fromKilograms(w.kilograms()))} ${s.massUnit.name.lowercase()}");Text(org.racedaydreams.domain.activity.ActivitySources.friendly(org.racedaydreams.domain.activity.SourceIdentity(w.provider(),w.sourceId(),w.origin())))
        if(w.provider()=="manual")Row{TextButton(onClick={adding=true;editId=w.id();value=decimal(s.massUnit.fromKilograms(w.kilograms()));date=w.at().atOffset(w.offset()).toLocalDate().toString()}){Text("Edit")};TextButton(onClick={deleting=w.id()}){Text("Delete")}}
    }}
    deleting?.let{id->AlertDialog(onDismissRequest={deleting=null},title={Text("Delete this measurement?")},text={Text("It is removed from your weight history. This cannot be undone.")},
        confirmButton={TextButton(onClick={model.progress.deleteWeight(id);if(editId==id){editId=null;value=""};deleting=null}){Text("Delete")}},dismissButton={TextButton(onClick={deleting=null}){Text("Keep")}})}
}

private fun workoutSummary(w:org.racedaydreams.domain.PlannedWorkout,s:CoachUiState):String {
    val factor=if(s.profile?.preferences()?.units()==org.racedaydreams.domain.UnitSystem.IMPERIAL)1.609344 else 1.0
    val unit=if(factor>1)"mi"else "km"
    return org.racedaydreams.domain.presentation.CalendarData.label(w)+(w.distanceKm()?.let{" · ${formatDistance(it*1000,s)}"}?:w.duration()?.let{" · ${it.toMinutes()} min"}?:"")+w.segments().mapNotNull { segment ->
        val minimumPace = segment.minimumSecondsPerKm() ?: return@mapNotNull null
        val maximumPace = segment.maximumSecondsPerKm() ?: minimumPace
        " · ${formatPaceSeconds(minimumPace*factor)}–${formatPaceSeconds(maximumPace*factor)}/$unit"
    }.joinToString("")
}
