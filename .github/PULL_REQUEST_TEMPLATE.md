## Summary

<!-- Describe what this PR changes and why. Link related issues below. -->

Closes #

## Type of Change

- [ ] Bug fix (non-breaking change that fixes an issue)
- [ ] New feature (non-breaking change that adds functionality)
- [ ] Performance or UI polish
- [ ] Refactor / chore / documentation
- [ ] Database schema or migration change

## Affected Area

- [ ] Counter
- [ ] Calculator
- [ ] History
- [ ] Settings & Exports
- [ ] App Updates / CI Workflows
- [ ] Core / Domain / Data

## Verification Checklist

- [ ] `mise run check` passes (`:app:testDebugUnitTest`, `:app:lintDebug` with 0 issues, `:app:assembleDebug`)
- [ ] Pure Kotlin `domain/` layer has zero `android.*`, `androidx.compose.*`, or `androidx.room.*` imports
- [ ] No hardcoded secrets, API keys, or release keystores included
- [ ] Room schema changes include an explicit `MIGRATION_X_Y` and migration test (if applicable)
- [ ] UI changes verified in Light & Dark themes and compact + dual-pane widths (if applicable)

## Screenshots / Screen Recordings (if UI changed)

<!-- Attach before/after screenshots with sample/non-sensitive numbers. -->
