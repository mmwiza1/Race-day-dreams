package org.racedaydreams;

import android.app.Application;
import android.content.res.Configuration;
import org.racedaydreams.data.SqliteUserPreferencesRepository;
import org.racedaydreams.presentation.ProfileController;

/** The application owns storage and its single IO queue; Activities own only Views. */
public final class RaceDayDreamsApplication extends Application {
    private ProfileController profiles;

    @Override public void onCreate() {
        super.onCreate();
        // Local, bounded diagnostic history (0.26.1). Never blocks startup; never uploaded.
        org.racedaydreams.data.AndroidDiagnostics.install(this);
        profiles = new ProfileController(new SqliteUserPreferencesRepository(this));
    }

    @Override public void onConfigurationChanged(Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        org.racedaydreams.widgets.TrainingWidgets.refreshAppearance(this);
    }

    public ProfileController profiles() { return profiles; }
}
