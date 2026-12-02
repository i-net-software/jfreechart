/**
 * Name........: InetPolarPlot
 * Description.: 
 * Author......: Max Herfort
 * Web.........: https://www.inetsoftware.de
 * Company.....: i-net software GmbH
 * License.....: GNU LGPL 2.1 or later, see licence-LGPL.txt
 */
package com.inet.jfree.chart.plot;

import java.awt.Graphics2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.List;

import org.jfree.ui.TextAnchor;

import com.inet.jfree.chart.axis.NumberTick;
import com.inet.jfree.chart.axis.ValueAxis;
import com.inet.jfree.chart.renderer.PolarItemRenderer;
import com.inet.jfree.data.general.DatasetUtilities;
import com.inet.jfree.data.xy.PolarXYDataset;
import com.inet.jfree.data.xy.XYDataset;

/**
 * The own version of polar plot to extend the CC feature.
 */
public class InetPolarPlot extends PolarPlot {
    
    /** The angles that are marked with gridlines. */
    private List<NumberTick> angleTicks;
    
    /**
     * Default constructor.
     */
    public InetPolarPlot() {
        this(null, null, null);
    }
    /**
     * Creates a new polar plot.
     *
     * @param dataset  the dataset (<code>null</code> permitted)
     * @param radiusAxis  the radius axis (<code>null</code> permitted)
     * @param renderer  the renderer (<code>null</code> permitted)
     */
    public InetPolarPlot(PolarXYDataset dataset, 
                     ValueAxis radiusAxis,
                     PolarItemRenderer renderer) {
        super(dataset, radiusAxis, renderer);
        if (dataset != null) {
            this.angleTicks = dataset.getAngleTicks();
        } else {
            this.angleTicks = new ArrayList<NumberTick>();
        }
        
        //MaxH show always a 360 grad radar
        if (this.angleTicks.isEmpty()) { //default angle ticks
            this.angleTicks = new ArrayList<NumberTick>();
            this.angleTicks.add(new NumberTick(new Double(0.0), "0", 
                    TextAnchor.CENTER, TextAnchor.CENTER, 0.0));
            this.angleTicks.add(new NumberTick(new Double(45.0), "45", 
                    TextAnchor.CENTER, TextAnchor.CENTER, 0.0));
            this.angleTicks.add(new NumberTick(new Double(90.0), "90", 
                    TextAnchor.CENTER, TextAnchor.CENTER, 0.0));
            this.angleTicks.add(new NumberTick(new Double(135.0), "135", 
                    TextAnchor.CENTER, TextAnchor.CENTER, 0.0));
            this.angleTicks.add(new NumberTick(new Double(180.0), "180", 
                    TextAnchor.CENTER, TextAnchor.CENTER, 0.0));
            this.angleTicks.add(new NumberTick(new Double(225.0), "225", 
                    TextAnchor.CENTER, TextAnchor.CENTER, 0.0));
            this.angleTicks.add(new NumberTick(new Double(270.0), "270", 
                    TextAnchor.CENTER, TextAnchor.CENTER, 0.0));
            this.angleTicks.add(new NumberTick(new Double(315.0), "315", 
                            TextAnchor.CENTER, TextAnchor.CENTER, 0.0));
        }
    }
    
    /**
     * {@inheritDoc}
     */
    @Override
    public List getAngleTicks() {
        return this.angleTicks;
    }
    
    /**
     * {@inheritDoc}
     */
    @Override
    protected void render(Graphics2D g2,
                       Rectangle2D dataArea,
                       PlotRenderingInfo info) {
      
        // now get the data and plot it (the visual representation will depend
        // on the m_Renderer that has been set)...
        if (!DatasetUtilities.isEmptyOrNull(super.getDataset())) {
            int seriesCount = super.getDataset().getSeriesCount();
            for (int series = seriesCount - 1; series >= 0; series--) { //Zeichnet die Polygons der einzelnen Serien angefangen beim letzten, damit die sich nicht übermalen. 
                super.getRenderer().drawSeries(
                    g2, dataArea, info, this, super.getDataset(), series
                );
            }
        }
        else {
            drawNoDataMessage(g2, dataArea);
        }
    }
    
    /**
     * {@inheritDoc}
     */
    @Override
    public void setDataset(XYDataset dataset) {
        super.setDataset(dataset);
        if (dataset instanceof PolarXYDataset) {
            this.angleTicks = ((PolarXYDataset)dataset).getAngleTicks();
        }
    }
    
    /**
     * {@inheritDoc}
     */
    @Override
    protected List refreshAngleTicks() {
        //Don't refresh the ticks because the tick list was set by dataset
        return this.getAngleTicks();
    }
}
