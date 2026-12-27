package com.personaltracker
import android.os.Bundle
import android.os.Build
import android.Manifest
import android.net.Uri
import android.graphics.BitmapFactory
import android.widget.Toast
import android.app.Activity
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import com.google.zxing.integration.android.IntentIntegrator
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.personaltracker.data.*
import com.personaltracker.reminders.TaskReminderScheduler
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.*


private fun lioraSecurePrefs(context: android.content.Context): SharedPreferences {
    val plain = context.getSharedPreferences("liora_settings", android.content.Context.MODE_PRIVATE)
    val masterKey = MasterKey.Builder(context).setKeyScheme(MasterKey.KeyScheme.AES256_GCM).build()
    val secure = EncryptedSharedPreferences.create(
        context, "liora_secure_settings", masterKey,
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
    )
    if (!secure.contains("usda_api_key")) {
        plain.getString("usda_api_key", null)?.takeIf { it.isNotBlank() }?.let {
            secure.edit().putString("usda_api_key", it).apply()
        }
    }
    plain.edit().remove("usda_api_key").apply()
    return secure
}
private fun foodEnergyMismatch(food: FoodProduct): Boolean {
    val fromMacros = food.proteinPer100 * 4.0 + food.carbsPer100 * 4.0 + food.fatPer100 * 9.0
    return !food.caloriesPer100.isFinite() || food.caloriesPer100 <= 0.0 ||
        kotlin.math.abs(food.caloriesPer100 - fromMacros) > maxOf(30.0, food.caloriesPer100 * 0.15)
}

