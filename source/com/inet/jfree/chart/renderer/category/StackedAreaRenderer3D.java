/*
 * Created on 26.02.2007 To change the template for this generated file go to Window - Preferences - Java - Code Generation - Code and Comments
 */
package com.inet.jfree.chart.renderer.category;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.Paint;
import java.awt.Polygon;
import java.awt.Stroke;
import java.awt.geom.Area;
import java.awt.geom.GeneralPath;
import java.awt.geom.Line2D;
import java.awt.geom.PathIterator;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.io.Serializable;
import java.util.ArrayList;

import org.jfree.text.TextUtilities;
import org.jfree.ui.LengthAdjustmentType;
import org.jfree.ui.RectangleAnchor;
import org.jfree.ui.RectangleEdge;

import com.inet.jfree.chart.Effect3D;
import com.inet.jfree.chart.axis.CategoryAxis;
import com.inet.jfree.chart.axis.ValueAxis;
import com.inet.jfree.chart.event.RendererChangeEvent;
import com.inet.jfree.chart.plot.CategoryPlot;
import com.inet.jfree.chart.plot.Marker;
import com.inet.jfree.chart.plot.Plot;
import com.inet.jfree.chart.plot.PlotOrientation;
import com.inet.jfree.chart.plot.ValueMarker;
import com.inet.jfree.data.DataUtilities;
import com.inet.jfree.data.Range;
import com.inet.jfree.data.category.CategoryDataset;
import com.inet.jfree.data.category.InetCategoryDataset;

/**
 * A renderer that draws stacked area charts with a 3D effect.
 */

// BEACHTEN: 3D-Seite nur für letzten Wert -> KEIN transparent
// Behandlung +- -+ ist nicht vollständig
public class StackedAreaRenderer3D extends StackedAreaRenderer implements Effect3D, Serializable {

    /** For serialization. */
    private static final long  serialVersionUID    = -3595635038460823665L;

    /** The default x-offset for the 3D effect. */
    public static final double DEFAULT_X_OFFSET    = 12.0;

    /** The default y-offset for the 3D effect. */
    public static final double DEFAULT_Y_OFFSET    = 8.0;

    /** The default wall paint. */
    public static final Paint  DEFAULT_WALL_PAINT  = new Color( 0xDD, 0xDD, 0xDD );

    /** The size of x-offset for the 3D effect. */
    private double             xOffset             = DEFAULT_X_OFFSET;

    /** The size of y-offset for the 3D effect. */
    private double             yOffset             = DEFAULT_Y_OFFSET;

    /** The paint used to shade the left and lower 3D wall. */
    private transient Paint    wallPaint           = DEFAULT_WALL_PAINT;
    
    /** The paint used to shade the left 3D wall. */
    private transient Paint    leftWallPaint;

    /** The paint used to shade the lower 3D wall. */
    private transient Paint    bottomWallPaint;

    /** A flag that controls whether the areas display values or percentages. */
    private boolean            renderAsPercentages;

    // kein automatischer Wertebereich -> evtl. abschneiden
    private GeneralPath        currentPath         = null;                         // aktuelles Original für spätere Schnitte

    private GeneralPath        clipPath            = null;                         // - " - für Wendepunkte

    private boolean            rangeAxisIsInverted = false;

    private double             maxY                = 0;

    private double             minY                = 0;

    private double             maxYHeight          = 0;

    private double             minYHeight          = 0;

    private GeneralPath        sideArea            = null;                         // Seitenflächen

    private ArrayList         outsideArea          = null;                         // außen, letzte Seitenflächen

    private ArrayList         outsideIndex        = null;                         // Flächen-Index

    private Area[]             fillArea            = null;                         // Area

    private GeneralPath[]      separator           = null;                         // Trenn-Linie

    private GeneralPath        cutArea             = null;                         // Schnitt-Flächen zum überblenden (max-Dach)

    private GeneralPath        cleanupArea         = null;                         // löscht Bereiche, die von cutArea nicht erreicht werden

    private float              trx0                = 0;                            // Koordinaten der Trennlinie, können durch minY/maxY gekürzt werden

    private float              try0                = 0;

    private float              trx1                = 0;

    private float              try1                = 0;

    private GeneralPath        trE                 = null;                         // Seitenlinie bis y==0

    private boolean            isInit              = false;

    private Area               axis3D0             = null;                         // Schnittfläche für intersect auf Höhe pos: maxY, 0, minY
    
    private Area               axis3D0Left         = null;                         //  Schnittfläche für intersect auf Höhe pos: maxY, 0, minY: vertikal links außen löschen
    
    private float minCut = 0;
    private float maxCut = 0;
    
    private boolean drawSeparator = true; // Steuerung Zeichnen für 0-Werte

    private StandardAreaPainter painter;

    /**
     * Creates a new renderer.
     */
    public StackedAreaRenderer3D() {
        this( false );
        isInit = false;
        painter = new StandardAreaPainter();
    }

    /**
     * Creates a new renderer.
     * @param renderAsPercentages a flag that controls whether the data values are rendered as percentages
     */
    public StackedAreaRenderer3D( boolean renderAsPercentages ) {
        super( renderAsPercentages );
        this.renderAsPercentages = renderAsPercentages;
        isInit = false;
        painter = new StandardAreaPainter();
    }

    /**
     * Initializes this.
     * @param rangeAxis the properties source
     */
    private void init( ValueAxis rangeAxis ) {
        rangeAxisIsInverted = rangeAxis.isInverted();
        maxY = rangeAxis.getUpperBound();
        minY = rangeAxis.getLowerBound();
        fillArea = new Area[getRowCount()];
        separator = new GeneralPath[getRowCount()];
        for( int i = 0; i < getRowCount(); i++ ) {
            fillArea[i] = new Area();
            separator[i] = new GeneralPath();
        }
        trE = new GeneralPath();
        sideArea = new GeneralPath();
        outsideArea = new ArrayList();
        outsideIndex = new ArrayList();
        cutArea = new GeneralPath();
        cleanupArea = new GeneralPath();
        isInit = true;
    }

