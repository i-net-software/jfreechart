/*
 * Created on 13.03.2007
 *
 * To change the template for this generated file go to
 * Window - Preferences - Java - Code Generation - Code and Comments
 */
package com.inet.jfree.chart.renderer.category;

import java.awt.BasicStroke;
import java.awt.Graphics2D;
import java.awt.Paint;
import java.awt.geom.Line2D;
import java.awt.geom.Rectangle2D;
import java.io.Serializable;

import org.jfree.ui.RectangleEdge;

import com.inet.jfree.chart.axis.CategoryAxis;
import com.inet.jfree.chart.axis.ValueAxis;
import com.inet.jfree.chart.entity.CategoryItemEntity;
import com.inet.jfree.chart.entity.EntityCollection;
import com.inet.jfree.chart.event.RendererChangeEvent;
import com.inet.jfree.chart.labels.CategoryItemLabelGenerator;
import com.inet.jfree.chart.labels.CategoryToolTipGenerator;
import com.inet.jfree.chart.plot.CategoryPlot;
import com.inet.jfree.chart.plot.PlotOrientation;
import com.inet.jfree.data.category.CategoryDataset;
import com.inet.jfree.data.category.StockCategoryDataset;


/**
 * A renderer that draws high/low/open/close markers on an {@link CategoryPlot} 
 * (requires a {@link StockCategoryDataset}). 
 */
 // es gibt auch CandlestickRenderer
