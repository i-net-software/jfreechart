/*
 * Created on 15.03.2007
 *
 * To change the template for this generated file go to
 * Window - Preferences - Java - Code Generation - Code and Comments
 */
package com.inet.jfree.data.category;



public interface IntervalOHLCCategoryDataset extends IntervalCategoryDataset {
    /**
     * Returns the open value for the interval for a given series and category.
     *
     * @param series  the series (zero-based index).
     * @param category  the category (zero-based index).
     *
     * @return The open value (possibly <code>null</code>).
     */
    public Number getOpenValue(int series, int category);

    /**
     * Returns the open value for the interval for a given series and category.
     *
     * @param series  the series key.
     * @param category  the category key.
     *
     * @return The open value (possibly <code>null</code>).
     */
    public Number getOpenValue(Comparable series, Comparable category);

    /**
     * Returns the close value for the interval for a given series and category.
     *
     * @param series  the series (zero-based index).
     * @param category  the category (zero-based index).
     *
     * @return The close value (possibly <code>null</code>).
     */
    public Number getCloseValue(int series, int category);

    /**
     * Returns the close value for the interval for a given series and category.
     *
     * @param series  the series key.
     * @param category  the category key.
     *
     * @return The close value (possibly <code>null</code>).
     */
    public Number getCloseValue(Comparable series, Comparable category);
}
