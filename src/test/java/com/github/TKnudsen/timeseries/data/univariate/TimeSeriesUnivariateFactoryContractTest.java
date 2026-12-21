package com.github.TKnudsen.timeseries.data.univariate;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertThrows;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.TreeMap;

import org.junit.Test;

/**
 * <p>
 * Verifies factory ordering, input ownership and independent series cloning.
 * </p>
 *
 * @version 1.0
 * @since 2026
 */
public class TimeSeriesUnivariateFactoryContractTest {
	@Test
	public void constantFactorySortsACopyWithoutChangingCallerOrder() {
		var input = new ArrayList<>(List.of(20L, 0L, 10L));
		var actual = TimeSeriesUnivariateFactory.createConstantTimeSeries(input, 7);
		assertEquals(List.of(0L, 10L, 20L), actual.getTimestamps());
		assertEquals(List.of(7d, 7d, 7d), actual.getValues());
		assertEquals(List.of(20L, 0L, 10L), input);
		assertThrows(IllegalArgumentException.class,
				() -> TimeSeriesUnivariateFactory.createConstantTimeSeries(List.of(0L, 0L), 7));
	}

	@Test
	public void parallelCollectionFactoryCopiesItsInputsAndPreservesNullValues() {
		var timestamps = new ArrayList<>(List.of(0L, 10L));
		var values = new ArrayList<>(Arrays.asList(1d, (Double) null));
		var actual = TimeSeriesUnivariateFactory.newTimeSeries(timestamps, values, -999d);
		timestamps.set(0, -10L);
		values.set(0, 9d);
		assertEquals(List.of(0L, 10L), actual.getTimestamps());
		assertEquals(Arrays.asList(1d, null), actual.getValues());
		assertEquals(-999d, actual.getMissingValueIndicator(), 0);
	}

	@Test
	public void factoriesAcceptOrderedCollectionsOtherThanLists() {
		var timestamps = new LinkedHashSet<>(List.of(0L, 10L));
		var values = new LinkedHashSet<>(List.of(1d, 2d));
		var actual = TimeSeriesUnivariateFactory.newTimeSeries(timestamps, values);
		assertEquals(List.of(0L, 10L), actual.getTimestamps());
		assertEquals(List.of(1d, 2d), actual.getValues());
	}

	@Test
	public void mapFactoryPreservesChronologicalValueAlignment() {
		var source = new TreeMap<Long, Double>();
		source.put(20L, 2d);
		source.put(0L, 0d);
		var actual = TimeSeriesUnivariateFactory.newTimeSeries(source);
		source.put(10L, 1d);
		assertEquals(List.of(0L, 20L), actual.getTimestamps());
		assertEquals(List.of(0d, 2d), actual.getValues());
	}

	@Test
	public void clonePreservesDescriptionAndOwnsItsTimeAndValueLists() {
		var source = new TimeSeriesUnivariate(new ArrayList<>(List.of(0L, 10L)),
				new ArrayList<>(Arrays.asList(null, 2d)), -999d);
		source.setName("Signal");
		source.setDescription("Irregular observations");
		source.add("unit", "metres");
		var clone = TimeSeriesUnivariateFactory.clone(source);
		assertNotSame(source, clone);
		assertEquals(source, clone);
		assertEquals(source.getName(), clone.getName());
		assertEquals(source.getDescription(), clone.getDescription());
		assertEquals(source.getMissingValueIndicator(), clone.getMissingValueIndicator());
		assertEquals("metres", clone.getAttribute("unit"));
		clone.insert(5L, 1d);
		clone.replaceValue(10L, 9d);
		clone.add("unit", "feet");
		assertEquals(List.of(0L, 10L), source.getTimestamps());
		assertEquals(Arrays.asList(null, 2d), source.getValues());
		assertEquals("metres", source.getAttribute("unit"));
	}

	@Test
	public void invalidParallelCollectionsFailAtTheFactoryBoundary() {
		assertThrows(NullPointerException.class,
				() -> TimeSeriesUnivariateFactory.newTimeSeries((List<Long>) null, List.of(1d)));
		assertThrows(IllegalArgumentException.class,
				() -> TimeSeriesUnivariateFactory.newTimeSeries(List.<Long>of(), List.<Double>of()));
		assertThrows(IllegalArgumentException.class,
				() -> TimeSeriesUnivariateFactory.newTimeSeries(List.of(0L), List.of(1d, 2d)));
	}
}
