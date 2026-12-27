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
data class Commitment(@PrimaryKey(autoGenerate=true) val id:Long=0,val title:String,val startedAt:Long=System.currentTimeMillis(),val note:String="",val isActive:Boolean=true,val pausedAt:Long?=null,val pausedDurationMs:Long=0L)
@Entity(tableName="tasks")
data class TrackerTask(@PrimaryKey(autoGenerate=true) val id:Long=0,val title:String,val dueAt:Long?=null,val priority:String="Normal",val isDone:Boolean=false,val createdAt:Long=System.currentTimeMillis())
@Entity(tableName="notes")
data class TrackerNote(@PrimaryKey(autoGenerate=true) val id:Long=0,val title:String,val createdAt:Long=System.currentTimeMillis())
@Entity(tableName="checklist_items",foreignKeys=[ForeignKey(entity=TrackerNote::class,parentColumns=["id"],childColumns=["noteId"],onDelete=ForeignKey.CASCADE)],indices=[Index("noteId")])
data class ChecklistItem(@PrimaryKey(autoGenerate=true) val id:Long=0,val noteId:Long,val text:String,val isChecked:Boolean=false,val createdAt:Long=System.currentTimeMillis())

@Entity(tableName="step_entries",indices=[Index(value=["dayKey"],unique=true)])
data class StepEntry(@PrimaryKey(autoGenerate=true) val id:Long=0,val dayKey:String,val count:Int=0,val goal:Int=8000,val updatedAt:Long=System.currentTimeMillis())

@Entity(tableName="nutrition_entries",indices=[Index("dayKey")])
data class NutritionEntry(@PrimaryKey(autoGenerate=true) val id:Long=0,val dayKey:String,val mealType:String,val title:String,val amountGrams:Double=100.0,val calories:Double=0.0,val protein:Double=0.0,val fat:Double=0.0,val carbs:Double=0.0,val createdAt:Long=System.currentTimeMillis())
@Entity(tableName="food_products",indices=[Index("barcode"),Index("name")])
data class FoodProduct(@PrimaryKey(autoGenerate=true) val id:Long=0,val barcode:String="",val name:String,val brand:String="",val caloriesPer100:Double,val proteinPer100:Double,val fatPer100:Double,val carbsPer100:Double,val source:String,val updatedAt:Long=System.currentTimeMillis())
@Entity(tableName="nutrition_goals")
data class NutritionGoal(@PrimaryKey val id:Int=1,val calories:Double=2000.0,val protein:Double=120.0,val fat:Double=70.0,val carbs:Double=220.0)

@Entity(tableName="workout_entries",indices=[Index("dayKey")])
data class WorkoutEntry(@PrimaryKey(autoGenerate=true) val id:Long=0,val dayKey:String,val title:String,val workoutType:String,val mode:String="quick",val durationMinutes:Int=0,val caloriesBurned:Int=0,val notes:String="",val createdAt:Long=System.currentTimeMillis())
@Entity(tableName="workout_exercises",foreignKeys=[ForeignKey(entity=WorkoutEntry::class,parentColumns=["id"],childColumns=["workoutId"],onDelete=ForeignKey.CASCADE)],indices=[Index("workoutId")])
data class WorkoutExercise(@PrimaryKey(autoGenerate=true) val id:Long=0,val workoutId:Long,val name:String,val sets:Int=0,val reps:Int=0,val weightKg:Double=0.0,val distanceKm:Double=0.0,val cardioMinutes:Int=0,val sortOrder:Int=0)
@Entity(tableName="diary_entries",indices=[Index(value=["dayKey"],unique=true)])
data class DiaryEntry(@PrimaryKey(autoGenerate=true) val id:Long=0,val dayKey:String,val title:String="",val body:String="",val mood:String="",val createdAt:Long=System.currentTimeMillis(),val updatedAt:Long=System.currentTimeMillis())
@Entity(tableName="media_attachments",indices=[Index(value=["ownerType","ownerId"])])
data class MediaAttachment(@PrimaryKey(autoGenerate=true) val id:Long=0,val ownerType:String,val ownerId:Long,val uri:String,val createdAt:Long=System.currentTimeMillis())

