package com.inet.jfree.data.category;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;


/**
 * @author MaxH
 * 
 * The category dataset with properties to convert data row and columns.
 */
public class InetCategoryDataset extends DefaultCategoryDataset {
    private boolean invertedRows;
    private boolean invertedColumns;
    private Comparator<Object> rowComp;
    private List<Comparable> rows;

    /**
     * Set a Comparator to change the order after accumulate
     * @param comp the comparator
     */
    public void setRowComparator( Comparator<Object> comp ) {
        this.rowComp = comp;
        this.rows = null;
    }

    /**
     * Sets the data will be read in reverse order of rows.
     * @param invertedRows true for reverse
     */
    public void setInvertedRows(boolean invertedRows) {
        this.invertedRows = invertedRows;
        this.rows = null;
    }
    
    /**
     * Returns true the data will be read in reverse order of rows.
     * @return true if reverse.
     */
    public boolean getInvertedRows() {
        return this.invertedRows;
    }
    
    /**
     * Sets the data will be read in reverse order of columns.
     * @param invertedColumns true for reverse
     */
    public void setInvertedColumns(boolean invertedColumns) {
        this.invertedColumns = invertedColumns;
    }
    
    /**
     * Returns true the data will be read in reverse order of columns.
     * @return true if reverse.
     */
    public boolean getInvertedColumns() {
        return this.invertedColumns;
    }
    
    /**
     * {@inheritDoc}
     */
    @Override
    public Comparable getColumnKey(int column) {
        return super.getColumnKey(this.getInternColumnIndex(column));
    }
    
    /**
     * {@inheritDoc}
     */
    @Override
    public int getColumnIndex(Comparable key) {
        return this.getInternColumnIndex(super.getColumnIndex(key));
    }
    
    /**
     * {@inheritDoc}
     */
    @Override
    public List getColumnKeys() {
        if( invertedColumns ) {
            return Collections.unmodifiableList( reverseList( super.getColumnKeys() ) );
        } else {
            return super.getColumnKeys();
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Comparable getRowKey( int row ) {
        return getRowKeys().get( row );
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public int getRowIndex( Comparable key ) {
        return getRowKeys().indexOf( key );
    }
    
    /**
     * {@inheritDoc}
     */
    @Override
    public List<Comparable> getRowKeys() {
        if( rows == null ) {
            List rowKeys = new ArrayList( super.getRowKeys() );
            if( rowComp != null ) {
                rowKeys.sort( rowComp );
            }
            if( invertedRows ) {
                rowKeys = reverseList( rowKeys );
            }
            rows = Collections.unmodifiableList( rowKeys );
        }
        return rows;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Number getValue( int row, int column ) {
        return super.getValue( super.getRowIndex( getRowKey( row ) ), this.getInternColumnIndex( column ) );
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void removeRow(int rowIndex) {
        removeRow( getRowKey( rowIndex ) );
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void removeRow(Comparable rowKey) {
        super.removeRow( rowKey );
        rows = null;
    }
    
    /**
     * {@inheritDoc}
     */
    @Override
    public void removeColumn(int columnIndex) {
        super.removeColumn(this.getInternColumnIndex(columnIndex));
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void removeColumn(Comparable columnKey) {
        super.removeColumn(this.getColumnIndex(columnKey));
    }
    
    /**
     * {@inheritDoc}
     */
    @Override
    public boolean equals(Object obj) {
        if (super.equals(obj)) {
            if (!(obj instanceof InetCategoryDataset)) {
                return false;
            }
            InetCategoryDataset that = (InetCategoryDataset) obj;
            if (this.invertedColumns != that.invertedColumns) {
                return false;
            }
            if (this.invertedRows != that.invertedRows) {
                return false;
            }
            return true;
        }
        return false;
    }
    
    /**
     * Returns the intern column index or the inverse to this. 
     * @param index the original index
     * @return the column index
     */
    private int getInternColumnIndex(int index) {
        if (invertedColumns) {
            return this.getColumnCount() - 1 - index; 
        } else {
            return index;
        }
    }

    /**
     * Reverse the list of column or row keys.
     * @param list the key list
     * @return the inverted list
     */
    private static List reverseList (List list) {
        final ArrayList result = new ArrayList(list.size());
        for (int i=list.size()-1; i>-1; i--) {
            result.add(list.get(i));
        }
        return result;
    }
}
