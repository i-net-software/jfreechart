/*
 * Created on 20.02.2008
 *
 * To change the template for this generated file go to
 * Window - Preferences - Java - Code Generation - Code and Comments
 */
package com.inet.jfree.chart.renderer.xy;

import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.Area;
import java.awt.geom.GeneralPath;
import java.awt.geom.Line2D;
import java.awt.geom.Rectangle2D;

import org.jfree.ui.RectangleEdge;

import com.inet.jfree.chart.axis.ValueAxis;
import com.inet.jfree.chart.entity.EntityCollection;
import com.inet.jfree.chart.labels.XYItemLabelGenerator;
import com.inet.jfree.chart.labels.XYToolTipGenerator;
import com.inet.jfree.chart.plot.CrosshairState;
import com.inet.jfree.chart.plot.PlotOrientation;
import com.inet.jfree.chart.plot.PlotRenderingInfo;
import com.inet.jfree.chart.plot.XYPlot;
import com.inet.jfree.chart.renderer.category.StandardAreaPainter;
import com.inet.jfree.chart.urls.XYURLGenerator;
import com.inet.jfree.data.time.TimeTableXYDataset;
import com.inet.jfree.data.xy.DefaultTableXYDataset;
import com.inet.jfree.data.xy.TableXYDataset;
import com.inet.jfree.data.xy.XYDataset;

/**
 * This is a renderer for the stacked area chart with continuous axes.
 */
public class StackedXYAreaRenderer2D extends StackedXYAreaRenderer2 {
    /** For serialization. */
    private static final long serialVersionUID = -7752676509764539182L;
        
    private Area[] fillArea = null;
    private GeneralPath[] separator = null;  // Trenn-Linie
    private boolean isInit = false;
    
    private int seriesCount = -1;  // Zeilen
    
    private StandardAreaPainter painter;
    
    /**
     * Creates a new renderer.
     */
    public StackedXYAreaRenderer2D() {
        this( null, null );        
        this.isInit = false;
        painter = new StandardAreaPainter();
    }

    /**
     * Constructs a new renderer.
     *
     * @param labelGenerator  the tool tip generator to use.  <code>null</code>
     *                        is none.
     * @param urlGenerator  the URL generator (<code>null</code> permitted).
     */
    public StackedXYAreaRenderer2D( XYToolTipGenerator labelGenerator, XYURLGenerator urlGenerator ) {
        super( labelGenerator, urlGenerator );
        this.isInit = false;
        painter = new StandardAreaPainter();
    }

    
    /**
     * Initializes the properties of this renderer with default.
     * @param dataset the current data
     */
    private void init( XYDataset dataset ) {
        // KEIN getRowCount()
        if( dataset instanceof DefaultTableXYDataset ) {
            seriesCount = ((DefaultTableXYDataset)dataset).getSeriesCount(); // y (von oben nach unten: andere Richtung prüfen)
        } else {
            seriesCount = ((TimeTableXYDataset)dataset).getSeriesCount();
        }

        fillArea = new Area[seriesCount];
        separator = new GeneralPath[seriesCount + 1]; // + Außenlinie
        for( int i = 0; i < seriesCount; i++ ) {
            fillArea[i] = new Area();
            separator[i] = new GeneralPath();
        }
        separator[seriesCount] = new GeneralPath();

        isInit = true;
    }
    
