package org.racedaydreams.coach

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState

/**
 * The nine groups of Settings, in the order both platforms show them. This list is the only place
 * that names, describes or draws a group; a platform adds only what is inside.
 */
enum class SettingsCategory(
    val title: String,
    val description: String,
    internal val glyph: Glyph,
    /** Opens a page or a window of its own, so it has a right chevron instead of a down one. */
    val opensPage: Boolean = false,
) {
    TRAINING("Training", "Goals, training preferences, shoes and session choices", Glyph.FLAG),
    HEALTH(
        "Health and connected data",
        "Health connections, activity sources and weight",
        Glyph.HEART,
    ),
    REMINDERS("Reminders", "Workout reminders and preparation", Glyph.TIMER),
    APPEARANCE("Appearance", "App colours and appearance preferences", Glyph.SPARK),
    WIDGETS("Widgets", "Home screen widgets and customisation", Glyph.GRID, opensPage = true),
    TRAINING_WORDS(
        "Training words",
        "Training terminology and explanations",
        Glyph.BOOK,
        opensPage = true,
    ),
    EXERCISES(
        "Exercise Wiki",
        "What each exercise is for, how to do it and what to choose instead",
        Glyph.DUMBBELL,
        opensPage = true,
    ),
    DATA("Data and storage", "Backup, restore, recording storage and diagnostics", Glyph.LIST),
    PRIVACY(
        "Privacy, safety and licences",
        "Data privacy, fitness guidance and open-source notices",
        Glyph.SHIELD,
    ),
    UPDATES("App updates", "Current application version and available updates", Glyph.UPDATE);

    /** Identifies the group in tests and in the section reopened during one app session. */
    val tag: String = "settings-" + name.lowercase().replace('_', '-')
}

/** One group that opens in place. */
@Composable
fun SettingsSection(
    category: SettingsCategory,
    lastOpened: MutableState<String?>?,
    content: @Composable ColumnScope.() -> Unit,
) {
    require(!category.opensPage)
    ExpandableSection(
        category.title,
        category.description,
        category.tag,
        lastOpened = lastOpened,
        glyph = category.glyph,
        content = content,
    )
}

/** One group that leads to a page of its own. */
@Composable
fun SettingsPageLink(category: SettingsCategory, open: () -> Unit) {
    require(category.opensPage)
    SectionHeaderCard(
        category.title,
        category.description,
        category.tag,
        category.glyph,
        null,
        open,
    )
}

/** What the page is for; its title is in the top bar. */
@Composable
fun SettingsIntroduction() =
    Text(
        "Grouped by what you are changing. Open a section to edit it.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
