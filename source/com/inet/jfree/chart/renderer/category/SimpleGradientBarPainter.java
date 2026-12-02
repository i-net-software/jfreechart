package com.inet.jfree.chart.renderer.category;

import java.awt.Graphics2D;
import java.awt.Paint;
import java.awt.Shape;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RectangularShape;
import java.io.Serializable;

import org.jfree.ui.RectangleEdge;

import com.inet.jfree.chart.renderer.GradientPainter;
import com.inet.jfree.chart.renderer.GradientPainter.ColorOfGradient;

/**
 * An implementation of the {@link BarPainter} interface that uses several
 * gradient fills to enrich the appearance of the bars.
 */
public class SimpleGradientBarPainter implements BarPainter, Serializable {
    
    private boolean horizontal;
    private GradientPainter painter;
    
    /**
     * Creates the bar painter for 2D behavior.
     * @param horizontal the gradient trend
     */
    public SimpleGradientBarPainter(boolean horizontal) {
        this.horizontal = horizontal;
        this.painter = new GradientPainter();
    }
    
    /**
     * {@inheritDoc}
     */
    public void paintBar( Graphics2D g2, BarRenderer renderer, int row, int column, Shape bar, RectangleEdge base, CategoryItemRendererState state, Face face ) {
        Paint itemPaint = renderer.getItemPaint(row, column);
        Rectangle2D bounds = bar.getBounds2D();
        Point2D.Float start = null;
        Point2D.Float end = null;
        if (!horizontal) {
            if (base == RectangleEdge.TOP) {
                start = new Point2D.Float( (float) bounds.getMinX(), (float) bounds.getMinY() ); 
                end = new Point2D.Float( (float) bounds.getMinX(), (float) bounds.getMaxY() );
            } else if (base == RectangleEdge.BOTTOM) {
                start = new Point2D.Float( (float) bounds.getMinX(), (float) bounds.getMaxY() );
                end = new Point2D.Float( (float) bounds.getMinX(), (float) bounds.getMinY() );
            } else if (base == RectangleEdge.LEFT) {
                start = new Point2D.Float( (float) bounds.getMinX(), (float) bounds.getMinY() );
                end = new Point2D.Float( (float) bounds.getMaxX(), (float) bounds.getMinY() );
            } else if (base == RectangleEdge.RIGHT) {
                start = new Point2D.Float( (float) bounds.getMaxX(), (float) bounds.getMinY() );
                end = new Point2D.Float( (float) bounds.getMinX(), (float) bounds.getMinY() );
            }
        } else {
            if (base == RectangleEdge.TOP || base == RectangleEdge.BOTTOM) {
                start = new Point2D.Float( (float) bounds.getMaxX(), (float) bounds.getMinY() );
                end = new Point2D.Float( (float) bounds.getMinX(), (float) bounds.getMinY() );
            } else if (base == RectangleEdge.LEFT || base == RectangleEdge.RIGHT) {
                start = new Point2D.Float( (float) bounds.getMinX(), (float) bounds.getMaxY() );
                end = new Point2D.Float( (float) bounds.getMinX(), (float) bounds.getMinY() );
            }
        }
        boolean success = painter.paintGradient( g2, itemPaint, bar, start, end, ColorOfGradient.gradient );
        
        // draw the outline...
        if (success) {
            painter.drawOutline( g2, renderer, row, column, bar, renderer.isDrawBarOutline() && state.getBarWidth() > BarRenderer.BAR_OUTLINE_WIDTH_THRESHOLD );
        }
    }

    public void paintBarShadow( Graphics2D g2, BarRenderer renderer, int row, int column, RectangularShape bar, RectangleEdge base, boolean pegShadow ) {
        //not implemented
    }

}
