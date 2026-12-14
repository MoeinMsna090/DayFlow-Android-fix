package com.dayflow.app

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.graphics.Typeface
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.ibm.icu.util.PersianCalendar
import com.ibm.icu.util.ULocale
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

private val Night = Color(0xFF071A20)
private val NightPanel = Color(0xFF102B32)
private val Mint = Color(0xFF8DD9D1)
private val LightBg = Color(0xFFF1F6F4)
private val LightPanel = Color(0xFFFFFFFF)
private val LightInk = Color(0xFF183238)
private val MutedDark = Color(0xFF9AB2B5)
private val MutedLight = Color(0xFF708589)
private val dayNames = listOf("شنبه","یکشنبه","دوشنبه","سه‌شنبه","چهارشنبه","پنجشنبه","جمعه")
private val monthNames = listOf("فروردین","اردیبهشت","خرداد","تیر","مرداد","شهریور","مهر","آبان","آذر","دی","بهمن","اسفند")

private fun todayIso(): String {
    val f = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    f.timeZone = TimeZone.getTimeZone("Asia/Tehran")
    return f.format(Date())
}
private fun addDaysIso(date: String, amount: Int): String {
    val c = Calendar.getInstance(TimeZone.getTimeZone("Asia/Tehran"))
    c.time = parseIso(date)
    c.add(Calendar.DAY_OF_YEAR, amount)
    return isoDate(c.time)
}
private fun parseUserDate(value: String): String? {
    val normalized = value.trim().map { ch ->
        when (ch) {
            in '۰'..'۹' -> ('0'.code + (ch.code - '۰'.code)).toChar()
            in '٠'..'٩' -> ('0'.code + (ch.code - '٠'.code)).toChar()
            else -> ch
        }
    }.joinToString("")
    return try {
        if (normalized.matches(Regex("\\d{4}-\\d{2}-\\d{2}"))) {
            val f = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            f.timeZone = TimeZone.getTimeZone("Asia/Tehran")
            f.isLenient = false
            isoDate(f.parse(normalized) ?: return null)
        } else {
            val m = Regex("(\\d{4})[./-](\\d{1,2})[./-](\\d{1,2})").matchEntire(normalized) ?: return null
            val y = m.groupValues[1].toInt()
            val mo = m.groupValues[2].toInt()
            val d = m.groupValues[3].toInt()
            if (mo !in 1..12 || d !in 1..monthLength(y,mo-1)) return null
            isoDate(fromJalali(y,mo,d))
        }
    } catch (_: Exception) { null }
}
private fun isoDate(date: Date): String {
    val f = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    f.timeZone = TimeZone.getTimeZone("Asia/Tehran")
    return f.format(date)
}
private fun parseIso(s: String): Date {
    val f = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    f.timeZone = TimeZone.getTimeZone("Asia/Tehran")
    f.isLenient = false
    return f.parse(s) ?: Date()
}
private fun jalaliParts(date: Date): Triple<Int,Int,Int> {
    val c = PersianCalendar(TimeZone.getTimeZone("Asia/Tehran"), ULocale.forLocale(Locale("fa", "IR")))
    c.setTime(date)
    return Triple(c.get(PersianCalendar.YEAR), c.get(PersianCalendar.MONTH) + 1, c.get(PersianCalendar.DAY_OF_MONTH))
}
private fun jalali(date: Date): String {
    val (y,m,d) = jalaliParts(date)
    return "%04d/%02d/%02d".format(Locale.US,y,m,d)
}
private fun jalaliWeekday(date: Date): String {
    val c = Calendar.getInstance(TimeZone.getTimeZone("Asia/Tehran"))
    c.setTime(date)
    return dayNames[c.get(Calendar.DAY_OF_WEEK) % 7]
}
private fun jalaliMonthStart(year: Int, month0: Int): Date {
    val c = PersianCalendar(TimeZone.getTimeZone("Asia/Tehran"), ULocale.forLocale(Locale("fa", "IR")))
    c.clear()
    c.set(PersianCalendar.YEAR, year)
    c.set(PersianCalendar.MONTH, month0)
    c.set(PersianCalendar.DAY_OF_MONTH, 1)
    return c.getTime()
}
private fun addJalaliMonths(date: Date, amount: Int): Date {
    val c = PersianCalendar(TimeZone.getTimeZone("Asia/Tehran"), ULocale.forLocale(Locale("fa", "IR")))
    c.setTime(date)
    c.add(PersianCalendar.MONTH, amount)
    return c.getTime()
}
private fun monthLength(year: Int, month0: Int): Int {
    val c = PersianCalendar(TimeZone.getTimeZone("Asia/Tehran"), ULocale.forLocale(Locale("fa", "IR")))
    c.clear()
    c.set(PersianCalendar.YEAR, year)
    c.set(PersianCalendar.MONTH, month0)
    c.set(PersianCalendar.DAY_OF_MONTH, 1)
    return c.getActualMaximum(PersianCalendar.DAY_OF_MONTH)
}
private fun fromJalali(year: Int, month: Int, day: Int): Date {
    val c = PersianCalendar(TimeZone.getTimeZone("Asia/Tehran"), ULocale.forLocale(Locale("fa", "IR")))
    c.clear()
    c.set(PersianCalendar.YEAR, year)
    c.set(PersianCalendar.MONTH, month - 1)
    c.set(PersianCalendar.DAY_OF_MONTH, day)
    return c.getTime()
}
private fun tehranClock(): String {
    val f = SimpleDateFormat("HH:mm:ss", Locale.US)
    f.timeZone = TimeZone.getTimeZone("Asia/Tehran")
    return f.format(Date())
}
private fun priorityText(p: Int) = when(p) { 2 -> "زیاد"; 1 -> "متوسط"; else -> "کم" }