    /**
     * Draw a single data item.
     * @param g2 the graphics device
     * @param state the renderer state
     * @param dataArea the data plot area
     * @param plot the plot
     * @param domainAxis the domain axis
     * @param rangeAxis the range axis
     * @param dataset the data
     * @param row the row index (zero-based)
     * @param column the column index (zero-based)
     * @param pass the pass index
     */
    @Override
    public void drawItem( Graphics2D g2, CategoryItemRendererState state, Rectangle2D dataArea, CategoryPlot plot,
                          CategoryAxis domainAxis, ValueAxis rangeAxis, CategoryDataset dataset, int row, int column,
                          int pass ) {
        
       //  if ( row == 0 && column == 0)
       // System.out.println("\t  isInit: "+isInit+" pass: "+pass+"  row: "+row+"  column: "+column+ "  "+dataset);
       // System.out.println( "\t  isInit: " + isInit + " pass: " + pass + "  row: " + row + "  column: " + column );
        drawSeparator = true;
        
        if( !isInit ) {
            init( rangeAxis );
        }

        PlotOrientation orientation = plot.getOrientation();

        // 3D-Gitter berücksichtigen ( normal: dataArea )
        // (keine Korrektur für Startpunkt 3D bei rangeAxis.isInverted() nötig)
        Rectangle2D adjusted = new Rectangle2D.Double( dataArea.getX(), dataArea.getY() + getYOffset(), dataArea.getWidth() - getXOffset(), dataArea.getHeight() - getYOffset() );

        // plot non-null values...
        Number dataValue = dataset.getValue( row, column );
        if( dataValue == null ) {
            dataValue = new Double( 0 ); // null-Value shown as 0 for CC.
        }

        double value = dataValue.doubleValue();

        /*
         * // kumulative Werte für minY/maxY-Betrachtung double kumulVal0 = 0; double kumulVal1 = value; for ( int i = 0; i <= getRowCount() - 1; i++ ) { dataValue = dataset.getValue(i, column); if
         * (dataValue == null) { dataValue = new Double(0); } kumulVal0 += dataValue.doubleValue(); } kumulVal1 += kumulVal0; // kumulativer Wert für akt. row //System.out.println(" \nrow: "+row+"
         * column: "+column+" kumulVal0: "+kumulVal0+" value: "+value+" kumulVal1: "+kumulVal1+" "+ minY+" "+maxY); // wieder streichen
         */

        // System.out.println(" row: "+row+" column: "+column+" value: "+value+" "+ minY+" "+maxY);
        double total = 0.0; // only needed if calculating percentages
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
        double xx1 = domainAxis.getCategoryMiddle( column, getColumnCount(), adjusted, plot.getDomainAxisEdge() );

        double previousHeightx1 = StackedAreaRenderer2D.getPreviousHeight( dataset, row, column, visibleSeriesArray, this.renderAsPercentages );
        double y1 = value + previousHeightx1;
        RectangleEdge location = plot.getRangeAxisEdge();
        double yy1 = rangeAxis.valueToJava2D( y1, adjusted, location );

        // Abschneiden
        minYHeight = rangeAxis.valueToJava2D( minY, adjusted, location );
        maxYHeight = rangeAxis.valueToJava2D( maxY, adjusted, location );

        Paint itemPaint = getItemPaint( row, column );
        g2.setPaint( itemPaint );
        g2.setStroke( getItemStroke( row, column ) );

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
                        drawItemLabel( g2, plot.getOrientation(), dataset, row, column, yy1, xx1, (value < 0.0) ); // nicht y1
                    }
                }
                isInit = false; // evtl. nur ein Wert
            }
        } else {
            Number previousValue = dataset.getValue( row, column - 1 );
            if( previousValue == null ) {
                previousValue = new Double( 0 ); // null-Value shown as 0 for CC.
            }
            if( previousValue != null ) {

                double xx0 = domainAxis.getCategoryMiddle( column - 1, getColumnCount(), adjusted, plot.getDomainAxisEdge() );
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
                double previousHeightx0 = StackedAreaRenderer2D.getPreviousHeight( dataset, row, column - 1, visibleSeriesArray, this.renderAsPercentages );

                // Now stack the current y values on top of the previous values.
                /*
                 * // Test; seagate zeichnet "+" nach "+" // mehrere "+-"-Werte hintereinder ? if ( y0 >= 0 && previousHeightx0 < 0 ) { } else {
                 */
                y0 += previousHeightx0;
                // }
                // Now translate the previous heights
                double previousHeightxx0 = rangeAxis.valueToJava2D( previousHeightx0, adjusted, location );

                double previousHeightxx1 = rangeAxis.valueToJava2D( previousHeightx1, adjusted, location );

                // Now translate the current y values.
                double yy0 = rangeAxis.valueToJava2D( y0, adjusted, location );

                // draw the side... NUR für letzten Wert ! Seitenfläche
                if( pass == 0 ) {
                    // current item label...
                    double xx0V3 = xx0 + getXOffset();
                    double yy0V3 = yy0 - getYOffset();
                    double xx1V3 = xx1 + getXOffset();
                    double yy1V3 = yy1 - getYOffset(); // -> Abschluß rechts

                    double xx0H3 = xx0 - getYOffset();
                    double yy0H3 = yy0 + getXOffset();
                    double xx1H3 = xx1 - getYOffset();
                    double yy1H3 = yy1 + getXOffset();

                    boolean drawSide = true; // Seitenfläche zeichnen
                    if( (row == getRowCount() - 1) && (getRowCount() > 1) ) {
                        double value_1 = 0;
                        if( dataset.getValue( row - 1, column ) != null ) {
                            value_1 = dataset.getValue( row - 1, column ).doubleValue();
                        }
                        if( orientation == PlotOrientation.VERTICAL ) {
                            drawSide = (Math.abs( y0 ) >= Math.abs( previousHeightx0 ));

                            /*
                             * if ( (value_1 < 0 && value >= 0) || (value_1 >= 0 && value < 0) ) { drawSide = false; }
                             */
                        } else { // HORIZONTAL hat andere Reihenfolge: fallend
                            //                                  1. nur positive Werte
                            if( (value_1 < 0 && value >= 0 && ((value_1 + value) < 0) && !renderAsPercentages) || (value_1 >= 0 && value < 0) ) { // gesperrt: sonst fehlt obere Seiten-Fläche
                                drawSide = false;
                            }
                        }
                    }
                    // nicht vollständig !
                    if( (row == getRowCount() - 1) && (row > 0) && (orientation == PlotOrientation.VERTICAL) ) {
                        double value1 = 0;
                        if( dataset.getValue( row - 1, column ) != null ) {
                            value1 = dataset.getValue( row - 1, column ).doubleValue();
                        }
                        if( drawSide && (value1 > 0 && value <= 0) ) {
                            drawSide = false;
                        }
                        if( !drawSide && !rangeAxis.isInverted() ) {
                            if( y0 >= previousHeightx0 ) {
                                drawSide = true;
                                // System.out.println("\t column: "+column+" value: "+value+" previousValueRow-1: "+value_1);
                            }
                        }
                        if( !drawSide && rangeAxis.isInverted() ) {
                            if( dataset instanceof InetCategoryDataset ) {
                                if( ((InetCategoryDataset)dataset).getInvertedColumns() ) {
                                    if( y0 >= previousHeightx1 ) {
                                        drawSide = true;
                                        // System.out.println("\t column: "+column+" value: "+value+" previousValueRow-1: "+value_1);
                                    }
                                }
                            }
                        }
                    }

                    // System.out.println( rangeAxis.isInverted() + " TEST AAAA column: " + column + " row: " + row + " value: " + value + " previousValue: " + previousValue );

                    // SEITENFlächeN
                    // -------------

                    GeneralPath ps = new GeneralPath();
                    // Seitenfläche NUR für letzten Wert !
                    if( (row == getRowCount() - 1) && drawSide ) { // Vereinfachung für "+-"

                        if( orientation == PlotOrientation.HORIZONTAL ) {
                            ps.moveTo( (float)yy0, (float)xx0 );
                            ps.lineTo( (float)yy1, (float)xx1 );
                            ps.lineTo( (float)yy1H3, (float)xx1H3 );
                            ps.lineTo( (float)yy0H3, (float)xx0H3 );
                            ps.closePath();

                            currentPath = ps;

                            // Originalfläche für Schnitt -> äußere Punkte
                            clipPath = new GeneralPath();
                            clipPath.moveTo( (float)yy0, (float)xx0 );
                            clipPath.lineTo( (float)yy1, (float)xx1 );
                            clipPath.lineTo( (float)previousHeightxx1, (float)xx1 );
                            clipPath.lineTo( (float)previousHeightxx0, (float)xx0 );
                            clipPath.closePath();

                            // Start-Punkt ist über maxY u. EndPunkt ist unter minY oder umgekehrt
                            boolean minmaxCut = false; // Vereinfachung: cut wird sonst unten wieder rückgüngig gemacht

                            // min/max gesetzt ?
                            if( y1 > maxY || y0 > maxY ) {
                                // System.out.println(" row: "+row+" column: "+column+" y0: "+y0+" value: "+value+" y1: "+y1+" minY: "+ minY+" "+maxY);
                                if( rangeAxis.isInverted() && y0 > 0 && y1 < 0 && y1 < minY ) {
                                    createAxis3DY0Area( 0, plot, rangeAxis, dataArea, adjusted );
                                } else {
                                    createAxis3DY0Area( maxY, plot, rangeAxis, dataArea, adjusted );
                                }
                                axis3D0.intersect( new Area( ps ) );
                                if( y1 > maxY && y0 > maxY && !rangeAxisIsInverted ) {
                                    axis3D0.reset();
                                }
                                if( !axis3D0.isEmpty() ) {
                                    if( y1 > maxY ) { // links unten nach oben Mitte
                                        ps = createAxis3DMinMaxCut( true, y0, y1, (float)yy0, (float)xx0, (float)yy0H3, (float)xx0H3, (float)xx1H3, rangeAxis.isInverted(), true, plot, rangeAxis, dataArea, adjusted );
                                    } else {
                                        ps = createAxis3DMinMaxCut( true, y0, y1, (float)yy1, (float)xx1, (float)yy1H3, (float)xx1H3, (float)xx0H3, rangeAxis.isInverted(), true, plot, rangeAxis, dataArea, adjusted );
                                    }
                                    minmaxCut = true;
                                } else { // beide außerhalb
                                    // System.out.println("\tisEmpty >>>>>>> row: "+row+" column: "+column+" y0: "+y0+" value: "+value+" y1: "+y1+" minY: "+ minY+" "+maxY);
                                    if( !rangeAxisIsInverted && (maxY > 0) ) {
                                        ps = new GeneralPath();
                                        ps.moveTo( (float)maxYHeight, (float)xx0 );
                                        ps.lineTo( (float)maxYHeight, (float)xx1 );
                                        ps.lineTo( (float)(maxYHeight + getXOffset()), (float)xx1H3 );
                                        ps.lineTo( (float)(maxYHeight + getXOffset()), (float)xx0H3 );
                                        ps.closePath();

                                        cutArea.append( ps, false ); // cutArea

                                        ps = new GeneralPath();
                                        ps.moveTo( (float)maxYHeight, (float)xx1 );
                                        ps.lineTo( (float)(maxYHeight + getXOffset()), (float)xx1H3 );
                                        ps.lineTo( (float)(maxYHeight + getXOffset()), (float)xx1 ); // prüfen
                                        ps.closePath();

                                        cleanupArea.append( ps, false ); // untere Ecke + cutArea

                                        ps = new GeneralPath();

                                        minmaxCut = true;
                                    }
                                }
                            }

                            // minY
                            if( !minmaxCut && y0 < 0 ) { // -> rechte Seite nur bis zu y==0
                                createAxis3DY0Area( 0, plot, rangeAxis, dataArea, adjusted );
                                axis3D0.intersect( new Area( ps ) );
                                ps = createAxis3DY0SideCut( (float)yy1, (float)xx1, (float)yy1H3, (float)xx1H3, rangeAxis.isInverted(), true );
                                minmaxCut = true;
                            }
                            if( !minmaxCut && !rangeAxisIsInverted && y0 > 0 && y1 < 0 && y1 < minY ) {
                                createAxis3DY0Area( minY, plot, rangeAxis, dataArea, adjusted );
                                axis3D0.intersect( new Area( ps ) );
                                ps = createAxis3DY0SideCut( (float)yy0, (float)xx0, (float)yy0H3, (float)xx0H3, rangeAxis.isInverted(), true );
                                minmaxCut = true;
                            }
                            if( !minmaxCut && rangeAxis.isInverted() && (y0 > y1 && y1 < 0) ) {
                                float xi0 = (float)yy1;
                                float yi0 = (float)xx1;
                                float xi0H3 = (float)yy1H3;
                                float yi0H3 = (float)xx1H3;
                                if( y1 < minY ) {
                                    createAxis3DY0Area( minY, plot, rangeAxis, dataArea, adjusted );
                                    axis3D0.intersect( new Area( clipPath ) ); // currentPath ist nur Seitenfläche
                                    boolean notEmpty = setminCutmaxCut( true, false, true ); // horiz, cutMax, inverted
                                    // checkPathIntersection nicht nötig: nehmen äußere Punkte
                                    if( notEmpty ) {
                                        xi0 = (float)minYHeight;
                                        yi0 = minCut;
                                        xi0H3 = (float)(minYHeight + getXOffset());
                                        yi0H3 = (float)(minCut - getYOffset());
                                    } // es gibt Rundungsfehler
                                }
                                createAxis3DY0Area( 0, plot, rangeAxis, dataArea, adjusted ); // linke Seite nur bis zu y==0
                                axis3D0.intersect( new Area( currentPath ) );
                                ps = createAxis3DY0SideCut( xi0, yi0, xi0H3, yi0H3, false, true );
                                if( y1 < minY ) {
                                    GeneralPath psd = new GeneralPath();
                                    psd.moveTo( xi0, yi0 );
                                    psd.lineTo( xi0H3, yi0H3 );
                                    psd.lineTo( xi0H3, (float)xx1H3 );
                                    psd.lineTo( xi0, (float)xx1 );
                                    psd.closePath();

                                    ps.append( psd, false ); // + Dach
                                }
                                minmaxCut = true;
                            }
                            if( !minmaxCut && rangeAxis.isInverted() && (y1 > y0 && y0 < 0) ) {
                                if( y0 < minY ) {
                                    createAxis3DY0Area( minY, plot, rangeAxis, dataArea, adjusted );
                                    axis3D0.intersect( new Area( clipPath ) );
                                    boolean notEmpty = setminCutmaxCut( true, false, true ); // horiz, cutMax, inverted
                                    if( notEmpty ) {// nur Dach
                                        GeneralPath psd = new GeneralPath();
                                        psd.moveTo( (float)minYHeight, maxCut );
                                        psd.lineTo( (float)(minYHeight + getXOffset()), (float)(maxCut - getYOffset()) );
                                        psd.lineTo( (float)(minYHeight + getXOffset()), (float)xx0H3 );
                                        psd.lineTo( (float)minYHeight, (float)xx0 );
                                        psd.closePath();

                                        // ps.append( psd, false ); // + Dach
                                        // vorher schon Seite bei "0" abgeschnitten

                                        /*
                                         * cutArea.append( psd, false ); // OFFEN prüfen psd = new GeneralPath(); psd.moveTo( (float) minYHeight, maxCut ); psd.lineTo((float) xx0V3, (float)
                                         * (maxYHeight - getYOffset())); psd.lineTo((float) xx0V3, (float) maxYHeight); psd.closePath(); cleanupArea.append( psd, false ); // Test cutArea
                                         */
                                    }
                                }
                            }
                        } else if( orientation == PlotOrientation.VERTICAL ) {
                            ps.moveTo( (float)xx0, (float)yy0 );
                            ps.lineTo( (float)xx1, (float)yy1 );
                            ps.lineTo( (float)xx1V3, (float)yy1V3 );
                            ps.lineTo( (float)xx0V3, (float)yy0V3 ); // zu kompliziert
                            ps.closePath();

                            currentPath = ps; // für +- Seitenfläche

                            // Originalfläche für Schnitt -> äußere Punkte
                            clipPath = new GeneralPath();
                            clipPath.moveTo( (float)xx0, (float)yy0 );
                            clipPath.lineTo( (float)xx1, (float)yy1 );
                            clipPath.lineTo( (float)xx1, (float)previousHeightxx1 );
                            clipPath.lineTo( (float)xx0, (float)previousHeightxx0 );
                            clipPath.closePath();

                            // System.out.println( "\n column: " + column + " row: " + row + " y0: " + y0 + " value: " + value + " y1: " + y1 + " minY: " + minY + " maxY: " + maxY );

                            boolean minmaxCut = false; // Vereinfachung: cut wird sonst unten wieder rückgüngig gemacht

                            // min/max gesetzt ?
                            if( y1 > maxY || y0 > maxY ) {
                                // System.out.println("\t Seite verti column: "+column+" row: "+row+" y0: "+y0+" value: "+value+" y1: "+y1+" minY: "+ minY+" "+maxY);
                                createAxis3DY0Area( maxY, plot, rangeAxis, dataArea, adjusted );
                                if( !rangeAxisIsInverted ) {
                                    createAxis3DY0LeftArea( maxY, plot, rangeAxis, dataArea, adjusted ); // linksaußen: x senkrecht, nicht schräg
                                    axis3D0 = axis3D0Left; // Test: verk_94_Area_3D.rpt
                                }
                                axis3D0.intersect( new Area( clipPath ) );
                                // System.out.println("\t column: "+column+" y0 axis3D0: "+axis3D0.isEmpty());

                                /*
                                 * // funktioniert so nicht: s.u. else if( axis3D0.isEmpty() ) { // Vorder-Fläche zu schmal -> Seitenfläche nehmen: unsicher createAxis3DY0_Area( maxY, plot, rangeAxis,
                                 * dataArea, adjusted ); axis3D0.intersect( new Area( currentPath ) ); }
                                 */

                                if( y1 > maxY && y0 > maxY && !rangeAxisIsInverted ) {
                                    axis3D0.reset();
                                }
                                if( !axis3D0.isEmpty() ) {
                                    if( y1 > maxY && y0 < 0 && y0 < minY && rangeAxisIsInverted ) {
                                        if( maxY > 0 ) {
                                            if( minY > 0 ) {
                                                createAxis3DY0Area( minY, plot, rangeAxis, dataArea, adjusted );
                                            } else {
                                                createAxis3DY0Area( 0, plot, rangeAxis, dataArea, adjusted );
                                            }
                                            axis3D0.intersect( new Area( currentPath ) ); // bringt auch nichts
                                        }
                                    }
                                    if( y1 > maxY ) { // links unten nach oben Mitte
                                        float yE0 = (float)yy0;
                                        float yE0V3 = (float)yy0V3;
                                        if( yE0 < maxYHeight && !rangeAxisIsInverted ) { // auch y0 > maxY
                                            yE0 = (float)maxYHeight;
                                            yE0V3 = (float)(yE0 - getYOffset());
                                        }
                                        ps = createAxis3DMinMaxCut( true, y0, y1, (float)xx0, yE0, (float)xx0V3, yE0V3, (float)xx1V3, rangeAxis.isInverted(), false, plot, rangeAxis, dataArea, adjusted );
                                    } else { // rechts unten nach oben Mitte
                                        float yE1 = (float)yy1;
                                        float yE1V3 = (float)yy1V3;
                                        if( yE1 < maxYHeight && !rangeAxisIsInverted ) { // oben abgeschnitten
                                            yE1 = (float)maxYHeight;
                                            yE1V3 = (float)(yE1 - getYOffset()); // -> Abschluß rechts
                                        }
                                        ps = createAxis3DMinMaxCut( true, y0, y1, (float)xx1, yE1, (float)xx1V3, yE1V3, (float)xx0V3, rangeAxis.isInverted(), false, plot, rangeAxis, dataArea, adjusted );
                                    }
                                    minmaxCut = true;
                                } else { // beide außerhalb ?
                                    if( !rangeAxisIsInverted && (maxY > 0) ) { // Dach
                                        if( (y1 > maxY) && (y0 < maxY) ) { // hier: Vorder-Fläche war zu schmal für Schnitt
                                            createAxis3DY0Area( maxY, plot, rangeAxis, dataArea, adjusted );
                                            axis3D0.intersect( new Area( currentPath ) ); // Seitenfläche
                                            if( !axis3D0.isEmpty() ) {
                                                boolean notEmpty = setminCutmaxCut( false, true, rangeAxis.isInverted() ); // createAxis3DMinMax_Cut() funktioniert hier nicht richtig
                                                if( notEmpty ) {
                                                    ps = new GeneralPath(); // Dach
                                                    ps.moveTo( (float)xx1, (float)maxYHeight );
                                                    ps.lineTo( (float)xx1V3, (float)(maxYHeight - getYOffset()) );
                                                    ps.lineTo( maxCut, (float)(maxYHeight - getYOffset()) );
                                                    ps.lineTo( (float)(maxCut - getXOffset()), (float)maxYHeight );
                                                    ps.closePath();
                                                    // Seitenfläche nicht sichtbar (sonst unten extra)
                                                }
                                            }
                                        } else if( (y1 < maxY) && (y0 > maxY) ) { // fallend von links nach rechts
                                            createAxis3DY0Area( maxY, plot, rangeAxis, dataArea, adjusted );
                                            axis3D0.intersect( new Area( currentPath ) ); // Seitenfläche nehmen
                                            if( !axis3D0.isEmpty() ) {
                                                boolean notEmpty = setminCutmaxCut( false, true, rangeAxis.isInverted() );
                                                if( notEmpty ) {
                                                    ps = new GeneralPath();
                                                    // Dach
                                                    ps.moveTo( (float)xx0, (float)maxYHeight );
                                                    ps.lineTo( (float)xx0V3, (float)(maxYHeight - getYOffset()) );
                                                    ps.lineTo( maxCut, (float)(maxYHeight - getYOffset()) );
                                                    ps.lineTo( (float)(maxCut - getXOffset()), (float)maxYHeight );
                                                    ps.lineTo( (float)xx0, (float)maxYHeight );
                                                    // Seitenfläche rechts
                                                    ps.moveTo( maxCut, (float)(maxYHeight - getYOffset()) );
                                                    ps.lineTo( (float)(maxCut - getXOffset()), (float)maxYHeight );
                                                    ps.lineTo( (float)xx1, (float)yy1 );
                                                    ps.lineTo( (float)xx1V3, (float)yy1V3 );
                                                    ps.closePath();
                                                }
                                            }
                                        } else { // beide außerhalb
                                            ps = new GeneralPath();
                                            ps.moveTo( (float)xx0, (float)maxYHeight );
                                            ps.lineTo( (float)xx1, (float)maxYHeight );
                                            ps.lineTo( (float)xx1V3, (float)(maxYHeight - getYOffset()) );
                                            ps.lineTo( (float)xx0V3, (float)(maxYHeight - getYOffset()) );
                                            ps.closePath();
                                        }

                                        cutArea.append( ps, false ); // Dächer

                                        ps = new GeneralPath();
                                        ps.moveTo( (float)xx0, (float)maxYHeight );
                                        ps.lineTo( (float)xx0V3, (float)(maxYHeight - getYOffset()) );
                                        ps.lineTo( (float)xx0V3, (float)maxYHeight );
                                        ps.closePath();

                                        cleanupArea.append( ps, false ); // Lösch-Bereich

                                        ps = new GeneralPath(); // keine Seitenfläche

                                        minmaxCut = true;
                                    }
                                }
                            }
                            if( !minmaxCut && (y1 < minY || y0 < minY) ) {
                                // System.out.println(" Seite>>> row: "+row+" column: "+column+" y0: "+y0+" value: "+value+" y1: "+y1+" minY: "+ minY+" "+maxY);
                                createAxis3DY0Area( minY, plot, rangeAxis, dataArea, adjusted );
                                axis3D0.intersect( new Area( clipPath ) ); // mit Original-Fläche
                                if( axis3D0.isEmpty() ) {
                                    ps = new GeneralPath();
                                } else {
                                    if( y1 < minY ) { // links unten nach oben Mitte
                                        ps = createAxis3DMinMaxCut( false, y0, y1, (float)xx0, (float)yy0, (float)xx0V3, (float)yy0V3, (float)xx1V3, rangeAxis.isInverted(), false, plot, rangeAxis, dataArea, adjusted );
                                    } else { // rechts unten nach oben Mitte
                                        ps = createAxis3DMinMaxCut( false, y0, y1, (float)xx1, (float)yy1, (float)xx1V3, (float)yy1V3, (float)xx0V3, rangeAxis.isInverted(), false, plot, rangeAxis, dataArea, adjusted );
                                    }
                                    if( y0 < minY && y1 < minY ) { // nicht sichtbar
                                        ps = new GeneralPath();
                                    }
                                }
                                minmaxCut = true;
                            }
                            // Fälle prüfen minmaxCut = true;, zusammenfassen, ps wird verändert
                            if( !minmaxCut && (value < 0 && !rangeAxis.isInverted()) ) { // -> obere Seite nur bis zu y==0 ( y1 ist falsch bei "+-"
                                createAxis3DY0Area( 0, plot, rangeAxis, dataArea, adjusted );
                                axis3D0.intersect( new Area( currentPath ) );
                                if( axis3D0.isEmpty() ) {
                                    ps = new GeneralPath();
                                } else {
                                    ps = createAxis3DY0SideCut( (float)xx0, (float)yy0, (float)xx0V3, (float)yy0V3, rangeAxis.isInverted(), false );
                                }
                                minmaxCut = true;
                            }
                            if( !minmaxCut && (y0 > 0 && y1 < 0 && !rangeAxis.isInverted()) ) { // -> obere Seite nur bis zu y==0 ( von + nach - )
                                createAxis3DY0Area( 0, plot, rangeAxis, dataArea, adjusted );
                                axis3D0.intersect( new Area( ps ) );
                                ps = createAxis3DY0SideCut( (float)xx0, (float)yy0, (float)xx0V3, (float)yy0V3, rangeAxis.isInverted(), false );
                                minmaxCut = true;
                            }
                            if( !minmaxCut && (y0 < 0 && rangeAxis.isInverted()) ) { // -> obere Seite nur bis zu y==0
                                createAxis3DY0Area( 0, plot, rangeAxis, dataArea, adjusted );
                                axis3D0.intersect( new Area( currentPath ) );
                                if( axis3D0.isEmpty() ) {
                                    ps = new GeneralPath();
                                } else {
                                    ps = createAxis3DY0SideCut( (float)xx0, (float)yy0, (float)xx0V3, (float)yy0V3, rangeAxis.isInverted(), false );
                                }
                                minmaxCut = true;
                            }
                        }
                        // hier nur Seitenflächen
                        // Dächer in cutArea
                        painter.paintSide(g2, this, row, column, ps, itemPaint, location, Face.Top);
                    }
                    if( column == getColumnCount() - 1 && orientation == PlotOrientation.VERTICAL ) { // außen schließen
                        // Koordinaten Endpunkt
                        double lastHeightx1 = StackedAreaRenderer2D.getPreviousHeight( dataset, row, column, visibleSeriesArray, this.renderAsPercentages );
                        // MIN/MAX muß berücksichtigt werden !

                        boolean drawSideArea = true;
                        if( !rangeAxisIsInverted ) {
                            if( (lastHeightx1 > maxY) && (yy1 < maxYHeight) ) {
                                drawSideArea = false;
                            }
                        }
                        // weitere:

                        if( lastHeightx1 < minY ) {
                            lastHeightx1 = minY;
                        }
                        if( lastHeightx1 > maxY ) {
                            lastHeightx1 = maxY;
                        }
                        double yE2 = rangeAxis.valueToJava2D( lastHeightx1, adjusted, location );
                        double yE3 = yE2 - getYOffset();

                        float yE1 = (float)yy1;
                        float yE1V3 = (float)yy1V3;
                        if( yE1 < maxYHeight && !rangeAxisIsInverted ) { // oben abgeschnitten
                            yE1 = (float)maxYHeight;
                            yE1V3 = (float)(yE1 - getYOffset()); // -> Abschluß rechts
                        }
                        if( yE1 > maxYHeight && rangeAxisIsInverted ) { // unten abgeschnitten
                            yE1 = (float)maxYHeight;
                            yE1V3 = (float)(yE1 - getYOffset()); // -> Abschluß rechts
                        }
                        if( drawSideArea ) {
                            if( ((yy1 < minYHeight || yE2 < minYHeight) && !rangeAxis.isInverted()) || // +- prüfen: OFFEN
                                            ((yE1 <= maxYHeight || yE2 < maxYHeight) && rangeAxis.isInverted()) ) { // unten abschneiden ?
                                ps = new GeneralPath();
                                ps.moveTo( (float)xx1, yE1 );
                                ps.lineTo( (float)xx1, (float)yE2 );
                                ps.lineTo( (float)xx1V3, (float)yE3 );
                                ps.lineTo( (float)xx1V3, yE1V3 );
                                ps.closePath();
                                currentPath = ps; // für +-
                                clipPath = null;
                                if( ((yy1 > minYHeight || yE2 > minYHeight) && !rangeAxis.isInverted()) || ((yy1 < minYHeight || yE2 < minYHeight) && rangeAxis.isInverted()) ) { // unten abschneiden
                                    // ?
                                    createAxis3DY0Area( minY, plot, rangeAxis, dataArea, adjusted );
                                    axis3D0.intersect( new Area( ps ) );
                                    ps = createAxis3DMinMaxEnd( y0, y1, (float)xx1, (float)yy1, (float)yE2, rangeAxis.isInverted(), false );
                                }

                                if( ps != null ) {
                                    outsideArea.add( ps );
                                    outsideIndex.add( new Integer( row ) ); // column == getColumnCount() - 1
                                }
                                /*
                                 * if( itemPaint instanceof Color ) { g2.setPaint( ((Color)itemPaint).darker() ); } g2.setStroke( getItemStroke( row, column ) ); g2.fill( ps ); g2.setStroke(
                                 * getItemOutlineStroke( row, column ) ); g2.setPaint( getItemOutlinePaint( row, column ) ); g2.draw( ps );
                                 */
                            }
                        }
                        // obere Koordinatenfläche noch einmal löschen ? createAxis3DY0_Area nutzen !
                        // LÖSUNG soll von FreeChart kommen ?
                    }
                    if( column == 1 && // absteigend
                                    orientation == PlotOrientation.HORIZONTAL ) { // außen schließen
                        // Koordinaten Endpunkt
                        double lastHeightx1 = StackedAreaRenderer2D.getPreviousHeight( dataset, row, column - 1, visibleSeriesArray, this.renderAsPercentages );
                        // MIN/MAX muß berücksichtigt werden (xx0 u. xx0H3 schon oben korrigieren)
                        if( lastHeightx1 < minY ) {
                            lastHeightx1 = minY;
                        }
                        if( lastHeightx1 > maxY ) {
                            lastHeightx1 = maxY;
                        }
                        double xE2 = rangeAxis.valueToJava2D( lastHeightx1, adjusted, location );
                        double xE3 = xE2 + getXOffset();

                        ps = new GeneralPath();
                        if( orientation == PlotOrientation.HORIZONTAL ) { // FreeChart-Reihenfolge beachten
                            ps.moveTo( (float)yy0, (float)xx0 );
                            ps.lineTo( (float)xE2, (float)xx0 );
                            ps.lineTo( (float)xE3, (float)xx0H3 );
                            ps.lineTo( (float)yy0H3, (float)xx0H3 );
                            ps.closePath();
                        }

                        if( /* ( (yy0 > minYHeight || xE2 > minYHeight) && !rangeAxis.isInverted() ) || */
                                        ((yy0 < maxYHeight || xE2 < maxYHeight) && rangeAxis.isInverted()) ) { // unten abschneiden ?
                            if( yy0 < maxYHeight && xE2 >= maxYHeight ) {
                                ps = new GeneralPath();
                                ps.moveTo( (float)maxYHeight, (float)xx0 );
                                ps.lineTo( (float)xE2, (float)xx0 );
                                ps.lineTo( (float)xE3, (float)xx0H3 );
                                ps.lineTo( (float)(maxYHeight + getXOffset()), (float)xx0H3 );
                                ps.closePath();
                            }
                            // else ps = null;
                            // UNVOLLständig
                            // nach ps = createAxis3DMinMax_End() verschieben
                        }
                        if( yy0 > maxYHeight && !rangeAxis.isInverted() ) { // rechts abschneiden ?
                            ps = new GeneralPath();
                            ps.moveTo( (float)maxYHeight, (float)xx0 );
                            ps.lineTo( (float)xE2, (float)xx0 );
                            ps.lineTo( (float)xE3, (float)xx0H3 );
                            ps.lineTo( (float)(maxYHeight + getXOffset()), (float)xx0H3 );
                            ps.closePath();
                        } // nach ps = createAxis3DMinMax_End() verschieben

                        if( (y0 < minY && y1 < minY) || (y0 > maxY && y1 > maxY) ) {
                            ps = null;
                        }
                        if( maxY < 0 && minY < 0 ) { // prüfen
                            ps = null;
                        }

                        if( ps != null ) {
                            outsideArea.add( ps );
                            outsideIndex.add( new Integer( row ) ); // column == 1
                        }
                        /*
                         * if( ps != null ) { if( itemPaint instanceof Color ) { g2.setPaint( ((Color)itemPaint).darker() ); } g2.setStroke( getItemStroke( row, column ) ); g2.fill( ps );
                         * g2.setStroke( getItemOutlineStroke( row, column ) ); g2.setPaint( getItemOutlinePaint( row, column ) ); g2.draw( ps ); }
                         */
                    }
                }

                if( pass == 0 ) {

                    GeneralPath clip = new GeneralPath();
                    GeneralPath tr = new GeneralPath(); // Trennlinie

                    if( orientation == PlotOrientation.HORIZONTAL ) {
                        clip.moveTo( (float)yy0, (float)xx0 );
                        clip.lineTo( (float)yy1, (float)xx1 );
                        clip.lineTo( (float)previousHeightxx1, (float)xx1 );
                        clip.lineTo( (float)previousHeightxx0, (float)xx0 );
                        clip.closePath();

                        currentPath = clip; // Original für spätere Schnitte
                        clipPath = clip;
                        // horiz. Flächen werden durch Dächer überblendet

                        // min/max gesetzt ?
                        if( y0 > maxY && y1 > maxY ) { // schon vorher abgeschnitten; Dach ?
                            // return; // falsch leere Flächen
                            // System.out.println("\t %%%%%%%%%%%%%%%%%%%%%");
                        }
                        if( y0 < minY && y1 < minY ) { // schon vorher abgeschnitten
                            // return; // Beschriftung fällt so weg
                            // System.out.println("\t ");
                        }

                        // Trennlinie
                        trx0 = (float)previousHeightxx0;
                        try0 = (float)xx0;
                        trx1 = (float)previousHeightxx1;
                        try1 = (float)xx1;
                        // können durch minY/maxY abgeschnitten werden: wird überblendet

                        // vorhergehende Linie nehmen !!! wird sonst überschrieben
                        // (x,y) werden bei minY/maxY korrigiert
                        boolean drawTr = true;
                        if( rangeAxisIsInverted ) { // außerhalb ?
                            if( previousHeightxx0 <= maxYHeight && previousHeightxx1 <= maxYHeight ) {
                                drawTr = false;
                            }
                            if( previousHeightxx0 >= minYHeight && previousHeightxx1 >= minYHeight ) {
                                drawTr = false;
                            }
                        }
                        if( !rangeAxisIsInverted ) { // außerhalb ?
                            if( previousHeightxx0 >= maxYHeight && previousHeightxx1 >= maxYHeight ) {
                                drawTr = false;
                            }
                            if( previousHeightxx0 <= minYHeight && previousHeightxx1 <= minYHeight ) {
                                drawTr = false;
                            }
                        }
                        if( drawTr ) {
                            tr = new GeneralPath( new Line2D.Double( trx0, try0, trx1, try1 ) );
                        }

                        // unten
                        if( row == getRowCount() - 1 ) {
                            if( column == getColumnCount() - 1 ) { // Bearbeitung absteigend
                                trE = new GeneralPath();
                                float yye = (float)yy1;
                                if( !rangeAxisIsInverted ) {
                                    yye = yy1 < maxYHeight ? (float)yy1 : (float)maxYHeight;
                                }
                                float yya = (float)rangeAxis.valueToJava2D( 0.0, adjusted, location );
                                if( !rangeAxisIsInverted && (maxY < 0) ) {
                                    yya = (float)maxYHeight;
                                }
                                trE.append( new Line2D.Double( yye, (float)xx1, yya, xx1 ), false );
                            }
                            // obere Außenlinie extra
                            if( clip != null ) {
                                if( y1 > maxY || y0 > maxY ) { // abgeschnitten ?
                                    GeneralPath trC = null;
                                    // verwenden für clip berechnetes axis3D0
                                    if( y1 > maxY ) { // links unten nach oben Mitte
                                        trC = createAxis3DMinMaxLine( clip, y0, y1, (float)yy0, (float)xx0, (float)yy1, (float)xx1, (float)previousHeightxx0, (float)previousHeightxx1, rangeAxis.isInverted(), true, plot, rangeAxis, dataArea, adjusted );
                                    } else { // rechts unten nach oben Mitte
                                        trC = createAxis3DMinMaxLine( clip, y0, y1, (float)yy1, (float)xx1, (float)yy0, (float)xx0, (float)previousHeightxx0, (float)previousHeightxx1, rangeAxis.isInverted(), true, plot, rangeAxis, dataArea, adjusted );
                                    } // clip ist falsch
                                    if( !(y1 > 0 && y0 < 0) && !(y1 < 0 || y0 > 0) ) {
                                        trE.append( trC, false ); // Behandlung +- OFFEN
                                    }
                                } else if( y1 < minY || y0 < minY ) { // OFFEN evtl. zusammenfassen
                                    // trE.append( trC, false );
                                } else {
                                    trE.append( new Line2D.Double( yy0, xx0, yy1, xx1 ), false ); // prüfen
                                }
                            }
                        }
                    } else if( orientation == PlotOrientation.VERTICAL ) {

                        if( previousHeightxx0 >= minYHeight && previousHeightxx1 >= minYHeight && y0 <= minY && y1 <= minY ) {
                            if( (row == getRowCount() - 1) && (column == getColumnCount() - 1) ) {
                                drawSeparator = false;// zur Ausgabe
                            } else {
                                return; 
                            }
                        }
                        else {
                            clip.moveTo( (float)xx0, (float)yy0 );
                            clip.lineTo( (float)xx1, (float)yy1 );
                            clip.lineTo( (float)xx1, (float)previousHeightxx1 );
                            clip.lineTo( (float)xx0, (float)previousHeightxx0 );
                            clip.closePath();
    
                            currentPath = clip;
                            clipPath = clip;
    
                            // Flächen-Trennlinien
                            trx0 = (float)xx0;
                            try0 = (float)previousHeightxx0;
                            trx1 = (float)xx1;
                            try1 = (float)previousHeightxx1;
    
                            // zentral nach oben vor horiz
                            if( y0 > maxY && y1 > maxY ) { // wird nicht dargestellt
                                if( rangeAxisIsInverted ) {
                                    if( previousHeightxx0 > maxYHeight && previousHeightxx1 > maxYHeight ) {
                                        if( column < getColumnCount() - 1 ) { // schlechte Steuerung
                                            return;
                                        }
                                    }
                                } else {
                                    if( previousHeightxx0 < maxYHeight && previousHeightxx1 < maxYHeight && !rangeAxisIsInverted ) {
                                        if( row == getRowCount() - 1 ) { // Außenlinie ?
                                            if( trE == null ) {
                                                trE = new GeneralPath();
                                            }
                                            if( !(y0 > minY && y1 > minY) ) {
                                                trE.append( new Line2D.Double( xx0, maxYHeight, xx1, maxYHeight ), false );
                                            }
                                        }
                                        if( column < getColumnCount() - 1 ) { // schlechte Steuerung
                                            return;
                                        }
                                    }
                                }
                            }
                            if( y0 < minY && y1 < minY ) { // wird nicht dargestellt
                                if( rangeAxisIsInverted ) {
                                    if( previousHeightxx0 < minYHeight && previousHeightxx1 < minYHeight ) {
                                        if( column < getColumnCount() - 1 ) {
                                            return;
                                        }
                                    }
                                } else {
                                    if( previousHeightxx0 > minYHeight && previousHeightxx1 > minYHeight ) {
                                        if( column < getColumnCount() - 1 ) {
                                            return;
                                        }
                                    }
                                }
                            }
    
                            // Trennlie vorhergehende Linie nehmen !!!
                            boolean drawTr = true;
                            if( !rangeAxisIsInverted ) { // außerhalb ?
                                if( previousHeightxx0 <= maxYHeight && previousHeightxx1 <= maxYHeight ) {
                                    drawTr = false;
                                }
                            }
                            if( drawTr ) {
                                tr = new GeneralPath( new Line2D.Double( trx0, try0, trx1, try1 ) );
                            }
    
                            if( row == getRowCount() - 1 ) {
                                // links
                                if( column == 1 ) {
                                    trE = new GeneralPath();
                                    float yye = yy0 > maxYHeight ? (float)yy0 : (float)maxYHeight;
                                    if( rangeAxisIsInverted ) {
                                        yye = yy0 < maxYHeight ? (float)yy0 : (float)maxYHeight;
                                    }
                                    float yya = (float)rangeAxis.valueToJava2D( 0.0, adjusted, location );
                                    if( !rangeAxisIsInverted && (maxY < 0) ) {
                                        yya = (float)maxYHeight;
                                    }
                                    trE.append( new Line2D.Double( xx0, yya, xx0, yye ), false );
                                }
                                // System.out.println( "\n3333333333 "+clip );
                                // obere Außenlinie extra
                                if( clip != null ) {
                                    GeneralPath clipA = new GeneralPath(); // clip evtl. verändert
                                    clipA.moveTo( (float)xx0, (float)yy0 );
                                    clipA.lineTo( (float)xx1, (float)yy1 );
                                    clipA.lineTo( (float)xx1, (float)previousHeightxx1 );
                                    clipA.lineTo( (float)xx0, (float)previousHeightxx0 );
                                    clipA.closePath();
                                    // clipPath nehmen (erst später eingeführt)
                                    if( y1 > maxY || y0 > maxY ) { // abgeschnitten ?
                                        createAxis3DY0Area( maxY, plot, rangeAxis, dataArea, adjusted );
                                        axis3D0.intersect( new Area( clipA ) );
                                        if( y0 > maxY && y1 > maxY && !rangeAxisIsInverted ) {
                                            axis3D0.reset();
                                        }
                                        GeneralPath trC = null;
                                        if( !axis3D0.isEmpty() ) { // verwenden für clip berechnetes axis3D0
                                            if( y1 > maxY ) { // links unten nach oben Mitte
                                                trC = createAxis3DMinMaxLine( clipA, y0, y1, (float)xx0, (float)yy0, (float)xx1, (float)yy1, previousHeightxx0 > maxYHeight ? (float)previousHeightxx0 : (float)maxYHeight, previousHeightxx1 < maxYHeight ? (float)previousHeightxx1 : (float)maxYHeight, rangeAxis.isInverted(), false, plot, rangeAxis, dataArea, adjusted );
                                            } else { // rechts unten nach oben Mitte
                                                trC = createAxis3DMinMaxLine( clipA, y0, y1, (float)xx1, (float)yy1, (float)xx0, (float)yy0, previousHeightxx0 > maxYHeight ? (float)previousHeightxx0 : (float)maxYHeight, previousHeightxx1 < maxYHeight ? (float)previousHeightxx1 : (float)maxYHeight, rangeAxis.isInverted(), false, plot, rangeAxis, dataArea, adjusted );
                                            }
                                        } else {
                                            trC = new GeneralPath();
                                            trC.append( new Line2D.Double( (float)xx0, (float)maxYHeight, (float)xx1, (float)maxYHeight ), false );
                                            if( y0 > minY && y1 > minY && !rangeAxisIsInverted ) {
                                                trC.reset();
                                            }
                                        }
                                        if( !rangeAxisIsInverted && !trC.getPathIterator( null ).isDone() ) { // TEST mit cutArea
                                            trC = new GeneralPath();
                                            trC.append( new Line2D.Double( xx0, yy0, xx1, yy1 ), false );
                                        } else {
                                            trE.append( trC, false ); // nicht vollständig
                                        }
                                    } else if( y1 < minY || y0 < minY ) { // OFFEN evtl. zusammenfassen
                                        // System.out.println( "\n3333333333333333333 nicht behandelt \n" );
                                        createAxis3DY0Area( minY, plot, rangeAxis, dataArea, adjusted );
                                        axis3D0.intersect( new Area( clipA ) );
                                        // trE.append( trC, false );
                                    } else {
                                        trE.append( new Line2D.Double( xx0, yy0, xx1, yy1 ), false );
                                    }
                                    // rechts
                                    if( column == getColumnCount() - 1 ) {
                                        float yye = yy1 > maxYHeight ? (float)yy1 : (float)maxYHeight;
                                        if( rangeAxisIsInverted ) {
                                            yye = yy1 < maxYHeight ? (float)yy1 : (float)maxYHeight;
                                        }
                                        trE.append( new Line2D.Double( xx1, yye, xx1, rangeAxis.valueToJava2D( 0.0, dataArea, location ) ), false );
                                    }
                                }
                            }
                        }
                    }
                    if( drawSeparator ) { // Behandlung, wenn verti. Werte == 0
                        // System.out.println( "\tfillArea >>>> col: "+column+" row "+row+" "+this.getRowCount()+" clip: "+clip);
                        if( clip != null ) {
                            fillArea[row].add( new Area( currentPath ) ); // unbearbeitet
                        }
                        separator[row].append( tr, false );
                    }
                    // zeichnen
                    // --------
                    // erst am Schluß Farbe (ODER: Ausgabe erst in pass==1)
                    // ( BEACHTEN: unterschiedliche Laufrichtung )
                    //System.out.println( (getRowCount() - 1) + " row: " + row + "  " + (getColumnCount() - 1) + " column: " + column );
                    if( (row == getRowCount() - 1 && column == getColumnCount() - 1 && orientation == PlotOrientation.VERTICAL) || (row == getRowCount() - 1 && column == 1 && orientation == PlotOrientation.HORIZONTAL) ) {
                        for( int i = 0; i < getRowCount(); i++ ) {
                            if( !rangeAxisIsInverted ) {
                                if( (i == 0) && (orientation == PlotOrientation.VERTICAL) ) { // links außen
                                    createAxis3DY0LeftArea( maxY, plot, rangeAxis, dataArea, adjusted );
                                    fillArea[0].subtract( axis3D0Left ); // Reste löschen
                                } else {
                                    createAxis3DY0Area( maxY, plot, rangeAxis, dataArea, adjusted );
                                    fillArea[i].subtract( axis3D0 ); // Reste löschen
                                }
                            }
                        }
                        painter.paintArea( g2, this, getRowCount(), column, fillArea, separator, location, isOutline(), false );
                        
                        // Schnittflächen überblenden
                        if( rangeAxisIsInverted ) { // bei cutArea
                            // hier trE ?
                            createAxis3DY0Area( minY, plot, rangeAxis, dataArea, adjusted );
                            g2.setPaint( getWallPaint() );
                            g2.fill( axis3D0 );
                        }
                        if( !rangeAxisIsInverted && !cutArea.getPathIterator( null ).isDone() ) {
                            // 1. Variante: Vereinfachung zuerst Streifen bei maxY löschen -> schlecht bei Druck
                            // 2. -"- : überstehende Bereiche löschen
                            if( plot.getBackgroundPaint() != null ) {
                                g2.setPaint( plot.getBackgroundPaint() );
                            } else {
                                g2.setPaint( Color.white );
                            }
                            // g2.fill( cleanupArea ); // nicht mehr nötig durch fillArea[i].subtract; DOCH: löscht überstehende Trennlinien

                            // Dächer
                            itemPaint = Color.lightGray;
                            int i = 0;
                            for( ; i < getColumnCount(); i++ ) {
                                itemPaint = getItemPaint( getRowCount() - 1, i );
                                if( itemPaint != null ) {
                                    break;
                                }
                            }
                            painter.paintSide( g2, this, getRowCount() - 1, i, cutArea, itemPaint, location, Face.Top );
                        }
                        // Abschluß außen
                        int coli = 1;
                        if( orientation == PlotOrientation.VERTICAL ) {
                            coli = getRowCount() - 1;
                        }
                        for( int i = 0; i < outsideIndex.size(); i++ ) {
                            int rowi = ((Integer)outsideIndex.get( i )).intValue();
                            GeneralPath ps = (GeneralPath)outsideArea.get( i ); // außen, letzte Seitenflächen

                            itemPaint = getItemPaint( rowi, coli );
                            painter.paintSide( g2, this, rowi, coli, ps, itemPaint, location, Face.Right );
                        }
                        // Außenlinie
                        g2.draw( trE );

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
                    isInit = false;
                }
            }
        }
    }

    // aus BarRenderer3D für 3D-Gitter ( in CategoryPlot zentral nur Steuerung über diese Methoden )

    /**
     * Draws the background for the plot.
     *
     * @param g2  the graphics device.
     * @param plot  the plot.
     * @param dataArea  the area inside the axes.
     */
    @Override
    public void drawBackground(Graphics2D g2, CategoryPlot plot,
                               Rectangle2D dataArea) {

        float x0 = (float) dataArea.getX();
        float x1 = x0 + (float) Math.abs(this.xOffset);
        float x3 = (float) dataArea.getMaxX();
        float x2 = x3 - (float) Math.abs(this.xOffset);

        float y0 = (float) dataArea.getMaxY();
        float y1 = y0 - (float) Math.abs(this.yOffset);
        float y3 = (float) dataArea.getMinY();
        float y2 = y3 + (float) Math.abs(this.yOffset);

        GeneralPath clip = new GeneralPath();
        clip.moveTo(x0, y0);
        clip.lineTo(x0, y2);
        clip.lineTo(x1, y3);
        clip.lineTo(x3, y3);
        clip.lineTo(x3, y1);
        clip.lineTo(x2, y0);
        clip.closePath();

        Composite originalComposite = g2.getComposite();
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER,
                plot.getBackgroundAlpha()));

        // fill background...
        Paint backgroundPaint = plot.getBackgroundPaint();
        if (backgroundPaint != null) {
            g2.setPaint(backgroundPaint);
            g2.fill(clip);
        }

        GeneralPath leftWall = new GeneralPath();
        leftWall.moveTo(x0, y0);
        leftWall.lineTo(x0, y2);
        leftWall.lineTo(x1, y3);
        leftWall.lineTo(x1, y1);
        leftWall.closePath();
        //MaxH
        Paint leftPaint = getLeftWallPaint();
        if (leftPaint == null) {
            leftPaint = getWallPaint(); 
        }
        g2.setPaint(leftPaint);
        g2.fill(leftWall);

        GeneralPath bottomWall = new GeneralPath();
        bottomWall.moveTo(x0, y0);
        bottomWall.lineTo(x1, y1);
        bottomWall.lineTo(x3, y1);
        bottomWall.lineTo(x2, y0);
        bottomWall.closePath();
        //MaxH
        Paint bottomPaint = getBottomWallPaint();
        if (bottomPaint == null) {
            bottomPaint = getWallPaint();
        }
        g2.setPaint(bottomPaint);
        g2.fill(bottomWall);

        // highlight the background corners...
        g2.setPaint(Color.lightGray);
        Line2D corner = new Line2D.Double(x0, y0, x1, y1);
        g2.draw(corner);
        corner.setLine(x1, y1, x1, y3);
        g2.draw(corner);
        corner.setLine(x1, y1, x3, y1);
        g2.draw(corner);

        // draw background image, if there is one...
        Image backgroundImage = plot.getBackgroundImage();
        if (backgroundImage != null) {
            Rectangle2D adjusted = new Rectangle2D.Double(dataArea.getX()
                    + getXOffset(), dataArea.getY(),
                    dataArea.getWidth() - getXOffset(),
                    dataArea.getHeight() - getYOffset());
            plot.drawBackgroundImage(g2, adjusted);
        }

        g2.setComposite(originalComposite);

    }

    /**
     * Draws a grid line against the domain axis.
     * @param g2 the graphics device
     * @param plot the plot
     * @param dataArea the area for plotting data (not yet adjusted for any 3D effect)
     * @param value the Java2D value at which the grid line should be drawn
     */
    @Override
    public void drawDomainGridline( Graphics2D g2, CategoryPlot plot, Rectangle2D dataArea, double value ) {

        Line2D line1 = null;
        Line2D line2 = null;
        PlotOrientation orientation = plot.getOrientation();
        if( orientation == PlotOrientation.HORIZONTAL ) {
            double y0 = value;
            double y1 = value - getYOffset();
            double x0 = dataArea.getMinX();
            double x1 = x0 + getXOffset();
            double x2 = dataArea.getMaxY();
            line1 = new Line2D.Double( x0, y0, x1, y1 );
            line2 = new Line2D.Double( x1, y1, x2, y1 );
        } else if( orientation == PlotOrientation.VERTICAL ) {
            double x0 = value;
            double x1 = value + getXOffset();
            double y0 = dataArea.getMaxY();
            double y1 = y0 - getYOffset();
            double y2 = dataArea.getMinY();
            line1 = new Line2D.Double( x0, y0, x1, y1 );
            line2 = new Line2D.Double( x1, y1, x1, y2 );
        }
        Paint paint = plot.getDomainGridlinePaint();
        Stroke stroke = plot.getDomainGridlineStroke();
        g2.setPaint( paint != null ? paint : Plot.DEFAULT_OUTLINE_PAINT );
        g2.setStroke( stroke != null ? stroke : Plot.DEFAULT_OUTLINE_STROKE );
        g2.draw( line1 );
        g2.draw( line2 );
    }

    /**
     * Draws the outline for the plot.
     * @param g2 the graphics device
     * @param plot the plot
     * @param dataArea the area inside the axes
     */
    @Override
    public void drawOutline( Graphics2D g2, CategoryPlot plot, Rectangle2D dataArea ) {

        float x0 = (float)dataArea.getX();
        float x1 = x0 + (float)Math.abs( this.xOffset );
        float x3 = (float)dataArea.getMaxX();
        float x2 = x3 - (float)Math.abs( this.xOffset );

        float y0 = (float)dataArea.getMaxY();
        float y1 = y0 - (float)Math.abs( this.yOffset );
        float y3 = (float)dataArea.getMinY();
        float y2 = y3 + (float)Math.abs( this.yOffset );

        GeneralPath clip = new GeneralPath();
        clip.moveTo( x0, y0 );
        clip.lineTo( x0, y2 );
        clip.lineTo( x1, y3 );
        clip.lineTo( x3, y3 );
        clip.lineTo( x3, y1 );
        clip.lineTo( x2, y0 );
        clip.closePath();

        // put an outline around the data area...
        Stroke outlineStroke = plot.getOutlineStroke();
        Paint outlinePaint = plot.getOutlinePaint();
        if( (outlineStroke != null) && (outlinePaint != null) ) {
            g2.setStroke( outlineStroke );
            g2.setPaint( outlinePaint );
            g2.draw( clip );
        }
    }

    /**
     * Draws a grid line against the range axis.
     * @param g2 the graphics device
     * @param plot the plot
     * @param axis the value axis
     * @param dataArea the area for plotting data (not yet adjusted for any 3D effect)
     * @param value the value at which the grid line should be drawn
     */
    @Override
    public void drawRangeGridline( Graphics2D g2, CategoryPlot plot, ValueAxis axis, Rectangle2D dataArea, double value ) {

        Range range = axis.getRange();

        if( !range.contains( value ) ) {
            return;
        }

        Rectangle2D adjusted = new Rectangle2D.Double( dataArea.getX(), dataArea.getY() + getYOffset(), dataArea.getWidth() - getXOffset(), dataArea.getHeight() - getYOffset() );

        Line2D line1 = null;
        Line2D line2 = null;
        PlotOrientation orientation = plot.getOrientation();
        if( orientation == PlotOrientation.HORIZONTAL ) {
            double x0 = axis.valueToJava2D( value, adjusted, plot.getRangeAxisEdge() );
            double x1 = x0 + getXOffset();
            double y0 = dataArea.getMaxY();
            double y1 = y0 - getYOffset();
            double y2 = dataArea.getMinY();
            line1 = new Line2D.Double( x0, y0, x1, y1 );
            line2 = new Line2D.Double( x1, y1, x1, y2 );
        } else if( orientation == PlotOrientation.VERTICAL ) {
            double y0 = axis.valueToJava2D( value, adjusted, plot.getRangeAxisEdge() );
            double y1 = y0 - getYOffset();
            double x0 = dataArea.getMinX();
            double x1 = x0 + getXOffset();
            double x2 = dataArea.getMaxX();
            line1 = new Line2D.Double( x0, y0, x1, y1 );
            line2 = new Line2D.Double( x1, y1, x2, y1 );
        }
        Paint paint = plot.getRangeGridlinePaint();
        Stroke stroke = plot.getRangeGridlineStroke();
        g2.setPaint( paint != null ? paint : Plot.DEFAULT_OUTLINE_PAINT );
        g2.setStroke( stroke != null ? stroke : Plot.DEFAULT_OUTLINE_STROKE );
        g2.draw( line1 );
        g2.draw( line2 );
    }    

    /**
     * Draws a line perpendicular to the range axis.
     *
     * @param g2  the graphics device.
     * @param plot  the plot.
     * @param axis  the value axis.
     * @param dataArea  the area for plotting data (not yet adjusted for any 3D
     *                  effect).
     * @param value  the value at which the grid line should be drawn.
     * @param paint  the paint.
     * @param stroke  the stroke.
     *
     * @see #drawRangeGridline
     *
     * @since 1.0.13
     */
    @Override
    public void drawRangeLine(Graphics2D g2, CategoryPlot plot, ValueAxis axis,
            Rectangle2D dataArea, double value, Paint paint, Stroke stroke) {

        Range range = axis.getRange();
        if (!range.contains(value)) {
            return;
        }

        Rectangle2D adjusted = new Rectangle2D.Double(dataArea.getX(),
                dataArea.getY() + getYOffset(), dataArea.getWidth()
                - getXOffset(), dataArea.getHeight() - getYOffset());

        Line2D line1 = null;
        Line2D line2 = null;
        PlotOrientation orientation = plot.getOrientation();
        if (orientation == PlotOrientation.HORIZONTAL) {
            double x0 = axis.valueToJava2D(value, adjusted,
                    plot.getRangeAxisEdge());
            double x1 = x0 + getXOffset();
            double y0 = dataArea.getMaxY();
            double y1 = y0 - getYOffset();
            double y2 = dataArea.getMinY();
            line1 = new Line2D.Double(x0, y0, x1, y1);
            line2 = new Line2D.Double(x1, y1, x1, y2);
        }
        else if (orientation == PlotOrientation.VERTICAL) {
            double y0 = axis.valueToJava2D(value, adjusted,
                    plot.getRangeAxisEdge());
            double y1 = y0 - getYOffset();
            double x0 = dataArea.getMinX();
            double x1 = x0 + getXOffset();
            double x2 = dataArea.getMaxX();
            line1 = new Line2D.Double(x0, y0, x1, y1);
            line2 = new Line2D.Double(x1, y1, x2, y1);
        }
        g2.setPaint(paint);
        g2.setStroke(stroke);
        g2.draw(line1);
        g2.draw(line2);
    }

    // für (+-)-Werte Seitenflächen auf Ebene_y=0 einpassen
    /**
     * Creates axis 3D side cut.
     * @param x0 the first x
     * @param y0 the first y
     * @param x03 the last x
     * @param y03 the last y
     * @param inverted is the inverted axis
     * @param horiz is the horizontal paint
     * @return the path
     */
    private GeneralPath createAxis3DY0SideCut( float x0, float y0, float x03, float y03, boolean inverted, boolean horiz ) {
        float[] x = new float[4];
        float[] y = new float[4];
        int i = 0;

        float[] theData = new float[6]; // Use this array to store segment coordinate data
        int theType; // store type of segment here

        java.awt.geom.PathIterator theIterator = axis3D0.getPathIterator( null );

        while( !theIterator.isDone() ) { // while not done
            theType = theIterator.currentSegment( theData ); // Get type of segment
            // System.out.println("theType: "+theType+" X: "+theData[0]+" Y: "+theData[1]);
            switch( theType ) {
                case PathIterator.SEG_MOVETO:
                    x[i] = theData[0];
                    y[i] = theData[1];
                    break;
                case PathIterator.SEG_LINETO:
                    x[i] = theData[0];
                    y[i] = theData[1];
                    break;
            }
            theIterator.next(); // Get the next segment
            i++;
            if( i == 4 ) { // auf Vollständigkeit prüfen
                break;
            }
        }

        GeneralPath p0 = new GeneralPath(); // Polygon rundet p0.moveTo(
        p0.moveTo( x03, y03 );
        p0.lineTo( x0, y0 );

        int maxy1 = 0;
        int maxy2 = 0;

        if( horiz ) { // extra; anderes Verfahren
            float minXC = x[0];
            float maxYC = y[0];
            for( i = 1; i < 4; i++ ) { // x links außen
                if( x[i] < minXC ) {
                    minXC = x[i];
                }
            }
            for( i = 0; i < 4; i++ ) { // y ganz unten
                if( (x[i] == minXC) && (y[i] > maxYC) ) {
                    maxYC = y[i];
                }
            }
            if( inverted ) {
                p0.lineTo( minXC, maxYC );
                p0.lineTo( (float)(minXC + getXOffset()), (float)(maxYC - getYOffset()) );
            } else {
                p0.lineTo( minXC, maxYC );
                p0.lineTo( (float)(minXC + getXOffset()), (float)(maxYC - getYOffset()) );
            }
        } else { // vertikal
            for( i = 1; i < 4; i++ ) {
                if( y[i] > y[maxy1] ) { // y unten
                    maxy1 = i;
                    // break; // ungönstiger Schnitt möglich
                }
            }
            for( i = 0; i < 4; i++ ) {
                if( i == maxy1 ) {
                    continue;
                }
                if( y[i] == y[maxy1] ) {
                    maxy2 = i;
                    break;
                }
            }
            if( x[maxy1] < x[maxy2] ) {
                if( inverted ) { // verti
                    p0.lineTo( x[maxy1], y[maxy1] );
                    p0.lineTo( (float)(x[maxy1] + getXOffset()), (float)(y[maxy1] - getYOffset()) );
                } else {
                    p0.lineTo( x[maxy1], y[maxy1] );
                    p0.lineTo( (float)(x[maxy1] + getXOffset()), (float)(y[maxy1] - getYOffset()) );
                }
            } else {
                if( inverted ) { // hori
                    p0.lineTo( (float)(x[maxy2] + getXOffset()), (float)(y[maxy2] + getYOffset()) );
                    p0.lineTo( x[maxy2], y[maxy2] );
                } else {
                    p0.lineTo( x[maxy2], y[maxy2] );
                    p0.lineTo( (float)(x[maxy2] + getXOffset()), (float)(y[maxy2] - getYOffset()) );
                }
            }
        }
        p0.closePath();
        return p0;
    }
     
    /**
     * Außen-Linie wenn bei min/max abgeschnitten wird. BEACHTEN: nimmt axis3D0 Fläche
     * @param clipA the path for intersection
     * @param value0 previous value
     * @param value1 current value + previous height
     * @param x0 the first x
     * @param y0 the first y
     * @param x1 the last x
     * @param y1 the last y
     * @param previousHeightxx0 the previous height at x0
     * @param previousHeightxx1 the previous height at x1
     * @param inverted is the inverted axis
     * @param horiz is the horizontal paint
     * @param plot the plot
     * @param rangeAxis the range axis
     * @param dataArea the data plot area
     * @param adjusted the 3D adjusted data plot area
     * @return the line path
     */
    private GeneralPath createAxis3DMinMaxLine( GeneralPath clipA, double value0, double value1, float x0, float y0,
                                                 float x1, float y1, float previousHeightxx0, float previousHeightxx1,
                                                 boolean inverted, boolean horiz, CategoryPlot plot,
                                                 ValueAxis rangeAxis, Rectangle2D dataArea, Rectangle2D adjusted ) { // für
        // 2.
        // Schnitt
        float[] x = new float[4];
        float[] y = new float[4];
        int i = 0;

        float[] theData = new float[6]; // Use this array to store segment coordinate data
        int theType; // store type of segment here

        java.awt.geom.PathIterator theIterator = axis3D0.getPathIterator( null );

        while( !theIterator.isDone() ) { // while not done
            theType = theIterator.currentSegment( theData ); // Get type of segment
            // System.out.println("theType: "+theType+" X: "+theData[0]+" Y: "+theData[1]);
            switch( theType ) {
                case PathIterator.SEG_MOVETO:
                    x[i] = theData[0];
                    y[i] = theData[1];
                    break;
                case PathIterator.SEG_LINETO:
                    x[i] = theData[0];
                    y[i] = theData[1];
                    break;
            }
            theIterator.next(); // Get the next segment
            i++;
            if( i == 4 ) { // auf Vollständigkeit prüfen
                break;
            }
        }

        GeneralPath trC = new GeneralPath();
        int maxy1 = 0;
        int maxy2 = 0;
        if( horiz ) { // extra; anderes Verfahren
            float minXC = x[0];
            float minYC = y[0];
            float maxYC = y[0];
            for( i = 1; i < 4; i++ ) { // rechts: x links innen
                if( x[i] < minXC ) {
                    minXC = x[i];
                }
            }
            for( i = 0; i < 4; i++ ) {
                if( (x[i] == minXC) && (y[i] < minYC) ) {
                    minYC = y[i];
                }
                if( (x[i] == minXC) && (y[i] > maxYC) ) { // y ganz unten
                    maxYC = y[i];
                }
            }
            if( value0 < value1 ) { // aufsteigend dazu noch + o. -
                trC.append( new Line2D.Double( x0, y0, minXC, minYC ), false );
                trC.append( new Line2D.Double( minXC, minYC, minXC, maxYC ), false );
            } else { // aufsteigend rückwärts y1 -> y0
                trC.append( new Line2D.Double( x0, y0, minXC, maxYC ), false );
                trC.append( new Line2D.Double( minXC, maxYC, minXC, minYC ), false );
            }
        } else { // verti
            for( i = 1; i < 4; i++ ) {
                if( y[i] > y[maxy1] ) { // y unten (vorn)
                    maxy1 = i;
                    break;
                }
            }
            for( i = 0; i < 4; i++ ) {
                if( i == maxy1 ) {
                    continue;
                }
                if( y[i] == y[maxy1] ) {
                    maxy2 = i;
                    if( x[maxy1] > x[maxy2] ) { // rechts außen
                        maxy2 = maxy1;
                    }
                    break;
                }
            }
            if( value0 < value1 ) { // aufsteigend dazu noch + o. -
                if( inverted ) {
                    if( value1 > maxY ) {
                        // trC.append( new Line2D.Double( x[maxy1], y[maxy1], x[maxy2], y[maxy2] ), false ); // nicht sichtbar
                        if( value0 < minY ) {
                            createAxis3DY0Area( minY, plot, rangeAxis, dataArea, adjusted );
                            axis3D0.intersect( new Area( clipA ) );
                            boolean notEmpty = setminCutmaxCut( horiz, false, inverted ); // Schnitt bei minY
                            if( notEmpty ) { // Dach
                                // (+-)-Schnitt kann unter Wendepunkt sein
                                boolean noIntersection = !checkPathIntersection( minY, false, value0, value1, x0, y0, x1, y1, previousHeightxx0 == -1 ? 0 : previousHeightxx0, previousHeightxx1, inverted, horiz, plot, rangeAxis, dataArea, adjusted );
                                // System.out.println( "\t>>>> noIntersection: "+noIntersection);
                                if( noIntersection ) {
                                    trC.append( new Line2D.Double( x[maxy2], y[maxy2], maxCut, minYHeight ), false );
                                } else {
                                    trC.append( new Line2D.Double( x[maxy1], y[maxy1], maxCut, minYHeight ), false );
                                }
                                trC.append( new Line2D.Double( maxCut, minYHeight, x0, minYHeight ), false );
                            }
                        } else {
                            trC.append( new Line2D.Double( x[maxy1], y[maxy1], x0, y0 ), false );
                        }
                    }
                } else {
                    if( value1 > maxY ) {

                    }
                    if( value1 > 0 && value0 < 0 ) {
                        // auf minY prüfen OFFEN
                        trC.append( new Line2D.Double( x0, y0, x[maxy1], y[maxy1] ), false );
                    } else {
                        // prüfen OFFEN
                        trC.append( new Line2D.Double( x0, y0, x[maxy2], y[maxy2] ), false );
                        trC.append( new Line2D.Double( x[maxy2], y[maxy2], x[maxy1], y[maxy1] ), false );
                    }
                }
            } else { // aufsteigend rückwärts y1 -> y0
                if( inverted ) {
                    if( value0 > maxY ) {
                        // trC.append( new Line2D.Double( x[maxy1], y[maxy1], x[maxy2], y[maxy2] ), false ); // nicht sichtbar
                        if( value1 < minY ) {
                            createAxis3DY0Area( minY, plot, rangeAxis, dataArea, adjusted );
                            axis3D0.intersect( new Area( clipA ) );
                            boolean notEmpty = setminCutmaxCut( horiz, false, inverted ); // Schnitt bei minY
                            if( notEmpty ) { // mit Dach
                                // (+-)-Schnitt kann unter Wendepunkt sein
                                boolean noIntersection = !checkPathIntersection( minY, false, value0, value1, x0, y0, x1, y1, previousHeightxx0 == -1 ? 0 : previousHeightxx0, previousHeightxx1, inverted, horiz, plot, rangeAxis, dataArea, adjusted );
                                // System.out.println( "\t>>>> noIntersection: "+noIntersection);
                                if( noIntersection ) {
                                    trC.append( new Line2D.Double( x[maxy1], y[maxy2], minCut, minYHeight ), false ); // außen links
                                } else {
                                    trC.append( new Line2D.Double( x[maxy2], y[maxy2], minCut, minYHeight ), false ); // innen
                                }
                                trC.append( new Line2D.Double( minCut, minYHeight, x0, minYHeight ), false ); // Dach
                            }
                        } else {
                            trC.append( new Line2D.Double( x[maxy2], y[maxy2], x0, y0 ), false );
                        }
                    }
                } else {
                    if( value0 > maxY ) {

                    }
                    trC.append( new Line2D.Double( x0, y0, x[maxy2], y[maxy2] ), false );
                    trC.append( new Line2D.Double( x[maxy2], y[maxy2], x[maxy1], y[maxy1] ), false );
                }
            }
        }
        return trC;
    }

    // 
    /**
     * wo verläuft der Schnitt ?
     * Wendepunkt bei +- in + oder -
     * auf welcher Linie liegen cutMin/cutMax ?
     * -> Reihenfolge der Path-Linien ( true entspricht der bisherigen Reihenfolge über dem Wendepunkt, d.h. verdreht )
     * @param pos Position für Schnitt-Fläche
     * @param cutMax Schnitt bei max-Grenze
     * @param value0 previous value
     * @param value1 current value + previous height
     * @param xx0 the first x
     * @param yy0 the first y
     * @param xx1 the last x
     * @param yy1 the last y
     * @param previousHeightxx0 the previous height at x0
     * @param previousHeightxx1 the previous height at x1
     * @param inverted is the inverted axis
     * @param horiz is the horizontal paint
     * @param plot the plot
     * @param rangeAxis the range axis
     * @param dataArea the data plot area
     * @param adjusted the 3D adjusted data plot area
     * @return is intersection
     */
    
    private boolean checkPathIntersection( double pos, boolean cutMax, double value0, double value1, float xx0,
                                           float yy0, float xx1, float yy1, float previousHeightxx0,
                                           float previousHeightxx1, boolean inverted, boolean horiz, CategoryPlot plot,
                                           ValueAxis rangeAxis, Rectangle2D dataArea, Rectangle2D adjusted ) { // für
        // Schnitt
        if( (value0 > 0 && value1 > 0) || (value0 < 0 && value1 < 0) ) {
            return false; // falsch, muß vorher abgefangen werden
        }

        GeneralPath clip = new GeneralPath(); // für Seiten-Flächen Fläche mit Wendepunkten nehmen
        clip.moveTo( xx0, yy0 );
        clip.lineTo( xx1, yy1 );
        clip.lineTo( xx1, previousHeightxx1 );
        clip.lineTo( xx0, previousHeightxx0 );
        clip.closePath();

        if( clipPath != null ) {
            clip = clipPath;
        }

        createAxis3DY0Area( pos, plot, rangeAxis, dataArea, adjusted );
        axis3D0.intersect( new Area( clip ) ); // currentPath ist nicht immer richtig
        boolean notEmpty = setminCutmaxCut( horiz, cutMax, inverted ); // Schnitt bei minY
        if( notEmpty ) {
            double yPos = rangeAxis.valueToJava2D( pos, adjusted, plot.getRangeAxisEdge() );
            double xPos = yPos; // horiz.
            if( horiz ) {
                if( cutMax ) {
                    if( value0 > 0 && value1 < 0 ) {
                        // Schnittpunkt/Wendepunkt ?
                        double minCutD1 = Line2D.ptLineDist( xx0, yy0, xx1, yy1, xPos, minCut );
                        if( minCutD1 == 0 ) {
                            return false;
                        }
                        double minCutD2 = Line2D.ptLineDist( xx0, yy0, previousHeightxx1, yy0, xPos, maxCut );
                        if( minCutD2 == 0 ) {
                            return false;
                        }
                        double minCutD3 = Line2D.ptLineDist( previousHeightxx1, yy0, previousHeightxx0, yy1, xPos, maxCut );
                        if( minCutD3 == 0 ) { // auf der Linie -> keine Änderung
                            return false;
                        }
                        // rechts vom Schnittpunkt
                        // -> andere Zeichenreihenfolge
                        double minCutD4 = Line2D.ptLineDist( xx0, yy0, xx1, yy1, xPos, minCut );
                        if( minCutD4 == 0 ) {
                            return true;
                        }
                        double minCutD5 = Line2D.ptLineDist( previousHeightxx1, yy0, previousHeightxx0, yy1, xPos, maxCut );
                        if( minCutD5 == 0 ) {
                            return true;
                        }
                        double minCutD6 = Line2D.ptLineDist( xx1, yy1, previousHeightxx0, yy1, xPos, minCut );
                        if( minCutD6 == 0 ) {
                            return true;
                        }
                        // die Schnitte sind ungenau (kein == 0)
                        if( Math.min( minCutD1, minCutD4 ) == minCutD1 ) { // kein Wendepunkt
                            return false;
                        } else if( Math.min( minCutD1, minCutD4 ) == minCutD4 ) { // rechts vom Wendepunkt
                            return true;
                        } else {
                            return true; // Wendepunkt
                        } // Abschätzung nicht vollständig
                    } else { // value0 < 0
                        // Schnittpunkt/Wendepunkt ?
                        double minCutD1 = Line2D.ptLineDist( xx0, yy0, xx1, yy1, xPos, maxCut );
                        if( minCutD1 == 0 ) {
                            return false;
                        }
                        double minCutD2 = Line2D.ptLineDist( xx0, yy0, previousHeightxx0, yy0, xPos, minCut );
                        if( minCutD2 == 0 ) {
                            return false;
                        }
                        double minCutD3 = Line2D.ptLineDist( previousHeightxx0, yy0, previousHeightxx1, yy1, xPos, minCut );
                        if( minCutD3 == 0 ) { // auf der Linie -> keine Änderung
                            return false;
                        }
                        // unter Schnittpunkt, d.h. auf anderer Linie ?
                        // -> andere Zeichenreihenfolge
                        double minCutD4 = Line2D.ptLineDist( xx0, yy0, xx1, yy1, xPos, minCut );
                        if( minCutD4 == 0 ) {
                            return true;
                        }
                        double minCutD5 = Line2D.ptLineDist( previousHeightxx1, yy1, previousHeightxx0, yy0, xPos, maxCut );
                        if( minCutD5 == 0 ) {
                            return true;
                        }
                        double minCutD6 = Line2D.ptLineDist( xx1, yy1, previousHeightxx1, yy1, xPos, maxCut );
                        if( minCutD6 == 0 ) {
                            return true;
                        }
                        // die Schnitte sind ungenau (kein == 0)
                        if( Math.min( minCutD1, minCutD4 ) == minCutD1 ) { // kein Wendepunkt
                            return false;
                        } else if( Math.min( minCutD1, minCutD4 ) == minCutD4 ) { // rechts vom Wendepunkt
                            return true;
                        } else {
                            return true; // Wendepunkt
                        } // Abschätzung nicht vollständig
                    }
                } else {
                    if( value0 > 0 && value1 < 0 ) {
                        // über Schnittpunkt/Wendepunkt
                        double minCutD1 = Line2D.ptLineDist( xx0, yy0, xx1, yy1, xPos, minCut );
                        if( minCutD1 == 0 ) {
                            return true;
                        }
                        double minCutD2 = Line2D.ptLineDist( xx1, yy1, previousHeightxx1, yy1, xPos, maxCut );
                        if( minCutD2 == 0 ) {
                            return true;
                        }
                        double minCutD3 = Line2D.ptLineDist( previousHeightxx1, yy1, previousHeightxx0, yy0, xPos, maxCut );
                        if( minCutD3 == 0 ) { // auf der Linie -> keine Änderung
                            return true;
                        }
                        // unter Schnittpunkt, d.h. auf anderer Linie ?
                        // -> andere Zeichenreihenfolge
                        double minCutD4 = Line2D.ptLineDist( xx0, yy0, xx1, yy1, xPos, maxCut );
                        if( minCutD4 == 0 ) {
                            return false;
                        }
                        double minCutD5 = Line2D.ptLineDist( previousHeightxx1, yy1, previousHeightxx0, yy0, xPos, minCut );
                        if( minCutD5 == 0 ) {
                            return false;
                        }
                        double minCutD6 = Line2D.ptLineDist( xx0, yy0, previousHeightxx0, yy0, xPos, minCut );
                        if( minCutD6 == 0 ) {
                            return false;
                        }
                        // die Schnitte sind ungenau (kein == 0)
                        if( Math.min( minCutD1, minCutD4 ) == minCutD1 ) { // über Wendepunkt
                            return true;
                        } else if( Math.min( minCutD1, minCutD4 ) == minCutD4 ) { // unter Wendepunkt
                            return false;
                        } else {
                            return true; // über Wendepunkt
                        } // Abschätzung nicht vollständig
                    } else { // value0 < 0
                        // über Schnittpunkt/Wendepunkt ?
                        double minCutD1 = Line2D.ptLineDist( xx0, yy0, xx1, yy1, xPos, minCut );
                        if( minCutD1 == 0 ) {
                            return false; // unter Schnittpunkt
                        }
                        double minCutD2 = Line2D.ptLineDist( xx0, yy0, previousHeightxx1, yy0, xPos, maxCut );
                        if( minCutD2 == 0 ) {
                            return false;
                        }
                        double minCutD3 = Line2D.ptLineDist( previousHeightxx1, yy0, previousHeightxx0, yy1, xPos, maxCut );
                        if( minCutD3 == 0 ) { // auf der Linie
                            return false;
                        }
                        // über Schnittpunkt (bisherige Zeichenreihenfolge)
                        double minCutD4 = Line2D.ptLineDist( xx0, yy0, xx1, yy1, xPos, maxCut );
                        if( minCutD4 == 0 ) {
                            return true;
                        }
                        double minCutD5 = Line2D.ptLineDist( previousHeightxx1, yy0, previousHeightxx0, yy1, xPos, minCut );
                        if( minCutD5 == 0 ) {
                            return true;
                        }
                        double minCutD6 = Line2D.ptLineDist( xx1, yy1, previousHeightxx0, yy1, xPos, minCut );
                        if( minCutD6 == 0 ) {
                            return true;
                        }
                        // die Schnitte sind ungenau (kein == 0)
                        if( Math.min( minCutD1, minCutD4 ) == minCutD1 ) { // unter Wendepunkt
                            return false;
                        } else if( Math.min( minCutD1, minCutD4 ) == minCutD4 ) { // über Wendepunkt
                            return true;
                        } else {
                            return true; // über Wendepunkt
                        } // Abschätzung nicht vollständig
                    }
                }
            } else { // verti.
                if( cutMax ) {
                    if( value0 > 0 && value1 < 0 ) {
                        // über Schnittpunkt/Wendepunkt
                        double minCutD1 = Line2D.ptLineDist( xx0, yy0, xx1, yy1, maxCut, yPos );
                        if( minCutD1 == 0 ) {
                            return true;
                        }
                        double minCutD2 = Line2D.ptLineDist( xx1, yy1, xx1, previousHeightxx0, minCut, yPos );
                        if( minCutD2 == 0 ) {
                            return true;
                        }
                        double minCutD3 = Line2D.ptLineDist( xx0, previousHeightxx1, xx1, previousHeightxx0, minCut, yPos );
                        if( minCutD3 == 0 ) { // auf der Linie -> keine Änderung
                            return true;
                        }
                        // unter Schnittpunkt, d.h. auf anderer Linie ?
                        // -> andere Zeichenreihenfolge
                        double minCutD4 = Line2D.ptLineDist( xx0, yy0, xx1, yy1, minCut, yPos );
                        if( minCutD4 == 0 ) {
                            return false;
                        }
                        double minCutD5 = Line2D.ptLineDist( xx0, previousHeightxx1, xx1, previousHeightxx0, maxCut, yPos );
                        if( minCutD5 == 0 ) {
                            return false;
                        }
                        double minCutD6 = Line2D.ptLineDist( xx0, yy0, xx0, previousHeightxx1, maxCut, yPos );
                        if( minCutD6 == 0 ) {
                            return false;
                        }
                        // die Schnitte sind ungenau (kein == 0)
                        if( Math.min( minCutD1, minCutD4 ) == minCutD1 ) { // über Wendepunkt
                            return true;
                        } else if( Math.min( minCutD1, minCutD4 ) == minCutD4 ) { // unter Wendepunkt
                            return false;
                        } else {
                            return true; // über Wendepunkt
                        } // Abschätzung nicht vollständig
                    } else { // value0 < 0
                        // über Schnittpunkt/Wendepunkt ?
                        double minCutD1 = Line2D.ptLineDist( xx0, yy0, xx1, yy1, maxCut, yPos );
                        if( inverted ) {
                            minCutD1 = Line2D.ptLineDist( xx0, yy0, xx1, yy1, minCut, yPos );
                        }
                        if( minCutD1 == 0 ) {
                            return false;
                        }
                        double minCutD2 = Line2D.ptLineDist( xx0, yy0, xx0, previousHeightxx0, minCut, yPos );
                        if( minCutD2 == 0 ) {
                            return false;
                        }
                        double minCutD3 = Line2D.ptLineDist( xx0, previousHeightxx0, xx1, previousHeightxx1, minCut, yPos );
                        if( minCutD3 == 0 ) { // auf der Linie -> keine Änderung
                            return false;
                        }
                        // unter Schnittpunkt, d.h. auf anderer Linie ?
                        // -> andere Zeichenreihenfolge
                        double minCutD4 = Line2D.ptLineDist( xx0, yy0, xx1, yy1, minCut, yPos );
                        if( inverted ) {
                            minCutD4 = Line2D.ptLineDist( xx0, yy0, xx1, yy1, maxCut, yPos );
                        }
                        if( minCutD4 == 0 ) {
                            return true;
                        }
                        double minCutD5 = Line2D.ptLineDist( xx0, previousHeightxx0, xx1, previousHeightxx1, maxCut, yPos );
                        if( minCutD5 == 0 ) {
                            return true;
                        }
                        double minCutD6 = Line2D.ptLineDist( xx1, yy1, xx1, previousHeightxx1, maxCut, yPos );
                        if( minCutD6 == 0 ) {
                            return true;
                        }
                        // die Schnitte sind ungenau (kein == 0)
                        if( Math.min( minCutD1, minCutD4 ) == minCutD1 ) { // über Wendepunkt
                            return false;
                        } else if( Math.min( minCutD1, minCutD4 ) == minCutD4 ) { // unter Wendepunkt
                            return true;
                        } else {
                            return true; // über Wendepunkt
                        } // Abschätzung nicht vollständig
                    }
                } else { // cutMin
                    if( value0 > 0 && value1 < 0 ) {
                        // über Schnittpunkt/Wendepunkt
                        double minCutD1 = Line2D.ptLineDist( xx0, yy0, xx1, yy1, minCut, yPos );
                        if( minCutD1 == 0 ) {
                            return true;
                        }
                        double minCutD2 = Line2D.ptLineDist( xx1, yy1, xx1, previousHeightxx0, maxCut, yPos );
                        if( minCutD2 == 0 ) {
                            return true;
                        }
                        double minCutD3 = Line2D.ptLineDist( xx0, previousHeightxx1, xx1, previousHeightxx0, maxCut, yPos );
                        if( minCutD3 == 0 ) { // auf der Linie -> keine Änderung
                            return true;
                        }
                        // unter Schnittpunkt, d.h. auf anderer Linie ?
                        // -> andere Zeichenreihenfolge
                        double minCutD4 = Line2D.ptLineDist( xx0, yy0, xx1, yy1, maxCut, yPos );
                        if( minCutD4 == 0 ) {
                            return false;
                        }
                        double minCutD5 = Line2D.ptLineDist( xx0, previousHeightxx1, xx1, previousHeightxx0, minCut, yPos );
                        if( minCutD5 == 0 ) {
                            return false;
                        }
                        double minCutD6 = Line2D.ptLineDist( xx0, yy0, xx0, previousHeightxx1, minCut, yPos );
                        if( minCutD6 == 0 ) {
                            return false;
                        }
                        // die Schnitte sind ungenau (kein == 0)
                        if( Math.min( minCutD1, minCutD4 ) == minCutD1 ) { // über Wendepunkt
                            return true;
                        } else if( Math.min( minCutD1, minCutD4 ) == minCutD4 ) { // unter Wendepunkt
                            return false;
                        } else {
                            return true; // über Wendepunkt
                        } // Abschätzung nicht vollständig
                    } else { // value0 < 0
                        // über Schnittpunkt/Wendepunkt ?
                        double minCutD1 = Line2D.ptLineDist( xx0, yy0, xx1, yy1, minCut, yPos );
                        if( minCutD1 == 0 ) {
                            return false;
                        }
                        double minCutD2 = Line2D.ptLineDist( xx1, yy1, xx1, previousHeightxx1, maxCut, yPos );
                        if( minCutD2 == 0 ) {
                            return false;
                        }
                        double minCutD3 = Line2D.ptLineDist( xx0, previousHeightxx0, xx1, previousHeightxx1, maxCut, yPos );
                        if( minCutD3 == 0 ) { // auf der Linie -> keine Änderung
                            return false;
                        }
                        // unter Schnittpunkt, d.h. auf anderer Linie ?
                        // -> andere Zeichenreihenfolge
                        double minCutD4 = Line2D.ptLineDist( xx0, yy0, xx1, yy1, maxCut, yPos );
                        if( minCutD4 == 0 ) {
                            return true;
                        }
                        double minCutD5 = Line2D.ptLineDist( xx0, previousHeightxx0, xx1, previousHeightxx1, minCut, yPos );
                        if( minCutD5 == 0 ) {
                            return true;
                        }
                        double minCutD6 = Line2D.ptLineDist( xx0, yy0, xx0, previousHeightxx0, minCut, yPos );
                        if( minCutD6 == 0 ) {
                            return true;
                        }
                        // die Schnitte sind ungenau (kein == 0)
                        if( Math.min( minCutD1, minCutD4 ) == minCutD1 ) { // über Wendepunkt
                            return false;
                        } else if( Math.min( minCutD1, minCutD4 ) == minCutD4 ) { // unter Wendepunkt
                            return true;
                        } else {
                            return true; // über Wendepunkt
                        } // Abschätzung nicht vollständig
                    }
                }
            }

        } else {
            return true;
        }
    }

    /**
     * letzte Seitenfläche nach unten
     * @param value0 previous value
     * @param value1 current value + previous height
     * @param x0 the first x
     * @param y0 the first y
     * @param y1 the last y
     * @param inverted is the inverted axis
     * @param horiz is the horizontal paint
     * @return end path
     */
    private GeneralPath createAxis3DMinMaxEnd( double value0, double value1, float x0, float y0, float y1,
                                                boolean inverted, boolean horiz ) {
        float[] x = new float[4];
        float[] y = new float[4];
        int i = 0;

        float[] theData = new float[6]; // Use this array to store segment coordinate data
        int theType; // store type of segment here

        java.awt.geom.PathIterator theIterator = axis3D0.getPathIterator( null );

        while( !theIterator.isDone() ) { // while not done
            theType = theIterator.currentSegment( theData ); // Get type of segment
            // System.out.println("theType: "+theType+" X: "+theData[0]+" Y: "+theData[1]);
            switch( theType ) {
                case PathIterator.SEG_MOVETO:
                    x[i] = theData[0];
                    y[i] = theData[1];
                    break;
                case PathIterator.SEG_LINETO:
                    x[i] = theData[0];
                    y[i] = theData[1];
                    break;
            }
            theIterator.next(); // Get the next segment
            i++;
            if( i == 4 ) { // auf Vollständigkeit prüfen
                break;
            }
        }

        GeneralPath p0 = new GeneralPath(); // Polygon rundet
        int maxy1 = 0; // dort abgeschnitten
        if( horiz ) { // extra; anderes Verfahren
            // OFFEN
        } else {
            for( i = 1; i < 4; i++ ) {
                if( (value0 < value1) && (y[i] > y[maxy1]) ) { // y unten
                    maxy1 = i;
                    break;
                }
                if( (value0 > value1) && (y[i] < y[maxy1]) ) { // y oben
                    maxy1 = i;
                    break;
                }
            }
            if( value0 < value1 ) { // aufsteigend dazu noch + o. - prüfen für alle
                p0.moveTo( x0, y0 );
                p0.moveTo( (float)(x0 + getXOffset()), (float)(y0 - getYOffset()) );
                p0.moveTo( (float)(x0 + getXOffset()), (float)(y[maxy1] - getYOffset()) );
                p0.lineTo( x0, y[maxy1] ); // links unten
                p0.closePath();
            } else {
                p0.moveTo( x0, y1 );
                p0.moveTo( (float)(x0 + getXOffset()), (float)(y1 - getYOffset()) );
                p0.moveTo( (float)(x0 + getXOffset()), (float)(y[maxy1] - getYOffset()) );
                p0.lineTo( x0, y[maxy1] ); // links unten
                p0.closePath();
            }
        }
        return p0;
    }

    /**
     * abgeschnittene Spitze
     * @param cutMax Schnitt bei max-Grenze
     * @param value0 previous value
     * @param value1 current value + previous height
     * @param x0 the first x
     * @param y0 the first y
     * @param x03 the first x + getXOffset()
     * @param y03 the first y + getYOffset()
     * @param x13 the last x + getXOffset() 
     * @param inverted is the inverted axis
     * @param horiz is the horizontal paint
     * @param plot the plot
     * @param rangeAxis the range axis
     * @param dataArea the data plot area
     * @param adjusted the 3D adjusted data plot area
     * @return the min or max path
     */
    private GeneralPath createAxis3DMinMaxCut( boolean cutMax, double value0, double value1, float x0, float y0,
                                                float x03, float y03, float x13, boolean inverted, boolean horiz,
                                                CategoryPlot plot, ValueAxis rangeAxis, Rectangle2D dataArea,
                                                Rectangle2D adjusted ) { 
        // für
        // 2.
        // Schnitt
        float[] x = new float[4];
        float[] y = new float[4];
        int i = 0;
        float[] theData = new float[6]; // Use this array to store segment coordinate data
        int theType; // store type of segment here

        java.awt.geom.PathIterator theIterator = axis3D0.getPathIterator( null );

        while( !theIterator.isDone() ) { // while not done
            theType = theIterator.currentSegment( theData ); // Get type of segment
            // System.out.println("theType: "+theType+" X: "+theData[0]+" Y: "+theData[1]);
            switch( theType ) {
                case PathIterator.SEG_MOVETO:
                    x[i] = theData[0];
                    y[i] = theData[1];
                    break;
                case PathIterator.SEG_LINETO:
                    x[i] = theData[0];
                    y[i] = theData[1];
                    break;
            }
            theIterator.next(); // Get the next segment
            i++;
            if( i == 4 ) { // auf Vollständigkeit prüfen
                break;
            }
        }

        GeneralPath p0 = new GeneralPath(); // Polygon rundet

        int maxy1 = 0;
        int maxy2 = 0;
        if( horiz ) { // extra; anderes Verfahren
            float minXC = x[0];
            float maxXC = x[0];
            float minYC = y[0];
            float maxYC = y[0];
            for( i = 1; i < 4; i++ ) { // rechts: x links innen
                if( x[i] < minXC ) {
                    minXC = x[i];
                }
                if( x[i] > maxXC ) {
                    maxXC = x[i];
                }
            }
            for( i = 0; i < 4; i++ ) {
                if( (x[i] == minXC) && (y[i] < minYC) ) {
                    minYC = y[i];
                }
                if( (x[i] == minXC) && (y[i] > maxYC) ) { // y ganz unten
                    maxYC = y[i];
                }
            }
            if( cutMax ) {
                if( value0 < value1 ) { // aufsteigend dazu noch + o. - prüfen für alle

                    // nicht in einem Stück zeichnen -> äußere Trennlinie fehlt
                    p0.moveTo( x0, y0 );
                    p0.lineTo( x03, y03 );
                    p0.lineTo( (float)(minXC + getXOffset()), minYC ); // oben rechts hinten
                    p0.lineTo( minXC, maxYC ); // oben links vorn
                    p0.closePath();

                    // abgeschnittene Seitenfläche (bei inverted nicht sichtbar)
                    if( !inverted ) {
                        if( value1 > 0 && value0 < 0 && value0 < minY ) {
                            if( minY > 0 ) {
                                createAxis3DY0Area( minY, plot, rangeAxis, dataArea, adjusted );
                            } else { // schneidet bei 0 -> Rest bis value1 nicht sichtbar
                                createAxis3DY0Area( 0, plot, rangeAxis, dataArea, adjusted );
                            }
                            axis3D0.intersect( new Area( p0 ) );
                            p0 = createAxis3DY0SideCut( minXC, maxYC, (float)(minXC + getXOffset()), minYC, rangeAxis.isInverted(), true );
                        }
                        GeneralPath ps = new GeneralPath();
                        if( maxY < 0 && minY < 0 ) {
                            p0 = new GeneralPath(); // nicht sichtbar

                            createAxis3DY0Area( maxY, plot, rangeAxis, dataArea, adjusted );
                            axis3D0.intersect( new Area( clipPath ) );
                            boolean notEmpty = setminCutmaxCut( horiz, true, inverted ); // Schnitt außen
                            if( notEmpty ) {
                                GeneralPath psd = new GeneralPath();
                                psd.moveTo( minXC, maxCut ); // unten links
                                psd.lineTo( (float)(minXC + getXOffset()), (float)(maxCut - getYOffset()) );
                                psd.lineTo( (float)(minXC + getXOffset()), maxCut + 3 ); // +3 < +getYOffset()
                                psd.closePath();
                                cleanupArea.append( psd, false ); // untere Ecke löschen + cutArea

                                ps.moveTo( minXC, maxCut );
                                ps.lineTo( (float)(minXC + getXOffset()), (float)(maxCut - getYOffset()) );
                                ps.lineTo( (float)(minXC + getXOffset()), y03 );
                                ps.lineTo( minXC, (float)(y03 + getYOffset()) );
                            }
                        } else {
                            GeneralPath psd = new GeneralPath();
                            psd.moveTo( minXC, (float)(x13 + getYOffset()) );
                            psd.lineTo( (float)(minXC + getXOffset()), x13 );
                            psd.lineTo( (float)(minXC + getXOffset()), (float)(x13 + getYOffset()) );
                            psd.closePath();
                            cleanupArea.append( psd, false ); // untere Ecke löschen + cutArea

                            ps.moveTo( minXC, maxYC );
                            ps.lineTo( (float)(minXC + getXOffset()), minYC ); // Trennlinie
                            ps.lineTo( (float)(minXC + getXOffset()), x13 );
                            ps.lineTo( minXC, (float)(x13 + getYOffset()) );
                        }
                        ps.closePath();

                        cutArea.append( ps, false ); // Dach

                        // p0.append( ps, false );
                    }
                    if( inverted && value1 > 0 && value0 < 0 && value0 < minY ) {
                        createAxis3DY0Area( minY, plot, rangeAxis, dataArea, adjusted );
                        axis3D0.intersect( new Area( clipPath ) );
                        boolean notEmpty = setminCutmaxCut( horiz, false, inverted ); // Schnitt bei minY
                        if( notEmpty ) { // Dach
                            if( minY > 0 ) {
                                createAxis3DY0Area( minY, plot, rangeAxis, dataArea, adjusted );
                            } else { // schneidet bei 0 -> Rest bis value1 nicht sichtbar
                                createAxis3DY0Area( 0, plot, rangeAxis, dataArea, adjusted );
                            }
                            axis3D0.intersect( new Area( p0 ) );
                            GeneralPath gp = createAxis3DY0SideCut( minXC, maxYC, (float)(minXC + getXOffset()), minYC, rangeAxis.isInverted(), true );

                            GeneralPath ps = new GeneralPath();
                            ps.moveTo( (float)minYHeight, y0 );
                            ps.lineTo( (float)(minYHeight + getXOffset()), (float)(y0 - getYOffset()) ); // unten rechts außen
                            ps.lineTo( (float)(minYHeight + getXOffset()), (float)(maxCut - getYOffset()) );
                            ps.lineTo( (float)minYHeight, maxCut );
                            ps.closePath();

                            p0 = gp;
                            p0.append( ps, false );
                        }
                    }
                } else {
                    p0.moveTo( x0, y0 );
                    p0.lineTo( x03, y03 );
                    p0.lineTo( minXC, minYC );
                    p0.lineTo( minXC, maxYC );
                    p0.closePath();
                    if( !inverted && value0 > 0 && value1 < 0 && value1 < minY ) {
                        createAxis3DY0Area( minY, plot, rangeAxis, dataArea, adjusted );
                        axis3D0.intersect( new Area( currentPath ) );
                        boolean notEmpty = setminCutmaxCut( horiz, false, inverted ); // Schnitt bei minY
                        if( notEmpty ) {
                            p0 = new GeneralPath();
                            p0.moveTo( (float)minYHeight, maxCut ); // kann durch Wendepunkte verdeckt sein
                            p0.lineTo( (float)(minYHeight + getXOffset()), (float)(maxCut - getYOffset()) );
                            p0.lineTo( minXC, minYC );
                            p0.lineTo( minXC, maxYC );
                            p0.closePath();
                        }
                    }
                    // abgeschnittene Seitenfläche (bei inverted nicht sichtbar)
                    if( !inverted ) {
                        GeneralPath ps = new GeneralPath();
                        if( maxY < 0 && minY < 0 ) {
                            createAxis3DY0Area( minY, plot, rangeAxis, dataArea, adjusted );
                            axis3D0.intersect( new Area( currentPath ) );
                            boolean notEmpty = setminCutmaxCut( horiz, false, inverted ); // Schnitt bei minY
                            GeneralPath p0C = new GeneralPath();
                            if( notEmpty ) {
                                p0C.moveTo( (float)minYHeight, maxCut );
                                p0C.lineTo( (float)(minYHeight + getXOffset()), (float)(maxCut - getYOffset()) );
                            }
                            createAxis3DY0Area( maxY, plot, rangeAxis, dataArea, adjusted );
                            axis3D0.intersect( new Area( clipPath ) );
                            notEmpty = setminCutmaxCut( horiz, true, inverted ); // Schnitt rechts außen
                            if( notEmpty ) {
                                p0C.lineTo( maxXC, (float)(minCut - getYOffset()) );
                                p0C.lineTo( minXC, minCut );
                                p0C.closePath();

                                p0 = p0C; // Seitenfläche oben

                                GeneralPath psd = new GeneralPath();
                                psd.moveTo( minXC, (float)(y03 + getYOffset()) ); // unten links
                                psd.lineTo( (float)(minXC + getXOffset()), y03 );
                                psd.lineTo( (float)(minXC + getXOffset()), (float)(y03 + getYOffset()) );
                                psd.closePath();
                                cleanupArea.append( psd, false ); // untere Ecke löschen + cutArea

                                ps.moveTo( minXC, minCut );
                                ps.lineTo( (float)(minXC + getXOffset()), (float)(minCut - getYOffset()) ); // oben rechts außen
                                ps.lineTo( (float)(minXC + getXOffset()), y03 );
                                ps.lineTo( minXC, (float)(y03 + getYOffset()) );
                            }
                        } else {
                            GeneralPath psd = new GeneralPath();
                            psd.moveTo( minXC, maxYC );
                            psd.lineTo( (float)(minXC + getXOffset()), (maxYC + 3) ); // rechts außen +3 < getYOffset() löscht nach unten
                            psd.lineTo( (float)(minXC + getXOffset()), (float)(maxYC - getYOffset()) ); // unten links
                            psd.closePath();
                            cleanupArea.append( psd, false ); // untere Ecke löschen + cutArea

                            ps.moveTo( minXC, maxYC ); // links unten vorn
                            ps.lineTo( minXC, (float)(x13 + getYOffset()) ); // senkrecht nach oben
                            ps.lineTo( (float)(minXC + getXOffset()), x13 ); // oben hinten rechts außen -> Mitte
                            ps.lineTo( (float)(minXC + getXOffset()), (float)(maxYC - getYOffset()) ); // unten rechts außen
                        }
                        ps.closePath();

                        // p0.append( ps, false ); // alt

                        cutArea.append( ps, false ); // Dach
                    }
                    if( inverted && value0 > 0 && value1 < 0 && value1 < minY ) {
                        createAxis3DY0Area( minY, plot, rangeAxis, dataArea, adjusted );
                        axis3D0.intersect( new Area( clipPath ) );
                        boolean notEmpty = setminCutmaxCut( horiz, false, inverted ); // Schnitt bei minY
                        if( notEmpty ) {
                            p0 = new GeneralPath(); // obere Seitenfläche abschneiden
                            p0.moveTo( (float)minYHeight, minCut );
                            p0.lineTo( (float)(minYHeight + getXOffset()), (float)(minCut - getYOffset()) );
                            p0.lineTo( maxXC, (float)(maxYC - getYOffset()) ); // Ebene 0
                            p0.lineTo( minXC, maxYC ); // keine Wendepunkt-Betrachtung: kann verdeckt sein
                            p0.closePath();

                            GeneralPath ps = new GeneralPath(); // Dach
                            ps.moveTo( (float)minYHeight, y0 );
                            ps.lineTo( (float)(minYHeight + getXOffset()), (float)(y0 - getYOffset()) ); // unten rechts außen
                            ps.lineTo( (float)(minYHeight + getXOffset()), (float)(minCut - getYOffset()) );
                            ps.lineTo( (float)minYHeight, minCut );
                            ps.closePath();

                            p0.append( ps, false );
                        }
                    }
                }
            } else { // cutMin
                // OFFEN
                // p0.moveTo( x0, y0 );

            }
        } else { // vertikal
            for( i = 1; i < 4; i++ ) {
                if( (value0 < value1) && (y[i] > y[maxy1]) ) { // y unten
                    maxy1 = i;
                    break;
                }
                if( (value0 > value1) && !cutMax ) { // schneidet bei min
                    if( (y[i] > y[maxy1]) ) { // y unten
                        maxy1 = i;
                        break;
                    } else {
                        continue;
                    }
                }
                if( (value0 > value1) && (y[i] < y[maxy1]) ) { // y oben
                    maxy1 = i;
                    break;
                }
                if( (value0 > value1) && inverted && (y[i] > y[maxy1]) ) { // y oben
                    maxy1 = i;
                    break;
                }
            }
            for( i = 0; i < 4; i++ ) {
                if( i == maxy1 ) {
                    continue;
                }
                if( y[i] == y[maxy1] ) {
                    maxy2 = i;
                    if( x[maxy1] > x[maxy2] ) { // rechts außen
                        maxy2 = maxy1;
                        maxy1 = i;
                    }
                    break;
                }
            }
            if( cutMax ) {
                if( value0 < value1 ) { // aufsteigend +
                    p0.moveTo( x03, y03 );
                    p0.lineTo( x0, y0 );
                    p0.lineTo( x[maxy1], y[maxy1] );
                    p0.lineTo( x[maxy2], y[maxy1] ); // rechts oben Quatsch
                    p0.closePath();

                    if( inverted ) {
                        p0 = new GeneralPath();
                        p0.moveTo( x03, y03 ); // rechts oben
                        p0.lineTo( x0, y0 );
                        p0.lineTo( x[maxy1], y[maxy1] );
                        p0.lineTo( (float)(x[maxy1] + getXOffset()), (float)(y[maxy1] - getYOffset()) );
                        p0.closePath();
                    }
                    if( value0 < 0 && value0 <= minY ) {
                        createAxis3DY0Area( minY, plot, rangeAxis, dataArea, adjusted );
                        axis3D0.intersect( new Area( clipPath ) );
                        boolean notEmpty = setminCutmaxCut( horiz, false, inverted );
                        if( notEmpty ) {
                            p0 = new GeneralPath();
                            p0.moveTo( maxCut, (float)(minYHeight) ); // unten rechts
                            p0.lineTo( (float)(maxCut + getXOffset()), (float)(minYHeight - getYOffset()) );
                            if( inverted ) {
                                p0.lineTo( (float)(x[maxy1] + getXOffset()), (float)(y[maxy1] - getYOffset()) );
                                p0.lineTo( x[maxy1], y[maxy1] );
                            } else {
                                p0.lineTo( x[maxy2], y[maxy1] ); // rechts oben
                                p0.lineTo( x[maxy1], y[maxy1] );
                            }
                            p0.closePath();
                        }
                        if( minY > 0 && maxY > 0 && inverted ) { // kein Dach
                            return new GeneralPath(); // nicht sichtbar?
                        }
                        // abgeschnittene Seitenfläche: Dach
                        GeneralPath ps = new GeneralPath();
                        if( inverted ) {
                            ps.moveTo( maxCut, (float)(minYHeight) ); // oben rechts vorn
                            ps.lineTo( (float)(maxCut + getXOffset()), (float)(minYHeight - getYOffset()) );
                            ps.lineTo( (float)(x0 + getXOffset()), (float)(minYHeight - getYOffset()) );
                            ps.lineTo( x0, (float)(minYHeight) ); // oben Mitte
                        } else { // oben
                            if( maxY > 0 && minY <= 0 ) { // nach rechts unter max-Spitze
                                ps.moveTo( x[maxy1], y[maxy1] );
                                ps.lineTo( (float)(x[maxy1] + getXOffset()), (float)(y[maxy1] - getYOffset()) );
                                ps.lineTo( x13, (float)(y[maxy1] - getYOffset()) );
                                ps.lineTo( (float)(x13 - getXOffset()), y[maxy1] );
                            }
                            if( maxY > 0 && minY > 0 ) {
                                ps.moveTo( x[maxy1], y[maxy1] );
                                ps.lineTo( (float)(x[maxy1] + getXOffset()), (float)(y[maxy1] - getYOffset()) );
                                ps.lineTo( x13, (float)(y[maxy1] - getYOffset()) );
                                ps.lineTo( (float)(x13 - getXOffset()), y[maxy1] );
                            }
                            if( maxY <= 0 && minY < 0 ) { // nach links innen (kein Wendepunkt)
                                float saveCut = maxCut; // von minY
                                createAxis3DY0Area( maxY, plot, rangeAxis, dataArea, adjusted );
                                axis3D0.intersect( new Area( clipPath ) );
                                notEmpty = setminCutmaxCut( horiz, true, inverted ); // Schnitt oben außen
                                if( notEmpty ) {
                                    p0 = new GeneralPath(); // (sonst Lücke)
                                    p0.moveTo( saveCut, (float)(minYHeight) ); // unten rechts
                                    p0.lineTo( (float)(saveCut + getXOffset()), (float)(minYHeight - getYOffset()) );
                                    p0.lineTo( (float)(maxCut + getXOffset()), (float)(y[maxy1] - getYOffset()) ); // rechts oben
                                    p0.lineTo( maxCut, y[maxy1] );
                                    p0.closePath();

                                    ps.moveTo( x03, (float)(y[maxy1] - getYOffset()) );
                                    ps.lineTo( x0, y[maxy1] );
                                    ps.lineTo( maxCut, y[maxy1] );
                                    ps.lineTo( (float)(maxCut + getXOffset()), (float)(y[maxy1] - getYOffset()) );
                                }
                            }
                        }
                        if( ps.getCurrentPoint() != null ) { // Sicherung; aber: Dach fehlt
                            ps.closePath();
                        }
                        cutArea.append( ps, false ); // Dach; alt: p0.append( ps, false );

                        if( maxY > 0 ) {
                            ps = new GeneralPath();
                            ps.moveTo( x[maxy1], y[maxy1] );
                            ps.lineTo( (x[maxy1] - 3), (float)(y[maxy1] - getYOffset()) );
                            ps.lineTo( (float)(x[maxy1] + getXOffset()), (float)(y[maxy1] - getYOffset()) );
                            ps.closePath();

                            cleanupArea.append( ps, false ); // Test cutArea
                        } else { // nicht getestet
                            ps = new GeneralPath();
                            ps.moveTo( x03, (float)(y[maxy1] - getYOffset()) );
                            ps.lineTo( x03, y[maxy1] );
                            ps.lineTo( x0, y[maxy1] );
                            ps.closePath();

                            cleanupArea.append( ps, false ); // Test cutArea
                        }

                        sideArea.append( p0, false ); // neu: alles am Schluß

                        return p0;
                    }
                    // abgeschnittene Seitenfläche: Dach
                    if( !inverted ) { // inverted nicht sichtbar
                        GeneralPath ps = new GeneralPath();
                        ps.moveTo( x[maxy1], y[maxy2] );
                        ps.lineTo( (float)(x13 - getXOffset()), y[maxy2] );
                        ps.lineTo( x13, (float)(y[maxy2] - getYOffset()) );
                        ps.lineTo( (float)(x[maxy1] + getXOffset()), (float)(y[maxy2] - getYOffset()) ); // hinten rechts außen
                        ps.closePath();

                        // p0.append( ps, false );

                        cutArea.append( ps, false ); // Test cutArea

                        GeneralPath psC = new GeneralPath();
                        psC.moveTo( x[maxy1], (float)maxYHeight );
                        psC.lineTo( (float)(x[maxy1] + getXOffset()), (float)(maxYHeight - getYOffset()) ); // hinten rechts außen
                        psC.lineTo( x[maxy1], (float)(maxYHeight - getYOffset()) );
                        psC.closePath();

                        cleanupArea.append( psC, false ); // Test cutArea
                    }
                } else { // BEACHTEN: y0 u. y1 vertauscht
                    p0.moveTo( x0, y0 );
                    p0.lineTo( x03, y03 );
                    p0.lineTo( (float)(x[maxy2] + getXOffset()), y[maxy2] ); // vorne rechts außen
                    p0.lineTo( x[maxy2], (float)(y[maxy2] + getYOffset()) ); // hinten rechts außen
                    p0.closePath();
                    if( rangeAxisIsInverted ) {
                        p0 = new GeneralPath();
                        p0.moveTo( x0, y0 );
                        p0.lineTo( x03, y03 );
                        p0.lineTo( (float)(x[maxy2] + getXOffset()), (float)(y[maxy2] - getYOffset()) ); // unten hinten rechts
                        p0.lineTo( x[maxy2], y[maxy2] );
                        p0.closePath();
                    }
                    // Seitenfläche bei y = 0 abschneiden ?
                    if( rangeAxisIsInverted && value0 > 0 && value1 < 0 ) {
                        // schneidet bei 0 -> Rest bis value1 nicht sichtbar
                        if( minY > 0 ) {
                            createAxis3DY0Area( minY, plot, rangeAxis, dataArea, adjusted );
                        } else {
                            createAxis3DY0Area( 0, plot, rangeAxis, dataArea, adjusted );
                        }
                        axis3D0.intersect( new Area( clipPath ) );

                        GeneralPath gp = createAxis3DY0SideCut( x[maxy2], y[maxy2], (float)(x[maxy2] + getXOffset()), (float)(y[maxy2] - getYOffset()), rangeAxis.isInverted(), false );

                        if( minY > 0 && maxY > 0 ) { // kein Dach
                            gp = createAxis3DY0SideCut( x[maxy2], y[maxy2], (float)(x[maxy2] + getXOffset()), (float)(y[maxy2] - getYOffset()), rangeAxis.isInverted(), false );

                            sideArea.append( gp, false );

                            return gp;
                        }
                        if( maxY < 0 ) {
                            gp = new GeneralPath();
                        }
                        if( value1 > minY ) {
                            p0 = gp;
                        } else { // "-" oben, d.h. Grenz-y ist minYHeight
                            createAxis3DY0Area( minY, plot, rangeAxis, dataArea, adjusted );
                            axis3D0.intersect( new Area( clipPath ) ); // vordere Fläche
                            boolean notEmpty = setminCutmaxCut( horiz, false, inverted ); // Schnitt bei minY
                            if( notEmpty ) { // Dach
                                GeneralPath ps = new GeneralPath();
                                ps.moveTo( x0, (float)minYHeight );
                                ps.lineTo( x03, (float)(minYHeight - getYOffset()) );
                                ps.lineTo( (float)(minCut + getXOffset()), (float)(minYHeight - getYOffset()) );
                                ps.lineTo( minCut, (float)minYHeight ); // vorne links außen
                                ps.closePath();

                                p0 = gp;

                                // p0.append( ps, false ); // Dach ist sichtbar

                                cutArea.append( ps, false ); // Test cutArea

                                ps = new GeneralPath();
                                ps.moveTo( x0, (float)minYHeight );
                                ps.lineTo( x03, (float)(minYHeight - getYOffset()) );
                                ps.lineTo( x03, (float)minYHeight );
                                ps.closePath();
                                cleanupArea.append( ps, false ); // Test cutArea
                            }
                        }

                        sideArea.append( p0, false );

                        return p0;
                    }
                    if( rangeAxisIsInverted && value0 > value1 ) {

                        sideArea.append( p0, false );

                        return p0; // abgeschnittenes Dach ist nicht sichtbar
                    }

                    // abgeschnittene Seitenfläche: Dach
                    GeneralPath ps = new GeneralPath();
                    if( maxY > 0 && minY < 0 ) { // nach links ??? falsch
                        ps.moveTo( x[maxy2], y[maxy2] );
                        ps.lineTo( x13, y[maxy2] );
                        ps.lineTo( (float)(x13 - getXOffset()), (float)(y[maxy2] + getYOffset()) );
                        ps.lineTo( (float)(x[maxy2] - getXOffset()), (float)(y[maxy2] + getYOffset()) ); // vorne rechts außen
                    }
                    if( !inverted ) {
                        if( maxY > 0 && minY <= 0 ) { // nach links
                            GeneralPath pscl = new GeneralPath(); // links
                            pscl.moveTo( x13, y[maxy2] );
                            pscl.lineTo( (float)(x13 - getXOffset()), (float)(y[maxy2] + getYOffset()) );
                            pscl.lineTo( (float)(x13 - getXOffset() - 3), y[maxy2] ); // -3 < getXOffset() Fläche weiter links
                            pscl.closePath();
                            cleanupArea.append( pscl, false ); // + cutArea

                            ps = new GeneralPath(); // Dach
                            ps.moveTo( x13, y[maxy2] );
                            ps.lineTo( (float)(x13 - getXOffset()), (float)(y[maxy2] + getYOffset()) );
                            ps.lineTo( x[maxy2], (float)(y[maxy2] + getYOffset()) ); // hinten rechts außen
                            ps.lineTo( (float)(x[maxy2] + getXOffset()), y[maxy2] ); // vorne rechts außen
                        }
                        if( maxY < 0 && minY < 0 ) { // nach rechts innen
                            p0 = new GeneralPath(); // nicht sichtbar
                            ps = new GeneralPath();
                            createAxis3DY0Area( maxY, plot, rangeAxis, dataArea, adjusted );
                            axis3D0.intersect( new Area( clipPath ) );
                            boolean notEmpty = setminCutmaxCut( horiz, true, inverted ); // Schnitt oben außen
                            if( notEmpty ) {
                                ps.moveTo( minCut, (float)(y[maxy2] + getYOffset()) ); // hinten
                                ps.lineTo( x0, (float)(y[maxy2] + getYOffset()) );
                                ps.lineTo( (float)(x0 + getXOffset()), y[maxy2] );
                                ps.lineTo( (float)(minCut + getXOffset()), y[maxy2] );

                                GeneralPath pscl = new GeneralPath(); // links
                                pscl.moveTo( minCut, (float)(y[maxy2] + getYOffset()) );
                                pscl.lineTo( (float)(minCut + getXOffset()), y[maxy2] );
                                pscl.lineTo( (minCut - 3), y[maxy2] ); // -3 < getXOffset() Fläche weiter links
                                pscl.closePath();
                                cleanupArea.append( pscl, false ); // + cutArea
                            }
                        }
                        if( maxY > 0 && minY > 0 ) {
                            createAxis3DY0Area( maxY, plot, rangeAxis, dataArea, adjusted );
                            axis3D0.intersect( new Area( clipPath ) );
                            boolean notEmpty = setminCutmaxCut( horiz, true, inverted );
                            float saveCut = maxCut; // rechts

                            createAxis3DY0Area( minY, plot, rangeAxis, dataArea, adjusted );
                            axis3D0.intersect( new Area( clipPath ) );
                            notEmpty = setminCutmaxCut( horiz, false, inverted ); // Schnitt bei minY
                            if( notEmpty && (value1 < minY) ) { // kein minY-Dach
                                p0 = new GeneralPath();
                                p0.moveTo( minCut, (float)minYHeight );
                                p0.lineTo( (float)(minCut + getXOffset()), (float)(minYHeight - getYOffset()) );
                                p0.lineTo( (float)(saveCut + getXOffset()), y[maxy2] ); // vorne rechts außen
                                p0.lineTo( saveCut, (float)(y[maxy2] + getYOffset()) );
                                p0.closePath();
                            }
                            // maxY-Dach
                            ps.moveTo( (float)(saveCut + getXOffset()), y[maxy2] );
                            ps.lineTo( x13, y[maxy2] );
                            ps.lineTo( (float)(x13 - getXOffset()), (float)(y[maxy2] + getYOffset()) );
                            ps.lineTo( saveCut, (float)(y[maxy2] + getYOffset()) );

                            GeneralPath pscl = new GeneralPath();
                            pscl.moveTo( x13, y[maxy2] ); // links
                            pscl.lineTo( (float)(x13 - getXOffset() - 1), y[maxy2] ); // -1 Rundungsfehler
                            pscl.lineTo( (float)(x13 - getXOffset() - 1), (float)(y[maxy2] + getYOffset()) );
                            pscl.closePath();
                            cleanupArea.append( pscl, false ); // Test cutArea
                        }
                        if( value0 > 0 && value1 < 0 && maxY > 0 && minY <= 0 ) {
                            createAxis3DY0Area( 0, plot, rangeAxis, dataArea, adjusted );
                            axis3D0.intersect( new Area( clipPath ) );
                            boolean notEmpty = setminCutmaxCut( horiz, false, inverted );
                            if( notEmpty ) { // Seitenfläche maxY bis 0
                                p0 = createAxis3DY0SideCut( x[maxy2], y[maxy2], (float)(x[maxy2] + getXOffset()), (float)(y[maxy2] - getYOffset()), rangeAxis.isInverted(), false );
                            }
                        }
                    }
                    if( ps.getCurrentPoint() != null ) { // leer?
                        ps.closePath();
                    }
                    cutArea.append( ps, false ); // alt: p0.append( ps, false ); // für Test gesperrt
                }
            } else { // cutMin
                if( value0 < value1 ) { // aufsteigend "-"
                    p0.moveTo( x03, y03 );
                    p0.lineTo( x0, y0 );
                    p0.lineTo( x[maxy2], y[maxy2] );
                    p0.lineTo( (float)(x[maxy2] + getXOffset()), (float)(y[maxy2] - getYOffset()) );
                    p0.closePath();

                    if( !rangeAxisIsInverted && value0 < 0 && value1 > 0 ) { // -> Wendepunkt
                        p0 = new GeneralPath();
                        p0.moveTo( x03, y03 ); // rechts oben
                        p0.lineTo( x0, y0 );
                        p0.lineTo( x[maxy1], y[maxy1] );
                        p0.lineTo( (float)(x[maxy1] + getXOffset()), (float)(y[maxy1] - getYOffset()) ); // links unten
                        p0.closePath();
                    }

                    // Seitenfläche bei y = 0 abschneiden ?
                    if( rangeAxisIsInverted && value0 < 0 && value1 > 0 ) {
                        createAxis3DY0Area( 0, plot, rangeAxis, dataArea, adjusted );
                        axis3D0.intersect( new Area( currentPath ) ); // Seitenfläche
                        p0 = createAxis3DY0SideCut( (x[maxy2]), (y[maxy2]), (float)(x[maxy2] + getXOffset()), (float)(y[maxy2] - getYOffset()), rangeAxis.isInverted(), false );

                        // Dach XX
                        GeneralPath ps = new GeneralPath();
                        ps.moveTo( x[maxy2], y[maxy1] ); // hinten rechts außen
                        ps.lineTo( (float)(x[maxy2] + getXOffset()), (float)(y[maxy1] - getYOffset()) ); // vorne rechts außen
                        ps.lineTo( x13, (float)(y[maxy1] - getYOffset()) ); // vorne Mitte
                        ps.lineTo( (float)(x13 - getXOffset()), y[maxy1] );
                        ps.closePath();

                        p0.append( ps, false );
                    }
                    // sonst kein Dach, nicht sichtbar
                } else { // aufsteigend -> "-"
                    if( rangeAxisIsInverted && value0 > 0 && value1 < 0 ) { // Seitenfläche, Dach
                        createAxis3DY0Area( 0, plot, rangeAxis, dataArea, adjusted ); // rechte Seite nur bis zu y==0
                        axis3D0.intersect( new Area( currentPath ) ); // Seitenfläche
                        p0 = createAxis3DY0SideCut( x0, y0, x03, y03, true, false ); // inverted, horiz

                        GeneralPath ps = new GeneralPath();
                        ps.moveTo( x[maxy1], y[maxy1] ); // links außen
                        ps.lineTo( (float)(x[maxy1] + getXOffset()), (float)(y[maxy2] - getYOffset()) );
                        ps.lineTo( x13, (float)(y[maxy2] - getYOffset()) );
                        ps.lineTo( (float)(x13 - getXOffset()), (y[maxy1]) );
                        ps.closePath();

                        p0.append( ps, false );
                    } else { // Seitenfläche, Dach
                        p0.moveTo( x0, y0 ); // ALT: y hinten, oben
                        p0.lineTo( x03, y03 );
                        p0.lineTo( (float)(x[maxy2] + getXOffset()), y[maxy2] );
                        p0.lineTo( x[maxy2], (float)(y[maxy2] + getYOffset()) ); // vorne rechts außen
                        p0.closePath(); // nicht sichtbar, nicht nötig

                        if( value0 > 0 && value1 < 0 && minY < 0 ) { // + -> -
                            createAxis3DY0Area( 0, plot, rangeAxis, dataArea, adjusted ); // rechte Seite nur bis zu y==0
                            axis3D0.intersect( new Area( currentPath ) ); // Seitenfläche
                            p0 = createAxis3DY0SideCut( x0, y0, x03, y03, rangeAxisIsInverted, false ); // inverted, horiz
                            // Rest nicht sichtbar
                        } else {
                            // NEU: y unten
                            p0 = new GeneralPath();
                            p0.moveTo( x0, y0 );
                            p0.lineTo( x03, y03 );
                            p0.lineTo( (float)(x[maxy2] + getXOffset()), (float)(y[maxy2] - getYOffset()) ); // hinten rechts außen
                            p0.lineTo( x[maxy2], y[maxy2] ); // vorne
                            p0.closePath();

                            GeneralPath ps = new GeneralPath();
                            ps.moveTo( x0, y0 );
                            ps.lineTo( x03, y03 );
                            ps.lineTo( x[maxy2], y[maxy2] ); // hinten rechts außen
                            ps.lineTo( (float)(x[maxy2] - getXOffset()), (float)(y[maxy2] + getYOffset()) ); // vorne rechts außen
                            ps.closePath(); // falsch: kein Dach, Seitenfläche

                            // p0.append( ps, false ); // bei minY kein Dach
                        }
                    }
                }
            }
        }

        sideArea.append( p0, false );

        return p0;
    }

    /**
     * Schnittfläche bei pos
     * @param pos the position
     * @param plot the plot
     * @param axis the value axis
     * @param dataArea the data plot area
     * @param adjusted the 3D adjusted data plot area
     */
    private void createAxis3DY0Area( double pos, CategoryPlot plot, ValueAxis axis, Rectangle2D dataArea, Rectangle2D adjusted ) {
        Polygon p = new Polygon();
        PlotOrientation orientation = plot.getOrientation();
        if( orientation == PlotOrientation.HORIZONTAL ) {
            float x = (float)axis.valueToJava2D( pos, adjusted, plot.getRangeAxisEdge() );
            float y = (float)adjusted.getMaxY();
            p.addPoint( (int)x, (int)y );
            p.addPoint( (int)(x + getXOffset()), (int)(y - getYOffset()) );
            p.addPoint( (int)(x + getXOffset()), (int)((adjusted.getMinY() - getYOffset())) );
            p.addPoint( (int)x, (int)adjusted.getMinY() );
        } else if( orientation == PlotOrientation.VERTICAL ) {
            float y = (float)axis.valueToJava2D( pos, adjusted, plot.getRangeAxisEdge() );
            float x = (float)dataArea.getX();
            p.addPoint( (int)x, (int)y );
            p.addPoint( (int)(x + getXOffset()), (int)(y - getYOffset()) );
            p.addPoint( (int)(adjusted.getMaxX() + getXOffset()), (int)(y - getYOffset()) );
            p.addPoint( (int)(adjusted.getMaxX()), (int)y );
        }
        axis3D0 = new Area( p );
    }

    /**
     * Fläche linksaußen bei pos: x senkrecht, nicht schräg
     * @param pos the position
     * @param plot the plot
     * @param axis the value axis
     * @param dataArea the data plot area
     * @param adjusted the 3D adjusted data plot area
     */
    private void createAxis3DY0LeftArea( double pos, CategoryPlot plot, ValueAxis axis, Rectangle2D dataArea, Rectangle2D adjusted ) {
        Polygon p = new Polygon();
        PlotOrientation orientation = plot.getOrientation();
        if( orientation == PlotOrientation.HORIZONTAL ) { // NICHT getestet
            float x = (float)axis.valueToJava2D( pos, adjusted, plot.getRangeAxisEdge() );
            float y = (float)adjusted.getMaxY();
            p.addPoint( (int)x, (int)y );
            p.addPoint( (int)(x + getXOffset()), (int)(y - getYOffset()) );
            p.addPoint( (int)(x + getXOffset()), (int)((adjusted.getMinY() - getYOffset())) );
            p.addPoint( (int)x, (int)adjusted.getMinY() );
        } else if( orientation == PlotOrientation.VERTICAL ) {
            float y = (float)axis.valueToJava2D( pos, adjusted, plot.getRangeAxisEdge() );
            float x = (float)dataArea.getX();
            p.addPoint( (int)x, (int)y );
            p.addPoint( (int)(x), (int)(y - getYOffset()) );
            p.addPoint( (int)(adjusted.getMaxX() + getXOffset()), (int)(y - getYOffset()) );
            p.addPoint( (int)(adjusted.getMaxX()), (int)y );
        }
        axis3D0Left = new Area( p );
    }

