package com.ninetyninepercent;

import com.google.inject.Provides;
import java.awt.image.BufferedImage;
import java.util.EnumMap;
import java.util.Map;
import javax.inject.Inject;
import javax.swing.SwingUtilities;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.Skill;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.StatChanged;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.events.ConfigChanged;
import net.runelite.client.game.SkillIconManager;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.ui.ClientToolbar;
import net.runelite.client.ui.NavigationButton;
import net.runelite.client.ui.overlay.OverlayManager;
import net.runelite.client.util.ImageUtil;

/**
 * Entry point for the 99 Percent RuneLite plugin.
 * Coordinates lifecycle registration for the Skills tab tooltip overlay and the sidebar progress panel.
 */
@Slf4j
@PluginDescriptor(
	name = "99 Percent",
	description = "Displays percentage progress to level 99 (or 200M XP) in skill tooltips and a sidebar panel",
	tags = {"xp", "skills", "99", "max", "progress", "percentage", "200m"}
)
public class NinetyNinePercentPlugin extends Plugin
{
	@Inject
	private Client client;

	@Inject
	private ClientThread clientThread;

	@Inject
	private ClientToolbar clientToolbar;

	@Inject
	private OverlayManager overlayManager;

	@Inject
	private SkillIconManager skillIconManager;

	@Inject
	private NinetyNinePercentConfig config;

	@Inject
	private NinetyNinePercentTooltipOverlay tooltipOverlay;

	private NinetyNinePercentPanel panel;
	private NavigationButton navButton;
	private boolean navButtonAdded;

	@Override
	protected void startUp()
	{
		overlayManager.add(tooltipOverlay);

		panel = new NinetyNinePercentPanel(skillIconManager);
		BufferedImage icon = ImageUtil.loadImageResource(getClass(), "icon.png");
		navButton = NavigationButton.builder()
			.tooltip("99 Percent")
			.icon(icon)
			.priority(5)
			.panel(panel)
			.build();

		if (config.showSidebar())
		{
			clientToolbar.addNavigation(navButton);
			navButtonAdded = true;
		}

		clientThread.invokeLater(this::refreshAllSkills);
		log.debug("99 Percent started");
	}

	@Override
	protected void shutDown()
	{
		overlayManager.remove(tooltipOverlay);
		if (navButtonAdded && navButton != null)
		{
			clientToolbar.removeNavigation(navButton);
			navButtonAdded = false;
		}
		panel = null;
		navButton = null;
		log.debug("99 Percent stopped");
	}

	@Subscribe
	public void onGameStateChanged(GameStateChanged event)
	{
		if (event.getGameState() == GameState.LOGGED_IN)
		{
			refreshAllSkills();
		}
		else if (event.getGameState() == GameState.LOGIN_SCREEN)
		{
			XpGoal goal = config.xpGoal();
			int decimals = config.decimalPlaces();
			NinetyNinePercentPanel targetPanel = panel;
			if (targetPanel != null)
			{
				SwingUtilities.invokeLater(() -> targetPanel.showLoggedOut(goal, decimals));
			}
		}
	}

	@Subscribe
	public void onStatChanged(StatChanged event)
	{
		Skill skill = event.getSkill();
		if (!SkillProgress.isTrackedSkill(skill) || panel == null)
		{
			return;
		}

		Map<Skill, Integer> snapshot = snapshotExperiences();
		XpGoal goal = config.xpGoal();
		int decimals = config.decimalPlaces();
		int xp = event.getXp();
		NinetyNinePercentPanel targetPanel = panel;
		SwingUtilities.invokeLater(() -> targetPanel.updateSkill(skill, xp, snapshot, goal, decimals));
	}

	@Subscribe
	public void onConfigChanged(ConfigChanged event)
	{
		if (!NinetyNinePercentConfig.GROUP.equals(event.getGroup()))
		{
			return;
		}

		if ("showSidebar".equals(event.getKey()) && navButton != null)
		{
			if (config.showSidebar() && !navButtonAdded)
			{
				clientToolbar.addNavigation(navButton);
				navButtonAdded = true;
			}
			else if (!config.showSidebar() && navButtonAdded)
			{
				clientToolbar.removeNavigation(navButton);
				navButtonAdded = false;
			}
		}

		clientThread.invokeLater(this::refreshAllSkills);
	}

	private void refreshAllSkills()
	{
		NinetyNinePercentPanel targetPanel = panel;
		if (targetPanel == null)
		{
			return;
		}

		XpGoal goal = config.xpGoal();
		int decimals = config.decimalPlaces();
		if (client.getGameState() != GameState.LOGGED_IN)
		{
			SwingUtilities.invokeLater(() -> targetPanel.showLoggedOut(goal, decimals));
			return;
		}

		Map<Skill, Integer> snapshot = snapshotExperiences();
		SwingUtilities.invokeLater(() -> targetPanel.updateAll(snapshot, goal, decimals));
	}

	private Map<Skill, Integer> snapshotExperiences()
	{
		Map<Skill, Integer> snapshot = new EnumMap<>(Skill.class);
		for (Skill skill : SkillProgress.TRACKED_SKILLS)
		{
			snapshot.put(skill, client.getSkillExperience(skill));
		}
		return snapshot;
	}

	@Provides
	NinetyNinePercentConfig provideConfig(ConfigManager configManager)
	{
		return configManager.getConfig(NinetyNinePercentConfig.class);
	}
}
