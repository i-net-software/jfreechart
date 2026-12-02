package com.inet.jfree.chart.plot;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Paint;
import java.awt.Shape;
import java.awt.Stroke;
import java.awt.geom.Arc2D;


/**
 * The painter for the pie2D, pie3D and doughnut charts. Paints the arc and fills with color.
 */
public class StandardPiePainter {

    /**
     * Paints a single shape e.g. a side.
     * @param g2 the graphics target.
     * @param plot the pie plot
     * @param key the section key
     * @param shape the doughnut shape
     * @param side paint darker (the paint of a side)
     * @throws IllegalStateException if the section paint is not a color
     */
    public void paintShape( Graphics2D g2, InetPiePlot plot, Comparable key, Shape shape, boolean side ) {
        Paint paint = plot.lookupSectionPaint(key, true);
        if (!(paint instanceof Color)) {
            throw new IllegalStateException( "Item paint is not a color: " + paint );
        }
        Color color = (Color)paint;
        if (side) {
            color = color.darker();
        }        
        g2.setPaint(color);
        g2.fill(shape);

        drawOutline( g2, plot, shape, key );
    }    
    
    /**
     * Paints the outlines of the shape.
     * @param g2 the graphics target.
     * @param plot the pie plot
     * @param shape the shape
     * @param key the section key
     */
    protected void drawOutline(Graphics2D g2, InetPiePlot plot, Shape shape, Comparable key) {
        if (plot.getSectionOutlinesVisible()) {
            Paint outlinePaint = plot.lookupSectionOutlinePaint(key);
            Stroke outlineStroke = plot.lookupSectionOutlineStroke(key);
            if (outlinePaint != null && outlineStroke != null) {
                g2.setPaint(outlinePaint);
                g2.setStroke(outlineStroke);
                g2.draw(shape);
            }
        }
    }
    
    /**
     * Paints a single arc shape. 
     * @param g2 the graphics target.
     * @param plot the pie plot
     * @param key the section key
     * @param arc the shape
     */
    public void paintArc( Graphics2D g2, InetPiePlot plot, Comparable key, Arc2D.Double arc ) {
        this.paintShape( g2, plot, key, arc, false );
    }

}
