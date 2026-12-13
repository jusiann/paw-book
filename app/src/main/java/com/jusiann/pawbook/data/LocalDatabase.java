package com.jusiann.pawbook.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import com.jusiann.pawbook.model.Event;
import com.jusiann.pawbook.model.Memory;
import com.jusiann.pawbook.model.EventType;
import com.jusiann.pawbook.model.Pet;
import com.jusiann.pawbook.model.RepeatType;
import com.jusiann.pawbook.model.DailyTask;
import com.jusiann.pawbook.model.Task;
import com.jusiann.pawbook.model.Species;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class LocalDatabase extends SQLiteOpenHelper {
    private static final String DB_NAME = "pawbook.db";
    private static final int DB_VERSION = 7;

    private static final String TABLE_PETS = "pets";
    private static final String TABLE_EVENTS = "events";
    private static final String TABLE_TASKS = "tasks";
    private static final String TABLE_TASK_LOGS = "task_logs";
    private static final String TABLE_MEMORIES = "memories";

    private static final String COL_ID = "id";
    private static final String COL_NOTE = "note";
    private static final String COL_NAME = "name";
    private static final String COL_SPECIES = "species";
    private static final String COL_BREED = "breed";
    private static final String COL_BIRTH_DATE = "birth_date";
    private static final String COL_WEIGHT = "weight";
    private static final String COL_PET_ID = "pet_id";
    private static final String COL_TYPE = "type";
    private static final String COL_TITLE = "title";
    private static final String COL_DATE_TIME = "date_time";
    private static final String COL_DONE = "done";
    private static final String COL_REPEAT_TYPE = "repeat_type";
    private static final String COL_CREATED_AT = "created_at";
    private static final String COL_ACTIVE = "active";
    private static final String COL_HOUR = "hour";
    private static final String COL_MINUTE = "minute";
    private static final String COL_TASK_ID = "task_id";
    private static final String COL_DATE = "date";
    private static final String COL_CREATED_ON = "created_on";
    private static final String OLD_TASK_DATE = "2000-01-01";
    private static final String COL_PHOTO_PATH = "photo_path";

    private static LocalDatabase instance;

    public static synchronized LocalDatabase getInstance(Context context) {
        if (instance == null)
            instance = new LocalDatabase(context.getApplicationContext());
        return instance;
    }

    private LocalDatabase(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        createCopyTables(db);
        createLocalTables(db);
    }

    private void createCopyTables(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE " + TABLE_PETS + " ("
                + COL_ID + " INTEGER PRIMARY KEY, "
                + COL_NAME + " TEXT NOT NULL, "
                + COL_SPECIES + " TEXT NOT NULL, "
                + COL_BREED + " TEXT, "
                + COL_BIRTH_DATE + " TEXT NOT NULL, "
                + COL_WEIGHT + " REAL NOT NULL, "
                + COL_NOTE + " TEXT)");
        db.execSQL("CREATE TABLE " + TABLE_EVENTS + " ("
                + COL_ID + " INTEGER PRIMARY KEY, "
                + COL_PET_ID + " INTEGER NOT NULL, "
                + COL_TYPE + " TEXT NOT NULL, "
                + COL_TITLE + " TEXT NOT NULL, "
                + COL_DATE_TIME + " INTEGER NOT NULL, "
                + COL_NOTE + " TEXT, "
                + COL_DONE + " INTEGER NOT NULL, "
                + COL_REPEAT_TYPE + " TEXT NOT NULL, "
                + COL_CREATED_AT + " INTEGER NOT NULL)");
    }

    private void createLocalTables(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE IF NOT EXISTS " + TABLE_TASKS + " ("
                + COL_ID + " INTEGER PRIMARY KEY, "
                + COL_ACTIVE + " INTEGER NOT NULL, "
                + COL_HOUR + " INTEGER NOT NULL, "
                + COL_MINUTE + " INTEGER NOT NULL, "
                + COL_CREATED_ON + " TEXT NOT NULL DEFAULT '" + OLD_TASK_DATE + "')");
        db.execSQL("CREATE TABLE IF NOT EXISTS " + TABLE_TASK_LOGS + " ("
                + COL_TASK_ID + " INTEGER NOT NULL, "
                + COL_DATE + " TEXT NOT NULL, "
                + "PRIMARY KEY (" + COL_TASK_ID + ", " + COL_DATE + "))");
        db.execSQL("CREATE TABLE IF NOT EXISTS " + TABLE_MEMORIES + " ("
                + COL_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COL_PET_ID + " INTEGER NOT NULL, "
                + COL_PHOTO_PATH + " TEXT NOT NULL, "
                + COL_NOTE + " TEXT NOT NULL, "
                + COL_DATE + " TEXT NOT NULL)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_PETS);
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_EVENTS);
        if (oldVersion < 6) {
            db.execSQL("DROP TABLE IF EXISTS " + TABLE_TASKS);
            db.execSQL("DROP TABLE IF EXISTS " + TABLE_TASK_LOGS);
        }
        if (oldVersion == 6) {
            db.execSQL("ALTER TABLE " + TABLE_TASKS + " ADD COLUMN " + COL_HOUR + " INTEGER NOT NULL DEFAULT 0");
            db.execSQL("ALTER TABLE " + TABLE_TASKS + " ADD COLUMN " + COL_MINUTE + " INTEGER NOT NULL DEFAULT 0");
            for (DailyTask kind : DailyTask.values())
                db.execSQL("UPDATE " + TABLE_TASKS + " SET " + COL_HOUR + " = " + kind.getHour() + ", " + COL_MINUTE
                        + " = " + kind.getMinute() + " WHERE " + COL_ID + " = " + kind.getId());
        }
        createCopyTables(db);
        createLocalTables(db);
    }

    // PETS
    public List<Pet> getPets() {
        List<Pet> pets = new ArrayList<>();
        try (Cursor cursor = getReadableDatabase().query(TABLE_PETS, null, null, null, null, null, COL_ID + " ASC")) {
            while (cursor.moveToNext())
                pets.add(readPet(cursor));
        }
        return pets;
    }

    public Pet getPet(long id) {
        String[] args = {String.valueOf(id)};
        try (Cursor cursor = getReadableDatabase().query(TABLE_PETS, null, COL_ID + " = ?", args, null, null, null)) {
            return cursor.moveToFirst() ? readPet(cursor) : null;
        }
    }

    public void savePet(Pet pet) {
        getWritableDatabase().insertWithOnConflict(TABLE_PETS, null, toValues(pet), SQLiteDatabase.CONFLICT_REPLACE);
    }

    public void deletePet(long id) {
        String[] args = {String.valueOf(id)};
        SQLiteDatabase db = getWritableDatabase();
        db.delete(TABLE_EVENTS, COL_PET_ID + " = ?", args);
        db.delete(TABLE_MEMORIES, COL_PET_ID + " = ?", args);
        db.delete(TABLE_PETS, COL_ID + " = ?", args);
    }

    public void replacePets(List<Pet> pets) {
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            db.delete(TABLE_PETS, null, null);
            for (Pet pet : pets)
                db.insert(TABLE_PETS, null, toValues(pet));
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    // EVENTS
    public List<Event> getEvents() {
        List<Event> events = new ArrayList<>();
        try (Cursor cursor = getReadableDatabase().query(TABLE_EVENTS, null, null, null, null, null, COL_DATE_TIME + " ASC")) {
            while (cursor.moveToNext())
                events.add(readEvent(cursor));
        }
        return events;
    }

    public Event getEvent(long id) {
        String[] args = {String.valueOf(id)};
        try (Cursor cursor = getReadableDatabase().query(TABLE_EVENTS, null, COL_ID + " = ?", args, null, null, null)) {
            return cursor.moveToFirst() ? readEvent(cursor) : null;
        }
    }

    public void saveEvent(Event event) {
        getWritableDatabase().insertWithOnConflict(TABLE_EVENTS, null, toValues(event), SQLiteDatabase.CONFLICT_REPLACE);
    }

    public void deleteEvent(long id) {
        getWritableDatabase().delete(TABLE_EVENTS, COL_ID + " = ?", new String[]{String.valueOf(id)});
    }

    public void replaceEvents(List<Event> events) {
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            db.delete(TABLE_EVENTS, null, null);
            for (Event event : events)
                db.insert(TABLE_EVENTS, null, toValues(event));
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    // TASKS
    private void ensureTasks() {
        SQLiteDatabase db = getWritableDatabase();
        try (Cursor cursor = db.rawQuery("SELECT COUNT(*) FROM " + TABLE_TASKS, null)) {
            if (cursor.moveToFirst() && cursor.getInt(0) == DailyTask.values().length)
                return;
        }
        for (DailyTask kind : DailyTask.values()) {
            ContentValues values = new ContentValues();
            values.put(COL_ID, kind.getId());
            values.put(COL_ACTIVE, kind.isActiveByDefault() ? 1 : 0);
            values.put(COL_HOUR, kind.getHour());
            values.put(COL_MINUTE, kind.getMinute());
            db.insertWithOnConflict(TABLE_TASKS, null, values, SQLiteDatabase.CONFLICT_IGNORE);
        }
    }

    public List<Task> getTasks(String date) {
        ensureTasks();
        List<Task> tasks = new ArrayList<>();
        String sql = "SELECT t.*, EXISTS (SELECT 1 FROM " + TABLE_TASK_LOGS + " l WHERE l." + COL_TASK_ID + " = t." + COL_ID
                + " AND l." + COL_DATE + " = ?) AS done_today FROM " + TABLE_TASKS + " t ORDER BY t." + COL_ID;
        try (Cursor cursor = getReadableDatabase().rawQuery(sql, new String[]{date})) {
            while (cursor.moveToNext())
                tasks.add(readTask(cursor));
        }
        return tasks;
    }

    public Task getTask(long id) {
        for (Task task : getTasks(LocalDate.now().toString()))
            if (task.getId() == id)
                return task;
        return null;
    }

    public void setTaskTime(long id, int hour, int minute) {
        ContentValues values = new ContentValues();
        values.put(COL_HOUR, hour);
        values.put(COL_MINUTE, minute);
        getWritableDatabase().update(TABLE_TASKS, values, COL_ID + " = ?", new String[]{String.valueOf(id)});
    }

    public void setTaskActive(long id, boolean active) {
        ContentValues values = new ContentValues();
        values.put(COL_ACTIVE, active ? 1 : 0);
        if (active)
            values.put(COL_CREATED_ON, LocalDate.now().toString());
        getWritableDatabase().update(TABLE_TASKS, values, COL_ID + " = ?", new String[]{String.valueOf(id)});
    }

    public void setTaskDone(long taskId, String date, boolean done) {
        if (done) {
            ContentValues values = new ContentValues();
            values.put(COL_TASK_ID, taskId);
            values.put(COL_DATE, date);
            getWritableDatabase().insertWithOnConflict(TABLE_TASK_LOGS, null, values, SQLiteDatabase.CONFLICT_IGNORE);
        } else {
            getWritableDatabase().delete(TABLE_TASK_LOGS, COL_TASK_ID + " = ? AND " + COL_DATE + " = ?",
                    new String[]{String.valueOf(taskId), date});
        }
    }

    public int countTasksOn(String date) {
        ensureTasks();
        String sql = "SELECT COUNT(*) FROM " + TABLE_TASKS + " WHERE " + COL_ACTIVE + " = 1 AND " + COL_CREATED_ON + " <= ?";
        try (Cursor cursor = getReadableDatabase().rawQuery(sql, new String[]{date})) {
            return cursor.moveToFirst() ? cursor.getInt(0) : 0;
        }
    }

    public int countTasksDone(String date) {
        String sql = "SELECT COUNT(*) FROM " + TABLE_TASK_LOGS + " l JOIN " + TABLE_TASKS + " t ON t." + COL_ID
                + " = l." + COL_TASK_ID + " WHERE t." + COL_ACTIVE + " = 1 AND t." + COL_CREATED_ON
                + " <= l." + COL_DATE + " AND l." + COL_DATE + " = ?";
        try (Cursor cursor = getReadableDatabase().rawQuery(sql, new String[]{date})) {
            return cursor.moveToFirst() ? cursor.getInt(0) : 0;
        }
    }

    public void clear() {
        SQLiteDatabase db = getWritableDatabase();
        db.delete(TABLE_PETS, null, null);
        db.delete(TABLE_EVENTS, null, null);
        db.delete(TABLE_TASKS, null, null);
        db.delete(TABLE_TASK_LOGS, null, null);
        db.delete(TABLE_MEMORIES, null, null);
    }

    // MEMORIES
    public List<Memory> getMemories(long petId) {
        List<Memory> memories = new ArrayList<>();
        try (Cursor cursor = getReadableDatabase().query(TABLE_MEMORIES, null, COL_PET_ID + " = ?",
                new String[]{String.valueOf(petId)}, null, null, COL_DATE + " DESC, " + COL_ID + " DESC")) {
            if (cursor.moveToFirst()) {
                do {
                    memories.add(readMemory(cursor));
                } while (cursor.moveToNext());
            }
        }
        return memories;
    }

    public boolean addMemory(Memory memory) {
        ContentValues values = new ContentValues();
        values.put(COL_PET_ID, memory.getPetId());
        values.put(COL_PHOTO_PATH, memory.getPhotoPath());
        values.put(COL_NOTE, memory.getNote());
        values.put(COL_DATE, memory.getDate());
        long result = getWritableDatabase().insert(TABLE_MEMORIES, null, values);
        return result != -1;
    }

    public void deleteMemory(long id) {
        getWritableDatabase().delete(TABLE_MEMORIES, COL_ID + " = ?", new String[]{String.valueOf(id)});
    }

    // MAPPING
    private static ContentValues toValues(Pet pet) {
        ContentValues values = new ContentValues();
        values.put(COL_ID, pet.getId());
        values.put(COL_NAME, pet.getName());
        values.put(COL_SPECIES, pet.getSpecies().name());
        values.put(COL_BREED, pet.getBreed());
        values.put(COL_BIRTH_DATE, pet.getBirthDate());
        values.put(COL_WEIGHT, pet.getWeight());
        values.put(COL_NOTE, pet.getNote());
        return values;
    }

    private static Pet readPet(Cursor cursor) {
        return new Pet(
                cursor.getLong(cursor.getColumnIndexOrThrow(COL_ID)),
                cursor.getString(cursor.getColumnIndexOrThrow(COL_NAME)),
                Species.fromCode(cursor.getString(cursor.getColumnIndexOrThrow(COL_SPECIES))),
                cursor.getString(cursor.getColumnIndexOrThrow(COL_BREED)),
                cursor.getString(cursor.getColumnIndexOrThrow(COL_BIRTH_DATE)),
                cursor.getDouble(cursor.getColumnIndexOrThrow(COL_WEIGHT)),
                cursor.getString(cursor.getColumnIndexOrThrow(COL_NOTE)));
    }

    private static ContentValues toValues(Event event) {
        ContentValues values = new ContentValues();
        values.put(COL_ID, event.getId());
        values.put(COL_PET_ID, event.getPetId());
        values.put(COL_TYPE, event.getType().name());
        values.put(COL_TITLE, event.getTitle());
        values.put(COL_DATE_TIME, event.getDateTime());
        values.put(COL_NOTE, event.getNote());
        values.put(COL_DONE, event.isDone() ? 1 : 0);
        values.put(COL_REPEAT_TYPE, event.getRepeatType().name());
        values.put(COL_CREATED_AT, event.getCreatedAt());
        return values;
    }

    private static Event readEvent(Cursor cursor) {
        return new Event(
                cursor.getLong(cursor.getColumnIndexOrThrow(COL_ID)),
                cursor.getLong(cursor.getColumnIndexOrThrow(COL_PET_ID)),
                EventType.fromCode(cursor.getString(cursor.getColumnIndexOrThrow(COL_TYPE))),
                cursor.getString(cursor.getColumnIndexOrThrow(COL_TITLE)),
                cursor.getLong(cursor.getColumnIndexOrThrow(COL_DATE_TIME)),
                cursor.getString(cursor.getColumnIndexOrThrow(COL_NOTE)),
                cursor.getInt(cursor.getColumnIndexOrThrow(COL_DONE)) == 1,
                RepeatType.fromCode(cursor.getString(cursor.getColumnIndexOrThrow(COL_REPEAT_TYPE))),
                cursor.getLong(cursor.getColumnIndexOrThrow(COL_CREATED_AT)));
    }

    private static Task readTask(Cursor cursor) {
        long id = cursor.getLong(cursor.getColumnIndexOrThrow(COL_ID));

        return new Task(id, DailyTask.fromId(id),
                cursor.getInt(cursor.getColumnIndexOrThrow(COL_ACTIVE)) == 1,
                cursor.getInt(cursor.getColumnIndexOrThrow(COL_HOUR)),
                cursor.getInt(cursor.getColumnIndexOrThrow(COL_MINUTE)),
                cursor.getInt(cursor.getColumnIndexOrThrow("done_today")) == 1);
    }

    private static Memory readMemory(Cursor cursor) {
        return new Memory(
                cursor.getLong(cursor.getColumnIndexOrThrow(COL_ID)),
                cursor.getLong(cursor.getColumnIndexOrThrow(COL_PET_ID)),
                cursor.getString(cursor.getColumnIndexOrThrow(COL_PHOTO_PATH)),
                cursor.getString(cursor.getColumnIndexOrThrow(COL_NOTE)),
                cursor.getString(cursor.getColumnIndexOrThrow(COL_DATE)));
    }
}
