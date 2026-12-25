package com.ninetyninepercent;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.runelite.api.Skill;
import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class SkillSortOrderTest
{
	private static Map<Skill, SkillProgress> buildProgress(Map<Skill, Integer> xpOverrides, XpGoal goal)
	{
		Map<Skill, SkillProgress> map = new EnumMap<>(Skill.class);
		for (Skill skill : SkillProgress.TRACKED_SKILLS)
		{
			map.put(skill, SkillProgress.forSkill(skill, xpOverrides.getOrDefault(skill, 0), goal));
		}
		return map;
	}

	@Test
	public void originalPreservesTrackedSkillOrder()
	{
		Map<Skill, Integer> xp = new EnumMap<>(Skill.class);
		xp.put(Skill.FARMING, 50_000_000);
		xp.put(Skill.SLAYER, 10_000_000);

		List<Skill> sorted = SkillSortOrder.ORIGINAL.sort(buildProgress(xp, XpGoal.LEVEL_99));

		assertEquals(SkillProgress.TRACKED_SKILLS, sorted);
	}

	@Test
	public void xpDescOrdersMostToLeastAndBreaksTiesByOriginalOrder()
	{
		Map<Skill, Integer> xp = new EnumMap<>(Skill.class);
		xp.put(Skill.ATTACK, 13_034_431);
		xp.put(Skill.RANGED, 13_034_431);
		xp.put(Skill.FARMING, 50_000_000);
		xp.put(Skill.SLAYER, 6_517_253);

		List<Skill> sorted = SkillSortOrder.XP_DESC.sort(buildProgress(xp, XpGoal.LEVEL_99));

		assertEquals(Skill.FARMING, sorted.get(0));
		assertEquals(Skill.ATTACK, sorted.get(1));
		assertEquals(Skill.RANGED, sorted.get(2));
		assertEquals(Skill.SLAYER, sorted.get(3));
		// Remaining 0-XP skills stay in original order (Defence first after Attack)
		assertEquals(Skill.DEFENCE, sorted.get(4));
	}
}
