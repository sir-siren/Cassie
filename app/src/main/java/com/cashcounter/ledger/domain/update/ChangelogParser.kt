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
- Multi-Currency Register Support: count and save slips in Indian Rupee (INR ₹), US Dollar (USD $), British Pound (GBP £), and Euro (EUR €) with matching denomination sets, international comma grouping, and clear amount in words.
- Minimizable Expected Cash Panel: collapse your active Expected Cash target down to a live summary pill on the register card and expand it back anytime without losing your target.
- Home Screen Quick Register Widget: pin a resizable Caisse widget to view your latest register total and jump straight into Counter, Calculator, or History in one tap.

### Visual Upgrades
- Smooth Rolling Odometer Total: watch your live register amount roll cleanly digit-by-digit as notes and coins update.
- Cleaner Calculator Header: removed the extra top Clear chip so +GST and Round sit balanced above the keypad while AC remains one tap below.
- Predictive Back & Silky Tab Switching: interruptible GPU cross-glide tab transitions and live edge-swipe gestures across Counter, Calculator, History, and Settings.

### Performance & Security
- Faster Cold Startup: streamlined startup container locking, skipped empty draft disk reads on clean registers, trimmed unused font weights, and staggered background warm-up after the first frame.
- Older Device & GPU Smoothness: moved switches, button backgrounds, and press effects into direct GPU canvas and layer passes while bypassing heavy blur on older Android versions and Battery Saver.
- Privacy-Safe Diagnostics & Widget Masking: stripped file paths and document URIs from internal logs and automatically mask widget figures when App Lock or Privacy Screen is active.

### Fixes & Polish
- Verified every UI flow, calculator action, multi-currency slip, backup restore, and update safeguard across all automated checks.
- Eliminated subcomposition overhead in root blur overlays and rolling odometer text for steady frame pacing across older phones.
"""
    // END_BUNDLED_CHANGELOG

    fun bundledRelease(versionName: String): ChangelogRelease = parse(
        markdown = BUNDLED_V3_CHANGELOG,
        version = versionName,
        subtitle = "Release v$versionName • Multi-Currency, Rolling Total & Native Speed",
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
