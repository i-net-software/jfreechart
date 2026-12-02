/*
 * Created on 07.03.2007
 *
 * To change the template for this generated file go to
 * Window - Preferences - Java - Code Generation - Code and Comments
 */
package com.inet.jfree.chart.renderer.category;

import java.awt.Graphics2D;
import java.awt.Paint;
import java.awt.geom.Area;
import java.awt.geom.GeneralPath;
import java.awt.geom.Line2D;
import java.awt.geom.Rectangle2D;
import java.io.Serializable;

import org.jfree.ui.RectangleEdge;

import com.inet.jfree.chart.axis.CategoryAxis;
import com.inet.jfree.chart.axis.ValueAxis;
import com.inet.jfree.chart.plot.CategoryPlot;
import com.inet.jfree.chart.plot.PlotOrientation;
import com.inet.jfree.data.DataUtilities;
import com.inet.jfree.data.Range;
import com.inet.jfree.data.category.CategoryDataset;
import com.inet.jfree.data.general.DatasetUtilities;

public class StackedAreaRenderer2D extends StackedAreaRenderer implements Serializable {  
    /** For serialization. */
    private static final long serialVersionUID = -3595635038460823667L;
     
    /** A flag that controls whether the areas display values or percentages. */
    private boolean renderAsPercentages;
    private Area[] fillArea = null;
    private GeneralPath[] separator = null;  // Trenn-Linie
    private boolean isInit = false;
    
    private StandardAreaPainter painter;
    
    /**
     * Creates a new renderer.
     */
    public StackedAreaRenderer2D() {
        this(false);
        isInit = false;
        this.painter = new StandardAreaPainter();
    }
    
    /**
     * Creates a new renderer.
     * 
     * @param renderAsPercentages  a flag that controls whether the data values
     *                             are rendered as percentages.
     */
    public StackedAreaRenderer2D(boolean renderAsPercentages) {
        super(renderAsPercentages);
        this.renderAsPercentages = renderAsPercentages;
        isInit = false;
        this.painter = new StandardAreaPainter();
    }
    
    
    /**
     * Initializes the properties of this renderer with default.
     */
    private void init() {
        fillArea = new Area[ getRowCount() ];
        separator = new GeneralPath[ getRowCount() + 1 ]; // + Außenlinie
        for ( int i = 0; i < getRowCount(); i++ ) {
            fillArea[i] = new Area();
            separator[i] = new GeneralPath();
        }
        separator[getRowCount()] = new GeneralPath();
        isInit = true;
    }
    
    /**
     * {@inheritDoc}
     */
    @Override
    public Range findRangeBounds(CategoryDataset dataset) {
        if (this.renderAsPercentages) {
            return DatasetUtilities.findStackedPercentageRangeBounds(dataset, 0.0);
        } else {
            return DatasetUtilities.findStackedRangeBounds(dataset);
        }
    }
    
    /**
     * Calculates the stacked value of the all series up to, but not including
     * <code>series</code> for the specified category, <code>category</code>.
     * It returns 0.0 if <code>series</code> is the first series, i.e. 0.
     *
     * @param dataset  the dataset (<code>null</code> not permitted).
     * @param series  the series.
     * @param category  the category.
     * @param validRows the array with valid rows (zero-based).
     * @param renderAsPercentages calculate the percent value.
     *
     * @return double returns a cumulative value for all series' values up to
     *         but excluding <code>series</code> for Object
     *         <code>category</code>.
     */
    public static double getPreviousHeight( CategoryDataset dataset, int series, int category, int[] validRows, boolean renderAsPercentages ) {
        double result = 0.0;
        Number n;
        double total = 0.0;
        if( renderAsPercentages ) {
            total = DataUtilities.calculateColumnStackedPercentageTotal(dataset, category, validRows);
        }
        for( int i = 0; i < series; i++ ) {
            n = dataset.getValue(i, category);
            if( n != null ) {
                double v = n.doubleValue();
                if( renderAsPercentages ) {
                    if( total == 0 ) {
                        v = 0;
                    } else {
                        v = v / total;
                    }
                }
                result += v;
            }
        }
        return result;

    }
    
