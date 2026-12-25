package com.ninetyninepercent;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import net.runelite.api.Skill;

/**
 * Ordering modes for the skill rows in the 99 Percent sidebar panel.
 * Preserves original skill order as the tie-breaker via Java's stable TimSort.
 */
@Getter
@RequiredArgsConstructor
public enum SkillSortOrder
{
	ORIGINAL("Original"),
	XP_DESC("Most XP");

	private final String displayName;

	public List<Skill> sort(Map<Skill, SkillProgress> progressBySkill)
	{
		List<Skill> ordered = new ArrayList<>(SkillProgress.TRACKED_SKILLS);
		if (this == XP_DESC)
		{
			ordered.sort(Comparator.comparingLong((Skill s) -> progressBySkill.get(s).getCurrentXp()).reversed());
		}
		return ordered;
	}

	@Override
	public String toString()
	{
		return displayName;
	}
}
