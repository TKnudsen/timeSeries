package com.github.TKnudsen.timeseries.operations.io.json.processors;

import com.github.TKnudsen.timeseries.data.univariate.ITimeSeriesUnivariate;
import com.github.TKnudsen.timeseries.operations.preprocessing.TimeSeriesProcessor;
import com.github.TKnudsen.timeseries.operations.preprocessing.univariate.normalization.MinMaxNormalization;

/**
 * @author Juergen Bernard
 * @version 1.01
 * @since 2017
 */
public class JSONProcessorWriterTester {

	public static void main(String[] args) {

		String create = JSONProcessorWriter.create(new MinMaxNormalization(true));
		System.out.println(create);

		TimeSeriesProcessor<ITimeSeriesUnivariate> loadKonfigs = JSONProcessorLoader.loadKonfigs(create);
		System.out.println(loadKonfigs);
	}

}
