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
- Counter Power Suite: 20-step Undo & Redo history, themed Confirm-Before-Clear safety dialog, and Keep Screen Awake while counting.
- Frequent Party Quick Chips & Auto-Detect Shift: one-tap top recurring parties and automatic Morning / Afternoon / Evening shift detection.
- Business Calculator Upgrades: dynamic default GST rate (5%, 12%, 18%, 28%), one-tap Reverse GST, -10% Discount, Margin & Markup helper sheet, and PDF tape export.
- History Analytics & Slip Compare: Month and All-Time windows, Period Audit PDFs, interactive cash-flow trend & channel mix charts, Top 5 Denominations share, and side-by-side Slip Comparison.
- Settings Upgrades & In-App Changelog: Compact vs Comfortable density, Shop Name header on PDFs & receipts, Weekly/Monthly Auto-Backup Reminders, and structured What's New viewer.

### Visual Upgrades
- Unified Light & OLED Dark Redesign: matching crisp Light and deep OLED Dark themes across Counter, Calculator, History, Settings, and confirmation dialogs.
- Buttery Smooth Spring Animations: fluid spring press feedback, sliding toggle pills, and smooth tab transitions.
- Half-Expanded What's New Sheet: opens cleanly at half height with smooth drag-to-expand and categorized release highlights.
- Expanded History Viewport: compact collapsible search and filter controls giving saved slips significantly more room on screen.

### Performance & Memory Safety
- Instant zero-blank-frame cold start directly onto the Counter screen with async preference pre-warming.
- On-demand tab initialization and automatic background memory cleanup for smoother everyday use.
- Hardened passphrase-protected backup engine with automatic sensitive buffer clearing.

### Fixes & Removals
- Fixed the denomination × clear button shrinking or disappearing at 100+ counts and removed 1B bundle badges for a cleaner row layout.
- Removed the Main Counter & Split buttons and Digital Settlement panel from the Counter screen so the live denomination counter fills the viewport.
- Unified the Auto-Detect Shift toggle switch to match the crisp sliding pill switch style across Settings.
- Streamlined tactile haptics to a single calibrated Medium profile, removed Auto-Clear Clipboard timer, and retired legacy v1 backups (v2 and v3 supported).
"""
    // END_BUNDLED_CHANGELOG

    fun bundledRelease(versionName: String): ChangelogRelease = parse(
        markdown = BUNDLED_V3_CHANGELOG,
        version = versionName,
        subtitle = "Major Release • Cash Register, Analytics & Speed",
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
