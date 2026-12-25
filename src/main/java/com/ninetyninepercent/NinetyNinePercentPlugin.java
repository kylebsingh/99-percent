package com.ninetyninepercent;

import com.google.inject.Provides;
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
		navButton = NavigationButton.builder()
			.tooltip("99 Percent")
			.icon(ImageUtil.loadImageResource(getClass(), "icon.png"))
			.priority(5)
			.panel(panel)
			.build();

		setSidebarVisible(config.showSidebar());
		clientThread.invokeLater(this::refreshPanel);
		log.debug("99 Percent started");
	}

	@Override
	protected void shutDown()
	{
		overlayManager.remove(tooltipOverlay);
		setSidebarVisible(false);
		panel = null;
		navButton = null;
		log.debug("99 Percent stopped");
	}

	@Subscribe
	public void onGameStateChanged(GameStateChanged event)
	{
		if (event.getGameState() == GameState.LOGGED_IN || event.getGameState() == GameState.LOGIN_SCREEN)
		{
			refreshPanel();
		}
	}

	@Subscribe
	public void onStatChanged(StatChanged event)
	{
		if (SkillProgress.isTrackedSkill(event.getSkill()))
		{
			refreshPanel();
		}
	}

	@Subscribe
	public void onConfigChanged(ConfigChanged event)
	{
		if (!NinetyNinePercentConfig.GROUP.equals(event.getGroup()))
		{
			return;
		}

		if ("showSidebar".equals(event.getKey()))
		{
			setSidebarVisible(config.showSidebar());
		}
		clientThread.invokeLater(this::refreshPanel);
	}

	private void setSidebarVisible(boolean visible)
	{
		if (navButton == null || visible == navButtonAdded)
		{
			return;
		}
		if (visible)
		{
			clientToolbar.addNavigation(navButton);
		}
		else
		{
			clientToolbar.removeNavigation(navButton);
		}
		navButtonAdded = visible;
	}

	private void refreshPanel()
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

		Map<Skill, Integer> snapshot = new EnumMap<>(Skill.class);
		for (Skill skill : SkillProgress.TRACKED_SKILLS)
		{
			snapshot.put(skill, client.getSkillExperience(skill));
		}
		SwingUtilities.invokeLater(() -> targetPanel.update(snapshot, goal, decimals));
	}

	@Provides
	NinetyNinePercentConfig provideConfig(ConfigManager configManager)
	{
		return configManager.getConfig(NinetyNinePercentConfig.class);
	}
}
