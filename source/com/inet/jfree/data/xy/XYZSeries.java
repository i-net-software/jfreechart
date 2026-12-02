package com.inet.jfree.data.xy;

import com.inet.jfree.data.general.SeriesChangeEvent;

/**
 * @author MaxH
 *
 * Represents a sequence of zero or more data items in the form (x, y, z).  By 
 * default, items in the series will be sorted into ascending order by x-value,
 * and duplicate x-values are permitted.  Both the sorting and duplicate 
 * defaults can be changed in the constructor.  Y-values and Z-values can be 
 * <code>null</code> to represent missing values.
 */
public class XYZSeries extends XYSeries {

    /**
     * Creates a new empty  xyz series.  By default, items added to the series will 
     * be sorted into ascending order by x-value, and duplicate x-values will 
     * be allowed.
     *
     * @param key  the series key (<code>null</code> not permitted)
     */
    public XYZSeries(Comparable key) {
        super(key, true, true);
    }
    
    /**
     * Adds a data item to the series and sends a {@link SeriesChangeEvent} to 
     * all registered listeners.
     *
     * @param x  the x value
     * @param y  the y value
     * @param z  the z value
     */
    public void add(double x, double y, double z) {
        add(new Double(x), new Double(y), new Double(z), true);
    }
    
    /**
     * Adds new data to the series and sends a {@link SeriesChangeEvent} to 
     * all registered listeners.
     * <P>
     * Throws an exception if the x-value is a duplicate AND the 
     * allowDuplicateXValues flag is false.
     *
     * @param x  the x-value (<code>null</code> not permitted)
     * @param y  the y-value (<code>null</code> permitted)
     * @param z  the z-value (<code>null</code> permitted)
     */
    public void add(Number x, Number y, Number z) {
        add(x, y, z, true);
    }
    
    /**
     * Adds new data to the series and, if requested, sends a 
     * {@link SeriesChangeEvent} to all registered listeners.
     * <P>
     * Throws an exception if the x-value is a duplicate AND the 
     * allowDuplicateXValues flag is false.
     *
     * @param x  the x-value (<code>null</code> not permitted)
     * @param y  the y-value (<code>null</code> permitted)
     * @param z  the z-value (<code>null</code> permitted)
     * @param notify  a flag the controls whether or not a 
     *                {@link SeriesChangeEvent} is sent to all registered 
     *                listeners.
     */
    public void add(Number x, Number y, Number z, boolean notify) {
        if (x == null) {
            throw new IllegalArgumentException("Null 'x' argument.");
        }
        XYZDataItem item = new XYZDataItem(x, y, z);
        add(item, notify);
    }
    
    
}
