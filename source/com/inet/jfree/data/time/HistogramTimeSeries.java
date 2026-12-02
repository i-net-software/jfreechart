/**
 * Name........: HistogramTimeSeries.java
 * Description.: 
 * Author......: Max Herfort
 * Web.........: https://www.inetsoftware.de
 * Company.....: i-net software GmbH
 * License.....: GNU LGPL 2.1 or later, see licence-LGPL.txt
 */
package com.inet.jfree.data.time;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;


/**
 * Fills the item list of a time series with zero values in the gaps.
 */
public class HistogramTimeSeries extends TimeSeries {

    /**
     * Creates a instance of this.
     * @param original the original time series
     * @param groupNameValues the values of group name formula for this series
     */
    public HistogramTimeSeries( TimeSeries original, HashMap<Integer, String> groupNameValues ) {
        super( original.getKey(), original.getTimePeriodClass() );
        super.data = getData(original.getItems(), groupNameValues);
    }
    
    /**
     * Creates a copy of the item list with zero values in the gaps larger as item period.
     * @param original the original list
     * @param groupNameValues the values of group name formula for this series
     * @return the new list
     */
    private List<TimeSeriesDataItem> getData(List<TimeSeriesDataItem> original, HashMap<Integer, String> groupNameValues) {
        if (original.size() == 0) {
            return original;
        }
        List<TimeSeriesDataItem> result = new ArrayList<TimeSeriesDataItem>();
        HashMap<Integer, String> newValues = new HashMap<Integer, String>();
        for( int i = 0; i < original.size(); i++ ) { 
            TimeSeriesDataItem originalItem = original.get( i );
            if (i > 0) {
                RegularTimePeriod previous = originalItem.getPeriod().previous();
                if (original.get( i-1 ).getPeriod().compareTo( previous ) < 0) {
                    result.add( new TimeSeriesDataItem( previous, 0.0 ) );
                }
            }
            String value = groupNameValues.get( Integer.valueOf( i ) );
            newValues.put( Integer.valueOf( result.size() ), value );
            result.add( originalItem );
            if (i < original.size()-1) {
                RegularTimePeriod next = originalItem.getPeriod().next();
                if (original.get( i+1 ).getPeriod().compareTo( next ) > 0) {
                    result.add( new TimeSeriesDataItem( next, 0.0 ) );
                }
            }
        }
        groupNameValues.clear();
        groupNameValues.putAll( newValues );
        return result;
    }
}
