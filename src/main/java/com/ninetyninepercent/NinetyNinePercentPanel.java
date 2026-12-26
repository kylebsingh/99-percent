package com.ninetyninepercent;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.awt.event.ActionListener;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ImageIcon;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;
import javax.swing.border.MatteBorder;
import net.runelite.api.Skill;
import net.runelite.client.game.SkillIconManager;
import net.runelite.client.ui.ColorScheme;
import net.runelite.client.ui.FontManager;
import net.runelite.client.ui.PluginPanel;
import net.runelite.client.ui.SkillColor;
import net.runelite.client.ui.components.ProgressBar;

/**
 * RuneLite sidebar panel displaying dual overall progress bars (All 99s and 200M All)
 * and a sortable list of per-skill progress bars.
 */
public class NinetyNinePercentPanel extends PluginPanel
{
	private static final int PROGRESS_BAR_SCALE = 10_000;
	private static final Color GOAL_99_COLOR = ColorScheme.BRAND_ORANGE;
	private static final Color GOAL_200M_COLOR = new Color(77, 166, 255);

	private final OverallBarBlock all99sBar = new OverallBarBlock("All 99s", GOAL_99_COLOR);
	private final OverallBarBlock all200mBar = new OverallBarBlock("200M All", GOAL_200M_COLOR);
	private final JLabel skillsHeaderLabel = new JLabel();
	private final JComboBox<SkillSortOrder> sortCombo = new JComboBox<>(SkillSortOrder.values());
	private final JPanel listPanel = new JPanel(new GridLayout(0, 1, 0, 3));
	private final Map<Skill, SkillRow> skillRows = new EnumMap<>(Skill.class);

	private final ActionListener sortListener;
	private List<Skill> displayedOrder = new ArrayList<>();
	private boolean syncingSort;

	public NinetyNinePercentPanel(SkillIconManager skillIconManager, Consumer<SkillSortOrder> onSortSelected)
	{
		setLayout(new BorderLayout(0, 6));
		setBorder(new EmptyBorder(8, 8, 8, 8));
		setBackground(ColorScheme.DARK_GRAY_COLOR);

		sortListener = e -> {
			SkillSortOrder selected = sortCombo.getItemAt(sortCombo.getSelectedIndex());
			if (!syncingSort && selected != null)
			{
				onSortSelected.accept(selected);
			}
		};
		sortCombo.setFont(FontManager.getRunescapeSmallFont());
		sortCombo.setBackground(ColorScheme.DARKER_GRAY_COLOR);
		sortCombo.setForeground(Color.WHITE);
		sortCombo.setFocusable(false);
		sortCombo.setToolTipText("Sort skills");
		sortCombo.addActionListener(sortListener);

		JPanel topContainer = new JPanel(new BorderLayout(0, 6));
		topContainer.setOpaque(false);
		topContainer.add(buildHeaderPanel(), BorderLayout.CENTER);
		topContainer.add(buildSkillsToolbar(), BorderLayout.SOUTH);

		add(topContainer, BorderLayout.NORTH);
		add(buildSkillsListPanel(skillIconManager), BorderLayout.CENTER);
	}

	private JPanel buildHeaderPanel()
	{
		JLabel titleLabel = new JLabel("99 Percent");
		titleLabel.setFont(FontManager.getRunescapeBoldFont());
		titleLabel.setForeground(Color.WHITE);
		titleLabel.setAlignmentX(LEFT_ALIGNMENT);

		JPanel divider = new JPanel(null);
		divider.setOpaque(false);
		divider.setAlignmentX(LEFT_ALIGNMENT);
		divider.setBorder(new MatteBorder(1, 0, 0, 0, ColorScheme.MEDIUM_GRAY_COLOR));
		divider.setMinimumSize(new Dimension(0, 1));
		divider.setPreferredSize(new Dimension(0, 1));
		divider.setMaximumSize(new Dimension(Integer.MAX_VALUE, 1));

		JPanel header = new JPanel();
		header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
		header.setBackground(ColorScheme.DARKER_GRAY_COLOR);
		header.setBorder(new EmptyBorder(8, 8, 8, 8));
		header.add(titleLabel);
		header.add(verticalStrut(6));
		header.add(all99sBar);
		header.add(verticalStrut(6));
		header.add(divider);
		header.add(verticalStrut(6));
		header.add(all200mBar);
		return header;
	}

	private JPanel buildSkillsToolbar()
	{
		skillsHeaderLabel.setFont(FontManager.getRunescapeSmallFont());
		skillsHeaderLabel.setForeground(ColorScheme.LIGHT_GRAY_COLOR);

		JPanel toolbar = new JPanel(new BorderLayout(6, 0));
		toolbar.setOpaque(false);
		toolbar.add(skillsHeaderLabel, BorderLayout.WEST);
		toolbar.add(sortCombo, BorderLayout.EAST);
		return toolbar;
	}

