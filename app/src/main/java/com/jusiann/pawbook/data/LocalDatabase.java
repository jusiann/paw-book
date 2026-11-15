package com.jusiann.pawbook.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import com.jusiann.pawbook.model.Event;
import com.jusiann.pawbook.model.EventType;
import com.jusiann.pawbook.model.Pet;
import com.jusiann.pawbook.model.RepeatType;
import com.jusiann.pawbook.model.Species;

import java.util.ArrayList;
import java.util.List;

/**
 * Yerel SQLite veritabanı. pets ve events tabloları Supabase'deki tabloların kopyasıdır (id'ler sunucudan gelir):
 * listeler buradan okunur, internet yokken de son veri görünür.
 */
public class LocalDatabase extends SQLiteOpenHelper {

    private static final String DB_NAME = "pawbook.db";
    private static final int DB_VERSION = 2;

    private static final String TABLE_PETS = "pets";
    private static final String TABLE_EVENTS = "events";

    private static LocalDatabase instance;

    /** Uygulama boyunca tek örnek kullanılır, her ekranda yeniden açılmaz. */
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
        db.execSQL("CREATE TABLE " + TABLE_PETS + " ("
                + "id INTEGER PRIMARY KEY, "
                + "name TEXT NOT NULL, "
                + "species TEXT NOT NULL, "
                + "breed TEXT, "
                + "birth_date TEXT NOT NULL, "
                + "weight REAL NOT NULL, "
                + "note TEXT)");
        // Zamanlar milisaniye olarak, done 0/1 olarak tutulur
        db.execSQL("CREATE TABLE " + TABLE_EVENTS + " ("
                + "id INTEGER PRIMARY KEY, "
                + "pet_id INTEGER NOT NULL, "
                + "type TEXT NOT NULL, "
                + "title TEXT NOT NULL, "
                + "date_time INTEGER NOT NULL, "
                + "note TEXT, "
                + "done INTEGER NOT NULL, "
                + "repeat_type TEXT NOT NULL, "
                + "created_at INTEGER NOT NULL)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // Tablolar sunucunun kopyası olduğu için silinip yeniden kurulabilir, veri ilk eşlemede geri gelir
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_PETS);
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_EVENTS);
        onCreate(db);
    }

    // HAYVANLAR
    public List<Pet> getPets() {
        List<Pet> pets = new ArrayList<>();
        try (Cursor cursor = getReadableDatabase().query(TABLE_PETS, null, null, null, null, null, "id ASC")) {
            while (cursor.moveToNext())
                pets.add(readPet(cursor));
        }
        return pets;
    }

    public Pet getPet(long id) {
        String[] args = {String.valueOf(id)};
        try (Cursor cursor = getReadableDatabase().query(TABLE_PETS, null, "id = ?", args, null, null, null)) {
            return cursor.moveToFirst() ? readPet(cursor) : null;
        }
    }

    /** Ekler, aynı id varsa günceller. */
    public void savePet(Pet pet) {
        getWritableDatabase().insertWithOnConflict(TABLE_PETS, null, toValues(pet), SQLiteDatabase.CONFLICT_REPLACE);
    }

    /** Hayvanla birlikte olayları da silinir (sunucuda da öyle: on delete cascade). */
    public void deletePet(long id) {
        String[] args = {String.valueOf(id)};
        getWritableDatabase().delete(TABLE_EVENTS, "pet_id = ?", args);
        getWritableDatabase().delete(TABLE_PETS, "id = ?", args);
    }

    /** Sunucudan gelen listeyi yerel kopyanın yerine koyar. */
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

    // OLAYLAR
    /** Tüm olaylar, zamana göre sıralı. */
    public List<Event> getEvents() {
        List<Event> events = new ArrayList<>();
        try (Cursor cursor = getReadableDatabase().query(TABLE_EVENTS, null, null, null, null, null, "date_time ASC")) {
            while (cursor.moveToNext())
                events.add(readEvent(cursor));
        }
        return events;
    }

    public Event getEvent(long id) {
        String[] args = {String.valueOf(id)};
        try (Cursor cursor = getReadableDatabase().query(TABLE_EVENTS, null, "id = ?", args, null, null, null)) {
            return cursor.moveToFirst() ? readEvent(cursor) : null;
        }
    }

    public void saveEvent(Event event) {
        getWritableDatabase().insertWithOnConflict(TABLE_EVENTS, null, toValues(event), SQLiteDatabase.CONFLICT_REPLACE);
    }

    public void deleteEvent(long id) {
        getWritableDatabase().delete(TABLE_EVENTS, "id = ?", new String[]{String.valueOf(id)});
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

    /** Çıkışta ve başka hesapla girişte yerel kopya silinir. */
    public void clear() {
        getWritableDatabase().delete(TABLE_PETS, null, null);
        getWritableDatabase().delete(TABLE_EVENTS, null, null);
    }

    // DÖNÜŞÜMLER
    private static ContentValues toValues(Pet pet) {
        ContentValues values = new ContentValues();
        values.put("id", pet.getId());
        values.put("name", pet.getName());
        values.put("species", pet.getSpecies().name());
        values.put("breed", pet.getBreed());
        values.put("birth_date", pet.getBirthDate());
        values.put("weight", pet.getWeight());
        values.put("note", pet.getNote());
        return values;
    }

    private static Pet readPet(Cursor cursor) {
        return new Pet(
                cursor.getLong(cursor.getColumnIndexOrThrow("id")),
                cursor.getString(cursor.getColumnIndexOrThrow("name")),
                Species.fromCode(cursor.getString(cursor.getColumnIndexOrThrow("species"))),
                cursor.getString(cursor.getColumnIndexOrThrow("breed")),
                cursor.getString(cursor.getColumnIndexOrThrow("birth_date")),
                cursor.getDouble(cursor.getColumnIndexOrThrow("weight")),
                cursor.getString(cursor.getColumnIndexOrThrow("note")));
    }

    private static ContentValues toValues(Event event) {
        ContentValues values = new ContentValues();
        values.put("id", event.getId());
        values.put("pet_id", event.getPetId());
        values.put("type", event.getType().name());
        values.put("title", event.getTitle());
        values.put("date_time", event.getDateTime());
        values.put("note", event.getNote());
        values.put("done", event.isDone() ? 1 : 0);
        values.put("repeat_type", event.getRepeatType().name());
        values.put("created_at", event.getCreatedAt());
        return values;
    }

    private static Event readEvent(Cursor cursor) {
        return new Event(
                cursor.getLong(cursor.getColumnIndexOrThrow("id")),
                cursor.getLong(cursor.getColumnIndexOrThrow("pet_id")),
                EventType.fromCode(cursor.getString(cursor.getColumnIndexOrThrow("type"))),
                cursor.getString(cursor.getColumnIndexOrThrow("title")),
                cursor.getLong(cursor.getColumnIndexOrThrow("date_time")),
                cursor.getString(cursor.getColumnIndexOrThrow("note")),
                cursor.getInt(cursor.getColumnIndexOrThrow("done")) == 1,
                RepeatType.fromCode(cursor.getString(cursor.getColumnIndexOrThrow("repeat_type"))),
                cursor.getLong(cursor.getColumnIndexOrThrow("created_at")));
    }
}
