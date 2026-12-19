package com.oveduumnakal.anothermixology;

import java.awt.Dimension;
import java.awt.Graphics2D;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import javax.inject.Inject;

import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayLayer;
import net.runelite.client.ui.overlay.OverlayPosition;
import net.runelite.client.ui.overlay.outline.ModelOutlineRenderer;

/** Outlines the lab objects the plugin wants the player to click next, and marks the clicks after that. */
public class AnotherMixologyOverlay extends Overlay
{
	private final AnotherMixologyPlugin plugin;
	private final ModelOutlineRenderer modelOutlineRenderer;

	@Inject
	AnotherMixologyOverlay(AnotherMixologyPlugin plugin, ModelOutlineRenderer modelOutlineRenderer)
	{
		this.plugin = plugin;
		this.modelOutlineRenderer = modelOutlineRenderer;
		setPosition(OverlayPosition.DYNAMIC);
		setLayer(OverlayLayer.ABOVE_SCENE);
	}

	@Override
	public Dimension render(Graphics2D graphics)
	{
		for (var highlightedObject : plugin.highlightedObjects().values())
			modelOutlineRenderer.drawOutline(highlightedObject.object(), highlightedObject.outlineWidth(),
					highlightedObject.color(), highlightedObject.feather());

		drawNextClicks(graphics);
		return null;
	}

	/** Marks the next clicks on their objects. An object clicked more than once gets a box for each click. */
	private void drawNextClicks(Graphics2D graphics)
	{
		for (var entry : numbersByObject(plugin.nextClicks()).entrySet())
		{
			var object = plugin.findObject(entry.getKey());
			var clickbox = object == null ? null : object.getClickbox();
			if (clickbox == null)
				continue;

			NextClickBadge.draw(graphics, clickbox.getBounds(), entry.getValue(),
					plugin.nextClickColor(entry.getKey()), plugin.nextClickFills());
		}
	}

	/** Groups the clicks by object, as the places they have in the list, counted from 1. */
	static Map<AlchemyObject, List<Integer>> numbersByObject(List<AlchemyObject> clicks)
	{
		Map<AlchemyObject, List<Integer>> numbers = new EnumMap<>(AlchemyObject.class);
		for (int i = 0; i < clicks.size(); i++)
			numbers.computeIfAbsent(clicks.get(i), object -> new ArrayList<>()).add(i + 1);

		return numbers;
	}
}
