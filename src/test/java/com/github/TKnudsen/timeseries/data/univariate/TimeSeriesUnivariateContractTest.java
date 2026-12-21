package com.github.TKnudsen.timeseries.data.univariate;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Random;
import java.util.TreeMap;

import org.junit.Test;

/**
 * <p>
 * Verifies univariate construction, access and mutation against the ordered-pair contract.
 * </p>
 *
 * @version 1.0
 * @since 2026
 */
public class TimeSeriesUnivariateContractTest {
	@Test
	public void emptySeriesHasNoValuesOrTimestampBounds() {
		var series = series(List.of(), List.of());
		assertTrue(series.isEmpty());
		assertEquals(0, series.size());
		assertFalse(series.iterator().hasNext());
		assertThrows(IllegalStateException.class, series::getFirstTimestamp);
		assertThrows(IllegalStateException.class, series::getLastTimestamp);
		assertThrows(IndexOutOfBoundsException.class, () -> series.getValue(0));
		assertThrows(IllegalArgumentException.class, () -> series.findByDate(0L, false));
	}

	@Test
	public void constructorRejectsMismatchedDuplicateAndDescendingTimestamps() {
		assertThrows(IllegalArgumentException.class, () -> series(List.of(0L), List.of()));
		assertThrows(IllegalArgumentException.class, () -> series(List.of(0L, 0L), List.of(1d, 2d)));
		assertThrows(IllegalArgumentException.class, () -> series(List.of(10L, 0L), List.of(1d, 2d)));
		assertThrows(IllegalArgumentException.class, () -> new TimeSeriesUnivariate(null, List.of()));
		assertThrows(IllegalArgumentException.class, () -> new TimeSeriesUnivariate(List.of(), null));
	}

	@Test
	public void constructorRejectsANullSingletonTimestamp() {
		assertThrows(IllegalArgumentException.class, () -> series(Arrays.asList((Long) null), List.of(1d)));
	}

	@Test
	public void insertsAreOrderedAndDuplicateTimestampsReplaceValues() {
		var series = series(List.of(), List.of());
		series.insert(10L, 1d);
		series.insert(0L, 0d);
		series.insert(20L, 2d);
		series.insert(5L, 0.5);
		series.insert(10L, 7d);
		assertEquals(List.of(0L, 5L, 10L, 20L), series.getTimestamps());
		assertEquals(List.of(0d, 0.5, 7d, 2d), series.getValues());
	}

	@Test
	public void indexAndTimestampMutationOverloadsAddressTheIntendedSample() {
		var series = series(List.of(10L, 20L, 30L), List.of(1d, 2d, 3d));
		series.replaceValue(1, 8d);
		series.replaceValue(30L, 9d);
		series.removeTimeValue(10L);
		series.removeTimeValue(1);
		series.removeTimeValue(999L);
		assertEquals(List.of(20L), series.getTimestamps());
		assertEquals(List.of(8d), series.getValues());
	}

	@Test
	public void invalidIndexedMutationsLeaveDataUnchanged() {
		var series = series(List.of(10L), List.of(1d));
		assertThrows(IndexOutOfBoundsException.class, () -> series.removeTimeValue(-1));
		assertThrows(IndexOutOfBoundsException.class, () -> series.replaceValue(1, 7d));
		assertThrows(IllegalArgumentException.class, () -> series.replaceValue(11L, 7d));
		assertEquals(List.of(10L), series.getTimestamps());
		assertEquals(List.of(1d), series.getValues());
	}

	@Test
	public void exactAndFloorLookupsHaveExplicitRangeBehavior() {
		var series = series(List.of(0L, 10L, 20L), List.of(0d, 10d, 20d));
		assertEquals(1, series.findByDate(10L, true));
		assertEquals(1, series.findByDate(19L, false));
		assertFalse(series.containsTimestamp(19L));
		assertThrows(IllegalArgumentException.class, () -> series.findByDate(19L, true));
		assertThrows(IllegalArgumentException.class, () -> series.findByDate(-1L, false));
		assertThrows(IllegalArgumentException.class, () -> series.getValue(21L, true));
		assertEquals(15d, series.getValue(15L, true), 1e-12);
		assertThrows(IllegalArgumentException.class, () -> series.getValue(15L, false));
	}

