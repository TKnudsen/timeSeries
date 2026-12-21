package com.github.TKnudsen.timeseries.operations.io.json.timeSeries;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertThrows;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import com.github.TKnudsen.timeseries.data.univariate.ITimeSeriesUnivariate;
import com.github.TKnudsen.timeseries.data.univariate.TimeSeriesUnivariate;

/**
 * <p>
 * Verifies observable JSON write failures and successful single-series and list round trips.
 * </p>
 *
 * @version 1.0
 * @since 2026
 */
public class JSONTimeSeriesWriterTest {
	@Rule
	public TemporaryFolder temporary = new TemporaryFolder();

	@Test
	public void singleSeriesWritePropagatesIOException() throws Exception {
		String target = temporary.newFolder("single-directory").getPath();
		assertThrows(IOException.class, () -> JSONTimeSeriesWriter.writeToFile(series(), target));
	}

	@Test
	public void listWritePropagatesIOException() throws Exception {
		String target = temporary.newFolder("list-directory").getPath();
		assertThrows(IOException.class,
				() -> JSONTimeSeriesWriter.writeTSListToFile(new ArrayList<>(List.of(series())), target));
	}

	@Test
	public void writesSingleSeriesWithParentDirectoriesAndPreservesData() throws Exception {
		String target = temporary.getRoot().toPath().resolve("nested/single.json").toString();
		var source = series();
		JSONTimeSeriesWriter.writeToFile(source, target);
		assertSeries(source, JSONTimeSeriesLoader.loadFromFile(target));
	}

	@Test
	public void writesListWithParentDirectoriesAndPreservesData() throws Exception {
		String target = temporary.getRoot().toPath().resolve("nested/list.json").toString();
		var source = series();
		JSONTimeSeriesWriter.writeTSListToFile(new ArrayList<>(List.of(source)), target);
		var loaded = JSONTimeSeriesLoader.loadTSListFromFile(target);
		assertNotNull(loaded);
		assertEquals(1, loaded.size());
		assertSeries(source, loaded.getFirst());
	}

	private static TimeSeriesUnivariate series() {
		var series = new TimeSeriesUnivariate(new ArrayList<>(List.of(0L, 10L, 20L)),
				new ArrayList<>(List.of(1d, 2d, 3d)), Double.NaN);
		series.setName("Example");
		series.setDescription("JSON persistence regression");
		return series;
	}

	private static void assertSeries(ITimeSeriesUnivariate expected, ITimeSeriesUnivariate actual) {
		assertNotNull(actual);
		assertEquals(expected.getID(), actual.getID());
		assertEquals(expected.getTimestamps(), actual.getTimestamps());
		assertEquals(expected.getValues(), actual.getValues());
		assertEquals(expected.getMissingValueIndicator(), actual.getMissingValueIndicator());
		assertEquals(expected.getName(), actual.getName());
		assertEquals(expected.getDescription(), actual.getDescription());
	}
}
