/*
 * Created on 15.03.2007
 *
 * To change the template for this generated file go to
 * Window - Preferences - Java - Code Generation - Code and Comments
 */
package com.inet.jfree.data.category;


import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.ResourceBundle;

import com.inet.jfree.data.DataUtilities;
import com.inet.jfree.data.general.AbstractSeriesDataset;

/**
 * @author MaxH
 *
 * A category dataset for a stock chart (HL, HLOC)
 */
public class StockCategoryDataset extends AbstractSeriesDataset
                                  implements IntervalOHLCCategoryDataset {
    
    /** The series keys. */
    private Comparable[] seriesKeys;

    /** The category keys. */
    private Comparable[] categoryKeys;

    /** Storage for the start value data. */
    private Number[][] startData;

    /** Storage for the end value data. */
    private Number[][] endData;
    
    /** Storage for the open value data. */
    private Number[][] openData;

    /** Storage for the close value data. */
    private Number[][] closeData;
    
    
    //  private Number[] volume;  // in DefaultHighLowDataset für CandlestickRenderer

    /**
     * Creates a new dataset.
     *
     * @param starts  the starting values for the intervals
     * @param ends  the ending values for the intervals
     */
    public StockCategoryDataset(double[][] starts, double[][] ends) {
        this(
            DataUtilities.createNumberArray2D(starts),
            DataUtilities.createNumberArray2D(ends)
        );
    }
    
    /**
     * Creates a new dataset.
     *
     * @param starts  the starting values for the intervals
     * @param ends  the ending values for the intervals
     * @param opens  the open values for the intervals
     * @param closes  the close values for the intervals. 
     */
    public StockCategoryDataset( double[][] starts, double[][] ends,
                                 double[][] opens,  double[][] closes ) {
        this(
            DataUtilities.createNumberArray2D(starts),
            DataUtilities.createNumberArray2D(ends),
            DataUtilities.createNumberArray2D(opens),
            DataUtilities.createNumberArray2D(closes)
        );
    }
    
    /**
     * Creates a new dataset.
     * 
     * @param seriesKeys the series keys
     * @param categoryKeys  the categories
     * @param starts  the starting values for the intervals
     * @param ends  the ending values for the intervals
     * @param opens  the open values for the intervals
     * @param closes  the close values for the intervals
     * {@link #setSeriesKeys(Comparable[])}
     */
    public StockCategoryDataset( Comparable[] seriesKeys,
                                 Comparable[] categoryKeys,
                                 double[][] starts, double[][] ends,
                                 double[][] opens,  double[][] closes ) {
        this( seriesKeys,
              categoryKeys,
              DataUtilities.createNumberArray2D(starts),
              DataUtilities.createNumberArray2D(ends),
              (opens != null)? DataUtilities.createNumberArray2D(opens)  : null,
              (closes != null)?DataUtilities.createNumberArray2D(closes) : null
        );
    }

    /**
     * Constructs a dataset and populates it with data from the array.
     * <p>
     * The arrays are indexed as data[series][category].  Series and category
     * names are automatically generated - you can change them using the
     * {@link #setSeriesKeys(Comparable[])} and 
     * {@link #setCategoryKeys(Comparable[])} methods.
     *
     * @param starts  the start values data
     * @param ends  the end values data
     */
    public StockCategoryDataset(Number[][] starts, Number[][] ends) {
        this(starts, ends, null, null);
    }
    
    /**
     * Constructs a dataset and populates it with data from the array.
     * <p>
     * The arrays are indexed as data[series][category].  Series and category
     * names are automatically generated - you can change them using the
     * {@link #setSeriesKeys(Comparable[])} and 
     * {@link #setCategoryKeys(Comparable[])} methods.
     *
     * @param starts  the start values data
     * @param ends  the end values data
     * @param opens  the open values for the intervals
     * @param closes  the close values for the intervals. 
     */
    public StockCategoryDataset( Number[][] starts, Number[][] ends,
                                 Number[][] opens,  Number[][] closes ) {
        this(null, null, starts, ends, opens, closes );
    }

    /**
     * Constructs a StockCategoryDataset, populates it with data
     * from the arrays, and uses the supplied names for the series.
     * <p>
     * Category names are generated automatically ("Category 1", "Category 2",
     * etc).
     *
     * @param seriesNames  the series names
     * @param starts  the start values data, indexed as data[series][category]
     * @param ends  the end values data, indexed as data[series][category]
     * @param opens  the open values for the intervals
     * @param closes  the close values for the intervals. 
     */
    public StockCategoryDataset( String[] seriesNames,
                                 Number[][] starts,
                                 Number[][] ends, 
                                 Number[][] opens,
                                 Number[][] closes          ) {
        this(seriesNames, null, starts, ends, opens, closes);
    }

    /**
     * Constructs a StockCategoryDataset, populates it with data
     * from the arrays, and uses the supplied names for the series and the
     * supplied objects for the categories.
     *
     * @param seriesKeys the series keys
     * @param categoryKeys  the categories
     * @param starts  the start values data, indexed as data[series][category]
     * @param ends  the end values data, indexed as data[series][category]
     * @param opens  the open values data, indexed as data[series][category]
     * @param closes the close values data, indexed as data[series][category]. 
     */
    public StockCategoryDataset(Comparable[] seriesKeys,
                                Comparable[] categoryKeys,
                                Number[][] starts,
                                Number[][] ends,
                                Number[][] opens,
                                Number[][] closes          ) {
        
        this.startData = starts;
        this.endData   = ends;
        this.openData  = opens;
        this.closeData = closes;

        if (starts != null && ends != null) {

            String baseName = "com.inet.jfree.data.resources.DataPackageResources";
            ResourceBundle resources = ResourceBundle.getBundle(baseName);

            int seriesCount = starts.length;
            if (seriesCount != ends.length) {
                String errMsg = "StockCategoryDataset: the number "
                    + "of series in the start value dataset does "
                    + "not match the number of series in the end "
                    + "value dataset.";
                throw new IllegalArgumentException(errMsg);
            }
            if (seriesCount > 0) {

                // set up the series names...
                if (seriesKeys != null) {

                    if (seriesKeys.length != seriesCount) {
                        throw new IllegalArgumentException(
                            "The number of series keys does "
                            + "not match the number of series in the data."
                        );
                    }

                    this.seriesKeys = seriesKeys;
                }
                else {
                    String prefix = resources.getString("series.default-prefix") + " ";
                    this.seriesKeys = generateKeys(seriesCount, prefix);
                }

                // set up the category names...
                int categoryCount = starts[0].length;
                if (categoryCount != ends[0].length) {
                    String errMsg =   "StockCategoryDataset: the "
                                    + "number of categories in the start value "
                                    + "dataset does not match the number of "
                                    + "categories in the end value dataset.";
                    throw new IllegalArgumentException(errMsg);
                }
                if( categoryKeys != null ) {
                    if( categoryKeys.length != categoryCount ) {
                        throw new IllegalArgumentException( "The number of category keys does " + "not match the number of categories in the data." );
                    }
                    this.categoryKeys = categoryKeys;
                } else { // leer -> default-X generieren
                    String prefix = resources.getString( "categories.default-prefix" ) + " ";
                    this.categoryKeys = generateKeys( categoryCount, prefix );
                }

            } else {
                this.seriesKeys = null;
                this.categoryKeys = null;
            }
        }
    }
    

    /**
     * Returns the number of series in the dataset (possibly zero).
     * @return The number of series in the dataset.
     */
    public int getSeriesCount() {
        int result = 0;
        if (this.startData != null) {
            result = this.startData.length;
        }
        return result;
    }

    /**
     * Returns the item count.
     *
     * @return The item count.
     */
    public int getItemCount() {
        return this.categoryKeys.length;
    }

    /**
     * Returns a series index.
     *
     * @param series  the series key
     *
     * @return The series index.
     */
    public int getSeriesIndex(Comparable series) {
        return getSeries().indexOf(series);
    }

    /**
     * Returns the name of the specified series.
     *
     * @param series  the index of the required series (zero-based)
     *
     * @return The name of the specified series.
     */
    public Comparable getSeriesKey(int series) {
        if ((series >= getSeriesCount()) || (series < 0)) {
            throw new IllegalArgumentException("No such series : " + series);
        }
        return this.seriesKeys[series];
    }

    /**
     * Sets the names of the series in the dataset.
     *
     * @param seriesKeys  the keys of the series in the dataset
     */
    public void setSeriesKeys(Comparable[] seriesKeys) {

        // check argument...
        if (seriesKeys == null) {
            throw new IllegalArgumentException("Null 'seriesKeys' argument.");
        }

        if (seriesKeys.length != getSeriesCount()) {
            throw new IllegalArgumentException(
                "StockCategoryDataset.setSeriesKeys(): "
                + "the number of series keys does not match the data."
            );
        }

        // make the change...
        this.seriesKeys = seriesKeys;
        fireDatasetChanged();

    }

    /**
     * Returns the number of categories in the dataset.
     * <P>
     * This method is part of the CategoryDataset interface.
     *
     * @return The number of categories in the dataset.
     */
    public int getCategoryCount() {
        int result = 0;
        if (this.startData != null) {
            if (getSeriesCount() > 0) {
                result = this.startData[0].length;
            }
        }
        return result;
    }

    /**
     * Returns a list of the series in the dataset.
     * <P>
     * Supports the CategoryDataset interface.
     *
     * @return A list of the series in the dataset.
     */
    public List getSeries() {

        // the CategoryDataset interface expects a list of series, but
        // we've stored them in an array...
        if (this.seriesKeys == null) {
            return new java.util.ArrayList();
        }
        else {
            return Collections.unmodifiableList(Arrays.asList(this.seriesKeys));
        }

    }

    /**
     * Returns a list of the categories in the dataset.
     * <P>
     * Supports the CategoryDataset interface.
     *
     * @return A list of the categories in the dataset.
     */
    public List getCategories() {
        return getColumnKeys();
    }

    /**
     * Returns a list of the categories in the dataset.
     * <P>
     * Supports the CategoryDataset interface.
     *
     * @return A list of the categories in the dataset.
     */
    public List getColumnKeys() {

        // the CategoryDataset interface expects a list of categories, but
        // we've stored them in an array...
        if (this.categoryKeys == null) {
            return new ArrayList();
        }
        else {
            return Collections.unmodifiableList(
                Arrays.asList(this.categoryKeys)
            );
        }

    }

    /**
     * Sets the categories for the dataset.
     *
     * @param categoryKeys  an array of objects representing the categories in 
     *                      the dataset.
     */
    public void setCategoryKeys(Comparable[] categoryKeys) {

        // check arguments...
        if (categoryKeys == null) {
            throw new IllegalArgumentException("Null 'categoryKeys' argument.");
        }

        if (categoryKeys.length != this.startData[0].length) {
            throw new IllegalArgumentException(
                "The number of categories does not match the data."
            );
        }

        for (int i = 0; i < categoryKeys.length; i++) {
            if (categoryKeys[i] == null) {
                throw new IllegalArgumentException(
                    "StockCategoryDataset.setCategoryKeys(): "
                    + "null category not permitted.");
            }
        }

        // make the change...
        this.categoryKeys = categoryKeys;
        fireDatasetChanged();

    }

    /**
     * Returns the data value for one category in a series.
     * <P>
     * This method is part of the CategoryDataset interface.  Not particularly
     * meaningful for this class...returns the end value.
     * @param series    The required series (zero based index)
     * @param category  The required category
     * @return The data value for one category in a series (null possible).
     */
    public Number getValue(Comparable series, Comparable category) {
        int seriesIndex = getSeriesIndex(series);
        int itemIndex = getColumnIndex(category);
        return getValue(seriesIndex, itemIndex);
    }

    /**
     * Returns the data value for one category in a series.
     * <P>
     * This method is part of the CategoryDataset interface.  Not particularly
     * meaningful for this class...returns the end value.
     *
     * @param series  the required series (zero based index)
     * @param category  the required category
     *
     * @return The data value for one category in a series (null possible).
     */
    public Number getValue(int series, int category) {
        return getEndValue(series, category);
    }

    /**
     * Returns the start data value for one category in a series.
     *
     * @param series  the required series
     * @param category  the required category
     *
     * @return The start data value for one category in a series 
     *         (possibly <code>null</code>).
     */
    public Number getStartValue(Comparable series, Comparable category) {
        int seriesIndex = getSeriesIndex(series);
        int itemIndex = getColumnIndex(category);
        return getStartValue(seriesIndex, itemIndex);
    }

    /**
     * Returns the start data value for one category in a series.
     *
     * @param series  the required series (zero based index)
     * @param category  the required category
     *
     * @return The start data value for one category in a series 
     *         (possibly <code>null</code>).
     */
    public Number getStartValue(int series, int category) {

        // check arguments...
        if ((series < 0) || (series >= getSeriesCount())) {
            throw new IllegalArgumentException(
                "StockCategoryDataset.getValue(): "
                + "series index out of range.");
        }

        if ((category < 0) || (category >= getCategoryCount())) {
            throw new IllegalArgumentException(
                "StockCategoryDataset.getValue(): "
                + "category index out of range.");
        }

        // fetch the value...
        return this.startData[series][category];
    }

    /**
     * Returns the end data value for one category in a series.
     *
     * @param series  the required series
     * @param category  the required category
     *
     * @return The end data value for one category in a series (null possible).
     */
    public Number getEndValue(Comparable series, Comparable category) {
        int seriesIndex = getSeriesIndex(series);
        int itemIndex = getColumnIndex(category);
        return getEndValue(seriesIndex, itemIndex);
    }

    /**
     * Returns the end data value for one category in a series.
     *
     * @param series  the required series (zero based index)
     * @param category  the required category
     *
     * @return The end data value for one category in a series (null possible).
     */
    public Number getEndValue(int series, int category) {

        // check arguments...
        if ((series < 0) || (series >= getSeriesCount())) {
            throw new IllegalArgumentException(
                "StockCategoryDataset.getValue(): "
                + "series index out of range.");
        }

        if ((category < 0) || (category >= getCategoryCount())) {
            throw new IllegalArgumentException(
                "StockCategoryDataset.getValue(): "
                + "category index out of range.");
        }

        // fetch the value...
        return this.endData[series][category];

    }

    /**
     * Sets the start data value for one category in a series.
     * 
     * @param series  the series (zero-based index)
     * @param category  the category
     * 
     * @param value The value
     */
    public void setStartValue(int series, Comparable category, Number value) {

        // does the series exist?
        if ((series < 0) || (series > getSeriesCount())) {
            throw new IllegalArgumentException(
                "StockCategoryDataset.setValue: "
                + "series outside valid range.");
        }

        // is the category valid?
        int categoryIndex = getCategoryIndex(category);
        if (categoryIndex < 0) {
            throw new IllegalArgumentException(
                "StockCategoryDataset.setValue: "
                + "unrecognised category.");
        }

        // update the data...
        this.startData[series][categoryIndex] = value;
        fireDatasetChanged();

    }

    /**
     * Sets the end data value for one category in a series.
     *
     * @param series  the series (zero-based index)
     * @param category  the category
     *
     * @param value the value
     */
    public void setEndValue(int series, Comparable category, Number value) {

        // does the series exist?
        if ((series < 0) || (series > getSeriesCount())) {
            throw new IllegalArgumentException(
                "StockCategoryDataset.setValue: "
                + "series outside valid range.");
        }

        // is the category valid?
        int categoryIndex = getCategoryIndex(category);
        if (categoryIndex < 0) {
            throw new IllegalArgumentException(
                "StockCategoryDataset.setValue: "
                + "unrecognised category.");
        }

        // update the data...
        this.endData[series][categoryIndex] = value;
        fireDatasetChanged();

    }
    
    
    /**
     * Sets the open data value for one category in a series.
     * 
     * @param series  the series (zero-based index)
     * @param category  the category
     * 
     * @param value The value
     */
    public void setOpenValue(int series, Comparable category, Number value) {

        // does the series exist?
        if ((series < 0) || (series > getSeriesCount())) {
            throw new IllegalArgumentException(
                "StockCategoryDataset.setValue: "
                + "series outside valid range.");
        }

        // is the category valid?
        int categoryIndex = getCategoryIndex(category);
        if (categoryIndex < 0) {
            throw new IllegalArgumentException(
                "StockCategoryDataset.setValue: "
                + "unrecognised category.");
        }

        // update the data...
        this.openData[series][categoryIndex] = value;
        fireDatasetChanged();

    }

    /**
     * Sets the close data value for one category in a series.
     *
     * @param series  the series (zero-based index)
     * @param category  the category
     *
     * @param value the value
     */
    public void setCloseValue(int series, Comparable category, Number value) {

        // does the series exist?
        if ((series < 0) || (series > getSeriesCount())) {
            throw new IllegalArgumentException(
                "StockCategoryDataset.setValue: "
                + "series outside valid range.");
        }

        // is the category valid?
        int categoryIndex = getCategoryIndex(category);
        if (categoryIndex < 0) {
            throw new IllegalArgumentException(
                "StockCategoryDataset.setValue: "
                + "unrecognised category.");
        }

        // update the data...
        this.closeData[series][categoryIndex] = value;
        fireDatasetChanged();

    }
    
    /**
     * Returns the open value for the interval for a given series and category.
     *
     * @param series  the series (zero-based index)
     * @param category  the category (zero-based index)
     *
     * @return The open value (possibly <code>null</code>).
     */
    public Number getOpenValue(int series, int category) {
        if ( this.openData == null ) {
            return null;
        }
        //      check arguments...
        if ((series < 0) || (series >= getSeriesCount())) {
            throw new IllegalArgumentException(
                "StockCategoryDataset.getValue(): "
                + "series index out of range.");
        }

        if ((category < 0) || (category >= getCategoryCount())) {
            throw new IllegalArgumentException(
                "StockCategoryDataset.getValue(): "
                + "category index out of range.");
        }

        // fetch the value...
        return this.openData[series][category];
    }
    

    /**
     * Returns the open value for the interval for a given series and category.
     *
     * @param series  the series key
     * @param category  the category key
     *
     * @return The open value (possibly <code>null</code>).
     */
    public Number getOpenValue(Comparable series, Comparable category) {
        int seriesIndex = getSeriesIndex(series);
        int itemIndex = getColumnIndex(category);
        return getOpenValue(seriesIndex, itemIndex);
    }

    /**
     * Returns the close value for the interval for a given series and category.
     *
     * @param series  the series (zero-based index)
     * @param category  the category (zero-based index)
     *
     * @return The close value (possibly <code>null</code>).
     */
    public Number getCloseValue(int series, int category) {
        if ( this.closeData == null ) {
            return null;
        }
        // check arguments...
        if ((series < 0) || (series >= getSeriesCount())) {
            throw new IllegalArgumentException(
                "StockCategoryDataset.getValue(): "
                + "series index out of range.");
        }

        if ((category < 0) || (category >= getCategoryCount())) {
            throw new IllegalArgumentException(
                "StockCategoryDataset.getValue(): "
                + "category index out of range.");
        }

        // fetch the value...
        return this.closeData[series][category];
    }

    /**
     * Returns the close value for the interval for a given series and category.
     *
     * @param series  the series key
     * @param category  the category key
     *
     * @return The close value (possibly <code>null</code>).
     */
    public Number getCloseValue(Comparable series, Comparable category) {
        int seriesIndex = getSeriesIndex(series);
        int itemIndex = getColumnIndex(category);
        return getCloseValue(seriesIndex, itemIndex);
    }
    

    /**
     * Returns the index for the given category.
     *
     * @param category  the category
     *
     * @return The index.
     */
    private int getCategoryIndex(Comparable category) {
        int result = -1;
        for (int i = 0; i < this.categoryKeys.length; i++) {
            if (category.equals(this.categoryKeys[i])) {
                result = i;
                break;
            }
        }
        return result;
    }

    /**
     * Generates an array of keys, by appending a space plus an integer
     * (starting with 1) to the supplied prefix string.
     *
     * @param count  the number of keys required
     * @param prefix  the name prefix
     *
     * @return An array of <i>prefixN</i> with N = { 1 .. count}.
     */
    private Comparable[] generateKeys(int count, String prefix) {
        Comparable[] result = new Comparable[count];
        String name;
        for (int i = 0; i < count; i++) {
            name = prefix + (i + 1);
            result[i] = name;
        }
        return result;
    }

    /**
     * Returns a column key.
     *
     * @param column  the column index
     *
     * @return The column key.
     */
    public Comparable getColumnKey(int column) {
        return this.categoryKeys[column];
    }

    /**
     * Returns a column index.
     *
     * @param columnKey  the column key
     *
     * @return The column index.
     */
    public int getColumnIndex(Comparable columnKey) {
        List categories = getCategories();
        return categories.indexOf(columnKey);
    }

    /**
     * Returns a row index.
     *
     * @param rowKey  the row key
     *
     * @return The row index.
     */
    public int getRowIndex(Comparable rowKey) {
        return getSeries().indexOf(rowKey);
    }

    /**
     * Returns a list of the series in the dataset.
     * <P>
     * Supports the CategoryDataset interface.
     *
     * @return A list of the series in the dataset.
     */
    public List getRowKeys() {
        // the CategoryDataset interface expects a list of series, but
        // we've stored them in an array...
        if (this.seriesKeys == null) {
            return new java.util.ArrayList();
        }
        else {
            return Collections.unmodifiableList(Arrays.asList(this.seriesKeys));
        }
    }

    /**
     * Returns the name of the specified series.
     *
     * @param row  the index of the required row/series (zero-based)
     *
     * @return The name of the specified series.
     */
    public Comparable getRowKey(int row) {
        if ((row >= getRowCount()) || (row < 0)) {
            throw new IllegalArgumentException(
                    "The 'row' argument is out of bounds.");
        }
        return this.seriesKeys[row];
    }

    /**
     * Returns the number of categories in the dataset.  This method is part of 
     * the {@link CategoryDataset} interface.
     *
     * @return The number of categories in the dataset.
     */
    public int getColumnCount() {
        int result = 0;
        if (this.startData != null) {
            if (getSeriesCount() > 0) {
                result = this.startData[0].length;
            }
        }
        return result;
    }

    /**
     * Returns the number of series in the dataset (possibly zero).
     *
     * @return The number of series in the dataset.
     */
    public int getRowCount() {
        int result = 0;
        if (this.startData != null) {
            result = this.startData.length;
        }
        return result;
    }

    
}
