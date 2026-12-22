package com.oveduumnakal.anothermixology;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.util.List;

import net.runelite.client.ui.FontManager;

/**
 * Draws an object's next click boxes side by side on its top edge: a small dark box per number, or a box filled with
 * the colour for that place in the order.
 */
final class NextClickBadge
{
	static final int SIZE = 18;

	private static final int GAP = 2;
	private static final Color BACKGROUND = new Color(0, 0, 0, 200);

	private NextClickBadge()
	{
	}

	/**
	 * Returns the box for one of an object's numbers. The row is centred over the object and sits on its top edge, so
	 * it does not cover the part to click.
	 *
	 * @param object the object's bounds on the canvas
	 * @param index the number's place in the row, from 0
	 * @param count how many numbers the object has
	 */
	static Rectangle bounds(Rectangle object, int index, int count)
	{
		int width = count * SIZE + (count - 1) * GAP;
		int left = object.x + (object.width - width) / 2;
		return new Rectangle(left + index * (SIZE + GAP), object.y - SIZE, SIZE, SIZE);
	}

	/**
	 * Draws the boxes over the object, each bordered in the given colour.
	 *
	 * @param numbers the object's places in the order of clicks, counted from 1
	 * @param color the border colour
	 * @param fills the colour for each place, the first click's first; empty to draw the numbers instead
	 */
	static void draw(Graphics2D graphics, Rectangle object, List<Integer> numbers, Color color, List<Color> fills)
	{
		graphics.setFont(FontManager.getRunescapeBoldFont());
		for (int i = 0; i < numbers.size(); i++)
		{
			Rectangle box = bounds(object, i, numbers.size());
			graphics.setColor(fills.isEmpty() ? BACKGROUND : fills.get(numbers.get(i) - 1));
			graphics.fill(box);
			graphics.setColor(color);
			graphics.drawRect(box.x, box.y, box.width - 1, box.height - 1);

			if (fills.isEmpty())
				drawNumber(graphics, box, String.valueOf(numbers.get(i)));
		}
	}

	/** Draws a number in the middle of its box, measured from the digits' own pixels. */
	private static void drawNumber(Graphics2D graphics, Rectangle box, String number)
	{
		var context = graphics.getFontRenderContext();
		var digits = graphics.getFont()
				.createGlyphVector(context, number)
				.getPixelBounds(context, 0, 0);
		int x = box.x + (box.width - digits.width) / 2 - digits.x;
		int y = box.y + (box.height - digits.height) / 2 - digits.y;
		graphics.setColor(Color.BLACK);
		graphics.drawString(number, x + 1, y + 1);
		graphics.setColor(Color.WHITE);
		graphics.drawString(number, x, y);
	}
}
