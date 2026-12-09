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

    const val BUNDLED_V3_CHANGELOG: String = """
### New Features
- Counter Power Suite: 20-step Undo & Redo history with optional Confirm Clear safety dialog.
- Multi-Drawer & Opening Float Templates: save, load, or deduct your starting float in one tap.
- Bank Bundle Badges: automatic 100-note bundle + loose breakdown for every active denomination.
- Change & Bank Deposit Splitter: solve exact note mixes or keep a fixed float while preparing bank deposits.
- Shift Closing Report: record UPI, Card, and Bank totals right inside Counter for a live Shift Grand Total.
- Frequent Party Quick Chips and automatic Morning / Afternoon / Evening shift detection.
- Business Calculator Upgrades: dynamic default GST rate (5%, 12%, 18%, 28%), one-tap Reverse GST, -10% Discount, Margin & Markup helper, and direct Split to Note Splitter.
- History Analytics & Slip Compare: Month and All-Time windows, Period Audit PDFs, interactive cash-flow trend & channel mix charts, and side-by-side Slip Comparison.
- Settings Upgrades: Custom Denomination Filter, Shop Name header on PDFs & receipts, Keep Screen Awake, Default Startup Tab, and Weekly/Monthly Auto-Backup Reminders.

### Visual Upgrades
- Capsule-Pill Labeled Bottom Navigation Bar in crisp Dark and Light modes with zero tap flash.
- Four Accent Color Themes: Emerald, Blue, Amber, and Purple, with calmer low-glare dark surfaces.
- Soft subtle hairline borders and a Compact vs Comfortable row density toggle.

### Performance & Memory Safety
- Instant zero-blank-frame cold start directly onto your chosen startup tab.
- On-demand tab initialization and automatic background memory cleanup for smoother everyday use.
- Hardened passphrase-protected backup engine with automatic sensitive buffer clearing.

### Fixes & Removals
- Streamlined tactile haptics to a single calibrated Medium profile (removed strength calibrator).
- Removed Auto-Clear Clipboard timer for uninterrupted copy-and-paste workflows.
- Retired legacy v1 backup format; v2 and passphrase-protected v3 backups are fully supported.
"""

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
