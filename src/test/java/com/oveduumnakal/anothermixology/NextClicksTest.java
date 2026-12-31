package com.oveduumnakal.anothermixology;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.Test;

import static com.oveduumnakal.anothermixology.AlchemyObject.AGA_LEVER;
import static com.oveduumnakal.anothermixology.AlchemyObject.AGITATOR;
import static com.oveduumnakal.anothermixology.AlchemyObject.ALEMBIC;
import static com.oveduumnakal.anothermixology.AlchemyObject.CONVEYOR_BELT;
import static com.oveduumnakal.anothermixology.AlchemyObject.LYE_LEVER;
import static com.oveduumnakal.anothermixology.AlchemyObject.MIXING_VESSEL;
import static com.oveduumnakal.anothermixology.AlchemyObject.MOX_LEVER;
import static com.oveduumnakal.anothermixology.AlchemyObject.RETORT;
import static com.oveduumnakal.anothermixology.PotionModifier.CONCENTRATED;
import static com.oveduumnakal.anothermixology.PotionModifier.CRYSTALISED;
import static com.oveduumnakal.anothermixology.PotionModifier.HOMOGENOUS;
import static com.oveduumnakal.anothermixology.PotionType.AQUALUX_AMALGAM;
import static com.oveduumnakal.anothermixology.PotionType.MAMMOTH_MIGHT_MIX;
import static com.oveduumnakal.anothermixology.PotionType.MEGALITE_LIQUID;
import static com.oveduumnakal.anothermixology.PotionType.MIXALOT;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * Tests for {@link NextClicks}.
 */
public class NextClicksTest
{
	private static final int MANY = 50;
	private static final int M = 1;
	private static final int A = 2;
	private static final int L = 3;
	private static final int[] EMPTY = {0, 0, 0};

	private final PotionOrder mammoth = new PotionOrder(0, MAMMOTH_MIGHT_MIX, CRYSTALISED);
	private final PotionOrder megalite = new PotionOrder(1, MEGALITE_LIQUID, HOMOGENOUS);
	private final List<PotionOrder> orders = List.of(mammoth, megalite);

	private static Map<PotionType, Integer> counts(PotionType... types)
	{
		Map<PotionType, Integer> map = new EnumMap<>(PotionType.class);
		for (PotionType type : types)
			map.merge(type, 1, Integer::sum);

		return map;
	}

	private NextClicks waiting()
	{
		return new NextClicks(orders, null, true);
	}

	private List<AlchemyObject> waitingWithVessel(int[] slots, int ready)
	{
		return waiting()
				.vessel(slots, ready)
				.next(3);
	}

	@Test
	public void playsAWholeSetFromTheFirstLeverToTheBelt()
	{
		assertEquals(List.of(MOX_LEVER, MOX_LEVER, MOX_LEVER, MIXING_VESSEL,
				MOX_LEVER, LYE_LEVER, LYE_LEVER, MIXING_VESSEL,
				ALEMBIC, AGITATOR, CONVEYOR_BELT), waiting().next(MANY));
	}

	/** Issue #110: Aqualux amalgam was numbered Aga, Lye, Aga, which sent the player back to a lever. */
	@Test
	public void aqualuxPullsBothAgaBeforeLye()
	{
		assertEquals(List.of(AGA_LEVER, AGA_LEVER, LYE_LEVER),
				new NextClicks(List.of(new PotionOrder(0, AQUALUX_AMALGAM, CRYSTALISED)), null, true).next(3));
	}

	@Test
	public void withoutWaitingEachPotionGoesToItsStationFirst()
	{
		assertEquals(List.of(MOX_LEVER, MOX_LEVER, MOX_LEVER, MIXING_VESSEL, ALEMBIC,
				MOX_LEVER, LYE_LEVER, LYE_LEVER, MIXING_VESSEL, AGITATOR, CONVEYOR_BELT),
				new NextClicks(orders, null, false).next(MANY));
	}

	@Test
	public void withoutWaitingAStartedMixIsFinishedBeforeAStation()
	{
		assertEquals(List.of(LYE_LEVER, LYE_LEVER, MIXING_VESSEL, ALEMBIC),
				new NextClicks(orders, null, false)
						.vessel(new int[]{M, 0, 0}, 0)
						.inventory(List.of(MAMMOTH_MIGHT_MIX), counts())
						.next(4));
	}

	@Test
	public void aFullVesselIsFollowedByTheNextOrdersLevers()
	{
		assertEquals(List.of(MIXING_VESSEL, MOX_LEVER, LYE_LEVER),
				waitingWithVessel(new int[]{M, M, M}, 0));
		assertEquals(List.of(MIXING_VESSEL, MOX_LEVER, LYE_LEVER),
				waitingWithVessel(EMPTY, MAMMOTH_MIGHT_MIX.ordinal() + 1));
	}

	@Test
	public void pastesAlreadyPouredAreNotListedAgain()
	{
		assertEquals(List.of(MOX_LEVER, MOX_LEVER, MIXING_VESSEL),
				waitingWithVessel(new int[]{0, M, 0}, 0));
	}

	@Test
	public void aWrongMixListsOnlyTheLeverThatCorrectsIt()
	{
		assertEquals(List.of(MOX_LEVER), waitingWithVessel(new int[]{A, 0, 0}, 0));
		assertEquals(List.of(MOX_LEVER), waitingWithVessel(new int[]{L, L, L}, 0));
	}

	/** The case found in game: a fourth pull, of Aga, turned a Megalite into an Anti-leech lotion nobody ordered. */
	@Test
	public void aFourthPullIsCorrectedWithTheMissingPaste()
	{
		assertEquals(List.of(MOX_LEVER), waiting()
				.vessel(new int[]{L, L, A}, 0)
				.inventory(List.of(MAMMOTH_MIGHT_MIX), counts())
				.next(3));
	}

