package com.ninetyninepercent;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.math.RoundingMode;
import java.text.NumberFormat;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;
import lombok.Value;
import net.runelite.api.Skill;

/**
 * Immutable progress snapshot toward an {@link XpGoal} for a single skill or overall total.
 * Owns XP clamping, per-skill capping for overall progress, and floor-rounded formatting.
 */
@Value
public class SkillProgress
{
	public static final int MIN_DECIMAL_PLACES = 0;
	public static final int MAX_DECIMAL_PLACES = 4;

	public static final List<Skill> TRACKED_SKILLS = Collections.unmodifiableList(
		Arrays.stream(Skill.values())
			.filter(skill -> !"OVERALL".equals(skill.name()))
			.collect(Collectors.toList())
	);

	String label;
	XpGoal goal;
	long currentXp;
	long targetXp;
	long remainingXp;

	public static boolean isTrackedSkill(Skill skill)
	{
		return skill != null && !"OVERALL".equals(skill.name());
	}

	public static SkillProgress forSkill(Skill skill, int xp, XpGoal goal)
	{
		long safeXp = Math.max(0L, xp);
		long target = goal.getTargetXp();
		long remaining = Math.max(0L, target - safeXp);
		return new SkillProgress(skill.getName(), goal, safeXp, target, remaining);
	}

	public static SkillProgress forOverall(Map<Skill, Integer> skillExperiences, XpGoal goal)
	{
		long targetPerSkill = goal.getTargetXp();
		long cappedTotal = 0L;
		for (Skill skill : TRACKED_SKILLS)
		{
			long safeXp = Math.max(0L, skillExperiences.getOrDefault(skill, 0));
			cappedTotal += Math.min(safeXp, targetPerSkill);
		}
		long totalTarget = goal.getTotalTargetXp(TRACKED_SKILLS.size());
		long remaining = Math.max(0L, totalTarget - cappedTotal);
		return new SkillProgress("Total", goal, cappedTotal, totalTarget, remaining);
	}

	public static int countCompleted(Map<Skill, Integer> skillExperiences, XpGoal goal)
	{
		int target = goal.getTargetXp();
		int completed = 0;
		for (Skill skill : TRACKED_SKILLS)
		{
			if (skillExperiences.getOrDefault(skill, 0) >= target)
			{
				completed++;
			}
		}
		return completed;
	}

	public boolean isComplete()
	{
		return remainingXp == 0L;
	}

	public int toBarValue(int scale)
	{
		if (scale <= 0)
		{
			return 0;
		}
		if (isComplete())
		{
			return scale;
		}
		int scaled = BigInteger.valueOf(Math.min(currentXp, targetXp))
			.multiply(BigInteger.valueOf(scale))
			.divide(BigInteger.valueOf(targetXp))
			.intValue();
		return Math.min(scale - 1, scaled);
	}

	public String formatPercent(int decimalPlaces)
	{
		int scale = Math.max(MIN_DECIMAL_PLACES, Math.min(MAX_DECIMAL_PLACES, decimalPlaces));
		if (isComplete())
		{
			return BigDecimal.valueOf(100).setScale(scale, RoundingMode.UNNECESSARY).toPlainString() + "%";
		}

		// Floor so a skill 1 XP shy of the goal never rounds up to 100%.
		return BigDecimal.valueOf(Math.min(currentXp, targetXp))
			.multiply(BigDecimal.valueOf(100))
			.divide(BigDecimal.valueOf(targetXp), scale, RoundingMode.DOWN)
			.toPlainString() + "%";
	}

	public String formatHtmlTooltip(int decimalPlaces)
	{
		String body = label + ": " + formatPercent(decimalPlaces) + " to " + goal.getShortLabel()
			+ "<br>XP: " + formatXp(currentXp) + " / " + formatXp(targetXp);
		if (!isComplete())
		{
			body += "<br>Remaining: " + formatXp(remainingXp) + " XP";
		}
		return "<html>" + body + "</html>";
	}

	public static String formatXp(long xp)
	{
		return NumberFormat.getIntegerInstance(Locale.US).format(xp);
	}
}
