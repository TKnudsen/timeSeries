package com.github.TKnudsen.timeseries.operations.preprocessing.univariate;

import java.util.List;
import java.util.logging.Logger;

import com.github.TKnudsen.ComplexDataObject.model.processors.IDataProcessor;
import com.github.TKnudsen.ComplexDataObject.model.processors.complexDataObject.DataProcessingCategory;
import com.github.TKnudsen.ComplexDataObject.model.tools.MathFunctions;
import com.github.TKnudsen.timeseries.data.univariate.ITimeSeriesUnivariate;
import com.github.TKnudsen.timeseries.operations.preprocessing.TimeSeriesProcessor;

/**
 * Replaces a specific (missing) value with a pre-determined default value
 * <p>
 * Copyright: Copyright (c) 2015-2020
 * </p>
 * 
 * @author Juergen Bernard
 * @version 1.01
 */
public class MissingValueReplacer extends TimeSeriesProcessor<ITimeSeriesUnivariate> {

	private static final Logger logger = Logger.getLogger(MissingValueReplacer.class.getName());

	private Double missingValueIndicator;
	private double defaultValue;

	@SuppressWarnings("unused")
	private MissingValueReplacer() {
		this.missingValueIndicator = Double.NaN;
	}

	public MissingValueReplacer(Double missingValueIndicator, double defaultValue) {
		this.missingValueIndicator = missingValueIndicator;
		this.defaultValue = defaultValue;
	}

	@Override
	public void process(List<ITimeSeriesUnivariate> data) {
		if (data.isEmpty())
			throw new IllegalStateException("List of time series is empty");

		for (int i = 0; i < data.size(); i++) {
			if (data.get(i) == null)
				throw new IllegalStateException("TimeSeries is null");
			if (data.get(i).isEmpty())
				logger.warning(getClass().getSimpleName() + ": time series is empty, ignoring");
			process(data.get(i));
		}
	}

	private void process(ITimeSeriesUnivariate data) {
		for (int i = 0; i < data.size(); i++) {
			Double value = data.getValue(i);
			if (value == null || MathFunctions.compareDoubles(missingValueIndicator, value)) {
				data.replaceValue(i, defaultValue);
			}
		}
	}

	@Override
	public DataProcessingCategory getPreprocessingCategory() {
		return DataProcessingCategory.DATA_CLEANING;
	}

	@Override
	public List<IDataProcessor<ITimeSeriesUnivariate>> getAlternativeParameterizations(int count) {
		return null;
	}
}