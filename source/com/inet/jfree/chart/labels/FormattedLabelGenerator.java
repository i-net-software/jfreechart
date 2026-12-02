/**
 * Name........: FormattedLabelGenerator
 * Description.: 
 * Author......: Max Herfort
 * Web.........: https://www.inetsoftware.de
 * Company.....: i-net software GmbH
 * License.....: GNU LGPL 2.1 or later, see licence-LGPL.txt
 */
package com.inet.jfree.chart.labels;

import java.text.DateFormat;
import java.text.Format;
import java.text.MessageFormat;
import java.text.NumberFormat;


import com.inet.jfree.data.DataUtilities;
import com.inet.jfree.data.category.CategoryDataset;
import com.inet.jfree.data.category.StackedCategoryDataset;

/**
 * This is a extension to the default label generator of JFreeChart.
 * This generates chart labels  with the specified formatter.
 */
public class FormattedLabelGenerator extends AbstractCategoryItemLabelGenerator implements CategoryItemLabelGenerator {

    private boolean getCumulativeValue = false;
    private boolean getPercentValue = false;
    private final String nullValueString= "-";
        
    /** 
     * A number formatter used to preformat the value before it is passed to 
     * the MessageFormat object. 
     */
    private NumberFormat numberFormat;

    /**
     * A date formatter used to preformat the value before it is passed to the
     * MessageFormat object.
     */ 
    private DateFormat dateFormat;
    
    /**
     * A number formatter used to preformat the percentage value before it is 
     * passed to the MessageFormat object.
     */ 
    private NumberFormat percentFormat;
       
    /* 
     * The label format string used by a <code>MessageFormat</code> object to 
     * combine the standard items:  {0} = series name, {1} = category, 
     * {2} = value, {3} = value as a percentage of the column total.
     */    
    public static final String PATTERN_LABEL = "{0}";
    public static final String PATTERN_VALUE = "{2}";
    public static final String PATTERN_PERCENT = "{3}";
    
    public static final String PATTERN_LABEL_VALUE = "{0} {2}";
    public static final String PATTERN_LABEL_PERCENT = "{0} {3}";
    
    
    /**
     * Creates a label generator with the specified number formatter.
     * @param pattern the label format string (<code>null</code> not permitted)
     * @param format the number formatter (<code>null</code> not permitted)
     */
    private FormattedLabelGenerator(String pattern, NumberFormat format) {
        super(pattern, format);
        this.numberFormat = format;
        this.dateFormat = null;
        this.percentFormat = null;
    }
    
    /**
     * Creates a label generator with the specified date formatter.
     * @param pattern the label format string (<code>null</code> not permitted)
     * @param format the date formatter (<code>null</code> not permitted)
     */
    private FormattedLabelGenerator(String pattern, DateFormat format) {
        super(pattern, format);
        this.numberFormat = null;
        this.dateFormat = format;
        this.percentFormat = null;
    }
    
    /**
     * Creates a instance to generate non percent and stacked values.
     * @param pattern the label format string (<code>null</code> not permitted)
     * @param format the formatter (<code>null</code> not permitted)
     * @return a label generator with the specified formatter.
     */
    public static CategoryItemLabelGenerator getCumulativeInstance(String pattern, Format format) {
        FormattedLabelGenerator generator = (FormattedLabelGenerator)getInstance(pattern, format);
        if (generator != null) {
            generator.getCumulativeValue = true;            
        }
        return generator;
    }
    
    /**
     * Creates a instance to generate percent and stacked values.
     * @param pattern the label format string (<code>null</code> not permitted)
     * @param format the formatter (<code>null</code> not permitted)
     * @return a label generator with the specified formatter.
     */
    public static CategoryItemLabelGenerator getPercentCumulativeInstance(String pattern, Format format) {
        FormattedLabelGenerator generator = (FormattedLabelGenerator)getCumulativeInstance(pattern, format);
        if (generator != null) {
            generator.getPercentValue = true;
        }
        return generator;
    }
    
    /**
     * Creates a instance to generate percent non stacked values.
     * @param pattern the label format string (<code>null</code> not permitted)
     * @param format the formatter (<code>null</code> not permitted)
     * @return a label generator with the specified formatter.
     */
    public static CategoryItemLabelGenerator getPercentInstance(String pattern, Format format) {
        FormattedLabelGenerator generator = (FormattedLabelGenerator)getInstance(pattern, format);
        if (generator != null) {
            generator.getPercentValue = true;
        }
        return generator;
    }
    
    /**
     * Creates a instance to generate non percent and non stacked values.
     * @param pattern the label format string (<code>null</code> not permitted)
     * @param format the formatter (<code>null</code> not permitted)
     * @return a label generator with the specified formatter.
     */
    public static CategoryItemLabelGenerator getInstance (String pattern, Format format) {
        FormattedLabelGenerator generator = null;
        if (format instanceof NumberFormat) {
            generator = new FormattedLabelGenerator(pattern, (NumberFormat) format);
        } else if (format instanceof DateFormat) {
            generator = new FormattedLabelGenerator(pattern, (DateFormat)format); 
        }
        return generator;
    }
    