	/** The case found in game: the station takes the spare potion first, so it needs one click more. */
	@Test
	public void aSparePotionInFrontTakesAStationClickOfItsOwn()
	{
		assertEquals(List.of(AGITATOR, AGITATOR, CONVEYOR_BELT),
				new NextClicks(List.of(megalite), null, true)
						.inventory(List.of(MIXALOT, MEGALITE_LIQUID), counts())
						.next(MANY));
		assertEquals(List.of(AGITATOR, CONVEYOR_BELT),
				new NextClicks(List.of(megalite), null, true)
						.inventory(List.of(MEGALITE_LIQUID, MIXALOT), counts())
						.next(MANY));
	}

	@Test
	public void stationsFollowTheInventoryNotTheOrderList()
	{
		assertEquals(List.of(AGITATOR, ALEMBIC, CONVEYOR_BELT), waiting()
				.inventory(List.of(MEGALITE_LIQUID, MAMMOTH_MIGHT_MIX), counts())
				.next(MANY));
	}

	@Test
	public void aSkippedOrdersPotionInFrontGoesToItsOwnStation()
	{
		assertEquals(List.of(ALEMBIC, AGITATOR, CONVEYOR_BELT), new NextClicks(orders, Set.of(1), true)
				.inventory(List.of(MAMMOTH_MIGHT_MIX, MEGALITE_LIQUID), counts())
				.next(MANY));
	}

	/** Follows number 1 from every possible vessel, pushing out the oldest paste as the game does. */
	@Test
	public void everyVesselIsCorrectedWithinThreePulls()
	{
		for (PotionType type : PotionType.TYPES)
		{
			for (int start = 0; start < 64; start++)
			{
				int[] slots = {start % 4, start / 4 % 4, start / 16};
				if (slots[0] == 0 && slots[1] + slots[2] > 0 || slots[1] == 0 && slots[2] > 0)
					continue;

				int pulls = 0;
				while (nextFor(type, slots) != MIXING_VESSEL)
				{
					slots = pour(slots, nextFor(type, slots));
					pulls++;
					assertTrue(type + " from " + start, pulls <= 3);
				}
			}
		}
	}

	private static AlchemyObject nextFor(PotionType type, int[] slots)
	{
		return new NextClicks(List.of(new PotionOrder(0, type, CRYSTALISED)), null, true)
				.vessel(slots, 0)
				.next(1)
				.get(0);
	}

	/** Pours a lever's paste into the first empty slot, or in place of the oldest paste, the first slot's. */
	private static int[] pour(int[] slots, AlchemyObject lever)
	{
		int paste = lever == MOX_LEVER ? M : lever == AGA_LEVER ? A : L;
		for (int slot = 0; slot < slots.length; slot++)
		{
			if (slots[slot] == 0)
			{
				int[] poured = slots.clone();
				poured[slot] = paste;
				return poured;
			}
		}

		return new int[]{slots[1], slots[2], paste};
	}

	@Test
	public void leftoverPastesDoNotMatterOnceEverythingIsMixed()
	{
		assertEquals(List.of(ALEMBIC, AGITATOR, CONVEYOR_BELT), waiting()
				.vessel(new int[]{A, 0, 0}, 0)
				.inventory(List.of(MAMMOTH_MIGHT_MIX, MEGALITE_LIQUID), counts())
				.next(3));
	}

	@Test
	public void aWorkingStationComesFirst()
	{
		assertEquals(List.of(ALEMBIC, AGITATOR, CONVEYOR_BELT), waiting()
				.inventory(List.of(MEGALITE_LIQUID), counts())
				.station(CRYSTALISED, MAMMOTH_MIGHT_MIX)
				.station(HOMOGENOUS, null)
				.next(3));
	}

	@Test
	public void skippedOrdersAreLeftOut()
	{
		assertEquals(List.of(MOX_LEVER, LYE_LEVER, LYE_LEVER, MIXING_VESSEL, AGITATOR, CONVEYOR_BELT),
				new NextClicks(orders, Set.of(1), true).next(MANY));
	}

	@Test
	public void twoOrdersOfOnePotionGoToBothStations()
	{
		List<PotionOrder> same = List.of(new PotionOrder(0, MIXALOT, CRYSTALISED),
				new PotionOrder(1, MIXALOT, CONCENTRATED));
		assertEquals(List.of(ALEMBIC, RETORT, CONVEYOR_BELT), new NextClicks(same, null, true)
				.inventory(List.of(MIXALOT, MIXALOT), counts())
				.next(MANY));
		assertEquals(List.of(MOX_LEVER, AGA_LEVER, LYE_LEVER), new NextClicks(same, null, true)
				.inventory(List.of(MIXALOT), counts())
				.next(3));
	}

	@Test
	public void theBeltNeedsTheFinishedPotionsInTheInventory()
	{
		mammoth.setFulfilled(true);
		megalite.setFulfilled(true);
		assertEquals(List.of(CONVEYOR_BELT), waiting()
				.inventory(List.of(), counts(MAMMOTH_MIGHT_MIX, MEGALITE_LIQUID))
				.next(3));
		assertEquals(List.of(), waiting()
				.inventory(List.of(), counts(MEGALITE_LIQUID))
				.next(3));
	}

	@Test
	public void noOrdersMeansNoClicks()
	{
		assertEquals(List.of(), new NextClicks(List.of(), null, true).next(3));
	}

	@Test
	public void theCallersVesselIsNotChanged()
	{
		int[] slots = {M, 0, 0};
		waitingWithVessel(slots, 0);
		assertEquals(List.of(M, 0, 0), List.of(slots[0], slots[1], slots[2]));
	}
}
