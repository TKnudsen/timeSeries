package com.github.TKnudsen.timeseries.data;

import java.util.SortedMap;

import com.github.TKnudsen.ComplexDataObject.data.ranking.Ranking;
import com.github.TKnudsen.ComplexDataObject.data.time.TimeDuration;
import com.github.TKnudsen.ComplexDataObject.data.time.TimeInterval;
import com.github.TKnudsen.timeseries.data.primitives.TimeIntervalLabel;

/**
 * models labeling tasks for time-oriented data
 *
 * @author Juergen Bernard
 * @version 1.04
 * @since 2017
 * @deprecated labeling behavior too complex. needs refinement.
 */
public interface ITemporalLabeling<O extends Object> {

	public void addEventLabel(long timeStamp, O label);

	public void addTimeDurationLabel(long timeStamp, TimeDuration duration, O label);

	public void addTimeIntervalLabel(TimeInterval interval, O label);

	public void addTimeIntervalLabel(TimeIntervalLabel<O> timeIntervalLabel);

	public SortedMap<Long, O> getEventLabels();

	public void setEventLabels(SortedMap<Long, String> eventLabels);

	public Ranking<TimeIntervalLabel<O>> getIntervalLabels();

	public void setIntervalLabels(Ranking<TimeIntervalLabel<String>> intervalLabels);
}
