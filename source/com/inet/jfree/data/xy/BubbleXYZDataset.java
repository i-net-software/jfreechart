package com.inet.jfree.data.xy;

import com.inet.jfree.data.general.DatasetChangeEvent;

/**
 * @author MaxH
 *
 */
public class BubbleXYZDataset extends AbstractXYZDataset implements InetSeriesDataset, XYZDataset {
    
    private XYSeriesCollection data;
    
    /**
     * Creates a new empty dataset(xyz) for bubble chart.
     */
    public BubbleXYZDataset() {
        this.data = new XYSeriesCollection();
    }

    /**
     * Adds a series to the collection and sends a {@link DatasetChangeEvent} 
     * to all registered listeners.
     *
     * @param series  the series (<code>null</code> not permitted)
     */
    public void addSeries(XYSeries series) {
        this.data.addSeries(series);
    }

    /**
     * Removes a series from the collection and sends a 
     * {@link DatasetChangeEvent} to all registered listeners.
     *
     * @param series  the series index (zero-based)
     */
    public void removeSeries(int series) {
        this.data.removeSeries(series);
    }
    
    /**
     * {@inheritDoc}
     */
    @Override
    public int getSeriesCount() {
        return this.data.getSeriesCount();
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Comparable getSeriesKey(int series) {
        return this.data.getSeriesKey(series);
    }

    /**
     * {@inheritDoc}
     */
    public Number getZ(int series, int item) {
        XYZSeries ts = (XYZSeries) this.data.getSeries(series);
        XYZDataItem xyzItem = (XYZDataItem)ts.getDataItem(item);
        return xyzItem.getZ();
    }

    /**
     * {@inheritDoc}
     */
    public int getItemCount(int series) {
        return this.data.getItemCount(series);
    }

    /**
     * {@inheritDoc}
     */
    public Number getX(int series, int item) {
        return this.data.getX(series, item);
    }

    /**
     * {@inheritDoc}
     */
    public Number getY(int series, int item) {
        return this.data.getY(series, item);
    }

}
