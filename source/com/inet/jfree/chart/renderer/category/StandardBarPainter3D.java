package com.inet.jfree.chart.renderer.category;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Paint;
import java.awt.Shape;
import java.awt.geom.RectangularShape;
import java.io.Serializable;

import org.jfree.ui.RectangleEdge;

import com.inet.jfree.chart.renderer.GradientPainter;

/**
 * An implementation of the {@link BarPainter} interface that preserves the
 * behavior of bar painting in 3D that existed prior to the introduction of the
 * {@link BarPainter} interface.
 */
public class StandardBarPainter3D implements BarPainter, Serializable {
    
    private GradientPainter painter = new GradientPainter(); 

    /**
     * {@inheritDoc}
     */
    public void paintBar( Graphics2D g2, BarRenderer renderer, int row, int column, Shape bar, RectangleEdge base, CategoryItemRendererState state, Face face ) {
        Paint itemPaint = renderer.getItemPaint(row, column);
        if (!(itemPaint instanceof Color)) {
            throw new IllegalStateException( "Item paint is not a color: " + itemPaint );
        }
        Color color = (Color)itemPaint;
        // as a special case, if the bar color has alpha == 0, we draw
        // nothing.
        if (!face.equals( Face.Front )) {
            color = color.darker();
        }
        boolean success = painter.paintColor( g2, color, bar );
        if (success) {
            painter.drawOutline( g2, renderer, row, column, bar, renderer.isDrawBarOutline() && state.getBarWidth() > BarRenderer.BAR_OUTLINE_WIDTH_THRESHOLD );
        }
    }

    public void paintBarShadow( Graphics2D g2, BarRenderer renderer, int row, int column, RectangularShape bar, RectangleEdge base, boolean pegShadow ) {
        //the bar3D has no shadow
    }
}