@Dao interface TrackerDao {
 @Query("SELECT * FROM habits ORDER BY createdAt DESC") fun observeHabits():Flow<List<Habit>>
 @Insert suspend fun addHabit(item:Habit)
 @Update suspend fun updateHabit(item:Habit)
 @Delete suspend fun deleteHabit(item:Habit)
 @Query("SELECT * FROM habit_logs WHERE dayKey=:day") fun observeLogs(day:String):Flow<List<HabitLog>>
 @Query("SELECT * FROM habit_logs ORDER BY dayKey DESC") fun observeAllLogs():Flow<List<HabitLog>>
 @Query("SELECT * FROM habit_logs WHERE habitId=:id AND dayKey=:day LIMIT 1") suspend fun getLog(id:Long,day:String):HabitLog?
 @Insert(onConflict=OnConflictStrategy.REPLACE) suspend fun saveLog(item:HabitLog)
 @Query("SELECT * FROM commitments ORDER BY isActive DESC,startedAt DESC") fun observeCommitments():Flow<List<Commitment>>
 @Insert suspend fun addCommitment(item:Commitment)
 @Query("UPDATE commitments SET isActive=0,pausedAt=:at WHERE id=:id") suspend fun pauseCommitment(id:Long,at:Long)
 @Query("UPDATE commitments SET isActive=1,pausedDurationMs=pausedDurationMs+CASE WHEN pausedAt IS NULL THEN 0 ELSE :at-pausedAt END,pausedAt=NULL WHERE id=:id") suspend fun resumeCommitment(id:Long,at:Long)
 @Delete suspend fun deleteCommitment(item:Commitment)
 @Query("SELECT * FROM tasks ORDER BY isDone ASC,dueAt IS NULL,dueAt ASC,createdAt DESC") fun observeTasks():Flow<List<TrackerTask>>
 @Insert suspend fun addTask(item:TrackerTask):Long
 @Update suspend fun updateTask(item:TrackerTask)
 @Query("UPDATE tasks SET isDone=:done WHERE id=:id") suspend fun setTaskDone(id:Long,done:Boolean)
 @Delete suspend fun deleteTask(item:TrackerTask)
 @Query("SELECT * FROM notes ORDER BY createdAt DESC") fun observeNotes():Flow<List<TrackerNote>>
 @Insert suspend fun addNote(item:TrackerNote)
 @Delete suspend fun deleteNote(item:TrackerNote)
 @Query("SELECT * FROM checklist_items WHERE noteId=:noteId ORDER BY createdAt ASC") fun observeChecklistItems(noteId:Long):Flow<List<ChecklistItem>>
 @Insert suspend fun addChecklistItem(item:ChecklistItem)
 @Query("UPDATE checklist_items SET isChecked=:checked WHERE id=:id") suspend fun setChecklistItemChecked(id:Long,checked:Boolean)
 @Delete suspend fun deleteChecklistItem(item:ChecklistItem)