data class Task(val id:Int, val title:String, val description:String, val date:String, val priority:Int, val start:String, val end:String, val done:Boolean, val sort:Int)
data class Weekly(val id:Int, val title:String, val description:String, val mask:Int, val priority:Int, val active:Boolean)
data class Note(val id:Int, val date:String, val title:String, val content:String)
data class Occurrence(val weeklyId:Int, val date:String, val done:Boolean)

class PlannerDb(context: Context) : SQLiteOpenHelper(context, "dayflow.db", null, 1) {
    override fun onConfigure(db: SQLiteDatabase) {
        db.setForeignKeyConstraintsEnabled(true)
    }
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("""CREATE TABLE daily_tasks(id INTEGER PRIMARY KEY AUTOINCREMENT,title TEXT NOT NULL,description TEXT NOT NULL DEFAULT '',task_date TEXT NOT NULL,priority INTEGER NOT NULL DEFAULT 1,start_time TEXT NOT NULL DEFAULT '',end_time TEXT NOT NULL DEFAULT '',is_completed INTEGER NOT NULL DEFAULT 0,sort_order INTEGER NOT NULL DEFAULT 0,created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP)""")
        db.execSQL("""CREATE TABLE weekly_tasks(id INTEGER PRIMARY KEY AUTOINCREMENT,title TEXT NOT NULL,description TEXT NOT NULL DEFAULT '',weekday_mask INTEGER NOT NULL,priority INTEGER NOT NULL DEFAULT 1,is_active INTEGER NOT NULL DEFAULT 1,created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP)""")
        db.execSQL("""CREATE TABLE task_completions(id INTEGER PRIMARY KEY AUTOINCREMENT,weekly_task_id INTEGER NOT NULL,occurrence_date TEXT NOT NULL,is_completed INTEGER NOT NULL DEFAULT 0,completed_at TEXT,UNIQUE(weekly_task_id,occurrence_date),FOREIGN KEY(weekly_task_id) REFERENCES weekly_tasks(id) ON DELETE CASCADE)""")
        db.execSQL("""CREATE TABLE notes(id INTEGER PRIMARY KEY AUTOINCREMENT,note_date TEXT NOT NULL,title TEXT NOT NULL,content TEXT NOT NULL,created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP,updated_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP)""")
        db.execSQL("""CREATE TABLE settings(key TEXT PRIMARY KEY,value TEXT NOT NULL)""")
        db.execSQL("CREATE INDEX idx_daily_date ON daily_tasks(task_date)")
        db.execSQL("CREATE INDEX idx_notes_date ON notes(note_date)")
    }
    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {}
    fun setting(key:String, default:String=""):String {
        readableDatabase.rawQuery("SELECT value FROM settings WHERE key=?", arrayOf(key)).use { if(it.moveToFirst()) return it.getString(0) }
        return default
    }
    fun setSetting(key:String,value:String) {
        val v=ContentValues().apply { put("key",key);put("value",value) }
        writableDatabase.insertWithOnConflict("settings",null,v,SQLiteDatabase.CONFLICT_REPLACE)
    }
    fun tasks(date:String):List<Task> {
        val out= mutableListOf<Task>()
        readableDatabase.rawQuery("SELECT id,title,description,task_date,priority,start_time,end_time,is_completed,sort_order FROM daily_tasks WHERE task_date=? ORDER BY sort_order,priority DESC,id DESC",arrayOf(date)).use {
            while(it.moveToNext()) out += Task(it.getInt(0),it.getString(1),it.getString(2),it.getString(3),it.getInt(4),it.getString(5),it.getString(6),it.getInt(7)==1,it.getInt(8))
        }
        return out
    }
    fun allTasks():List<Task> {
        val out= mutableListOf<Task>()
        readableDatabase.rawQuery("SELECT id,title,description,task_date,priority,start_time,end_time,is_completed,sort_order FROM daily_tasks ORDER BY task_date,sort_order,id",null).use {
            while(it.moveToNext()) out += Task(it.getInt(0),it.getString(1),it.getString(2),it.getString(3),it.getInt(4),it.getString(5),it.getString(6),it.getInt(7)==1,it.getInt(8))
        }
        return out
    }
    fun saveTask(t:Task) {
        val v=ContentValues().apply { put("title",t.title);put("description",t.description);put("task_date",t.date);put("priority",t.priority);put("start_time",t.start);put("end_time",t.end);put("is_completed",if(t.done)1 else 0);put("sort_order",t.sort) }
        if(t.id==0) writableDatabase.insert("daily_tasks",null,v) else writableDatabase.update("daily_tasks",v,"id=?",arrayOf(t.id.toString()))
    }
    fun toggleTask(id:Int,done:Boolean) { writableDatabase.execSQL("UPDATE daily_tasks SET is_completed=? WHERE id=?",arrayOf(if(done)1 else 0,id)) }
    fun deleteTask(id:Int) { writableDatabase.delete("daily_tasks","id=?",arrayOf(id.toString())) }
    fun weekly():List<Weekly> {
        val out= mutableListOf<Weekly>()
        readableDatabase.rawQuery("SELECT id,title,description,weekday_mask,priority,is_active FROM weekly_tasks ORDER BY id DESC",null).use {
            while(it.moveToNext()) out+=Weekly(it.getInt(0),it.getString(1),it.getString(2),it.getInt(3),it.getInt(4),it.getInt(5)==1)
        }
        return out
    }
    fun saveWeekly(w:Weekly) {
        val v=ContentValues().apply { put("title",w.title);put("description",w.description);put("weekday_mask",w.mask);put("priority",w.priority);put("is_active",if(w.active)1 else 0) }
        if(w.id==0) writableDatabase.insert("weekly_tasks",null,v) else writableDatabase.update("weekly_tasks",v,"id=?",arrayOf(w.id.toString()))
    }
    fun deleteWeekly(id:Int) { writableDatabase.delete("weekly_tasks","id=?",arrayOf(id.toString())) }
    fun occurrence(id:Int,date:String):Boolean {
        readableDatabase.rawQuery("SELECT is_completed FROM task_completions WHERE weekly_task_id=? AND occurrence_date=?",arrayOf(id.toString(),date)).use { if(it.moveToFirst()) return it.getInt(0)==1 }
        return false
    }
    fun setOccurrence(id:Int,date:String,done:Boolean) {
        val v=ContentValues().apply { put("weekly_task_id",id);put("occurrence_date",date);put("is_completed",if(done)1 else 0);put("completed_at",if(done)System.currentTimeMillis().toString() else null) }
        writableDatabase.insertWithOnConflict("task_completions",null,v,SQLiteDatabase.CONFLICT_REPLACE)
    }
    fun notes(date:String):List<Note> {
        val out= mutableListOf<Note>()
        readableDatabase.rawQuery("SELECT id,note_date,title,content FROM notes WHERE note_date=? ORDER BY id DESC",arrayOf(date)).use {
            while(it.moveToNext()) out+=Note(it.getInt(0),it.getString(1),it.getString(2),it.getString(3))
        }
        return out
    }
    fun saveNote(n:Note) {
        val v=ContentValues().apply { put("note_date",n.date);put("title",n.title);put("content",n.content);put("updated_at",System.currentTimeMillis().toString()) }
        if(n.id==0) writableDatabase.insert("notes",null,v) else writableDatabase.update("notes",v,"id=?",arrayOf(n.id.toString()))
    }
    fun deleteNote(id:Int) { writableDatabase.delete("notes","id=?",arrayOf(id.toString())) }
    fun dayHasData(date:String):Boolean = tasks(date).isNotEmpty() || notes(date).isNotEmpty() || weeklyForDate(date).isNotEmpty()
    fun weeklyForDate(date:String):List<Weekly> {
        val dow=Calendar.getInstance(TimeZone.getTimeZone("Asia/Tehran")).apply { time=parseIso(date) }.get(Calendar.DAY_OF_WEEK)
        val satIndex=dow % 7
        return weekly().filter { it.active && (it.mask and (1 shl satIndex))!=0 }
    }
    fun exportTo(uri:Uri,context:Context) {
        val source=File(context.getDatabasePath("dayflow.db").path)
        close()
        context.contentResolver.openOutputStream(uri,"wt")!!.use { out -> source.inputStream().use { it.copyTo(out) } }
    }
    fun importFrom(uri:Uri,context:Context) {
        close()
        val target=context.getDatabasePath("dayflow.db")
        val temp=File(target.parentFile,"dayflow.restore.tmp")
        context.contentResolver.openInputStream(uri)!!.use { input -> temp.outputStream().use { input.copyTo(it) } }
        val check=SQLiteDatabase.openDatabase(temp.path,null,SQLiteDatabase.OPEN_READONLY)
        check.rawQuery("PRAGMA integrity_check",null).use { if(!it.moveToFirst() || it.getString(0)!="ok") { check.close();temp.delete();error("فایل پشتیبان سالم نیست.") } }
        val required = setOf("daily_tasks","weekly_tasks","task_completions","notes","settings")
        val found = mutableSetOf<String>()
        check.rawQuery("SELECT name FROM sqlite_master WHERE type='table'",null).use { c -> while(c.moveToNext()) found.add(c.getString(0)) }
        check.close()
        if (!found.containsAll(required)) { temp.delete(); error("ساختار فایل پشتیبان با DayFlow سازگار نیست.") }
        File(target.path + "-wal").delete()
        File(target.path + "-shm").delete()
        target.delete()
        check(temp.renameTo(target)) { "بازیابی فایل پشتیبان انجام نشد." }
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState:Bundle?) {
        super.onCreate(savedInstanceState)
        val db=PlannerDb(this)
        setContent { DayFlowApp(db) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DayFlowApp(db:PlannerDb) {
    val context= LocalContext.current
    var dark by remember { mutableStateOf(db.setting("dark","true")=="true") }
    var selectedFont by remember { mutableStateOf(db.setting("font","")) }
    var fontFamily by remember { mutableStateOf(loadFont(selectedFont)) }
    var page by remember { mutableStateOf("پیشخوان") }
    var menuOpen by remember { mutableStateOf(false) }
    var selectedDate by remember { mutableStateOf(todayIso()) }
    var monthAnchor by remember { mutableStateOf(Date()) }
    var refresh by remember { mutableIntStateOf(0) }
    var clock by remember { mutableStateOf(tehranClock()) }
    LaunchedEffect(Unit) { while(true) { clock=tehranClock(); kotlinx.coroutines.delay(1000) } }
    val fontPicker=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri:Uri? ->
        if(uri!=null) try {
            context.contentResolver.openInputStream(uri)!!.use { input ->
                val f=File(context.filesDir,"font-${System.currentTimeMillis()}.ttf")
                f.outputStream().use { input.copyTo(it) }
                Typeface.createFromFile(f)
                selectedFont=f.absolutePath; db.setSetting("font",selectedFont)
                fontFamily=loadFont(selectedFont)
            }
        } catch (_:Exception) { selectedFont="";fontFamily=FontFamily.Default }
    }
    val backupExport=rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
        if(uri!=null) try { db.exportTo(uri,context); refresh++ } catch (_:Exception) {}
    }
    val backupImport=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if(uri!=null) try { db.importFrom(uri,context); refresh++ } catch (_:Exception) {}
    }
    val bg=if(dark) Night else LightBg
    val panel=if(dark) NightPanel else LightPanel
    val fg=if(dark) Color(0xFFF2FAF8) else LightInk
    val muted=if(dark) MutedDark else MutedLight
    val scheme=if(dark) darkColorScheme(primary=Mint,background=bg,surface=panel,onSurface=fg) else lightColorScheme(primary=Color(0xFF247D78),background=bg,surface=panel,onSurface=fg)
    MaterialTheme(colorScheme=scheme,typography=Typography(bodyLarge=Typography().bodyLarge.copy(fontFamily=fontFamily),bodyMedium=Typography().bodyMedium.copy(fontFamily=fontFamily),titleLarge=Typography().titleLarge.copy(fontFamily=fontFamily))) {
        CompositionLocalProvider(LocalContentColor provides fg, LocalLayoutDirection provides LayoutDirection.Rtl) {
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(bg,if(dark) Color(0xFF0B3038) else Color(0xFFE7F1EF))))) {
                Column(Modifier.fillMaxSize().padding(horizontal=16.dp)) {
                    Spacer(Modifier.height(20.dp))
                    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("DayFlow  ·  $clock",fontSize=12.sp,color=muted)
                            Text(page,fontSize=25.sp,fontWeight=FontWeight.Bold)
                            Text(if(page=="پیشخوان") "برنامه‌ریز شخصی شما · ${jalali(Date())}" else "مدیریت و برنامه‌ریزی روزهای شما",fontSize=12.sp,color=muted)
                        }
                        Surface(shape=CircleShape,color=panel,border=BorderStroke(1.dp,muted.copy(.25f))) {
                            IconButton(onClick={ dark=!dark;db.setSetting("dark",dark.toString()) }) { Icon(if(dark) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,null) }
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    AnimatedContent(targetState=page,transitionSpec={
                        (fadeIn(tween(190))+slideInHorizontally(tween(220)){it/12}) togetherWith
                            (fadeOut(tween(130))+slideOutHorizontally(tween(180)){-it/12})
                    },label="page",modifier=Modifier.weight(1f)) { target ->
                        Page(target,db,selectedDate,{selectedDate=it},monthAnchor,{monthAnchor=it},refresh,{refresh++},panel,fg,muted,fontFamily,dark,
                            onTheme={dark=it;db.setSetting("dark",it.toString())},
                            onResetFont={ selectedFont="";fontFamily=FontFamily.Default;db.setSetting("font","") },
                            onFont={fontPicker.launch(arrayOf("font/ttf","application/x-font-ttf","application/octet-stream"))},
                            onBackup={backupExport.launch("DayFlow-backup.db")},
                            onRestore={backupImport.launch(arrayOf("*/*"))})
                    }
                    Spacer(Modifier.height(10.dp))
                    BottomBar(page,{page=it;menuOpen=false},menuOpen,{menuOpen=!menuOpen},panel,fg,dark)
                    Spacer(Modifier.height(12.dp))
                }
                if(menuOpen) {
                    Box(Modifier.fillMaxSize().background(Color.Black.copy(.35f)).clickable { menuOpen=false })
                    Column(Modifier.align(Alignment.BottomEnd).padding(end=16.dp,bottom=94.dp).width(260.dp)
                        .shadow(20.dp,RoundedCornerShape(26.dp)).clip(RoundedCornerShape(26.dp))
                        .background(panel).border(1.dp,muted.copy(.25f),RoundedCornerShape(26.dp)).padding(14.dp)) {
                        Text("همه بخش‌ها",fontWeight=FontWeight.Bold,fontSize=16.sp)
                        Spacer(Modifier.height(10.dp))
                        val entries=listOf("پیشخوان" to Icons.Outlined.Home,"تقویم" to Icons.Outlined.CalendarMonth,"برنامه روزانه" to Icons.Outlined.CheckCircleOutline,"برنامه هفتگی" to Icons.Outlined.DateRange,"یادداشت‌ها" to Icons.Outlined.StickyNote2,"تنظیمات" to Icons.Outlined.Settings)
                        entries.chunked(2).forEach { group ->
                            Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                                group.forEach { (name,icon) ->
                                    Column(Modifier.weight(1f).clip(RoundedCornerShape(16.dp)).background(if(page==name) Mint.copy(.16f) else bg.copy(.65f)).clickable { page=name;menuOpen=false }.padding(vertical=13.dp),horizontalAlignment=Alignment.CenterHorizontally) {
                                        Icon(icon,null,tint=if(page==name) Mint else fg)
                                        Spacer(Modifier.height(5.dp));Text(name,fontSize=11.sp)
                                    }
                                }
                                if(group.size==1) Spacer(Modifier.weight(1f))
                            }
                            Spacer(Modifier.height(7.dp))
                        }
                    }
                }
            }
        }
    }
}
private fun loadFont(path:String):FontFamily = try { if(path.isBlank()) FontFamily.Default else FontFamily(Font(File(path))) } catch (_:Exception) { FontFamily.Default }

