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
- Blurred Share Drawer with Image, PDF & CSV Export: the Counter register card now features clean green Copy and violet Share buttons—tap Share to open a 2/3-screen blurred drawer with Export as Image, Export as PDF, and Export as CSV File.
- Dedicated Analytics Controls in History: date-range chips (Today, 7 Days, 30 Days, Month, All Time) and 7-Day / 30-Day cash-flow bar charts now live cleanly inside Analytics, keeping Ledger focused on your saved slips.
- Counter Power Suite: 20-step Undo & Redo history, themed Confirm-Before-Clear safety dialog, Keep Screen Awake, and Frequent Party quick chips with Auto-Detect Shift.
- Business Calculator & Settings Upgrades: dynamic default GST rate (5%, 12%, 18%, 28%), one-tap Reverse GST, -10% Discount, Margin & Markup sheet, Compact/Comfortable density, Shop Name receipt headers, and Weekly/Monthly Auto-Backup Reminders.

### Visual Upgrades
- New White-Theme Image & PDF Exports: redesigned exported PNG cash slips and printable A4 PDFs with crisp ink borders, signature lime headers, pastel denomination pills, and clean spacing—always exported in white theme across both Light and Dark app modes.
- Uniform Margins & Sliding Controls: Calculator, History, and Settings match Counter's exact side margins and 16dp cards, with a smooth sliding Ledger / Analytics pill switcher and tuned Live Register & counter spacing.
- Unified Light & OLED Dark Redesign: matching crisp Light and deep OLED Dark themes across every tab and confirmation dialog, with buttery spring press animations and 8dp-to-12dp keypad corner morphing.
- Half-Expanded What's New Sheet: opens cleanly at half height with smooth drag-to-expand and categorized release highlights.

### Performance & Memory Safety
- Decoupled Ledger Today summary from Analytics window queries so switching charts never disrupts your slip list.
- Instant zero-blank-frame cold start directly onto the Counter screen with async preference pre-warming and on-demand tab initialization.
- Hardened passphrase-protected backup engine with automatic sensitive buffer clearing.

### Fixes & Removals
- Fixed Calculator display layout jumping when pressing = to evaluate expressions.
- Fixed top chip text alignment in History (Today, 7 Days, 30 Days, Month, All Time) and centered badge pills across Counter, Calculator, History, and Settings.
- Fixed the denomination × clear button shrinking or disappearing at 100+ counts and removed 1B bundle badges, Main Counter & Split buttons, and Digital Settlement from the Counter home screen.
- Unified the Auto-Detect Shift toggle switch, streamlined haptics to a calibrated Medium profile, removed Auto-Clear Clipboard timer, and retired legacy v1 backups (v2 and v3 supported).
"""
    // END_BUNDLED_CHANGELOG

    fun bundledRelease(versionName: String): ChangelogRelease = parse(
        markdown = BUNDLED_V3_CHANGELOG,
        version = versionName,
        subtitle = "Release v$versionName • Share Drawer, White Exports & Polish",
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
