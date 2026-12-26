package com.ninetyninepercent;

import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;
import net.runelite.api.Skill;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class SkillProgressTest
{
	private static final int XP_FOR_99 = 13_034_431;
	private static final int XP_FOR_92 = 6_517_253;
	private static final int XP_FOR_200M = 200_000_000;

	@Test
	public void level92IsHalfwayTo99()
	{
		SkillProgress progress = SkillProgress.forSkill(Skill.WOODCUTTING, XP_FOR_92, XpGoal.LEVEL_99);

		assertFalse(progress.isComplete());
		assertEquals("50.00%", progress.formatPercent(2));
		assertEquals(XP_FOR_99 - XP_FOR_92, progress.getRemainingXp());
	}

	@Test
	public void oneXpShyOf99DoesNotRoundUpTo100Percent()
	{
		SkillProgress progress = SkillProgress.forSkill(Skill.SLAYER, XP_FOR_99 - 1, XpGoal.LEVEL_99);

		assertFalse(progress.isComplete());
		assertEquals(1L, progress.getRemainingXp());
		assertEquals("99%", progress.formatPercent(0));
		assertEquals("99.99%", progress.formatPercent(2));
		assertEquals("99.9999%", progress.formatPercent(4));
	}

	@Test
	public void xpAtOrAboveGoalReports100PercentAndZeroRemaining()
	{
		SkillProgress exact = SkillProgress.forSkill(Skill.MAGIC, XP_FOR_99, XpGoal.LEVEL_99);
		SkillProgress over = SkillProgress.forSkill(Skill.MAGIC, 50_000_000, XpGoal.LEVEL_99);

		assertTrue(exact.isComplete());
		assertEquals("100.00%", exact.formatPercent(2));
		assertEquals(0L, exact.getRemainingXp());

		assertTrue(over.isComplete());
		assertEquals("100.00%", over.formatPercent(2));
		assertEquals(0L, over.getRemainingXp());
	}

	@Test
	public void twoHundredMillionGoalTracksProgressPast99()
	{
		SkillProgress progress = SkillProgress.forSkill(Skill.FARMING, 50_000_000, XpGoal.MAX_200M);

		assertFalse(progress.isComplete());
		assertEquals("25.00%", progress.formatPercent(2));
		assertEquals(150_000_000L, progress.getRemainingXp());
	}

	@Test
	public void overallProgressCapsEachSkillAtGoalTarget()
	{
		Map<Skill, Integer> xp = new EnumMap<>(Skill.class);
		xp.put(Skill.COOKING, XP_FOR_200M);

		SkillProgress overall = SkillProgress.forOverall(xp, XpGoal.LEVEL_99);

		assertEquals(XP_FOR_99, overall.getCurrentXp());
		assertEquals((long) XP_FOR_99 * SkillProgress.TRACKED_SKILLS.size(), overall.getTargetXp());
		assertFalse(overall.isComplete());
		// 1 of 24 skills complete -> 4.1666...% floored to 4.16%
		assertEquals("4.16%", overall.formatPercent(2));
	}

	@Test
	public void overall200MHandlesLongTotalWithoutOverflow()
	{
		Map<Skill, Integer> xp = new EnumMap<>(Skill.class);
		for (Skill skill : SkillProgress.TRACKED_SKILLS)
		{
			xp.put(skill, XP_FOR_200M);
		}

		SkillProgress overall = SkillProgress.forOverall(xp, XpGoal.MAX_200M);

		assertTrue(overall.isComplete());
		assertEquals((long) XP_FOR_200M * SkillProgress.TRACKED_SKILLS.size(), overall.getTargetXp());
		assertEquals(0L, overall.getRemainingXp());
		assertEquals("100.00%", overall.formatPercent(2));
	}

	@Test
	public void negativeAndMissingXpClampToZero()
	{
		SkillProgress single = SkillProgress.forSkill(Skill.ATTACK, -500, XpGoal.LEVEL_99);
		SkillProgress overall = SkillProgress.forOverall(Collections.emptyMap(), XpGoal.LEVEL_99);

		assertEquals("0.00%", single.formatPercent(2));
		assertEquals(XP_FOR_99, single.getRemainingXp());
		assertEquals("0.00%", overall.formatPercent(2));
	}

	@Test
	public void htmlTooltipShowsRemainingOnlyWhenIncomplete()
	{
		SkillProgress incomplete = SkillProgress.forSkill(Skill.MINING, XP_FOR_92, XpGoal.LEVEL_99);
		SkillProgress complete = SkillProgress.forSkill(Skill.MINING, XP_FOR_99, XpGoal.LEVEL_99);

		assertEquals(
			"<html>Mining: 50.00% to 99<br>XP: 6,517,253 / 13,034,431<br>Remaining: 6,517,178 XP</html>",
			incomplete.formatHtmlTooltip(2)
		);
		assertEquals(
			"<html>Mining: 100.00% to 99<br>XP: 13,034,431 / 13,034,431</html>",
			complete.formatHtmlTooltip(2)
		);
	}

	@Test
	public void decimalPlacesClampToSupportedRange()
	{
		SkillProgress progress = SkillProgress.forSkill(Skill.FISHING, XP_FOR_92, XpGoal.LEVEL_99);

		assertEquals("50%", progress.formatPercent(-2));
		assertEquals("50.0002%", progress.formatPercent(10));
	}

	@Test
	public void barValueFloorsIncompleteProgressBelowFullScale()
	{
		SkillProgress zero = SkillProgress.forSkill(Skill.ATTACK, 0, XpGoal.LEVEL_99);
		SkillProgress shy99 = SkillProgress.forSkill(Skill.SLAYER, XP_FOR_99 - 1, XpGoal.LEVEL_99);
		SkillProgress shy200m = SkillProgress.forSkill(Skill.FARMING, XP_FOR_200M - 10_000, XpGoal.MAX_200M);
		SkillProgress complete99 = SkillProgress.forSkill(Skill.SLAYER, XP_FOR_99, XpGoal.LEVEL_99);

		Map<Skill, Integer> nearlyAll200m = new EnumMap<>(Skill.class);
		for (Skill skill : SkillProgress.TRACKED_SKILLS)
		{
			nearlyAll200m.put(skill, XP_FOR_200M);
		}
		nearlyAll200m.put(Skill.ATTACK, XP_FOR_200M - 1);
		SkillProgress overallShy200m = SkillProgress.forOverall(nearlyAll200m, XpGoal.MAX_200M);

		assertEquals(0, zero.toBarValue(10_000));
		assertEquals(0, shy99.toBarValue(0));
		assertEquals(0, shy99.toBarValue(-10));
		assertEquals(9_999, shy99.toBarValue(10_000));
		assertEquals(9_999, shy200m.toBarValue(10_000));
		assertEquals(10_000, complete99.toBarValue(10_000));
		assertEquals(Integer.MAX_VALUE - 1, overallShy200m.toBarValue(Integer.MAX_VALUE));
	}

	@Test
	public void countCompletedCountsSkillsAtOrAboveGoal()
	{
		Map<Skill, Integer> xp = new EnumMap<>(Skill.class);
		xp.put(Skill.ATTACK, XP_FOR_99 - 1);
		xp.put(Skill.STRENGTH, XP_FOR_99);
		xp.put(Skill.FARMING, XP_FOR_200M);

		assertEquals(2, SkillProgress.countCompleted(xp, XpGoal.LEVEL_99));
		assertEquals(1, SkillProgress.countCompleted(xp, XpGoal.MAX_200M));
		assertEquals(0, SkillProgress.countCompleted(Collections.emptyMap(), XpGoal.LEVEL_99));
	}
}
