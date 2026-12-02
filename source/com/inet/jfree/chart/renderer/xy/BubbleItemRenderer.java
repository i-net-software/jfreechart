/**
 * Name........: BubbleItemRenderer
 * Description.: 
 * Author......: Max Herfort
 * Web.........: https://www.inetsoftware.de
 * Company.....: i-net software GmbH
 * License.....: GNU LGPL 2.1 or later, see licence-LGPL.txt
 */
package com.inet.jfree.chart.renderer.xy;

import java.awt.Graphics2D;
import java.awt.Paint;
import java.awt.Polygon;
import java.awt.Shape;
import java.awt.Stroke;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Rectangle2D;

import org.jfree.ui.RectangleEdge;

import com.inet.jfree.chart.LegendItem;
import com.inet.jfree.chart.axis.ValueAxis;
import com.inet.jfree.chart.entity.EntityCollection;
import com.inet.jfree.chart.entity.XYItemEntity;
import com.inet.jfree.chart.event.RendererChangeEvent;
import com.inet.jfree.chart.labels.XYToolTipGenerator;
import com.inet.jfree.chart.plot.CrosshairState;
import com.inet.jfree.chart.plot.PlotOrientation;
import com.inet.jfree.chart.plot.PlotRenderingInfo;
import com.inet.jfree.chart.plot.XYPlot;
import com.inet.jfree.data.Range;
import com.inet.jfree.data.xy.BubbleXYZDataset;
import com.inet.jfree.data.xy.XYDataset;
import com.inet.jfree.data.xy.XYZDataset;

/**
 * A renderer extended from {@link XYBubbleRenderer} that draws a shape (circle, diamond, triangle, etc)
 * at each item label with a diameter that is determined by the z-value in the dataset (the renderer requires the dataset 
 * to be an instance of {@link XYZDataset}.
 */
public class BubbleItemRenderer extends XYBubbleRenderer {
    
    
    /** Draw bubble as a rectangle shape*/
    public static final int STYLE_SQUARE = 0;
    /** Draw bubble as a circle shape*/
    public static final int STYLE_CIRCLE = 1;
    /** Draw bubble as a triangle shape*/
    public static final int STYLE_TRIANGLE = 2;
    /** Draw bubble as a diamond shape*/
    public static final int STYLE_DIAMOND = 3;
    
    /** The style of bubbles: circle, diamond, triangle etc. (CR-Style)*/
    private final int shapeStyle;
    /** The relative size of bubbles: normal, small, big. */
    private final double shapeSizeCoefficient;
    
    /** The biggest radius of current dataset */
    private double maxRadius = 0.0;
    
    /** A flag that controls whether outlines are drawn for shapes. */
    private boolean drawOutlines;
    
    /**
     * Constructs a new renderer.
     * @param shapeStyle the style of bubbles: circle, diamond, triangle etc. (CR-Style) 
     * @param shapeSizeCoefficient the relative size of bubbles: normal, small, big
     */
    public BubbleItemRenderer(int shapeStyle, double shapeSizeCoefficient) {
        super(XYBubbleRenderer.SCALE_ON_RANGE_AXIS); 
        this.shapeStyle = shapeStyle;
        this.shapeSizeCoefficient = shapeSizeCoefficient;
        this.drawOutlines = true;
    }
    
    /**
     * Returns <code>true</code> if outlines should be drawn for shapes, and 
     * <code>false</code> otherwise.
     * 
     * @return A boolean.
     * 
     * @see #setDrawOutlines(boolean)
     */
    public boolean getDrawOutlines() {
        return this.drawOutlines;
    }
    
    /**
     * Sets the flag that controls whether outlines are drawn for 
     * shapes, and sends a {@link RendererChangeEvent} to all registered 
     * listeners. 
     * <P>
     * In some cases, shapes look better if they do NOT have an outline, but 
     * this flag allows you to set your own preference.
     * 
     * @param flag  the flag.
     * 
     * @see #getDrawOutlines()
     */
    public void setDrawOutlines(boolean flag) {
        this.drawOutlines = flag;
        notifyListeners(new RendererChangeEvent(this));
    }
    
