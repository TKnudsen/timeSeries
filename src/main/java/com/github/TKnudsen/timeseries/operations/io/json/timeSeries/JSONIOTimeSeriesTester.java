package com.github.TKnudsen.timeseries.operations.io.json.timeSeries;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Date;

import com.github.TKnudsen.ComplexDataObject.data.time.TimeDuration;
import com.github.TKnudsen.ComplexDataObject.data.time.TimeInterval;
import com.github.TKnudsen.ComplexDataObject.data.time.TimeQuantization;
import com.github.TKnudsen.ComplexDataObject.model.tools.DateTools;
import com.github.TKnudsen.timeseries.data.ITimeSeries;
import com.github.TKnudsen.timeseries.data.dataGeneration.TimeSeriesGenerator;
import com.github.TKnudsen.timeseries.data.multivariate.ITimeSeriesMultivariate;
import com.github.TKnudsen.timeseries.data.multivariate.TimeSeriesMultivariateLabeledWithEventsIntervalsAndDurations;
import com.github.TKnudsen.timeseries.data.univariate.ITimeSeriesUnivariate;

/**
 * Manual demonstration of the time-series JSON writers and loaders. Generates a
 * synthetic univariate and a labeled multivariate time series, writes each to a
 * string and to a temporary file, reads them back, and prints the results so the
 * round trip can be inspected by eye.
 *
 * Temporary files are created in the system temp directory and removed on exit,
 * so running this does not leave artifacts behind.
 *
 * @version 1.01
 * @since 2017
 */
public class JSONIOTimeSeriesTester {

	public static void main(String[] args) throws IOException {

		Date startDate = DateTools.createDate(2016, 4, 3, 2, 1, 0, 0);
		Date endDate = DateTools.createDate(2016, 4, 3, 3, 1, 0, 0);
		TimeDuration quantization = new TimeDuration(TimeQuantization.MINUTES, 10);

		// univariate: generate, write (string + file), read back
		ITimeSeriesUnivariate timeSeries = TimeSeriesGenerator.generateSyntheticTimeSeriesUnivariate(
				startDate.getTime(), endDate.getTime(), quantization, true);
		System.out.println(timeSeries);

		Path univariateFile = createTempJsonFile("timeseries-univariate-");
		String univariateJson = JSONTimeSeriesWriter.writeToString(timeSeries);
		JSONTimeSeriesWriter.writeToFile(timeSeries, univariateFile.toString());
		System.out.println(univariateJson);

		System.out.println(JSONTimeSeriesLoader.loadFromString(univariateJson));
		System.out.println(JSONTimeSeriesLoader.loadFromFile(univariateFile.toString()));

		// multivariate (labeled with an event and an interval): generate, write, read back
		ITimeSeries timeSeriesMV = TimeSeriesGenerator.generateSyntheticTimeSeriesMultivariate(
				startDate.getTime(), endDate.getTime(), 10, quantization, true);
		TimeSeriesMultivariateLabeledWithEventsIntervalsAndDurations labeledMV = //
				new TimeSeriesMultivariateLabeledWithEventsIntervalsAndDurations((ITimeSeriesMultivariate) timeSeriesMV);
		labeledMV.addEventLabel(0, "TestEvent");
		labeledMV.addTimeIntervalLabel(new TimeInterval(0, 5), "TestTimeInterval");

		System.out.println(labeledMV);
		System.out.println(labeledMV.getAttributeName(0));
		System.out.println(labeledMV.getEventLabels());
		System.out.println(labeledMV.getIntervalLabels());

		Path multivariateFile = createTempJsonFile("timeseries-multivariate-");
		String multivariateJson = JSONTimeSeriesWriter.writeToString(labeledMV);
		JSONTimeSeriesWriter.writeToFile(labeledMV, multivariateFile.toString());
		System.out.println(multivariateJson);

		TimeSeriesMultivariateLabeledWithEventsIntervalsAndDurations fromString = //
				JSONTimeSeriesLoader.loadTSMVLabeledFromString(multivariateJson);
		TimeSeriesMultivariateLabeledWithEventsIntervalsAndDurations fromFile = //
				JSONTimeSeriesLoader.loadTSMVLabeledFromFile(multivariateFile.toString());

		printMultivariateSummary(fromString);
		printMultivariateSummary(fromFile);
	}

	private static Path createTempJsonFile(String prefix) throws IOException {
		Path file = Files.createTempFile(prefix, ".json");
		file.toFile().deleteOnExit();
		return file;
	}

	private static void printMultivariateSummary(
			TimeSeriesMultivariateLabeledWithEventsIntervalsAndDurations timeSeries) {
		System.out.println(timeSeries);
		System.out.println(timeSeries.getAttributeName(0));
		System.out.println(timeSeries.getEventLabels());
		System.out.println(timeSeries.getIntervalLabels());
	}
}