	private JPanel buildSkillsListPanel(SkillIconManager skillIconManager)
	{
		listPanel.setBackground(ColorScheme.DARK_GRAY_COLOR);
		for (Skill skill : SkillProgress.TRACKED_SKILLS)
		{
			skillRows.put(skill, new SkillRow(skill, skillIconManager.getSkillImage(skill, true)));
		}
		applySkillOrder(SkillProgress.TRACKED_SKILLS);
		return listPanel;
	}

	public void update(
		Map<Skill, Integer> skillExperiences,
		XpGoal goal,
		int decimalPlaces,
		SkillSortOrder sortOrder)
	{
		syncSortDropdown(sortOrder);
		skillsHeaderLabel.setText("Skills (" + goal.getDisplayName() + ")");

		for (Skill skill : SkillProgress.TRACKED_SKILLS)
		{
			int xp = skillExperiences.getOrDefault(skill, 0);
			skillRows.get(skill).update(SkillProgress.forSkill(skill, xp, goal), decimalPlaces);
		}

		applySkillOrder(sortOrder.sort(skillExperiences));

		all99sBar.update(
			SkillProgress.forOverall(skillExperiences, XpGoal.LEVEL_99),
			SkillProgress.countCompleted(skillExperiences, XpGoal.LEVEL_99),
			decimalPlaces
		);
		all200mBar.update(
			SkillProgress.forOverall(skillExperiences, XpGoal.MAX_200M),
			SkillProgress.countCompleted(skillExperiences, XpGoal.MAX_200M),
			decimalPlaces
		);
	}

	public void showLoggedOut(XpGoal goal, int decimalPlaces, SkillSortOrder sortOrder)
	{
		syncSortDropdown(sortOrder);
		skillsHeaderLabel.setText("Skills (" + goal.getDisplayName() + ")");
		all99sBar.showLoggedOut();
		all200mBar.showLoggedOut();

		for (SkillRow row : skillRows.values())
		{
			row.reset(decimalPlaces);
		}
		applySkillOrder(SkillProgress.TRACKED_SKILLS);
	}

	public void dispose()
	{
		sortCombo.removeActionListener(sortListener);
	}

	private void syncSortDropdown(SkillSortOrder sortOrder)
	{
		if (sortCombo.getSelectedItem() == sortOrder)
		{
			return;
		}
		syncingSort = true;
		try
		{
			sortCombo.setSelectedItem(sortOrder);
		}
		finally
		{
			syncingSort = false;
		}
	}

	private void applySkillOrder(List<Skill> orderedSkills)
	{
		if (orderedSkills.equals(displayedOrder))
		{
			return;
		}
		displayedOrder = new ArrayList<>(orderedSkills);
		listPanel.removeAll();
		for (Skill skill : orderedSkills)
		{
			listPanel.add(skillRows.get(skill));
		}
		listPanel.revalidate();
		listPanel.repaint();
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

	private static JComponent verticalStrut(int height)
	{
		Dimension size = new Dimension(0, height);
		Box.Filler strut = new Box.Filler(size, size, new Dimension(Short.MAX_VALUE, height));
		strut.setAlignmentX(LEFT_ALIGNMENT);
		return strut;
	}

	private static final class OverallBarBlock extends JPanel
	{
		private final JLabel statsLabel = rightAlignedLabel(Color.WHITE);
		private final ProgressBar bar = createProgressBar(10);

		OverallBarBlock(String title, Color accentColor)
		{
			setLayout(new BorderLayout(0, 3));
			setOpaque(false);
			setAlignmentX(LEFT_ALIGNMENT);

			JLabel nameLabel = new JLabel(title);
			nameLabel.setFont(FontManager.getRunescapeSmallFont());
			nameLabel.setForeground(accentColor);

			bar.setForeground(accentColor);
			add(row(nameLabel, statsLabel), BorderLayout.NORTH);
			add(bar, BorderLayout.SOUTH);
		}

		void update(SkillProgress overall, int completedCount, int decimalPlaces)
		{
			String count = "(" + completedCount + "/" + SkillProgress.TRACKED_SKILLS.size() + ")";
			statsLabel.setText(overall.formatPercent(decimalPlaces) + " " + count);
			statsLabel.setForeground(overall.isComplete() ? ColorScheme.PROGRESS_COMPLETE_COLOR : Color.WHITE);
			bar.setValue(overall.toBarValue(PROGRESS_BAR_SCALE));
			String tooltip = overall.formatHtmlTooltip(decimalPlaces);
			setToolTipText(tooltip);
			bar.setToolTipText(tooltip);
		}

		void showLoggedOut()
		{
			statsLabel.setText("--");
			statsLabel.setForeground(ColorScheme.LIGHT_GRAY_COLOR);
			bar.setValue(0);
			setToolTipText("Log in to view overall progress");
			bar.setToolTipText("Log in to view overall progress");
		}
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
			progressBar.setValue(progress.toBarValue(PROGRESS_BAR_SCALE));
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