public class StockChartRenderer extends IntervalBarRenderer
                                implements  Serializable    {

    /** For serialization. */
    private static final long serialVersionUID = -8135673815876552517L;
   
    /** A flag that controls whether the open ticks are drawn. */
    private boolean drawOpenTicks = false;

    /** A flag that controls whether the close ticks are drawn. */
    private boolean drawCloseTicks  = false;
    
    /** 
     * The paint used for the open ticks (if <code>null</code>, the series
     * paint is used instead).
     */
    private transient Paint openTickPaint;
    
    /** 
     * The paint used for the close ticks (if <code>null</code>, the series
     * paint is used instead) .
     */
    private transient Paint closeTickPaint;
    
    
    private boolean invertedColumns = false;   // Chart.groupInReverseOrder: X-Werte absteigend
    
    /**
     * Creates a new stock renderer for a HL chart.
     */
    public StockChartRenderer() {
        this( false );
    }
    
    /**
     * Creates a new stock renderer.
     * @param drawOpenClose HL or HLOC
     */
    public StockChartRenderer(boolean drawOpenClose) {
        super();
        
        this.drawOpenTicks  = drawOpenClose;
        this.drawCloseTicks = drawOpenClose;
        
        invertedColumns     = false;
    }
    
    
    /**
     * Draws the bar for a single (series, category) data item.
     *
     * @param g2  the graphics device
     * @param state  the renderer state
     * @param dataArea  the data area
     * @param plot  the plot
     * @param domainAxis  the domain axis
     * @param rangeAxis  the range axis
     * @param dataset  the dataset
     * @param row  the row index (zero-based)
     * @param column  the column index (zero-based)
     * @param pass  the pass index
     */
    @Override
    public void drawItem(Graphics2D g2,
                         CategoryItemRendererState state,  // ToolTip ?
                         Rectangle2D dataArea,
                         CategoryPlot plot,
                         CategoryAxis domainAxis,
                         ValueAxis rangeAxis,
                         CategoryDataset dataset,
                         int row,
                         int column,
                         int pass                        ) {

        if( dataset instanceof StockCategoryDataset ) {
            StockCategoryDataset d = (StockCategoryDataset)dataset;
            drawInterval( g2, state, dataArea, plot, domainAxis, rangeAxis, d, row, column );
        } else {
            super.drawItem( g2, state, dataArea, plot, domainAxis, rangeAxis, dataset, row, column, pass );
        } 
         
    }
                          
     /**
      * Draws a single interval.
      *
      * @param g2  the graphics device
      * @param state  the renderer state
      * @param dataArea  the data plot area
      * @param plot  the plot
      * @param domainAxis  the domain axis
      * @param rangeAxis  the range axis
      * @param dataset  the data
      * @param row  the row index (zero-based)
      * @param column  the column index (zero-based)
      */
    protected void drawInterval( Graphics2D g2,
                                 CategoryItemRendererState state,
                                 Rectangle2D dataArea,
                                 CategoryPlot plot,
                                 CategoryAxis domainAxis,
                                 ValueAxis rangeAxis,
                                 StockCategoryDataset dataset,    // IntervalCategoryDataset
                                 int row,
                                 int column) {

        int seriesCount   = getRowCount();
        int categoryCount = getColumnCount();

        PlotOrientation orientation = plot.getOrientation();
        
        double rectX = 0.0;
        double rectY = 0.0;

        RectangleEdge domainAxisLocation = plot.getDomainAxisEdge();
        RectangleEdge rangeAxisLocation  = plot.getRangeAxisEdge();
        
        // Y0
        Number value0 = dataset.getEndValue( row, column );
        if( value0 == null ) {
            return;
        }
        double java2dValue0 = rangeAxis.valueToJava2D( value0.doubleValue(), dataArea, rangeAxisLocation );

        // Y1
        Number value1 = dataset.getStartValue( row, column );
        if( value1 == null ) {
            return;
        }
        double java2dValue1 = rangeAxis.valueToJava2D( value1.doubleValue(), dataArea, rangeAxisLocation );    

        if (java2dValue1 < java2dValue0) {
            double temp    = java2dValue1;
            java2dValue1   = java2dValue0;
            java2dValue0   = temp;
            Number tempNum = value1;
            
            value1 = value0;
            value0 = tempNum;
        }

        // BAR WIDTH
        double rectWidth = state.getBarWidth();
        
        // für Chart.STOCK_OC_STYLE anpassen, s.a. delta
        if( (getDrawOpenTicks()  && dataset.getOpenValue( row, column ) != null) || 
            (getDrawCloseTicks() && dataset.getCloseValue( row, column ) != null)   ) {
            rectWidth = rectWidth * 2 / 3;
        }

        // BAR HEIGHT
        double rectHeight = Math.abs( java2dValue1 - java2dValue0 );

        if( orientation == PlotOrientation.HORIZONTAL ) {
            // BAR Y
            rectY = domainAxis.getCategoryStart( column, getColumnCount(), dataArea, domainAxisLocation );  
            if( seriesCount > 1 ) {
                double seriesGap = dataArea.getHeight() * getItemMargin() / (categoryCount * (seriesCount - 1));
                rectY = rectY + row * (rectWidth + seriesGap);
            } else {
                rectY = rectY + row * rectWidth;
            }
            
            rectX = java2dValue0;

            rectHeight = rectWidth;
             
            rectWidth = Math.abs( java2dValue1 - java2dValue0 );
        }
        else if( orientation == PlotOrientation.VERTICAL ) {
            // BAR X
            rectX = domainAxis.getCategoryStart( column, getColumnCount(), dataArea, domainAxisLocation );   

            if (seriesCount > 1) {
                double seriesGap = dataArea.getWidth() * getItemMargin() / (categoryCount * (seriesCount - 1));
                rectX = rectX + row * (rectWidth + seriesGap);  // state.getBarWidth()
            }
            else {
                rectX = rectX + row * rectWidth;  // state.getBarWidth()
            }

            rectY = java2dValue0;
        }
        
        // BEACHTEN: unten von drawItemLabel genutzt   
        Rectangle2D bar  = new Rectangle2D.Double( rectX, rectY, rectWidth, rectHeight );
        // für Beschriftung HORIZONTAL
        Rectangle2D barH = new Rectangle2D.Double( rectX + rectWidth, rectY + rectHeight, rectHeight, rectWidth ); 
        getBarPainter().paintBar( g2, this, row, column, bar, domainAxisLocation, state, Face.Front );
         
        double xx = rectX;              // VERTICAL
        if( orientation == PlotOrientation.HORIZONTAL ) {
            xx = rectY;
        }
        double delta = 2.0;                    // (alt: bei Strich)
        delta = state.getBarWidth() / 3; // ANPASSEN                OFFEN
        if ( delta < 1.0 ) {
            delta = 1.0;
        }  
        if ( getInvertedColumns() ) {          // domainAxis.isInverted()
            delta = -delta;
        }
        
        if( getDrawOpenTicks() && dataset.getOpenValue( row, column ) != null ) {
            double yOpen = dataset.getOpenValue( row, column ).doubleValue();
            if (!Double.isNaN(yOpen)) {
                double yyOpen = rangeAxis.valueToJava2D( yOpen, dataArea, rangeAxisLocation );
                if( this.openTickPaint != null ) {
                    g2.setPaint( this.openTickPaint );
                } else {
                    if( isDrawBarOutline() && getItemOutlinePaint( row, column ) != null ) {
                        g2.setPaint( getItemOutlinePaint( row, column ) );
                    }
                }
                g2.setStroke( new BasicStroke() );
                if( orientation == PlotOrientation.HORIZONTAL ) {
                    g2.draw( new Line2D.Double( yyOpen, xx - delta, yyOpen, xx ) );
                } else if( orientation == PlotOrientation.VERTICAL ) {
                    g2.draw( new Line2D.Double( xx - delta, yyOpen, xx, yyOpen ) );
                }
            }
        }
        
        if ( getDrawCloseTicks() && dataset.getCloseValue(row, column) != null ) {
            double yClose = dataset.getCloseValue( row, column ).doubleValue();
            if( !Double.isNaN( yClose ) ) {
                double yyClose = rangeAxis.valueToJava2D( yClose, dataArea, rangeAxisLocation );
                if( this.closeTickPaint != null ) {
                    g2.setPaint( this.closeTickPaint );
                } else {
                    if( isDrawBarOutline() && getItemOutlinePaint( row, column ) != null ) {
                        g2.setPaint( getItemOutlinePaint( row, column ) );
                    }
                }
                g2.setStroke( new BasicStroke() );
                if( orientation == PlotOrientation.HORIZONTAL ) {
                    g2.draw( new Line2D.Double( yyClose, xx + rectHeight, yyClose, xx + rectHeight + delta ) );
                } else if( orientation == PlotOrientation.VERTICAL ) {
                    g2.draw( new Line2D.Double( xx + rectWidth, yyClose, xx + rectWidth + delta, yyClose ) );
                }
            }
        }
        
        // Beschriftungen: z.Z. nur high
        CategoryItemLabelGenerator generator = getItemLabelGenerator( row, column );
        if( generator != null && isItemLabelVisible( row, column ) ) {
            if( orientation == PlotOrientation.VERTICAL ) {
                drawItemLabel( g2, dataset, row, column, plot, generator, bar, false );
            }
            if( orientation == PlotOrientation.HORIZONTAL ) {
                drawItemLabel( g2, dataset, row, column, plot, generator, barH, false );
            }
        }        

        // collect entity and tool tip information...
        //   möglich; dann z.B. im Konstruktor:
        //   this.setToolTipGenerator( new IntervalCategoryToolTipGenerator() );  // -> ToolTip-Anzeige
        //   Werte anzeigen über ToolTip  so nur HighLow... ? 
        if( state.getInfo() != null ) {
            EntityCollection entities = state.getEntityCollection();
            if( entities != null ) {
                String tip = null;
                CategoryToolTipGenerator tipster = getToolTipGenerator( row, column );
                if( tipster != null ) {
                    tip = tipster.generateToolTip( dataset, row, column );
                }
                String url = null;
                if( getItemURLGenerator( row, column ) != null ) {
                    url = getItemURLGenerator( row, column ).generateURL( dataset, row, column );
                }
                CategoryItemEntity entity = new CategoryItemEntity( bar, tip, url, dataset, dataset.getRowKey(row), dataset.getColumnKey(column) );     
                entities.add(entity);
            }
        }
    }
     
     /**
      * Returns the flag that controls whether open ticks are drawn.
      * 
      * @return A boolean.
      */
    public boolean getDrawOpenTicks() {
        return this.drawOpenTicks;
    }
     
     /**
      * Sets the flag that controls whether open ticks are drawn, and sends a 
      * {@link RendererChangeEvent} to all registered listeners.
      * 
      * @param draw  the flag
      */
    public void setDrawOpenTicks( boolean draw ) {
        this.drawOpenTicks = draw;
        notifyListeners( new RendererChangeEvent( this ) );
    }
     
     /**
      * Returns the flag that controls whether close ticks are drawn.
      * 
      * @return A boolean.
      */
    public boolean getDrawCloseTicks() {
        return this.drawCloseTicks;
    }
     
     /**
      * Sets the flag that controls whether close ticks are drawn, and sends a 
      * {@link RendererChangeEvent} to all registered listeners.
      * 
      * @param draw  the flag
      */
    public void setDrawCloseTicks( boolean draw ) {
        this.drawCloseTicks = draw;
        notifyListeners( new RendererChangeEvent( this ) );
    }
     
     /**
      * Returns the paint used to draw the ticks for the open values.
      * 
      * @return The paint used to draw the ticks for the open values (possibly 
      *         <code>null</code>).
      */
    public Paint getOpenTickPaint() {
        return this.openTickPaint;
    }
     
     /**
      * Sets the paint used to draw the ticks for the open values and sends a 
      * {@link RendererChangeEvent} to all registered listeners.  If you set
      * this to <code>null</code> (the default), the series paint is used 
      * instead.
      * 
      * @param paint  the paint (<code>null</code> permitted)
      */
    public void setOpenTickPaint( Paint paint ) {
        this.openTickPaint = paint;
        notifyListeners( new RendererChangeEvent( this ) );
    }
     
     /**
      * Returns the paint used to draw the ticks for the close values.
      * 
      * @return The paint used to draw the ticks for the close values (possibly 
      *         <code>null</code>).
      */
    public Paint getCloseTickPaint() {
        return this.closeTickPaint;
    }
     
     /**
      * Sets the paint used to draw the ticks for the close values and sends a 
      * {@link RendererChangeEvent} to all registered listeners.  If you set
      * this to <code>null</code> (the default), the series paint is used 
      * instead.
      * 
      * @param paint  the paint (<code>null</code> permitted)
      */
    public void setCloseTickPaint( Paint paint ) {
        this.closeTickPaint = paint;
        notifyListeners( new RendererChangeEvent( this ) );
    }

    /**
     * Sets the flag that indicates the plot should draws the inverted columns.
     * @param invertedColumns the flag
     */
    public void setInvertedColumns( boolean invertedColumns ) {
        this.invertedColumns = invertedColumns;
    }

    /**
     * Returns the flag that indicates the plot should draws the inverted columns.
     * @return the flag
     */
    public boolean getInvertedColumns() {
        return this.invertedColumns;
    }
}