@Composable
private fun BottomBar(page:String,onPage:(String)->Unit,expanded:Boolean,onExpand:()->Unit,panel:Color,fg:Color,dark:Boolean) {
    val tabs=listOf("پیشخوان" to Icons.Outlined.Home,"تقویم" to Icons.Outlined.CalendarMonth,"برنامه روزانه" to Icons.Outlined.CheckCircleOutline,"برنامه هفتگی" to Icons.Outlined.TrackChanges)
    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(9.dp)) {
        Row(Modifier.weight(1f).height(64.dp).shadow(10.dp,RoundedCornerShape(40.dp)).clip(RoundedCornerShape(40.dp))
            .background(if(dark) Color(0xAA17363D) else Color.White.copy(.9f))
            .border(1.dp,Color.White.copy(.2f),RoundedCornerShape(40.dp)).padding(5.dp),
            horizontalArrangement=Arrangement.SpaceEvenly,verticalAlignment=Alignment.CenterVertically) {
            tabs.forEach { (name,icon) ->
                val selected=page==name
                Box(Modifier.weight(1f).fillMaxHeight().clip(CircleShape).background(if(selected) (if(dark) Color.White.copy(.13f) else Color(0xFFE3F2EF)) else Color.Transparent).clickable { onPage(name) },contentAlignment=Alignment.Center) {
                    Icon(icon,null,tint=if(selected) (if(dark) Color.White else Color(0xFF176D68)) else fg.copy(.76f),modifier=Modifier.size(25.dp))
                }
            }
        }
        Box(Modifier.size(58.dp).shadow(9.dp,CircleShape).clip(CircleShape).background(if(expanded) Mint else panel).border(1.dp,Color.White.copy(.2f),CircleShape).clickable { onExpand() },contentAlignment=Alignment.Center) {
            Icon(if(expanded) Icons.Outlined.Close else Icons.Outlined.MoreHoriz,null,tint=if(expanded) Night else fg,modifier=Modifier.size(27.dp))
        }
    }
}

