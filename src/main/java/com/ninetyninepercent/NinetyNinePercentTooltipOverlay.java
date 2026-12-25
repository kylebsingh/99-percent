package com.ninetyninepercent;

import java.awt.Dimension;
import java.awt.Graphics2D;
import java.util.EnumMap;
import java.util.LinkedHashMap;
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
 * Maps gameval {@link InterfaceID.Stats} component IDs to skills and exits early when the tab is hidden or not hovered.
 */
public class NinetyNinePercentTooltipOverlay extends Overlay
{
	private static final Map<Integer, Skill> STATS_WIDGET_TO_SKILL = buildStatsWidgetMap();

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

		Widget statsContainer = client.getWidget(InterfaceID.Stats.UNIVERSE);
		if (statsContainer == null || statsContainer.isHidden())
		{
			return null;
		}

		Point mouse = client.getMouseCanvasPosition();
		if (!statsContainer.getBounds().contains(mouse.getX(), mouse.getY()))
		{
			return null;
		}

		SkillProgress progress = computeHoveredProgress(mouse);
		if (progress == null)
		{
			return null;
		}

		tooltipManager.add(new Tooltip(progress.formatTooltipText(config.decimalPlaces())));
		return null;
	}

	private SkillProgress computeHoveredProgress(Point mouse)
	{
		XpGoal goal = config.xpGoal();
		for (Map.Entry<Integer, Skill> entry : STATS_WIDGET_TO_SKILL.entrySet())
		{
			Widget widget = client.getWidget(entry.getKey());
			if (widget != null && !widget.isHidden() && widget.getBounds().contains(mouse.getX(), mouse.getY()))
			{
				Skill skill = entry.getValue();
				return SkillProgress.forSkill(skill, client.getSkillExperience(skill), goal);
			}
		}

		Widget totalWidget = client.getWidget(InterfaceID.Stats.TOTAL);
		if (totalWidget != null && !totalWidget.isHidden() && totalWidget.getBounds().contains(mouse.getX(), mouse.getY()))
		{
			Map<Skill, Integer> experiences = new EnumMap<>(Skill.class);
			for (Skill tracked : SkillProgress.TRACKED_SKILLS)
			{
				experiences.put(tracked, client.getSkillExperience(tracked));
			}
			return SkillProgress.forOverall(experiences, goal);
		}
		return null;
	}

	private static Map<Integer, Skill> buildStatsWidgetMap()
	{
		Map<Integer, Skill> map = new LinkedHashMap<>();
		map.put(InterfaceID.Stats.ATTACK, Skill.ATTACK);
		map.put(InterfaceID.Stats.STRENGTH, Skill.STRENGTH);
		map.put(InterfaceID.Stats.DEFENCE, Skill.DEFENCE);
		map.put(InterfaceID.Stats.RANGED, Skill.RANGED);
		map.put(InterfaceID.Stats.PRAYER, Skill.PRAYER);
		map.put(InterfaceID.Stats.MAGIC, Skill.MAGIC);
		map.put(InterfaceID.Stats.RUNECRAFT, Skill.RUNECRAFT);
		map.put(InterfaceID.Stats.CONSTRUCTION, Skill.CONSTRUCTION);
		map.put(InterfaceID.Stats.HITPOINTS, Skill.HITPOINTS);
		map.put(InterfaceID.Stats.AGILITY, Skill.AGILITY);
		map.put(InterfaceID.Stats.HERBLORE, Skill.HERBLORE);
		map.put(InterfaceID.Stats.THIEVING, Skill.THIEVING);
		map.put(InterfaceID.Stats.CRAFTING, Skill.CRAFTING);
		map.put(InterfaceID.Stats.FLETCHING, Skill.FLETCHING);
		map.put(InterfaceID.Stats.SLAYER, Skill.SLAYER);
		map.put(InterfaceID.Stats.HUNTER, Skill.HUNTER);
		map.put(InterfaceID.Stats.MINING, Skill.MINING);
		map.put(InterfaceID.Stats.SMITHING, Skill.SMITHING);
		map.put(InterfaceID.Stats.FISHING, Skill.FISHING);
		map.put(InterfaceID.Stats.COOKING, Skill.COOKING);
		map.put(InterfaceID.Stats.FIREMAKING, Skill.FIREMAKING);
		map.put(InterfaceID.Stats.WOODCUTTING, Skill.WOODCUTTING);
		map.put(InterfaceID.Stats.FARMING, Skill.FARMING);
		map.put(InterfaceID.Stats.SAILING, Skill.SAILING);
		return map;
	}
}
