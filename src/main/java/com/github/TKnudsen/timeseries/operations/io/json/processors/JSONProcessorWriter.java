package com.github.TKnudsen.timeseries.operations.io.json.processors;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.TKnudsen.timeseries.data.univariate.ITimeSeriesUnivariate;
import com.github.TKnudsen.timeseries.operations.preprocessing.TimeSeriesProcessor;

/**
 * @author Juergen Bernard
 * @version 1.01
 * @since 2017
 */
public class JSONProcessorWriter {

	public static String create(TimeSeriesProcessor<ITimeSeriesUnivariate> maxNormalization) {
		ObjectMapper mapper = new ObjectMapper();
		mapper.enableDefaultTyping(ObjectMapper.DefaultTyping.NON_FINAL);

		String writeValueAsString;
		try {
			writeValueAsString = mapper.writeValueAsString(maxNormalization);
			return writeValueAsString;
		} catch (JsonProcessingException e) {
			e.printStackTrace();
		}
		return null;
	}
}