@Composable
private fun Page(
    page:String,db:PlannerDb,date:String,onDate:(String)->Unit,month:Date,onMonth:(Date)->Unit,refresh:Int,onRefresh:()->Unit,
    panel:Color,fg:Color,muted:Color,font:FontFamily,dark:Boolean,
    onTheme:(Boolean)->Unit,onResetFont:()->Unit,onFont:()->Unit,onBackup:()->Unit,onRestore:()->Unit
) {
    when(page) {
        "پیشخوان" -> Dashboard(db,date,onDate,refresh,panel,fg,muted,font)
        "تقویم" -> CalendarPage(db,date,onDate,month,onMonth,refresh,panel,fg,muted,font)
        "برنامه روزانه" -> DailyPage(db,date,onDate,refresh,onRefresh,panel,fg,muted,font)
        "برنامه هفتگی" -> WeeklyPage(db,date,refresh,onRefresh,panel,fg,muted,font)
        "یادداشت‌ها" -> NotesPage(db,date,onDate,refresh,onRefresh,panel,fg,muted,font)
        else -> SettingsPage(db,dark,onTheme,onResetFont,onFont,onBackup,onRestore,panel,fg,muted,font)
    }
}

@Composable
private fun Dashboard(db:PlannerDb,date:String,onDate:(String)->Unit,refresh:Int,panel:Color,fg:Color,muted:Color,font:FontFamily) {
    val tasks=remember(date,refresh){db.tasks(date)}
    val weekly=remember(date,refresh){db.weeklyForDate(date)}
    val notes=remember(date,refresh){db.notes(date)}
    Column {
        Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
            StatCard("وظایف",tasks.size.toString(),panel,Modifier.weight(1f))
            StatCard("انجام‌شده",tasks.count{it.done}.toString(),panel,Modifier.weight(1f))
            StatCard("باقی‌مانده",(tasks.size-tasks.count{it.done}).toString(),panel,Modifier.weight(1f))
        }
        Spacer(Modifier.height(14.dp))
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically) {
            Text("برنامه امروز",fontSize=17.sp,fontWeight=FontWeight.Bold)
            Text(jalali(parseIso(date)),fontSize=12.sp,color=muted)
        }
        Spacer(Modifier.height(7.dp))
        if(tasks.isEmpty()) EmptyHint("برای این روز هنوز وظیفه‌ای ثبت نشده است.")
        else tasks.take(5).forEach { TaskCompact(it,panel,fg,muted) }
        Spacer(Modifier.height(12.dp))
        Text("برنامه هفتگی امروز",fontWeight=FontWeight.Bold,fontSize=16.sp)
        if(weekly.isEmpty()) EmptyHint("برنامه هفتگی برای امروز ندارید.")
        else weekly.forEach { w -> Row(verticalAlignment=Alignment.CenterVertically,modifier=Modifier.fillMaxWidth().padding(vertical=4.dp)) { Text(w.title,Modifier.weight(1f));Text(priorityText(w.priority),fontSize=11.sp,color=muted) } }
        Spacer(Modifier.height(12.dp))
        Text("یادداشت‌های امروز",fontWeight=FontWeight.Bold,fontSize=16.sp)
        if(notes.isEmpty()) EmptyHint("یادداشتی برای این روز ثبت نشده است.")
        else notes.take(2).forEach { Text("• ${it.title}",modifier=Modifier.padding(vertical=4.dp)) }
    }
}

