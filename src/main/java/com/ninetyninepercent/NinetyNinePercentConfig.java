package com.ninetyninepercent;

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;
import net.runelite.client.config.Range;

/**
 * User configuration for the 99 Percent plugin.
 * Controls the target XP milestone, decimal precision, and which display surfaces are enabled.
 */
@ConfigGroup(NinetyNinePercentConfig.GROUP)
public interface NinetyNinePercentConfig extends Config
{
	String GROUP = "ninetyninepercent";

	@ConfigItem(
		keyName = "xpGoal",
		name = "Goal",
		description = "Target milestone used to calculate progress percentage",
		position = 0
	)
	default XpGoal xpGoal()
	{
		return XpGoal.LEVEL_99;
	}

	@Range(
		min = SkillProgress.MIN_DECIMAL_PLACES,
		max = SkillProgress.MAX_DECIMAL_PLACES
	)
	@ConfigItem(
		keyName = "decimalPlaces",
		name = "Decimal Places",
		description = "Number of decimal places shown in percentages (0-4)",
		position = 1
	)
	default int decimalPlaces()
	{
		return 2;
	}

	@ConfigItem(
		keyName = "showTooltip",
		name = "Show Skill Tooltip",
		description = "Display progress percentage when hovering a skill in the Skills tab",
		position = 2
	)
	default boolean showTooltip()
	{
		return true;
	}

	@ConfigItem(
		keyName = "showSidebar",
		name = "Show Sidebar Panel",
		description = "Display the 99 Percent progress overview in the RuneLite sidebar",
		position = 3
	)
	default boolean showSidebar()
	{
		return true;
	}
}
