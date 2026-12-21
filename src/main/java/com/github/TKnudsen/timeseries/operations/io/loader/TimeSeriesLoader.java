package com.github.TKnudsen.timeseries.operations.io.loader;

import java.util.function.Function;

import com.github.TKnudsen.timeseries.data.ITimeSeries;

/**
 * loads a ITimeSeries from file.
 *
 * @author Juergen Bernard
 * @version 1.02
 * @since 2018
 */
public interface TimeSeriesLoader<TS extends ITimeSeries<?>> extends Function<String, TS> {

}
