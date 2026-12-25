package com.ninetyninepercent;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.awt.image.BufferedImage;
import java.util.EnumMap;
import java.util.Map;
import javax.swing.ImageIcon;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;
import net.runelite.api.Skill;
import net.runelite.client.game.SkillIconManager;
import net.runelite.client.ui.ColorScheme;
import net.runelite.client.ui.FontManager;
import net.runelite.client.ui.PluginPanel;
import net.runelite.client.ui.SkillColor;
import net.runelite.client.ui.components.ProgressBar;

/**
 * RuneLite sidebar panel displaying overall completion and per-skill progress bars.
 * Pre-allocates one row per tracked skill and updates all values in place on the Swing EDT.
 */
public class NinetyNinePercentPanel extends PluginPanel
{
	private static final int PROGRESS_BAR_SCALE = 10_000;

	private final JLabel goalLabel = rightAlignedLabel(ColorScheme.BRAND_ORANGE);
	private final JLabel overallPercentLabel = new JLabel();
	private final JLabel completedCountLabel = rightAlignedLabel(ColorScheme.LIGHT_GRAY_COLOR);
	private final ProgressBar overallBar = createProgressBar(14);
	private final Map<Skill, SkillRow> skillRows = new EnumMap<>(Skill.class);

	public NinetyNinePercentPanel(SkillIconManager skillIconManager)
	{
		setLayout(new BorderLayout(0, 6));
		setBorder(new EmptyBorder(8, 8, 8, 8));
		setBackground(ColorScheme.DARK_GRAY_COLOR);

		add(buildHeaderPanel(), BorderLayout.NORTH);
		add(buildSkillsListPanel(skillIconManager), BorderLayout.CENTER);
	}

	private JPanel buildHeaderPanel()
	{
		JLabel titleLabel = new JLabel("99 Percent");
		titleLabel.setFont(FontManager.getRunescapeBoldFont());
		titleLabel.setForeground(Color.WHITE);

		overallPercentLabel.setFont(FontManager.getRunescapeBoldFont());
		overallPercentLabel.setForeground(Color.WHITE);
		overallBar.setForeground(ColorScheme.BRAND_ORANGE);

		JPanel header = new JPanel(new GridLayout(3, 1, 0, 4));
		header.setBackground(ColorScheme.DARKER_GRAY_COLOR);
		header.setBorder(new EmptyBorder(8, 8, 8, 8));
		header.add(row(titleLabel, goalLabel));
		header.add(row(overallPercentLabel, completedCountLabel));
		header.add(overallBar);
		return header;
	}

	private JPanel buildSkillsListPanel(SkillIconManager skillIconManager)
	{
		JPanel listPanel = new JPanel(new GridLayout(0, 1, 0, 3));
		listPanel.setBackground(ColorScheme.DARK_GRAY_COLOR);

		for (Skill skill : SkillProgress.TRACKED_SKILLS)
		{
			SkillRow row = new SkillRow(skill, skillIconManager.getSkillImage(skill, true));
			skillRows.put(skill, row);
			listPanel.add(row);
		}
		return listPanel;
	}

	public void update(Map<Skill, Integer> skillExperiences, XpGoal goal, int decimalPlaces)
	{
		int completed = 0;
		for (Skill skill : SkillProgress.TRACKED_SKILLS)
		{
			SkillProgress progress = SkillProgress.forSkill(skill, skillExperiences.getOrDefault(skill, 0), goal);
			if (progress.isComplete())
			{
				completed++;
			}
			skillRows.get(skill).update(progress, decimalPlaces);
		}

		SkillProgress overall = SkillProgress.forOverall(skillExperiences, goal);
		goalLabel.setText("Goal: " + goal.getDisplayName());
		overallPercentLabel.setText(overall.formatPercent(decimalPlaces));
		completedCountLabel.setText(completed + " / " + SkillProgress.TRACKED_SKILLS.size());
		overallBar.setValue(toBarValue(overall));
		overallBar.setForeground(
			overall.isComplete() ? ColorScheme.PROGRESS_COMPLETE_COLOR : ColorScheme.BRAND_ORANGE
		);
		overallBar.setToolTipText(overall.formatHtmlTooltip(decimalPlaces));
	}

