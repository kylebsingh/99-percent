package com.ninetyninepercent;

import java.awt.Dimension;
import java.awt.Graphics2D;
import java.util.Map;
import javax.inject.Inject;
import net.runelite.api.Client;
import net.runelite.api.Point;
import net.runelite.api.Skill;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.widgets.Widget;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayLayer;
import net.runelite.client.ui.overlay.OverlayPosition;
import net.runelite.client.ui.overlay.tooltip.Tooltip;
import net.runelite.client.ui.overlay.tooltip.TooltipManager;

/**
 * Adds percentage progress tooltips when hovering skill tiles or Total Level in the Skills tab.
 * Exits early when the Skills tab is hidden or the cursor is outside its bounds.
 */
public class NinetyNinePercentTooltipOverlay extends Overlay
{
	private static final Map<Integer, Skill> STATS_WIDGET_TO_SKILL = Map.ofEntries(
		Map.entry(InterfaceID.Stats.ATTACK, Skill.ATTACK),
		Map.entry(InterfaceID.Stats.STRENGTH, Skill.STRENGTH),
		Map.entry(InterfaceID.Stats.DEFENCE, Skill.DEFENCE),
		Map.entry(InterfaceID.Stats.RANGED, Skill.RANGED),
		Map.entry(InterfaceID.Stats.PRAYER, Skill.PRAYER),
		Map.entry(InterfaceID.Stats.MAGIC, Skill.MAGIC),
		Map.entry(InterfaceID.Stats.RUNECRAFT, Skill.RUNECRAFT),
		Map.entry(InterfaceID.Stats.CONSTRUCTION, Skill.CONSTRUCTION),
		Map.entry(InterfaceID.Stats.HITPOINTS, Skill.HITPOINTS),
		Map.entry(InterfaceID.Stats.AGILITY, Skill.AGILITY),
		Map.entry(InterfaceID.Stats.HERBLORE, Skill.HERBLORE),
		Map.entry(InterfaceID.Stats.THIEVING, Skill.THIEVING),
		Map.entry(InterfaceID.Stats.CRAFTING, Skill.CRAFTING),
		Map.entry(InterfaceID.Stats.FLETCHING, Skill.FLETCHING),
		Map.entry(InterfaceID.Stats.SLAYER, Skill.SLAYER),
		Map.entry(InterfaceID.Stats.HUNTER, Skill.HUNTER),
		Map.entry(InterfaceID.Stats.MINING, Skill.MINING),
		Map.entry(InterfaceID.Stats.SMITHING, Skill.SMITHING),
		Map.entry(InterfaceID.Stats.FISHING, Skill.FISHING),
		Map.entry(InterfaceID.Stats.COOKING, Skill.COOKING),
		Map.entry(InterfaceID.Stats.FIREMAKING, Skill.FIREMAKING),
		Map.entry(InterfaceID.Stats.WOODCUTTING, Skill.WOODCUTTING),
		Map.entry(InterfaceID.Stats.FARMING, Skill.FARMING),
		Map.entry(InterfaceID.Stats.SAILING, Skill.SAILING)
	);

	private final Client client;
	private final NinetyNinePercentConfig config;
	private final TooltipManager tooltipManager;

	@Inject
	public NinetyNinePercentTooltipOverlay(
		Client client,
		NinetyNinePercentConfig config,
		TooltipManager tooltipManager)
	{
		this.client = client;
		this.config = config;
		this.tooltipManager = tooltipManager;
		setPosition(OverlayPosition.DYNAMIC);
		setLayer(OverlayLayer.ABOVE_WIDGETS);
	}

	@Override
	public Dimension render(Graphics2D graphics)
	{
		if (!config.showTooltip() || client.isMenuOpen())
		{
			return null;
		}

		Point mouse = client.getMouseCanvasPosition();
		if (!isHovered(InterfaceID.Stats.UNIVERSE, mouse))
		{
			return null;
		}

		SkillProgress progress = computeHoveredProgress(mouse);
		if (progress != null)
		{
			tooltipManager.add(new Tooltip(progress.formatTooltipText(config.decimalPlaces())));
		}
		return null;
	}

	private SkillProgress computeHoveredProgress(Point mouse)
	{
		XpGoal goal = config.xpGoal();
		for (Map.Entry<Integer, Skill> entry : STATS_WIDGET_TO_SKILL.entrySet())
		{
			if (isHovered(entry.getKey(), mouse))
			{
				Skill skill = entry.getValue();
				return SkillProgress.forSkill(skill, client.getSkillExperience(skill), goal);
			}
		}
		if (isHovered(InterfaceID.Stats.TOTAL, mouse))
		{
			return SkillProgress.forOverall(client::getSkillExperience, goal);
		}
		return null;
	}

	private boolean isHovered(int widgetId, Point mouse)
	{
		Widget widget = client.getWidget(widgetId);
		return widget != null && !widget.isHidden() && widget.getBounds().contains(mouse.getX(), mouse.getY());
	}
}
