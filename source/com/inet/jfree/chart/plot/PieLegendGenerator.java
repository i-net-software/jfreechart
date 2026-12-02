/**
 * Name........: PieLegendGenerator
 * Description.: 
 * Author......: Max Herfort
 * Web.........: https://www.inetsoftware.de
 * Company.....: i-net software GmbH
 * License.....: GNU LGPL 2.1 or later, see licence-LGPL.txt
 */
package com.inet.jfree.chart.plot;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;

import com.inet.jfree.chart.labels.StandardPieSectionLabelGenerator;
import com.inet.jfree.data.general.PieDataset;

/**
 * A multi column item label generator for plots that use data from a {@link PieDataset}.
 */
public class PieLegendGenerator {
    
    /** Legend row shows a name only*/
    public static final int FORMAT_TYPE_NONE = 0;
    /** Legend row shows a name and a sum*/
    public static final int FORMAT_TYPE_NUMBER = 1;
    /** Legend row shows a name and a percent*/
    public static final int FORMAT_TYPE_PERCENT = 2;
    /** Legend row shows a name, a sum and a percent*/
    public static final int FORMAT_TYPE_BOTH = 3;   
    
    private StandardPieSectionLabelGenerator valueGenerator;
    private StandardPieSectionLabelGenerator numberGenerator;
    private StandardPieSectionLabelGenerator percentGenerator;
    
    private final int formatType;
    
    /**
     * Creates a new section label generator using 
     * {@link #FORMAT_TYPE_NONE} as the label format type, and 
     * platform default number and percentage formatters.
     */
    public PieLegendGenerator() {
        this(FORMAT_TYPE_NONE, NumberFormat.getNumberInstance(), NumberFormat.getPercentInstance());
    }
    
    /**
     * Creates an item label generator using the specified number and percent formatters.
     *
     * @param formatType  the label format type
     * @param numberFormat  the format object for the values (<code>null</code> not permitted)
     * @param percentFormat  the format object for the percentages (<code>null</code> not permitted)
     */
    public PieLegendGenerator(int formatType, NumberFormat numberFormat, NumberFormat percentFormat) {
        switch (formatType) {
            case FORMAT_TYPE_NUMBER:
                numberGenerator = new StandardPieSectionLabelGenerator("{1}", numberFormat, percentFormat);
                break;
            case FORMAT_TYPE_PERCENT:
                percentGenerator = new StandardPieSectionLabelGenerator("{2}", numberFormat, percentFormat);
                break;
            case FORMAT_TYPE_BOTH:
                numberGenerator = new StandardPieSectionLabelGenerator("{1}", numberFormat, percentFormat);
                percentGenerator = new StandardPieSectionLabelGenerator("{2}", numberFormat, percentFormat);
                break;
            case FORMAT_TYPE_NONE:
                break;
        }
        this.formatType = formatType;
        valueGenerator =  new StandardPieSectionLabelGenerator("{0}", numberFormat, percentFormat);
    }

    /**
     * Creates a list of chunks for the legend row defined by key to show this with column arrangement.
     *  
     * @param dataset the dataset (<code>null</code> not permitted)
     * @param key the section key (<code>null</code> not permitted)
     * @return the list of chunks for one legend row.
     */
    public List generateSectionLabels( PieDataset dataset, Comparable key ) {
        ArrayList labels = new ArrayList(3);
        labels.add(valueGenerator.generateSectionLabel(dataset, key));
        if (this.formatType != FORMAT_TYPE_NONE) {
            if (this.formatType == FORMAT_TYPE_BOTH) {
                labels.add(numberGenerator.generateSectionLabel(dataset, key));
                labels.add(percentGenerator.generateSectionLabel(dataset, key));
            } else if (this.formatType == FORMAT_TYPE_NUMBER){
                labels.add(numberGenerator.generateSectionLabel(dataset, key));
            } else if (this.formatType == FORMAT_TYPE_PERCENT){
                labels.add(percentGenerator.generateSectionLabel(dataset, key));
            }
        }
        return labels;
    }
}
