package com.jusiann.pawbook.controller;

import android.content.Context;
import android.net.Uri;
import android.util.Log;

import com.jusiann.pawbook.R;

import com.jusiann.pawbook.data.SupabaseClient;
import com.jusiann.pawbook.data.SupabaseClient.Response;
import com.jusiann.pawbook.model.Event;
import com.jusiann.pawbook.model.Memory;
import com.jusiann.pawbook.model.Pet;
import com.jusiann.pawbook.model.Species;
import com.jusiann.pawbook.util.ErrorMessages;
import com.jusiann.pawbook.util.Photos;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.File;
import java.io.IOException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.IntConsumer;

public class PetController extends DataController {
    private static final String TAG = "PetController";

    public PetController(Context context) {
        super(context);
    }

    // LOADING
    public void loadPets(Consumer<List<Pet>> onLoaded, IntConsumer onError) {
        loadPets(onLoaded, onError, () -> {
        });
    }

    public void loadPets(Consumer<List<Pet>> onLoaded, IntConsumer onError, Runnable onSynced) {
        runInBackground(() -> {
            List<Pet> cached = database.getPets();
            runOnMain(() -> onLoaded.accept(cached));
            if (isGuest()) {
                runOnMain(onSynced);
                return;
            }
            try {
                Response response = send("GET", SupabaseClient.PETS + "?select=*&order=id.asc", null, onError);
                if (response == null)
                    return;
                JSONArray rows = new JSONArray(response.body);
                List<Pet> pets = new ArrayList<>();
                for (int i = 0; i < rows.length(); i++)
                    pets.add(fromJson(rows.getJSONObject(i)));
                database.replacePets(pets);
                for (int i = 0; i < rows.length(); i++)
                    savePhotoLocally(rows.getJSONObject(i));
                refreshWidgets();
                runOnMain(() -> {
                    onLoaded.accept(pets);
                    onSynced.run();
                });
            } catch (IOException | JSONException e) {
                runOnMain(() -> onError.accept(ErrorMessages.of(e)));
            }
        });
    }

    public void getPet(long id, Consumer<Pet> onLoaded) {
        runInBackground(() -> {
            Pet pet = database.getPet(id);
            runOnMain(() -> onLoaded.accept(pet));
        });
    }

    // SAVE AND UPDATE
    public void savePet(Pet pet, File newPhoto, Consumer<Pet> onSaved, IntConsumer onError) {
        store("POST", SupabaseClient.PETS, pet, newPhoto, false, onSaved, onError);
    }

    public void updatePet(Pet pet, File newPhoto, boolean removePhoto, Consumer<Pet> onSaved, IntConsumer onError) {
        store("PATCH", SupabaseClient.PETS + "?id=eq." + pet.id, pet, newPhoto, removePhoto, onSaved, onError);
    }

    // Supabase'in döndürdüğü kayıt (id dahil) yerele yazılır; misafirde doğrudan yerele
    private void store(String method, String path, Pet pet, File newPhoto, boolean removePhoto,
                       Consumer<Pet> onSaved, IntConsumer onError) {
        runInBackground(() -> {
            try {
                Pet saved;
                if (isGuest()) {
                    saved = pet.id != 0 ? pet : new Pet(newLocalId(), pet.name, pet.species, pet.breed,
                            pet.birthDate, pet.weight, pet.note);
                } else {
                    JSONObject json = toJson(pet);
                    if (newPhoto != null)
                        json.put("photo", Photos.toBase64(newPhoto.getAbsolutePath()));
                    else if (removePhoto)
                        json.put("photo", JSONObject.NULL);
                    Response response = send(method, path, json.toString(), onError);
                    if (response == null)
                        return;
                    saved = fromJson(new JSONArray(response.body).getJSONObject(0));
                }
                if ("POST".equals(method))
                    database.savePet(saved);
                else
                    database.updatePet(saved);
                if (newPhoto != null)
                    Photos.attachPetPhoto(appContext, newPhoto, saved.id);
                else if (removePhoto)
                    Photos.removePetPhoto(appContext, saved.id);
                refreshWidgets();
                runOnMain(() -> onSaved.accept(saved));
            } catch (IOException | JSONException e) {
                runOnMain(() -> onError.accept(ErrorMessages.of(e)));
            }
        });
    }

    // shortcut: hayvan listesi her yenilemede fotoğrafları da indirir, hayvan sayısı çok artarsa ayrı istek gerekir
    private void savePhotoLocally(JSONObject json) throws JSONException, IOException {
        long id = json.getLong("id");
        if (json.isNull("photo")) {
            Photos.removePetPhoto(appContext, id);
            return;
        }
        // Önce geçici dosyaya yazılır, ekran yarım dosya okumasın
        File temp = Photos.newPetTempFile(appContext);
        Photos.writeBase64(json.getString("photo"), temp);
        Photos.attachPetPhoto(appContext, temp, id);
    }

    // DELETE
    public void deletePet(long id, Runnable onDeleted, IntConsumer onError) {
        runInBackground(() -> {
            try {
                if (!isGuest() && send("DELETE", SupabaseClient.PETS + "?id=eq." + id, null, onError) == null)
                    return;
                for (Event event : database.getEvents())
                    if (event.petId == id)
                        reminders.cancelEvent(event.id);
                for (Memory memory : database.getMemories(id))
                    Photos.delete(memory.photoPath);
                database.deletePet(id);
                Photos.removePetPhoto(appContext, id);
                refreshWidgets();
                runOnMain(onDeleted);
            } catch (IOException | JSONException e) {
                runOnMain(() -> onError.accept(ErrorMessages.of(e)));
            }
        });
    }

