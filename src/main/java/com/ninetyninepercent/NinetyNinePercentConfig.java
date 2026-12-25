package com.ninetyninepercent;

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;
import net.runelite.client.config.Range;

/**
 * User configuration for the 99 Percent plugin.
 * Controls the per-skill XP milestone, decimal precision, and skill list sort order.
 */
@ConfigGroup(NinetyNinePercentConfig.GROUP)
public interface NinetyNinePercentConfig extends Config
{
	String GROUP = "ninetyninepercent";
	String SORT_ORDER_KEY = "sortOrder";

	@ConfigItem(
		keyName = "xpGoal",
		name = "Goal",
		description = "Target milestone used for per-skill progress bars",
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
		keyName = SORT_ORDER_KEY,
		name = "Sort Order",
		description = "Order in which skills are listed in the sidebar panel",
		position = 2
	)
	default SkillSortOrder sortOrder()
	{
		return SkillSortOrder.ORIGINAL;
	}
}
