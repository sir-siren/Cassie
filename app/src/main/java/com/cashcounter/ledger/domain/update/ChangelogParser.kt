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
- Real Analytics Bar Charts Across Every Time Range: History Analytics now charts real cash-flow bars for Today (4-hour blocks), 7 Days (daily), 30 Days (5-day spans), Month (weekly), and All Time (adaptive daily, monthly, and multi-year totals).
- Calculator History Confirm-Before-Clear: clearing the calculation tape now asks for confirmation whenever Confirm Before Clear is enabled in Settings.
- Non-Crashing Failsafe Info Chip Card: recoverable hiccups now display a crisp floating info card explaining what happened with an × close button.
- Blurred Share Drawer with Image, PDF & CSV Export: tap Share in Counter to open a blurred drawer with one-tap Image, PDF, and CSV export.

### Visual Upgrades
- Universal Background Blur: every dialog, bottom sheet, share drawer, and What's New drawer softly blurs the background when open.
- 3/4-Screen Draggable What's New Sheet: opens cleanly at 3/4 height and expands to full screen only when you drag the top handle upward.
- Sleeker Bottom Navbar & Full-Green Active Toggles: refined medium navbar height and full-green active toggle tiles inside Settings Counter & Calculator.
- Working Compact & Comfortable Row Density: visibly adjusts row height, spacing, and button sizing across Counter, History, and Settings.
- Focused Calculator Chips & 50% Standby State: streamlined to Clear, +GST, and Round with matching Light & OLED Dark colors and 50% opacity when no number is entered.

### Performance & Memory Safety
- Single-pass O(N) analytics engine and zero-allocation Canvas chart rendering for smoother scrolling and lower battery usage.
- Instant cold and hot startup with cached default counter rows, lazy tab initialization, and zero idle animations.
- Memory-safe architecture with zero force-unwraps and automatic background memory trimming.

### Fixes & Removals
- Removed the Shop / Business Header option from Settings Appearance.
- Removed Petty Cash and Bank Deposit shift tags from Counter, keeping Morning Shift and Evening Shift.
- Fixed Calculator chip background/text contrast mismatches and Calculator Confirm Clear behavior.
"""
    // END_BUNDLED_CHANGELOG

    fun bundledRelease(versionName: String): ChangelogRelease = parse(
        markdown = BUNDLED_V3_CHANGELOG,
        version = versionName,
        subtitle = "Release v$versionName • All-Range Analytics, Blur & Speed",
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
