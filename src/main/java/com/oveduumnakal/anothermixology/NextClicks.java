package com.oveduumnakal.anothermixology;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Works out the next few lab objects to click, by playing the planned orders forward from the lab's current state:
 * the levers, the vessel, the stations and then the conveyor belt. Free of client state so it can be unit tested.
 *
 * <p>The list ends at the conveyor belt, because the next orders are unknown until the delivery. When the vessel holds
 * pastes that match no planned order, the list ends at the lever that corrects the mix: the paste it pushes out, and
 * so what comes next, is not known until it lands.
 */
final class NextClicks
{
	private final List<PotionOrder> planned = new ArrayList<>();

	/** The planned orders that still need a potion made, in display order; orders leave it as they are played. */
	private final List<PotionOrder> open = new ArrayList<>();

	/** The orders left out of the plan that a potion already in the inventory could still fill. */
	private final List<PotionOrder> skipped = new ArrayList<>();
	private final boolean waitForFullOrder;

	/** The inventory's potions that still need a station, in slot order: a station takes the first one. */
	private final List<PotionType> unfinished = new ArrayList<>();
	private final Map<PotionType, Integer> finished = new EnumMap<>(PotionType.class);
	private final Map<PotionModifier, PotionType> inStations = new EnumMap<>(PotionModifier.class);

	private int[] mixerSlots = new int[PotionComponent.ENTRIES.length];
	private int vesselReady;

	/** True once a lever that corrects a wrong mix is listed, after which the vessel's contents are unknown. */
	private boolean correcting;

	/**
	 * @param orders the current orders, in display order
	 * @param recommendedSlots the planned order slots; null or empty plans every order
	 * @param waitForFullOrder whether every planned order is mixed before any potion goes to a station
	 */
	NextClicks(List<PotionOrder> orders, Set<Integer> recommendedSlots, boolean waitForFullOrder)
	{
		this.waitForFullOrder = waitForFullOrder;
		for (PotionOrder order : orders)
		{
			boolean inPlan = MixGuidance.planned(order, recommendedSlots);
			if (inPlan)
				planned.add(order);

			if (!order.fulfilled())
				(inPlan ? open : skipped).add(order);
		}
	}

	/** Sets the vessel's contents: its three paste slots and the game's ready flag. */
	NextClicks vessel(int[] slots, int ready)
	{
		mixerSlots = slots.clone();
		vesselReady = ready;
		return this;
	}

	/**
	 * Sets the potions in the inventory.
	 *
	 * @param unfinishedPotions the potions that still need a station, in slot order
	 * @param finishedPotions the potions ready to deliver, by type
	 */
	NextClicks inventory(List<PotionType> unfinishedPotions, Map<PotionType, Integer> finishedPotions)
	{
		unfinished.addAll(unfinishedPotions);
		finished.putAll(finishedPotions);
		return this;
	}

	/** Sets the potion a station is working on; null for an idle station. */
	NextClicks station(PotionModifier modifier, PotionType potionType)
	{
		if (potionType != null)
			inStations.put(modifier, potionType);

		return this;
	}

	/**
	 * Plays the orders forward and returns the objects to click, the next one first. An object is listed once per
	 * click, so a lever to pull twice is listed twice. A working station is listed first, since it is still the one to
	 * be at. Call it once: playing the orders uses up the state.
	 *
	 * @param limit the most clicks to return
	 */
	List<AlchemyObject> next(int limit)
	{
		List<AlchemyObject> clicks = new ArrayList<>();
		for (var station : inStations.entrySet())
		{
			clicks.add(station.getKey().alchemyObject());
			closeOrder(station.getValue(), station.getKey());
		}

		while (clicks.size() < limit)
		{
			AlchemyObject click = nextClick();
			if (click == null)
				break;

			clicks.add(click);
			if (click == AlchemyObject.CONVEYOR_BELT)
				break;
		}

		return List.copyOf(clicks.subList(0, Math.min(limit, clicks.size())));
	}