private val ScriptFont=FontFamily(Font(R.font.bad_script))
private val Ink=Color(0xFF51483D); private val Muted=Color(0xFF887C6B); private val Paper=Color(0xFFFAF1E5); private val Violet=Color(0xFFC58E76); private val Mint=Color(0xFFA5A982); private val Coral=Color(0xFFC58E76)
private val LioraTypography=Typography().run { copy(displayLarge=displayLarge.copy(fontFamily=ScriptFont),displayMedium=displayMedium.copy(fontFamily=ScriptFont),displaySmall=displaySmall.copy(fontFamily=ScriptFont),headlineLarge=headlineLarge.copy(fontFamily=ScriptFont),headlineMedium=headlineMedium.copy(fontFamily=ScriptFont),headlineSmall=headlineSmall.copy(fontFamily=ScriptFont),titleLarge=titleLarge.copy(fontFamily=ScriptFont),titleMedium=titleMedium.copy(fontFamily=ScriptFont),titleSmall=titleSmall.copy(fontFamily=ScriptFont),bodyLarge=bodyLarge.copy(fontFamily=ScriptFont),bodyMedium=bodyMedium.copy(fontFamily=ScriptFont),bodySmall=bodySmall.copy(fontFamily=ScriptFont),labelLarge=labelLarge.copy(fontFamily=ScriptFont),labelMedium=labelMedium.copy(fontFamily=ScriptFont),labelSmall=labelSmall.copy(fontFamily=ScriptFont)) }
class MainActivity:ComponentActivity(){
 override fun onCreate(savedInstanceState:Bundle?){super.onCreate(savedInstanceState);val dao=TrackerDatabase.get(this).dao();val prefs=getSharedPreferences("liora_settings",MODE_PRIVATE);setContent{var dark by remember{mutableStateOf(prefs.getBoolean("dark_theme",false))};val scheme=if(dark) darkColorScheme(primary=Color(0xFFC58E76),onPrimary=Color(0xFF252A24),secondary=Color(0xFFA5A982),onSecondary=Color(0xFF252A24),tertiary=Color(0xFFC58E76),background=Color(0xFF252A24),surface=Color(0xFF34392F),onSurface=Color(0xFFF4EBDD),surfaceVariant=Color(0xFF41473C),onSurfaceVariant=Color(0xFFD0C5B4)) else lightColorScheme(primary=Color(0xFFC58E76),onPrimary=Color.White,secondary=Color(0xFFA5A982),onSecondary=Color(0xFF51483D),tertiary=Color(0xFF786B56),background=Paper,surface=Color(0xFFFFFBF5),onSurface=Ink,surfaceVariant=Color(0xFFE8D9C5),onSurfaceVariant=Muted);MaterialTheme(colorScheme=scheme,typography=LioraTypography){TrackerApp(dao,dark){dark=it;prefs.edit().putBoolean("dark_theme",it).apply()}}}}
}
private enum class Tab(val label:String){Today("Today"),Habits("Habits"),Commitments("Commit"),Tasks("Tasks"),Stats("Stats"),Health("Health"),Diary("Diary"),Calendar("Calendar"),More("More")}
@Composable private fun TrackerApp(dao:TrackerDao,darkMode:Boolean,onDarkMode:(Boolean)->Unit){
 var tab by remember{mutableStateOf(Tab.Today)}
 val habits by dao.observeHabits().collectAsStateWithLifecycle(emptyList())
 val tasks by dao.observeTasks().collectAsStateWithLifecycle(emptyList())
 val notes by dao.observeNotes().collectAsStateWithLifecycle(emptyList())
 val commitments by dao.observeCommitments().collectAsStateWithLifecycle(emptyList())
 val nutrition by dao.observeAllNutrition().collectAsStateWithLifecycle(emptyList())
 val workouts by dao.observeWorkouts().collectAsStateWithLifecycle(emptyList())
 val diaryEntries by dao.observeDiary().collectAsStateWithLifecycle(emptyList())
 val steps by dao.observeAllSteps().collectAsStateWithLifecycle(emptyList())
 val day=remember{SimpleDateFormat("yyyy-MM-dd",Locale.US).format(Date())}
 val logs by dao.observeLogs(day).collectAsStateWithLifecycle(emptyList())
  val allHabitLogs by dao.observeAllLogs().collectAsStateWithLifecycle(emptyList())
 val scope= rememberCoroutineScope()
 val appContext=LocalContext.current.applicationContext
 LaunchedEffect(tasks){tasks.filter{!it.isDone&&it.dueAt!=null}.forEach{TaskReminderScheduler.schedule(appContext,it)}}
 fun check(h:Habit){scope.launch{val old=dao.getLog(h.id,day);dao.saveLog(HabitLog(id=old?.id?:0,habitId=h.id,dayKey=day,count=minOf(h.target,(old?.count?:0)+1)))}}
 Scaffold(containerColor=MaterialTheme.colorScheme.background,bottomBar={NavigationBar(containerColor=MaterialTheme.colorScheme.surface,tonalElevation=8.dp){val visible=listOf(Tab.Today,Tab.Habits,Tab.Health,Tab.Diary,Tab.More);val icons=listOf(Icons.Default.Today,Icons.Default.CheckCircle,Icons.Default.Favorite,Icons.Default.MenuBook,Icons.Default.MoreHoriz);visible.forEachIndexed{i,t->NavigationBarItem(selected=tab==t,onClick={tab=t},icon={Icon(icons[i],null)},label={Text(t.label,fontSize=12.sp,maxLines=1,softWrap=false)},colors=NavigationBarItemDefaults.colors(selectedIconColor=Violet,indicatorColor=Violet.copy(alpha=.12f),selectedTextColor=Violet))}}}){p->
  Column(Modifier.fillMaxSize().padding(p)){
   when(tab){
    Tab.Today->TodayScreen(habits,logs,tasks,commitments,{tab=it},{check(it)},{t,d->scope.launch{dao.setTaskDone(t.id,d)}})
    Tab.Habits->HabitsScreen(habits,logs,day,{n,g,r,u->scope.launch{dao.addHabit(Habit(title=n,target=g,period=r,unit=u))}},{check(it)},{scope.launch{dao.deleteHabit(it)}},{habit->scope.launch{dao.updateHabit(habit)}})
    Tab.Commitments->CommitmentsScreen(commitments,{n,note->scope.launch{dao.addCommitment(Commitment(title=n,note=note))}},{c->scope.launch{if(c.isActive)dao.pauseCommitment(c.id,System.currentTimeMillis()) else dao.resumeCommitment(c.id,System.currentTimeMillis())}},{c->scope.launch{dao.deleteCommitment(c)}})
    Tab.Tasks->TasksScreen(tasks,notes,dao,{n,priority,dueAt->scope.launch{val task=TrackerTask(title=n,priority=priority,dueAt=dueAt);val id=dao.addTask(task);TaskReminderScheduler.schedule(appContext,task.copy(id=id))}},{t,d->scope.launch{dao.setTaskDone(t.id,d);if(d)TaskReminderScheduler.cancel(appContext,t.id) else TaskReminderScheduler.schedule(appContext,t.copy(isDone=false))}},{t->scope.launch{TaskReminderScheduler.cancel(appContext,t.id);dao.deleteTask(t)}},{t->scope.launch{dao.updateTask(t);TaskReminderScheduler.schedule(appContext,t)}},{n->scope.launch{dao.addNote(TrackerNote(title=n))}},{n->scope.launch{dao.deleteNote(n)}},{n,text->scope.launch{dao.addChecklistItem(ChecklistItem(noteId=n,text=text))}},{item,checked->scope.launch{dao.setChecklistItemChecked(item.id,checked)}},{item->scope.launch{dao.deleteChecklistItem(item)}})
    Tab.Stats->StatsScreen(habits,allHabitLogs,tasks,commitments,nutrition,workouts,steps)
    Tab.Health->HealthScreen(steps,nutrition,workouts,day,dao,{count,goal->scope.launch{dao.saveSteps(StepEntry(dayKey=day,count=count,goal=goal))}},{meal->scope.launch{dao.addNutritionEntry(meal)}},{meal->scope.launch{dao.updateNutritionEntry(meal)}},{workout,exercises,photos->scope.launch{val id=dao.addWorkout(workout);exercises.forEach{dao.addWorkoutExercise(it.copy(workoutId=id))};photos.forEach{dao.addAttachment(MediaAttachment(ownerType="workout",ownerId=id,uri=it.toString()))}}},{workout->scope.launch{dao.updateWorkout(workout)}},{entry->scope.launch{dao.deleteNutritionEntry(entry)}},{entry->scope.launch{dao.deleteAttachmentsForOwner("workout",entry.id);dao.deleteWorkout(entry)}})
    Tab.Diary->DiaryScreen(day,diaryEntries,dao,{entry,photos->scope.launch{val id=dao.saveDiaryEntry(entry);photos.forEach{dao.addAttachment(MediaAttachment(ownerType="diary",ownerId=id,uri=it.toString()))}}})
    Tab.Calendar->CalendarScreen(habits,allHabitLogs,tasks,commitments,nutrition,workouts,diaryEntries,steps,dao)
    Tab.More->MoreScreen({tab=Tab.Tasks},{tab=Tab.Commitments},{tab=Tab.Stats},{tab=Tab.Calendar},darkMode,onDarkMode)
   }
  }
 }
}
@Composable private fun Header(kicker:String,title:String,subtitle:String?=null){Column(Modifier.fillMaxWidth().padding(horizontal=22.dp,vertical=20.dp)){Text(kicker.uppercase(),color=Mint,fontSize=10.sp,fontWeight=FontWeight.Bold,letterSpacing=1.8.sp);Text(title,color=MaterialTheme.colorScheme.onSurface,fontSize=32.sp,fontWeight=FontWeight.Bold,fontFamily=ScriptFont,letterSpacing=(-.3).sp);if(subtitle!=null)Text(subtitle,color=MaterialTheme.colorScheme.onSurfaceVariant,fontSize=15.sp)}}
@Composable private fun Panel(content:@Composable ColumnScope.()->Unit){Column(Modifier.fillMaxWidth().padding(horizontal=16.dp,vertical=7.dp).background(MaterialTheme.colorScheme.surface.copy(alpha=.96f),RoundedCornerShape(26.dp)).border(1.dp,MaterialTheme.colorScheme.surfaceVariant,RoundedCornerShape(26.dp)).padding(18.dp),content=content)}
@Composable private fun Section(title:String,action:String,onClick:()->Unit){Row(Modifier.fillMaxWidth().padding(start=22.dp,end=22.dp,top=12.dp,bottom=3.dp),verticalAlignment=Alignment.CenterVertically){Text(title,Modifier.weight(1f),color=Ink,fontSize=18.sp,fontWeight=FontWeight.Bold);TextButton(onClick=onClick){Text(action,color=Violet)}}}
@Composable private fun Empty(title:String,body:String){Column(Modifier.fillMaxWidth().padding(horizontal=22.dp,vertical=5.dp)){Text(title,color=Ink,fontWeight=FontWeight.SemiBold);Text(body,color=Muted,fontSize=14.sp)}}
@Composable private fun TodayScreen(habits:List<Habit>,logs:List<HabitLog>,tasks:List<TrackerTask>,commitments:List<Commitment>,nav:(Tab)->Unit,check:(Habit)->Unit,taskDone:(TrackerTask,Boolean)->Unit){
 val done=habits.count{h->(logs.firstOrNull{it.habitId==h.id}?.count?:0)>=h.target}
 val now=Calendar.getInstance(); val hour=now.get(Calendar.HOUR_OF_DAY); val greeting=when(hour){in 5..11->"Good morning";in 12..16->"Good afternoon";in 17..21->"Good evening";else->"Good night"}; val date=SimpleDateFormat("EEEE, d MMMM",Locale.getDefault()).format(now.time)
 LazyColumn(contentPadding=PaddingValues(bottom=22.dp)){
  item{Box(Modifier.fillMaxWidth().padding(horizontal=16.dp,vertical=7.dp).background(Brush.linearGradient(listOf(Color(0xFFE8D9C5),Color(0xFFFAF1E5),Color(0xFFFFFBF5))),RoundedCornerShape(30.dp)).border(1.dp,Color.White,RoundedCornerShape(30.dp)).padding(21.dp)){
   Column {Row(verticalAlignment=Alignment.CenterVertically){Column(Modifier.weight(1f)){Text("LIORA  ·  YOUR PERSONAL SPACE",color=Color(0xFF786B56),fontSize=12.sp,fontWeight=FontWeight.Bold,letterSpacing=1.6.sp);Text("$greeting!",color=Color(0xFF51483D),fontSize=29.sp,fontWeight=FontWeight.Bold,fontFamily=ScriptFont);Text(date.replaceFirstChar{it.uppercase()},color=Color(0xFF887C6B),fontSize=14.sp)};Box(Modifier.size(64.dp).background(Color.White.copy(alpha=.58f),CircleShape),contentAlignment=Alignment.Center){Text("🌿",fontSize=30.sp)}}
    Spacer(Modifier.height(13.dp))
    Row(Modifier.fillMaxWidth().background(Color.White.copy(alpha=.76f),RoundedCornerShape(20.dp)).padding(15.dp),verticalAlignment=Alignment.CenterVertically){Column(Modifier.weight(1f)){Text("Your daily progress",color=Muted,fontSize=14.sp);Text("$done of ${habits.size} habits",color=Ink,fontSize=21.sp,fontWeight=FontWeight.Bold);Spacer(Modifier.height(8.dp));LinearProgressIndicator(progress={if(habits.isEmpty())0f else done.toFloat()/habits.size},modifier=Modifier.fillMaxWidth().height(7.dp),color=Mint,trackColor=Color(0xFFE8D9C5))};Spacer(Modifier.width(12.dp));Box(Modifier.size(58.dp).background(Color(0xFFE8D9C5),CircleShape),contentAlignment=Alignment.Center){Text(if(habits.isEmpty())"—" else "${done*100/habits.size}%",color=Color(0xFF78845F),fontWeight=FontWeight.Bold,fontSize=16.sp)}}
   };Text("✦",Modifier.align(Alignment.TopEnd).padding(top=8.dp,end=85.dp),color=Color.White,fontSize=22.sp)
  }}
  item{Section("Your habits","See all"){nav(Tab.Habits)}}
  if(habits.isEmpty())item{Empty("A fresh start 🌱","Add a habit and let small steps grow into something meaningful.")}
  items(habits.take(4),key={it.id}){h->HabitRow(h,logs.firstOrNull{it.habitId==h.id}?.count?:0,check)}
  item{Section("Tasks","Open list"){nav(Tab.Tasks)}}
  val open=tasks.filter{!it.isDone}
  if(open.isEmpty())item{Empty("Nothing waiting","Your task list is clear. Enjoy the breathing room.")}
  items(open.take(4),key={it.id}){t->Row(Modifier.fillMaxWidth().padding(horizontal=19.dp,vertical=5.dp).background(MaterialTheme.colorScheme.surface,RoundedCornerShape(18.dp)).padding(horizontal=10.dp,vertical=5.dp),verticalAlignment=Alignment.CenterVertically){Checkbox(t.isDone,{taskDone(t,it)},colors=CheckboxDefaults.colors(checkedColor=Mint));Text(t.title,Modifier.weight(1f),color=Ink);Text(t.priority,color=Muted,fontSize=13.sp)}}
  item{Section("Commitments","View all"){nav(Tab.Commitments)}}
  if(commitments.none{it.isActive})item{Empty("Room for a new commitment","Track something important from the day you begin.")}
  items(commitments.filter{it.isActive}.take(3),key={it.id}){c->Row(Modifier.fillMaxWidth().padding(horizontal=19.dp,vertical=5.dp).background(Color(0xFFFFFBF5),RoundedCornerShape(18.dp)).padding(14.dp),verticalAlignment=Alignment.CenterVertically){Box(Modifier.size(38.dp).background(Color(0xFFE8D9C5),CircleShape),contentAlignment=Alignment.Center){Text("🌼",fontSize=20.sp)};Spacer(Modifier.width(10.dp));Column{Text(c.title,color=Ink,fontWeight=FontWeight.SemiBold);Text(elapsed(c.startedAt),color=Muted,fontSize=14.sp)}}}
 }
}
@Composable private fun HabitRow(h:Habit,count:Int,onCheck:(Habit)->Unit){Row(Modifier.fillMaxWidth().padding(horizontal=19.dp,vertical=6.dp).background(Color.White,RoundedCornerShape(16.dp)).padding(12.dp),verticalAlignment=Alignment.CenterVertically){Box(Modifier.size(38.dp).background(Mint.copy(alpha=.13f),CircleShape),contentAlignment=Alignment.Center){Icon(Icons.Default.Spa,null,tint=Mint)};Spacer(Modifier.width(11.dp));Column(Modifier.weight(1f)){Text(h.title,color=Ink,fontWeight=FontWeight.SemiBold);Text("$count / ${h.target} ${h.unit} · ${h.period}",color=Muted,fontSize=13.sp)};FilledTonalButton(onClick={onCheck(h)},enabled=count<h.target,contentPadding=PaddingValues(horizontal=13.dp,vertical=6.dp)){Text(if(count>=h.target)"Done" else "+1")}}}
@Composable private fun HabitsScreen(habits:List<Habit>,logs:List<HabitLog>,day:String,add:(String,Int,String,String)->Unit,check:(Habit)->Unit,delete:(Habit)->Unit,update:(Habit)->Unit){
 var show by remember{mutableStateOf(false)};var editing by remember{mutableStateOf<Habit?>(null)}
 Column(Modifier.fillMaxSize()){Row(verticalAlignment=Alignment.CenterVertically){Box(Modifier.weight(1f)){Header("BUILD YOUR ROUTINE","Habits","Small actions, repeated consistently.")};IconButton(onClick={show=true},modifier=Modifier.padding(end=14.dp).background(Violet,CircleShape)){Icon(Icons.Default.Add,null,tint=Color.White)}}
 LazyColumn{if(habits.isEmpty())item{Empty("Start with one habit","Choose something small enough to repeat.")};items(habits,key={it.id}){h->HabitRow(h,logs.firstOrNull{it.habitId==h.id}?.count?:0,check);Row(Modifier.align(Alignment.End)){TextButton(onClick={editing=h}){Text("Edit",color=Violet,fontSize=13.sp)};TextButton(onClick={delete(h)}){Text("Remove",color=Muted,fontSize=13.sp)}}}}}
 if(show)HabitDialog({show=false},add)
 if(editing!=null)EditHabitDialog(editing!!,{editing=null},{update(it);editing=null})
}
@Composable private fun HabitDialog(close:()->Unit,save:(String,Int,String,String)->Unit){
 var title by remember{mutableStateOf("")};var target by remember{mutableStateOf("1")};var period by remember{mutableStateOf("Daily")};var unit by remember{mutableStateOf("times")}
 AlertDialog(onDismissRequest=close,title={Text("New habit")},text={Column(verticalArrangement=Arrangement.spacedBy(9.dp)){OutlinedTextField(title,{title=it},label={Text("Habit name")},singleLine=true);OutlinedTextField(target,{target=it.filter(Char::isDigit)},label={Text("Target amount")},keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Number),singleLine=true);Text("Repeat period",color=Muted,fontSize=14.sp);Row(horizontalArrangement=Arrangement.spacedBy(5.dp)){listOf("Daily","Weekly","Monthly").forEach{FilterChip(period==it,{period=it},label={Text(it)})}};OutlinedTextField(unit,{unit=it},label={Text("Unit (times, pages, glasses…)")},singleLine=true)}},confirmButton={TextButton(onClick={if(title.isNotBlank()){save(title.trim(),(target.toIntOrNull()?:1).coerceAtLeast(1),period,unit.ifBlank{"times"});close()}}){Text("Save")}},dismissButton={TextButton(onClick=close){Text("Cancel")}})
}
@Composable private fun EditHabitDialog(habit:Habit,close:()->Unit,save:(Habit)->Unit){
 var title by remember(habit.id){mutableStateOf(habit.title)}
 var target by remember(habit.id){mutableStateOf(habit.target.toString())}
 var period by remember(habit.id){mutableStateOf(habit.period)}
 var unit by remember(habit.id){mutableStateOf(habit.unit)}
 AlertDialog(onDismissRequest=close,title={Text("Edit habit")},text={Column(verticalArrangement=Arrangement.spacedBy(9.dp)){OutlinedTextField(title,{title=it},label={Text("Habit name")},singleLine=true);OutlinedTextField(target,{target=it.filter(Char::isDigit)},label={Text("Target amount")},keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Number),singleLine=true);Text("Repeat period",color=Muted,fontSize=14.sp);Row(horizontalArrangement=Arrangement.spacedBy(5.dp)){listOf("Daily","Weekly","Monthly").forEach{FilterChip(period==it,{period=it},label={Text(it)})}};OutlinedTextField(unit,{unit=it},label={Text("Unit (times, pages, glasses…)")},singleLine=true)}},confirmButton={TextButton(onClick={if(title.isNotBlank())save(habit.copy(title=title.trim(),target=(target.toIntOrNull()?:1).coerceAtLeast(1),period=period,unit=unit.ifBlank{"times"}))}){Text("Save")}},dismissButton={TextButton(onClick=close){Text("Cancel")}})
}
@Composable private fun CommitmentsScreen(items:List<Commitment>,add:(String,String)->Unit,toggle:(Commitment)->Unit,delete:(Commitment)->Unit){
 var show by remember{mutableStateOf(false)}
 var clockNow by remember{mutableLongStateOf(System.currentTimeMillis())}
 LaunchedEffect(Unit){while(true){delay(60_000);clockNow=System.currentTimeMillis()}}
 Column(Modifier.fillMaxSize()){Row(verticalAlignment=Alignment.CenterVertically){Box(Modifier.weight(1f)){Header("LONG-TERM TRACKING","Commitments","See how long you have stayed with it.")};IconButton(onClick={show=true},modifier=Modifier.padding(end=14.dp).background(Violet,CircleShape)){Icon(Icons.Default.Add,null,tint=Color.White)}}
 LazyColumn{if(items.isEmpty())item{Empty("Nothing here yet","Add a commitment to start its counter.")};items(items,key={it.id}){c->Panel{Row(verticalAlignment=Alignment.CenterVertically){Column(Modifier.weight(1f)){Text(c.title,color=Ink,fontWeight=FontWeight.Bold,fontSize=17.sp);Text(if(c.isActive)"Started ${SimpleDateFormat("d MMM yyyy",Locale.getDefault()).format(Date(c.startedAt))}" else "Paused",color=Muted,fontSize=14.sp)};IconButton(onClick={toggle(c)}){Icon(if(c.isActive)Icons.Default.PauseCircle else Icons.Default.PlayCircle,null,tint=Violet)};IconButton(onClick={delete(c)}){Icon(Icons.Default.DeleteOutline,null,tint=Muted)}};if(c.isActive)Text(elapsed(c.startedAt,c.pausedDurationMs,c.pausedAt,c.isActive,clockNow),color=Violet,fontSize=24.sp,fontWeight=FontWeight.Bold);if(c.note.isNotBlank())Text(c.note,color=Muted,fontSize=14.sp)}}}}
 if(show){var title by remember{mutableStateOf("")};var note by remember{mutableStateOf("")};AlertDialog(onDismissRequest={show=false},title={Text("New commitment")},text={Column{OutlinedTextField(title,{title=it},label={Text("What are you committing to?")});OutlinedTextField(note,{note=it},label={Text("Note (optional)")})}},confirmButton={TextButton(onClick={if(title.isNotBlank()){add(title.trim(),note.trim());show=false}}){Text("Start")}},dismissButton={TextButton(onClick={show=false}){Text("Cancel")}})}
}
@Composable private fun TasksScreen(
 tasks:List<TrackerTask>,notes:List<TrackerNote>,dao:TrackerDao,
 add:(String,String,Long?)->Unit,done:(TrackerTask,Boolean)->Unit,delete:(TrackerTask)->Unit,update:(TrackerTask)->Unit,
 addNote:(String)->Unit,deleteNote:(TrackerNote)->Unit,addItem:(Long,String)->Unit,
 checkItem:(ChecklistItem,Boolean)->Unit,deleteItem:(ChecklistItem)->Unit
){
 var page by remember{mutableStateOf("Tasks")}
 Column(Modifier.fillMaxSize()){
  Row(verticalAlignment=Alignment.CenterVertically){Box(Modifier.weight(1f)){Header("CLEAR YOUR MIND",if(page=="Tasks")"Tasks" else "Notes",if(page=="Tasks")"${tasks.count{!it.isDone}} tasks remaining" else "Thoughts, lists and little things to remember.")};}
  Row(Modifier.padding(horizontal=18.dp, vertical=4.dp),horizontalArrangement=Arrangement.spacedBy(8.dp)){
   FilterChip(page=="Tasks",{page="Tasks"},label={Text("Tasks")})
   FilterChip(page=="Notes",{page="Notes"},label={Text("Notes")})
  }
  if(page=="Tasks"){
   TaskListContent(tasks,done,delete,add,update)
  }else{
   NotesContent(notes,dao,addNote,deleteNote,addItem,checkItem,deleteItem)
  }
 }
}
@Composable private fun TaskListContent(tasks:List<TrackerTask>,done:(TrackerTask,Boolean)->Unit,delete:(TrackerTask)->Unit,add:(String,String,Long?)->Unit,update:(TrackerTask)->Unit){
 var show by remember{mutableStateOf(false)};var editing by remember{mutableStateOf<TrackerTask?>(null)};var filter by remember{mutableStateOf("All")}
 Row(Modifier.fillMaxWidth().padding(horizontal=18.dp),verticalAlignment=Alignment.CenterVertically){Row(Modifier.weight(1f),horizontalArrangement=Arrangement.spacedBy(7.dp)){listOf("All","Open","Done").forEach{FilterChip(filter==it,{filter=it},label={Text(it)})}};FilledTonalButton(onClick={show=true}){Icon(Icons.Default.Add,null);Text("Add")}}
 LazyColumn{val visible=tasks.filter{filter=="All"||(filter=="Open"&&!it.isDone)||(filter=="Done"&&it.isDone)};if(visible.isEmpty())item{Empty("All clear","Add a task whenever something comes to mind.")};items(visible,key={it.id}){t->Row(Modifier.fillMaxWidth().padding(horizontal=17.dp,vertical=5.dp).background(Color.White,RoundedCornerShape(16.dp)).padding(9.dp),verticalAlignment=Alignment.CenterVertically){Checkbox(t.isDone,{done(t,it)},colors=CheckboxDefaults.colors(checkedColor=Mint));Column(Modifier.weight(1f)){Text(t.title,color=if(t.isDone)Muted else Ink,fontWeight=FontWeight.Medium,textDecoration=if(t.isDone)TextDecoration.LineThrough else TextDecoration.None);Text(t.priority+" · "+(t.dueAt?.let{SimpleDateFormat("d MMM yyyy",Locale.getDefault()).format(Date(it))}?: "Inbox"),color=Muted,fontSize=13.sp)};IconButton(onClick={editing=t}){Icon(Icons.Default.Edit,null,tint=Violet)};IconButton(onClick={delete(t)}){Icon(Icons.Default.DeleteOutline,null,tint=Muted)}}}}
 if(editing!=null){EditTaskDialog(editing!!,{editing=null},{update(it);editing=null})}
 if(show){var title by remember{mutableStateOf("")};var priority by remember{mutableStateOf("Normal")};var dueText by remember{mutableStateOf("")};AlertDialog(onDismissRequest={show=false},title={Text("New task")},text={Column(verticalArrangement=Arrangement.spacedBy(7.dp)){OutlinedTextField(title,{title=it},label={Text("Task")});Row(horizontalArrangement=Arrangement.spacedBy(5.dp)){listOf("Low","Normal","High").forEach{FilterChip(priority==it,{priority=it},label={Text(it)})}};OutlinedTextField(dueText,{dueText=it},label={Text("Due date (YYYY-MM-DD, optional)")},singleLine=true);Text("Leave the date empty to keep this in your inbox.",color=Muted,fontSize=13.sp)}},confirmButton={TextButton(onClick={if(title.isNotBlank()){val due=if(dueText.isBlank())null else runCatching{SimpleDateFormat("yyyy-MM-dd",Locale.US).apply{isLenient=false}.parse(dueText.trim())?.time}.getOrNull();add(title.trim(),priority,due);show=false}}){Text("Add task")}},dismissButton={TextButton(onClick={show=false}){Text("Cancel")}})}
}
@Composable private fun EditTaskDialog(task:TrackerTask,close:()->Unit,save:(TrackerTask)->Unit){
 var title by remember(task.id){mutableStateOf(task.title)}
 var priority by remember(task.id){mutableStateOf(task.priority)}
 var dueText by remember(task.id){mutableStateOf(task.dueAt?.let{SimpleDateFormat("yyyy-MM-dd",Locale.US).format(Date(it))}?: "")}
 AlertDialog(onDismissRequest=close,title={Text("Edit task")},text={Column(verticalArrangement=Arrangement.spacedBy(7.dp)){OutlinedTextField(title,{title=it},label={Text("Task")});Row(horizontalArrangement=Arrangement.spacedBy(5.dp)){listOf("Low","Normal","High").forEach{FilterChip(priority==it,{priority=it},label={Text(it)})}};OutlinedTextField(dueText,{dueText=it},label={Text("Due date (YYYY-MM-DD, optional)")},singleLine=true)}},confirmButton={TextButton(onClick={if(title.isNotBlank()){val due=if(dueText.isBlank())null else runCatching{SimpleDateFormat("yyyy-MM-dd",Locale.US).apply{isLenient=false}.parse(dueText.trim())?.time}.getOrNull();save(task.copy(title=title.trim(),priority=priority,dueAt=due))}}){Text("Save")}},dismissButton={TextButton(onClick=close){Text("Cancel")}})
}
@Composable private fun NotesContent(notes:List<TrackerNote>,dao:TrackerDao,addNote:(String)->Unit,deleteNote:(TrackerNote)->Unit,addItem:(Long,String)->Unit,checkItem:(ChecklistItem,Boolean)->Unit,deleteItem:(ChecklistItem)->Unit){
 var show by remember{mutableStateOf(false)}
 Row(Modifier.fillMaxWidth().padding(horizontal=18.dp,vertical=5.dp),verticalAlignment=Alignment.CenterVertically){Text("Your lists",Modifier.weight(1f),color=Muted,fontSize=14.sp);FilledTonalButton(onClick={show=true}){Icon(Icons.Default.Add,null);Spacer(Modifier.width(5.dp));Text("New list")}}
 LazyColumn(contentPadding=PaddingValues(bottom=20.dp)){if(notes.isEmpty())item{Empty("A place for your thoughts ✎","Create a list, add items and tick them off as you go.")};items(notes,key={it.id}){note->
  val entries by dao.observeChecklistItems(note.id).collectAsStateWithLifecycle(emptyList())
  var newItem by remember(note.id){mutableStateOf("")}
  Panel{
   Row(verticalAlignment=Alignment.CenterVertically){Text(note.title,Modifier.weight(1f),fontFamily=ScriptFont,fontSize=24.sp,color=Ink);IconButton(onClick={deleteNote(note)}){Icon(Icons.Default.DeleteOutline,null,tint=Muted)}}
   if(entries.isEmpty())Text("Add the first item to this list",color=Muted,fontSize=14.sp)
   entries.forEach{item->Row(verticalAlignment=Alignment.CenterVertically){Checkbox(item.isChecked,{checkItem(item,it)},colors=CheckboxDefaults.colors(checkedColor=Mint));Text(item.text,Modifier.weight(1f),color=if(item.isChecked)Muted else Ink,textDecoration=if(item.isChecked)TextDecoration.LineThrough else TextDecoration.None);IconButton(onClick={deleteItem(item)}){Icon(Icons.Default.Close,null,tint=Muted)}}}
   Row(verticalAlignment=Alignment.CenterVertically){OutlinedTextField(newItem,{newItem=it},modifier=Modifier.weight(1f),placeholder={Text("Add an item…")},singleLine=true);IconButton(onClick={if(newItem.isNotBlank()){addItem(note.id,newItem.trim());newItem=""}},enabled=newItem.isNotBlank()){Icon(Icons.Default.AddCircle,null,tint=Mint)}}
   val checked=entries.count{it.isChecked}
   if(entries.isNotEmpty())Text("$checked of ${entries.size} completed",color=Muted,fontSize=13.sp)
  }
 }}
 if(show){var title by remember{mutableStateOf("")};AlertDialog(onDismissRequest={show=false},title={Text("New checklist")},text={OutlinedTextField(title,{title=it},label={Text("List name")},singleLine=true)},confirmButton={TextButton(onClick={if(title.isNotBlank()){addNote(title.trim());show=false}}){Text("Create")}},dismissButton={TextButton(onClick={show=false}){Text("Cancel")}})}
}
@Composable private fun StatsScreen(habits:List<Habit>,logs:List<HabitLog>,tasks:List<TrackerTask>,commitments:List<Commitment>,nutrition:List<NutritionEntry>,workouts:List<WorkoutEntry>,steps:List<StepEntry>){
 var period by remember{mutableStateOf("Week")}
 val dayCount=if(period=="Month")30 else 7
 val formatter=remember{SimpleDateFormat("yyyy-MM-dd",Locale.US)}
 val days=remember(period){(dayCount-1 downTo 0).map{offset->formatter.format(Calendar.getInstance().apply{add(Calendar.DAY_OF_YEAR,-offset)}.time)}}
 val periodMeals=nutrition.filter{it.dayKey in days}
 val periodWorkouts=workouts.filter{it.dayKey in days}
 val periodSteps=steps.filter{it.dayKey in days}
 val periodLogs=logs.filter{it.dayKey in days}
 val totalKcal=periodMeals.sumOf{it.calories}
 val totalProtein=periodMeals.sumOf{it.protein}
 val totalFat=periodMeals.sumOf{it.fat}
 val totalCarbs=periodMeals.sumOf{it.carbs}
 val maxSteps=(periodSteps.maxOfOrNull{it.count}?:1).coerceAtLeast(1)
 Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())){
  Header("YOUR PROGRESS","Statistics","A clear overview of your recent activity.")
  Row(Modifier.fillMaxWidth().padding(horizontal=18.dp),horizontalArrangement=Arrangement.spacedBy(8.dp)){FilterChip(period=="Week",{period="Week"},label={Text("7 days")});FilterChip(period=="Month",{period="Month"},label={Text("30 days")})}
  Panel{
   Text("Habits created",color=Muted,fontSize=14.sp);Text(habits.size.toString(),color=Ink,fontSize=30.sp,fontWeight=FontWeight.Bold)
   HorizontalDivider(color=Paper,modifier=Modifier.padding(vertical=10.dp))
   Text("Habit completions · ${dayCount} days",color=Muted,fontSize=14.sp);Text(periodLogs.sumOf{it.count}.toString(),color=Mint,fontSize=28.sp,fontWeight=FontWeight.Bold)
  }
  Panel{
   Text("Tasks completed",color=Muted,fontSize=14.sp);Text("${tasks.count{it.isDone}} / ${tasks.size}",color=Ink,fontSize=25.sp,fontWeight=FontWeight.Bold)
   LinearProgressIndicator(progress={if(tasks.isEmpty())0f else tasks.count{it.isDone}.toFloat()/tasks.size},modifier=Modifier.fillMaxWidth().padding(top=9.dp),color=Mint)
  }
  Panel{
   Text("Nutrition · ${dayCount} days",color=Ink,fontSize=19.sp,fontWeight=FontWeight.Bold)
   Text("${totalKcal.toInt()} kcal",color=Violet,fontSize=27.sp,fontWeight=FontWeight.Bold)
   Text("Protein ${totalProtein.toInt()} g  ·  Fat ${totalFat.toInt()} g  ·  Carbs ${totalCarbs.toInt()} g",color=Muted,fontSize=14.sp)
   Text("Average ${(totalKcal/dayCount).toInt()} kcal per day",color=Muted,fontSize=13.sp)
  }
  Panel{
   Text("Movement · ${dayCount} days",color=Ink,fontSize=19.sp,fontWeight=FontWeight.Bold)
   Text("${periodWorkouts.size} workouts · ${periodWorkouts.sumOf{it.durationMinutes}} min",color=Violet,fontSize=22.sp,fontWeight=FontWeight.Bold)
   Text("Steps by day",color=Muted,fontSize=14.sp,modifier=Modifier.padding(top=8.dp))
   days.forEach{dayKey->val count=periodSteps.firstOrNull{it.dayKey==dayKey}?.count?:0;Row(verticalAlignment=Alignment.CenterVertically,modifier=Modifier.padding(vertical=3.dp)){Text(dayKey.takeLast(5),Modifier.width(48.dp),color=Muted,fontSize=12.sp);LinearProgressIndicator(progress={(count.toFloat()/maxSteps).coerceIn(0f,1f)},modifier=Modifier.weight(1f).height(7.dp),color=Mint);Text(count.toString(),Modifier.width(55.dp),color=Muted,fontSize=12.sp)}}
  }
  Panel{Text("Commitments",color=Ink,fontSize=19.sp,fontWeight=FontWeight.Bold);Text("${commitments.count{it.isActive}} active",color=Violet,fontSize=25.sp,fontWeight=FontWeight.Bold);Text("${commitments.size} total tracked",color=Muted,fontSize=14.sp)}
 }
}


