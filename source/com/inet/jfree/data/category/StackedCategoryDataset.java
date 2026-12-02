package com.inet.jfree.data.category;


/**
 * @author MaxH
 * 
 * Das ist ein Dataset für Charts die keinen StackedRenderer haben (z.B. LineChart).
 * Es rechnet je nach Option die stacked oder percentStacked Werte aus.
 */
public class StackedCategoryDataset extends InetCategoryDataset implements CategoryDataset {
    
    private final boolean isPercent;
    
    /**
     * Creates stacked dataset for category charts.
     * @param isPercent the flag for percent charts.
     */
    public StackedCategoryDataset(boolean isPercent) {
        super();
        this.isPercent = isPercent;
    }
    
    /**
     * Returns this dataset is for a percent chart.
     * @return the flag
     */
    public final boolean isPercent() {
        return isPercent;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Number getValue(Comparable rowKey, Comparable columnKey) {
        return getValue(super.getRowIndex(rowKey), super.getColumnIndex(columnKey));
    }
    
    /**
     * {@inheritDoc}
     */
    @Override
    public Number getValue(int row, int column) {
        if (isPercent) {
            return getPercentStackedValue(row, column);
        } else {
            return getStackedValue(row, column);
        }
    }
    
    /**
     * Returns the stacked value of current column calculated until current row.
     * @param row the row
     * @param column the column
     * @return the stacked value
     */
    public final Number getStackedValue(int row, int column) {
        return new Double(getStackedValueIntern(row, column));
    }
    
    /**
     * Returns the percent stacked value of current column calculated until current row.
     * @param row the row
     * @param column the column
     * @return the percent stacked value
     */
    public final Number getPercentStackedValue(int row, int column) {
        return new Double(getStackedValueIntern(row, column) / getTotalValueIntern(column));
    }
    
    /**
     * Returns the percent value of current column calculated until current row.
     * @param row the row
     * @param column the column
     * @return the percent value
     */
    public final Number getPercentValue(int row, int column) {
        double result = 0.0;
        if (super.getValue(row, column) != null) {
            result = result + super.getValue(row, column).doubleValue();
        }
        return new Double(result / getTotalValueIntern(column));
    }
    
    /**
     * Returns the stacked value of current column calculated until current row.
     * @param row the row
     * @param column the column
     * @return the stacked value
     */
    private final double getStackedValueIntern(int row, int column) {
        double result = 0.0;
        for (int i=0; i<=row; i++) {
            if (super.getValue(i, column) != null) {
                result = result + super.getValue(i, column).doubleValue();
            }
        }
        return result;
    }
    
    /**
     * Returns the total value of current column.
     * @param column the column
     * @return the total value
     */
    private final double getTotalValueIntern(int column) {
        double total = 0.0;
        int rowCount = super.getRowCount();
        for (int r = 0; r < rowCount; r++) {
            Number n = super.getValue(r, column);
            if (n != null) {
                total += n.doubleValue();   
            }
        }
        return total;
    }
 
    /**
     * Returns the original, not stacked or percent value.
     * @param row the current row
     * @param column the current column
     * @return the original value
     */
    public Number getOriginalValue(int row, int column) {
        return super.getValue(row, column);
    }
}
