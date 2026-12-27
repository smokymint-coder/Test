package com.personaltracker
import android.os.Bundle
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.personaltracker.data.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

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
 val scope= rememberCoroutineScope()
 fun check(h:Habit){scope.launch{val old=dao.getLog(h.id,day);dao.saveLog(HabitLog(id=old?.id?:0,habitId=h.id,dayKey=day,count=minOf(h.target,(old?.count?:0)+1)))}}
 Scaffold(containerColor=MaterialTheme.colorScheme.background,bottomBar={NavigationBar(containerColor=MaterialTheme.colorScheme.surface,tonalElevation=8.dp){val visible=listOf(Tab.Today,Tab.Habits,Tab.Health,Tab.Diary,Tab.More);val icons=listOf(Icons.Default.Today,Icons.Default.CheckCircle,Icons.Default.Favorite,Icons.Default.MenuBook,Icons.Default.MoreHoriz);visible.forEachIndexed{i,t->NavigationBarItem(selected=tab==t,onClick={tab=t},icon={Icon(icons[i],null)},label={Text(t.label,fontSize=12.sp,maxLines=1,softWrap=false)},colors=NavigationBarItemDefaults.colors(selectedIconColor=Violet,indicatorColor=Violet.copy(alpha=.12f),selectedTextColor=Violet))}}}){p->
  Column(Modifier.fillMaxSize().padding(p)){
   when(tab){
    Tab.Today->TodayScreen(habits,logs,tasks,commitments,{tab=it},{check(it)},{t,d->scope.launch{dao.setTaskDone(t.id,d)}})
    Tab.Habits->HabitsScreen(habits,logs,day,{n,g,r,u->scope.launch{dao.addHabit(Habit(title=n,target=g,period=r,unit=u))}},{check(it)},{scope.launch{dao.deleteHabit(it)}})
    Tab.Commitments->CommitmentsScreen(commitments,{n,note->scope.launch{dao.addCommitment(Commitment(title=n,note=note))}},{c->scope.launch{dao.setCommitmentActive(c.id,!c.isActive)}},{c->scope.launch{dao.deleteCommitment(c)}})
    Tab.Tasks->TasksScreen(tasks,notes,dao,{n,priority->scope.launch{dao.addTask(TrackerTask(title=n,priority=priority))}},{t,d->scope.launch{dao.setTaskDone(t.id,d)}},{t->scope.launch{dao.deleteTask(t)}},{n->scope.launch{dao.addNote(TrackerNote(title=n))}},{n->scope.launch{dao.deleteNote(n)}},{n,text->scope.launch{dao.addChecklistItem(ChecklistItem(noteId=n,text=text))}},{item,checked->scope.launch{dao.setChecklistItemChecked(item.id,checked)}},{item->scope.launch{dao.deleteChecklistItem(item)}})
    Tab.Stats->StatsScreen(habits,logs,tasks,commitments)
    Tab.Health->HealthScreen(steps,nutrition,workouts,day,{count,goal->scope.launch{dao.saveSteps(StepEntry(dayKey=day,count=count,goal=goal))}},{meal->scope.launch{dao.addNutritionEntry(meal)}},{workout,exercises->scope.launch{val id=dao.addWorkout(workout);exercises.forEach{dao.addWorkoutExercise(it.copy(workoutId=id))}}},{entry->scope.launch{dao.deleteNutritionEntry(entry)}},{entry->scope.launch{dao.deleteWorkout(entry)}})
    Tab.Diary->DiaryScreen(day,diaryEntries,{entry->scope.launch{dao.saveDiaryEntry(entry)}})
    Tab.Calendar->CalendarScreen(habits,logs,tasks,commitments,nutrition,workouts,diaryEntries,steps)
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
@Composable private fun HabitsScreen(habits:List<Habit>,logs:List<HabitLog>,day:String,add:(String,Int,String,String)->Unit,check:(Habit)->Unit,delete:(Habit)->Unit){
 var show by remember{mutableStateOf(false)}
 Column(Modifier.fillMaxSize()){Row(verticalAlignment=Alignment.CenterVertically){Box(Modifier.weight(1f)){Header("BUILD YOUR ROUTINE","Habits","Small actions, repeated consistently.")};IconButton(onClick={show=true},modifier=Modifier.padding(end=14.dp).background(Violet,CircleShape)){Icon(Icons.Default.Add,null,tint=Color.White)}}
 LazyColumn{if(habits.isEmpty())item{Empty("Start with one habit","Choose something small enough to repeat.")};items(habits,key={it.id}){h->HabitRow(h,logs.firstOrNull{it.habitId==h.id}?.count?:0,check);TextButton(onClick={delete(h)},modifier=Modifier.align(Alignment.End)){Text("Remove",color=Muted,fontSize=13.sp)}}}}
 if(show)HabitDialog({show=false},add)
}
@Composable private fun HabitDialog(close:()->Unit,save:(String,Int,String,String)->Unit){
 var title by remember{mutableStateOf("")};var target by remember{mutableStateOf("1")};var period by remember{mutableStateOf("Daily")};var unit by remember{mutableStateOf("times")}
 AlertDialog(onDismissRequest=close,title={Text("New habit")},text={Column(verticalArrangement=Arrangement.spacedBy(9.dp)){OutlinedTextField(title,{title=it},label={Text("Habit name")},singleLine=true);OutlinedTextField(target,{target=it.filter(Char::isDigit)},label={Text("Target amount")},keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Number),singleLine=true);Text("Repeat period",color=Muted,fontSize=14.sp);Row(horizontalArrangement=Arrangement.spacedBy(5.dp)){listOf("Daily","Weekly","Monthly").forEach{FilterChip(period==it,{period=it},label={Text(it)})}};OutlinedTextField(unit,{unit=it},label={Text("Unit (times, pages, glasses…)")},singleLine=true)}},confirmButton={TextButton(onClick={if(title.isNotBlank()){save(title.trim(),(target.toIntOrNull()?:1).coerceAtLeast(1),period,unit.ifBlank{"times"});close()}}){Text("Save")}},dismissButton={TextButton(onClick=close){Text("Cancel")}})
}
@Composable private fun CommitmentsScreen(items:List<Commitment>,add:(String,String)->Unit,toggle:(Commitment)->Unit,delete:(Commitment)->Unit){
 var show by remember{mutableStateOf(false)}
 Column(Modifier.fillMaxSize()){Row(verticalAlignment=Alignment.CenterVertically){Box(Modifier.weight(1f)){Header("LONG-TERM TRACKING","Commitments","See how long you have stayed with it.")};IconButton(onClick={show=true},modifier=Modifier.padding(end=14.dp).background(Violet,CircleShape)){Icon(Icons.Default.Add,null,tint=Color.White)}}
 LazyColumn{if(items.isEmpty())item{Empty("Nothing here yet","Add a commitment to start its counter.")};items(items,key={it.id}){c->Panel{Row(verticalAlignment=Alignment.CenterVertically){Column(Modifier.weight(1f)){Text(c.title,color=Ink,fontWeight=FontWeight.Bold,fontSize=17.sp);Text(if(c.isActive)"Started ${SimpleDateFormat("d MMM yyyy",Locale.getDefault()).format(Date(c.startedAt))}" else "Paused",color=Muted,fontSize=14.sp)};IconButton(onClick={toggle(c)}){Icon(if(c.isActive)Icons.Default.PauseCircle else Icons.Default.PlayCircle,null,tint=Violet)};IconButton(onClick={delete(c)}){Icon(Icons.Default.DeleteOutline,null,tint=Muted)}};if(c.isActive)Text(elapsed(c.startedAt),color=Violet,fontSize=24.sp,fontWeight=FontWeight.Bold);if(c.note.isNotBlank())Text(c.note,color=Muted,fontSize=14.sp)}}}}
 if(show){var title by remember{mutableStateOf("")};var note by remember{mutableStateOf("")};AlertDialog(onDismissRequest={show=false},title={Text("New commitment")},text={Column{OutlinedTextField(title,{title=it},label={Text("What are you committing to?")});OutlinedTextField(note,{note=it},label={Text("Note (optional)")})}},confirmButton={TextButton(onClick={if(title.isNotBlank()){add(title.trim(),note.trim());show=false}}){Text("Start")}},dismissButton={TextButton(onClick={show=false}){Text("Cancel")}})}
}
@Composable private fun TasksScreen(
 tasks:List<TrackerTask>,notes:List<TrackerNote>,dao:TrackerDao,
 add:(String,String)->Unit,done:(TrackerTask,Boolean)->Unit,delete:(TrackerTask)->Unit,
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
   TaskListContent(tasks,done,delete,add)
  }else{
   NotesContent(notes,dao,addNote,deleteNote,addItem,checkItem,deleteItem)
  }
 }
}
@Composable private fun TaskListContent(tasks:List<TrackerTask>,done:(TrackerTask,Boolean)->Unit,delete:(TrackerTask)->Unit,add:(String,String)->Unit){
 var show by remember{mutableStateOf(false)};var filter by remember{mutableStateOf("All")}
 Row(Modifier.fillMaxWidth().padding(horizontal=18.dp),verticalAlignment=Alignment.CenterVertically){Row(Modifier.weight(1f),horizontalArrangement=Arrangement.spacedBy(7.dp)){listOf("All","Open","Done").forEach{FilterChip(filter==it,{filter=it},label={Text(it)})}};FilledTonalButton(onClick={show=true}){Icon(Icons.Default.Add,null);Text("Add")}}
 LazyColumn{val visible=tasks.filter{filter=="All"||(filter=="Open"&&!it.isDone)||(filter=="Done"&&it.isDone)};if(visible.isEmpty())item{Empty("All clear","Add a task whenever something comes to mind.")};items(visible,key={it.id}){t->Row(Modifier.fillMaxWidth().padding(horizontal=17.dp,vertical=5.dp).background(Color.White,RoundedCornerShape(16.dp)).padding(9.dp),verticalAlignment=Alignment.CenterVertically){Checkbox(t.isDone,{done(t,it)},colors=CheckboxDefaults.colors(checkedColor=Mint));Column(Modifier.weight(1f)){Text(t.title,color=if(t.isDone)Muted else Ink,fontWeight=FontWeight.Medium,textDecoration=if(t.isDone)TextDecoration.LineThrough else TextDecoration.None);Text(t.priority+" · Inbox",color=Muted,fontSize=13.sp)};IconButton(onClick={delete(t)}){Icon(Icons.Default.DeleteOutline,null,tint=Muted)}}}}
 if(show){var title by remember{mutableStateOf("")};var priority by remember{mutableStateOf("Normal")};AlertDialog(onDismissRequest={show=false},title={Text("New task")},text={Column{OutlinedTextField(title,{title=it},label={Text("Task")});Row(horizontalArrangement=Arrangement.spacedBy(5.dp)){listOf("Low","Normal","High").forEach{FilterChip(priority==it,{priority=it},label={Text(it)})}};Text("New tasks are saved to your inbox.",color=Muted,fontSize=13.sp)}},confirmButton={TextButton(onClick={if(title.isNotBlank()){add(title.trim(),priority);show=false}}){Text("Add task")}},dismissButton={TextButton(onClick={show=false}){Text("Cancel")}})}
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
@Composable private fun StatsScreen(habits:List<Habit>,logs:List<HabitLog>,tasks:List<TrackerTask>,commitments:List<Commitment>){
 Column(Modifier.fillMaxSize()){Header("YOUR PROGRESS","Statistics","A simple overview of where you are.")
 Panel{Text("Habits created",color=Muted,fontSize=14.sp);Text(habits.size.toString(),color=Ink,fontSize=30.sp,fontWeight=FontWeight.Bold);HorizontalDivider(color=Paper,modifier=Modifier.padding(vertical=10.dp));Text("Habits completed today",color=Muted,fontSize=14.sp);Text(logs.count{l->habits.firstOrNull{it.id==l.habitId}?.let{l.count>=it.target}==true}.toString(),color=Mint,fontSize=30.sp,fontWeight=FontWeight.Bold)}
 Panel{Text("Tasks completed",color=Muted,fontSize=14.sp);Text("${tasks.count{it.isDone}} / ${tasks.size}",color=Ink,fontSize=25.sp,fontWeight=FontWeight.Bold);LinearProgressIndicator(progress={if(tasks.isEmpty())0f else tasks.count{it.isDone}.toFloat()/tasks.size},modifier=Modifier.fillMaxWidth().padding(top=9.dp),color=Mint)}
 Panel{Text("Commitments",color=Muted,fontSize=14.sp);Text("${commitments.count{it.isActive}} active",color=Ink,fontSize=25.sp,fontWeight=FontWeight.Bold);Text("${commitments.size} total tracked",color=Muted,fontSize=14.sp)}
 Text("Weekly and monthly charts are planned for the next iteration.",Modifier.padding(22.dp),color=Muted,fontSize=14.sp)
 }
}
private fun elapsed(start:Long):String{val ms=(System.currentTimeMillis()-start).coerceAtLeast(0);val days=ms/86_400_000;val hours=(ms/3_600_000)%24;val mins=(ms/60_000)%60;return "$days days · $hours hours · $mins min"}


@Composable private fun MoreScreen(tasks:()->Unit,commitments:()->Unit,stats:()->Unit,calendar:()->Unit,darkMode:Boolean,onDarkMode:(Boolean)->Unit){
 Column(Modifier.fillMaxSize()){Header("YOUR SPACE","More","Everything else, neatly in one place.")
  Panel{Row(verticalAlignment=Alignment.CenterVertically){Column(Modifier.weight(1f)){Text("Appearance",color=Ink,fontSize=19.sp);Text(if(darkMode)"Forest Night theme" else "Warm Botanical light theme",color=Muted,fontSize=14.sp)};Switch(checked=darkMode,onCheckedChange=onDarkMode)}}
  listOf("Tasks and notes" to tasks,"Commitments" to commitments,"Calendar" to calendar,"Statistics" to stats).forEach{(label,action)->Panel{Row(Modifier.fillMaxWidth().clickable{action()},verticalAlignment=Alignment.CenterVertically){Text(label,Modifier.weight(1f),color=Ink,fontSize=19.sp);Icon(Icons.Default.ChevronRight,null,tint=Violet)}}}
 }
}
@Composable private fun HealthScreen(steps:List<StepEntry>,nutrition:List<NutritionEntry>,workouts:List<WorkoutEntry>,day:String,saveSteps:(Int,Int)->Unit,addMeal:(NutritionEntry)->Unit,addWorkout:(WorkoutEntry,List<WorkoutExercise>)->Unit,deleteMeal:(NutritionEntry)->Unit,deleteWorkout:(WorkoutEntry)->Unit){
 var page by remember{mutableStateOf("Steps")};var stepCount by remember{mutableStateOf("")};var goalText by remember{mutableStateOf("8000")}
 val todaySteps=steps.firstOrNull{it.dayKey==day};val meals=nutrition.filter{it.dayKey==day};val todayWorkouts=workouts.filter{it.dayKey==day}
 Column(Modifier.fillMaxSize()){Header("BODY & ENERGY","Health","Steps, food and movement.")
  Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal=16.dp),horizontalArrangement=Arrangement.spacedBy(7.dp)){listOf("Steps","Nutrition","Workouts").forEach{FilterChip(page==it,{page=it},label={Text(it)})}}
  when(page){
   "Steps"->Column(Modifier.verticalScroll(rememberScrollState()).padding(bottom=18.dp)){
    Panel{Text("Today's steps",color=Muted,fontSize=15.sp);Text((todaySteps?.count?:0).toString(),color=Ink,fontSize=34.sp,fontWeight=FontWeight.Bold);Text("Goal: ${todaySteps?.goal?:8000}",color=Muted,fontSize=15.sp);LinearProgressIndicator(progress={((todaySteps?.count?:0).toFloat()/(todaySteps?.goal?:8000).coerceAtLeast(1)).coerceIn(0f,1f)},modifier=Modifier.fillMaxWidth().padding(vertical=10.dp),color=Mint);OutlinedTextField(stepCount,{stepCount=it.filter(Char::isDigit)},label={Text("Steps counted today")},keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Number),singleLine=true);OutlinedTextField(goalText,{goalText=it.filter(Char::isDigit)},label={Text("Daily goal")},keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Number),singleLine=true);Button(onClick={saveSteps((stepCount.toIntOrNull()?:todaySteps?.count?:0).coerceAtLeast(0),(goalText.toIntOrNull()?:8000).coerceAtLeast(1));stepCount=""}){Text("Save steps")}}
    Panel{Text("Recent days",color=Ink,fontSize=18.sp);steps.sortedByDescending{it.dayKey}.take(14).forEach{Text("${it.dayKey}   ·   ${it.count} / ${it.goal}",color=Muted,fontSize=15.sp)}}
   }
   "Nutrition"->NutritionContent(meals,day,addMeal,deleteMeal)
   else->WorkoutContent(todayWorkouts,day,addWorkout,deleteWorkout)
  }
 }
}
@Composable private fun NutritionContent(meals:List<NutritionEntry>,day:String,add:(NutritionEntry)->Unit,delete:(NutritionEntry)->Unit){
 var show by remember{mutableStateOf(false)}
 val kcal=meals.sumOf{it.calories};val protein=meals.sumOf{it.protein};val fat=meals.sumOf{it.fat};val carbs=meals.sumOf{it.carbs}
 Column(Modifier.fillMaxSize()){Panel{Text("Today's nutrition",color=Muted,fontSize=15.sp);Text("${kcal.toInt()} kcal",color=Ink,fontSize=32.sp,fontWeight=FontWeight.Bold);Text("Protein ${protein.toInt()} g  ·  Fat ${fat.toInt()} g  ·  Carbs ${carbs.toInt()} g",color=Muted,fontSize=15.sp)}
  Row(Modifier.fillMaxWidth().padding(horizontal=18.dp),verticalAlignment=Alignment.CenterVertically){Text("Meals",Modifier.weight(1f),color=Ink,fontSize=20.sp);Button(onClick={show=true}){Icon(Icons.Default.Add,null);Text(" Add")}}
  LazyColumn{if(meals.isEmpty())item{Empty("No meals recorded","Add meals to keep a daily KБЖУ record.")};items(meals,key={it.id}){m->Panel{Row(verticalAlignment=Alignment.CenterVertically){Column(Modifier.weight(1f)){Text(m.title,color=Ink,fontSize=18.sp);Text("${m.mealType} · ${m.amountGrams.toInt()} g",color=Muted,fontSize=14.sp);Text("${m.calories.toInt()} kcal · Б ${m.protein.toInt()} · Ж ${m.fat.toInt()} · У ${m.carbs.toInt()}",color=Muted,fontSize=14.sp)};IconButton(onClick={delete(m)}){Icon(Icons.Default.DeleteOutline,null,tint=Muted)}}}}
  }
 }
 if(show){var title by remember{mutableStateOf("")};var meal by remember{mutableStateOf("Breakfast")};var grams by remember{mutableStateOf("100")};var kcalText by remember{mutableStateOf("")};var p by remember{mutableStateOf("")};var f by remember{mutableStateOf("")};var c by remember{mutableStateOf("")}
  AlertDialog(onDismissRequest={show=false},title={Text("Add meal")},text={Column(Modifier.verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(6.dp)){OutlinedTextField(title,{title=it},label={Text("Product or dish")});Row(horizontalArrangement=Arrangement.spacedBy(4.dp)){listOf("Breakfast","Lunch","Dinner","Snack").forEach{FilterChip(meal==it,{meal=it},label={Text(it)})}};listOf("Amount, g" to grams,"Calories" to kcalText,"Protein, g" to p,"Fat, g" to f,"Carbs, g" to c).forEach{(label,value)->OutlinedTextField(value,{v->when(label){"Amount, g"->grams=v;"Calories"->kcalText=v;"Protein, g"->p=v;"Fat, g"->f=v;else->c=v}},label={Text(label)},keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Decimal),singleLine=true)} }},confirmButton={TextButton(onClick={if(title.isNotBlank()){add(NutritionEntry(dayKey=day,mealType=meal,title=title,amountGrams=grams.toDoubleOrNull()?:100.0,calories=kcalText.toDoubleOrNull()?:0.0,protein=p.toDoubleOrNull()?:0.0,fat=f.toDoubleOrNull()?:0.0,carbs=c.toDoubleOrNull()?:0.0));show=false}}){Text("Save")}},dismissButton={TextButton(onClick={show=false}){Text("Cancel")}})
 }
}
@Composable private fun WorkoutContent(items:List<WorkoutEntry>,day:String,add:(WorkoutEntry,List<WorkoutExercise>)->Unit,delete:(WorkoutEntry)->Unit){
 var show by remember{mutableStateOf(false)}
 Column(Modifier.fillMaxSize()){Row(Modifier.fillMaxWidth().padding(horizontal=18.dp),verticalAlignment=Alignment.CenterVertically){Text("Today's workouts",Modifier.weight(1f),color=Ink,fontSize=20.sp);Button(onClick={show=true}){Icon(Icons.Default.Add,null);Text(" Add")}}
  LazyColumn{if(items.isEmpty())item{Empty("No workouts yet","Log a quick session or add a detailed workout.")};items(items,key={it.id}){w->Panel{Row(verticalAlignment=Alignment.CenterVertically){Column(Modifier.weight(1f)){Text(w.title,color=Ink,fontSize=19.sp);Text("${w.workoutType} · ${w.durationMinutes} min · ${w.caloriesBurned} kcal",color=Muted,fontSize=14.sp);if(w.notes.isNotBlank())Text(w.notes,color=Muted,fontSize=14.sp)};IconButton(onClick={delete(w)}){Icon(Icons.Default.DeleteOutline,null,tint=Muted)}}}}}
 }
 if(show){var title by remember{mutableStateOf("")};var type by remember{mutableStateOf("Strength")};var duration by remember{mutableStateOf("")};var calories by remember{mutableStateOf("")};var notes by remember{mutableStateOf("")};var detailed by remember{mutableStateOf(false)};var exercise by remember{mutableStateOf("")};var sets by remember{mutableStateOf("3")};var reps by remember{mutableStateOf("10")};var weight by remember{mutableStateOf("")}
  AlertDialog(onDismissRequest={show=false},title={Text("Log workout")},text={Column(Modifier.verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(6.dp)){OutlinedTextField(title,{title=it},label={Text("Workout name")});Row(horizontalArrangement=Arrangement.spacedBy(5.dp)){listOf("Strength","Cardio","Yoga","Other").forEach{FilterChip(type==it,{type=it},label={Text(it)})}};OutlinedTextField(duration,{duration=it},label={Text("Duration, min")},keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Number));OutlinedTextField(calories,{calories=it},label={Text("Calories burned (optional)")},keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Number));OutlinedTextField(notes,{notes=it},label={Text("Notes")});Row(verticalAlignment=Alignment.CenterVertically){Checkbox(detailed,{detailed=it});Text("Detailed mode",color=Ink)};if(detailed){OutlinedTextField(exercise,{exercise=it},label={Text("Exercise")});OutlinedTextField(sets,{sets=it},label={Text("Sets")},keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Number));OutlinedTextField(reps,{reps=it},label={Text("Reps")},keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Number));OutlinedTextField(weight,{weight=it},label={Text("Weight, kg")},keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Decimal))}}},confirmButton={TextButton(onClick={if(title.isNotBlank()){val ex=if(detailed&&exercise.isNotBlank())listOf(WorkoutExercise(workoutId=0,name=exercise,sets=sets.toIntOrNull()?:0,reps=reps.toIntOrNull()?:0,weightKg=weight.toDoubleOrNull()?:0.0)) else emptyList();add(WorkoutEntry(dayKey=day,title=title,workoutType=type,mode=if(detailed)"detailed" else "quick",durationMinutes=duration.toIntOrNull()?:0,caloriesBurned=calories.toIntOrNull()?:0,notes=notes),ex);show=false}}){Text("Save workout")}},dismissButton={TextButton(onClick={show=false}){Text("Cancel")}})
 }
}
@Composable private fun DiaryScreen(day:String,entries:List<DiaryEntry>,save:(DiaryEntry)->Unit){
 val existing=entries.firstOrNull{it.dayKey==day}
 var title by remember(day,existing?.id){mutableStateOf(existing?.title?:"")}
 var body by remember(day,existing?.id){mutableStateOf(existing?.body?:"")}
 var mood by remember(day,existing?.id){mutableStateOf(existing?.mood?:"")}
 Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())){Header("DAILY JOURNAL","Diary","A little space to remember your day.")
  Panel{Text(day,color=Muted,fontSize=15.sp);OutlinedTextField(title,{title=it},modifier=Modifier.fillMaxWidth(),label={Text("Title")});Text("How are you feeling?",color=Ink,fontSize=17.sp);Row(horizontalArrangement=Arrangement.spacedBy(5.dp)){listOf("😊","🙂","😐","😔","😍").forEach{FilterChip(mood==it,{mood=it},label={Text(it,fontSize=18.sp)})}};OutlinedTextField(body,{body=it},modifier=Modifier.fillMaxWidth().heightIn(min=180.dp),label={Text("Write about your day…")});Button(onClick={save(DiaryEntry(id=existing?.id?:0,dayKey=day,title=title,body=body,mood=mood,createdAt=existing?.createdAt?:System.currentTimeMillis()))},modifier=Modifier.fillMaxWidth()){Text("Save diary entry")}}
  Panel{Text("Previous entries",color=Ink,fontSize=18.sp);entries.filter{it.dayKey!=day}.take(10).forEach{Text("${it.dayKey} · ${it.title.ifBlank{"Untitled"}} ${it.mood}",color=Muted,fontSize=15.sp)}}
 }
}
@Composable private fun CalendarScreen(habits:List<Habit>,logs:List<HabitLog>,tasks:List<TrackerTask>,commitments:List<Commitment>,nutrition:List<NutritionEntry>,workouts:List<WorkoutEntry>,diary:List<DiaryEntry>,steps:List<StepEntry>){
 val days=(0..13).map{offset->Calendar.getInstance().apply{add(Calendar.DAY_OF_YEAR,-offset)}.let{SimpleDateFormat("yyyy-MM-dd",Locale.US).format(it.time)}}
 Column(Modifier.fillMaxSize()){Header("YOUR HISTORY","Calendar","A combined look at recent activity.")
  LazyColumn{items(days){key->Panel{Text(key,color=Ink,fontSize=18.sp,fontWeight=FontWeight.Bold);val taskCount=tasks.count{it.dueAt?.let{due->SimpleDateFormat("yyyy-MM-dd",Locale.US).format(Date(due))==key}==true};val food=nutrition.filter{it.dayKey==key};val sport=workouts.filter{it.dayKey==key};val step=steps.firstOrNull{it.dayKey==key};val note=diary.firstOrNull{it.dayKey==key};Text("Steps: ${step?.count?.toString()?: "—"}  ·  Meals: ${food.size}  ·  Workouts: ${sport.size}",color=Muted,fontSize=14.sp);if(taskCount>0)Text("Tasks due: $taskCount",color=Muted,fontSize=14.sp);if(note!=null)Text("Diary: ${note.title.ifBlank{"Entry"}} ${note.mood}",color=Muted,fontSize=14.sp);food.forEach{Text("• ${it.mealType}: ${it.title} · ${it.calories.toInt()} kcal",color=Muted,fontSize=13.sp)};sport.forEach{Text("• ${it.title} · ${it.durationMinutes} min",color=Muted,fontSize=13.sp)}}}}
 }
}