    /**
     * Returns the lower and upper bounds (range) of the y-values in the
     * specified dataset.  The implementation of this method will take 
     * into account the presentation used by the renderers (for example,
     * a renderer that "stacks" values will return a bigger range than
     * a renderer that doesn't.
     * 
     * @param dataset  the dataset (<code>null</code> permitted)
     * 
     * @return The range (or <code>null</code> if the dataset is 
     *         <code>null</code> or empty).
     */
    @Override
    public Range findRangeBounds(XYDataset dataset) {
        Range result = super.findRangeBounds(dataset);
        double rangeLength = result.getLength();
        if (dataset != null) {
            BubbleXYZDataset xyzDataset = (BubbleXYZDataset)dataset;
            double minimum = result.getLowerBound();
            double maximum = result.getUpperBound();
            int seriesCount = xyzDataset.getSeriesCount();
            for (int series = 0; series < seriesCount; series++) {
                int itemCount = xyzDataset.getItemCount(series);
                for (int item = 0; item < itemCount; item++) {
                    double lvalue;
                    double uvalue;
                    lvalue = xyzDataset.getYValue(series, item);
                    //BugFix: JFreeChart berücksichtigt die Größe des Kreises nicht, deswegen wird es am Rande abgeschnitten.
                    double radius = getRelativeRadius(xyzDataset.getZValue(series, item), rangeLength, xyzDataset);
                    uvalue = lvalue;
                    if (!Double.isNaN(lvalue)) {
                        minimum = Math.min(minimum, lvalue - radius);
                    }
                    if (!Double.isNaN(uvalue)) {     
                        maximum = Math.max(maximum, uvalue + radius);
                    }
                }
            }
            result = new Range(minimum, maximum);
        }
        return result;
    }
    
    /**
     * Returns the lower and upper bounds (range) of the x-values in the 
     * specified dataset.
     * 
     * @param dataset  the dataset (<code>null</code> permitted)
     * 
     * @return The range (<code>null</code> if the dataset is <code>null</code>
     *         or empty).
     */
    @Override
    public Range findDomainBounds(XYDataset dataset) {
        Range result = super.findDomainBounds(dataset);
        double rangeLength = result.getLength();
        if (dataset != null) {
            BubbleXYZDataset xyzDataset = (BubbleXYZDataset)dataset;
            double minimum = result.getLowerBound();
            double maximum = result.getUpperBound();
            int seriesCount = xyzDataset.getSeriesCount();
            double lvalue;
            double uvalue;
            for (int series = 0; series < seriesCount; series++) {
                int itemCount = xyzDataset.getItemCount(series);
                for (int item = 0; item < itemCount; item++) {
                    lvalue = xyzDataset.getXValue(series, item);
                    //BugFix: JFreeChart berpcksichtigt die Größe des Kreises nicht, deswegen wird es am Rande abgeschnitten.
                    double radius = getRelativeRadius(xyzDataset.getZValue(series, item), rangeLength, xyzDataset);
                    uvalue = lvalue;
                    if (!Double.isNaN(lvalue)) {
                        minimum = Math.min(minimum, lvalue - radius);
                    }
                    if (!Double.isNaN(uvalue)) {
                        maximum = Math.max(maximum, uvalue + radius);
                    }
                }
            }
            result = new Range(minimum, maximum);
        }
        return result;
    }
    
    /**
     * Returns a legend item for the specified series.  The default method
     * is overridden so that the legend displays circles for all series.
     *
     * @param datasetIndex  the dataset index (zero-based)
     * @param series  the series index (zero-based)
     *
     * @return A legend item for the series.
     */
    @Override
    public LegendItem getLegendItem(int datasetIndex, int series) { //BugFix fpr die Shapes der Legende.
        LegendItem result = null;
        XYPlot xyplot = getPlot();
        if (xyplot != null) {
            XYDataset dataset = xyplot.getDataset(datasetIndex);
            if (dataset != null) {
                if (getItemVisible(series, 0)) {
                    String label = getLegendItemLabelGenerator().generateLabel(
                        dataset, series);
                    String description = label;
                    String toolTipText = null;
                    if (getLegendItemToolTipGenerator() != null) {
                        toolTipText 
                            = getLegendItemToolTipGenerator().generateLabel(
                                dataset, series);
                    }
                    String urlText = null;
                    if (getLegendItemURLGenerator() != null) {
                        urlText = getLegendItemURLGenerator().generateLabel(
                            dataset, series);
                    }
                    //JFreeChart Renderer fpr Bubble nimmt immer ein Kreis als Shape der Legende, 
                    //ohne nachzugucken das da was anderes eingestellt wurde.
                    Shape shape = lookupSeriesShape(series);
                    Paint paint = lookupSeriesPaint(series);
                    Paint outlinePaint = lookupSeriesOutlinePaint(series);
                    Stroke outlineStroke = lookupSeriesOutlineStroke(series);
//                    result = new LegendItem(label, description, 
//                            toolTipText, urlText, shape, paint, 
//                            outlineStroke, outlinePaint);
                    boolean shapeOutlineVisible = this.drawOutlines;  
                    Stroke lineStroke = lookupSeriesStroke(series);
                    Paint linePaint = lookupSeriesPaint(series);
                    result = new LegendItem(label, description, toolTipText, 
                            urlText, true, shape, true, 
                            paint, shapeOutlineVisible, outlinePaint, 
                            outlineStroke, false, shape, 
                            lineStroke, linePaint);
                }
            }

        }
        return result;
    }
    