@Composable
private fun StatCard(title:String,value:String,panel:Color,modifier:Modifier=Modifier) {
    Surface(modifier=modifier,border=BorderStroke(1.dp,Color.White.copy(.08f)),shape=RoundedCornerShape(18.dp),color=panel) {
        Column(Modifier.padding(12.dp),horizontalAlignment=Alignment.CenterHorizontally) {
            Text(value,fontSize=22.sp,fontWeight=FontWeight.Bold)
            Text(title,fontSize=10.sp,color=MaterialTheme.colorScheme.onSurface.copy(.7f))
        }
    }
}
@Composable private fun EmptyHint(text:String) { Text(text,color=MaterialTheme.colorScheme.onSurface.copy(.58f),fontSize=12.sp,modifier=Modifier.padding(vertical=8.dp)) }
@Composable private fun TaskCompact(t:Task,panel:Color,fg:Color,muted:Color) {
    Surface(color=panel,shape=RoundedCornerShape(14.dp),modifier=Modifier.fillMaxWidth().padding(vertical=3.dp)) {
        Row(Modifier.padding(10.dp),verticalAlignment=Alignment.CenterVertically) {
            Icon(if(t.done) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,null,tint=if(t.done) Mint else muted)
            Spacer(Modifier.width(9.dp));Column(Modifier.weight(1f)) { Text(t.title,fontWeight=FontWeight.Medium);if(t.start.isNotBlank()) Text("${t.start} – ${t.end}",fontSize=10.sp,color=muted) }
            Text(priorityText(t.priority),fontSize=10.sp,color=muted)
        }
    }
}

