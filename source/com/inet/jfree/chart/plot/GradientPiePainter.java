package com.inet.jfree.chart.plot;

import java.awt.Graphics2D;
import java.awt.Paint;
import java.awt.Shape;
import java.awt.geom.Arc2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;

import com.inet.jfree.chart.renderer.GradientPainter;
import com.inet.jfree.chart.renderer.GradientPainter.ColorOfGradient;


/**
 * The painter for the pie2D, pie3D charts. Paints the arc and fills with gradient paint.
 */
public class GradientPiePainter extends StandardPiePainter {
    
    private GradientPainter painter = new GradientPainter();
    private boolean horizontal = true;
    
    /**
     * {@inheritDoc}
     */
    @Override
    public void paintArc(Graphics2D g2, InetPiePlot plot, Comparable key, Arc2D.Double arc) {
        Paint paint = plot.lookupSectionPaint(key, true);
        Point2D p0 = null;
        Point2D p1 = null;
        if (horizontal) {
            p0 = arc.getStartPoint();
            p1 = arc.getEndPoint();
            if (Math.abs(arc.getAngleExtent()) > 270) {
                Rectangle2D bounds2d = arc.getBounds2D();                
                p1 = new Point2D.Double(bounds2d.getMinX(), bounds2d.getMaxY() - bounds2d.getMinY());
                p0 = new Point2D.Double(bounds2d.getMaxX(), bounds2d.getMaxY() - bounds2d.getMinY());
            }           
        } else {
            double x0,y0;           
            double radius = Math.sqrt(Math.pow((arc.getStartPoint().getX() - arc.getCenterX()), 2) + Math.pow((arc.getStartPoint().getY() - arc.getCenterY()), 2)); 
            double startAngle = arc.getAngleStart();
            if (startAngle < 0) {
                startAngle = 360 + startAngle;
            }
            double a = startAngle - Math.abs( arc.getAngleExtent()/2);
            double aRad = a*Math.PI/180*-1;
            
            x0 = arc.getCenterX() + radius * Math.cos( aRad );
            y0 = arc.getCenterY() + radius * Math.sin( aRad );
            p0 = new Point2D.Double(arc.getCenterX(), arc.getCenterY());
            p1 = new Point2D.Double(x0, y0);           
        }
        painter.paintGradient( g2, paint, arc, p0, p1, ColorOfGradient.gradient );
        
        drawOutline( g2, plot, arc, key );
    }
    
    /**
     * {@inheritDoc}
     */
    @Override
    public void paintShape( Graphics2D g2, InetPiePlot plot, Comparable key, Shape shape, boolean side ) {
        Paint paint = plot.lookupSectionPaint(key, true);
        if (side) {
            painter.paintGradient( g2, paint, shape, null, null, ColorOfGradient.firstColor );
        } else {
            Rectangle2D bounds = shape.getBounds2D();
            Point2D start = null;
            Point2D end = null;
            if (horizontal) {
                start = new Point2D.Double(bounds.getMaxX(), bounds.getMinY());
                end = new Point2D.Double(bounds.getMinX(), bounds.getMinY());
            } else {
                start = new Point2D.Double(bounds.getMinX(), bounds.getMaxY());
                end = new Point2D.Double(bounds.getMinX(), bounds.getMinY());
            }
            painter.paintGradient( g2, paint, shape, start, end, ColorOfGradient.gradient );
        }        

        drawOutline( g2, plot, shape, key );
    }
}
