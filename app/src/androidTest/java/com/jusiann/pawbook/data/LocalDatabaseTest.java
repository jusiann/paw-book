package com.jusiann.pawbook.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.content.Context;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.jusiann.pawbook.model.DailyTask;
import com.jusiann.pawbook.model.Event;
import com.jusiann.pawbook.model.EventType;
import com.jusiann.pawbook.model.Memory;
import com.jusiann.pawbook.model.Pet;
import com.jusiann.pawbook.model.RepeatType;
import com.jusiann.pawbook.model.Species;
import com.jusiann.pawbook.model.Task;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;

@RunWith(AndroidJUnit4.class)
public class LocalDatabaseTest {
    private static final String TEST_DB = "pawbook_test.db";

    private Context context;
    private LocalDatabase database;

    @Before
    public void setUp() {
        context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        context.deleteDatabase(TEST_DB);
        database = new LocalDatabase(context, TEST_DB);
    }

    @After
    public void tearDown() {
        database.close();
        context.deleteDatabase(TEST_DB);
    }

    private static Pet pet(long id, String name) {
        return new Pet(id, name, Species.CAT, "Tekir", "2022-05-01", 4.2, "");
    }

    private static Event event(long id, long petId) {
        return new Event(id, petId, EventType.VACCINE, "Kuduz", System.currentTimeMillis(), "", false, RepeatType.NONE,
                System.currentTimeMillis());
    }

    // PETS
    @Test
    public void savePetThenUpdatePet() {
        database.savePet(pet(1, "Pamuk"));
        assertEquals("Pamuk", database.getPet(1).name);
        assertEquals(4.2, database.getPet(1).weight, 0.001);

        database.updatePet(pet(1, "Pamuk Hanım"));
        assertEquals(1, database.getPets().size());
        assertEquals("Pamuk Hanım", database.getPet(1).name);
    }

    @Test
    public void deletePetRemovesItsEventsAndMemories() {
        database.savePet(pet(1, "Pamuk"));
        database.savePet(pet(2, "Boncuk"));
        database.saveEvent(event(10, 1));
        database.saveEvent(event(11, 2));
        database.addMemory(new Memory(0, 1, "/a.jpg", "", "2026-12-01"));

        database.deletePet(1);

        assertNull(database.getPet(1));
        assertNull(database.getEvent(10));
        assertTrue(database.getMemories(1).isEmpty());
        assertEquals(11, database.getEvent(11).id);
    }

    @Test
    public void replacePetsSwapsTheWholeCopy() {
        database.savePet(pet(1, "Pamuk"));
        database.replacePets(Arrays.asList(pet(2, "Boncuk"), pet(3, "Zeytin")));

        List<Pet> pets = database.getPets();
        assertEquals(2, pets.size());
        assertNull(database.getPet(1));
    }

    // TASKS
    @Test
    public void taskDoneIsCountedForThatDay() {
        String today = LocalDate.now().toString();
        long food = DailyTask.FOOD.getId();

        List<Task> tasks = database.getTasks(today);
        assertEquals(DailyTask.values().length, tasks.size());
        assertEquals(3, database.countTasksOn(today));
        assertEquals(0, database.countTasksDone(today));

        database.setTaskDone(food, today, true);
        assertEquals(1, database.countTasksDone(today));
        assertTrue(database.getTask(food).doneToday);

        database.setTaskDone(food, today, false);
        assertEquals(0, database.countTasksDone(today));
        assertFalse(database.getTask(food).doneToday);
    }

    @Test
    public void inactiveTaskIsNotCounted() {
        String today = LocalDate.now().toString();
        database.getTasks(today);
        database.setTaskActive(DailyTask.FOOD.getId(), false);
        assertEquals(2, database.countTasksOn(today));
    }

    // MEMORIES
    @Test
    public void memoriesComeNewestFirstAndCanBeDeleted() {
        database.addMemory(new Memory(0, 1, "/old.jpg", "", "2026-12-01"));
        database.addMemory(new Memory(0, 1, "/new.jpg", "", "2026-12-10"));

        List<Memory> memories = database.getMemories(1);
        assertEquals("/new.jpg", memories.get(0).photoPath);

        database.deleteMemory(memories.get(0).id);
        assertEquals(1, database.getMemories(1).size());
    }

    @Test
    public void replaceMemoriesKeepsSupabaseIdsAndOtherPets() {
        database.addMemory(new Memory(0, 1, "/local.jpg", "", "2026-12-01"));
        database.addMemory(new Memory(0, 2, "/other.jpg", "", "2026-12-01"));

        database.replaceMemories(1, List.of(new Memory(42, 1, "/synced.jpg", "Not", "2026-12-05")));

        List<Memory> memories = database.getMemories(1);
        assertEquals(1, memories.size());
        assertEquals(42, memories.get(0).id);
        assertEquals("/synced.jpg", memories.get(0).photoPath);
        assertEquals(1, database.getMemories(2).size());
    }
}