    /**
     * Draw a single data item.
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
     * @param pass  the pass index
     */
    @Override
    public void drawItem(Graphics2D g2,
                         CategoryItemRendererState state,
                         Rectangle2D dataArea,
                         CategoryPlot plot,
                         CategoryAxis domainAxis,
                         ValueAxis rangeAxis,
                         CategoryDataset dataset,
                         int row,
                         int column,
                         int pass                          ) {
        if ( !isInit ) {
            init();
        }
        
        PlotOrientation orientation = plot.getOrientation();
        
        // plot non-null values...
        Number dataValue = dataset.getValue(row, column);
        if (dataValue == null) {
            dataValue = new Double(0);          //null-Value shown as 0 for CC.
        }
        double value = dataValue.doubleValue();
        double total = 0.0;                     // only needed if calculating percentages
        int[] visibleSeriesArray = state.getVisibleSeriesArray();
        if( this.renderAsPercentages ) {
            total = DataUtilities.calculateColumnStackedPercentageTotal( dataset, column, visibleSeriesArray );
            if( total == 0 ) {
                value = 0;
            } else {
                value = value / total;
            }
        }

        // leave the y values (y1, y0) untranslated as it is going to be be 
        // stacked up later by previous series values, after this it will be 
        // translated.
        double xx1 = domainAxis.getCategoryMiddle(column, getColumnCount(), 
                                                  dataArea, plot.getDomainAxisEdge());
        
        double previousHeightx1 = getPreviousHeight(dataset, row, column, visibleSeriesArray, this.renderAsPercentages);
        double y1 = value + previousHeightx1;
        RectangleEdge location = plot.getRangeAxisEdge();
        double yy1 = rangeAxis.valueToJava2D(y1, dataArea, location);

        Paint itemPaint = getItemPaint(row, column);
        g2.setPaint( itemPaint );
        g2.setStroke(getItemStroke(row, column));
        
        // in column zero, the only job to do is draw any visible item labels
        // and this is done in the second pass...
        if( column == 0 ) {
            if( pass == 1 ) {
                // draw item labels, if visible
                if( orientation == PlotOrientation.VERTICAL ) {
                    if( isItemLabelVisible( row, column ) ) {
                        drawItemLabel( g2, plot.getOrientation(), dataset, row, column, xx1, yy1, (value < 0.0) ); // (nicht y1 -> bei "+-" nur kumulativ)
                    }
                } else if( orientation == PlotOrientation.HORIZONTAL ) {
                    if( isItemLabelVisible( row, column ) ) {
                        drawItemLabel( g2, plot.getOrientation(), dataset, row, column, yy1, xx1, (value < 0.0) );
                    }
                }
                isInit = false;
            }
        } else {
            Number previousValue = dataset.getValue( row, column - 1 );
            if( previousValue == null ) {
                previousValue = new Double( 0 ); // null-Value shown as 0 for CC.
            }
            if( previousValue != null ) {

                double xx0 = domainAxis.getCategoryMiddle( column - 1, getColumnCount(), dataArea, plot.getDomainAxisEdge() );
                double y0 = previousValue.doubleValue();
                if( this.renderAsPercentages ) {
                    total = DataUtilities.calculateColumnStackedPercentageTotal( dataset, column - 1, visibleSeriesArray );
                    if( total == 0 ) {
                        y0 = 0;
                    } else {
                        y0 = y0 / total;
                    }
                }

                // Get the previous height, but this will be different for both
                // y0 and y1 as the previous series values could differ.
                double previousHeightx0 = getPreviousHeight( dataset, row, column - 1, visibleSeriesArray, this.renderAsPercentages );

                // Now stack the current y values on top of the previous values.
                y0 += previousHeightx0;

                // Now translate the previous heights
                double previousHeightxx0 = rangeAxis.valueToJava2D( previousHeightx0, dataArea, location );
                double previousHeightxx1 = rangeAxis.valueToJava2D( previousHeightx1, dataArea, location );

                // Now translate the current y values.
                double yy0 = rangeAxis.valueToJava2D( y0, dataArea, location );

                if( pass == 0 ) {
                    // System.out.println( "\tfillArea >>>> col: "+column+" row: "+row+" previousValue: "+previousValue+" value: "+value);

                    // Polygon p = null;
                    GeneralPath clip = new GeneralPath();
                    Line2D tr = null; // vorhergehende Linie
                    GeneralPath trE = null; // obere Linie bis y==0

                    if( orientation == PlotOrientation.HORIZONTAL ) {
                        /*
                         * p = new Polygon(); 
                         * p.addPoint((int) yy0, (int) xx0);
                         * p.addPoint((int) yy1, (int) xx1); 
                         * p.addPoint((int) previousHeightxx1, (int) xx1);
                         * p.addPoint((int) previousHeightxx0, (int) xx0);
                         */
                        clip.moveTo( (float)yy0, (float)xx0 );
                        clip.lineTo( (float)yy1, (float)xx1 );
                        clip.lineTo( (float)previousHeightxx1, (float)xx1 );
                        clip.lineTo( (float)previousHeightxx0, (float)xx0 );
                        clip.closePath();
                        // Sonderfall "+-"
                        // sonst falsche Fläche durch Differenz
                        // nicht vollständig
                        boolean plumi = false; // ?
                        if( row > 0 ) {
                            if( (value < 0) && (dataset.getValue( row - 1, column ) != null) && (dataset.getValue( row - 1, column ).doubleValue() == 0) ) { // + -> -
                                plumi = true;
                                // System.out.println(plumi+" value: "+value);
                            }
                        }
                        if( plumi /*|| (y0 < 0 && previousHeightx0 < 0) && (Math.abs( y0 ) < Math.abs( previousHeightx0 ))*/ ) { // darunter
                            float x0y = (float)rangeAxis.valueToJava2D( 0, dataArea, plot.getRangeAxisEdge() );
                            clip = new GeneralPath(); // axis3D0
                            clip.moveTo( (float)yy0, (float)xx0 );
                            clip.lineTo( (float)yy1, (float)xx1 );
                            clip.lineTo( x0y, (float)xx1 );
                            clip.lineTo( x0y, (float)xx0 );
                            clip.closePath();
                        }

                        // vorhergehende Linie nehmen
                        tr = new Line2D.Double( previousHeightxx0, xx0, previousHeightxx1, xx1 );
                        if( row == getRowCount() - 1 ) {
                            trE = new GeneralPath();
                            if( column == 1 ) {
                                trE.append( new Line2D.Double( rangeAxis.valueToJava2D( 0.0, dataArea, location ), xx0, yy0, xx0 ), false );
                            }
                            trE.append( new Line2D.Double( yy0, xx0, yy1, xx1 ), false );
                            if( column == getColumnCount() - 1 ) {
                                trE.append( new Line2D.Double( yy1, xx1, rangeAxis.valueToJava2D( 0.0, dataArea, location ), xx1 ), false );
                            }
                        }
                    } else if( orientation == PlotOrientation.VERTICAL ) {
                        /*
                         * p = new Polygon();
                         *  p.addPoint((int) xx0, (int) yy0);
                         *  p.addPoint((int) xx1, (int) yy1); 
                         *  p.addPoint((int) xx1, (int) previousHeightxx1); 
                         *  p.addPoint((int) xx0, (int) previousHeightxx0);
                         */

                        clip.moveTo( (float)xx0, (float)yy0 );
                        clip.lineTo( (float)xx1, (float)yy1 );
                        clip.lineTo( (float)xx1, (float)previousHeightxx1 );
                        clip.lineTo( (float)xx0, (float)previousHeightxx0 );
                        clip.closePath();
                        // Sonderfall "+-"
                        // sonst falsche Fläche durch Differenz
                        // nicht vollständig
                        boolean plumi = false; // ?
                        if( row > 0 ) {
                            if( (value < 0) && (dataset.getValue( row - 1, column ) != null) && (dataset.getValue( row - 1, column ).doubleValue() == 0) ) { // + -> -
                                plumi = true;
                                // System.out.println(plumi+" value: "+value);
                            }
                        }
                        if( plumi /*|| ((y0 < 0 && previousHeightx0 < 0) && (Math.abs( y0 ) < Math.abs( previousHeightx0 )))*/ ) { // - -> + darunter / gesperrt #14708
                            float y0x = (float)rangeAxis.valueToJava2D( 0, dataArea, plot.getRangeAxisEdge() );
                            clip = new GeneralPath(); // axis3D0
                            clip.moveTo( (float)xx0, (float)yy0 );
                            clip.lineTo( (float)xx1, (float)yy1 );
                            clip.lineTo( (float)xx1, y0x );
                            clip.lineTo( (float)xx0, y0x );
                            clip.closePath();
                        }
                        // vorhergehende Linie nehmen
                        tr = new Line2D.Double( xx0, previousHeightxx0, xx1, previousHeightxx1 );
                        if( row == getRowCount() - 1 ) {
                            trE = new GeneralPath();
                            // links
                            if( column == 1 ) {
                                trE.append( new Line2D.Double( xx0, rangeAxis.valueToJava2D( 0.0, dataArea, location ), xx0, yy0 ), false );
                            }
                            // oben
                            trE.append( new Line2D.Double( xx0, yy0, xx1, yy1 ), false );
                            // rechts
                            if( column == getColumnCount() - 1 ) {
                                trE.append( new Line2D.Double( xx1, yy1, xx1, rangeAxis.valueToJava2D( 0.0, dataArea, location ) ), false );
                            }
                        }
                    }

                    fillArea[row].add( new Area( clip ) ); // -> keine Lücken p
                    separator[row].append( tr, false );
                    if( row == getRowCount() - 1 ) {
                        separator[row + 1].append( trE, false );
                    }
                    
                    // erst am Schluß Farbe (ODER: Ausgabe erst in pass==1)
                    if( row == getRowCount() - 1 && column == getColumnCount() - 1 ) {
                        painter.paintArea( g2, this, getRowCount(), column, fillArea, separator, location, isOutline(), true );
                        isInit = false;
                    }
                } else {
                    if( orientation == PlotOrientation.VERTICAL ) {
                        if( isItemLabelVisible( row, column ) ) {
                            drawItemLabel( g2, plot.getOrientation(), dataset, row, column, xx1, yy1, (y1 < 0.0) );
                        }
                    } else if( orientation == PlotOrientation.HORIZONTAL ) {
                        if( isItemLabelVisible( row, column ) ) {
                            drawItemLabel( g2, plot.getOrientation(), dataset, row, column, yy1, xx1, (y1 < 0.0) );
                        }
                    }
                }
            }
        }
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



