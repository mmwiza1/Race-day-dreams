package org.racedaydreams.coach
import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.*
import androidx.compose.foundation.layout.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.*
import org.racedaydreams.recording.RunRecordingService
import org.racedaydreams.data.RecordingStore

@Composable fun RecordingScreen(model:CoachViewModel,versionId:String?=null,workoutId:String?=null,hilly:Boolean=false,customSnapshot:String?=null,startWhenPermitted:Boolean=false,onSaved:(String)->Unit={}) {
    val context=LocalContext.current;val scope=rememberCoroutineScope();val status by RunRecordingService.status.collectAsState();val notice by RunRecordingService.message.collectAsState();var unfinished by remember{mutableStateOf<RecordingStore.Session?>(null)};var checked by remember{mutableStateOf(false)};var attempted by androidx.compose.runtime.saveable.rememberSaveable{mutableStateOf(false)};var discard by remember{mutableStateOf(false)};var recovery by remember{mutableStateOf<String?>(null)}
    // UX26-008: a permission warning is cleared once permission is granted (in-app or via
    // Settings) and whenever a new command is sent, so it never outlives its cause.
    val permissionWarning="Precise location is needed to record genuine distance. Other features remain available."
    androidx.lifecycle.compose.LifecycleEventEffect(androidx.lifecycle.Lifecycle.Event.ON_RESUME){if(recovery==permissionWarning&&context.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)==PackageManager.PERMISSION_GRANTED)recovery=null}
    fun send(action:String){recovery=null;try{val i=Intent(context,RunRecordingService::class.java).setAction(action).putExtra("planVersion",versionId).putExtra("workoutId",workoutId).putExtra("hilly",hilly).putExtra("customSnapshot",customSnapshot);if(action==RunRecordingService.START)context.startForegroundService(i)else context.startService(i)}catch(_:Exception){recovery="Recording did not start. Check location permission and keep the app open when starting. Your recordings are unchanged."}}
    val permission=rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()){r->if(r[Manifest.permission.ACCESS_FINE_LOCATION]==true)send(RunRecordingService.START)else recovery=permissionWarning}
    fun requestLocation()=permission.launch((listOf(Manifest.permission.ACCESS_FINE_LOCATION,Manifest.permission.ACCESS_COARSE_LOCATION)+if(android.os.Build.VERSION.SDK_INT>=33)listOf(Manifest.permission.POST_NOTIFICATIONS)else emptyList()).toTypedArray())
    var treadmillOpen by androidx.compose.runtime.saveable.rememberSaveable{mutableStateOf(false)}
    LaunchedEffect(status==null){if(status==null)model.refresh();unfinished=withContext(Dispatchers.IO){RecordingStore(context).unfinished()};checked=true}
    LaunchedEffect(checked){if(checked&&startWhenPermitted&&!attempted&&unfinished==null&&!RunRecordingService.running.value&&context.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)==PackageManager.PERMISSION_GRANTED){attempted=true;send(RunRecordingService.START)}}
    val retainedSummary by produceState<org.racedaydreams.storage.SqliteRecordingStaging.Recovery?>(null,unfinished) {
        value=withContext(Dispatchers.IO){unfinished?.let{runCatching{RecordingStore(context).recoverySummary(it)}.getOrNull()}}
    }
    val saved by RunRecordingService.savedActivity.collectAsState()
    val initialSaved=remember{RunRecordingService.savedActivity.value}
    LaunchedEffect(saved){saved?.takeIf{it!=initialSaved}?.let{model.refresh();onSaved(it)}}
    val running by RunRecordingService.running.collectAsState()
    val hr by RunRecordingService.heartRate.collectAsState()
    val workout by RunRecordingService.workoutState.collectAsState()
    val cue by RunRecordingService.cue.collectAsState()
    val race by RunRecordingService.raceContext.collectAsState()
    status?.let {
        ActiveRunPanel(
            it, workout, hr, cue, race, notice ?: recovery,
            model.state.value.profile?.preferences()?.units() == org.racedaydreams.domain.UnitSystem.IMPERIAL,
            ::send,
            diagnostics = {
                val state by model.state.collectAsState()
                DiagnosticExport(state)
            },
            journey = {
                val state by model.state.collectAsState()
                org.racedaydreams.coach.journeys.LiveJourney(
                    model.journeys, it.metres(), rememberJourneyLook(state)
                )
            },
        )
        return
    }
    CoachPage {
    ScreenHeader(Discipline.RUNNING, Glyph.RUN, "Running", if(workoutId!=null)"Live Coach"else "Record a run")
    // UX26-009: the reason a recording could not start sits above everything else, with every way
    // forward: grant, settings, an indoor run, or dismiss.
    if (recovery == permissionWarning)
        LocationPermissionNotice(
            grant = ::requestLocation,
            settings = {
                context.startActivity(Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    android.net.Uri.fromParts("package", context.packageName, null)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            },
            treadmill = if (unfinished == null) ({ treadmillOpen = true }) else null,
            dismiss = { recovery = null },
        )
    if(running&&status==null)Text("Preparing recording…")
    if(!running&&status==null&&unfinished==null)
        SharedRunStartCard(
            if (workoutId != null) "Ready for your workout" else "Ready to run",
            if (workoutId != null) "Live Coach guides each step. Distance, pace and route are recorded on this device, even with the screen locked."
            else "Distance, pace and route are recorded on this device, even with the screen locked.",
            "Start GPS recording",
        ) {
            if(context.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)==PackageManager.PERMISSION_GRANTED)send(RunRecordingService.START)else requestLocation()
        }
    if(!running&&status==null&&unfinished==null)RecordingReadiness()
    if(workoutId!=null&&status==null)Text("This uses the workout as planned. Starting does not change your race goal or usual days. Finish early or skip a step whenever needed.",style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
    if(status==null)WhyDetails("Phone GPS stays active with the screen locked. No route leaves your device. Elapsed time includes pauses; moving time excludes manual pauses. Poor fixes and gaps are excluded from distance.","Recording and privacy")
    if (checked && !running && unfinished == null) {
        key(treadmillOpen) {
            AndroidTreadmillEntry(
                model,
                versionId?.takeIf { workoutId != null },
                workoutId?.takeIf { versionId != null },
                startOpen = treadmillOpen,
                done = onSaved,
            )
        }
    }
    if(!running&&status==null&&unfinished!=null) {
        GuidanceCard {
            Text("Your recorded portion is safe",style=MaterialTheme.typography.titleLarge)
            retainedSummary?.let { summary ->
                Text("Time recorded: ${org.racedaydreams.domain.PaceCalculator.formatTime(java.time.Duration.ofMillis(summary.elapsedMillis))}")
                Text("Active ${org.racedaydreams.domain.PaceCalculator.formatTime(java.time.Duration.ofMillis(summary.activeMillis))} · ${summary.pointCount} GPS observations")
                if(summary.paused)Text("The run was paused at the last saved checkpoint.")
                if(summary.structured)Text("Your workout and completed steps are safe.")
            }
            Text("Recording was interrupted. Save what was recorded; time and movement after that point are unknown. GPS will not restart automatically.")
            // Part 1C: without two GPS positions the retained time can still be kept as time only.
            val timeOnly=retainedSummary?.let{it.pointCount<2}==true
            if(timeOnly)Text("No usable GPS route was recorded. Saving keeps the time only; distance and pace stay unavailable.")
            CoachButton(if(timeOnly)"Save as time-only run" else "Recover recorded portion") {
                scope.launch {
                    try { val id=withContext(Dispatchers.IO){RecordingStore(context).finish(unfinished!!,allowTimeOnly=timeOnly)};unfinished=null;model.refresh();onSaved(id) }
                    catch(_:Exception){recovery="The run could not be recovered yet. What was recorded is safe. Open this screen again to retry, or export the recording."}
                }
            }
        }
    }

    if(!running&&status==null&&unfinished!=null)TextButton(onClick={discard=true}){Text("Discard unfinished recording…")}
    if(discard)AlertDialog(onDismissRequest={discard=false},title={Text("Discard this run?")},text={Text("This permanently deletes the unfinished run. Export the recording first if you want to keep it.")},confirmButton={TextButton(onClick={discard=false;scope.launch{withContext(Dispatchers.IO){RecordingStore(context).discardUnfinished(unfinished!!.id)};unfinished=null}}){Text("Discard")}},dismissButton={TextButton(onClick={discard=false}){Text("Keep recording")}})
    saved?.let{id->TextButton(onClick={model.refresh();onSaved(id)}){Text("View last saved run")}}
    notice?.let{Text(it)};recovery?.takeIf{it!=permissionWarning}?.let{Text(it)}
    if(!running){
        val settings=remember{context.getSharedPreferences("live-coach",android.content.Context.MODE_PRIVATE)}
        var speech by remember{mutableStateOf(settings.getBoolean("speech",false))};var haptics by remember{mutableStateOf(settings.getBoolean("haptics",true))};var gentle by remember{mutableStateOf(settings.getLong("sustained",45000)==60000L)}
        var splitAnnouncements by remember{mutableStateOf(settings.getBoolean("splits",true))}
        var miles by remember{mutableStateOf(settings.getBoolean("miles",model.state.value.profile?.preferences()?.units()==org.racedaydreams.domain.UnitSystem.IMPERIAL))}
        LaunchedEffect(Unit){if(!settings.contains("miles"))settings.edit().putBoolean("miles",miles).apply()}
        ExpressiveSection("Audio and haptics", Glyph.TUNE, ChartHue.BLUE, caption = "Used while you record") {
            CheckRow("Announce recorded distance splits",splitAnnouncements){splitAnnouncements=it;settings.edit().putBoolean("splits",it).apply()}
            CheckRow("Use mile announcements",miles){miles=it;settings.edit().putBoolean("miles",it).apply()}
            CheckRow("Spoken cues (uses an installed offline voice)",speech){speech=it;settings.edit().putBoolean("speech",it).apply()}
            CheckRow("Transition haptics",haptics){haptics=it;settings.edit().putBoolean("haptics",it).apply()}
            CheckRow("Less frequent pace guidance",gentle){gentle=it;settings.edit().putLong("sustained",if(it)60000 else 45000).apply()}
        }
        RecordingSensors();RecordingFiles(model)
    }
}
}

