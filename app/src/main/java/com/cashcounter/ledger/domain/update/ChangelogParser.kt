package com.cashcounter.ledger.domain.update

import androidx.compose.runtime.Immutable

enum class ChangelogCategory(val badgeLabel: String) {
    NEW_FEATURES("NEW"),
    VISUAL_UPGRADES("DESIGN"),
    PERFORMANCE_SECURITY("SPEED"),
    FIXES_REMOVALS("CHANGES"),
}

@Immutable
data class ChangelogSection(
    val category: ChangelogCategory,
    val title: String,
    val items: List<String>,
)

@Immutable
data class ChangelogRelease(
    val version: String,
    val subtitle: String,
    val publishedAt: String = "",
    val sections: List<ChangelogSection>,
)

/**
 * Pure Kotlin parser turning GitHub Release markdown or bundled changelog markdown
 * into structured, categorized sections for the in-app What's New & Update Changelog sheet.
 */
object ChangelogParser {

    // BEGIN_BUNDLED_CHANGELOG
    const val BUNDLED_V3_CHANGELOG: String = """
### New Features
- Complete Currency Denominations: updated banknote and coin sets for India (INR ₹), United States (USD $), Eurozone (EUR €), and United Kingdom (GBP £) including cents and pence coins with exact totals and words.
- Rare Legal Tender Footnote: clearly marks less common US tender ($2, 50¢, and $1 coin) with a subtle reference note in Counter and Settings.
- Discontinued Note Removed: removed the discontinued €500 note from Eurozone registers to match current circulation.

### Visual Upgrades
- Smooth Backdrop Blur Exit: moved popup background blur onto a single GPU render layer so dialogs and sheets fade out cleanly without snapping or lag.
- Focused Analytics View: removed the duplicate Net Flow card from History Analytics so the tab cleanly highlights your period selector, dates, and trend graph.
- Consistent Calculator History Labels: renamed all Calculator popup labels, empty states, and exports from "Tape" to "History".

### Performance & Security
- Complete Data Reset (Backups Safe): Clear All Saved Data now wipes all slips, templates, calculator history, counter drafts, undo/previous tally stacks, and active filters while keeping your saved backup files intact.
- Exact Minor-Unit Precision: updated slip receipts, comparison diffs, PDF/image cards, CSV exports, and widgets to calculate and format cents and pence with zero rounding drift.

### Fixes & Polish
- Removed redundant currency note wording in Settings and Onboarding for a cleaner setup experience.
- Verified multi-currency math, UI flows, analytics, and data reset safeguards across automated checks.
"""
    // END_BUNDLED_CHANGELOG

    fun bundledRelease(versionName: String): ChangelogRelease = parse(
        markdown = BUNDLED_V3_CHANGELOG,
        version = versionName,
        subtitle = "Release v$versionName • Updated Denominations, Smooth Blur & Clean Analytics",
    )

    fun parse(
        markdown: String,
        version: String,
        subtitle: String = "",
        publishedAt: String = "",
    ): ChangelogRelease {
        val sections = ArrayList<ChangelogSection>()
        var currentTitle = "Highlights"
        var currentCategory = ChangelogCategory.NEW_FEATURES
        var currentItems = ArrayList<String>()

        fun flush() {
            if (currentItems.isNotEmpty()) {
                sections.add(
                    ChangelogSection(
                        category = currentCategory,
                        title = currentTitle,
                        items = currentItems.toList(),
                    ),
                )
                currentItems = ArrayList()
            }
        }

        for (rawLine in markdown.lineSequence()) {
            val line = rawLine.trim()
            if (line.isEmpty()) continue
            when {
                line.startsWith("###") || line.startsWith("##") -> {
                    flush()
                    val heading = line.trimStart('#').trim()
                    if (heading.isNotEmpty()) {
                        currentTitle = heading
                        currentCategory = classifyHeading(heading)
                    }
                }
                line.startsWith("- ") || line.startsWith("* ") || line.startsWith("• ") -> {
                    val cleaned = cleanMarkdownInline(line.substring(2).trim())
                    if (cleaned.isNotEmpty()) {
                        currentItems.add(cleaned)
                    }
                }
                else -> {
                    val cleaned = cleanMarkdownInline(line)
                    if (cleaned.isNotEmpty() && !cleaned.startsWith("---")) {
                        currentItems.add(cleaned)
                    }
                }
            }
        }
        flush()

        val formattedDate = publishedAt.take(10).takeIf { it.length == 10 }.orEmpty()
        return ChangelogRelease(
            version = version.trimStart('v', 'V'),
            subtitle = subtitle,
            publishedAt = formattedDate,
            sections = sections,
        )
    }

    private fun classifyHeading(heading: String): ChangelogCategory {
        val lower = heading.lowercase()
        return when {
            lower.contains("visual") || lower.contains("design") || lower.contains("theme") || lower.contains("ui") ->
                ChangelogCategory.VISUAL_UPGRADES
            lower.contains("perf") || lower.contains("speed") || lower.contains("security") || lower.contains("memory") ->
                ChangelogCategory.PERFORMANCE_SECURITY
            lower.contains("fix") || lower.contains("remov") || lower.contains("chang") || lower.contains("break") ->
                ChangelogCategory.FIXES_REMOVALS
            else -> ChangelogCategory.NEW_FEATURES
        }
    }

    private fun cleanMarkdownInline(text: String): String =
        text.replace("**", "")
            .replace("__", "")
            .replace("`", "")
            .trim()
}