    /**
     * Draws the visual representation of a single data item.
     *
     * @param g2  the graphics device
     * @param state  the renderer state
     * @param dataArea  the area within which the data is being drawn
     * @param info  collects information about the drawing
     * @param plot  the plot (can be used to obtain standard color 
     *              information etc).
     * @param domainAxis  the domain (horizontal) axis
     * @param rangeAxis  the range (vertical) axis
     * @param dataset  the dataset
     * @param series  the series index (zero-based)
     * @param item  the item index (zero-based)
     * @param crosshairState  crosshair information for the plot 
     *                        (<code>null</code> permitted).
     * @param pass  the pass index
     */
    @Override
    public void drawItem(Graphics2D g2, XYItemRendererState state,
            Rectangle2D dataArea, PlotRenderingInfo info, XYPlot plot,
            ValueAxis domainAxis, ValueAxis rangeAxis, XYDataset dataset, 
            int series, int item, CrosshairState crosshairState, int pass) {

        PlotOrientation orientation = plot.getOrientation();
        
        // get the item label...
        double x = dataset.getXValue(series, item);
        double y = dataset.getYValue(series, item);
        double z = Double.NaN;
        if (dataset instanceof XYZDataset) {
            XYZDataset xyzData = (XYZDataset) dataset;
            z = xyzData.getZValue(series, item);
            z = getRelativeRadius(z, rangeAxis.getRange().getLength(), xyzData);
        }
        if (!Double.isNaN(z)) {
            RectangleEdge domainAxisLocation = plot.getDomainAxisEdge();
            RectangleEdge rangeAxisLocation = plot.getRangeAxisEdge();
            double transX = domainAxis.valueToJava2D(x, dataArea, 
                    domainAxisLocation);
            double transY = rangeAxis.valueToJava2D(y, dataArea, 
                    rangeAxisLocation);

            double transDomain = 0.0;
            double transRange = 0.0;
            double zero;

            switch(getScaleType()) {
                case SCALE_ON_DOMAIN_AXIS:
                    zero = domainAxis.valueToJava2D(0.0, dataArea, 
                            domainAxisLocation);
                    transDomain = domainAxis.valueToJava2D(z, dataArea, 
                            domainAxisLocation) - zero;
                    transRange = transDomain;
                    break;
                case SCALE_ON_RANGE_AXIS:
                    zero = rangeAxis.valueToJava2D(0.0, dataArea, 
                            rangeAxisLocation);
                    transRange = zero - rangeAxis.valueToJava2D(z, dataArea, 
                            rangeAxisLocation);
                    transDomain = transRange;
                    break;
                default:
                    double zero1 = domainAxis.valueToJava2D(0.0, dataArea, 
                            domainAxisLocation);
                    double zero2 = rangeAxis.valueToJava2D(0.0, dataArea, 
                            rangeAxisLocation);
                    transDomain = domainAxis.valueToJava2D(z, dataArea, 
                            domainAxisLocation) - zero1;
                    transRange = zero2 - rangeAxis.valueToJava2D(z, dataArea, 
                            rangeAxisLocation);
            }
            transDomain = Math.abs(transDomain);
            transRange = Math.abs(transRange);
            //Unterschied zu JFreeChart: dieser Renderer zeichnet auch andere Shapes, nicht nur Kreise. 
            Shape shape = null;
            if (orientation == PlotOrientation.VERTICAL) {
                shape = createShape(shapeStyle, transX - transDomain / 2.0, 
                        transY - transRange / 2.0, transDomain, transRange);
            }
            else if (orientation == PlotOrientation.HORIZONTAL) {
                shape = createShape(shapeStyle, transY - transRange / 2.0, 
                        transX - transDomain / 2.0, transRange, transDomain);
            }
            g2.setPaint(getItemPaint(series, item));
            g2.fill(shape);
            if (this.drawOutlines) {
                g2.setStroke(getItemOutlineStroke(series, item));
                g2.setPaint(getItemOutlinePaint(series, item));
                g2.draw(shape);
            }

            if (isItemLabelVisible(series, item)) {
                if (orientation == PlotOrientation.VERTICAL) {
                    drawItemLabel(g2, orientation, dataset, series, item, 
                            transX, transY, false);
                }
                else if (orientation == PlotOrientation.HORIZONTAL) {
                    drawItemLabel(g2, orientation, dataset, series, item, 
                            transY, transX, false);                
                }
            }
            
            // setup for collecting optional entity info...
            EntityCollection entities = null;
            if (info != null) {
                entities = info.getOwner().getEntityCollection();
            }

            // add an entity for the item...
            if (entities != null) {
                String tip = null;
                XYToolTipGenerator generator 
                    = getToolTipGenerator(series, item);
                if (generator != null) {
                    tip = generator.generateToolTip(dataset, series, item);
                }
                String url = null;
                if (getURLGenerator() != null) {
                    url = getURLGenerator().generateURL(dataset, series, item);
                }
                XYItemEntity entity = new XYItemEntity(shape, dataset, series,
                        item, tip, url);
                entities.add(entity);
            }
            int domainAxisIndex = plot.getDomainAxisIndex(domainAxis);
            int rangeAxisIndex = plot.getRangeAxisIndex(rangeAxis);
            updateCrosshairValues(crosshairState, x, y, domainAxisIndex, 
                    rangeAxisIndex, transX, transY, orientation);
        }

    }
    
