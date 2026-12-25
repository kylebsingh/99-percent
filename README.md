# 99 Percent

Displays your percentage progress toward level 99 (13,034,431 XP) or 200,000,000 XP in a RuneLite sidebar panel.

## Preview

| Level 99 (Original Order) | 200M XP (Most XP First) |
| :---: | :---: |
| ![99 Percent sidebar - Level 99 goal](docs/sidebar-99.png) | ![99 Percent sidebar - 200M XP goal](docs/sidebar-200m.png) |

## Features

- **Dual overall bars**: Shows total progress toward **All 99s** (orange, each skill capped at 13,034,431 XP) and **200M All** (blue, each skill capped at 200,000,000 XP) side-by-side at the top of the panel.
- **Sortable skill list**: Switch between **Original** skill order and **Most XP** (most to least XP, breaking ties by original order) directly from the sidebar or plugin settings.
- **Exact completion**: Percentages round down so a skill 1 XP shy of the goal never shows `100%`.
- **Hover details**: Hover any skill row or overall bar to view exact XP and remaining XP.

## Configuration

- **Goal**: `Level 99` (default) or `200M XP` (applies to per-skill rows)
- **Decimal Places**: `0` to `4` (default `2`)
- **Sort Order**: `Original` (default) or `Most XP`