//    // min/max-Fläche von Original-Fläche abziehen ( cleanupArea ist unzureichend )
//    private Area subtractAxis3D( GeneralPath clipPath ) {
//        Area originalArea = new Area( clipPath );
//        axis3D0.intersect( originalArea );
//        if( axis3D0.isEmpty() ) {
//            return null;
//        }
//        originalArea.subtract( axis3D0 );
//        // return new GeneralPath( originalArea );
//        return originalArea;
//    } // Trennlinien löschen ?

    /**
    // x links u. rechts o. y oben u. y unten bei (+-)-(maxY + minY)-Schnitt
     * 
     * @param horiz is the horizontal paint
     * @param cutMax  Schnitt bei max
     * @param inverted is the inverted axis
     * @return  schneiden
     */
    private boolean setminCutmaxCut( boolean horiz, boolean cutMax, boolean inverted ) {
        if( axis3D0.isEmpty() ) {
            return false;
        }

        float[] x = new float[4];
        float[] y = new float[4];
        int i = 0;

        float[] theData = new float[6]; // Use this array to store segment coordinate data
        int theType; // store type of segment here

        java.awt.geom.PathIterator theIterator = axis3D0.getPathIterator( null );

        while( !theIterator.isDone() ) { // while not done
            theType = theIterator.currentSegment( theData ); // Get type of segment
            // System.out.println("theType: "+theType+" X: "+theData[0]+" Y: "+theData[1]);
            switch( theType ) {
                case PathIterator.SEG_MOVETO:
                    x[i] = theData[0];
                    y[i] = theData[1];
                    break;
                case PathIterator.SEG_LINETO:
                    x[i] = theData[0];
                    y[i] = theData[1];
                    break;
            }
            theIterator.next(); // Get the next segment
            i++;
            if( i == 4 ) { // auf Vollständigkeit prüfen
                break;
            }
        }

        int maxy1 = 0;
        int maxy2 = 0;

        if( horiz ) {
            float minXC = x[0];
            float minYC = y[0];
            float maxYC = y[0];
            for( i = 1; i < 4; i++ ) { // rechts: x links innen
                if( x[i] < minXC ) {
                    minXC = x[i];
                }
            }
            for( i = 0; i < 4; i++ ) {
                if( (x[i] == minXC) && (y[i] < minYC) ) {
                    minYC = y[i];
                }
                if( (x[i] == minXC) && (y[i] > maxYC) ) { // y ganz unten
                    maxYC = y[i];
                }
            }
            if( inverted ) {
                if( cutMax ) { // OFFEN prüfen
                    minCut = minYC;
                    maxCut = maxYC;
                } else {
                    minCut = minYC;
                    maxCut = maxYC;
                }
            } else { // normal
                if( cutMax ) {
                    minCut = minYC;
                    maxCut = maxYC;
                } else {
                    minCut = minYC;
                    maxCut = maxYC;
                }
            }

        } else {
            for( i = 1; i < 4; i++ ) {
                if( !cutMax && inverted ) {
                    if( y[i] < (int)minYHeight ) { // Rundungsfehler möglich ungenau !!!
                        continue; // Sicherung
                    }
                }
                // Fallunterscheidung !!! OFFEN
                if( y[i] > y[maxy1] ) { // y unten (vorn)
                    maxy1 = i;
                    break;
                }
            }
            for( i = 0; i < 4; i++ ) {
                if( i == maxy1 ) {
                    continue;
                }
                if( y[i] == y[maxy1] ) {
                    maxy2 = i;
                    if( x[maxy1] > x[maxy2] ) { // rechts außen
                        maxy2 = maxy1;
                    }
                    break;
                }
            }
            if( inverted ) {
                if( cutMax ) {
                    minCut = x[maxy1];
                    maxCut = x[maxy2];
                } else {
                    minCut = x[maxy1];
                    maxCut = x[maxy2];
                }
            } else { // normal
                if( cutMax ) { // OFFEN
                    minCut = x[maxy1];
                    maxCut = x[maxy2];
                } else {
                    minCut = x[maxy1];
                    maxCut = x[maxy2];
                }
            }
        }
        return true;
    }

    /**
     * Draws a range marker.
     * @param g2 the graphics device
     * @param plot the plot
     * @param axis the value axis
     * @param marker the marker
     * @param dataArea the area for plotting data (not including 3D effect)
     */
    @Override
    public void drawRangeMarker( Graphics2D g2, CategoryPlot plot, ValueAxis axis, Marker marker, Rectangle2D dataArea ) {

        rangeAxisIsInverted = axis.isInverted(); // -> Abschluß rechts o. oben

        if( marker instanceof ValueMarker ) {
            ValueMarker vm = (ValueMarker)marker;
            double value = vm.getValue();
            Range range = axis.getRange();
            if( !range.contains( value ) ) {
                if( !rangeAxisIsInverted ) {
                    return;
                }
                // ist bei minY abgeschnitten ODER NUR bei "0", negativ prüfen !
            }

            Rectangle2D adjusted = new Rectangle2D.Double( dataArea.getX(), dataArea.getY() + getYOffset(), dataArea.getWidth() - getXOffset(), dataArea.getHeight() - getYOffset() );

            maxY = axis.getUpperBound();
            minY = axis.getLowerBound();
            minYHeight = axis.valueToJava2D( minY, adjusted, plot.getRangeAxisEdge() );
            maxYHeight = axis.valueToJava2D( maxY, adjusted, plot.getRangeAxisEdge() );

            GeneralPath path = null;
            PlotOrientation orientation = plot.getOrientation();
            if( orientation == PlotOrientation.HORIZONTAL ) {
                float x = (float)axis.valueToJava2D( value, adjusted, plot.getRangeAxisEdge() );
                if( rangeAxisIsInverted ) {
                    if( x > (float)minYHeight ) {
                        x = (float)minYHeight; // -> Abschluß rechts außen
                    }
                }
                float y = (float)adjusted.getMaxY();
                path = new GeneralPath();
                path.moveTo( x, y );
                path.lineTo( (float)(x + getXOffset()), y - (float)getYOffset() );
                path.lineTo( (float)(x + getXOffset()), (float)(adjusted.getMinY() - getYOffset()) );
                path.lineTo( x, (float)adjusted.getMinY() );
                path.closePath();
            } else if( orientation == PlotOrientation.VERTICAL ) {
                float y = (float)axis.valueToJava2D( value, adjusted, plot.getRangeAxisEdge() );
                if( rangeAxisIsInverted ) {
                    if( y < (float)minYHeight ) {
                        y = (float)minYHeight; // -> Abschluß oben
                    }
                }
                float x = (float)dataArea.getX();
                path = new GeneralPath();
                path.moveTo( x, y );
                path.lineTo( x + (float)this.xOffset, y - (float)this.yOffset );
                path.lineTo( (float)(adjusted.getMaxX() + this.xOffset), y - (float)this.yOffset );
                path.lineTo( (float)(adjusted.getMaxX()), y );
                path.closePath();
            }
            g2.setPaint( marker.getPaint() );
            g2.fill( path );
            g2.setPaint( marker.getOutlinePaint() );
            g2.draw( path );

            String label = marker.getLabel();
            RectangleAnchor anchor = marker.getLabelAnchor();
            if( label != null ) {
                Font labelFont = marker.getLabelFont();
                g2.setFont( labelFont );
                g2.setPaint( marker.getLabelPaint() );
                Point2D coordinates = calculateRangeMarkerTextAnchorPoint( g2, orientation, dataArea, path.getBounds2D(), marker.getLabelOffset(), LengthAdjustmentType.EXPAND, anchor );
                TextUtilities.drawAlignedString( label, g2, (float)coordinates.getX(), (float)coordinates.getY(), marker.getLabelTextAnchor() );
            }

        } else {
            super.drawRangeMarker( g2, plot, axis, marker, dataArea );
            // TODO: draw the interval marker with a 3D effect
        }
    }

    /**
     * Returns the x-offset for the 3D effect.
     * @return The 3D effect.
     */
    public double getXOffset() {
        return this.xOffset;
    }

    /**
     * Returns the y-offset for the 3D effect.
     * @return The 3D effect.
     */
    public double getYOffset() {
        return this.yOffset;
    }

    /**
     * Returns the paint used to highlight the left and bottom wall in the plot background.
     * @return The paint.
     */
    public Paint getWallPaint() {
        return this.wallPaint;
    }

    /**
     * Sets the paint used to hightlight the left and bottom walls in the plot background.
     * @param paint the paint
     */
    public void setWallPaint( Paint paint ) {
        this.wallPaint = paint;
    }
    
    /**
     * Returns the paint used to highlight the left wall in the plot
     * background.
     *
     * @return The paint.
     * 
     * @see #setWallPaint(Paint)
     * @see #setLeftWallPaint(Paint)
     */
    public Paint getLeftWallPaint() {
        return this.leftWallPaint;
    }

    /**
     * Sets the paint used to hightlight the left wall in the plot
     * background, and sends a {@link RendererChangeEvent} to all registered
     * listeners.
     *
     * @param leftWallPaint  the paint (<code>null</code> permitted).
     * 
     * @see #getWallPaint()
     * @see #getLeftWallPaint()
     */
    public void setLeftWallPaint( Paint leftWallPaint ) {
        this.leftWallPaint = leftWallPaint;
        notifyListeners( new RendererChangeEvent( this ) );
    }

    /**
     * Returns the paint used to highlight the bottom wall in the plot
     * background.
     *
     * @return The paint.
     * 
     * @see #setWallPaint(Paint)
     * @see #setBottomWallPaint(Paint)
     */
    public Paint getBottomWallPaint() {
        return this.bottomWallPaint;
    }

    /**
     * Sets the paint used to hightlight the bottom wall in the plot
     * background, and sends a {@link RendererChangeEvent} to all registered
     * listeners.
     *
     * @param bottomWallPaint  the paint (<code>null</code> permitted).
     * 
     * @see #getWallPaint()
     * @see #getBottomWallPaint()
     */
    public void setBottomWallPaint( Paint bottomWallPaint ) {
        this.bottomWallPaint = bottomWallPaint;
        notifyListeners( new RendererChangeEvent( this ) );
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
