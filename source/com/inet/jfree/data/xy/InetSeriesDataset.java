package com.inet.jfree.data.xy;

import com.inet.jfree.data.general.DatasetChangeEvent;

/**
 * @author MaxH
 *
 * The interface through which JFreeChart obtains data in the form of (x, y, z)
 * items - used for XY and XYZ plots.
 */
public interface InetSeriesDataset extends XYDataset {
    
    /**
     * Adds a series to the collection and sends a {@link DatasetChangeEvent} 
     * to all registered listeners.
     *
     * @param series  the series (<code>null</code> not permitted)
     */
    public void addSeries(XYSeries series);

    /**
     * Removes a series from the collection and sends a 
     * {@link DatasetChangeEvent} to all registered listeners.
     *
     * @param series  the series index (zero-based)
     */
    public void removeSeries(int series);

}
