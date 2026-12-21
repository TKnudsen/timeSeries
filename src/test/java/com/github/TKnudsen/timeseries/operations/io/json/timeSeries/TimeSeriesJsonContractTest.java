package com.github.TKnudsen.timeseries.operations.io.json.timeSeries;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.junit.Test;

import com.github.TKnudsen.timeseries.data.multivariate.TimeSeriesMultivariate;
import com.github.TKnudsen.timeseries.data.univariate.TimeSeriesUnivariate;

/**
 * <p>
 * Verifies legacy JSON compatibility, missing observations and mutable round-tripped series.
 * </p>
 *
 * @version 1.0
 * @since 2026
 */
public class TimeSeriesJsonContractTest {
	@Test
	public void legacyFixtureStillLoadsFromTheTestClasspath() throws Exception {
		try (var stream = getClass().getResourceAsStream("/ts.json")) {
			assertNotNull(stream);
			var series = JSONTimeSeriesLoader.loadFromString(new String(stream.readAllBytes(), StandardCharsets.UTF_8));
			assertNotNull(series);
			assertEquals(7, series.size());
			assertEquals(1462233660000L, series.getFirstTimestamp());
			assertEquals(0.5, series.getValue(0), 0);
			assertTrue(Double.isNaN(series.getMissingValueIndicator()));
		}
	}

	@Test
	public void roundTripPreservesMissingObservationsAndMetadata() {
		var source = new TimeSeriesUnivariate(new ArrayList<>(List.of(0L, 3L, 9L, 20L)),
				new ArrayList<>(Arrays.asList(null, Double.NaN, -999d, 4d)), -999d);
		source.setName("Sensor");
		source.setDescription("Missing observations");
		source.add("unit", "volts");
		var loaded = JSONTimeSeriesLoader.loadFromString(JSONTimeSeriesWriter.writeToString(source));
		assertNotNull(loaded);
		assertEquals(source.getID(), loaded.getID());
		assertEquals(source.getTimestamps(), loaded.getTimestamps());
		assertEquals(source.getValues(), loaded.getValues());
		assertEquals(source.getMissingValueIndicator(), loaded.getMissingValueIndicator());
		assertEquals(source.getName(), loaded.getName());
		assertEquals(source.getDescription(), loaded.getDescription());
		assertEquals("volts", loaded.getAttribute("unit"));
	}

	@Test
	public void roundTrippedDataSupportsMutationAndHashRecomputation() {
		var source = new TimeSeriesUnivariate(new ArrayList<>(List.of(0L, 10L)), new ArrayList<>(List.of(1d, 2d)));
		source.hashCode();
		var loaded = JSONTimeSeriesLoader.loadFromString(JSONTimeSeriesWriter.writeToString(source));
		assertNotNull(loaded);
		loaded.insert(5L, 1.5);
		loaded.replaceValue(10L, 3d);
		var expected = new TimeSeriesUnivariate(List.of(0L, 5L, 10L), List.of(1d, 1.5, 3d));
		assertEquals(expected, loaded);
		assertEquals(expected.hashCode(), loaded.hashCode());
		assertEquals(List.of(1d, 2d), source.getValues());
	}

	@Test
	public void emptySeriesRoundTripsWithoutInventingObservations() {
		var empty = new TimeSeriesUnivariate(new ArrayList<>(), new ArrayList<>());
		var loaded = JSONTimeSeriesLoader.loadFromString(JSONTimeSeriesWriter.writeToString(empty));
		assertNotNull(loaded);
		assertTrue(loaded.isEmpty());
		loaded.insert(1L, 4d);
		assertEquals(List.of(4d), loaded.getValues());
	}

	@Test
	public void multivariateRoundTripPreservesChannelsAndTimestampRows() {
		var first = new TimeSeriesUnivariate(new ArrayList<>(List.of(0L, 10L)), new ArrayList<>(List.of(1d, 2d)));
		var second = new TimeSeriesUnivariate(new ArrayList<>(List.of(0L, 10L)), new ArrayList<>(List.of(3d, 4d)));
		first.setName("First");
		second.setName("Second");
		var source = new TimeSeriesMultivariate(new ArrayList<>(List.of(first, second)));
		var loaded = JSONTimeSeriesLoader.loadTSMVFromString(JSONTimeSeriesWriter.writeToString(source));
		assertNotNull(loaded);
		assertEquals(source.getAttributeNames(), loaded.getAttributeNames());
		assertEquals(source.getTimestamps(), loaded.getTimestamps());
		assertEquals(source.getValues(), loaded.getValues());
		assertEquals(List.of(2d, 4d), loaded.getValue(1));
		loaded.replaceValue(0, List.of(5d, 6d));
		assertEquals(List.of(5d, 6d), loaded.iterator().next().getValue());
		assertEquals(List.of(1d, 3d), source.getValue(0));
	}
}
