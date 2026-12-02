/**
 * Name........: GroupNameValuesContainer.java
 * Description.: 
 * Author......: Max Herfort
 * Web.........: https://www.inetsoftware.de
 * Company.....: i-net software GmbH
 * License.....: GNU LGPL 2.1 or later, see licence-LGPL.txt
 */
package com.inet.jfree.chart.labels;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

/**
 * This contains the results of group name formula for each chart item.
 * Is used if the dataset don't supports String as a item name, e.g. continuous Date and Number charts.
 */
public class GroupNameValuesContainer {
    
    private List<HashMap<Integer, String>> values = new ArrayList<HashMap<Integer, String>>();

    /**
     * Returns the value of a series .
     * @param series the series number
     * @param item the item number
     * @return the value or null
     */
    public String get( int series, int item ) {
        if( series >= 0 && series < values.size() ) {
            HashMap<Integer, String> currentSeries = values.get( series );
            String value = currentSeries.get( Integer.valueOf( item ) );
            if( value != null ) {
                return value;
            }
        }
        return "";
    }

    /**
     * Adds a value to this container.
     * @param series the series number
     * @param item the item number
     * @param value the value
     */
    public void add( int series, int item, String value ) {
        while( series >= values.size() ) {
            values.add( new HashMap<Integer, String>() );
        }
        HashMap<Integer, String> currentSeries = values.get( series );
        currentSeries.put( Integer.valueOf( item ), value );
    }

    /**
     * Returns a series of group name values belongs to same sum or group.
     * @param series the series index
     * @return the series hash map or null
     */
    public HashMap<Integer, String> getSeries( int series ) {
        if (series >= 0 && series < values.size()) {
            return values.get( series );
        } else {
            return null;
        }
    }
    
    /**
     * Adds a new series to container.
     * @param series the series (<code>null</code> not permitted)
     * @throws IllegalArgumentException if series is null
     */
    public void addSeries(HashMap<Integer, String> series) {
        if (series == null) {
            throw new IllegalArgumentException( "Parameter 'series' is null" );
        }
        values.add( series );
    }

}
