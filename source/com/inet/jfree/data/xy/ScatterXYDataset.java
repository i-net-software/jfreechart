package com.inet.jfree.data.xy;

import com.inet.jfree.data.DomainInfo;
import com.inet.jfree.data.Range;
import com.inet.jfree.data.RangeInfo;
import com.inet.jfree.data.general.DatasetChangeEvent;

/**
 * @author MaxH
 * 
 * 
 *
 */
public class ScatterXYDataset extends AbstractXYDataset implements InetSeriesDataset, XYDataset, DomainInfo, RangeInfo {
    
    private XYSeriesCollection data;

    /** The minimum range value. */
    private double rangeMin;

    /** The maximum range value. */
    private double rangeMax;

    /**
     * Creates a new empty dataset(xy) for scatter chart.
     */
    public ScatterXYDataset() {
        this.data = new XYSeriesCollection();
        this.rangeMin = Double.POSITIVE_INFINITY;
        this.rangeMax = Double.NEGATIVE_INFINITY;
    }
    
    /**
     * Adds a series to the collection and sends a {@link DatasetChangeEvent} 
     * to all registered listeners.
     *
     * @param series  the series (<code>null</code> not permitted)
     */
    public void addSeries(XYSeries series) {
        this.data.addSeries(series);
        for (int index=0; index<series.getItemCount(); index++) {
            Number yValue = series.getY(index);
            if (yValue != null) {
                double y = yValue.doubleValue();
                if (y < rangeMin) {
                    rangeMin = y;
                }
                if (y > rangeMax) {
                    rangeMax = y;
                }
            }
        }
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
    public int getSeriesCount() {
        return this.data.getSeriesCount();
    }

    /**
     * {@inheritDoc}
     */
    public Comparable getSeriesKey( int series ) {
        return this.data.getSeriesKey(series);
    }

    /**
     * {@inheritDoc}
     */
    public int getItemCount( int series ) {
        return this.data.getItemCount(series);
    }

    /**
     * {@inheritDoc}
     */
    public Number getX( int series, int item ) {
        return this.data.getX(series, item);
    }

    /**
     * {@inheritDoc}
     */
    public Number getY( int series, int item ) {
        return this.data.getY(series, item);
    }

    /**
     * {@inheritDoc}
     */
    public Range getDomainBounds( boolean includeInterval ) {
        return this.data.getDomainBounds(includeInterval);
    }

    /**
     * {@inheritDoc}
     */
    public double getDomainLowerBound( boolean includeInterval ) {
        return this.data.getDomainLowerBound(includeInterval);
    }

    /**
     * {@inheritDoc}
     */
    public double getDomainUpperBound( boolean includeInterval ) {
        return this.data.getDomainUpperBound(includeInterval);
    }

    /**
     * {@inheritDoc}
     */
    public Range getRangeBounds( boolean includeInterval ) {
        return new Range(rangeMin, rangeMax);
    }

    /**
     * {@inheritDoc}
     */
    public double getRangeLowerBound( boolean includeInterval ) {
        return rangeMin;
    }

    /**
     * {@inheritDoc}
     */
    public double getRangeUpperBound( boolean includeInterval ) {
        return rangeMax;
    }

}
