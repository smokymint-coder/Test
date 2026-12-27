package com.personaltracker.data
import android.content.Context
import androidx.room.*
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName="habits")
data class Habit(@PrimaryKey(autoGenerate=true) val id:Long=0,val title:String,val target:Int=1,val period:String="Daily",val unit:String="times",val createdAt:Long=System.currentTimeMillis())
@Entity(tableName="habit_logs",indices=[Index(value=["habitId","dayKey"],unique=true)])
data class HabitLog(@PrimaryKey(autoGenerate=true) val id:Long=0,val habitId:Long,val dayKey:String,val count:Int=0)
@Entity(tableName="commitments")
data class Commitment(@PrimaryKey(autoGenerate=true) val id:Long=0,val title:String,val startedAt:Long=System.currentTimeMillis(),val note:String="",val isActive:Boolean=true)
@Entity(tableName="tasks")
data class TrackerTask(@PrimaryKey(autoGenerate=true) val id:Long=0,val title:String,val dueAt:Long?=null,val priority:String="Normal",val isDone:Boolean=false,val createdAt:Long=System.currentTimeMillis())

@Entity(tableName="notes")
data class TrackerNote(@PrimaryKey(autoGenerate=true) val id:Long=0,val title:String,val createdAt:Long=System.currentTimeMillis())
@Entity(tableName="checklist_items",foreignKeys=[ForeignKey(entity=TrackerNote::class,parentColumns=["id"],childColumns=["noteId"],onDelete=ForeignKey.CASCADE)],indices=[Index("noteId")])
data class ChecklistItem(@PrimaryKey(autoGenerate=true) val id:Long=0,val noteId:Long,val text:String,val isChecked:Boolean=false,val createdAt:Long=System.currentTimeMillis())

@Dao interface TrackerDao {
 @Query("SELECT * FROM habits ORDER BY createdAt DESC") fun observeHabits():Flow<List<Habit>>
 @Insert suspend fun addHabit(item:Habit)
 @Delete suspend fun deleteHabit(item:Habit)
 @Query("SELECT * FROM habit_logs WHERE dayKey=:day") fun observeLogs(day:String):Flow<List<HabitLog>>
 @Query("SELECT * FROM habit_logs WHERE habitId=:id AND dayKey=:day LIMIT 1") suspend fun getLog(id:Long,day:String):HabitLog?
 @Insert(onConflict=OnConflictStrategy.REPLACE) suspend fun saveLog(item:HabitLog)
 @Query("SELECT * FROM commitments ORDER BY isActive DESC,startedAt DESC") fun observeCommitments():Flow<List<Commitment>>
 @Insert suspend fun addCommitment(item:Commitment)
 @Query("UPDATE commitments SET isActive=:active WHERE id=:id") suspend fun setCommitmentActive(id:Long,active:Boolean)
 @Delete suspend fun deleteCommitment(item:Commitment)
 @Query("SELECT * FROM tasks ORDER BY isDone ASC,dueAt IS NULL,dueAt ASC,createdAt DESC") fun observeTasks():Flow<List<TrackerTask>>
 @Insert suspend fun addTask(item:TrackerTask)
 @Query("UPDATE tasks SET isDone=:done WHERE id=:id") suspend fun setTaskDone(id:Long,done:Boolean)
 @Delete suspend fun deleteTask(item:TrackerTask)
 @Query("SELECT * FROM notes ORDER BY createdAt DESC") fun observeNotes():Flow<List<TrackerNote>>
 @Insert suspend fun addNote(item:TrackerNote)
 @Delete suspend fun deleteNote(item:TrackerNote)
 @Query("SELECT * FROM checklist_items WHERE noteId=:noteId ORDER BY createdAt ASC") fun observeChecklistItems(noteId:Long):Flow<List<ChecklistItem>>
 @Insert suspend fun addChecklistItem(item:ChecklistItem)
 @Query("UPDATE checklist_items SET isChecked=:checked WHERE id=:id") suspend fun setChecklistItemChecked(id:Long,checked:Boolean)
 @Delete suspend fun deleteChecklistItem(item:ChecklistItem)
}
@Database(entities=[Habit::class,HabitLog::class,Commitment::class,TrackerTask::class,TrackerNote::class,ChecklistItem::class],version=2,exportSchema=false)
abstract class TrackerDatabase:RoomDatabase(){
 abstract fun dao():TrackerDao
 companion object {
  private val MIGRATION_1_2=object:Migration(1,2){
   override fun migrate(db:SupportSQLiteDatabase){
    db.execSQL("CREATE TABLE IF NOT EXISTS notes (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, title TEXT NOT NULL, createdAt INTEGER NOT NULL)")
    db.execSQL("CREATE TABLE IF NOT EXISTS checklist_items (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, noteId INTEGER NOT NULL, text TEXT NOT NULL, isChecked INTEGER NOT NULL, createdAt INTEGER NOT NULL, FOREIGN KEY(noteId) REFERENCES notes(id) ON UPDATE NO ACTION ON DELETE CASCADE)")
    db.execSQL("CREATE INDEX IF NOT EXISTS index_checklist_items_noteId ON checklist_items(noteId)")
   }
  }
  @Volatile private var instance:TrackerDatabase?=null
  fun get(context:Context):TrackerDatabase=instance?: synchronized(this){instance?:Room.databaseBuilder(context.applicationContext,TrackerDatabase::class.java,"personal-tracker.db").addMigrations(MIGRATION_1_2).build().also{instance=it}}
 }
}