private fun elapsed(start:Long,pausedDuration:Long=0L,pausedAt:Long?=null,active:Boolean=true,now:Long=System.currentTimeMillis()):String{val effectiveEnd=if(active)now else (pausedAt?:now);val ms=(effectiveEnd-start-pausedDuration).coerceAtLeast(0);val days=ms/86_400_000;val hours=(ms/3_600_000)%24;val mins=(ms/60_000)%60;return "$days days · $hours hours · $mins min"}


@Composable private fun MoreScreen(tasks:()->Unit,commitments:()->Unit,stats:()->Unit,calendar:()->Unit,darkMode:Boolean,onDarkMode:(Boolean)->Unit){
 val context=LocalContext.current
 val scope=rememberCoroutineScope()
 val activity=context as? Activity
 val notificationPermissionLauncher=rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()){granted->Toast.makeText(context,if(granted)"Reminders enabled" else "Notifications are disabled",Toast.LENGTH_SHORT).show()}
 val exportLauncher=rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")){uri->
  if(uri!=null)scope.launch{
   runCatching{
    val database=TrackerDatabase.get(context)
    database.openHelper.writableDatabase.execSQL("PRAGMA wal_checkpoint(FULL)")
    val source=context.getDatabasePath("personal-tracker.db")
    context.contentResolver.openOutputStream(uri)?.use{out->source.inputStream().use{input->input.copyTo(out)}}?:error("Could not open backup destination")
   }.onSuccess{Toast.makeText(context,"Liora database backup saved",Toast.LENGTH_LONG).show()}
    .onFailure{Toast.makeText(context,"Backup failed: ${it.message}",Toast.LENGTH_LONG).show()}
  }
 }
 val importLauncher=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()){uri->
  if(uri!=null)scope.launch{
   val result=runCatching{
    val temp=java.io.File(context.cacheDir,"liora-restore.tmp")
    context.contentResolver.openInputStream(uri)?.use{input->temp.outputStream().use{input.copyTo(it)}}?:error("Could not read selected backup")
    val header=temp.inputStream().use{input->ByteArray(16).also{input.read(it)}}
    if(!header.contentEquals("SQLite format 3\u0000".toByteArray(Charsets.US_ASCII)))error("This file is not a valid Liora database backup")
    TrackerDatabase.closeForRestore()
    val target=context.getDatabasePath("personal-tracker.db")
    java.io.File(target.path+"-wal").delete()
    java.io.File(target.path+"-shm").delete()
    temp.copyTo(target,overwrite=true)
    temp.delete()
   }
   withContext(Dispatchers.Main){
    result.onSuccess{Toast.makeText(context,"Backup restored. Reopening Liora…",Toast.LENGTH_LONG).show();activity?.recreate()}
     .onFailure{Toast.makeText(context,"Restore failed: ${it.message}",Toast.LENGTH_LONG).show()}
   }
  }
 }
 Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())){Header("YOUR SPACE","More","Everything else, neatly in one place.")
  Panel{Row(verticalAlignment=Alignment.CenterVertically){Column(Modifier.weight(1f)){Text("Appearance",color=Ink,fontSize=19.sp);Text(if(darkMode)"Forest Night theme" else "Warm Botanical light theme",color=Muted,fontSize=14.sp)};Switch(checked=darkMode,onCheckedChange=onDarkMode)}}
  listOf("Tasks and notes" to tasks,"Commitments" to commitments,"Calendar" to calendar,"Statistics" to stats).forEach{(label,action)->Panel{Row(Modifier.fillMaxWidth().clickable{action()},verticalAlignment=Alignment.CenterVertically){Text(label,Modifier.weight(1f),color=Ink,fontSize=19.sp);Icon(Icons.Default.ChevronRight,null,tint=Violet)}}}
  Panel{Text("Task reminders",color=Ink,fontSize=19.sp,fontWeight=FontWeight.Bold);Text("Liora can remind you at 9:00 on the due date.",color=Muted,fontSize=14.sp);OutlinedButton(onClick={if(Build.VERSION.SDK_INT>=33)notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) else Toast.makeText(context,"Notifications are available in Android settings",Toast.LENGTH_SHORT).show()}){Icon(Icons.Default.NotificationsActive,null);Text(" Enable notifications")}}
  Panel{Text("Backup & restore",color=Ink,fontSize=19.sp,fontWeight=FontWeight.Bold);Text("Save or restore your local Liora database. Keep backup files somewhere safe.",color=Muted,fontSize=14.sp);Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){Button(onClick={exportLauncher.launch("liora-backup.db")},modifier=Modifier.weight(1f)){Icon(Icons.Default.SaveAlt,null);Text(" Backup")};OutlinedButton(onClick={importLauncher.launch(arrayOf("application/octet-stream","application/x-sqlite3","*/*"))},modifier=Modifier.weight(1f)){Icon(Icons.Default.Restore,null);Text(" Restore")}};Text("Note: photo files stored outside the database are not bundled in this database backup.",color=Muted,fontSize=12.sp)}
 }
}