 @Query("SELECT * FROM step_entries WHERE dayKey=:day LIMIT 1") fun observeSteps(day:String):Flow<StepEntry?>
 @Insert(onConflict=OnConflictStrategy.REPLACE) suspend fun saveSteps(item:StepEntry)
 @Query("SELECT * FROM step_entries ORDER BY dayKey DESC") fun observeAllSteps():Flow<List<StepEntry>>
 @Query("SELECT * FROM nutrition_entries WHERE dayKey=:day ORDER BY createdAt DESC") fun observeNutrition(day:String):Flow<List<NutritionEntry>>
 @Query("SELECT * FROM nutrition_entries ORDER BY dayKey DESC,createdAt DESC") fun observeAllNutrition():Flow<List<NutritionEntry>>
 @Insert suspend fun addNutritionEntry(item:NutritionEntry)
 @Update suspend fun updateNutritionEntry(item:NutritionEntry)
 @Delete suspend fun deleteNutritionEntry(item:NutritionEntry)
 @Query("SELECT * FROM food_products WHERE name LIKE :query OR brand LIKE :query ORDER BY updatedAt DESC LIMIT 30") suspend fun searchFoodProducts(query:String):List<FoodProduct>
 @Query("SELECT * FROM food_products WHERE barcode=:barcode LIMIT 1") suspend fun getFoodByBarcode(barcode:String):FoodProduct?
 @Insert(onConflict=OnConflictStrategy.REPLACE) suspend fun upsertFoodProduct(item:FoodProduct)
 @Query("SELECT * FROM nutrition_goals WHERE id=1 LIMIT 1") fun observeNutritionGoal():Flow<NutritionGoal?>
 @Insert(onConflict=OnConflictStrategy.REPLACE) suspend fun saveNutritionGoal(item:NutritionGoal)
 @Query("SELECT * FROM workout_entries ORDER BY dayKey DESC,createdAt DESC") fun observeWorkouts():Flow<List<WorkoutEntry>>
 @Query("SELECT * FROM workout_entries WHERE dayKey=:day ORDER BY createdAt DESC") fun observeWorkouts(day:String):Flow<List<WorkoutEntry>>
 @Insert suspend fun addWorkout(item:WorkoutEntry):Long
 @Update suspend fun updateWorkout(item:WorkoutEntry)
 @Delete suspend fun deleteWorkout(item:WorkoutEntry)
 @Query("SELECT * FROM workout_exercises WHERE workoutId=:workoutId ORDER BY sortOrder,id") fun observeExercises(workoutId:Long):Flow<List<WorkoutExercise>>
 @Insert suspend fun addWorkoutExercise(item:WorkoutExercise)
 @Delete suspend fun deleteWorkoutExercise(item:WorkoutExercise)
 @Query("SELECT * FROM diary_entries WHERE dayKey=:day LIMIT 1") fun observeDiaryDay(day:String):Flow<DiaryEntry?>
 @Query("SELECT * FROM diary_entries ORDER BY dayKey DESC") fun observeDiary():Flow<List<DiaryEntry>>
 @Insert(onConflict=OnConflictStrategy.REPLACE) suspend fun saveDiaryEntry(item:DiaryEntry):Long
 @Query("SELECT media_attachments.* FROM media_attachments INNER JOIN diary_entries ON media_attachments.ownerId=diary_entries.id WHERE media_attachments.ownerType='diary' AND diary_entries.dayKey=:day ORDER BY media_attachments.createdAt") fun observeDiaryAttachments(day:String):Flow<List<MediaAttachment>>
 @Query("SELECT media_attachments.* FROM media_attachments LEFT JOIN diary_entries ON media_attachments.ownerType='diary' AND media_attachments.ownerId=diary_entries.id LEFT JOIN workout_entries ON media_attachments.ownerType='workout' AND media_attachments.ownerId=workout_entries.id WHERE (media_attachments.ownerType='diary' AND diary_entries.dayKey=:day) OR (media_attachments.ownerType='workout' AND workout_entries.dayKey=:day) ORDER BY media_attachments.createdAt") fun observeDayAttachments(day:String):Flow<List<MediaAttachment>>
 @Query("SELECT * FROM media_attachments WHERE ownerType=:type AND ownerId=:ownerId ORDER BY createdAt") fun observeAttachments(type:String,ownerId:Long):Flow<List<MediaAttachment>>
 @Insert suspend fun addAttachment(item:MediaAttachment)
 @Delete suspend fun deleteAttachment(item:MediaAttachment)
 @Query("DELETE FROM media_attachments WHERE ownerType=:type AND ownerId=:ownerId") suspend fun deleteAttachmentsForOwner(type:String,ownerId:Long)
}

