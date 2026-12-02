package com.inet.jfree.chart.plot;

import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Paint;
import java.awt.Shape;
import java.awt.geom.Point2D;

import com.inet.jfree.chart.renderer.category.Face;

/**
 * The painter for the doughnut chart. Paints the sections and fills with gradient paint.
 */
public class GradientDoughnutPainter extends StandardDoughnutPainter {
    
    /**
     * {@inheritDoc}
     */
    @Override
    public void paintSection( Graphics2D g2, PiePlot plot, Comparable key, Shape shape, Face face, Point2D start, Point2D end ) {
        Paint paint = plot.lookupSectionPaint(key, true);
        Color c0= null;
        Color c1 = null;
        if (paint instanceof Color) {
            super.paintSection( g2, plot, key, shape, face, start, end );
            return;
        } else if (paint instanceof GradientPaint) {
            GradientPaint gp = (GradientPaint) paint;
            c0 = gp.getColor1();
            c1 = gp.getColor2();
        } else {
            c0 = Color.blue;
            c1 = Color.blue.brighter();
        }
        if (c0.getAlpha() == 0) {
            return;
        }
        if (face.equals( Face.Top ) || face.equals( Face.Bottom ) || face.equals( Face.Front ) ||  face.equals( Face.Back )) {
            paint = new GradientPaint(start, c1, end, c0);
        } else {
            paint = c0;
        }
        g2.setPaint(paint);
        g2.fill(shape);
    }

}
