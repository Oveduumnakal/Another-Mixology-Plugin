package com.oveduumnakal.anothermixology;

/** How the next clicks are marked on the lab objects: with their place in the order, or with a colour per place. */
public enum NextClickStyle
{
	NUMBERS("Numbers"),
	COLORS("Colors");

	private final String name;

	NextClickStyle(String name)
	{
		this.name = name;
	}

	@Override
	public String toString()
	{
		return name;
	}
}