    /**
     * Draws the visual representation of a single data item.
     * @param g2 the graphics device.
     * @param state the renderer state.
     * @param dataArea the area within which the data is being drawn.
     * @param info collects information about the drawing.
     * @param plot the plot (can be used to obtain standard color information etc)
     * @param domainAxis the domain axis.
     * @param rangeAxis the range axis.
     * @param dataset the dataset.
     * @param series the series index (zero-based)
     * @param item the item index (zero-based)
     * @param crosshairState crosshair information for the plot (<code>null</code> permitted)
     * @param pass the pass index.
     */
    @Override
    public void drawItem( Graphics2D g2,
                          XYItemRendererState state,
                          Rectangle2D dataArea,
                          PlotRenderingInfo info,
                          XYPlot plot,
                          ValueAxis domainAxis,
                          ValueAxis rangeAxis,
                          XYDataset dataset,
                          int series,
                          int item,
                          CrosshairState crosshairState,
                          int pass                       ) {
        
        if( !isInit ) {
            init( dataset );
        }
        PlotOrientation orientation = plot.getOrientation();
        
        Line2D tr = null;  // Trennlinie (unten)
        Line2D trE = null; // Außenlinie
        
        // arbeitet für eine Serie nacheinander alle items ( 0 bis itemCount-1) ab; (index series-1 bis 0)
        //System.out.println("series = "+ series+"  item = "+item); 
        
        // setup for collecting optional entity info...
        Shape entityArea = null;
        EntityCollection entities = null;
        if( info != null ) {
            entities = info.getOwner().getEntityCollection();
        }

        TableXYDataset tdataset = (TableXYDataset)dataset;

        // get the data point...
        double x1 = dataset.getXValue( series, item );
        double y1 = dataset.getYValue( series, item );
        if( Double.isNaN( y1 ) ) {
            y1 = 0.0;
        }
        double[] stack1 = getStackValues( tdataset, series, item );
        
        // get the previous point and the next point so we can calculate a 
        // "hot spot" for the area (used by the chart entity)...
        double x0 = dataset.getXValue( series, Math.max( item - 1, 0 ) );
        double y0 = dataset.getYValue( series, Math.max( item - 1, 0 ) );
        if( Double.isNaN( y0 ) ) {
            y0 = 0.0;
        }
        double[] stack0 = getStackValues( tdataset, series, Math.max( item - 1, 0 ) );

        int itemCount = dataset.getItemCount( series );
        double x2 = dataset.getXValue( series, Math.min( item + 1, itemCount - 1 ) );
        double y2 = dataset.getYValue( series, Math.min( item + 1, itemCount - 1 ) );
        if( Double.isNaN( y2 ) ) {
            y2 = 0.0;
        }
        double[] stack2 = getStackValues( tdataset, series, Math.min( item + 1, itemCount - 1 ) );  
        
        double xleft = (x0 + x1) / 2.0;
        double xright = (x1 + x2) / 2.0;
        double[] stackLeft = averageStackValues( stack0, stack1 );
        double[] stackRight = averageStackValues( stack1, stack2 );
        double[] adjStackLeft = adjustedStackValues( stack0, stack1 );
        double[] adjStackRight = adjustedStackValues( stack1, stack2 );

        RectangleEdge edge0 = plot.getDomainAxisEdge();

        float transX1 = (float)domainAxis.valueToJava2D( x1, dataArea, edge0 );
        float transXLeft = (float)domainAxis.valueToJava2D( xleft, dataArea, edge0 );
        float transXRight = (float)domainAxis.valueToJava2D( xright, dataArea, edge0 );

        /**/
        // Probleme vor allem bei transX1 mit negativen Werten
        // so geringfügig besser
        // if (this.roundXCoordinates) {
        transX1 = Math.round( transX1 );
        transXLeft = Math.round( transXLeft );
        transXRight = Math.round( transXRight );
        // }

        // in column zero, the only job to do is draw any visible item labels
        // and this is done in the second pass...

        float transY1;

        RectangleEdge edge1 = plot.getRangeAxisEdge();

        GeneralPath left = new GeneralPath();
        GeneralPath right = new GeneralPath();
        
        if( y1 >= 0.0 ) { // handle positive value
            transY1 = (float)rangeAxis.valueToJava2D( y1 + stack1[1], dataArea, edge1 );
            float transStack1 = (float)rangeAxis.valueToJava2D( stack1[1], dataArea, edge1 );
            float transStackLeft = (float)rangeAxis.valueToJava2D( adjStackLeft[1], dataArea, edge1 );

            // LEFT POLYGON
            if( y0 >= 0.0 ) {
                float yleft = (float)((y0 + y1) / 2.0 + stackLeft[1]);
                float transYLeft = (float)rangeAxis.valueToJava2D( yleft, dataArea, edge1 );
                if( orientation == PlotOrientation.VERTICAL ) {
                    left.moveTo( transX1, transY1 );
                    left.lineTo( transX1, transStack1 );
                    left.lineTo( transXLeft, transStackLeft );
                    left.lineTo( transXLeft, transYLeft );
                    left.closePath();

                    tr = new Line2D.Double( transX1, transStack1, transXLeft, transStackLeft );
                    if( series == seriesCount - 1 ) {
                        trE = new Line2D.Double( transX1, transY1, transXLeft, transYLeft );
                    }
                } else {
                    left.moveTo( transY1, transX1 );
                    left.lineTo( transStack1, transX1 );
                    left.lineTo( transStackLeft, transXLeft );
                    left.lineTo( transYLeft, transXLeft );
                    left.closePath();

                    tr = new Line2D.Double( transStack1, transX1, transStackLeft, transXLeft );
                    if( series == seriesCount - 1 ) {
                        trE = new Line2D.Double( transY1, transX1, transYLeft, transXLeft );
                    }  
                }
                if( tr != null ) {
                    separator[series].append( tr, false ); // Trennlinie
                }
                if( (item == 0) && (series == seriesCount - 1) ) { // Abschluß links
                    if( orientation == PlotOrientation.VERTICAL ) {
                        separator[seriesCount].append( new Line2D.Double( transXLeft, (float)rangeAxis.valueToJava2D( 0.0, dataArea, edge1 ), transXLeft, transYLeft ), false );
                    } else {
                        separator[seriesCount].append( new Line2D.Double( (float)rangeAxis.valueToJava2D( 0.0, dataArea, edge1 ), transXLeft, transYLeft, transXLeft ), false );
                    }
                }
                if( series == seriesCount - 1 && (trE != null) ) {
                    separator[seriesCount].append( trE, false ); // Außenlinie
                }
            } else {
                if( orientation == PlotOrientation.VERTICAL ) { // aufsteigend - -> +
                    left.moveTo( transX1, transStack1 );
                    left.lineTo( transX1, transY1 );
                    left.lineTo( transXLeft, transStackLeft );
                    left.closePath();

                    tr = new Line2D.Double( transX1, transStack1, transXLeft, transStackLeft );
                    if( series == seriesCount - 1 ) {
                        trE = new Line2D.Double( transX1, transY1, transXLeft, transStackLeft );
                    }
                } else {
                    left.moveTo( transStack1, transX1 );
                    left.lineTo( transY1, transX1 );
                    left.lineTo( transStackLeft, transXLeft );
                    left.closePath();

                    tr = new Line2D.Double( transStack1, transX1, transStackLeft, transXLeft );
                    if( series == seriesCount - 1 ) {
                        trE = new Line2D.Double( transY1, transX1, transStackLeft, transXLeft );
                    }
                }
                if( tr != null ) {
                    separator[series].append( tr, false ); // Trennlinie
                }
                if( series == seriesCount - 1 && (trE != null) ) {
                    separator[seriesCount].append( trE, false ); // Außenlinie
                }
            }

            float transStackRight = (float)rangeAxis.valueToJava2D( adjStackRight[1], dataArea, edge1 );
            // RIGHT POLYGON
            if( y2 >= 0.0 ) {
                float yright = (float)((y1 + y2) / 2.0 + stackRight[1]);
                float transYRight = (float)rangeAxis.valueToJava2D( yright, dataArea, edge1 );
                if( orientation == PlotOrientation.VERTICAL ) {
                    right.moveTo( transX1, transStack1 );
                    right.lineTo( transX1, transY1 );
                    right.lineTo( transXRight, transYRight );
                    right.lineTo( transXRight, transStackRight );
                    right.closePath();

                    tr = new Line2D.Double( transX1, transStack1, transXRight, transStackRight );
                    if( series == seriesCount - 1 ) {
                        trE = new Line2D.Double( transX1, transY1, transXRight, transYRight );
                    }
                } else {
                    right.moveTo( transStack1, transX1 );
                    right.lineTo( transY1, transX1 );
                    right.lineTo( transYRight, transXRight );
                    right.lineTo( transStackRight, transXRight );
                    right.closePath();

                    tr = new Line2D.Double( transStack1, transX1, transStackRight, transXRight );
                    if( series == seriesCount - 1 ) {
                        trE = new Line2D.Double( transY1, transX1, transYRight, transXRight );
                    }
                }
                if( tr != null ) {
                    separator[series].append( tr, false ); // Trennlinie
                }
                if( (item == itemCount - 1) && (series == seriesCount - 1) ) { // Abschluß Außen
                    if( orientation == PlotOrientation.VERTICAL ) {
                        separator[seriesCount].append( new Line2D.Double( transXRight, (float)rangeAxis.valueToJava2D( 0.0, dataArea, edge1 ), transXRight, transYRight ), false );
                    } else {
                        separator[seriesCount].append( new Line2D.Double( (float)rangeAxis.valueToJava2D( 0.0, dataArea, edge1 ), transXRight, transYRight, transXRight ), false );
                    }
                }
                if( series == seriesCount - 1 && (trE != null) ) {
                    separator[seriesCount].append( trE, false ); // Außenlinie
                }
            } else { // fällt + -> - (d.h. bis 0)
                if( orientation == PlotOrientation.VERTICAL ) {
                    right.moveTo( transX1, transStack1 );
                    right.lineTo( transX1, transY1 );
                    right.lineTo( transXRight, transStackRight );
                    right.closePath();

                    tr = new Line2D.Double( transX1, transStack1, transXRight, transStackRight );
                    if( series == seriesCount - 1 ) {
                        if( item == 0 ) { // linke Außenlinie
                            trE = new Line2D.Double( transX1, transY1, transX1, transStackRight );
                            if( trE != null ) {
                                separator[seriesCount].append( trE, false );
                            }
                        }
                        trE = new Line2D.Double( transX1, transY1, transXRight, transStackRight );
                    }
                } else {
                    right.moveTo( transStack1, transX1 );
                    right.lineTo( transY1, transX1 );
                    right.lineTo( transStackRight, transXRight );
                    right.closePath();

                    tr = new Line2D.Double( transStack1, transX1, transStackRight, transXRight );
                    if( series == seriesCount - 1 ) {
                        if( item == 0 ) { // untere Außenlinie
                            trE = new Line2D.Double( transY1, transX1, transStackRight, transX1 );
                            if( trE != null ) {
                                separator[seriesCount].append( trE, false );
                            }
                        }
                        trE = new Line2D.Double( transY1, transX1, transStackRight, transXRight );
                    }
                }
                if( tr != null ) {
                    separator[series].append( tr, false ); // Trennlinie
                }
                if( series == seriesCount - 1 && (trE != null) ) {
                    separator[seriesCount].append( trE, false ); // Außenlinie
                }
            }
        } else { // handle negative value
            transY1 = (float)rangeAxis.valueToJava2D( y1 + stack1[0], dataArea, edge1 );
            float transStack1 = (float)rangeAxis.valueToJava2D( stack1[0], dataArea, edge1 );
            float transStackLeft = (float)rangeAxis.valueToJava2D( adjStackLeft[0], dataArea, edge1 );

            // LEFT POLYGON
            if( y0 >= 0.0 ) {
                if( orientation == PlotOrientation.VERTICAL ) {
                    left.moveTo( transX1, transStack1 );
                    left.lineTo( transX1, transY1 );
                    left.lineTo( transXLeft, transStackLeft ); 
                    left.closePath(); // vorher clone()
                    
                    // Koordiaten mit right abgleichen !!!! LÜCKE 1Punkt
                    //  append überlagert sich
                    
                    tr = new Line2D.Double( transX1, transStack1, transXLeft, transStackLeft );
                    if( series == seriesCount - 1 ) {
                        trE = new Line2D.Double( transX1, transY1, transXLeft, transStackLeft );
                    }
                } else {
                    left.moveTo( transStack1, transX1 );
                    left.lineTo( transY1, transX1 );
                    left.lineTo( transStackLeft, transXLeft );
                    left.closePath(); // vorher clone()

                    tr = new Line2D.Double( transStack1, transX1, transStackLeft, transXLeft );
                    if( series == seriesCount - 1 ) {
                        trE = new Line2D.Double( transY1, transX1, transStackLeft, transXLeft );
                    }
                }
                if( tr != null ) {
                    separator[series].append( tr, false ); // Trennlinie
                }
                if( (item == itemCount - 1) && (series == seriesCount - 1) ) { // Abschluß Außen
                    if( orientation == PlotOrientation.VERTICAL ) { // rechts
                        separator[seriesCount].append( new Line2D.Double( transX1, (float)rangeAxis.valueToJava2D( 0.0, dataArea, edge1 ), transX1, transY1 ), false );
                    } else {
                        separator[seriesCount].append( new Line2D.Double( (float)rangeAxis.valueToJava2D( 0.0, dataArea, edge1 ), transX1, transY1, transX1 ), false );
                    }
                }
                if( series == seriesCount - 1 && (trE != null) ) {
                    separator[seriesCount].append( trE, false ); // Außenlinie
                }

            } else {
                float yleft = (float)((y0 + y1) / 2.0 + stackLeft[0]);
                float transYLeft = (float)rangeAxis.valueToJava2D( yleft, dataArea, edge1 );
                if( orientation == PlotOrientation.VERTICAL ) {
                    left.moveTo( transX1, transY1 );
                    left.lineTo( transX1, transStack1 );
                    left.lineTo( transXLeft, transStackLeft );
                    left.lineTo( transXLeft, transYLeft );
                    left.closePath();

                    tr = new Line2D.Double( transXLeft, transStackLeft, transX1, transStack1 );
                    if( series == seriesCount - 1 ) {
                        trE = new Line2D.Double( transX1, transY1, transXLeft, transYLeft );
                    }
                } else {
                    left.moveTo( transY1, transX1 );
                    left.lineTo( transStack1, transX1 );
                    left.lineTo( transStackLeft, transXLeft );
                    left.lineTo( transYLeft, transXLeft );
                    left.closePath();
                    
                    tr  = new Line2D.Double( transStack1, transX1, transStackLeft, transXLeft );
                    if( series == seriesCount - 1 ) {
                       trE = new Line2D.Double( transYLeft, transXLeft, transY1, transX1 );
                    }
                    
                }
                if( tr != null ) {
                    separator[series].append( tr, false ); // Trennlinie
                }
                if( (item == itemCount - 1) && (series == seriesCount - 1) ) { // Abschluß Außen
                    if( orientation == PlotOrientation.VERTICAL ) { // rechts
                        separator[seriesCount].append( new Line2D.Double( transX1, (float)rangeAxis.valueToJava2D( 0.0, dataArea, edge1 ), transX1, transY1 ), false );
                    } else {
                        separator[seriesCount].append( new Line2D.Double( (float)rangeAxis.valueToJava2D( 0.0, dataArea, edge1 ), transX1, transY1, transX1 ), false );
                    }
                }
                if( series == seriesCount - 1 && (trE != null) ) {
                    separator[seriesCount].append( trE, false ); // Außenlinie
                }
            }
            float transStackRight = (float)rangeAxis.valueToJava2D( adjStackRight[0], dataArea, edge1 );

            // RIGHT POLYGON
            if( y2 >= 0.0 ) {
                if( orientation == PlotOrientation.VERTICAL ) {
                    right.moveTo( transX1, transStack1 );
                    right.lineTo( transX1, transY1 );
                    right.lineTo( transXRight, transStackRight );
                    right.closePath();  // Koordiaten mit left abgleichen !!!!  x???  LÜCKE 1Punkt
                    
                    tr = new Line2D.Double( transX1, transStack1, transXRight, transStackRight );
                    if( series == seriesCount - 1 ) {
                        trE = new Line2D.Double( transX1, transY1, transXRight, transStackRight );
                    }
                } else {
                    right.moveTo( transStack1, transX1 );
                    right.lineTo( transY1, transX1 );
                    right.lineTo( transStackRight, transXRight );
                    right.closePath();
                    
                    tr = new Line2D.Double( transStack1, transX1, transStackRight, transXRight );
                    if( series == seriesCount - 1 ) {
                        trE = new Line2D.Double( transY1, transX1, transStackRight, transXRight );
                    }
                }
                if( tr != null ) {
                    separator[series].append( tr, false ); // Trennlinie
                }
                if( (item == 0) && (series == seriesCount - 1) ) { // Abschluß Außen
                    if( orientation == PlotOrientation.VERTICAL ) {
                        separator[seriesCount].append( new Line2D.Double( transX1, (float)rangeAxis.valueToJava2D( 0.0, dataArea, edge1 ), transX1, transY1 ), false );
                    } else {
                        separator[seriesCount].append( new Line2D.Double( (float)rangeAxis.valueToJava2D( 0.0, dataArea, edge1 ), transX1, transY1, transX1 ), false );
                    }
                }
                if( series == seriesCount - 1 && (trE != null) ) {
                    separator[seriesCount].append( trE, false ); // Außenlinie
                } 
            } else {
                float yright = (float)((y1 + y2) / 2.0 + stackRight[0]);
                float transYRight = (float)rangeAxis.valueToJava2D( yright, dataArea, edge1 );
                if( orientation == PlotOrientation.VERTICAL ) {
                    right.moveTo( transX1, transStack1 );
                    right.lineTo( transX1, transY1 );
                    right.lineTo( transXRight, transYRight );
                    right.lineTo( transXRight, transStackRight );
                    right.closePath();
                    
//                    System.out.println(  " >>transX1: " + transX1 + "  transXLeft: " + transXLeft );
//                    System.out.println( y0 + " >>>>> y1: " + y1 + "   y2: " + y2 );

                    // Trennlinie
                    tr = new Line2D.Double( transX1, transStack1, transXRight, transStackRight );
                    if( series == seriesCount - 1 ) {
                        trE = new Line2D.Double( transX1, transY1, transXRight, transYRight );
                    }
                } else {
                    right.moveTo( transStack1, transX1 );
                    right.lineTo( transY1, transX1 );
                    right.lineTo( transYRight, transXRight );
                    right.lineTo( transStackRight, transXRight );
                    right.closePath();

                    // Trennlinie offen
                    tr = new Line2D.Double( transStack1, transX1, transStackRight, transXRight );
                    if( series == seriesCount - 1 ) {
                        trE = new Line2D.Double( transY1, transX1, transYRight, transXRight );
                    }
                }
                if( tr != null ) {
                    separator[series].append( tr, false ); // Trennlinie
                }
                // unzureichend, wenn auch negative Werte ( nicht 0, y-min-max-Werte verwenden )
                if( (item == 0) && (series == seriesCount - 1) ) { // Abschluß Außen
                    if( orientation == PlotOrientation.VERTICAL ) { // links
                        separator[seriesCount].append( new Line2D.Double( transX1, (float)rangeAxis.valueToJava2D( 0.0, dataArea, edge1 ), transX1, transY1 ), false );
                    } else {
                        separator[seriesCount].append( new Line2D.Double( (float)rangeAxis.valueToJava2D( 0.0, dataArea, edge1 ), transX1, transY1, transX1 ), false );
                    }
                }
                if( series == seriesCount - 1 && (trE != null) ) {
                    separator[seriesCount].append( trE, false ); // Außenlinie
                } 
            }
        }

        /*
         * // Get series Paint and Stroke Paint 
         * itemPaint = getItemPaint( series, item ); // freechart 
         * if( pass == 0 ) { 
         *  g2.setPaint( itemPaint ); 
         *  g2.fill( left ); 
         *  g2.fill( right ); 
         * }
         */
        
        if( pass == 0 ) {
            // BEACHTEN Lücke evtl. doch! -> bei CategorieAxis "automatische Skalierung" setzen
            fillArea[series].add( new Area(left) ); // -> keine Lücken bei fill; DOCH: bei +-
            fillArea[series].add( new Area(right) );
            if( series == 0 && item == itemCount - 1 ) { // Erstellung von oben nach unten
                painter.paintArea( g2, this, seriesCount, itemCount, fillArea, separator, getPlot().getRangeAxisEdge(), this.isOutline(), true );
                this.isInit = false;
            }
        }

        // add an entity for the item...
        if( entities != null ) {
            GeneralPath gp = new GeneralPath( left );
            gp.append( right, false );
            entityArea = gp;
            addEntity( entities, entityArea, dataset, series, item, transX1, transY1 );
        }

        if( pass == 1 ) { // getPassCount()
            this.isInit = false;
            if( orientation == PlotOrientation.VERTICAL ) {
                if( isItemLabelVisible( series, item ) ) {
                    drawItemLabel( g2, plot.getOrientation(), dataset, series, item, transX1, transY1, (y1 < 0.0) ); // (nicht y1 ->bei "+-" nur kumulativ)
                }
            } else if( orientation == PlotOrientation.HORIZONTAL ) {
                if( isItemLabelVisible( series, item ) ) {
                    drawItemLabel( g2, plot.getOrientation(), dataset, series, item, transY1, transX1, (y1 < 0.0) );
                }
            }
        }
    }
    