@Composable
private fun CalendarPage(db:PlannerDb,date:String,onDate:(String)->Unit,month:Date,onMonth:(Date)->Unit,refresh:Int,panel:Color,fg:Color,muted:Color,font:FontFamily) {
    val (year,monthNo,_) = jalaliParts(month)
    val first=jalaliMonthStart(year,monthNo-1)
    val firstDow=Calendar.getInstance(TimeZone.getTimeZone("Asia/Tehran")).apply{time=first}.get(Calendar.DAY_OF_WEEK)%7
    val days=monthLength(year,monthNo-1)
    val marked=remember(refresh,year,monthNo) {
        (1..days).map { day -> isoDate(fromJalali(year,monthNo,day)) }
            .filter { db.dayHasData(it) }.toSet()
    }
    Column {
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically) {
            IconButton(onClick={onMonth(addJalaliMonths(month,-1))}) { Icon(Icons.Outlined.ChevronLeft,null) }
            Text("${monthNames[monthNo-1]} $year",fontSize=18.sp,fontWeight=FontWeight.Bold)
            IconButton(onClick={onMonth(addJalaliMonths(month,1))}) { Icon(Icons.Outlined.ChevronRight,null) }
        }
        Row(Modifier.fillMaxWidth()) { dayNames.forEach { Text(it.take(2),Modifier.weight(1f),textAlign=androidx.compose.ui.text.style.TextAlign.Center,color=muted,fontSize=12.sp) } }
        val cells=(0 until firstDow).map{0}+(1..days).toList()
        cells.chunked(7).forEach { week ->
            Row(Modifier.fillMaxWidth()) {
                week.forEach { day ->
                    Box(Modifier.weight(1f).aspectRatio(1f).padding(2.dp).clip(CircleShape).background(if(day>0 && isoDate(fromJalali(year,monthNo,day))==date) Mint.copy(.3f) else Color.Transparent).clickable(enabled=day>0){onDate(isoDate(fromJalali(year,monthNo,day)))},contentAlignment=Alignment.Center) {
                        if(day>0) Column(horizontalAlignment=Alignment.CenterHorizontally) {
                            Text(day.toString(),color=if(isoDate(fromJalali(year,monthNo,day))==date) Mint else fg,fontWeight=if(isoDate(fromJalali(year,monthNo,day))==date) FontWeight.Bold else FontWeight.Normal)
                            if(marked.contains(isoDate(fromJalali(year,monthNo,day)))) Box(Modifier.size(4.dp).clip(CircleShape).background(Mint))
                        }
                    }
                }
                repeat(7-week.size) { Spacer(Modifier.weight(1f)) }
            }
        }
        Spacer(Modifier.height(8.dp))
        Text("جزئیات ${jalali(parseIso(date))}",fontWeight=FontWeight.Bold,fontSize=16.sp)
        val tasks=remember(date,refresh){db.tasks(date)}
        val notes=remember(date,refresh){db.notes(date)}
        if(tasks.isEmpty() && notes.isEmpty()) EmptyHint("برای این روز وظیفه یا یادداشتی ثبت نشده است.")
        else {
            tasks.forEach { TaskCompact(it,panel,fg,muted) }
            notes.forEach { Text("یادداشت: ${it.title}",modifier=Modifier.padding(5.dp)) }
        }
    }
}

@Composable
private fun DailyPage(db:PlannerDb,date:String,onDate:(String)->Unit,refresh:Int,onRefresh:()->Unit,panel:Color,fg:Color,muted:Color,font:FontFamily) {
    val tasks=remember(date,refresh){db.tasks(date)}
    var editor by remember { mutableStateOf<Task?>(null) }
    var adding by remember { mutableStateOf(false) }
    Column {
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically) {
            Column { Text("وظایف روزانه",fontWeight=FontWeight.Bold,fontSize=18.sp);Text(jalali(parseIso(date)),color=muted,fontSize=12.sp) }
            Row {
                IconButton(onClick={onDate(addDaysIso(date,-1))}) { Icon(Icons.Outlined.ChevronLeft,null) }
                IconButton(onClick={onDate(addDaysIso(date,1))}) { Icon(Icons.Outlined.ChevronRight,null) }
                IconButton(onClick={adding=true}) { Icon(Icons.Outlined.AddCircle,null) }
            }
        }
        if(tasks.isEmpty()) EmptyHint("هنوز وظیفه‌ای برای این روز ثبت نشده است.")
        LazyColumn(verticalArrangement=Arrangement.spacedBy(7.dp),contentPadding=PaddingValues(bottom=10.dp)) {
            items(tasks,key={it.id}) { t ->
                Surface(color=panel,shape=RoundedCornerShape(16.dp),border=BorderStroke(1.dp,muted.copy(.12f))) {
                    Row(Modifier.fillMaxWidth().padding(10.dp),verticalAlignment=Alignment.CenterVertically) {
                        Checkbox(t.done,{db.toggleTask(t.id,it);onRefresh()},colors=CheckboxDefaults.colors(checkedColor=Mint))
                        Column(Modifier.weight(1f).clickable{editor=t}) {
                            Text(t.title,fontWeight=FontWeight.SemiBold)
                            if(t.description.isNotBlank()) Text(t.description,fontSize=11.sp,color=muted,maxLines=2)
                            Text("${priorityText(t.priority)}${if(t.start.isNotBlank()) " · ${t.start} تا ${t.end}" else ""}",fontSize=10.sp,color=muted)
                        }
                        IconButton(onClick={editor=t}) { Icon(Icons.Outlined.Edit,null) }
                        IconButton(onClick={db.deleteTask(t.id);onRefresh()}) { Icon(Icons.Outlined.DeleteOutline,null) }
                    }
                }
            }
        }
    }
    if(adding || editor!=null) TaskEditor(editor,date,{adding=false;editor=null}) { db.saveTask(it);adding=false;editor=null;onRefresh() }
}