@Database(entities=[Habit::class,HabitLog::class,Commitment::class,TrackerTask::class,TrackerNote::class,ChecklistItem::class,StepEntry::class,NutritionEntry::class,WorkoutEntry::class,WorkoutExercise::class,DiaryEntry::class,MediaAttachment::class,FoodProduct::class,NutritionGoal::class],version=6,exportSchema=false)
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
  private val MIGRATION_2_3=object:Migration(2,3){
   override fun migrate(db:SupportSQLiteDatabase){
    db.execSQL("CREATE TABLE IF NOT EXISTS nutrition_entries (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, dayKey TEXT NOT NULL, mealType TEXT NOT NULL, title TEXT NOT NULL, amountGrams REAL NOT NULL, calories REAL NOT NULL, protein REAL NOT NULL, fat REAL NOT NULL, carbs REAL NOT NULL, createdAt INTEGER NOT NULL)")
    db.execSQL("CREATE INDEX IF NOT EXISTS index_nutrition_entries_dayKey ON nutrition_entries(dayKey)")
    db.execSQL("CREATE TABLE IF NOT EXISTS workout_entries (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, dayKey TEXT NOT NULL, title TEXT NOT NULL, workoutType TEXT NOT NULL, mode TEXT NOT NULL, durationMinutes INTEGER NOT NULL, caloriesBurned INTEGER NOT NULL, notes TEXT NOT NULL, createdAt INTEGER NOT NULL)")
    db.execSQL("CREATE INDEX IF NOT EXISTS index_workout_entries_dayKey ON workout_entries(dayKey)")
    db.execSQL("CREATE TABLE IF NOT EXISTS workout_exercises (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, workoutId INTEGER NOT NULL, name TEXT NOT NULL, sets INTEGER NOT NULL, reps INTEGER NOT NULL, weightKg REAL NOT NULL, distanceKm REAL NOT NULL, cardioMinutes INTEGER NOT NULL, sortOrder INTEGER NOT NULL, FOREIGN KEY(workoutId) REFERENCES workout_entries(id) ON UPDATE NO ACTION ON DELETE CASCADE)")
    db.execSQL("CREATE INDEX IF NOT EXISTS index_workout_exercises_workoutId ON workout_exercises(workoutId)")
    db.execSQL("CREATE TABLE IF NOT EXISTS diary_entries (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, dayKey TEXT NOT NULL, title TEXT NOT NULL, body TEXT NOT NULL, mood TEXT NOT NULL, createdAt INTEGER NOT NULL, updatedAt INTEGER NOT NULL)")
    db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_diary_entries_dayKey ON diary_entries(dayKey)")
    db.execSQL("CREATE TABLE IF NOT EXISTS media_attachments (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, ownerType TEXT NOT NULL, ownerId INTEGER NOT NULL, uri TEXT NOT NULL, createdAt INTEGER NOT NULL)")
    db.execSQL("CREATE INDEX IF NOT EXISTS index_media_attachments_ownerType_ownerId ON media_attachments(ownerType,ownerId)")
   }
  }
  private val MIGRATION_3_4=object:Migration(3,4){
   override fun migrate(db:SupportSQLiteDatabase){
    db.execSQL("CREATE TABLE IF NOT EXISTS step_entries (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, dayKey TEXT NOT NULL, count INTEGER NOT NULL, goal INTEGER NOT NULL, updatedAt INTEGER NOT NULL)")
    db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_step_entries_dayKey ON step_entries(dayKey)")
   }
  }
  private val MIGRATION_4_5=object:Migration(4,5){
   override fun migrate(db:SupportSQLiteDatabase){
    db.execSQL("CREATE TABLE IF NOT EXISTS food_products (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, barcode TEXT NOT NULL, name TEXT NOT NULL, brand TEXT NOT NULL, caloriesPer100 REAL NOT NULL, proteinPer100 REAL NOT NULL, fatPer100 REAL NOT NULL, carbsPer100 REAL NOT NULL, source TEXT NOT NULL, updatedAt INTEGER NOT NULL)")
    db.execSQL("CREATE INDEX IF NOT EXISTS index_food_products_barcode ON food_products(barcode)")
    db.execSQL("CREATE INDEX IF NOT EXISTS index_food_products_name ON food_products(name)")
    db.execSQL("CREATE TABLE IF NOT EXISTS nutrition_goals (id INTEGER NOT NULL PRIMARY KEY, calories REAL NOT NULL, protein REAL NOT NULL, fat REAL NOT NULL, carbs REAL NOT NULL)")
   }
  }
  private val MIGRATION_5_6=object:Migration(5,6){
   override fun migrate(db:SupportSQLiteDatabase){
    db.execSQL("ALTER TABLE commitments ADD COLUMN pausedAt INTEGER")
    db.execSQL("ALTER TABLE commitments ADD COLUMN pausedDurationMs INTEGER NOT NULL DEFAULT 0")
   }
  }
  @Volatile private var instance:TrackerDatabase?=null
  fun closeForRestore(){synchronized(this){instance?.close();instance=null}}
  fun get(context:Context):TrackerDatabase=instance?: synchronized(this){instance?:Room.databaseBuilder(context.applicationContext,TrackerDatabase::class.java,"personal-tracker.db").addMigrations(MIGRATION_1_2,MIGRATION_2_3,MIGRATION_3_4,MIGRATION_4_5,MIGRATION_5_6).build().also{instance=it}}
 }
}