    // MEMORIES
    // Önce SQLite gösterilir, sonra Supabase'teki liste yereli yeniler
    public void loadMemories(long petId, Consumer<List<Memory>> onLoaded) {
        runInBackground(() -> {
            List<Memory> cached = database.getMemories(petId);
            runOnMain(() -> onLoaded.accept(cached));
            if (isGuest())
                return;
            try {
                // İnternet yoksa yerel liste kalır, hata gösterilmez
                IntConsumer quiet = messageRes -> {
                };
                Response response = send("GET", SupabaseClient.MEMORIES + "?select=id,note,date&pet_id=eq." + petId,
                        null, quiet);
                if (response == null)
                    return;
                Map<Long, String> paths = new HashMap<>();
                for (Memory memory : cached)
                    if (new File(memory.photoPath).exists())
                        paths.put(memory.id, memory.photoPath);
                JSONArray rows = new JSONArray(response.body);
                List<Long> missing = new ArrayList<>();
                for (int i = 0; i < rows.length(); i++) {
                    long id = rows.getJSONObject(i).getLong("id");
                    if (!paths.containsKey(id))
                        missing.add(id);
                }
                // Fotoğrafı telefonda olmayan anılar indirilir
                if (!missing.isEmpty() && !downloadPhotos(missing, paths, quiet))
                    return;
                List<Memory> memories = new ArrayList<>();
                for (int i = 0; i < rows.length(); i++) {
                    JSONObject row = rows.getJSONObject(i);
                    String path = paths.remove(row.getLong("id"));
                    if (path != null)
                        memories.add(new Memory(row.getLong("id"), petId, path, row.getString("note"), row.getString("date")));
                }
                // Supabase'te artık olmayan anıların fotoğrafları silinir
                for (String path : paths.values())
                    Photos.delete(path);
                database.replaceMemories(petId, memories);
                List<Memory> synced = database.getMemories(petId);
                runOnMain(() -> onLoaded.accept(synced));
            } catch (IOException | JSONException e) {
                Log.w(TAG, "Memory sync failed", e);
            }
        });
    }

    private boolean downloadPhotos(List<Long> ids, Map<Long, String> paths, IntConsumer onError)
            throws IOException, JSONException {
        StringBuilder in = new StringBuilder();
        for (long id : ids)
            in.append(in.length() == 0 ? "" : ",").append(id);
        Response response = send("GET", SupabaseClient.MEMORIES + "?select=id,photo&id=in.(" + in + ")", null, onError);
        if (response == null)
            return false;
        JSONArray rows = new JSONArray(response.body);
        for (int i = 0; i < rows.length(); i++) {
            JSONObject row = rows.getJSONObject(i);
            File file = Photos.newMemoryFile(appContext);
            Photos.writeBase64(row.getString("photo"), file);
            paths.put(row.getLong("id"), file.getAbsolutePath());
        }
        return true;
    }

    public void importMemoryPhoto(Uri source, Consumer<File> onImported, IntConsumer onError) {
        runLocal(() -> {
            try {
                File file = Photos.copyMemory(appContext, source);
                runOnMain(() -> onImported.accept(file));
            } catch (IOException | SecurityException e) {
                runOnMain(() -> onError.accept(R.string.err_photo));
            }
        });
    }

    // Önce Supabase (sıkıştırılmış fotoğrafla), kabul edilirse aynı id ile SQLite
    public void addMemory(long petId, File photo, String note, Runnable onSaved, IntConsumer onError) {
        runInBackground(() -> {
            try {
                String date = LocalDate.now().toString();
                long id = 0;
                if (!isGuest()) {
                    JSONObject json = new JSONObject()
                            .put("pet_id", petId)
                            .put("photo", Photos.toBase64(photo.getAbsolutePath()))
                            .put("note", note)
                            .put("date", date);
                    Response response = send("POST", SupabaseClient.MEMORIES + "?select=id", json.toString(), onError);
                    if (response == null)
                        return;
                    id = new JSONArray(response.body).getJSONObject(0).getLong("id");
                }
                if (database.addMemory(new Memory(id, petId, photo.getAbsolutePath(), note, date)))
                    runOnMain(onSaved);
                else
                    runOnMain(() -> onError.accept(R.string.memory_save_failed));
            } catch (IOException | JSONException e) {
                runOnMain(() -> onError.accept(ErrorMessages.of(e)));
            }
        });
    }

    public void deleteMemory(Memory memory, Runnable onDeleted, IntConsumer onError) {
        runInBackground(() -> {
            try {
                if (!isGuest() && send("DELETE", SupabaseClient.MEMORIES + "?id=eq." + memory.id, null, onError) == null)
                    return;
                database.deleteMemory(memory.id);
                Photos.delete(memory.photoPath);
                runOnMain(onDeleted);
            } catch (IOException | JSONException e) {
                runOnMain(() -> onError.accept(ErrorMessages.of(e)));
            }
        });
    }

    // JSON
    private static JSONObject toJson(Pet pet) throws JSONException {
        return new JSONObject()
                .put("name", pet.name)
                .put("species", pet.species.name())
                .put("breed", pet.breed.isEmpty() ? JSONObject.NULL : pet.breed)
                .put("birth_date", pet.birthDate)
                .put("weight", pet.weight)
                .put("note", pet.note.isEmpty() ? JSONObject.NULL : pet.note);
    }

    private static Pet fromJson(JSONObject json) throws JSONException {
        return new Pet(
                json.getLong("id"),
                json.getString("name"),
                Species.fromCode(json.getString("species")),
                json.isNull("breed") ? "" : json.getString("breed"),
                json.getString("birth_date"),
                json.optDouble("weight", 0),
                json.isNull("note") ? "" : json.getString("note"));
    }
}