    /**
     * {@inheritDoc}
     */
    @Override
    protected void drawItemLabel( Graphics2D g2, PlotOrientation orientation, XYDataset dataset, int series, int item, double x, double y, boolean negative ) {

        XYItemLabelGenerator generator = getItemLabelGenerator( series, item );
        if( generator != null ) {
            String label = generator.generateLabel( dataset, series, item );

            if( label != null && dataset.getY( series, item ) != null && dataset.getX( series, item ) != null ) {
                super.drawItemLabel( g2, orientation, dataset, series, item, x, y, negative );
            }
        }
    }
    
    /**
     * Returns the number of passes through the data that the renderer requires in order to draw the chart. Most charts will require a single pass, but some require two passes.
     * @return The pass count.
     */
    @Override
    public int getPassCount() {
        return 2;
    }
      
    /**
     * Calculates the stacked values (one positive and one negative) of all 
     * series up to, but not including, <code>series</code> for the specified 
     * item. It returns [0.0, 0.0] if <code>series</code> is the first series.
     *
     * @param dataset  the dataset (<code>null</code> not permitted).
     * @param series  the series index.
     * @param index  the item index.
     *
     * @return An array containing the cumulative negative and positive values
     *     for all series values up to but excluding <code>series</code> 
     *     for <code>index</code>.
     */
    private double[] getStackValues( TableXYDataset dataset, int series, int index ) {
        double[] result = new double[2];
        for( int i = 0; i < series; i++ ) {
            double v = dataset.getYValue( i, index );
            if( !Double.isNaN( v ) ) {
                if( v >= 0.0 ) {
                    result[1] += v;
                } else {
                    result[0] += v;
                }
            }
        }
        return result;
    }
    
