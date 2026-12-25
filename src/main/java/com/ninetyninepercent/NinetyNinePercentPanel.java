package com.ninetyninepercent;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.image.BufferedImage;
import java.util.EnumMap;
import java.util.Map;
import javax.swing.Box;
import javax.swing.BoxLayout;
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
 * Pre-allocates one row per tracked skill and updates labels in place on the Swing EDT.
 */
public class NinetyNinePercentPanel extends PluginPanel
{
	private static final int PROGRESS_BAR_SCALE = 10_000;

	private final JLabel goalLabel = new JLabel();
	private final JLabel overallPercentLabel = new JLabel();
	private final JLabel completedCountLabel = new JLabel();
	private final ProgressBar overallBar = new ProgressBar();
	private final Map<Skill, SkillRow> skillRows = new EnumMap<>(Skill.class);

	public NinetyNinePercentPanel(SkillIconManager skillIconManager)
	{
		setLayout(new BorderLayout(0, 8));
		setBorder(new EmptyBorder(10, 10, 10, 10));
		setBackground(ColorScheme.DARK_GRAY_COLOR);

		add(buildHeaderPanel(), BorderLayout.NORTH);
		add(buildSkillsListPanel(skillIconManager), BorderLayout.CENTER);
	}

	private JPanel buildHeaderPanel()
	{
		JPanel header = new JPanel();
		header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
		header.setBackground(ColorScheme.DARKER_GRAY_COLOR);
		header.setBorder(new EmptyBorder(8, 8, 8, 8));

		JPanel titleRow = new JPanel(new BorderLayout());
		titleRow.setOpaque(false);

		JLabel titleLabel = new JLabel("99 Percent");
		titleLabel.setFont(FontManager.getRunescapeBoldFont());
		titleLabel.setForeground(Color.WHITE);

		goalLabel.setFont(FontManager.getRunescapeSmallFont());
		goalLabel.setForeground(ColorScheme.BRAND_ORANGE);
		goalLabel.setHorizontalAlignment(SwingConstants.RIGHT);

		titleRow.add(titleLabel, BorderLayout.WEST);
		titleRow.add(goalLabel, BorderLayout.EAST);

		JPanel summaryRow = new JPanel(new BorderLayout());
		summaryRow.setOpaque(false);

		overallPercentLabel.setFont(FontManager.getRunescapeBoldFont());
		overallPercentLabel.setForeground(Color.WHITE);

		completedCountLabel.setFont(FontManager.getRunescapeSmallFont());
		completedCountLabel.setForeground(ColorScheme.LIGHT_GRAY_COLOR);
		completedCountLabel.setHorizontalAlignment(SwingConstants.RIGHT);

		summaryRow.add(overallPercentLabel, BorderLayout.WEST);
		summaryRow.add(completedCountLabel, BorderLayout.EAST);

		overallBar.setMaximumValue(PROGRESS_BAR_SCALE);
		overallBar.setForeground(ColorScheme.BRAND_ORANGE);
		overallBar.setBackground(ColorScheme.DARK_GRAY_COLOR);
		overallBar.setPreferredSize(new Dimension(0, 14));

		header.add(titleRow);
		header.add(Box.createVerticalStrut(6));
		header.add(summaryRow);
		header.add(Box.createVerticalStrut(4));
		header.add(overallBar);
		return header;
	}

	private JPanel buildSkillsListPanel(SkillIconManager skillIconManager)
	{
		JPanel listPanel = new JPanel(new GridBagLayout());
		listPanel.setBackground(ColorScheme.DARK_GRAY_COLOR);

		GridBagConstraints gbc = new GridBagConstraints();
		gbc.gridx = 0;
		gbc.weightx = 1.0;
		gbc.fill = GridBagConstraints.HORIZONTAL;
		gbc.insets = new Insets(0, 0, 4, 0);

		int rowIndex = 0;
		for (Skill skill : SkillProgress.TRACKED_SKILLS)
		{
			SkillRow row = new SkillRow(skill, skillIconManager.getSkillImage(skill, true));
			skillRows.put(skill, row);
			gbc.gridy = rowIndex++;
			listPanel.add(row, gbc);
		}

		return listPanel;
	}

	public void updateAll(Map<Skill, Integer> skillExperiences, XpGoal goal, int decimalPlaces)
	{
		int completed = 0;
		for (Skill skill : SkillProgress.TRACKED_SKILLS)
		{
			int xp = skillExperiences.getOrDefault(skill, 0);
			SkillProgress progress = SkillProgress.forSkill(skill, xp, goal);
			if (progress.isComplete())
			{
				completed++;
			}
			SkillRow row = skillRows.get(skill);
			if (row != null)
			{
				row.update(progress, decimalPlaces);
			}
		}

		SkillProgress overall = SkillProgress.forOverall(skillExperiences, goal);
		updateHeader(overall, completed, decimalPlaces);
	}

