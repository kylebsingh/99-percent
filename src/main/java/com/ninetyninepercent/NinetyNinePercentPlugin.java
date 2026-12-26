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
import net.runelite.client.util.ImageUtil;

/**
 * Entry point for the 99 Percent RuneLite plugin.
 * Registers the sidebar progress panel and refreshes it on login, stat updates, and config changes.
 */
@Slf4j
@PluginDescriptor(
	name = "99 Percent",
	description = "Displays % progress to 99 or 200M XP in a sidebar panel",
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
	private ConfigManager configManager;

	@Inject
	private SkillIconManager skillIconManager;

	@Inject
	private NinetyNinePercentConfig config;

	private volatile NinetyNinePercentPanel panel;
	private NavigationButton navButton;

	@Override
	protected void startUp()
	{
		panel = new NinetyNinePercentPanel(
			skillIconManager,
			order -> {
				if (panel != null)
				{
					configManager.setConfiguration(
						NinetyNinePercentConfig.GROUP,
						NinetyNinePercentConfig.SORT_ORDER_KEY,
						order
					);
				}
			}
		);
		navButton = NavigationButton.builder()
			.tooltip("99 Percent")
			.icon(ImageUtil.loadImageResource(getClass(), "icon.png"))
			.priority(5)
			.panel(panel)
			.build();

		clientToolbar.addNavigation(navButton);
		scheduleRefresh();
		log.debug("99 Percent started");
	}

	@Override
	protected void shutDown()
	{
		if (navButton != null)
		{
			clientToolbar.removeNavigation(navButton);
		}
		NinetyNinePercentPanel activePanel = panel;
		panel = null;
		if (activePanel != null)
		{
			if (SwingUtilities.isEventDispatchThread())
			{
				activePanel.dispose();
			}
			else
			{
				SwingUtilities.invokeLater(activePanel::dispose);
			}
		}
		navButton = null;
		log.debug("99 Percent stopped");
	}

	@Subscribe
	public void onGameStateChanged(GameStateChanged event)
	{
		if (event.getGameState() == GameState.LOGGED_IN || event.getGameState() == GameState.LOGIN_SCREEN)
		{
			refreshPanel(panel);
		}
	}

	@Subscribe
	public void onStatChanged(StatChanged event)
	{
		if (SkillProgress.isTrackedSkill(event.getSkill()))
		{
			refreshPanel(panel);
		}
	}

	@Subscribe
	public void onConfigChanged(ConfigChanged event)
	{
		if (NinetyNinePercentConfig.GROUP.equals(event.getGroup()))
		{
			scheduleRefresh();
		}
	}

	private void scheduleRefresh()
	{
		NinetyNinePercentPanel targetPanel = panel;
		if (targetPanel != null)
		{
			clientThread.invokeLater(() -> refreshPanel(targetPanel));
		}
	}

	private void refreshPanel(NinetyNinePercentPanel targetPanel)
	{
		if (targetPanel == null || panel != targetPanel)
		{
			return;
		}

		XpGoal goal = config.xpGoal();
		int decimals = config.decimalPlaces();
		SkillSortOrder sortOrder = config.sortOrder();
		if (!isSessionActive(client.getGameState()))
		{
			SwingUtilities.invokeLater(() -> {
				if (panel == targetPanel)
				{
					targetPanel.showLoggedOut(goal, decimals, sortOrder);
				}
			});
			return;
		}

		Map<Skill, Integer> snapshot = new EnumMap<>(Skill.class);
		for (Skill skill : SkillProgress.TRACKED_SKILLS)
		{
			snapshot.put(skill, client.getSkillExperience(skill));
		}
		SwingUtilities.invokeLater(() -> {
			if (panel == targetPanel)
			{
				targetPanel.update(snapshot, goal, decimals, sortOrder);
			}
		});
	}

	private static boolean isSessionActive(GameState state)
	{
		return state == GameState.LOGGED_IN
			|| state == GameState.LOADING
			|| state == GameState.HOPPING
			|| state == GameState.CONNECTION_LOST;
	}

	@Provides
	NinetyNinePercentConfig provideConfig(ConfigManager configManager)
	{
		return configManager.getConfig(NinetyNinePercentConfig.class);
	}
}
