package com.oveduumnakal.anothermixology;

import java.awt.Color;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.util.List;
import java.util.Map;

import org.junit.Test;

import static com.oveduumnakal.anothermixology.AlchemyObject.MIXING_VESSEL;
import static com.oveduumnakal.anothermixology.AlchemyObject.MOX_LEVER;
import static org.junit.Assert.assertEquals;

/**
 * Tests for {@link NextClickBadge} and how {@link AnotherMixologyOverlay} groups its numbers.
 */
public class NextClickBadgeTest
{
	private static final Rectangle OBJECT = new Rectangle(100, 50, 60, 40);

	@Test
	public void aLeverToPullTwiceGetsBothNumbers()
	{
		assertEquals(Map.of(MOX_LEVER, List.of(1, 2), MIXING_VESSEL, List.of(3)),
				AnotherMixologyOverlay.numbersByObject(List.of(MOX_LEVER, MOX_LEVER, MIXING_VESSEL)));
	}

	@Test
	public void theRowIsCentredOnTheObjectsTopEdge()
	{
		assertEquals(new Rectangle(121, 32, 18, 18), NextClickBadge.bounds(OBJECT, 0, 1));
		assertEquals(new Rectangle(111, 32, 18, 18), NextClickBadge.bounds(OBJECT, 0, 2));
		assertEquals(new Rectangle(131, 32, 18, 18), NextClickBadge.bounds(OBJECT, 1, 2));
	}

	@Test
	public void eachBoxIsBorderedInTheObjectsColour()
	{
		BufferedImage image = new BufferedImage(200, 100, BufferedImage.TYPE_INT_ARGB);
		NextClickBadge.draw(image.createGraphics(), OBJECT, List.of(1, 2), Color.MAGENTA, List.of());

		assertEquals(Color.MAGENTA.getRGB(), image.getRGB(111, 32));
		assertEquals(Color.MAGENTA.getRGB(), image.getRGB(148, 49));
		assertEquals(0, image.getRGB(130, 40));
	}

	@Test
	public void theColourStyleFillsEachBoxWithTheColourForItsPlace()
	{
		BufferedImage image = new BufferedImage(200, 100, BufferedImage.TYPE_INT_ARGB);
		List<Color> fills = List.of(Color.WHITE, Color.ORANGE, Color.GRAY);
		NextClickBadge.draw(image.createGraphics(), OBJECT, List.of(1, 3), Color.MAGENTA, fills);

		assertEquals(Color.MAGENTA.getRGB(), image.getRGB(111, 32));
		assertEquals(Color.WHITE.getRGB(), image.getRGB(120, 41));
		assertEquals(Color.GRAY.getRGB(), image.getRGB(140, 41));
	}
}