    /**
     * Creates the array of items that can be passed to the 
     * {@link MessageFormat} class for creating labels.
     *
     * @param dataset  the dataset (<code>null</code> not permitted)
     * @param row  the row index (zero-based)
     * @param column  the column index (zero-based)
     *
     * @return The items (never <code>null</code>).
     */
    @Override
    protected Object[] createItemArray(CategoryDataset dataset, 
                                       int row, int column) {
        Object[] result = new Object[4];
        result[0] = dataset.getRowKey(row).toString();
        result[1] = dataset.getColumnKey(column).toString();
        Number value = getValue(dataset, row, column);
        if (value != null) {
            if (this.numberFormat != null) {
                result[2] = this.numberFormat.format(value);  
            }
            else if (this.dateFormat != null) {
                result[2] = this.dateFormat.format(value);
            }
        }
        else {
            result[2] = this.nullValueString;   
        }
        if (value != null && this.percentFormat != null) {
            double total = DataUtilities.calculateColumnTotal(dataset, column);
            double percent = 0.0;
            if (value.doubleValue() > 0) {
                percent = value.doubleValue() / total;
            }
            result[3] = this.percentFormat.format(percent);
        } else {
            result[3] = this.nullValueString;   
        }
        return result;
    }
    
    /**
     * Returns a value from the table.
     * @param dataset the source dataset
     * @param row the row index (zero-based)
     * @param column the column index (zero-based)
     * @return the value (possibly <code>null</code>).
     * @throws IndexOutOfBoundsException if the <code>row</code> 
     *         or <code>column</code> is out of bounds.
     */
    private Number getValue (CategoryDataset dataset, int row, int column) {
        Number result = null;
        if (dataset instanceof StackedCategoryDataset) {
            result = getStackedCategoryDatasetValue((StackedCategoryDataset)dataset, row, column);
        } else {
            if (getCumulativeValue) {
                result = getCumulativeValue(dataset, row, column);
            } else {
                result = dataset.getValue(row, column);
            }
            if (result != null && getPercentValue) {
                result = new Double(result.doubleValue() / getTotalPercentValue(dataset, column));
            }
        }
        return result;
    }
    
    /**
     * Returns a value from the {@link StackedCategoryDataset}.
     * @param dataset the source dataset
     * @param row the row index (zero-based)
     * @param column the column index (zero-based)
     * @return the value (possibly <code>null</code>).
     * @throws IndexOutOfBoundsException if the <code>row</code> 
     *         or <code>column</code> is out of bounds.
     */
    private Number getStackedCategoryDatasetValue(StackedCategoryDataset dataset, int row, int column) {
        Number result = null;
        if (getCumulativeValue) {
            if (getPercentValue) {
                result = dataset.getValue(row, column);
            } else {
                result = dataset.getStackedValue(row, column);
            }
        } else {
            if (getPercentValue) {
                result = dataset.getPercentValue(row, column);
            } else {
                result = dataset.getOriginalValue(row, column);
            }
        }
        return result;
    }
    
    /**
     * Returns the total of current column.
     * @param dataset the source dataset
     * @param column the column index (zero-based)
     * @return the total value or 0.0d if the dataset has no data.
     */
    private static double getTotalPercentValue(CategoryDataset dataset, int column) {
        double total = 0.0;
        int rowCount = dataset.getRowCount();
        for (int r = 0; r < rowCount; r++) {
            Number n = dataset.getValue(r, column);
            if (n != null) {
                total += n.doubleValue();   
            }
        }
        return total;
    }
    
    /**
     * Returns a cumulative value from non stacked dataset.
     * @param dataset the source dataset
     * @param series the row index (zero-based)
     * @param category the column index (zero-based)
     * @return the value (possibly <code>null</code>).
     * @throws IndexOutOfBoundsException if the <code>row</code> 
     *         or <code>column</code> is out of bounds.
     */
    private Number getCumulativeValue(CategoryDataset dataset, int series, int category) {
        double result = 0;
        for (int i = 0; i<=series; i++) {
            if (dataset.getValue(i, category) != null) {
                result = result + dataset.getValue(i, category).doubleValue();
            }
        }
        return new Double(result);
    }

    /**
     * Generates the label for an item in a dataset.  Note: in the current 
     * dataset implementation, each row is a series, and each column contains 
     * values for a particular category.
     *
     * @param dataset  the dataset (<code>null</code> not permitted)
     * @param row  the row index (zero-based)
     * @param column  the column index (zero-based)
     *
     * @return The label (possibly <code>null</code>).
     */
    public String generateLabel(CategoryDataset dataset, int row, int column) {
        return generateLabelString(dataset, row, column);
    }
    
    /**
     * Generates a label for the specified column.
     * 
     * @param dataset  the dataset (<code>null</code> not permitted)
     * @param column  the column index (zero-based)
     * 
     * @return The label.
     */
    @Override
    public String generateColumnLabel(CategoryDataset dataset, int column) {
        if (!getCumulativeValue && !getPercentValue && this.getLabelFormat().equals(PATTERN_VALUE)) {
            getCumulativeValue = true;
            final String totalLabel = generateLabel(dataset, dataset.getRowCount() - 1, column);
            getCumulativeValue = false;
            return totalLabel;
        } else {
            return null;
        }
    }
}