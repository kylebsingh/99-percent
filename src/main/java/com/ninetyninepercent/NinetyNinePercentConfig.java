package com.ninetyninepercent;

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;
import net.runelite.client.config.Range;

/**
 * User configuration for the 99 Percent plugin.
 * Controls the target XP milestone and decimal precision shown in the sidebar panel.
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
}