	public void updateSkill(Skill skill, int xp, Map<Skill, Integer> allExperiences, XpGoal goal, int decimalPlaces)
	{
		SkillRow row = skillRows.get(skill);
		if (row != null)
		{
			row.update(SkillProgress.forSkill(skill, xp, goal), decimalPlaces);
		}

		int completed = 0;
		for (Skill tracked : SkillProgress.TRACKED_SKILLS)
		{
			if (allExperiences.getOrDefault(tracked, 0) >= goal.getTargetXp())
			{
				completed++;
			}
		}
		updateHeader(SkillProgress.forOverall(allExperiences, goal), completed, decimalPlaces);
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

	private void updateHeader(SkillProgress overall, int completedCount, int decimalPlaces)
	{
		goalLabel.setText("Goal: " + overall.getGoal().getDisplayName());
		overallPercentLabel.setText(overall.formatPercent(decimalPlaces));
		completedCountLabel.setText(completedCount + " / " + SkillProgress.TRACKED_SKILLS.size());
		overallBar.setValue(toBarValue(overall));
		overallBar.setForeground(
			overall.isComplete() ? ColorScheme.PROGRESS_COMPLETE_COLOR : ColorScheme.BRAND_ORANGE
		);
		overallBar.setToolTipText(buildHtmlTooltip(overall, decimalPlaces));
	}

	private static int toBarValue(SkillProgress progress)
	{
		return (int) Math.round((progress.getPercentage() / 100.0) * PROGRESS_BAR_SCALE);
	}

	private static String buildHtmlTooltip(SkillProgress progress, int decimalPlaces)
	{
		StringBuilder sb = new StringBuilder("<html>");
		sb.append(progress.getLabel())
			.append(": ")
			.append(progress.formatPercent(decimalPlaces))
			.append(" to ")
			.append(progress.getGoal().getShortLabel())
			.append("<br>XP: ")
			.append(SkillProgress.formatXp(progress.getCurrentXp()))
			.append(" / ")
			.append(SkillProgress.formatXp(progress.getTargetXp()));
		if (!progress.isComplete())
		{
			sb.append("<br>Remaining: ")
				.append(SkillProgress.formatXp(progress.getRemainingXp()))
				.append(" XP");
		}
		sb.append("</html>");
		return sb.toString();
	}

	private static final class SkillRow extends JPanel
	{
		private final Skill skill;
		private final JLabel percentLabel = new JLabel();
		private final ProgressBar progressBar = new ProgressBar();

		SkillRow(Skill skill, BufferedImage icon)
		{
			this.skill = skill;
			setLayout(new BorderLayout(6, 2));
			setBackground(ColorScheme.DARKER_GRAY_COLOR);
			setBorder(new EmptyBorder(5, 6, 5, 6));

			JLabel iconLabel = new JLabel(new ImageIcon(icon));
			iconLabel.setPreferredSize(new Dimension(20, 20));
			add(iconLabel, BorderLayout.WEST);

			JPanel rightPanel = new JPanel(new BorderLayout(0, 3));
			rightPanel.setOpaque(false);

			JPanel topRow = new JPanel(new BorderLayout());
			topRow.setOpaque(false);

			JLabel nameLabel = new JLabel(skill.getName());
			nameLabel.setFont(FontManager.getRunescapeSmallFont());
			nameLabel.setForeground(Color.WHITE);

			percentLabel.setFont(FontManager.getRunescapeSmallFont());
			percentLabel.setForeground(ColorScheme.LIGHT_GRAY_COLOR);
			percentLabel.setHorizontalAlignment(SwingConstants.RIGHT);

			topRow.add(nameLabel, BorderLayout.WEST);
			topRow.add(percentLabel, BorderLayout.EAST);

			progressBar.setMaximumValue(PROGRESS_BAR_SCALE);
			progressBar.setBackground(ColorScheme.DARK_GRAY_COLOR);
			progressBar.setPreferredSize(new Dimension(0, 8));

			rightPanel.add(topRow, BorderLayout.NORTH);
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
			setToolTipText(buildHtmlTooltip(progress, decimalPlaces));
		}

		void reset(int decimalPlaces)
		{
			SkillProgress zero = SkillProgress.forSkill(skill, 0, XpGoal.LEVEL_99);
			percentLabel.setText(zero.formatPercent(decimalPlaces));
			percentLabel.setForeground(ColorScheme.LIGHT_GRAY_COLOR);
			progressBar.setValue(0);
			progressBar.setForeground(SkillColor.find(skill).getColor());
			setToolTipText(null);
		}
	}
}
