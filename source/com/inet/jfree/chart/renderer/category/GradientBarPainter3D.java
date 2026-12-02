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
 * gradient fills to enrich the appearance of the bars in 3D.
 */
public class GradientBarPainter3D implements BarPainter, Serializable {    
    
    private boolean horizontal;
    private GradientPainter painter; 
    
    /**
     * Creates the bar painter for 3D behavior.
     * @param horizontal the gradient trend
     */
    public GradientBarPainter3D(boolean horizontal) {
        this.horizontal = horizontal;
        painter = new GradientPainter();
    }
    
    /**
     * {@inheritDoc}
     */   
    public void paintBar( Graphics2D g2, BarRenderer renderer, int row, int column, Shape bar, RectangleEdge base, CategoryItemRendererState state, Face face ) {
        Paint itemPaint = renderer.getItemPaint(row, column);
        Rectangle2D bounds2d = bar.getBounds2D();
        Point2D.Float start = null;
        Point2D.Float end = null;
        ColorOfGradient faceColor = ColorOfGradient.gradient;
        if (!horizontal) {
            if (base == RectangleEdge.BOTTOM) {
                if (face.equals(Face.Top)) {
                    faceColor = ColorOfGradient.secondColor;
                } else if (face.equals(Face.Bottom)) {
                    faceColor = ColorOfGradient.firstColor;
                } else {
                    start = new Point2D.Float( (float) bounds2d.getMinX(), (float) bounds2d.getMaxY() );
                    end = new Point2D.Float( (float) bounds2d.getMinX(), (float) bounds2d.getMinY() );
                }                
            } else if (base == RectangleEdge.TOP) {
                if (face.equals(Face.Top)) {
                    faceColor = ColorOfGradient.firstColor;
                } else if (face.equals(Face.Bottom)) {
                    faceColor = ColorOfGradient.secondColor;
                } else {
                    start = new Point2D.Float( (float) bounds2d.getMinX(), (float) bounds2d.getMinY() );
                    end = new Point2D.Float( (float) bounds2d.getMinX(), (float) bounds2d.getMaxY() );
                }    
            } else if (base == RectangleEdge.LEFT) {
                if (face.equals(Face.Right)) {
                    faceColor = ColorOfGradient.secondColor;
                } else if (face.equals(Face.Left)) {
                    faceColor = ColorOfGradient.firstColor;
                } else {
                    start = new Point2D.Float( (float) bounds2d.getMinX(), (float) bounds2d.getMinY() );
                    end = new Point2D.Float( (float) bounds2d.getMaxX(), (float) bounds2d.getMinY() );
                } 
            } else if (base == RectangleEdge.RIGHT) {
                if (face.equals(Face.Right)) {
                    faceColor = ColorOfGradient.firstColor;
                } else if (face.equals(Face.Left)) {
                    faceColor = ColorOfGradient.secondColor;
                } else {
                    start = new Point2D.Float( (float) bounds2d.getMaxX(), (float) bounds2d.getMinY() );
                    end = new Point2D.Float( (float) bounds2d.getMinX(), (float) bounds2d.getMinY() );
                } 
            }
        } else {
            if (base == RectangleEdge.TOP || base == RectangleEdge.BOTTOM) {
                if (face.equals(Face.Left)) {
                    faceColor = ColorOfGradient.secondColor;
                } else if (face.equals(Face.Right)) {
                    faceColor = ColorOfGradient.firstColor;
                } else {
                    start = new Point2D.Float( (float) bounds2d.getMaxX(), (float) bounds2d.getMinY() );
                    end = new Point2D.Float( (float) bounds2d.getMinX(), (float) bounds2d.getMinY() );
                }
            } else if (base == RectangleEdge.LEFT || base == RectangleEdge.RIGHT) {
                if (face.equals(Face.Top)) {
                    faceColor = ColorOfGradient.secondColor;
                } else if (face.equals(Face.Bottom)) {
                    faceColor = ColorOfGradient.firstColor;
                } else {
                    start = new Point2D.Float( (float) bounds2d.getMinX(), (float) bounds2d.getMaxY() );
                    end = new Point2D.Float( (float) bounds2d.getMinX(), (float) bounds2d.getMinY() );
                }
            }
        }
        boolean success = painter.paintGradient( g2, itemPaint, bar, start, end, faceColor );
        if (success) {
            painter.drawOutline( g2, renderer, row, column, bar, renderer.isDrawBarOutline() && state.getBarWidth() > BarRenderer.BAR_OUTLINE_WIDTH_THRESHOLD );            
        }
    }

    public void paintBarShadow( Graphics2D g2, BarRenderer renderer, int row, int column, RectangularShape bar, RectangleEdge base, boolean pegShadow ) {
        //the bar3D has no shadow
    }

}
