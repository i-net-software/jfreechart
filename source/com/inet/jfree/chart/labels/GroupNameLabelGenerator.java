/**
 * Name........: GroupNameLabelGenerator.java
 * Description.: 
 * Author......: Max Herfort
 * Web.........: https://www.inetsoftware.de
 * Company.....: i-net software GmbH
 * License.....: GNU LGPL 2.1 or later, see licence-LGPL.txt
 */
package com.inet.jfree.chart.labels;

import java.text.DateFormat;
import java.text.NumberFormat;
import java.util.Date;

import com.inet.jfree.data.xy.XYDataset;

/**
 * A generator for chart items in the plot, which shows the group name values.
 */
public class GroupNameLabelGenerator extends StandardXYItemLabelGenerator {

    /** A number formatter for the x value. */
    private NumberFormat xFormat;

    /** A date formatter for the x value. */
    private DateFormat xDateFormat;

    /** A formatter for the y value. */
    private NumberFormat yFormat;
    
    private GroupNameValuesContainer groupNameValues;

    /**
     * Creates an item label generator using the specified number formatters.
     * @param formatString the item label format string (<code>null</code> not permitted)
     * @param xFormat the format object for the x values (<code>null</code> not permitted)
     * @param yFormat the format object for the y values (<code>null</code> not permitted)
     */
    public GroupNameLabelGenerator( String formatString, NumberFormat xFormat, NumberFormat yFormat ) {
        super( formatString, xFormat, yFormat );
        this.xFormat = xFormat;
        this.yFormat = yFormat;
    }

    /**
     * Creates an item label generator using the specified formatters.
     * @param formatString the item label format string (<code>null</code> not permitted)
     * @param xFormat the format object for the x values (<code>null</code> not permitted)
     * @param yFormat the format object for the y values (<code>null</code> not permitted)
     */
    public GroupNameLabelGenerator( String formatString, DateFormat xFormat, NumberFormat yFormat ) {
        super( formatString, xFormat, yFormat );
        this.xDateFormat = xFormat;
        this.yFormat = yFormat;
    }    

    /**
     * {@inheritDoc}
     */
    @Override
    protected Object[] createItemArray(XYDataset dataset, int series,
                                       int item) {
        Object[] result = new Object[3];
        result[0] = dataset.getSeriesKey(series).toString();
        
        if (groupNameValues != null) {
            result[1] = groupNameValues.get( series, item );
        } else {
            double x = dataset.getXValue(series, item);
            if (this.xDateFormat != null) {
                result[1] = this.xDateFormat.format(new Date((long) x));
            }
            else {
                result[1] = this.xFormat.format(x);
            }
        }

        double y = dataset.getYValue(series, item);
        if (Double.isNaN(y) && dataset.getY(series, item) == null) {
            result[2] = "null";
        }
        else {
            result[2] = this.yFormat.format(y);
        }
        return result;
    }
    
    /**
     * Sets the labels resulting from group name formula.
     * @param values the labels (null permitted)
     */
    public void setGroupNameValues(GroupNameValuesContainer values) {
        this.groupNameValues = values;
    }
}
