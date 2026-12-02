package com.inet.jfree.chart.renderer;


/**
 * @author Max Hefort
 *
 */
public class StackedPolarItemRenderer extends DefaultPolarItemRenderer {

    /** Flag that control whether the renderer fills all series or not.*/
    private Boolean allSeriesFilled;
    
    /**
     * Creates a new instance of StackedPolarItemRenderer
     */
    public StackedPolarItemRenderer() {
        super();
        this.allSeriesFilled = new Boolean(false);
    }
    
    /**
     * Sets a flag that controls whether or not all series are filled.
     * True/False to set this property for all series, null to let series use own properties.
     * @param filled the flag.  
     */
    public void setAllSeriesFilled(Boolean filled) {
        this.allSeriesFilled = filled;
    }
    
    /**
     * Returns <code>true</code> if the renderer should fill the specified 
     * series, and <code>false</code> otherwise.
     * 
     * @param series  the series index (zero-based)
     * 
     * @return A boolean.
     */
    @Override
    public boolean isSeriesFilled(int series) {
        boolean result = false;
        if (this.allSeriesFilled != null) {
            result = this.allSeriesFilled.booleanValue();
        } else {
            result = super.isSeriesFilled(series);
        }
        return result;
    }
}
