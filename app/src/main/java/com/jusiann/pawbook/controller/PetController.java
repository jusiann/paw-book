package com.jusiann.pawbook.controller;

import android.content.Context;
import android.net.Uri;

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
import java.util.List;
import java.util.function.Consumer;
import java.util.function.IntConsumer;

public class PetController extends DataController {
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
                    Response response = send(method, path, toJson(pet).toString(), onError);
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
    public void loadMemories(long petId, Consumer<List<Memory>> onLoaded) {
        runLocal(() -> {
            List<Memory> memories = database.getMemories(petId);
            runOnMain(() -> onLoaded.accept(memories));
        });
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

    public void addMemory(long petId, File photo, String note, Runnable onSaved, IntConsumer onError) {
        runLocal(() -> {
            boolean saved = database.addMemory(
                    new Memory(0, petId, photo.getAbsolutePath(), note, LocalDate.now().toString()));
            if (saved)
                runOnMain(onSaved);
            else
                runOnMain(() -> onError.accept(R.string.memory_save_failed));
        });
    }

    public void deleteMemory(Memory memory, Runnable onDeleted) {
        runLocal(() -> {
            database.deleteMemory(memory.id);
            Photos.delete(memory.photoPath);
            runOnMain(onDeleted);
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