	/** Plays one click and returns its object, or null when there is nothing to click or no telling what is next. */
	private AlchemyObject nextClick()
	{
		if (correcting)
			return null;

		PotionOrder toMix = MixGuidance.nextOrderToMix(open, null, unfinishedCounts());
		PotionOrder toProcess = MixGuidance.orderToProcess(open, null, unfinished::contains);
		boolean mixFirst = waitForFullOrder || toProcess == null || !MixGuidance.vesselEmpty(mixerSlots, vesselReady);
		if (toMix != null && mixFirst)
			return mix(toMix);

		if (toProcess != null)
			return process(toProcess);

		return deliverable() ? AlchemyObject.CONVEYOR_BELT : null;
	}

	/**
	 * Puts the first unfinished potion in a station, which is the one the game takes whatever the orders are: in the
	 * station of the order it fills, or, when it fills none, in the station of the order to process after it.
	 */
	private AlchemyObject process(PotionOrder toProcess)
	{
		PotionType first = unfinished.remove(0);
		PotionOrder filled = MixGuidance.orderToProcess(open, null, first::equals);
		if (filled == null)
			filled = MixGuidance.orderToProcess(skipped, null, first::equals);

		if (filled == null)
			return toProcess.potionModifier().alchemyObject();

		open.remove(filled);
		skipped.remove(filled);
		return filled.potionModifier().alchemyObject();
	}

	private Map<PotionType, Integer> unfinishedCounts()
	{
		Map<PotionType, Integer> counts = new EnumMap<>(PotionType.class);
		for (PotionType potionType : unfinished)
			counts.merge(potionType, 1, Integer::sum);

		return counts;
	}

	/** Pulls the next lever for the order, or empties a full vessel. A vessel with the wrong pastes is corrected. */
	private AlchemyObject mix(PotionOrder order)
	{
		if (MixGuidance.vesselFull(mixerSlots, vesselReady))
		{
			PotionType mix = MixGuidance.vesselPotion(mixerSlots, vesselReady);
			if (!MixGuidance.mixMatchesPlannedOrder(mix, open, null, unfinishedCounts()))
				return correct(order);

			unfinished.add(mix);
			mixerSlots = new int[mixerSlots.length];
			vesselReady = 0;
			return AlchemyObject.MIXING_VESSEL;
		}

		MixGuidance.LeverState lever = MixGuidance.leverState(order.potionType(), mixerSlots, vesselReady);
		if (lever.mode() != MixGuidance.LeverMode.PULL)
			return correct(order);

		addPaste(lever.next());
		return AlchemyObject.lever(lever.next());
	}

	/** Returns the lever that starts turning the wrong pastes in the vessel into the order's potion. */
	private AlchemyObject correct(PotionOrder order)
	{
		correcting = true;
		PotionComponent paste = MixGuidance.correctingPaste(order.potionType(), mixerSlots);
		return paste == null ? null : AlchemyObject.lever(paste);
	}

	/** Puts a paste in the first empty vessel slot. */
	private void addPaste(PotionComponent component)
	{
		for (int slot = 0; slot < mixerSlots.length; slot++)
		{
			if (mixerSlots[slot] == 0)
			{
				mixerSlots[slot] = component.ordinal() + 1;
				return;
			}
		}
	}

	private void closeOrder(PotionType potionType, PotionModifier modifier)
	{
		for (PotionOrder order : open)
		{
			if (order.potionType() == potionType && order.potionModifier() == modifier)
			{
				open.remove(order);
				return;
			}
		}
	}

	/** True when there is a plan and the inventory still holds a finished potion for each order already done. */
	private boolean deliverable()
	{
		List<PotionOrder> done = new ArrayList<>();
		for (PotionOrder order : planned)
		{
			if (order.fulfilled())
				done.add(order);
		}

		return !planned.isEmpty() && (done.isEmpty() || MixGuidance.readyToDeliver(done, null, finished));
	}
}