	public void showLoggedOut(XpGoal goal, int decimalPlaces)
	{
		goalLabel.setText("Goal: " + goal.getDisplayName());
		overallPercentLabel.setText("--");
		completedCountLabel.setText("Log in to view");
		overallBar.setValue(0);
		overallBar.setToolTipText("Log in to view overall progress");

		for (SkillRow row : skillRows.values())
		{
			row.reset(decimalPlaces);
		}
	}

	private static JPanel row(JLabel left, JLabel right)
	{
		JPanel panel = new JPanel(new BorderLayout());
		panel.setOpaque(false);
		panel.add(left, BorderLayout.WEST);
		panel.add(right, BorderLayout.EAST);
		return panel;
	}

	private static JLabel rightAlignedLabel(Color color)
	{
		JLabel label = new JLabel();
		label.setFont(FontManager.getRunescapeSmallFont());
		label.setForeground(color);
		label.setHorizontalAlignment(SwingConstants.RIGHT);
		return label;
	}

	private static ProgressBar createProgressBar(int height)
	{
		ProgressBar bar = new ProgressBar();
		bar.setMaximumValue(PROGRESS_BAR_SCALE);
		bar.setBackground(ColorScheme.DARK_GRAY_COLOR);
		bar.setPreferredSize(new Dimension(0, height));
		return bar;
	}

	private static int toBarValue(SkillProgress progress)
	{
		return (int) Math.round((progress.getPercentage() / 100.0) * PROGRESS_BAR_SCALE);
	}

	private static final class SkillRow extends JPanel
	{
		private final Skill skill;
		private final JLabel percentLabel = rightAlignedLabel(ColorScheme.LIGHT_GRAY_COLOR);
		private final ProgressBar progressBar = createProgressBar(6);

		SkillRow(Skill skill, BufferedImage icon)
		{
			this.skill = skill;
			setLayout(new BorderLayout(6, 0));
			setBackground(ColorScheme.DARKER_GRAY_COLOR);
			setBorder(new EmptyBorder(4, 6, 4, 6));

			JLabel iconLabel = new JLabel(new ImageIcon(icon));
			iconLabel.setPreferredSize(new Dimension(18, 18));
			add(iconLabel, BorderLayout.WEST);

			JLabel nameLabel = new JLabel(skill.getName());
			nameLabel.setFont(FontManager.getRunescapeSmallFont());
			nameLabel.setForeground(Color.WHITE);

			JPanel rightPanel = new JPanel(new BorderLayout(0, 2));
			rightPanel.setOpaque(false);
			rightPanel.add(row(nameLabel, percentLabel), BorderLayout.NORTH);
			rightPanel.add(progressBar, BorderLayout.SOUTH);
			add(rightPanel, BorderLayout.CENTER);
		}

		void update(SkillProgress progress, int decimalPlaces)
		{
			percentLabel.setText(progress.formatPercent(decimalPlaces));
			percentLabel.setForeground(
				progress.isComplete() ? ColorScheme.PROGRESS_COMPLETE_COLOR : Color.WHITE
			);
			progressBar.setValue(toBarValue(progress));
			progressBar.setForeground(
				progress.isComplete() ? ColorScheme.PROGRESS_COMPLETE_COLOR : SkillColor.find(skill).getColor()
			);
			setToolTipText(progress.formatHtmlTooltip(decimalPlaces));
		}

		void reset(int decimalPlaces)
		{
			percentLabel.setText(SkillProgress.forSkill(skill, 0, XpGoal.LEVEL_99).formatPercent(decimalPlaces));
			percentLabel.setForeground(ColorScheme.LIGHT_GRAY_COLOR);
			progressBar.setValue(0);
			progressBar.setForeground(SkillColor.find(skill).getColor());
			setToolTipText(null);
		}
	}
}
