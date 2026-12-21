package com.github.TKnudsen.timeseries.data.uncertainty;

import com.github.TKnudsen.ComplexDataObject.data.uncertainty.IUncertainty;

/**
 * interface for temporal uncertainty.
 *
 * @author Juergen Bernard
 * @version 1.04
 * @since 2017
 */
public interface IUncertaintyAtTimeStamp<U extends IUncertainty<?>> {

	public U getUncertainty(Long timeStamp);

	@Deprecated // avoid index-based access on time series. you never know how the time stamps
				// are represented internally.
	public U getUncertainty(int index);
}
