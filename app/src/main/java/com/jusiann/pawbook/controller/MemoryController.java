package com.jusiann.pawbook.controller;

import android.content.Context;
import android.net.Uri;

import com.jusiann.pawbook.R;
import com.jusiann.pawbook.data.LocalDatabase;
import com.jusiann.pawbook.model.Memory;
import com.jusiann.pawbook.util.Photos;

import java.io.File;
import java.io.IOException;
import java.time.LocalDate;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.IntConsumer;

public class MemoryController extends BaseController {
    private final Context context;
    private final LocalDatabase database;

    public MemoryController(Context context) {
        this.context = context.getApplicationContext();
        database = LocalDatabase.getInstance(context);
    }

    // LOADING
    public void loadMemories(long petId, Consumer<List<Memory>> onLoaded) {
        runInBackground(() -> {
            List<Memory> memories = database.getMemories(petId);
            runOnMain(() -> onLoaded.accept(memories));
        });
    }

    // PHOTO
    public void importPhoto(Uri source, Consumer<File> onImported, IntConsumer onError) {
        runInBackground(() -> {
            try {
                File file = Photos.copy(context, source);
                runOnMain(() -> onImported.accept(file));
            } catch (IOException | SecurityException e) {
                runOnMain(() -> onError.accept(R.string.err_photo));
            }
        });
    }

    // SAVE
    public void addMemory(long petId, File photo, String note, Runnable onSaved, IntConsumer onError) {
        runInBackground(() -> {
            boolean saved = database.addMemory(
                    new Memory(0, petId, photo.getAbsolutePath(), note, LocalDate.now().toString()));
            if (saved)
                runOnMain(onSaved);
            else
                runOnMain(() -> onError.accept(R.string.memory_save_failed));
        });
    }

    // DELETE
    public void deleteMemory(Memory memory, Runnable onDeleted) {
        runInBackground(() -> {
            database.deleteMemory(memory.getId());
            Photos.delete(memory.getPhotoPath());
            runOnMain(onDeleted);
        });
    }
}
