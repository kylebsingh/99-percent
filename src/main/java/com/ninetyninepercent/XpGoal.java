package com.ninetyninepercent;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import net.runelite.api.Experience;

/**
 * Target XP milestones supported by 99 Percent.
 * Hides RuneLite's XP threshold constants and long-safe multi-skill totals behind a single enum.
 */
@Getter
@RequiredArgsConstructor
public enum XpGoal
{
	LEVEL_99("Level 99", "99", Experience.getXpForLevel(Experience.MAX_REAL_LEVEL)),
	MAX_200M("200M XP", "200M", Experience.MAX_SKILL_XP);

	private final String displayName;
	private final String shortLabel;
	private final int targetXp;

	public long getTotalTargetXp(int skillCount)
	{
		return (long) targetXp * skillCount;
	}

	@Override
	public String toString()
	{
		return displayName;
	}
}
