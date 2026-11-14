package com.jusiann.pawbook.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import com.jusiann.pawbook.model.Pet;
import com.jusiann.pawbook.model.Species;

import java.util.ArrayList;
import java.util.List;

/**
 * Yerel SQLite veritabanı. pets tablosu Supabase'deki tablonun kopyasıdır (id'ler sunucudan gelir):
 * listeler buradan okunur, internet yokken de son veri görünür.
 */
public class LocalDatabase extends SQLiteOpenHelper {

    private static final String DB_NAME = "pawbook.db";
    private static final int DB_VERSION = 1;

    private static final String TABLE_PETS = "pets";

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
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // Tablo sunucunun kopyası olduğu için silinip yeniden kurulabilir, veri ilk eşlemede geri gelir
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_PETS);
        onCreate(db);
    }

    // OKUMA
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

    // YAZMA
    /** Ekler, aynı id varsa günceller. */
    public void savePet(Pet pet) {
        getWritableDatabase().insertWithOnConflict(TABLE_PETS, null, toValues(pet), SQLiteDatabase.CONFLICT_REPLACE);
    }

    public void deletePet(long id) {
        getWritableDatabase().delete(TABLE_PETS, "id = ?", new String[]{String.valueOf(id)});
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

    /** Çıkışta ve başka hesapla girişte yerel kopya silinir. */
    public void clear() {
        getWritableDatabase().delete(TABLE_PETS, null, null);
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
}
