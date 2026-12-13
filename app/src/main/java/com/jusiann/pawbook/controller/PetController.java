package com.jusiann.pawbook.controller;

import android.content.Context;

import com.jusiann.pawbook.data.SupabaseClient;
import com.jusiann.pawbook.data.SupabaseClient.Response;
import com.jusiann.pawbook.model.Event;
import com.jusiann.pawbook.model.Memory;
import com.jusiann.pawbook.model.Pet;
import com.jusiann.pawbook.model.Species;
import com.jusiann.pawbook.util.ErrorMessages;
import com.jusiann.pawbook.util.PetPhotos;
import com.jusiann.pawbook.util.Photos;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.File;
import java.io.IOException;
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

    // SAVE
    public void savePet(Pet pet, Consumer<Pet> onSaved, IntConsumer onError) {
        savePet(pet, null, false, onSaved, onError);
    }

    public void savePet(Pet pet, File newPhoto, boolean removePhoto, Consumer<Pet> onSaved, IntConsumer onError) {
        runInBackground(() -> {
            try {
                Response response = pet.isNew()
                        ? send("POST", SupabaseClient.PETS, toJson(pet).toString(), onError)
                        : send("PATCH", SupabaseClient.PETS + "?id=eq." + pet.getId(), toJson(pet).toString(), onError);
                if (response == null)
                    return;
                Pet saved = fromJson(new JSONArray(response.body).getJSONObject(0));
                database.savePet(saved);
                if (newPhoto != null)
                    PetPhotos.attach(appContext, newPhoto, saved.getId());
                else if (removePhoto)
                    PetPhotos.remove(appContext, saved.getId());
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
                if (send("DELETE", SupabaseClient.PETS + "?id=eq." + id, null, onError) == null)
                    return;
                for (Event event : database.getEvents())
                    if (event.getPetId() == id)
                        reminders.cancelEvent(event.getId());
                for (Memory memory : database.getMemories(id))
                    Photos.delete(memory.getPhotoPath());
                database.deletePet(id);
                PetPhotos.remove(appContext, id);
                refreshWidgets();
                runOnMain(onDeleted);
            } catch (IOException | JSONException e) {
                runOnMain(() -> onError.accept(ErrorMessages.of(e)));
            }
        });
    }

    // JSON
    private static JSONObject toJson(Pet pet) throws JSONException {
        return new JSONObject()
                .put("name", pet.getName())
                .put("species", pet.getSpecies().name())
                .put("breed", pet.getBreed().isEmpty() ? JSONObject.NULL : pet.getBreed())
                .put("birth_date", pet.getBirthDate())
                .put("weight", pet.getWeight())
                .put("note", pet.getNote().isEmpty() ? JSONObject.NULL : pet.getNote());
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