	@Test
	public void returnedListsAreReadOnlyViewsOfLegitimateMutations() {
		var series = series(List.of(0L), List.of(1d));
		var timestamps = series.getTimestamps();
		var values = series.getValues();
		assertThrows(UnsupportedOperationException.class, () -> timestamps.add(1L));
		assertThrows(UnsupportedOperationException.class, () -> values.set(0, 7d));
		series.insert(10L, 2d);
		assertEquals(List.of(0L, 10L), timestamps);
		assertEquals(List.of(1d, 2d), values);
	}

	@Test
	public void iteratorPreservesMissingValuesAndDoesNotWriteThroughEntries() {
		var series = series(List.of(0L, 10L, 20L), Arrays.asList(null, Double.NaN, 3d));
		var iterator = series.iterator();
		for (int i = 0; i < series.size(); i++) {
			var entry = iterator.next();
			assertEquals(series.getTimestamp(i), entry.getKey().longValue());
			assertEquals(series.getValue(i), entry.getValue());
			entry.setValue(99d);
		}
		assertEquals(Arrays.asList(null, Double.NaN, 3d), series.getValues());
		assertThrows(UnsupportedOperationException.class, iterator::remove);
	}

	@Test
	public void exhaustedIteratorThrowsTheStandardException() {
		var iterator = series(List.of(0L), List.of(1d)).iterator();
		iterator.next();
		assertFalse(iterator.hasNext());
		assertThrows(NoSuchElementException.class, iterator::next);
	}

	@Test
	public void equalityAndHashReflectDataRatherThanIdentityOrMetadata() {
		var left = series(List.of(0L, 10L), Arrays.asList(null, Double.NaN));
		var right = series(List.of(0L, 10L), Arrays.asList(null, Double.NaN));
		left.setName("Left");
		right.setName("Right");
		left.add("annotation", "metadata");
		assertEquals(left, right);
		assertEquals(left.hashCode(), right.hashCode());
		right.replaceValue(10L, 3d);
		assertNotEquals(left, right);
	}

	@Test
	public void seededMutationSequencesMatchAnIndependentTreeMap() {
		for (long seed : new long[] { 17, 923, 4127 }) {
			var random = new Random(seed);
			var expected = new TreeMap<Long, Double>();
			var actual = series(List.of(), List.of());
			for (int operation = 0; operation < 400; operation++) {
				long timestamp = random.nextInt(61) * 10L - 300;
				Double value = operation % 17 == 0 ? null : operation % 19 == 0 ? Double.NaN : random.nextDouble();
				switch (random.nextInt(4)) {
					case 0, 1 -> {
						actual.insert(timestamp, value);
						expected.put(timestamp, value);
					}
					case 2 -> {
						actual.removeTimeValue(timestamp);
						expected.remove(timestamp);
					}
					default -> {
						if (!expected.isEmpty()) {
							int index = random.nextInt(expected.size());
							long key = new ArrayList<>(expected.keySet()).get(index);
							actual.replaceValue(index, value);
							expected.put(key, value);
						}
					}
				}
				String context = "seed=" + seed + ", operation=" + operation;
				assertEquals(context, new ArrayList<>(expected.keySet()), actual.getTimestamps());
				assertEquals(context, new ArrayList<>(expected.values()), actual.getValues());
				var rebuilt = series(new ArrayList<>(expected.keySet()), new ArrayList<>(expected.values()));
				assertEquals(context, rebuilt, actual);
				assertEquals(context, rebuilt.hashCode(), actual.hashCode());
			}
		}
	}

	private static TimeSeriesUnivariate series(List<Long> timestamps, List<Double> values) {
		return new TimeSeriesUnivariate(new ArrayList<>(timestamps), new ArrayList<>(values));
	}
}
