package com.inet.jfree.data.xy;

import java.util.ArrayList;
import java.util.List;

import org.jfree.ui.TextAnchor;

import com.inet.jfree.chart.axis.NumberTick;
import com.inet.jfree.data.Range;

/**
 * This is a dataset for the polar chart to calculate the stacked values. 
 */
public class PolarXYDataset extends XYSeriesCollection {
    
    /** Flag that control whether this dataset returns stacked value or not.*/
    private final boolean isStacked;
    
    /** The angles that are marked with gridlines. */
    private List angleTicks;
    
    /**
     * Creates a new instance of PolarXYDataset.
     * @param isStacked a flag that control whether this dataset returns stacked value or not. 
     */
    public PolarXYDataset(boolean isStacked) {
        this.isStacked = isStacked;
        this.angleTicks = new ArrayList();
    }
    
    /**
     * Creates a NumberTick for ValueAxis of Polar chart.
     * @param name tick name
     * @param value tick unit
     * @return a NumberTick with name and value.
     */
    private static NumberTick getNumberTick(String name, double value) {
        return new NumberTick(new Double(value), name, TextAnchor.CENTER, TextAnchor.CENTER, 0.0);
    }
    
    /**
     * Gets the list of angles that are marked with gridlines.
     * @return a list
     */
    public List getAngleTicks() {
        return this.angleTicks;
    }
    
    /**
     * Returns a flag that control whether this dataset returns stacked value or not.
     * @return a boolean flag.
     */
    public boolean isStacked() {
        return this.isStacked;
    }
    
    /**
     * Returns the y-value for the specified series and item.
     *
     * @param series  the series (zero-based index)
     * @param index  the index of the item of interest (zero-based)
     *
     * @return The value (possibly <code>null</code>).
     */
    @Override
    public Number getY(int series, int index) {
        return new Double(this.getYValue(series, index));
    }
    
    /**
     * Returns the value of original dataset.
     * @param series the series index (zero-based) 
     * @param index the item index (zero-based)
     * @return the value
     */
    private double getSuperYValue(int series, int index) {
        double result = 0.0;
        Number y = super.getY(series, index);
        if (y != null) {
            result = y.doubleValue();   
        }
        return result; 
    }
    
    /**
     * Returns the y-value (as a double primitive) for an item within a series.
     * If the {@link #isStacked()} true is, returns stacked value.
     * @param series  the series index (zero-based)
     * @param item  the item index (zero-based)
     * 
     * @return The value.
     */
    @Override
    public double getYValue(int series, int item) {
        double radius = 0.0;
        if (isStacked) {
            double theta = super.getXValue(series, item);
            radius = getSuperYValue(series, item);
            for(int j=series-1; j>=0; j--) {
                if (super.getXValue(j, item) == theta) {
                    radius = radius + getSuperYValue(j, item);
                }
            }
        } else {
            radius = getSuperYValue(series, item);
        }
        return radius;   
    }
    
    /**
     * Returns the y-value (as a double primitive) for an item within a series.
     * @param series the series index (zero-based)
     * @param index the item index (zero-based)
     * @return The value.
     */
    public double getNonStackedYValue(int series, int index) {
        return getSuperYValue(series, index);
    }
    
    /**
     * Converts the names array to a list of NumberTicks for ValueAxis.
     * @param names array (<code>null</code> not permitted)
     */
    public void setCategories(String[] names) {
        if (names == null) {
            throw new IllegalArgumentException("Null 'names' argument.");
        }
        final double tick = 360.0 / names.length;
        double currentTick = 0.0;
        for (int i=0; i<names.length; i++) {
            angleTicks.add(getNumberTick(names[i], currentTick));
            currentTick = currentTick + tick;
        }
    }
    
    /**
     * Returns the range of the values in this dataset's range.
     *
     * @param includeInterval  ignored.
     *
     * @return The range (or <code>null</code> if the dataset contains no
     *     values).
     */
    @Override
    public Range getRangeBounds(boolean includeInterval) {
        if (!isStacked) {
            return super.getRangeBounds( includeInterval );
        }
        double lower = Double.POSITIVE_INFINITY;
        double upper = Double.NEGATIVE_INFINITY;
        int seriesCount = getSeriesCount();
        if (seriesCount < 1) {
            return null;
        }
        for ( int i = 0; i < getSeries( 0 ).getItemCount(); i++ ) {
            double l = 0;
            double u = 0;
            for (int s = 0; s < seriesCount; s++) {
                XYSeries series = getSeries(s);
                Number value = series.getY( i );
                if (value != null) {
                    double valueY = value.doubleValue();
                    if (!Double.isNaN(valueY)) {
                        l = Math.min( l, l + valueY );
                        u = Math.max( u, u + valueY );
                    }
                }
            }           
            lower = Math.min(lower, l);
            upper = Math.max(upper, u);
        }
        if (lower > upper) {
            return null;
        }
        else {
            return new Range(lower, upper);
        }
    }

    /**
     * Returns the minimum y-value in the dataset.
     *
     * @param includeInterval  a flag that determines whether or not the
     *                         y-interval is taken into account.
     *
     * @return The minimum value.
     */
    @Override
    public double getRangeLowerBound(boolean includeInterval) {
        if (!isStacked) {
            return super.getRangeLowerBound( includeInterval );
        }
        Range range = getRangeBounds( includeInterval );
        if (range != null) {
            return range.getLowerBound();
        } else {
            return Double.NaN;
        }
    }

    /**
     * Returns the maximum y-value in the dataset.
     *
     * @param includeInterval  a flag that determines whether or not the
     *                         y-interval is taken into account.
     *
     * @return The maximum value.
     */
    @Override
    public double getRangeUpperBound(boolean includeInterval) {
        if (!isStacked) {
            return super.getRangeUpperBound( includeInterval );
        }
        Range range = getRangeBounds( includeInterval );
        if (range != null) {
            return range.getUpperBound();
        } else {
            return Double.NaN;
        }
    }

}