@Composable
private fun TaskEditor(existing:Task?,date:String,onDismiss:()->Unit,onSave:(Task)->Unit) {
    var title by remember { mutableStateOf(existing?.title ?: "") }
    var desc by remember { mutableStateOf(existing?.description ?: "") }
    var taskDate by remember { mutableStateOf(jalali(parseIso(existing?.date ?: date))) }
    var priority by remember { mutableIntStateOf(existing?.priority ?: 1) }
    var start by remember { mutableStateOf(existing?.start ?: "") }
    var end by remember { mutableStateOf(existing?.end ?: "") }
    AlertDialog(onDismissRequest=onDismiss,title={Text(if(existing==null) "وظیفه جدید" else "ویرایش وظیفه")},text={
        Column(Modifier.verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(7.dp)) {
            OutlinedTextField(title,{title=it},label={Text("عنوان")},singleLine=true)
            OutlinedTextField(desc,{desc=it},label={Text("توضیحات")})
            OutlinedTextField(taskDate,{taskDate=it},label={Text("تاریخ شمسی (مثلاً 1405/09/23)")},singleLine=true)
            OutlinedTextField(start,{start=it},label={Text("ساعت شروع (HH:mm)")},singleLine=true)
            OutlinedTextField(end,{end=it},label={Text("ساعت پایان (HH:mm)")},singleLine=true)
            Row(verticalAlignment=Alignment.CenterVertically) { Text("اولویت: "); listOf("کم","متوسط","زیاد").forEachIndexed { i,s -> FilterChip(selected=priority==i,onClick={priority=i},label={Text(s)},modifier=Modifier.padding(end=3.dp)) } }
        }
    },confirmButton={TextButton(onClick={if(title.isNotBlank() && parseUserDate(taskDate)!=null) onSave(Task(existing?.id?:0,title.trim(),desc.trim(),parseUserDate(taskDate)!!,priority,start.trim(),end.trim(),existing?.done?:false,existing?.sort?:0))}){Text("ذخیره")}},dismissButton={TextButton(onClick=onDismiss){Text("انصراف")}})
}

@Composable
private fun WeeklyPage(db:PlannerDb,date:String,refresh:Int,onRefresh:()->Unit,panel:Color,fg:Color,muted:Color,font:FontFamily) {
    val list=remember(refresh){db.weekly()}
    var editing by remember { mutableStateOf<Weekly?>(null) }
    var adding by remember { mutableStateOf(false) }
    val today=remember(date){parseIso(date)}
    Column {
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically) {
            Column { Text("برنامه‌های تکرارشونده",fontWeight=FontWeight.Bold,fontSize=18.sp);Text("روزهای هفته و وضعیت مستقل هر وقوع",fontSize=11.sp,color=muted) }
            IconButton(onClick={adding=true}) { Icon(Icons.Outlined.AddCircle,null) }
        }
        if(list.isEmpty()) EmptyHint("برنامه هفتگی ثبت نشده است.")
        LazyColumn(verticalArrangement=Arrangement.spacedBy(7.dp)) {
            items(list,key={it.id}) { w ->
                val occurs=(w.mask and (1 shl (Calendar.getInstance(TimeZone.getTimeZone("Asia/Tehran")).apply{time=today}.get(Calendar.DAY_OF_WEEK)%7)))!=0
                val completed=remember(refresh,w.id,date){db.occurrence(w.id,date)}
                Surface(color=panel,shape=RoundedCornerShape(16.dp)) {
                    Column(Modifier.padding(12.dp)) {
                        Row(verticalAlignment=Alignment.CenterVertically) {
                            Checkbox(completed,{db.setOccurrence(w.id,date,it);onRefresh()},enabled=occurs && w.active,colors=CheckboxDefaults.colors(checkedColor=Mint))
                            Column(Modifier.weight(1f).clickable{editing=w}) { Text(w.title,fontWeight=FontWeight.SemiBold);Text(dayNames.filterIndexed{i,_->(w.mask and (1 shl i))!=0}.joinToString("،"),fontSize=10.sp,color=muted) }
                            IconButton(onClick={editing=w}) { Icon(Icons.Outlined.Edit,null) }
                            IconButton(onClick={db.deleteWeekly(w.id);onRefresh()}) { Icon(Icons.Outlined.DeleteOutline,null) }
                        }
                        Text("${if(w.active) "فعال" else "غیرفعال"} · اولویت ${priorityText(w.priority)}${if(!occurs) " · امروز زمان این برنامه نیست" else ""}",fontSize=10.sp,color=muted)
                    }
                }
            }
        }
    }
    if(adding || editing!=null) WeeklyEditor(editing,{adding=false;editing=null}) { db.saveWeekly(it);adding=false;editing=null;onRefresh() }
}

@Composable
private fun WeeklyEditor(existing:Weekly?,onDismiss:()->Unit,onSave:(Weekly)->Unit) {
    var title by remember { mutableStateOf(existing?.title?:"") }
    var desc by remember { mutableStateOf(existing?.description?:"") }
    var mask by remember { mutableIntStateOf(existing?.mask?:127) }
    var priority by remember { mutableIntStateOf(existing?.priority?:1) }
    var active by remember { mutableStateOf(existing?.active?:true) }
    AlertDialog(onDismissRequest=onDismiss,title={Text(if(existing==null) "برنامه هفتگی جدید" else "ویرایش برنامه هفتگی")},text={
        Column(Modifier.verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(6.dp)) {
            OutlinedTextField(title,{title=it},label={Text("عنوان")},singleLine=true)
            OutlinedTextField(desc,{desc=it},label={Text("توضیحات")})
            Text("روزهای تکرار")
            dayNames.forEachIndexed { i,n -> Row(verticalAlignment=Alignment.CenterVertically) { Checkbox((mask and (1 shl i))!=0,{mask=if(it) mask or (1 shl i) else mask and (1 shl i).inv()});Text(n) } }
            Row(verticalAlignment=Alignment.CenterVertically) { Text("اولویت ");listOf("کم","متوسط","زیاد").forEachIndexed{i,s->FilterChip(priority==i,{priority=i},label={Text(s)})} }
            Row(verticalAlignment=Alignment.CenterVertically) { Checkbox(active,{active=it});Text("فعال") }
        }
    },confirmButton={TextButton(onClick={if(title.isNotBlank() && mask!=0) onSave(Weekly(existing?.id?:0,title.trim(),desc.trim(),mask,priority,active))}){Text("ذخیره")}},dismissButton={TextButton(onClick=onDismiss){Text("انصراف")}})
}

