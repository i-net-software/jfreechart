package com.inet.jfree.chart.labels;

import com.inet.jfree.data.category.CategoryDataset;

/**
 * This is a label generator for a legend. 
 * This generates the labels from rows or columns of dataset.
 */
public class ChartCategorySeriesLabelGenerator extends StandardCategorySeriesLabelGenerator {
    
    private boolean isGenerateBySeries;
    
    /**
     * Returns the flag that controls this generates the labels from columns or series.
     * @return the flag
     */
    @Override
    public boolean isGenerateBySeries() {
        return this.isGenerateBySeries;
    }

    /**
     * Sets this generates the labels from columns or series.
     * @param isGenerateBySeries the flag
     */
    public void setGenerateBySeries (boolean isGenerateBySeries) {
        this.isGenerateBySeries = isGenerateBySeries;
    }
    
    /**
     * {@inheritDoc}
     */
    @Override
    protected Object[] createItemArray(CategoryDataset dataset, int index) {
        Object[] result = new Object[1];
        if (isGenerateBySeries) {
            result[0] = dataset.getRowKey(index).toString();
        } else {
            result[0] = dataset.getColumnKey(index).toString();
        }
        return result;
    }

}
