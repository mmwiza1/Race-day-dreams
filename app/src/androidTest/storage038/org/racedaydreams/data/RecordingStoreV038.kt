package org.racedaydreams.data

// 0.38 storage code, kept unchanged as an independent witness for old backups. Never used by the app.

import android.content.ContentValues
import android.content.Context
import org.json.JSONObject
import org.racedaydreams.domain.activity.*
import org.racedaydreams.domain.recording.RunMetricsEngine
import java.time.*

/** Staging and canonical finalization share one database transaction. All calls on IO. */
class RecordingStoreV038(context:Context) {
    private val contextRef=context.applicationContext
    private val helper=ProfileDatabase.get(context)
    data class Session(val id:String,val state:String,val start:Instant,val mono:Long,val last:Long)
    data class RecoverySummary(val elapsedMillis:Long,val activeMillis:Long,val points:Int,val paused:Boolean,val structured:Boolean)
    fun recoverySummary(session:Session):RecoverySummary {
        val db=helper.readableDatabase
        val events=mutableListOf<RunMetricsEngine.Event>()
        db.rawQuery("SELECT payload FROM recording_events WHERE session_id=? ORDER BY sequence",arrayOf(session.id)).use{c->while(c.moveToNext()){val j=JSONObject(c.getString(0));events.add(RunMetricsEngine.Event(j.getString("type"),j.getLong("mono"),Instant.parse(j.getString("wall"))))}}
        val count=db.rawQuery("SELECT COUNT(*) FROM recording_points WHERE session_id=?",arrayOf(session.id)).use{c->c.moveToFirst();c.getInt(0)}
        return RecoverySummary((session.last-session.mono).coerceAtLeast(0),org.racedaydreams.domain.recording.RecordingTimeline.activeMillis(session.mono,session.last,events),count,org.racedaydreams.domain.recording.RecordingTimeline.pausedAt(session.mono,session.last,events),SupportStoreV038(contextRef).get("execution",session.id)!=null)
    }
    fun unfinished():Session?=helper.readableDatabase.rawQuery("SELECT id,state,started_at,started_mono,last_mono FROM recording_sessions WHERE state IN ('ACTIVE','PAUSED','RECOVERABLE')",null).use{c->if(c.moveToFirst())Session(c.getString(0),c.getString(1),Instant.parse(c.getString(2)),c.getLong(3),c.getLong(4))else null}
    fun start(id:String,wall:Instant,mono:Long,execution:JSONObject?=null,origin:JSONObject?=null) {
        require(id.length in 1..256 && mono>=0)
        val db=helper.writableDatabase;db.beginTransaction()
        try {
            db.insertOrThrow("recording_sessions",null,ContentValues().apply{put("id",id);put("state","ACTIVE");put("started_at",wall.toString());put("started_mono",mono);put("last_mono",mono)})
            execution?.let{SupportStoreV038.put(db,"execution",id,it)}
            origin?.let{Release08StoreV038.put(db,"origin",id,it)}
            db.setTransactionSuccessful()
        } finally { db.endTransaction() }
    }
    fun flush(id:String,points:List<RunMetricsEngine.Point>,events:List<RunMetricsEngine.Event>,fromPoint:Int,fromEvent:Int,last:Long,state:String,executionContext:JSONObject?=null) {
        require(fromPoint in 0..points.size && fromEvent in 0..events.size)
        appendBatch(id,points.subList(fromPoint,points.size),events.subList(fromEvent,events.size),fromPoint,fromEvent,last,state,executionContext)
    }
    /** Bounded incremental disk batch; an identical committed retry is safe, a conflicting retry fails. */
    fun appendBatch(id:String,points:List<RunMetricsEngine.Point>,events:List<RunMetricsEngine.Event>,fromPoint:Int,fromEvent:Int,last:Long,state:String,executionContext:JSONObject?=null) {
        require(fromPoint>=0&&fromEvent>=0&&state in listOf("ACTIVE","PAUSED","RECOVERABLE"))
        val db=helper.writableDatabase;db.beginTransaction()
        try {
            val bounds=db.rawQuery("SELECT started_mono,last_mono,state FROM recording_sessions WHERE id=?",arrayOf(id)).use{c->check(c.moveToFirst()){ "No staged recording" };check(c.getString(2)!="FINISHED"){ "Recording already finished" };c.getLong(0) to c.getLong(1)}
            fun nextSequence(table:String)=db.rawQuery("SELECT MAX(sequence) FROM $table WHERE session_id=?",arrayOf(id)).use{c->if(c.moveToFirst()&&!c.isNull(0))c.getInt(0)+1 else 0}
            require(fromPoint<=nextSequence("recording_points")&&fromEvent<=nextSequence("recording_events")){"Staging sequences cannot have gaps"}
            require(last>=bounds.second){"Staged time cannot move backwards"}
            fun append(table:String,sequence:Int,payload:String) {
                val values=ContentValues().apply{put("session_id",id);put("sequence",sequence);put("payload",payload)}
                if(db.insertWithOnConflict(table,null,values,android.database.sqlite.SQLiteDatabase.CONFLICT_IGNORE)==-1L) {
                    val same=db.rawQuery("SELECT payload FROM $table WHERE session_id=? AND sequence=?",arrayOf(id,sequence.toString())).use{c->c.moveToFirst()&&JSONObject(c.getString(0)).toString()==JSONObject(payload).toString()}
                    check(same){"Conflicting staged evidence; original samples retained"}
                }
            }
            points.forEachIndexed { i,p -> require(p.fix().monotonicMillis() in bounds.first..last);append("recording_points",fromPoint+i,encode(p).toString()) }
            events.forEachIndexed { i,e -> require(e.monotonicMillis() in bounds.first..last);append("recording_events",fromEvent+i,JSONObject().put("type",e.type()).put("mono",e.monotonicMillis()).put("wall",e.timestamp().toString()).put("value",e.value() as Any?).toString()) }
            check(db.update("recording_sessions",ContentValues().apply{put("last_mono",last);put("state",state)},"id=? AND state!='FINISHED'",arrayOf(id))==1)
            executionContext?.let{SupportStoreV038.put(db,"execution",id,it)}
            db.setTransactionSuccessful()
        }finally{db.endTransaction()}
    }
    /** Points saved at [from] and later, in order; staging sequences are append-only and gap-free. */
    fun pointsFrom(id:String,from:Int):List<RunMetricsEngine.Point>{require(from>=0);val out=mutableListOf<RunMetricsEngine.Point>();helper.readableDatabase.rawQuery("SELECT sequence,payload FROM recording_points WHERE session_id=? AND sequence>=? ORDER BY sequence",arrayOf(id,from.toString())).use{c->while(c.moveToNext()){check(c.getInt(0)==from+out.size){"Staged route sequence gap"};out.add(decode(JSONObject(c.getString(1))))}};return out}
    fun points(id:String):List<RunMetricsEngine.Point>{val out=mutableListOf<RunMetricsEngine.Point>();helper.readableDatabase.rawQuery("SELECT payload FROM recording_points WHERE session_id=? ORDER BY sequence",arrayOf(id)).use{c->while(c.moveToNext())out.add(decode(JSONObject(c.getString(0))))};return out}
    data class Pause(val start:Long,val duration:Long,val metres:Double)
    fun pauses(id:String):List<Pause>{val points=points(id);val out=mutableListOf<Pause>();var start:Long?=null;helper.readableDatabase.rawQuery("SELECT payload FROM recording_events WHERE session_id=? ORDER BY sequence",arrayOf(id)).use{c->while(c.moveToNext()){val j=JSONObject(c.getString(0));val type=j.getString("type");if(type in listOf("PAUSE","AUTO_PAUSE"))start=j.getLong("mono");if(type in listOf("RESUME","AUTO_RESUME","FINISH")){start?.let{t->out.add(Pause(t,(j.getLong("mono")-t).coerceAtLeast(0),points.lastOrNull{it.fix().monotonicMillis()<=t}?.cumulativeMetres()?:0.0))};start=null}}};return out}
    fun discardUnfinished(id:String){val db=helper.writableDatabase;db.beginTransaction();try{if(db.delete("recording_sessions","id=? AND state IN ('ACTIVE','PAUSED','RECOVERABLE')",arrayOf(id))==1){db.delete("coach_support","kind='execution' AND id=?",arrayOf(id));db.delete("release08","kind='origin' AND id=?",arrayOf(id))};db.setTransactionSuccessful()}finally{db.endTransaction()}}
    fun recoverable(){helper.writableDatabase.execSQL("UPDATE recording_sessions SET state='RECOVERABLE' WHERE state IN ('ACTIVE','PAUSED')")}
    /** [allowTimeOnly]: the runner explicitly chose to keep a run without a usable route (Part 1C). */
    @JvmOverloads fun finish(session:Session,movingMillis:Long?=null,provider:String=if(session.id.startsWith("gpx-"))"gpx"else"rdd",recovered:Boolean=true,allowTimeOnly:Boolean=false):String {
        val db=helper.writableDatabase;db.beginTransaction();try{
            val retained=db.rawQuery("SELECT state,activity_id,started_mono,last_mono FROM recording_sessions WHERE id=?",arrayOf(session.id)).use{c->check(c.moveToFirst()){ "Staging not found; existing data retained" };require(c.getLong(2)==session.mono&&c.getLong(3)==session.last){"Staging changed; reload recovery before finishing"};if(c.getString(0)=="FINISHED")c.getString(1)else null}
            if(retained!=null){db.setTransactionSuccessful();return retained}
            val points=points(session.id);require(points.size>=2||allowTimeOnly){"At least two usable GPS points are needed. Staged evidence is retained."}
            val timeline=mutableListOf<RunMetricsEngine.Event>()
            db.rawQuery("SELECT payload FROM recording_events WHERE session_id=? ORDER BY sequence",arrayOf(session.id)).use{c->while(c.moveToNext()){val j=JSONObject(c.getString(0));timeline.add(RunMetricsEngine.Event(j.getString("type"),j.getLong("mono"),Instant.parse(j.getString("wall"))))}}
            val active=movingMillis?:org.racedaydreams.domain.recording.RecordingTimeline.activeMillis(session.mono,session.last,timeline)
            // Only this app's live recordings are assessed; imported GPX keeps its own semantics.
            val quality=if(provider=="rdd")org.racedaydreams.domain.recording.RecordingTimeline.quality(session.mono,session.last,points,timeline,recovered)else null
            val counts=quality==null||quality.level==org.racedaydreams.domain.activity.RecordingQualityLevel.MEASURED
            val countedDistance=points.lastOrNull()?.cumulativeMetres()?.takeIf{counts}
            val elapsed=(session.last-session.mono).coerceAtLeast(1);val samples=if(quality?.level==org.racedaydreams.domain.activity.RecordingQualityLevel.TIME_ONLY)emptyList()else points.map{p->DistanceSample(Duration.ofMillis(p.fix().monotonicMillis()-session.mono),p.cumulativeMetres(),p.heartRate(),p.cadence(),p.fix().altitude(),p.discontinuity())}
            val hr=points.mapNotNull{it.heartRate()};val cad=points.mapNotNull{it.cadence()};val id="$provider:${session.id}"
            val a=ActivityRecord(id,SourceIdentity(provider,session.id,"org.racedaydreams"),session.start,session.start.plusMillis(elapsed),ZoneOffset.UTC,ZoneOffset.UTC,countedDistance,if(provider=="gpx")null else Duration.ofMillis(active.coerceIn(0,elapsed)),hr.takeIf{it.isNotEmpty()}?.average(),hr.maxOrNull(),null,cad.takeIf{it.isNotEmpty()}?.average(),null,"${if(provider=="rdd")"Recorded on this phone"else"Imported GPX (accuracy not supplied by file)"}. Distance excludes gaps; raw timestamps and events retained.",samples,emptyList(),null,null,emptyMap(),null,quality)
            Release08StoreV038(contextRef).get("origin",session.id)?.optString("dreamRoute")?.takeIf{it.isNotBlank()&&it!="null"}?.let{route->
                val distance=countedDistance?:0.0;if(distance>0)SupportStoreV038(contextRef).save("dream",id,JSONObject().put("version",1).put("route",route).put("start",0).put("distance",distance).put("assignedAt",Instant.now().toString()))
            }
            FeatureStoreV038.putActivity(db,a,true)
            db.update("recording_sessions",ContentValues().apply{put("state","FINISHED");put("activity_id",id)},"id=?",arrayOf(session.id));SupportStoreV038(contextRef).linkFinished(session.id,id,recovered,counts&&timeline.none{it.type()==RunMetricsEngine.LATE_DISTANCE});db.setTransactionSuccessful();return id
        }finally{db.endTransaction()}
    }
    fun existingActivity(id:String):String?=helper.readableDatabase.rawQuery("SELECT activity_id FROM recording_sessions WHERE id=?",arrayOf(id)).use{if(it.moveToFirst()&&!it.isNull(0))it.getString(0)else null}
    fun importRecording(id:String,wall:Instant,last:Long,points:List<RunMetricsEngine.Point>,events:List<RunMetricsEngine.Event>){val db=helper.writableDatabase;db.beginTransaction();try{start(id,wall,0);flush(id,points,events,0,0,last,"ACTIVE");db.setTransactionSuccessful()}finally{db.endTransaction()}}
    fun finished():List<Pair<String,String>>{val out=mutableListOf<Pair<String,String>>();helper.readableDatabase.rawQuery("SELECT id,started_at FROM recording_sessions WHERE state='FINISHED' ORDER BY started_at DESC",null).use{while(it.moveToNext())out.add(it.getString(0) to it.getString(1))};return out}
    companion object {
        /** Native sample streams are normalized rows, not a multi-MiB SQLite cursor cell. */
        @JvmStatic fun withRetainedSamples(db:android.database.sqlite.SQLiteDatabase,a:ActivityRecord):ActivityRecord {
            // A time-only recording has no route: its one or no retained point is not reattached.
            if(a.samples().isNotEmpty()||a.source().provider() !in listOf("rdd","gpx")||a.recordingQuality()?.level==org.racedaydreams.domain.activity.RecordingQualityLevel.TIME_ONLY)return a
            var id:String?=null;var mono=0L
            db.rawQuery("SELECT id,started_mono FROM recording_sessions WHERE activity_id=? AND state='FINISHED'",arrayOf(a.id())).use{c->if(c.moveToFirst()){id=c.getString(0);mono=c.getLong(1)}}
            val key=id?:return a;val samples=mutableListOf<DistanceSample>()
            db.rawQuery("SELECT payload FROM recording_points WHERE session_id=? ORDER BY sequence",arrayOf(key)).use{c->while(c.moveToNext()){val p=decode(JSONObject(c.getString(0)));samples.add(DistanceSample(Duration.ofMillis(p.fix().monotonicMillis()-mono),p.cumulativeMetres(),p.heartRate(),p.cadence(),p.fix().altitude(),p.discontinuity()))}}
            // UX26-002: a corrected distance no longer matches the raw recording's samples.
            return if(org.racedaydreams.domain.activity.RecordedDistance.wasCorrected(a,samples))a else a.copy(samples=samples)
        }
        /** Recompute qualified PB evidence after metadata and companion archive restore. */
        @JvmStatic fun restoreRetainedSamples(db:android.database.sqlite.SQLiteDatabase){
            val payloads=mutableListOf<String>()
            db.rawQuery("SELECT a.payload FROM recording_sessions s JOIN activities a ON a.id=s.activity_id WHERE s.state='FINISHED' AND a.provider IN ('rdd','gpx')",null).use{c->while(c.moveToNext())payloads.add(c.getString(0))}
            for(payload in payloads){val a=FeatureJson.activity(JSONObject(payload));val full=withRetainedSamples(db,a);if(full.samples().isNotEmpty())FeatureStoreV038.putActivity(db,full,false)}
        }

        fun encode(p:RunMetricsEngine.Point):JSONObject=JSONObject().put("wall",p.fix().timestamp().toString()).put("mono",p.fix().monotonicMillis()).put("lat",p.fix().latitude()).put("lon",p.fix().longitude()).put("accuracy",p.fix().accuracy() as Any?).put("alt",p.fix().altitude() as Any?).put("vertical",p.fix().verticalAccuracy() as Any?).put("speed",p.fix().speed() as Any?).put("distance",p.cumulativeMetres()).put("active",p.activeMillis()).put("segment",p.segment()).put("gap",p.discontinuity()).put("hr",p.heartRate() as Any?).put("cadence",p.cadence() as Any?)
        private fun JSONObject.optional(key:String):Double?=if(has(key)&&!isNull(key))getDouble(key)else null
        fun decode(j:JSONObject)=RunMetricsEngine.Point(RunMetricsEngine.Fix(Instant.parse(j.getString("wall")),j.getLong("mono"),j.getDouble("lat"),j.getDouble("lon"),j.optional("accuracy"),j.optional("alt"),j.optional("vertical"),j.optional("speed")),j.getDouble("distance"),j.getLong("active"),j.getInt("segment"),j.getBoolean("gap"),j.optional("hr"),j.optional("cadence"))
    }
}
