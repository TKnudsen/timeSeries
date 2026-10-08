package com.github.TKnudsen.timeseries.operations.workflow;

import com.github.TKnudsen.ComplexDataObject.data.features.numericalData.NumericalFeatureVector;
import com.github.TKnudsen.ComplexDataObject.model.workflow.IDataMiningWorkflow;
import com.github.TKnudsen.timeseries.data.ITimeSeries;

/**
 * <p>
 * Data mining pipeline interface for time series: a fixed sequence of pre-processors,
 * one descriptor and feature processors, specialized to {@code TS} as the input type
 * and {@code NumericalFeatureVector} as the output, per {@link IDataMiningWorkflow}.
 * </p>
 *
 * <p>
 * Named "workflow" for its data mining role (see {@link IDataMiningWorkflow}), not for
 * orchestration capability: it is a plain function over a fixed step sequence, not a
 * branching or stateful process.
 * </p>
 *
 * @version 1.04
 * @since 2016
 */
public interface ITimeSeriesDataMiningWorkflow<TS extends ITimeSeries<?>>
		extends IDataMiningWorkflow<TS, Double, NumericalFeatureVector> {
}
