package org.racedaydreams.data;

// 0.38 storage code, kept unchanged as an independent witness for old backups. Never used by the app.

import org.json.JSONObject;

/**
 * Android application portability boundary. JSON stays out of the pure domain; validation precedes
 * replacement, and every feature participates in the same SQLite transaction.
 */
public interface BackupRepositoryV038 {
    /** Validate an untrusted complete snapshot without reading or modifying storage. */
    void validateSnapshot(JSONObject data);

    JSONObject exportUserData();

    void restoreUserData(JSONObject data, boolean merge);
}
