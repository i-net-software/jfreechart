package com.inet.jfree.chart.renderer;

import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Paint;
import java.awt.Shape;
import java.awt.Stroke;
import java.awt.geom.Point2D;

/**
 * The painter for shapes with gradient
 */
public class GradientPainter {
    
    /**
     * The states of painter
     */
    public static enum ColorOfGradient {
        gradient,
        firstColor,
        secondColor
    }
    
    /**
     * Paints the shape with color.
     * @param g2 the graphics
     * @param color the color
     * @param shape the shape
     * @return the success flag
     */
    public boolean paintColor(Graphics2D g2, Color color, Shape shape) {
        if (color.getAlpha() == 0) {
            return false;
        }
        g2.setPaint(color);
        g2.fill(shape);
        return true;
    }
    
    /**
     * Paints the shape with gradient.
     * @param g2 the graphics (<code>null</code> not permitted)
     * @param paint the paint, for <code>null</code> paints in blue color
     * @param shape the shape (<code>null</code> not permitted)
     * @param start the start point of gradient (<code>null</code> permitted)
     * @param end the end point of gradient (<code>null</code> permitted)
     * @param colorOfGradient the state of gradient (<code>null</code> permitted)
     * @return the success flag
     */
    public boolean paintGradient(Graphics2D g2, Paint paint, Shape shape, Point2D start, Point2D end, ColorOfGradient colorOfGradient) {
        Color c0= null;
        Color c1 = null;
        if (paint instanceof Color) {
            return paintColor( g2, (Color)paint, shape );
        } else if (paint instanceof GradientPaint) {
            GradientPaint gp = (GradientPaint) paint;
            c0 = gp.getColor1();
            c1 = gp.getColor2();
        } else {
            c0 = Color.blue;
            c1 = Color.blue.brighter();
        }
        if (c0.getAlpha() == 0) {
            return false;
        }
        if (colorOfGradient.equals( ColorOfGradient.firstColor )) {
            return paintColor( g2, c0, shape );
        } else if (colorOfGradient.equals( ColorOfGradient.secondColor )) {
            return paintColor( g2, c1, shape );
        }
        paint = new GradientPaint( start, c0, end, c1 );
        g2.setPaint(paint);
        g2.fill(shape);
        return true;
    }
        
    /**
     * Draws the outline around the shape.
     * @param g2 the graphics (<code>null</code> not permitted)
     * @param renderer the renderer (<code>null</code> not permitted)
     * @param row the row
     * @param column the column
     * @param shape the shape (<code>null</code> not permitted)
     * @param condition the condition the condition for drawing
     */
    public void drawOutline(Graphics2D g2, AbstractRenderer renderer, int row, int column, Shape shape, boolean condition) {
        if (condition) {
            Stroke stroke = renderer.getItemOutlineStroke(row, column);
            Paint paint = renderer.getItemOutlinePaint(row, column);
            if (stroke != null && paint != null) {
                g2.setStroke(stroke);
                g2.setPaint(paint);
                g2.draw(shape);
            }
        }
    }

}