    /**
     * Returns a pair of "stack" values calculated as the mean of the two specified stack value pairs.
     * @param stack1 the first stack pair.
     * @param stack2 the second stack pair.
     * @return A pair of average stack values.
     */
    private double[] averageStackValues( double[] stack1, double[] stack2 ) {
        double[] result = new double[2];
        result[0] = (stack1[0] + stack2[0]) / 2.0;
        result[1] = (stack1[1] + stack2[1]) / 2.0;
        return result;
    }

    /**
     * Calculates adjusted stack values from the supplied values.  The value is
     * the mean of the supplied values, unless either of the supplied values
     * is zero, in which case the adjusted value is zero also.
     * 
     * @param stack1  the first stack pair.
     * @param stack2  the second stack pair.
     * 
     * @return A pair of average stack values.
     */
    private double[] adjustedStackValues( double[] stack1, double[] stack2 ) {
        double[] result = new double[2];
        if( stack1[0] == 0.0 || stack2[0] == 0.0 ) {
            result[0] = 0.0;
        } else {
            result[0] = (stack1[0] + stack2[0]) / 2.0;
        }
        if( stack1[1] == 0.0 || stack2[1] == 0.0 ) {
            result[1] = 0.0;
        } else {
            result[1] = (stack1[1] + stack2[1]) / 2.0;
        }
        return result;
    }
    
    /**
     * Returns the area painter.
     * @return the painter (not <code>null</code>)
     */
    public StandardAreaPainter getPainter() {
        return painter;
    }

    /**
     * Sets the area painter.
     * @param painter the painter (<code>null</code> not permitted)
     */
    public void setPainter( StandardAreaPainter painter ) {
        if (painter == null) {
            throw new IllegalArgumentException( "Parameter 'painter' is null." );
        }
        this.painter = painter;
    }
    
}
    