    /**
     * Translate the radius of bubble (z value) to the length of the axis.
     * @param z the radius of bubble
     * @param rangeLength the axis length
     * @param dataset the data
     * @return the converted z value.
     */
    private double getRelativeRadius(double z, double rangeLength, XYZDataset dataset) {
        return z * rangeLength * shapeSizeCoefficient / this.getMaxRadius(dataset);
    }
    
    /**
     * Finds the bubble (data row) with the largest radius (z value). 
     * @param dataset the data
     * @return the radius.
     */
    private double getMaxRadius(XYZDataset dataset) {
        if (maxRadius == 0.0) {
            double result = 0.0;
            if (dataset != null) {
                int seriesCount = dataset.getSeriesCount();
                for (int series = 0; series < seriesCount; series++) {
                    int itemCount = dataset.getItemCount(series);
                    for (int item = 0; item < itemCount; item++) {
                        final double radius = dataset.getZValue(series, item);
                        if (!Double.isNaN(radius)) {
                            result = Math.max(result, radius);
                        }
                    }
                }
            }
            maxRadius = result;
        }
        return maxRadius;
    }
    
    /**
     * Creates a standard shape to display for the items in series on charts.
     * @param style the shape style {@link #STYLE_CIRCLE} etc
     * @param x the x position
     * @param y the y position
     * @param w the width
     * @param h the height
     * @return the shape.
     */
    private static Shape createShape(int style, double x, double y, double w, double h) {

        Shape result = null;
        int[] xpoints = null;
        int[] ypoints = null;
        
        switch (style) {
            case STYLE_SQUARE:
                result = new Rectangle2D.Double(x, y, w, h);
                break;
            case STYLE_CIRCLE:
                result = new Ellipse2D.Double(x, y, w, h);
                break;
            case STYLE_TRIANGLE:
                xpoints = new int[] { (int)(x + w / 2.0), (int)(x + w), (int)x };
                ypoints = new int[] {(int)y, (int)(y + h), (int)(y + h)};
                result = new Polygon(xpoints, ypoints, 3);
                break;
            case STYLE_DIAMOND:
                xpoints = new int[] {(int)x, (int)(x + w / 2.0), (int)(x + w), (int)(x + w / 2.0)};
                ypoints = new int[] {(int)(y + h / 2.0), (int)y, (int)(y + h / 2.0), (int)(y + h)};
                result = new Polygon(xpoints, ypoints, 4);
                break;
        }        
        return result;
    }    
}
