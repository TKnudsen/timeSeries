package com.github.TKnudsen.timeseries.data.primitives;

import java.util.ArrayList;
import java.util.List;

import com.github.TKnudsen.timeseries.data.ITimeValuePair;

/**
 * Little helpers for time-value pairs.
 *
 * @author Juergen Bernard
 * @version 1.01
 * @since 2015
 */
public class TimeValuePairTools {

	public static <T> List<Long> getTimeStamps(List<ITimeValuePair<T>> timeValuePairs) {
		if (timeValuePairs == null)
			return null;

		List<Long> timeStamps = new ArrayList<>();
		for (ITimeValuePair<T> pair : timeValuePairs)
			timeStamps.add(pair.getTimestamp());

		return timeStamps;
	}

	public static <T> List<T> getValues(List<ITimeValuePair<T>> timeValuePairs) {
		if (timeValuePairs == null)
			return null;

		List<T> values = new ArrayList<>();
		for (ITimeValuePair<T> pair : timeValuePairs)
			values.add(pair.getValue());

		return values;
	}
}
