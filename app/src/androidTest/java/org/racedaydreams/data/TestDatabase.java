package org.racedaydreams.data;

import static org.junit.Assert.assertFalse;

import android.content.Context;

import java.io.File;

/**
 * The only way a test may delete the app's database. The app reads on background threads that can
 * outlive the screen or test that started them. Closing and deleting in two separate steps lets
 * such a reader reopen the file in between, which then fails or crashes a later test ("Can't
 * upgrade read-only database from version 0", 0.30 release CI on Android 15). SQLiteOpenHelper
 * opens on its own monitor, so holding it makes the two steps one.
 */
public final class TestDatabase {
    private TestDatabase() {}

    public static void reset(Context context) {
        reset(context, () -> {});
    }

    /** {@code between} runs at the point where a late reader used to be able to interfere. */
    static void reset(Context context, Runnable between) {
        ProfileDatabase helper = ProfileDatabase.get(context);
        synchronized (helper) {
            helper.close();
            between.run();
            context.deleteDatabase(ProfileDatabase.NAME);
            File file = context.getDatabasePath(ProfileDatabase.NAME);
            for (String suffix : new String[] {"", "-journal", "-wal", "-shm"})
                assertFalse(
                        "Test data remained: " + file.getName() + suffix,
                        new File(file.getPath() + suffix).exists());
        }
    }
}
