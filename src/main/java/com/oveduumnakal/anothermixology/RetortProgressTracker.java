package com.oveduumnakal.anothermixology;

/**
 * Tracks the Retort's progress bar to tell when a Concentrate click is still worth making.
 *
 * <p>The current progress resets for each potion, so a value left over from the previous potion never counts.
 */
class RetortProgressTracker
{
	/**
	 * Maximum value of {@code VarbitID.MM_RETORT_PROGRESS}, a fixed game constant: the bar runs from 0 to 16, then
	 * resets to 0 on completion.
	 */
	static final int PROGRESS_MAX = 16;

	private boolean potionLoaded;
	private int currentProgress;

	void onPotionLoaded()
	{
		potionLoaded = true;
		currentProgress = 0;
	}

	void onPotionCleared()
	{
		potionLoaded = false;
		currentProgress = 0;
	}

	void onProgressChanged(int value)
	{
		if (!potionLoaded)
			return;

		currentProgress = value;
	}

	int currentProgress()
	{
		return currentProgress;
	}

	/**
	 * Whether the Retort is running and a Concentrate click still finishes it sooner: from the first progress up to,
	 * but not including, the last tick, when passive fill alone completes the potion.
	 */
	boolean worthClicking()
	{
		return currentProgress > 0 && currentProgress < PROGRESS_MAX - 1;
	}

	boolean potionLoaded()
	{
		return potionLoaded;
	}
}
