package com.github.TKnudsen.timeseries.data;

import java.util.EventListener;

/**
 * Interface for classes that may be attached to a producer of {@link TimeSeriesEvent} to be informed about
 * changes in the data.
 *
 * @author Juergen Bernard
 * @version 1.02
 * @since 2015
 */
public interface ITimeSeriesListener<TS extends ITimeSeries<?>> extends EventListener {

	/**
	 * Will be called when the values of a time series have been changed.
	 * 
	 * @param timeSeriesEvent event
	 */
	void valueDomainChanged(TimeSeriesEvent<TS> timeSeriesEvent);

	/**
	 * Will be called when the time / temporal information of a time series have
	 * been changed.
	 * 
	 * @param timeSeriesEvent event
	 */
	void temporalDomainChanged(TimeSeriesEvent<TS> timeSeriesEvent);
}
