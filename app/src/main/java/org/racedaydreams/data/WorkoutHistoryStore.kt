package org.racedaydreams.data

import android.content.Context
import android.os.Looper
import org.json.JSONObject
import org.racedaydreams.domain.PlannedWorkout
import org.racedaydreams.domain.WorkoutCategory
import org.racedaydreams.domain.activity.ActivityDates
import org.racedaydreams.domain.activity.WorkoutHistoryQuery.Kind
import org.racedaydreams.domain.strength.ExerciseSearch
import java.time.*

/** Keyset-paged metadata only. Never joins recording_points/events or hydrates routes. */
class WorkoutHistoryStore(context:Context,private val ownNames:Map<String,List<String>> = emptyMap()) {
    private val helper=ProfileDatabase.get(context)
    data class Cursor(val millis:Long,val id:String,val kind:Int)
    data class Row(val id:String,val kind:Kind,val date:LocalDate,val label:String,val distanceMetres:Double?,val minutes:Long?,val exerciseCount:Int?,val source:String?=null)
    data class Page(val rows:List<Row>,val next:Cursor?)
    fun page(kind:Kind,type:WorkoutCategory?,exerciseQuery:String,from:LocalDate?,through:LocalDate?,prescriptions:List<PlannedWorkout>,after:Cursor?=null,limit:Int=30,versions:List<org.racedaydreams.domain.coaching.PlanVersion> = emptyList()):Page {
        check(Looper.myLooper()!=Looper.getMainLooper()) { "History storage requires an IO thread." }
        require(limit in 1..100 && (from==null||through==null||!through.isBefore(from))) { "Check the selected date range." }
        val preservedTypes=versions.associate{v->v.id() to v.plan().workouts().associate{it.id() to it.category()}}
        val types=prescriptions.associate{it.id() to it.category()}
        val search=exerciseQuery.trim()
        val allowed=if(search.isEmpty())null else ExerciseSearch.search(CoachingStore(helperContext()).exercises(),search,emptySet(),emptyList(),emptySet(),ownNames).map{it.id()}.toSet()
        if(allowed!=null&&allowed.isEmpty())return Page(emptyList(),null)
        val includeRuns=kind!=Kind.STRENGTH&&search.isEmpty()
        val includeStrength=kind!=Kind.RUNNING&&type==null
        if(!includeRuns&&!includeStrength)return Page(emptyList(),null)
        // 0.42: a workout from the health app counts once, with or without exercises added to it.
        val gym=org.racedaydreams.storage.SqliteImportedWorkouts(AndroidSqlConnection.forApplication(helperContext()))
        val described=if(includeStrength)gym.described() else emptyList()
        val counted=if(described.isEmpty())emptySet() else gym.reading(described).counted
        val imports=described.associateBy{it.id}
        val rows=mutableListOf<Row>();var scanned=after;var lastIncluded:Cursor?=null
        val earliest=from?.atStartOfDay(ZoneOffset.UTC)?.toInstant()?.minusSeconds(18*3600)?.toEpochMilli()?:Long.MIN_VALUE
        val latest=through?.plusDays(1)?.atStartOfDay(ZoneOffset.UTC)?.toInstant()?.plusSeconds(18*3600)?.toEpochMilli()?:Long.MAX_VALUE
        while(true) {
            val args=mutableListOf(earliest.toString(),latest.toString())
            val seek=scanned?.let { args.addAll(listOf(it.millis.toString(),it.millis.toString(),it.id,it.id,it.kind.toString()));" AND (at<CAST(? AS INTEGER) OR (at=CAST(? AS INTEGER) AND (id>? OR (id=? AND kind>CAST(? AS INTEGER)))))" }?:""
            val sql="SELECT * FROM ("+
                "SELECT a.id,0 kind,a.start_millis at,a.payload,r.planned_workout_id linked,r.plan_version_id version FROM activities a LEFT JOIN run_responses r ON r.activity_id=a.id WHERE ${if(includeRuns)"1"else"0"} UNION ALL "+
                "SELECT id,1 kind,CAST(ROUND((julianday(started_at)-2440587.5)*86400000) AS INTEGER) at,payload,NULL linked,NULL version FROM strength_sessions WHERE ${if(includeStrength)"1"else"0"} UNION ALL "+
                "SELECT id,1 kind,start_seconds*1000 at,NULL payload,NULL linked,NULL version FROM imported_workouts WHERE ${if(includeStrength)"1"else"0"} AND id NOT IN (SELECT id FROM strength_sessions)"+
                ") WHERE at>=CAST(? AS INTEGER) AND at<=CAST(? AS INTEGER)"+seek+" ORDER BY at DESC,id,kind LIMIT 100"
            var count=0
            helper.readableDatabase.rawQuery(sql,args.toTypedArray()).use { c ->
                while(c.moveToNext()) {
                    count++;val cursor=Cursor(c.getLong(2),c.getString(0),c.getInt(1));scanned=cursor
                    val import=imports[cursor.id]
                    if(import!=null&&import.id !in counted)continue
                    if(c.isNull(3)) {
                        if(import==null||allowed!=null)continue
                        val day=import.start.atOffset(ZoneOffset.ofTotalSeconds(import.offsetSeconds)).toLocalDate()
                        if(from!=null&&day<from||through!=null&&day>through)continue
                        if(rows.size==limit)return Page(rows,lastIncluded)
                        rows.add(Row(import.id,Kind.STRENGTH,day,import.chosenKind.label,null,import.seconds/60,0,import.sourceApp))
                        lastIncluded=cursor
                        continue
                    }
                    val j=JSONObject(c.getString(3));val run=cursor.kind==0
                    val start=Instant.parse(j.getString(if(run)"start"else"startedAt"))
                    // Runs share one dating rule (audit B-01): source offset, else the device zone.
                    val offset=if(run)ActivityDates.offsetAt(start,ActivityDates.recordedOffset(j.getJSONObject("source").getString("provider"),j.optString("startOffset").takeIf{it.isNotBlank()&&it!="null"}?.let(ZoneOffset::of))) else ZoneOffset.of(j.getString("offset"))
                    val date=start.atOffset(offset).toLocalDate()
                    if(from!=null&&date<from||through!=null&&date>through)continue
                    val workoutId=if(c.isNull(4))j.optString("plannedWorkoutId")else c.getString(4)
                    val category=if(!run)null else if(!c.isNull(5)&&versions.isNotEmpty())preservedTypes[c.getString(5)]?.get(workoutId)else types[workoutId]
                    if(run&&type!=null&&category!=type)continue
                    val exercises=if(run)null else j.getJSONArray("exercises")
                    if(allowed!=null&&(0 until exercises!!.length()).none{exercises.getJSONObject(it).getJSONObject("exercise").getString("id") in allowed}&&(j.optJSONArray("remembered")?.let{r->(0 until r.length()).none{r.getJSONObject(it).getJSONObject("exercise").getString("id") in allowed}}?:true))continue
                    if(rows.size==limit)return Page(rows,lastIncluded)
                    rows.add(Row(cursor.id,if(run)Kind.RUNNING else Kind.STRENGTH,date,
                        if(!run)import?.chosenKind?.label?:"Strength"else category?.name?.lowercase()?.replace('_',' ')?:"Run",
                        if(run&&!j.isNull("distanceMetres"))j.getDouble("distanceMetres")else null,
                        if(run)null else Duration.parse(j.getString("duration")).takeUnless{it==org.racedaydreams.domain.strength.StrengthSession.UNRECORDED_DURATION}?.toMinutes(),exercises?.let{it.length()+(j.optJSONArray("remembered")?.length()?:0)},import?.sourceApp))
                    lastIncluded=cursor
                }
            }
            if(count<100)return Page(rows,null)
        }
    }
    // Keep only the application context; no Activity or UI can be retained by paging.
    private val appContext=context.applicationContext
    private fun helperContext()=appContext
}
