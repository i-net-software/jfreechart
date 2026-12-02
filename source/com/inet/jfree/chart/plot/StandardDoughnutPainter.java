package com.inet.jfree.chart.plot;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Paint;
import java.awt.Shape;
import java.awt.geom.Point2D;

import com.inet.jfree.chart.renderer.category.Face;

/**
 * The painter for the doughnut chart. Paints the arc and fills with color.
 */
public class StandardDoughnutPainter {
    
    /**
     * Paints a single face e.g. a side of the doughnut section.
     * @param g2 the graphics target.
     * @param plot the pie plot
     * @param key the section key
     * @param shape the doughnut shape
     * @param face the face of the section
     * @param start the start point of section
     * @param end the end point of section
     * @throws IllegalStateException if the section paint is not a color
     */
    public void paintSection(Graphics2D g2, PiePlot plot, Comparable key, Shape shape, Face face, Point2D start, Point2D end) {
        Paint paint = plot.lookupSectionPaint( key, true );
        if (!(paint instanceof Color)) {
            throw new IllegalStateException( "Item paint is not a color: " + paint );
        }
        if (!face.equals( Face.Top ) && !face.equals( Face.Bottom )) {
            paint = PlotUtilities.getDarker(paint);
        }
        g2.setPaint(paint);
        g2.fill( shape );
    }

}
