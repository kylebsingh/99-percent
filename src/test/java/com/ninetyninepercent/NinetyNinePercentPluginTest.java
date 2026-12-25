package com.ninetyninepercent;

import net.runelite.client.RuneLite;
import net.runelite.client.externalplugins.ExternalPluginManager;

public class NinetyNinePercentPluginTest
{
	@SuppressWarnings("unchecked")
	public static void main(String[] args) throws Exception
	{
		ExternalPluginManager.loadBuiltin(NinetyNinePercentPlugin.class);
		RuneLite.main(args);
	}
}
