package com.github.TKnudsen.timeseries.operations.preprocessing;

import com.github.TKnudsen.ComplexDataObject.model.processors.IDataProcessor;
import com.github.TKnudsen.ComplexDataObject.model.processors.IParameterSupport;
import com.github.TKnudsen.timeseries.data.ITimeSeries;

/**
 * interface for time series processing routines
 *
 * @author Juergen Bernard
 * @version 1.04
 * @since 2016
 */
public interface ITimeSeriesPreprocessor<TS extends ITimeSeries<?>> extends IDataProcessor<TS>, IParameterSupport<TS> {

}