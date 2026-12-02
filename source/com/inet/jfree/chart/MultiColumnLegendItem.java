/**
 * Name........: MultiColumnLegendItem
 * Description.: 
 * Author......: Max Herfort
 * Web.........: https://www.inetsoftware.de
 * Company.....: i-net software GmbH
 * License.....: GNU LGPL 2.1 or later, see licence-LGPL.txt
 */
package com.inet.jfree.chart;

import java.awt.Paint;
import java.awt.Shape;
import java.awt.Stroke;
import java.util.List;


/**
 * A storage object for recording the properties of a legend item, without any 
 * consideration for layout issues.
 */
public class MultiColumnLegendItem extends LegendItem {
    
    /** 
     * The list represents one row of legend. 
     * Contains the labels of legend row separately to show this in column arrangement.
     */
    private List labels;

    /**
     * Creates a new multi column legend item.
     *
     * @param labels  the list of labels (<code>null</code> not permitted)
     * @param description  the description (not currently used, <code>null</code> permitted)
     * @param toolTipTexts  the list of tool tips (<code>null</code> permitted)
     * @param urlText  the URL text (<code>null</code> permitted)
     * @param shapeVisible  a flag that controls whether or not the shape is displayed
     * @param shape  the shape (<code>null</code> permitted)
     * @param shapeFilled  a flag that controls whether or not the shape is filled
     * @param fillPaint  the fill paint (<code>null</code> not permitted)
     * @param shapeOutlineVisible  a flag that controls whether or not the shape is outlined
     * @param outlinePaint  the outline paint (<code>null</code> not permitted)
     * @param outlineStroke  the outline stroke (<code>null</code> not permitted)
     * @param lineVisible  a flag that controls whether or not the line is visible
     * @param line  the line
     * @param lineStroke  the stroke (<code>null</code> not permitted)
     * @param linePaint  the line paint (<code>null</code> not permitted)
     */
    public MultiColumnLegendItem(List labels, String description, 
                    List toolTipTexts, String urlText, 
                    boolean shapeVisible, Shape shape, 
                    boolean shapeFilled, Paint fillPaint, 
                    boolean shapeOutlineVisible, Paint outlinePaint, 
                    Stroke outlineStroke, 
                    boolean lineVisible, Shape line, 
                    Stroke lineStroke, Paint linePaint) {
        super((String)labels.get(0), description, (String)toolTipTexts.get(0), urlText, shapeVisible, shape, shapeFilled, fillPaint, shapeOutlineVisible, outlinePaint, outlineStroke, lineVisible, line, lineStroke, linePaint);
        this.labels = labels;
    }
    
    /**
     * Returns the list of labels.
     *
     * @return The list of labels (never <code>null</code>).
     */
    public List getLabels() {
        return this.labels;
    }

}
