package com.github.TKnudsen.timeseries.data.univariate.symbolic;

import java.util.Map;

import com.github.TKnudsen.timeseries.data.ITimeSeries;

/**
 * Interface for symbolic univariate time series with Symbol distributions. Use case: uncertainty data modeling,
 * representations of label probabilities over time. modeled with String.
 *
 * @author Juergen Bernard
 * @version 1.01
 * @since 2015
 */
public interface ITimeSeriesSymbolicDistribution extends ITimeSeries<Map<String, Double>> {

}