@Composable private fun HealthScreen(steps:List<StepEntry>,nutrition:List<NutritionEntry>,workouts:List<WorkoutEntry>,day:String,dao:TrackerDao,saveSteps:(Int,Int)->Unit,addMeal:(NutritionEntry)->Unit,updateMeal:(NutritionEntry)->Unit,addWorkout:(WorkoutEntry,List<WorkoutExercise>,List<Uri>)->Unit,updateWorkout:(WorkoutEntry)->Unit,deleteMeal:(NutritionEntry)->Unit,deleteWorkout:(WorkoutEntry)->Unit){
 var page by remember{mutableStateOf("Steps")};var stepCount by remember{mutableStateOf("")};var goalText by remember{mutableStateOf("8000")}
 val todaySteps=steps.firstOrNull{it.dayKey==day};val meals=nutrition.filter{it.dayKey==day};val todayWorkouts=workouts.filter{it.dayKey==day}
 Column(Modifier.fillMaxSize()){Header("BODY & ENERGY","Health","Steps, food and movement.")
  Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal=16.dp),horizontalArrangement=Arrangement.spacedBy(7.dp)){listOf("Steps","Nutrition","Workouts").forEach{FilterChip(page==it,{page=it},label={Text(it)})}}
  when(page){
   "Steps"->Column(Modifier.verticalScroll(rememberScrollState()).padding(bottom=18.dp)){
    Panel{Text("Today's steps",color=Muted,fontSize=15.sp);Text((todaySteps?.count?:0).toString(),color=Ink,fontSize=34.sp,fontWeight=FontWeight.Bold);Text("Goal: ${todaySteps?.goal?:8000}",color=Muted,fontSize=15.sp);LinearProgressIndicator(progress={((todaySteps?.count?:0).toFloat()/(todaySteps?.goal?:8000).coerceAtLeast(1)).coerceIn(0f,1f)},modifier=Modifier.fillMaxWidth().padding(vertical=10.dp),color=Mint);OutlinedTextField(stepCount,{stepCount=it.filter(Char::isDigit)},label={Text("Steps counted today")},keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Number),singleLine=true);OutlinedTextField(goalText,{goalText=it.filter(Char::isDigit)},label={Text("Daily goal")},keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Number),singleLine=true);Button(onClick={saveSteps((stepCount.toIntOrNull()?:todaySteps?.count?:0).coerceAtLeast(0),(goalText.toIntOrNull()?:8000).coerceAtLeast(1));stepCount=""}){Text("Save steps")}}
    Panel{Text("Recent days",color=Ink,fontSize=18.sp);steps.sortedByDescending{it.dayKey}.take(14).forEach{Text("${it.dayKey}   ·   ${it.count} / ${it.goal}",color=Muted,fontSize=15.sp)}}
   }
   "Nutrition"->NutritionContent(meals,day,addMeal,updateMeal,deleteMeal,dao)
   else->WorkoutContent(todayWorkouts,day,dao,addWorkout,updateWorkout,deleteWorkout)
  }
 }
}
@Composable private fun NutritionContent(meals:List<NutritionEntry>,day:String,add:(NutritionEntry)->Unit,update:(NutritionEntry)->Unit,delete:(NutritionEntry)->Unit,dao:TrackerDao){
 val context=LocalContext.current
 val scope= rememberCoroutineScope()
 val savedGoal by dao.observeNutritionGoal().collectAsStateWithLifecycle(null)
 val goal=savedGoal?:NutritionGoal()
 var kcalGoal by remember(savedGoal){mutableStateOf(goal.calories.toInt().toString())}
 var proteinGoal by remember(savedGoal){mutableStateOf(goal.protein.toInt().toString())}
 var fatGoal by remember(savedGoal){mutableStateOf(goal.fat.toInt().toString())}
 var carbsGoal by remember(savedGoal){mutableStateOf(goal.carbs.toInt().toString())}
 var query by remember{mutableStateOf("")}
 var usdaKey by remember{mutableStateOf(lioraSecurePrefs(context).getString("usda_api_key","")?: "")}
 var results by remember{mutableStateOf<List<FoodProduct>>(emptyList())}
 var searching by remember{mutableStateOf(false)}
 var message by remember{mutableStateOf("")}
 var selected by remember{mutableStateOf<FoodProduct?>(null)}
  var editingMeal by remember{mutableStateOf<NutritionEntry?>(null)}
 var grams by remember{mutableStateOf("100")}
 var mealType by remember{mutableStateOf("Breakfast")}
 var kcalPer100 by remember{mutableStateOf("")}
 var proteinPer100 by remember{mutableStateOf("")}
 var fatPer100 by remember{mutableStateOf("")}
 var carbsPer100 by remember{mutableStateOf("")}
 var showManual by remember{mutableStateOf(false)}
 fun chooseFood(food:FoodProduct){selected=food;grams="100";kcalPer100=food.caloriesPer100.toString();proteinPer100=food.proteinPer100.toString();fatPer100=food.fatPer100.toString();carbsPer100=food.carbsPer100.toString()}
 val scanLauncher=rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()){result->val code=result.data?.getStringExtra("SCAN_RESULT");if(result.resultCode==Activity.RESULT_OK&&!code.isNullOrBlank()){query=code;scope.launch{val food=FoodCatalogRepository.byBarcode(code,dao);if(food!=null)chooseFood(food)else message="No product with this barcode was found."}}}
 val kcal=meals.sumOf{it.calories};val protein=meals.sumOf{it.protein};val fat=meals.sumOf{it.fat};val carbs=meals.sumOf{it.carbs}
 Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom=24.dp)){
  Panel{
   Text("Today's nutrition",color=Muted,fontSize=15.sp)
   Row(verticalAlignment=Alignment.Bottom){Text(kcal.toInt().toString(),color=Ink,fontSize=34.sp,fontWeight=FontWeight.Bold);Text(" / ${goal.calories.toInt()} kcal",color=Muted,fontSize=16.sp,modifier=Modifier.padding(bottom=5.dp))}
   LinearProgressIndicator(progress={(kcal/goal.calories.coerceAtLeast(1.0)).toFloat().coerceIn(0f,1f)},modifier=Modifier.fillMaxWidth().height(9.dp),color=Violet,trackColor=MaterialTheme.colorScheme.surfaceVariant)
   Text("${(goal.calories-kcal).toInt().coerceAtLeast(0)} kcal remaining",color=Muted,fontSize=14.sp,modifier=Modifier.padding(top=6.dp))
  }
  Panel{
   Text("Daily macros",color=Ink,fontSize=19.sp,fontWeight=FontWeight.Bold)
   MacroProgress("Protein",protein,goal.protein,"g",Mint)
   MacroProgress("Fat",fat,goal.fat,"g",Violet)
   MacroProgress("Carbs",carbs,goal.carbs,"g",Color(0xFFB99A65))
  }
  Panel{
   Text("Your daily goals",color=Ink,fontSize=18.sp,fontWeight=FontWeight.Bold)
   Text("Set your calorie and macro targets.",color=Muted,fontSize=14.sp)
   Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){OutlinedTextField(kcalGoal,{kcalGoal=it.filter{c->c.isDigit()}},modifier=Modifier.weight(1f),label={Text("kcal")},keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Number),singleLine=true);OutlinedTextField(proteinGoal,{proteinGoal=it.filter{c->c.isDigit()}},modifier=Modifier.weight(1f),label={Text("Protein g")},keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Number),singleLine=true)}
   Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){OutlinedTextField(fatGoal,{fatGoal=it.filter{c->c.isDigit()}},modifier=Modifier.weight(1f),label={Text("Fat g")},keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Number),singleLine=true);OutlinedTextField(carbsGoal,{carbsGoal=it.filter{c->c.isDigit()}},modifier=Modifier.weight(1f),label={Text("Carbs g")},keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Number),singleLine=true)}
   Button(onClick={scope.launch{dao.saveNutritionGoal(NutritionGoal(calories=(kcalGoal.toDoubleOrNull()?:2000.0).coerceAtLeast(1.0),protein=(proteinGoal.toDoubleOrNull()?:120.0).coerceAtLeast(1.0),fat=(fatGoal.toDoubleOrNull()?:70.0).coerceAtLeast(1.0),carbs=(carbsGoal.toDoubleOrNull()?:220.0).coerceAtLeast(1.0)))}}){Text("Save daily goals")}
  }
  Panel{
   Text("Find a product",color=Ink,fontSize=19.sp,fontWeight=FontWeight.Bold)
   OutlinedTextField(query,{query=it},modifier=Modifier.fillMaxWidth(),label={Text("Product name or barcode")},singleLine=true)
   Row(horizontalArrangement=Arrangement.spacedBy(8.dp),verticalAlignment=Alignment.CenterVertically){
    Button(onClick={if(query.isNotBlank()){scope.launch{searching=true;message="";results=if(query.matches(Regex("[0-9]{8,14}")))listOfNotNull(FoodCatalogRepository.byBarcode(query,dao))else FoodCatalogRepository.search(query,usdaKey,dao);searching=false;if(results.isEmpty())message="Nothing found. Try another name or add it manually."}}},enabled=!searching&&query.isNotBlank(),modifier=Modifier.weight(1f)){Text(if(searching)"Searching…" else "Search")}
    OutlinedButton(onClick={showManual=true}){Text("Add manually")}
   }
   OutlinedTextField(usdaKey,{usdaKey=it;lioraSecurePrefs(context).edit().putString("usda_api_key",it).apply()},modifier=Modifier.fillMaxWidth(),label={Text("USDA API key (optional)")},singleLine=true)
   Text("Open Food Facts works without a key. USDA is added when you enter your own key.",color=Muted,fontSize=13.sp)
   Row(verticalAlignment=Alignment.CenterVertically){TextButton(onClick={val activity=context as? Activity;if(activity!=null){val intent=IntentIntegrator(activity).setDesiredBarcodeFormats(IntentIntegrator.PRODUCT_CODE_TYPES).setPrompt("Scan a product barcode").setBeepEnabled(false).setBarcodeImageEnabled(false).createScanIntent();scanLauncher.launch(intent)}}){Icon(Icons.Default.QrCodeScanner,null);Text(" Scan barcode")}}
   if(message.isNotBlank())Text(message,color=Muted,fontSize=14.sp)
   results.forEach{food->Row(Modifier.fillMaxWidth().clickable{chooseFood(food)}.padding(vertical=8.dp),verticalAlignment=Alignment.CenterVertically){Column(Modifier.weight(1f)){Text(food.name,color=Ink,fontSize=16.sp,fontWeight=FontWeight.SemiBold);Text(listOf(food.brand,food.source).filter{it.isNotBlank()}.joinToString(" · "),color=Muted,fontSize=12.sp);Text("${food.caloriesPer100.toInt()} kcal · Б ${food.proteinPer100.toInt()} · Ж ${food.fatPer100.toInt()} · У ${food.carbsPer100.toInt()} на 100 г",color=Muted,fontSize=13.sp);if(foodEnergyMismatch(food))Text("⚠ Проверьте пищевую ценность: калории не совпадают с БЖУ",color=Color(0xFFB36B45),fontSize=12.sp)};Icon(Icons.Default.AddCircleOutline,null,tint=Violet)}}
  }
  Row(Modifier.fillMaxWidth().padding(horizontal=20.dp),verticalAlignment=Alignment.CenterVertically){Text("Today's meals",Modifier.weight(1f),color=Ink,fontSize=20.sp,fontWeight=FontWeight.Bold)}
  if(meals.isEmpty())Empty("No meals recorded","Search for a product, scan its barcode or add your own food.")
  meals.forEach{m->Panel{Row(verticalAlignment=Alignment.CenterVertically){Column(Modifier.weight(1f)){Text(m.title,color=Ink,fontSize=18.sp);Text("${m.mealType} · ${m.amountGrams.toInt()} g",color=Muted,fontSize=14.sp);Text("${m.calories.toInt()} kcal · Б ${m.protein.toInt()} · Ж ${m.fat.toInt()} · У ${m.carbs.toInt()}",color=Muted,fontSize=14.sp)};IconButton(onClick={editingMeal=m}){Icon(Icons.Default.Edit,null,tint=Violet)};IconButton(onClick={delete(m)}){Icon(Icons.Default.DeleteOutline,null,tint=Muted)}}}}
 }
 if(selected!=null){val food=selected!!;AlertDialog(onDismissRequest={selected=null},title={Text(food.name)},text={Column(Modifier.verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(6.dp)){Text("Nutrition per 100 g — you can correct the values.",color=Muted,fontSize=13.sp);if(foodEnergyMismatch(food))Text("⚠ Значения источника расходятся. Проверьте их перед добавлением.",color=Color(0xFFB36B45),fontSize=13.sp);OutlinedTextField(grams,{grams=it},label={Text("Serving weight, g")},keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Decimal));Row(horizontalArrangement=Arrangement.spacedBy(6.dp)){FilterChip(mealType=="Breakfast",{mealType="Breakfast"},label={Text("Breakfast")});FilterChip(mealType=="Lunch",{mealType="Lunch"},label={Text("Lunch")})};Row(horizontalArrangement=Arrangement.spacedBy(6.dp)){FilterChip(mealType=="Dinner",{mealType="Dinner"},label={Text("Dinner")});FilterChip(mealType=="Snack",{mealType="Snack"},label={Text("Snack")})};listOf("Calories kcal" to kcalPer100,"Protein g" to proteinPer100,"Fat g" to fatPer100,"Carbs g" to carbsPer100).forEach{(label,value)->OutlinedTextField(value,{v->when(label){"Calories kcal"->kcalPer100=v;"Protein g"->proteinPer100=v;"Fat g"->fatPer100=v;else->carbsPer100=v}},label={Text("$label per 100 g")},keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Decimal),singleLine=true)};val amount=(grams.toDoubleOrNull()?:0.0).coerceAtLeast(0.0);Text("For this portion: ${((kcalPer100.toDoubleOrNull()?:0.0)*amount/100).toInt()} kcal · Б ${((proteinPer100.toDoubleOrNull()?:0.0)*amount/100).toInt()} · Ж ${((fatPer100.toDoubleOrNull()?:0.0)*amount/100).toInt()} · У ${((carbsPer100.toDoubleOrNull()?:0.0)*amount/100).toInt()}",color=Ink,fontWeight=FontWeight.SemiBold)}},confirmButton={TextButton(onClick={val amount=(grams.toDoubleOrNull()?:100.0).coerceAtLeast(0.1);val kcal100=kcalPer100.toDoubleOrNull()?:0.0;val p100=proteinPer100.toDoubleOrNull()?:0.0;val f100=fatPer100.toDoubleOrNull()?:0.0;val c100=carbsPer100.toDoubleOrNull()?:0.0;scope.launch{dao.upsertFoodProduct(food.copy(caloriesPer100=kcal100,proteinPer100=p100,fatPer100=f100,carbsPer100=c100,source=food.source.ifBlank{"Custom"}));add(NutritionEntry(dayKey=day,mealType=mealType,title=food.name,amountGrams=amount,calories=kcal100*amount/100,protein=p100*amount/100,fat=f100*amount/100,carbs=c100*amount/100))};selected=null}){Text("Add to diary")}},dismissButton={TextButton(onClick={selected=null}){Text("Cancel")}})}
 if(showManual){var name by remember{mutableStateOf("")};var kcalText by remember{mutableStateOf("")};var pText by remember{mutableStateOf("")};var fText by remember{mutableStateOf("")};var cText by remember{mutableStateOf("")};AlertDialog(onDismissRequest={showManual=false},title={Text("Create your food")},text={Column(Modifier.verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(6.dp)){OutlinedTextField(name,{name=it},label={Text("Product name")});listOf("Calories" to kcalText,"Protein" to pText,"Fat" to fText,"Carbs" to cText).forEach{(label,value)->OutlinedTextField(value,{v->when(label){"Calories"->kcalText=v;"Protein"->pText=v;"Fat"->fText=v;else->cText=v}},label={Text("$label per 100 g")},keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Decimal))}}},confirmButton={TextButton(onClick={if(name.isNotBlank()){val item=FoodProduct(name=name,caloriesPer100=kcalText.toDoubleOrNull()?:0.0,proteinPer100=pText.toDoubleOrNull()?:0.0,fatPer100=fText.toDoubleOrNull()?:0.0,carbsPer100=cText.toDoubleOrNull()?:0.0,source="Custom");scope.launch{dao.upsertFoodProduct(item)};chooseFood(item);showManual=false}}){Text("Save food")}},dismissButton={TextButton(onClick={showManual=false}){Text("Cancel")}})}
 if(editingMeal!=null)EditMealDialog(editingMeal!!,{editingMeal=null},{update(it);editingMeal=null})

}
@Composable private fun EditMealDialog(item:NutritionEntry,close:()->Unit,save:(NutritionEntry)->Unit){
 var title by remember(item.id){mutableStateOf(item.title)}
 var mealType by remember(item.id){mutableStateOf(item.mealType)}
 var grams by remember(item.id){mutableStateOf(item.amountGrams.toString())}
 var kcal by remember(item.id){mutableStateOf((item.calories*100/item.amountGrams.coerceAtLeast(0.1)).toString())}
 var protein by remember(item.id){mutableStateOf((item.protein*100/item.amountGrams.coerceAtLeast(0.1)).toString())}
 var fat by remember(item.id){mutableStateOf((item.fat*100/item.amountGrams.coerceAtLeast(0.1)).toString())}
 var carbs by remember(item.id){mutableStateOf((item.carbs*100/item.amountGrams.coerceAtLeast(0.1)).toString())}
 AlertDialog(onDismissRequest=close,title={Text("Edit meal")},text={Column(Modifier.verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(6.dp)){
  OutlinedTextField(title,{title=it},label={Text("Product or meal")})
  Row(horizontalArrangement=Arrangement.spacedBy(5.dp)){listOf("Breakfast","Lunch","Dinner","Snack").forEach{FilterChip(mealType==it,{mealType=it},label={Text(it)})}}
  OutlinedTextField(grams,{grams=it},label={Text("Serving weight, g")},keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Decimal))
  listOf("Calories kcal" to kcal,"Protein g" to protein,"Fat g" to fat,"Carbs g" to carbs).forEach{(label,value)->OutlinedTextField(value,{v->when(label){"Calories kcal"->kcal=v;"Protein g"->protein=v;"Fat g"->fat=v;else->carbs=v}},label={Text("$label per 100 g")},keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Decimal),singleLine=true)}
 }},confirmButton={TextButton(onClick={val g=(grams.toDoubleOrNull()?:item.amountGrams).coerceAtLeast(0.1);val k=kcal.toDoubleOrNull()?:0.0;val p=protein.toDoubleOrNull()?:0.0;val f=fat.toDoubleOrNull()?:0.0;val c=carbs.toDoubleOrNull()?:0.0;save(item.copy(title=title.trim().ifBlank{item.title},mealType=mealType,amountGrams=g,calories=k*g/100,protein=p*g/100,fat=f*g/100,carbs=c*g/100))}}){Text("Save")}},dismissButton={TextButton(onClick=close){Text("Cancel")}})
}
@Composable private fun MacroProgress(label:String,value:Double,target:Double,unit:String,tint:Color){Column(Modifier.fillMaxWidth().padding(top=10.dp)){Row(verticalAlignment=Alignment.CenterVertically){Text(label,Modifier.weight(1f),color=Ink,fontSize=16.sp,fontWeight=FontWeight.SemiBold);Text("${value.toInt()} / ${target.toInt()} $unit",color=Muted,fontSize=14.sp)};LinearProgressIndicator(progress={(value/target.coerceAtLeast(1.0)).toFloat().coerceIn(0f,1f)},modifier=Modifier.fillMaxWidth().height(7.dp),color=tint,trackColor=MaterialTheme.colorScheme.surfaceVariant);Text("${(target-value).toInt().coerceAtLeast(0)} $unit remaining",color=Muted,fontSize=12.sp,modifier=Modifier.align(Alignment.End))}}
@Composable private fun WorkoutContent(items:List<WorkoutEntry>,day:String,dao:TrackerDao,add:(WorkoutEntry,List<WorkoutExercise>,List<Uri>)->Unit,update:(WorkoutEntry)->Unit,delete:(WorkoutEntry)->Unit){
 var show by remember{mutableStateOf(false)};var editingWorkout by remember{mutableStateOf<WorkoutEntry?>(null)}
 Column(Modifier.fillMaxSize()){
  Row(Modifier.fillMaxWidth().padding(horizontal=18.dp),verticalAlignment=Alignment.CenterVertically){Text("Today's workouts",Modifier.weight(1f),color=Ink,fontSize=20.sp);Button(onClick={show=true}){Icon(Icons.Default.Add,null);Text(" Add")}}
  LazyColumn{if(items.isEmpty())item{Empty("No workouts yet","Log a quick session or add a detailed workout.")};items(items,key={it.id}){w->
   val photos by dao.observeAttachments("workout",w.id).collectAsStateWithLifecycle(emptyList())
   Panel{Row(verticalAlignment=Alignment.CenterVertically){Column(Modifier.weight(1f)){Text(w.title,color=Ink,fontSize=19.sp);Text("${w.workoutType} · ${w.durationMinutes} min · ${w.caloriesBurned} kcal",color=Muted,fontSize=14.sp);if(w.notes.isNotBlank())Text(w.notes,color=Muted,fontSize=14.sp)};IconButton(onClick={editingWorkout=w}){Icon(Icons.Default.Edit,null,tint=Violet)};IconButton(onClick={delete(w)}){Icon(Icons.Default.DeleteOutline,null,tint=Muted)}};if(photos.isNotEmpty())AttachmentGallery(photos)}
  }}
 }
 if(editingWorkout!=null)EditWorkoutDialog(editingWorkout!!,{editingWorkout=null},{update(it);editingWorkout=null})
 if(show){
  var title by remember{mutableStateOf("")};var type by remember{mutableStateOf("Strength")};var duration by remember{mutableStateOf("")};var calories by remember{mutableStateOf("")};var notes by remember{mutableStateOf("")};var detailed by remember{mutableStateOf(false)};var exercise by remember{mutableStateOf("")};var sets by remember{mutableStateOf("3")};var reps by remember{mutableStateOf("10")};var weight by remember{mutableStateOf("")};var photos by remember{mutableStateOf<List<Uri>>(emptyList())}
  val context=LocalContext.current
  val photoPicker=rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()){picked->picked.forEach{uri->runCatching{context.contentResolver.takePersistableUriPermission(uri,android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)}};photos=(photos+picked).distinct()}
  AlertDialog(onDismissRequest={show=false},title={Text("Log workout")},text={Column(Modifier.verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(6.dp)){
   OutlinedTextField(title,{title=it},label={Text("Workout name")});Row(horizontalArrangement=Arrangement.spacedBy(5.dp)){listOf("Strength","Cardio","Yoga","Other").forEach{FilterChip(type==it,{type=it},label={Text(it)})}};OutlinedTextField(duration,{duration=it},label={Text("Duration, min")},keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Number));OutlinedTextField(calories,{calories=it},label={Text("Calories burned (optional)")},keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Number));OutlinedTextField(notes,{notes=it},label={Text("Notes")})
   OutlinedButton(onClick={photoPicker.launch(arrayOf("image/*"))}){Icon(Icons.Default.AddPhotoAlternate,null);Text(" Add photos (${photos.size})")}
   if(photos.isNotEmpty())AttachmentGallery(photos.map{MediaAttachment(ownerType="workout",ownerId=0,uri=it.toString())})
   Row(verticalAlignment=Alignment.CenterVertically){Checkbox(detailed,{detailed=it});Text("Detailed mode",color=Ink)}
   if(detailed){OutlinedTextField(exercise,{exercise=it},label={Text("Exercise")});OutlinedTextField(sets,{sets=it},label={Text("Sets")},keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Number));OutlinedTextField(reps,{reps=it},label={Text("Reps")},keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Number));OutlinedTextField(weight,{weight=it},label={Text("Weight, kg")},keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Decimal))}
  }},confirmButton={TextButton(onClick={if(title.isNotBlank()){val ex=if(detailed&&exercise.isNotBlank())listOf(WorkoutExercise(workoutId=0,name=exercise,sets=sets.toIntOrNull()?:0,reps=reps.toIntOrNull()?:0,weightKg=weight.toDoubleOrNull()?:0.0)) else emptyList();add(WorkoutEntry(dayKey=day,title=title,workoutType=type,mode=if(detailed)"detailed" else "quick",durationMinutes=duration.toIntOrNull()?:0,caloriesBurned=calories.toIntOrNull()?:0,notes=notes),ex,photos);show=false}}){Text("Save workout")}},dismissButton={TextButton(onClick={show=false}){Text("Cancel")}})
 }
}
@Composable private fun EditWorkoutDialog(item:WorkoutEntry,close:()->Unit,save:(WorkoutEntry)->Unit){
 var title by remember(item.id){mutableStateOf(item.title)}
 var type by remember(item.id){mutableStateOf(item.workoutType)}
 var duration by remember(item.id){mutableStateOf(item.durationMinutes.toString())}
 var calories by remember(item.id){mutableStateOf(item.caloriesBurned.toString())}
 var notes by remember(item.id){mutableStateOf(item.notes)}
 AlertDialog(onDismissRequest=close,title={Text("Edit workout")},text={Column(verticalArrangement=Arrangement.spacedBy(7.dp)){OutlinedTextField(title,{title=it},label={Text("Workout name")});Row(horizontalArrangement=Arrangement.spacedBy(5.dp)){listOf("Strength","Cardio","Yoga","Other").forEach{FilterChip(type==it,{type=it},label={Text(it)})}};OutlinedTextField(duration,{duration=it},label={Text("Duration, min")},keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Number));OutlinedTextField(calories,{calories=it},label={Text("Calories burned")},keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Number));OutlinedTextField(notes,{notes=it},label={Text("Notes")})}},confirmButton={TextButton(onClick={if(title.isNotBlank())save(item.copy(title=title.trim(),workoutType=type,durationMinutes=(duration.toIntOrNull()?:0).coerceAtLeast(0),caloriesBurned=(calories.toIntOrNull()?:0).coerceAtLeast(0),notes=notes))}){Text("Save")}},dismissButton={TextButton(onClick=close){Text("Cancel")}})
}
@Composable private fun DiaryScreen(day:String,entries:List<DiaryEntry>,dao:TrackerDao,save:(DiaryEntry,List<Uri>)->Unit){
 val existing=entries.firstOrNull{it.dayKey==day}
 val savedPhotos by dao.observeDiaryAttachments(day).collectAsStateWithLifecycle(emptyList())
 var title by remember(day,existing?.id){mutableStateOf(existing?.title?:"")}
 var body by remember(day,existing?.id){mutableStateOf(existing?.body?:"")}
 var mood by remember(day,existing?.id){mutableStateOf(existing?.mood?:"")}
 var photos by remember(day){mutableStateOf<List<Uri>>(emptyList())}
 val context=LocalContext.current
 val photoPicker=rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()){picked->picked.forEach{uri->runCatching{context.contentResolver.takePersistableUriPermission(uri,android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)}};photos=(photos+picked).distinct()}
 Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())){Header("DAILY JOURNAL","Diary","A little space to remember your day.")
  Panel{Text(day,color=Muted,fontSize=15.sp);OutlinedTextField(title,{title=it},modifier=Modifier.fillMaxWidth(),label={Text("Title")});Text("How are you feeling?",color=Ink,fontSize=17.sp);Row(horizontalArrangement=Arrangement.spacedBy(5.dp)){listOf("😊","🙂","😐","😔","😍").forEach{FilterChip(mood==it,{mood=it},label={Text(it,fontSize=18.sp)})}};OutlinedTextField(body,{body=it},modifier=Modifier.fillMaxWidth().heightIn(min=180.dp),label={Text("Write about your day…")})
   OutlinedButton(onClick={photoPicker.launch(arrayOf("image/*"))}){Icon(Icons.Default.AddPhotoAlternate,null);Text(" Add photos (${photos.size})")}
   if(photos.isNotEmpty())AttachmentGallery(photos.map{MediaAttachment(ownerType="diary",ownerId=0,uri=it.toString())})
   if(savedPhotos.isNotEmpty()){Text("Saved photos",color=Ink,fontSize=16.sp);AttachmentGallery(savedPhotos)}
   Button(onClick={save(DiaryEntry(id=existing?.id?:0,dayKey=day,title=title,body=body,mood=mood,createdAt=existing?.createdAt?:System.currentTimeMillis()),photos);photos=emptyList()},modifier=Modifier.fillMaxWidth()){Text("Save diary entry")}}
  Panel{Text("Previous entries",color=Ink,fontSize=18.sp);entries.filter{it.dayKey!=day}.take(10).forEach{Text("${it.dayKey} · ${it.title.ifBlank{"Untitled"}} ${it.mood}",color=Muted,fontSize=15.sp)}}
 }
}
@Composable private fun AttachmentGallery(items:List<MediaAttachment>){
 Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(8.dp)){items.forEach{AttachmentThumbnail(it.uri)}}
}
@Composable private fun AttachmentThumbnail(uriText:String){
 val context=LocalContext.current
 val bitmap by produceState<androidx.compose.ui.graphics.ImageBitmap?>(initialValue=null,key1=uriText){
  value=withContext(Dispatchers.IO){runCatching{context.contentResolver.openInputStream(Uri.parse(uriText))?.use{BitmapFactory.decodeStream(it)?.asImageBitmap()}}.getOrNull()}
 }
 if(bitmap!=null) androidx.compose.foundation.Image(bitmap=bitmap!!,contentDescription="Attached photo",modifier=Modifier.size(92.dp).clip(RoundedCornerShape(14.dp)),contentScale=ContentScale.Crop)
 else Box(Modifier.size(92.dp).background(MaterialTheme.colorScheme.surfaceVariant,RoundedCornerShape(14.dp)),contentAlignment=Alignment.Center){Icon(Icons.Default.BrokenImage,null,tint=Muted)}
}
@Composable private fun CalendarScreen(habits:List<Habit>,logs:List<HabitLog>,tasks:List<TrackerTask>,commitments:List<Commitment>,nutrition:List<NutritionEntry>,workouts:List<WorkoutEntry>,diary:List<DiaryEntry>,steps:List<StepEntry>,dao:TrackerDao){
 val formatter=remember{SimpleDateFormat("yyyy-MM-dd",Locale.US)}
 var selectedDay by remember{mutableStateOf(formatter.format(Date()))}
 fun moveDay(offset:Int){val parsed=formatter.parse(selectedDay)?:Date();val cal=Calendar.getInstance().apply{time=parsed;add(Calendar.DAY_OF_YEAR,offset)};selectedDay=formatter.format(cal.time)}
 val selectedDate=remember(selectedDay){formatter.parse(selectedDay)?:Date()}
 val dayLogs=logs.filter{it.dayKey==selectedDay}
 val dayTasks=tasks.filter{task->task.dueAt?.let{formatter.format(Date(it))==selectedDay}==true}
 val dayFood=nutrition.filter{it.dayKey==selectedDay}
 val dayWorkouts=workouts.filter{it.dayKey==selectedDay}
 val daySteps=steps.firstOrNull{it.dayKey==selectedDay}
 val dayDiary=diary.firstOrNull{it.dayKey==selectedDay}
 val dayPhotos by dao.observeDayAttachments(selectedDay).collectAsStateWithLifecycle(emptyList())
 val completedHabits=habits.count{h->(dayLogs.firstOrNull{it.habitId==h.id}?.count?:0)>=h.target}
 Column(Modifier.fillMaxSize()){
  Header("YOUR HISTORY","Calendar","Choose a day to see your activity.")
  Panel{
   Row(verticalAlignment=Alignment.CenterVertically,modifier=Modifier.fillMaxWidth()){
    IconButton(onClick={moveDay(-1)}){Icon(Icons.Default.ChevronLeft,"Previous day",tint=Violet)}
    Column(Modifier.weight(1f),horizontalAlignment=Alignment.CenterHorizontally){
     Text(SimpleDateFormat("EEEE",Locale.getDefault()).format(selectedDate),color=Ink,fontSize=20.sp,fontWeight=FontWeight.Bold)
     Text(SimpleDateFormat("d MMMM yyyy",Locale.getDefault()).format(selectedDate),color=Muted,fontSize=15.sp)
     if(selectedDay==formatter.format(Date()))Text("Today",color=Violet,fontSize=12.sp)
    }
    IconButton(onClick={moveDay(1)}){Icon(Icons.Default.ChevronRight,"Next day",tint=Violet)}
   }
   Row(horizontalArrangement=Arrangement.spacedBy(8.dp),modifier=Modifier.fillMaxWidth()){
    OutlinedButton(onClick={selectedDay=formatter.format(Date())},modifier=Modifier.weight(1f)){Text("Today")}
    OutlinedButton(onClick={selectedDay=formatter.format(Calendar.getInstance().apply{add(Calendar.DAY_OF_YEAR,-1)}.time)},modifier=Modifier.weight(1f)){Text("Yesterday")}
   }
  }
  LazyColumn{
   item{Panel{
    Text("Habits",color=Ink,fontSize=18.sp,fontWeight=FontWeight.Bold)
    Text("$completedHabits of ${habits.size} completed",color=Muted,fontSize=14.sp)
    if(habits.isEmpty())Text("No habits created yet",color=Muted,fontSize=14.sp)
    habits.forEach{h->val count=dayLogs.firstOrNull{it.habitId==h.id}?.count?:0;Text("${if(count>=h.target)"✓" else "○"}  ${h.title}  ·  $count/${h.target} ${h.unit}",color=if(count>=h.target)Mint else Muted,fontSize=14.sp)}
   }}
   item{Panel{
    Text("Daily activity",color=Ink,fontSize=18.sp,fontWeight=FontWeight.Bold)
    Text("Steps: ${daySteps?.count?.toString()?: "—"}  ·  Meals: ${dayFood.size}  ·  Workouts: ${dayWorkouts.size}",color=Muted,fontSize=14.sp)
    daySteps?.let{Text("Step goal: ${it.goal} · ${(it.count*100/it.goal.coerceAtLeast(1)).coerceAtMost(999)}%",color=Muted,fontSize=13.sp)}
   }}
   if(dayTasks.isNotEmpty())item{Panel{Text("Tasks due",color=Ink,fontSize=18.sp,fontWeight=FontWeight.Bold);dayTasks.forEach{Text("${if(it.isDone)"✓" else "○"}  ${it.title}",color=Muted,fontSize=14.sp)}}}
   if(dayFood.isNotEmpty())item{Panel{Text("Nutrition",color=Ink,fontSize=18.sp,fontWeight=FontWeight.Bold);Text("${dayFood.sumOf{it.calories}.toInt()} kcal · Б ${dayFood.sumOf{it.protein}.toInt()} г · Ж ${dayFood.sumOf{it.fat}.toInt()} г · У ${dayFood.sumOf{it.carbs}.toInt()} г",color=Muted,fontSize=14.sp);dayFood.forEach{Text("• ${it.mealType}: ${it.title} · ${it.amountGrams.toInt()} г · ${it.calories.toInt()} kcal",color=Muted,fontSize=13.sp)}}}
   if(dayWorkouts.isNotEmpty())item{Panel{Text("Workouts",color=Ink,fontSize=18.sp,fontWeight=FontWeight.Bold);dayWorkouts.forEach{Text("• ${it.title} · ${it.durationMinutes} min · ${it.caloriesBurned} kcal",color=Muted,fontSize=14.sp);if(it.notes.isNotBlank())Text(it.notes,color=Muted,fontSize=13.sp)}}}
   if(dayDiary!=null)item{Panel{Text("Diary",color=Ink,fontSize=18.sp,fontWeight=FontWeight.Bold);Text("${dayDiary.title.ifBlank{"Daily entry"}}  ${dayDiary.mood}",color=Muted,fontSize=15.sp);if(dayDiary.body.isNotBlank())Text(dayDiary.body,color=Muted,fontSize=14.sp,maxLines=5)}}
   if(dayPhotos.isNotEmpty())item{Panel{Text("Photos",color=Ink,fontSize=18.sp,fontWeight=FontWeight.Bold);AttachmentGallery(dayPhotos)}}
   if(dayTasks.isEmpty()&&dayFood.isEmpty()&&dayWorkouts.isEmpty()&&daySteps==null&&dayDiary==null&&dayLogs.isEmpty())item{Empty("A quiet day","There are no saved records for this date yet.")}
  }
 }
}