@Composable
private fun NotesPage(db:PlannerDb,date:String,onDate:(String)->Unit,refresh:Int,onRefresh:()->Unit,panel:Color,fg:Color,muted:Color,font:FontFamily) {
    val notes=remember(date,refresh){db.notes(date)}
    var editing by remember { mutableStateOf<Note?>(null) }
    var adding by remember { mutableStateOf(false) }
    Column {
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically) {
            Column { Text("یادداشت‌ها",fontWeight=FontWeight.Bold,fontSize=18.sp);Text(jalali(parseIso(date)),fontSize=11.sp,color=muted) }
            Row { IconButton(onClick={onDate(addDaysIso(date,-1))}){Icon(Icons.Outlined.ChevronLeft,null)};IconButton(onClick={onDate(addDaysIso(date,1))}){Icon(Icons.Outlined.ChevronRight,null)};IconButton(onClick={adding=true}){Icon(Icons.Outlined.AddCircle,null)} }
        }
        if(notes.isEmpty()) EmptyHint("برای این روز یادداشتی ندارید.")
        LazyColumn(verticalArrangement=Arrangement.spacedBy(8.dp)) {
            items(notes,key={it.id}) { n ->
                Surface(color=panel,shape=RoundedCornerShape(16.dp),modifier=Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(12.dp),verticalAlignment=Alignment.CenterVertically) {
                        Column(Modifier.weight(1f).clickable{editing=n}) { Text(n.title,fontWeight=FontWeight.SemiBold);Text(n.content,maxLines=3,fontSize=11.sp,color=muted) }
                        IconButton(onClick={editing=n}){Icon(Icons.Outlined.Edit,null)}
                        IconButton(onClick={db.deleteNote(n.id);onRefresh()}){Icon(Icons.Outlined.DeleteOutline,null)}
                    }
                }
            }
        }
    }
    if(adding || editing!=null) NoteEditor(editing,date,{adding=false;editing=null}) { db.saveNote(it);adding=false;editing=null;onRefresh() }
}
@Composable
private fun NoteEditor(existing:Note?,date:String,onDismiss:()->Unit,onSave:(Note)->Unit) {
    var title by remember { mutableStateOf(existing?.title?:"") }
    var content by remember { mutableStateOf(existing?.content?:"") }
    var noteDate by remember { mutableStateOf(jalali(parseIso(existing?.date?:date))) }
    AlertDialog(onDismissRequest=onDismiss,title={Text(if(existing==null) "یادداشت جدید" else "ویرایش یادداشت")},text={
        Column(Modifier.verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(title,{title=it},label={Text("عنوان")},singleLine=true)
            OutlinedTextField(content,{content=it},label={Text("متن یادداشت")},minLines=4)
            OutlinedTextField(noteDate,{noteDate=it},label={Text("تاریخ شمسی (مثلاً 1405/09/23)")},singleLine=true)
        }
    },confirmButton={TextButton(onClick={if(title.isNotBlank() && parseUserDate(noteDate)!=null) onSave(Note(existing?.id?:0,parseUserDate(noteDate)!!,title.trim(),content.trim()))}){Text("ذخیره")}},dismissButton={TextButton(onClick=onDismiss){Text("انصراف")}})
}

@Composable
private fun SettingsPage(db:PlannerDb,dark:Boolean,onTheme:(Boolean)->Unit,onResetFont:()->Unit,onFont:()->Unit,onBackup:()->Unit,onRestore:()->Unit,panel:Color,fg:Color,muted:Color,font:FontFamily) {
    Column(verticalArrangement=Arrangement.spacedBy(10.dp)) {
        Text("تنظیمات",fontWeight=FontWeight.Bold,fontSize=19.sp)
        Surface(color=panel,shape=RoundedCornerShape(18.dp)) {
            Column(Modifier.padding(14.dp)) {
                Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.SpaceBetween) { Text("پوسته تاریک");Switch(dark,onTheme) }
                HorizontalDivider()
                Text("فونت برنامه",fontWeight=FontWeight.SemiBold,modifier=Modifier.padding(top=10.dp))
                Text(if(db.setting("font").isBlank()) "فونت پیش‌فرض سیستم" else "فونت سفارشی انتخاب شده",fontSize=11.sp,color=muted)
                Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                    Button(onClick=onFont){Icon(Icons.Outlined.UploadFile,null);Spacer(Modifier.width(5.dp));Text("واردکردن TTF")}
                    OutlinedButton(onClick=onResetFont){Text("بازگشت به پیش‌فرض")}
                }
            }
        }
        Surface(color=panel,shape=RoundedCornerShape(18.dp)) {
            Column(Modifier.padding(14.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                Text("پشتیبان‌گیری و بازیابی",fontWeight=FontWeight.SemiBold)
                Text("از تمام وظایف، برنامه‌های هفتگی، یادداشت‌ها و تنظیمات پایگاه داده نسخه پشتیبان تهیه کنید.",fontSize=11.sp,color=muted)
                Button(onClick=onBackup,modifier=Modifier.fillMaxWidth()){Icon(Icons.Outlined.Backup,null);Spacer(Modifier.width(6.dp));Text("تهیه نسخه پشتیبان")}
                OutlinedButton(onClick=onRestore,modifier=Modifier.fillMaxWidth()){Icon(Icons.Outlined.Restore,null);Spacer(Modifier.width(6.dp));Text("بازیابی نسخه پشتیبان")}
            }
        }
        Text("DayFlow Android · نسخه 1.0.0",fontSize=11.sp,color=muted)
        Text("اطلاعات روی دستگاه ذخیره می‌شود و برنامه برای استفاده روزمره به اینترنت نیاز ندارد.",fontSize=11.sp,color=muted)
    }
}
