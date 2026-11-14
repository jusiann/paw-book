package com.jusiann.pawbook.controller;

import android.content.Context;

import com.jusiann.pawbook.R;
import com.jusiann.pawbook.data.LocalDatabase;
import com.jusiann.pawbook.data.SupabaseClient;
import com.jusiann.pawbook.data.SupabaseClient.Response;
import com.jusiann.pawbook.model.Pet;
import com.jusiann.pawbook.model.Species;
import com.jusiann.pawbook.util.ErrorMessages;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.IntConsumer;

/**
 * Hayvan işlemleri. Ekleme, güncelleme ve silme önce Supabase'e gider, başarılı olunca yerel kopya güncellenir.
 * Listeler yerel kopyadan okunur, böylece internet yokken de son veri görünür.
 */
public class PetController extends BaseController {

    private final AuthController authController;
    private final LocalDatabase database;

    public PetController(Context context) {
        authController = new AuthController(context);
        database = LocalDatabase.getInstance(context);
    }

    // LİSTELEME
    /**
     * onLoaded iki kez çağrılabilir: önce yerel kopyayla (anında), sonra sunucudan gelen güncel listeyle.
     * Sunucuya ulaşılamazsa onError çağrılır, ekranda yerel liste kalır.
     */
    public void loadPets(Consumer<List<Pet>> onLoaded, IntConsumer onError) {
        runInBackground(() -> {
            List<Pet> cached = database.getPets();
            runOnMain(() -> onLoaded.accept(cached));
            try {
                String token = authController.getValidToken();
                if (token == null) {
                    runOnMain(() -> onError.accept(R.string.err_session_expired));
                    return;
                }
                Response response = SupabaseClient.request("GET", SupabaseClient.PETS + "?select=*&order=id.asc", null, token);
                if (!response.isSuccessful()) {
                    runOnMain(() -> onError.accept(ErrorMessages.of(response)));
                    return;
                }
                JSONArray rows = new JSONArray(response.body);
                List<Pet> pets = new ArrayList<>();
                for (int i = 0; i < rows.length(); i++)
                    pets.add(fromJson(rows.getJSONObject(i)));
                database.replacePets(pets);
                runOnMain(() -> onLoaded.accept(pets));
            } catch (IOException | JSONException e) {
                runOnMain(() -> onError.accept(ErrorMessages.of(e)));
            }
        });
    }

    /** Tek hayvanı yerel kopyadan okur. Bulunamazsa onLoaded'a null gelir. */
    public void getPet(long id, Consumer<Pet> onLoaded) {
        runInBackground(() -> {
            Pet pet = database.getPet(id);
            runOnMain(() -> onLoaded.accept(pet));
        });
    }

    // KAYDETME
    /** id'si 0 olan hayvan eklenir, diğerleri güncellenir. onSaved'e sunucunun döndürdüğü kayıt gelir. */
    public void savePet(Pet pet, Consumer<Pet> onSaved, IntConsumer onError) {
        runInBackground(() -> {
            try {
                String token = authController.getValidToken();
                if (token == null) {
                    runOnMain(() -> onError.accept(R.string.err_session_expired));
                    return;
                }
                boolean isNew = pet.getId() == 0;
                Response response = isNew
                        ? SupabaseClient.request("POST", SupabaseClient.PETS, toJson(pet).toString(), token)
                        : SupabaseClient.request("PATCH", SupabaseClient.PETS + "?id=eq." + pet.getId(), toJson(pet).toString(), token);
                if (!response.isSuccessful()) {
                    runOnMain(() -> onError.accept(ErrorMessages.of(response)));
                    return;
                }
                Pet saved = fromJson(new JSONArray(response.body).getJSONObject(0));
                database.savePet(saved);
                runOnMain(() -> onSaved.accept(saved));
            } catch (IOException | JSONException e) {
                runOnMain(() -> onError.accept(ErrorMessages.of(e)));
            }
        });
    }

    // SİLME
    public void deletePet(long id, Runnable onDeleted, IntConsumer onError) {
        runInBackground(() -> {
            try {
                String token = authController.getValidToken();
                if (token == null) {
                    runOnMain(() -> onError.accept(R.string.err_session_expired));
                    return;
                }
                Response response = SupabaseClient.request("DELETE", SupabaseClient.PETS + "?id=eq." + id, null, token);
                if (!response.isSuccessful()) {
                    runOnMain(() -> onError.accept(ErrorMessages.of(response)));
                    return;
                }
                database.deletePet(id);
                runOnMain(onDeleted);
            } catch (IOException | JSONException e) {
                runOnMain(() -> onError.accept(ErrorMessages.of(e)));
            }
        });
    }

    // JSON DÖNÜŞÜMLERİ
    private static JSONObject toJson(Pet pet) throws JSONException {
        // user_id gönderilmez, Supabase giriş yapan kullanıcıdan kendisi doldurur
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
