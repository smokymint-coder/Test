package com.personaltracker.data
import android.content.Context
import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Entity(tableName="habits")
data class Habit(@PrimaryKey(autoGenerate=true) val id:Long=0,val title:String,val target:Int=1,val period:String="Daily",val unit:String="times",val createdAt:Long=System.currentTimeMillis())
@Entity(tableName="habit_logs",indices=[Index(value=["habitId","dayKey"],unique=true)])
data class HabitLog(@PrimaryKey(autoGenerate=true) val id:Long=0,val habitId:Long,val dayKey:String,val count:Int=0)
@Entity(tableName="commitments")
data class Commitment(@PrimaryKey(autoGenerate=true) val id:Long=0,val title:String,val startedAt:Long=System.currentTimeMillis(),val note:String="",val isActive:Boolean=true)
@Entity(tableName="tasks")
data class TrackerTask(@PrimaryKey(autoGenerate=true) val id:Long=0,val title:String,val dueAt:Long?=null,val priority:String="Normal",val isDone:Boolean=false,val createdAt:Long=System.currentTimeMillis())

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
}
@Database(entities=[Habit::class,HabitLog::class,Commitment::class,TrackerTask::class],version=1,exportSchema=false)
abstract class TrackerDatabase:RoomDatabase(){
 abstract fun dao():TrackerDao
 companion object {
  @Volatile private var instance:TrackerDatabase?=null
  fun get(context:Context):TrackerDatabase=instance?: synchronized(this){instance?:Room.databaseBuilder(context.applicationContext,TrackerDatabase::class.java,"personal-tracker.db").build().also{instance=it}}
 }
}