/** The shared treadmill form with Android's date and text inputs. It never asks for location. */
@Composable
internal fun AndroidTreadmillEntry(
    model: CoachViewModel,
    versionId: String?,
    workoutId: String?,
    startOpen: Boolean = false,
    done: (String) -> Unit,
) {
    val state by model.state.collectAsState()
    SharedTreadmillEntry(
        state,
        model.runningEvidence,
        AndroidCoachCalendarDates,
        { java.time.LocalTime.parse(it).toString() },
        versionId,
        workoutId,
        done,
        startOpen,
    )
}

@Composable
internal fun LocationPermissionNotice(
    grant: () -> Unit,
    settings: () -> Unit,
    treadmill: (() -> Unit)?,
    dismiss: () -> Unit,
) =
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.errorContainer,
            contentColor = MaterialTheme.colorScheme.onErrorContainer,
        ),
        modifier = Modifier.fillMaxWidth().testTag("location-permission-notice")
            .semantics { liveRegion = LiveRegionMode.Assertive },
    ) {
        Column(Modifier.padding(CoachSpace.Inset), verticalArrangement = Arrangement.spacedBy(CoachSpace.Related)) {
            Text(
                "Location is off for this app",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.semantics { heading() },
            )
            Text("Precise location is needed to measure an outdoor run. Everything else still works, including indoor runs.")
            Button(grant, Modifier.fillMaxWidth().heightIn(min = CoachSpace.Touch)) { Text("Allow location") }
            OutlinedButton(settings, Modifier.fillMaxWidth().heightIn(min = CoachSpace.Touch)) { Text("Open app settings") }
            if (treadmill != null)
                OutlinedButton(treadmill, Modifier.fillMaxWidth().heightIn(min = CoachSpace.Touch)) { Text("Log an indoor run instead") }
            TextButton(dismiss, Modifier.heightIn(min = CoachSpace.Touch)) { Text("Not now") }
        }
    }
