/**
 * Name........: InetPiePlot3D 
 * Description.: 
 * Author......: Max Herfort 
 * Web.........: https://www.inetsoftware.de
 * Company.....: i-net software GmbH 
 * License.....: GNU LGPL 2.1 or later, see licence-LGPL.txt
 */
package com.inet.jfree.chart.plot;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Paint;
import java.awt.Shape;
import java.awt.Stroke;
import java.awt.geom.Arc2D;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.geom.GeneralPath;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

import org.jfree.ui.RectangleInsets;
import org.jfree.util.Rotation;

import com.inet.jfree.chart.entity.EntityCollection;
import com.inet.jfree.chart.entity.PieSectionEntity;
import com.inet.jfree.chart.labels.PieToolTipGenerator;
import com.inet.jfree.data.general.DatasetUtilities;
import com.inet.jfree.data.general.PieDataset;

/**
 * The wrapper to combine pie3D plot and multicolumns legend from {@link InetPiePlot}.
 */
public class InetPiePlot3D extends InetPiePlot {

    /** The factor of the depth of the pie from the plot height */
    private double depthFactor = 0.2;

    private Area   frontPie    = null;

    private Area   backPie     = null;
    
    // Seitenbereiche für explode
    private Area frontExplode = null;

    private Area backExplode  = null;

    /**
     * Creates a pie chart with a three dimensional effect using the specified dataset.
     * @param dataset the dataset (<code>null</code> permitted)
     */
    public InetPiePlot3D( PieDataset dataset ) {
        super( dataset );
        setCircular( false, false );
    }

    /**
     * Sets the pie depth as a percentage of the height of the plot area.
     * @param factor the depth factor (for example, 0.20 is twenty percent)
     */
    public void setDepthFactor( double factor ) {
        this.depthFactor = factor;
    }

    /**
     * The depth factor for the chart.
     * @return The depth factor.
     */
    public double getDepthFactor() {
        return this.depthFactor;
    }

    /**
     * Draws the plot on a Java 2D graphics device (such as the screen or a printer). This method is called by the {@link com.inet.jfree.chart.JFreeChart} class, you don't normally need to call it
     * yourself.
     * @param g2 the graphics device
     * @param plotArea the area within which the plot should be drawn
     * @param anchor the anchor point
     * @param parentState the state from the parent plot, if there is one
     * @param info collects info about the drawing (<code>null</code> permitted)
     */
    @Override
    public void draw( Graphics2D g2, Rectangle2D plotArea, Point2D anchor, PlotState parentState, PlotRenderingInfo info ) {

        // adjust for insets...
        RectangleInsets insets = getInsets();
        insets.trim( plotArea );

        Rectangle2D originalPlotArea = (Rectangle2D)plotArea.clone();
        if( info != null ) {
            info.setPlotArea( plotArea );
            info.setDataArea( plotArea );
        }

        Shape savedClip = g2.getClip();
        g2.clip( plotArea );

        // adjust the plot area by the interior spacing value
        double gapPercent = getInteriorGap();
        double labelPercent = 0.0;
        if( getLabelGenerator() != null ) {
            labelPercent = getLabelGap() + getMaximumLabelWidth() + getLabelLinkMargin();
        }
        double gapHorizontal = plotArea.getWidth() * (gapPercent + labelPercent);
        double gapVertical = plotArea.getHeight() * gapPercent;

        double linkX = plotArea.getX() + gapHorizontal / 2;
        double linkY = plotArea.getY() + gapVertical / 2;
        double linkW = plotArea.getWidth() - gapHorizontal;
        double linkH = plotArea.getHeight() - gapVertical;

        // make the link area a square if the pie chart is to be circular...
        if( isCircular() ) { // is circular?
            double min = Math.min( linkW, linkH ) / 2;
            linkX = (linkX + linkX + linkW) / 2 - min;
            linkY = (linkY + linkY + linkH) / 2 - min;
            linkW = 2 * min;
            linkH = 2 * min;
        }

        PiePlotState state = initialise( g2, plotArea, this, null, info );
        // the explode area defines the max circle/ellipse for the exploded pie
        // sections.
        // it is defined by shrinking the linkArea by the linkMargin factor.
        double hh = linkW * getLabelLinkMargin();
        double vv = linkH * getLabelLinkMargin();
        Rectangle2D explodeArea = new Rectangle2D.Double( linkX + hh / 2.0, linkY + vv / 2.0, linkW - hh, linkH - vv );
        state.setExplodedPieArea( explodeArea );

        // the pie area defines the circle/ellipse for regular pie sections.
        // it is defined by shrinking the explodeArea by the explodeMargin
        // factor.
        double maximumExplodePercent = getMaximumExplodePercent();
        double percent = maximumExplodePercent / (1.0 + maximumExplodePercent);

        double h1 = explodeArea.getWidth() * percent;
        double v1 = explodeArea.getHeight() * percent;
        Rectangle2D pieArea = new Rectangle2D.Double( explodeArea.getX() + h1 / 2.0, explodeArea.getY() + v1 / 2.0, explodeArea.getWidth() - h1, explodeArea.getHeight() - v1 );

        int depth = (int)(pieArea.getHeight() * this.depthFactor);
        // the link area defines the dog-leg point for the linking lines to
        // the labels
        Rectangle2D linkArea = new Rectangle2D.Double( linkX, linkY, linkW, linkH - depth );
        state.setLinkArea( linkArea );

        state.setPieArea( pieArea );
        state.setPieCenterX( pieArea.getCenterX() );
        state.setPieCenterY( pieArea.getCenterY() - depth / 2.0 );
        state.setPieWRadius( pieArea.getWidth() / 2.0 );
        state.setPieHRadius( (pieArea.getHeight() - depth) / 2.0 );

        drawBackground( g2, plotArea );
        // get the data source - return if null;
        PieDataset dataset = getDataset();
        if( DatasetUtilities.isEmptyOrNull( getDataset() ) ) {
            drawNoDataMessage( g2, plotArea );
            g2.setClip( savedClip );
            drawOutline( g2, plotArea );
            return;
        }

        // if too any elements
        if( dataset.getKeys().size() > plotArea.getWidth() ) {
            String text = "Too many elements";
            Font sfont = new Font( "dialog", Font.BOLD, 10 );
            g2.setFont( sfont );
            FontMetrics fm = g2.getFontMetrics( sfont );
            int stringWidth = fm.stringWidth( text );

            g2.drawString( text, (int)(plotArea.getX() + (plotArea.getWidth() - stringWidth) / 2), (int)(plotArea.getY() + (plotArea.getHeight() / 2)) );
            return;
        }

        // if we are drawing a perfect circle, we need to readjust the top left
        // coordinates of the drawing area for the arcs to arrive at this
        // effect.
        if( isCircular() ) {
            double min = Math.min( plotArea.getWidth(), plotArea.getHeight() ) / 2;
            plotArea = new Rectangle2D.Double( plotArea.getCenterX() - min, plotArea.getCenterY() - min, 2 * min, 2 * min );
        }
        // get a list of keys...
        List sectionKeys = dataset.getKeys();

        if( sectionKeys.size() == 0 ) {
            return;
        }

        // establish the coordinates of the top left corner of the drawing area
        double arcX = pieArea.getX();
        double arcY = pieArea.getY();

        // g2.clip(clipArea);
        Composite originalComposite = g2.getComposite();
        g2.setComposite( AlphaComposite.getInstance( AlphaComposite.SRC_OVER, getForegroundAlpha() ) );

        double totalValue = DatasetUtilities.calculatePieDatasetTotal( dataset );
        double runningTotal = 0;
        if( depth < 0 ) {
            return; // if depth is negative don't draw anything
        }

        Ellipse2D top = new Ellipse2D.Double( pieArea.getX(), pieArea.getY(), pieArea.getWidth(), pieArea.getHeight() - depth );

        Ellipse2D bottom = new Ellipse2D.Double( pieArea.getX(), pieArea.getY() + depth, pieArea.getWidth(), pieArea.getHeight() - depth );

        Rectangle2D lower = new Rectangle2D.Double( top.getX(), top.getCenterY(), pieArea.getWidth(), bottom.getMaxY() - top.getCenterY() );

        Rectangle2D upper = new Rectangle2D.Double( pieArea.getX(), top.getY(), pieArea.getWidth(), bottom.getCenterY() - top.getY() );

        Area a = new Area( top );
        a.add( new Area( lower ) );
        Area b = new Area( bottom );
        b.add( new Area( upper ) );
        Area pie = new Area( a );
        pie.intersect( b );

        Area front = new Area( pie );
        front.subtract( new Area( top ) );

        Area back = new Area( pie );
        back.subtract( new Area( bottom ) );

        frontPie = (Area)front.clone();
        backPie = (Area)back.clone();

        ArrayList<Arc2D.Double> arcList = new ArrayList<Arc2D.Double>();
        int[] arcListIndex;
        Arc2D.Double arc;
        boolean explodeNext = false;

        Iterator iterator = sectionKeys.iterator();
        while( iterator.hasNext() ) {

            Comparable currentKey = (Comparable)iterator.next();
            Number dataValue = dataset.getValue( currentKey );
            if( dataValue == null ) {
                arcList.add( null );
                continue;
            }
            double value = dataValue.doubleValue();
            if( value <= 0 ) {
                arcList.add( null );
                continue;
            }
            double startAngle = getStartAngle();
            double direction = getDirection().getFactor();
            double angle1 = startAngle + (direction * (runningTotal * 360)) / totalValue;
            double angle2 = startAngle + (direction * (runningTotal + value) * 360) / totalValue;
            if( Math.abs( angle2 - angle1 ) > getMinimumArcAngleToDraw() ) {
                if( getExplodePercent( currentKey ) == 0.0 ) {
                    arcList.add( new Arc2D.Double( arcX, arcY + depth, pieArea.getWidth(), pieArea.getHeight() - depth, angle1, angle2 - angle1, Arc2D.PIE ) );
                } else {
                    double ep = 0.0;
                    double mep = getMaximumExplodePercent();
                    if( mep > 0.0 ) {
                        ep = getExplodePercent( currentKey ) / mep;
                    }
                    Rectangle2D arcBounds = getArcBounds( pieArea, explodeArea, angle1, (angle2 - angle1), ep );
                    arcBounds = new Rectangle2D.Double( arcBounds.getX(), arcBounds.getY() + depth, arcBounds.getWidth(), arcBounds.getHeight() - depth );
                    // +- depth PRÜFEN
                    arcList.add( new Arc2D.Double( arcBounds, angle1, (angle2 - angle1), Arc2D.PIE ) );

                    // Seitenfläche entfernen
                    Arc2D segment = new Arc2D.Double( arcX, arcY + depth, pieArea.getWidth(), pieArea.getHeight() - depth, angle1, angle2 - angle1, Arc2D.PIE );
                    subtractSide( g2, pieArea, segment, front, back, false, true, true );
                    subtractSide( g2, pieArea, segment, front, back, true, false, true );
                }
            } else {
                arcList.add( null );
            }
            runningTotal += value;
        }

        Shape oldClip = g2.getClip();

        // draw the bottom circle
        // ----------------------
        arc = new Arc2D.Double( arcX, arcY + depth, pieArea.getWidth(), pieArea.getHeight() - depth, 0, 360, Arc2D.PIE );

        int categoryCount = arcList.size();
        for( int categoryIndex = 0; categoryIndex < categoryCount; categoryIndex++ ) {
            arc = arcList.get( categoryIndex );
            if( arc == null ) {
                continue;
            }
            Comparable key = getSectionKey( categoryIndex );
            getPiePainter().paintArc( g2, this, key, arc );
        }

        // Seitenfläche
        g2.setPaint( Color.gray );
        if( getMaximumExplodePercent() == 0.0 ) { // Ausgangsvariante
            g2.fill( back );
            g2.fill( front );
        } else {
            g2.fill( backPie );
            g2.fill( frontPie );
        }

        // Reihenfolge beim Zeichnen
        int startIndex = getStartSegment( arcList ); // 90°
        int sIndex = startIndex; // startIndex wird evtl. später verwendet
        arcListIndex = new int[categoryCount];
        if( getDirection() == Rotation.ANTICLOCKWISE ) { // ( evtl. zukünftige Änderung der Reihenfolge ?)
            for( int i = 0; i < categoryCount; i++ ) { // ab 90° -> 0° usw.
                arcListIndex[i] = sIndex--;
                if( sIndex < 0 ) {
                    sIndex = categoryCount - 1;
                }
            }
        } else {
            for( int i = 0; i < categoryCount; i++ ) { // ab 90° -> 0° usw.
                arcListIndex[i] = sIndex++;
                if( sIndex >= categoryCount ) {
                    sIndex = 0;
                }
            }
        }
        // zuerst: 1.+2.Q. dann 4.+3.Q.
        arcListIndex = getEndTo270( arcListIndex, arcList ); // Zeichengrenze 270°

        // Trennflächen innen + Segment-Seitenflächen bei explode
        for( int currentIndex = 0; currentIndex < categoryCount; currentIndex++ ) {

            int categoryIndex = arcListIndex[currentIndex]; // aktuelle Reihenfolge
            boolean firstSegment = (currentIndex == 0);
            boolean lastSegment = isLastSegment( categoryIndex, arcListIndex );

            if( categoryIndex == -1 ) { // Kennzeichen für null-Werte
                continue;
            }

            arc = arcList.get( categoryIndex );
            if( arc == null ) {
                continue;
            }
            Comparable key = getSectionKey( categoryIndex );

            explodeNext = false;
            Comparable keyNext;
            if( (getMaximumExplodePercent() != 0.0) && (getExplodePercent( key ) == 0.0) ) {
                if( (categoryIndex + 1) == categoryCount ) {
                    for( int cati = 0; cati < categoryIndex; cati++ ) {
                        Arc2D.Double arcN = arcList.get( cati );
                        if( arcN == null ) {
                            continue;
                        }
                        keyNext = getSectionKey( cati );
                        if( getExplodePercent( keyNext ) != 0.0 ) {
                            explodeNext = true;
                        }
                        break;
                    }
                } else {
                    int endi = categoryCount;
                    for( int cati = categoryIndex + 1; cati < endi; cati++ ) {
                        Arc2D.Double arcN = arcList.get( cati );
                        if( arcN == null ) {
                            if( (cati + 1) == categoryCount ) {
                                cati = -1;
                                endi = categoryIndex;
                            }
                            continue;
                        }
                        keyNext = getSectionKey( cati );
                        if( getExplodePercent( keyNext ) != 0.0 ) {
                            explodeNext = true;
                        }
                        break;
                    }
                }
            }
            if( (categoryIndex - 1) < 0 ) {
                for( int cati = categoryCount - 1; cati > 0; cati-- ) {
                    Arc2D.Double arcN = arcList.get( cati );
                    if( arcN == null ) {
                        continue;
                    }
                    keyNext = getSectionKey( cati );
                    break;
                }
            } else {
                int endi = 0;
                for( int cati = categoryIndex - 1; cati >= endi; cati-- ) {
                    Arc2D.Double arcN = arcList.get( cati );
                    if( arcN == null ) {
                        if( (cati - 1) == -1 ) {
                            cati = categoryCount - 1;
                            endi = categoryIndex + 1;
                        }
                        continue;
                    }
                    keyNext = getSectionKey( cati );
                    break;
                }
            }

            Point2D p1 = arc.getStartPoint();
            Point2D p2 = arc.getEndPoint();

            // draw the height
            // innere Trenn-Flächen
            GeneralPath polygon1 = getDetachPath( arc, p1, depth ); // Start
            GeneralPath polygon2 = getDetachPath( arc, p2, depth ); // Ende

            double ast = arc.getAngleStart(); // - getStartAngle();
            double aend = arc.getAngleStart() + arc.getAngleExtent();
              
            if( getMaximumExplodePercent() == 0.0 ) { // Ausgangsversion

                drawSideArea( g2, polygon1, key );

                drawSide( g2, pieArea, arc, front, back, key, false );
                drawSide( g2, pieArea, arc, front, back, key, true );
            } else { // Zeichenreihenfolge ermitteln
                int backCode = subtractSide( g2, pieArea, arc, front, back, false, true, false );
                int frontCode = subtractSide( g2, pieArea, arc, front, back, true, false, false );

                // System.out.println( key + " backCode: " + backCode + " frontCode: " + frontCode + " arc-st: " + arc.getAngleStart() + " arc-end: " + aend );

                if( getExplodePercent( key ) == 0.0 ) {
                    switch( backCode ) {
                        case -1:
                            break;
                        case 2:
                            // alles bei frontCode case 2:
                            break;
                        case 5:
                            if( Math.cos( Math.toRadians( aend ) ) > 0 ) { // rechts
                                drawSide( g2, pieArea, arc, front, back, key, false );
                                if( Math.cos( Math.toRadians( ast ) ) < 0 ) { // links
                                    if( lastSegment ) {
                                        GeneralPath polygon3 = getDetachPath( 0, arcListIndex, arcList, depth, false ); // Start
                                        Area sub = new Area( polygon1 );
                                        sub.subtract( new Area( polygon3 ) );
                                        drawSideArea( g2, sub, key );
                                    } else {
                                        drawSideArea( g2, polygon1, key );
                                    }
                                }
                                if( explodeNext ) { // Uhrzeiger
                                    boolean isNextLast = isNextLastSegment( currentIndex + 1, arcListIndex );
                                    if( isNextLast ) { // könnte drawLastSegStartSide() überschreiben
                                        GeneralPath polygon3 = getDetachPath( currentIndex + 1, arcListIndex, arcList, depth, true ); // Start
                                        Area sub = new Area( polygon2 );
                                        sub.subtract( new Area( polygon3 ) );
                                        drawSideArea( g2, sub, key );
                                    } else {
                                        if( lastSegment ) {
                                            GeneralPath polygon3 = getDetachPath( 0, arcListIndex, arcList, depth, true ); // Start
                                            Area sub = new Area( polygon2 );
                                            sub.subtract( new Area( polygon3 ) );
                                            drawSideArea( g2, sub, key );
                                        } else {
                                            drawSideArea( g2, polygon2, key );
                                        }
                                    }
                                }
                            } else {
                                drawSide( g2, pieArea, arc, front, back, key, false );
                                if( explodeNext ) { // Uhrzeiger
                                    drawSideArea( g2, polygon2, key );
                                }
                                boolean isNextLast = isNextLastSegment( currentIndex + 1, arcListIndex );
                                if( isNextLast ) { // könnte drawLastSegStartSide() überschreiben
                                    GeneralPath polygon3 = getDetachPath( currentIndex + 1, arcListIndex, arcList, depth, false ); // Ende
                                    Area sub = new Area( polygon1 );
                                    sub.subtract( new Area( polygon3 ) );
                                    drawSideArea( g2, sub, key );
                                } else {
                                    if( lastSegment ) {
                                        GeneralPath polygon3 = getDetachPath( 0, arcListIndex, arcList, depth, false ); // Ende
                                        Area sub = new Area( polygon1 );
                                        sub.subtract( new Area( polygon3 ) );
                                        drawSideArea( g2, sub, key );
                                        if( Math.cos( Math.toRadians( ast ) ) < 0 ) {
                                            drawSegmentSide( g2, startIndex, arcListIndex, arcList, // Korrektur
                                            state, depth, front, back, true, true );
                                        }
                                    } else {
                                        drawSideArea( g2, polygon1, key );
                                    }
                                }
                            }
                            break;
                        case 15: // ANTICLOCKWISE
                            if( Math.cos( Math.toRadians( aend ) ) > 0 ) {
                                if( explodeNext ) { // (sonst Start-Seite des nächsten)
                                    drawSideArea( g2, polygon2, key );
                                }
                                drawSide( g2, pieArea, arc, front, back, key, false );
                                drawSideArea( g2, polygon1, key ); // -> überschreibt
                                if( lastSegment ) {
                                    drawSegmentSide( g2, startIndex, arcListIndex, arcList, // Korrektur
                                    state, depth, front, back, true, true ); // isFront, toEnd
                                }
                            } else { // links
                                if( Math.cos( Math.toRadians( ast ) ) < 0 ) { // beginnt links
                                    drawSideArea( g2, polygon1, key );
                                    drawSide( g2, pieArea, arc, front, back, key, false );
                                    boolean isNextLast = isNextLastSegment( currentIndex + 1, arcListIndex );
                                    if( isNextLast ) { // könnte drawLastSegStartSide() überschreiben
                                        GeneralPath polygon3 = getDetachPath( currentIndex + 1, arcListIndex, arcList, depth, true ); // Start
                                        Area sub = new Area( polygon2 );
                                        sub.subtract( new Area( polygon3 ) );
                                        drawSideArea( g2, sub, key );
                                    } else {
                                        if( lastSegment && (Math.cos( Math.toRadians( ast ) ) < 0.0) ) { // links
                                            GeneralPath polygon3 = getDetachPath( 0, arcListIndex, arcList, depth, true ); // Start
                                            Area sub = new Area( polygon2 );
                                            sub.subtract( new Area( polygon3 ) );
                                            drawSideArea( g2, sub, key );

                                            drawSegmentSide( g2, startIndex, arcListIndex, arcList, // Korrektur
                                            state, depth, front, back, true, false );
                                        } else {
                                            drawSideArea( g2, polygon2, key );
                                        }
                                    }
                                } else { // beginnt im 1. Q.
                                    drawSide( g2, pieArea, arc, front, back, key, false );
                                    drawSideArea( g2, polygon1, key );
                                    if( lastSegment && (Math.cos( Math.toRadians( ast ) ) < 0.0) ) { // links
                                        GeneralPath polygon3 = getDetachPath( 0, arcListIndex, arcList, depth, true ); // Start
                                        Area sub = new Area( polygon2 );
                                        sub.subtract( new Area( polygon3 ) );
                                        drawSideArea( g2, sub, key );
                                    } else {
                                        drawSideArea( g2, polygon2, key );
                                    }
                                }
                            }
                            break;
                        case 3: // links

                            if( frontCode == 4 ) {
                                drawSide( g2, pieArea, arc, front, back, key, false );
                                if( explodeNext ) { // Uhrzeiger
                                    if( lastSegment && (Math.cos( Math.toRadians( ast ) ) > 0.0) ) {
                                        GeneralPath polygon3 = getDetachPath( 0, arcListIndex, arcList, depth, true ); // Start
                                        Area sub = new Area( polygon2 );
                                        sub.subtract( new Area( polygon3 ) );
                                        drawSideArea( g2, sub, key );
                                    } else {
                                        drawSideArea( g2, polygon2, key );
                                    }
                                }
                                break;
                            }
                        case 13: // ANTICLOCKWISE
                            if( frontCode == 14 ) { // Kombination
                                // evtl. noch andere Varianten ?
                            }
                            break;
                        case 12: // ANTICLOCKWISE
                            if( frontCode == 12 ) {
                                // evtl. noch andere Varianten ?
                            }
                            break;
                        case 6:
                            drawSide( g2, pieArea, arc, front, back, key, false );
                            drawSideArea( g2, polygon1, key );
                            if( explodeNext ) {
                                drawSideArea( g2, polygon2, key );
                            }
                            drawSide( g2, pieArea, arc, front, back, key, true );
                            break;
                        case 16: // ANTICLOCKWISE
                            if( frontCode == 16 ) { // Kombination -> Reihenfolge
                                // evtl. noch andere Varianten ?
                            }
                            break;
                        case 7: // CLOCKWISE
                            if( frontCode == 8 ) { // Kombination Reihenfolge: zuerst
                                drawSide( g2, pieArea, arc, front, back, key, false );
                                if( lastSegment && (Math.cos( Math.toRadians( aend ) ) > 0.0) ) {
                                    // wird beim 1. Segment behandelt
                                } else {
                                    if( lastSegment && (Math.cos( Math.toRadians( ast ) ) < 0.0) ) {
                                        GeneralPath polygon3 = getDetachPath( 0, arcListIndex, arcList, depth, false ); // End
                                        Area sub = new Area( polygon1 );
                                        sub.subtract( new Area( polygon3 ) );
                                        drawSideArea( g2, sub, key );
                                    } else {
                                        drawSideArea( g2, polygon1, key );
                                    }
                                }
                            }
                            break; // evtl. noch andere Varianten ?
                        case 17: // ANTICLOCKWISE
                            if( frontCode == 18 ) { // Kombination
                                // evtl. noch andere Varianten ?
                            }
                            break;
                        default:
                            drawSideArea( g2, polygon1, key );
                            drawSide( g2, pieArea, arc, front, back, key, false );
                            drawSide( g2, pieArea, arc, front, back, key, true );
                            drawSideArea( g2, polygon2, key );

                    }
                    switch( frontCode ) {
                        case -1:
                            break;
                        case 1:
                            if( Math.cos( Math.toRadians( aend ) ) > 0 ) { // rechts ???
                                drawSideArea( g2, polygon1, key );
                                if( explodeNext ) { // Uhrzeiger
                                    drawSideArea( g2, polygon2, key );
                                    if( lastSegment ) {
                                        drawSegmentSide( g2, startIndex, arcListIndex, arcList, // Korrektur
                                        state, depth, front, back, true, false );
                                    }
                                }
                            } else { // links
                                if( explodeNext && !lastSegment ) { // Uhrzeiger
                                    drawSideArea( g2, polygon2, key );
                                }
                                if( !lastSegment ) {
                                    drawSideArea( g2, polygon1, key );
                                } else {
                                    drawSideArea( g2, polygon1, key );
                                    if( Math.cos( Math.toRadians( ast ) ) < 0 ) {
                                        drawSegmentSide( g2, startIndex, arcListIndex, arcList, // Korrektur
                                        state, depth, front, back, true, true );
                                    }
                                }
                            }
                            drawSide( g2, pieArea, arc, front, back, key, true);
                            break;
                        case 11: // ANTICLOCKWISE
                            if( Math.cos( Math.toRadians( ast ) ) < 0 ) { // beginnt links
                                drawSideArea( g2, polygon1, key );
                            }
                            if( Math.cos( Math.toRadians( aend ) ) > 0 ) { // rechts
                                if( explodeNext ) { // (sonst Start-Seite des nächsten)
                                    drawSideArea( g2, polygon2, key );
                                }
                                drawSide( g2, pieArea, arc, front, back, key, true );
                                if( Math.cos( Math.toRadians( ast ) ) > 0 ) { // beginnt rechts
                                    if( lastSegment ) { // evtl. überschrieben
                                        GeneralPath polygon3 = getDetachPath( 0, arcListIndex, arcList, depth, false ); // End
                                        Area sub = new Area( polygon1 );
                                        sub.subtract( new Area( polygon3 ) );
                                        drawSideArea( g2, sub, key );

                                        drawSegmentSide( g2, startIndex, arcListIndex, arcList, state, depth, front, back, true, true ); // isFront
                                    } else {
                                        drawSideArea( g2, polygon1, key );
                                    }
                                }
                            } else {
                                drawSide( g2, pieArea, arc, front, back, key, true );
                                if( explodeNext ) {
                                    if( lastSegment ) {
                                        GeneralPath polygon3 = getDetachPath( 0, arcListIndex, arcList, depth, true ); // Start
                                        Area sub = new Area( polygon2 );
                                        sub.subtract( new Area( polygon3 ) );
                                        drawSideArea( g2, sub, key );

                                        drawSegmentSide( g2, startIndex, arcListIndex, arcList, state, depth, front, back, true, false );
                                    } else {
                                        drawSideArea( g2, polygon2, key );
                                    }
                                }
                            }
                            break;
                        case 2: // Uhrzeiger, start-front, über gesamt-end, end-front
                            // back
                            drawSide( g2, pieArea, arc, front, back, key, false );
                            // front
                            drawSideArea( g2, polygon1, key );
                            if( firstSegment && (Math.cos( Math.toRadians( aend ) ) < 0.0) ) { // 3.Q.
                                drawLastSegStartSide( g2, arcListIndex, arcList, // Start-Seite von lastSegment
                                pieArea, depth, front, back );
                            }
                            drawSide( g2, pieArea, arc, front, back, key, true );
                            if( lastSegment && (Math.cos( Math.toRadians( ast ) ) < 0.0) && (Math.sin( Math.toRadians( ast ) ) < 0.0) ) { // evtl. überschrieben
                                drawSegmentSide( g2, startIndex, arcListIndex, arcList, state, depth, front, back, true, false ); // isFront
                            }
                            if( explodeNext && Math.cos( Math.toRadians( aend ) ) > 0.0 ) {
                                if( lastSegment && (Math.cos( Math.toRadians( ast ) ) < 0.0) ) {
                                    GeneralPath polygon3 = getDetachPath( 0, arcListIndex, arcList, depth, true ); // Start
                                    Area sub = new Area( polygon2 );
                                    sub.subtract( new Area( polygon3 ) );
                                    drawSideArea( g2, sub, key );
                                } else {
                                    drawSideArea( g2, polygon2, key );
                                }
                            }
                            break;
                        case 12: // ANTICLOCKWISE
                            if( backCode == 12 ) { // start-front, über gesamt-end, end-front
                                /*
                                 * // bringt nichts if ( firstSegment ) { if ( (Math.cos( Math.toRadians( ast ) ) > 0) && (Math.cos( Math.toRadians( aend ) ) > 0) ) { // innere Trennfläche von
                                 * lastSegment // paintSide( g2, arcListIndex.length - 1, arcListIndex, arcList, depth, true ); // startSide break; } }
                                 */
                                drawSide( g2, pieArea, arc, front, back, key, false );
                                if( lastSegment && (Math.cos( Math.toRadians( ast ) ) > 0.0) && (Math.sin( Math.toRadians( ast ) ) < 0.0) ) {
                                    GeneralPath polygon3 = getDetachPath( 0, arcListIndex, arcList, depth, false ); // End, 0->startIndex
                                    Area sub = new Area( polygon1 );
                                    sub.subtract( new Area( polygon3 ) );
                                    drawSideArea( g2, sub, key );
                                } else {
                                    drawSideArea( g2, polygon1, key );
                                }
                                if( explodeNext ) {
                                    if( lastSegment && (Math.cos( Math.toRadians( aend ) ) < 0.0) && (Math.sin( Math.toRadians( aend ) ) < 0.0) ) {
                                        GeneralPath polygon3 = getDetachPath( 0, arcListIndex, arcList, depth, true ); // Start
                                        Area sub = new Area( polygon2 );
                                        sub.subtract( new Area( polygon3 ) );
                                        drawSideArea( g2, sub, key );
                                    } else {
                                        drawSideArea( g2, polygon2, key );
                                    }
                                }
                                drawSide( g2, pieArea, arc, front, back, key, true );
                                if( lastSegment && (Math.cos( Math.toRadians( ast ) ) > 0.0) ) {
                                    drawSegmentSide( g2, startIndex, arcListIndex, arcList, state, depth, front, back, true, false ); // isFront
                                }
                            }
                            break;
                        case 4: // beginnt bei case 3
                            if( firstSegment && (Math.cos( Math.toRadians( ast ) ) > 0.0) ) { // 2.Q.
                                drawLastSegStartSide( g2, arcListIndex, arcList, // Start-Seite von lastSegment
                                pieArea, depth, front, back );
                            }
                            if( Math.cos( Math.toRadians( ast ) ) < 0 ) { // beginnt links
                                boolean isNextLast = isNextLastSegment( currentIndex + 1, arcListIndex );
                                if( isNextLast ) { // könnte drawLastSegStartSide() überschreiben
                                    GeneralPath polygon3 = getDetachPath( currentIndex + 1, arcListIndex, arcList, depth, false ); // End
                                    Area sub = new Area( polygon1 );
                                    sub.subtract( new Area( polygon3 ) );
                                    drawSideArea( g2, sub, key );
                                } else {
                                    if( !lastSegment ) {
                                        drawSideArea( g2, polygon1, key );
                                    } else { // evtl. von Vorgänger überschrieben
                                        drawSideArea( g2, polygon1, key );
                                        drawSegmentSide( g2, startIndex, arcListIndex, arcList, // Korrektur
                                        state, depth, front, back, true, true );
                                    }
                                }
                            } else {
                                drawSideArea( g2, polygon1, key );
                            }
                            drawSide( g2, pieArea, arc, front, back, key, true );
                            break;
                        case 14: // ANTICLOCKWISE
                            if( firstSegment ) { // Start-Seite von lastSegment
                                drawLastSegStartSide( g2, arcListIndex, arcList, pieArea, depth, front, back );
                            }
                            if( backCode == 13 ) {
                                if( Math.cos( Math.toRadians( aend ) ) > 0 ) { // 1. Q.
                                    if( explodeNext ) {
                                        drawSideArea( g2, polygon2, key );
                                    }
                                    drawSide( g2, pieArea, arc, front, back, key, false );
                                } else {
                                    drawSide( g2, pieArea, arc, front, back, key, false );
                                    if( explodeNext ) {
                                        if( lastSegment && (Math.cos( Math.toRadians( aend ) ) < 0) ) {
                                            GeneralPath polygon3 = getDetachPath( 0, arcListIndex, arcList, depth, true ); // Start
                                            Area sub = new Area( polygon2 );
                                            sub.subtract( new Area( polygon3 ) );
                                            drawSideArea( g2, sub, key );
                                        } else {
                                            if( firstSegment && (Math.cos( Math.toRadians( aend ) ) < 0) ) {
                                                // lastIndex durch drawLastSegStartSide()
                                                GeneralPath polygon3 = getDetachPath( arcListIndex.length - 1, arcListIndex, arcList, depth, true );
                                                // GeneralPath polygon4 = getDetachPath ( arcListIndex.length - 1, arcListIndex, arcList, depth, false );
                                                Area sub = new Area( polygon2 );
                                                sub.subtract( new Area( polygon3 ) ); // Korrektur: könnte Seite aus drawLastSegStartSide überschreiben
                                                drawSideArea( g2, sub, key );
                                            } else {
                                                drawSideArea( g2, polygon2, key );
                                            }
                                        }
                                    }
                                }
                                if( lastSegment && (Math.sin( Math.toRadians( ast ) ) < 0.0) && (Math.cos( Math.toRadians( ast ) ) > 0.0) ) { // 2.Q.
                                    GeneralPath polygon3 = getDetachPath( 0, arcListIndex, arcList, depth, false );
                                    Area sub = new Area( polygon1 );
                                    sub.subtract( new Area( polygon3 ) );
                                    drawSideArea( g2, sub, key );
                                    // überschreibt Außenseite
                                    drawSegmentSide( g2, startIndex, arcListIndex, arcList, // Korrektur
                                    state, depth, front, back, true, true ); // isFront
                                } else {
                                    drawSideArea( g2, polygon1, key );
                                }
                                drawSide( g2, pieArea, arc, front, back, key, true );
                            }
                            break; // evtl. noch andere ?
                        case 6:
                            // bei backCode
                            break;
                        case 16: // ANTICLOCKWISE start-back, end-back, über gesamt-front
                            drawSide( g2, pieArea, arc, front, back, key, false );
                            drawSideArea( g2, polygon1, key );
                            drawSideArea( g2, polygon2, key );
                            drawSide( g2, pieArea, arc, front, back, key, true );
                            break;
                        case 8: // CLOCKWISE
                            if( backCode == 7 ) { // Kombination (wie 17/18)
                                if( firstSegment && ((Math.cos( Math.toRadians( aend ) ) < 0.0) || (Math.cos( Math.toRadians( ast ) ) > 0.0)) ) {
                                    drawLastSegStartSide( g2, arcListIndex, arcList, pieArea, depth, front, back ); // Start-Seite von lastSegment
                                }
                                if( explodeNext ) {
                                    if( lastSegment && (Math.cos( Math.toRadians( aend ) ) > 0.0) ) {
                                        // wird beim 1. Segment behandelt, langt nicht
                                        GeneralPath polygon3 = getDetachPath( 0, arcListIndex, arcList, depth, true ); // Start
                                        Area sub = new Area( polygon2 );
                                        sub.subtract( new Area( polygon3 ) );
                                        drawSideArea( g2, sub, key );
                                    } else {
                                        drawSideArea( g2, polygon2, key );
                                    }
                                }
                                drawSide( g2, pieArea, arc, front, back, key, true );
                            }
                            break;
                        case 18: // ANTICLOCKWISE
                            if( backCode == 17 ) { // Kombination
                                if( lastSegment && (Math.cos( Math.toRadians( ast ) ) > 0.0) ) {
                                    // wird beim 1. Segment behandelt
                                } else {
                                    drawSide( g2, pieArea, arc, front, back, key, false );
                                    drawSideArea( g2, polygon1, key ); // 17
                                    if( lastSegment ) {
                                        if( Math.cos( Math.toRadians( aend ) ) < 0.0 ) {
                                            drawSegmentSide( g2, startIndex, arcListIndex, arcList, state, depth, front, back, true, false ); // isFront
                                        } else {
                                            drawSegmentSide( g2, startIndex, arcListIndex, arcList, state, depth, front, back, true, true ); // isFront
                                        }
                                    }
                                }
                                if( explodeNext /* && Math.cos( Math.toRadians( aend ) ) < 0 */) { // könnte in Q2 überschreiben
                                    if( lastSegment ) {
                                        // (1. Variante: schon bei firstSegment - aufwendig)
                                        GeneralPath polygon3 = getDetachPath( 0, arcListIndex, arcList, depth, true ); // Start, 0 -> startIndex
                                        Area sub = new Area( polygon2 );
                                        sub.subtract( new Area( polygon3 ) );
                                        drawSideArea( g2, sub, key );
                                    } else {
                                        drawSideArea( g2, polygon2, key );
                                    }
                                }
                                drawSide( g2, pieArea, arc, front, back, key, true );
                            }
                            // evtl. noch andere Varianten ?
                            break;
                        default:
                            drawSideArea( g2, polygon1, key );
                            drawSide( g2, pieArea, arc, front, back, key, false );
                            drawSide( g2, pieArea, arc, front, back, key, true );
                            drawSideArea( g2, polygon2, key );
                            break;
                    }
                } else { // explode
                    createExplodeArea( new Rectangle2D.Double( arc.getX(), arc.getY(), arc.getWidth(), arc.getHeight() ), depth );
                    switch( backCode ) {
                        case -1:
                            break;
                        case 2:
                            // alles bei frontCode case 2:
                            break;
                        case 5:
                            if( Math.cos( Math.toRadians( aend ) ) > 0 ) {
                                if( Math.cos( Math.toRadians( ast ) ) < 0 ) { // beginnt links
                                    drawSide( g2, explodeArea, arc, frontExplode, backExplode, key, false );
                                    drawSideArea( g2, polygon1, key );
                                } else {
                                    boolean isNextLast = isNextLastSegment( currentIndex + 1, arcListIndex );
                                    if( isNextLast ) { // könnte drawLastSegStartSide() überschreiben
                                        GeneralPath polygon3 = getDetachPath( currentIndex + 1, arcListIndex, arcList, depth, true ); // Start
                                        Area sub = new Area( polygon1 );
                                        sub.subtract( new Area( polygon3 ) );
                                        drawSideArea( g2, sub, key );
                                    } else {
                                        drawSideArea( g2, polygon1, key );
                                    }
                                    drawSide( g2, explodeArea, arc, frontExplode, backExplode, key, false );
                                }
                                boolean isNextLast = isNextLastSegment( currentIndex + 1, arcListIndex );
                                if( isNextLast ) { // könnte drawLastSegStartSide() überschreiben
                                    GeneralPath polygon3 = getDetachPath( currentIndex + 1, arcListIndex, arcList, depth, true ); // Start
                                    Area sub = new Area( polygon2 );
                                    sub.subtract( new Area( polygon3 ) );
                                    drawSideArea( g2, sub, key );
                                } else {
                                    if( lastSegment ) { // Q2
                                        GeneralPath polygon3 = getDetachPath( 0, arcListIndex, arcList, depth, true ); // Start
                                        Area sub = new Area( polygon2 );
                                        sub.subtract( new Area( polygon3 ) );
                                        drawSideArea( g2, sub, key );

                                        Area frontExplodeRett = frontExplode;
                                        Area backExplodeRett = backExplode;
                                        drawSegmentSide( g2, startIndex, arcListIndex, arcList, // Korrektur
                                        state, depth, front, back, true, false ); // vorn, Start
                                        frontExplode = frontExplodeRett;
                                        backExplode = backExplodeRett;
                                    } else {
                                        drawSideArea( g2, polygon2, key );
                                    }
                                }
                            } else { // links
                                boolean isNextLast = isNextLastSegment( currentIndex + 1, arcListIndex );
                                if( isNextLast ) {
                                    GeneralPath polygon3 = getDetachPath( currentIndex + 1, arcListIndex, arcList, depth, false ); // Ende
                                    Area sub = new Area( polygon2 );
                                    sub.subtract( new Area( polygon3 ) );
                                    drawSideArea( g2, sub, key );
                                } else {
                                    drawSideArea( g2, polygon2, key );
                                }
                                drawSide( g2, explodeArea, arc, frontExplode, backExplode, key, false );
                                if( isNextLast ) { // könnte drawLastSegStartSide() überschreiben
                                    GeneralPath polygon3 = getDetachPath( currentIndex + 1, arcListIndex, arcList, depth, false ); // Ende
                                    Area sub = new Area( polygon1 );
                                    sub.subtract( new Area( polygon3 ) );
                                    drawSideArea( g2, sub, key );
                                } else {
                                    if( lastSegment ) {
                                        GeneralPath polygon3 = getDetachPath( 0, arcListIndex, arcList, depth, false ); // Ende
                                        Area sub = new Area( polygon1 );
                                        sub.subtract( new Area( polygon3 ) );
                                        drawSideArea( g2, sub, key );

                                        drawSegmentSide( g2, startIndex, arcListIndex, arcList, // Korrektur
                                        state, depth, front, back, true, true ); // vorn, Ende
                                    } else {
                                        drawSideArea( g2, polygon1, key );
                                    }
                                }
                            }
                            break;
                        case 15: // ANTICLOCKWISE
                            if( firstSegment ) { // Start-Seite von lastSegment
                                drawLastSegStartSide( g2, arcListIndex, arcList, pieArea, depth, front, back );
                            }
                            if( Math.cos( Math.toRadians( aend ) ) > 0 ) { // Q1
                                drawSideArea( g2, polygon2, key );
                                drawSide( g2, explodeArea, arc, frontExplode, backExplode, key, false );
                                drawSideArea( g2, polygon1, key );
                                if( lastSegment ) {
                                    drawSegmentSide( g2, startIndex, arcListIndex, arcList, // Korrektur
                                    state, depth, front, back, true, true ); // vorn, Endbogen
                                }
                            } else { // links
                                if( Math.cos( Math.toRadians( ast ) ) < 0 ) { // beginnt links
                                    boolean isNextLast = isNextLastSegment( currentIndex + 1, arcListIndex ); // last schon bei firstSegment behandelt
                                    if( isNextLast ) { // könnte drawLastSegStartSide() überschreiben
                                        GeneralPath polygon3 = getDetachPath( currentIndex + 1, arcListIndex, arcList, depth, true ); // Start
                                        Area sub = new Area( polygon1 );
                                        sub.subtract( new Area( polygon3 ) );
                                        drawSideArea( g2, sub, key );
                                    } else {
                                        drawSideArea( g2, polygon1, key );
                                    }
                                    drawSide( g2, explodeArea, arc, frontExplode, backExplode, key, false );
                                    if( isNextLast ) { // könnte drawLastSegStartSide() überschreiben
                                        GeneralPath polygon3 = getDetachPath( currentIndex + 1, arcListIndex, arcList, depth, true ); // Start
                                        Area sub = new Area( polygon2 );
                                        sub.subtract( new Area( polygon3 ) );
                                        drawSideArea( g2, sub, key );
                                    } else {
                                        if( lastSegment ) {
                                            GeneralPath polygon3 = getDetachPath( 0, arcListIndex, arcList, depth, true ); // Ende
                                            Area sub = new Area( polygon2 );
                                            sub.subtract( new Area( polygon3 ) );
                                            drawSideArea( g2, sub, key ); // überschreibt evtl. first

                                            drawSegmentSide( g2, startIndex, arcListIndex, arcList, // Korrektur vordere Seitenfläche
                                            state, depth, front, back, true, false ); // isFront, Start
                                        } else {
                                            drawSideArea( g2, polygon2, key );
                                        }
                                    }
                                } else { // beginnt im 1. Q.
                                    drawSide( g2, explodeArea, arc, frontExplode, backExplode, key, false );
                                    drawSideArea( g2, polygon1, key );
                                    drawSideArea( g2, polygon2, key );
                                }
                            }
                            break;
                        case 12: // ANTICLOCKWISE
                            /*if( frontCode == 12 ) {

                            }*/
                            break; // evtl. noch andere Varianten ?
                        case 3:
                            if( frontCode == 4 ) {
                                // in 45

                            }
                            break;
                        case 13: // ANTICLOCKWISE
                            if( frontCode == 14 ) { // zeichnet zuerst 14
                                //drawSide( g2, pieArea, arc, frontExplode, backExplode, paint, outlinePaint, outlineStroke, false, true ); 
                                //paintSide( g2, polygon2, paint, outlinePaint, outlineStroke);
                            }
                            break; // evtl. noch andere Varianten ?
                        case 6:
                            drawSide( g2, explodeArea, arc, frontExplode, backExplode, key, false );
                            drawSideArea( g2, polygon1, key );
                            drawSideArea( g2, polygon2, key );
                            drawSide( g2, explodeArea, arc, frontExplode, backExplode, key, true );
                            break;
                        case 16: // ANTICLOCKWISE
                            if( frontCode == 16 ) { // Kombination -> Reihenfolge
                                // evtl. noch andere Varianten ?
                            }
                            break;
                        case 7: // CLOCKWISE
                            if( frontCode == 8 ) { // Kombination Reihenfolge: zuerst
                                drawSide( g2, explodeArea, arc, frontExplode, backExplode, key, false );
                                if( lastSegment && (Math.cos( Math.toRadians( aend ) ) > 0.0) ) {
                                    // wird beim firstSegment behandelt
                                } else {
                                    drawSideArea( g2, polygon1, key );
                                }
                            }
                            break; // evtl. noch andere Varianten ?
                        case 17: // ANTICLOCKWISE
                            if( frontCode == 18 ) { // Kombination -> Reihenfolge
                                // evtl. noch andere Varianten ?
                            }
                            break;
                        default:
                            drawSideArea( g2, polygon1, key );
                            drawSide( g2, explodeArea, arc, frontExplode, backExplode, key, false );
                            drawSide( g2, explodeArea, arc, frontExplode, backExplode, key, true);
                            drawSideArea( g2, polygon2, key );

                    }
                    switch( frontCode ) {
                        case -1:
                            break;
                        case 6:
                            // bei backCode
                            break;
                        case 1:
                            if( Math.cos( Math.toRadians( aend ) ) > 0 ) { // rechts
                                drawSideArea( g2, polygon1, key );
                                drawSideArea( g2, polygon2, key );
                                if( lastSegment ) {
                                    Area frontExplodeRett = frontExplode;
                                    Area backExplodeRett = backExplode;
                                    drawSegmentSide( g2, startIndex, arcListIndex, arcList, // Korrektur
                                    state, depth, front, back, true, false );
                                    frontExplode = frontExplodeRett;
                                    backExplode = backExplodeRett;
                                }
                            } else { // links
                                if( !lastSegment ) {
                                    drawSideArea( g2, polygon2, key );
                                }
                                if( lastSegment ) {
                                    // 1.wird beim Start-Segment gezeichnet, 2. langt nicht bei kleinem Winkel
                                    GeneralPath polygon3 = getDetachPath( 0, arcListIndex, arcList, depth, false );
                                    Area sub = new Area( polygon1 );
                                    sub.subtract( new Area( polygon3 ) );
                                    drawSideArea( g2, sub, key );

                                    if( Math.cos( Math.toRadians( ast ) ) < 0 ) {
                                        Area frontExplodeRett = frontExplode;
                                        Area backExplodeRett = backExplode;
                                        drawSegmentSide( g2, startIndex, arcListIndex, arcList,   // Korrektur
                                                         state, depth, front, back, true, true ); // vorn, Ende
                                        frontExplode = frontExplodeRett;
                                        backExplode = backExplodeRett;
                                    }
                                } else {
                                    drawSideArea( g2, polygon1, key );
                                }
                            }
                            drawSide( g2, explodeArea, arc, frontExplode, backExplode, key, true );
                            break;
                        case 11: // ANTICLOCKWISE
                            if( Math.cos( Math.toRadians( ast ) ) < 0 ) { // beginnt links
                                if( !lastSegment ) {
                                    drawSideArea( g2, polygon1, key );
                                }
                            }
                            if( Math.cos( Math.toRadians( aend ) ) > 0 ) { // rechts
                                if( lastSegment ) {
                                    GeneralPath polygon3 = getDetachPath( 0, arcListIndex, arcList, depth, true );
                                    Area sub = new Area( polygon2 );
                                    sub.subtract( new Area( polygon3 ) );
                                    drawSideArea( g2, sub, key );
                                } else {
                                    drawSideArea( g2, polygon2, key );
                                }
                                if( Math.cos( Math.toRadians( ast ) ) > 0 ) { // beginnt rechts
                                    if( lastSegment ) {
                                        GeneralPath polygon3 = getDetachPath( 0, arcListIndex, arcList, depth, false );
                                        Area sub = new Area( polygon1 );
                                        sub.subtract( new Area( polygon3 ) );
                                        drawSideArea( g2, sub, key );
                                        Area frontExplodeRett = frontExplode;
                                        Area backExplodeRett = backExplode;
                                        drawSegmentSide( g2, startIndex, arcListIndex, arcList, // Korrektur
                                        state, depth, front, back, true, true ); // vorn, Bogen-Ende
                                        frontExplode = frontExplodeRett;
                                        backExplode = backExplodeRett;
                                    } else {
                                        drawSideArea( g2, polygon1, key );
                                    }
                                }
                                drawSide( g2, explodeArea, arc, frontExplode, backExplode, key, true );
                            } else {
                                /*
                                 * drawSide( g2, explodeArea, arc, frontExplode, backExplode, paint, outlinePaint, outlineStroke, true, false );
                                 */
                                if( !lastSegment ) {
                                    drawSideArea( g2, polygon2, key );
                                } else {
                                    drawSideArea( g2, polygon2, key );
                                    Area frontExplodeRett = frontExplode;
                                    Area backExplodeRett = backExplode;
                                    drawSegmentSide( g2, startIndex, arcListIndex, arcList, // Korrektur
                                    state, depth, front, back, true, false ); // isFront
                                    frontExplode = frontExplodeRett;
                                    backExplode = backExplodeRett;
                                }
                                drawSide( g2, explodeArea, arc, frontExplode, backExplode, key, true );
                            }
                            break;
                        case 2: // Uhrzeiger, start-front, über gesamt-end, end-front
                            drawSide( g2, explodeArea, arc, frontExplode, backExplode, key, false );
                            drawSideArea( g2, polygon1, key );
                            drawSideArea( g2, polygon2, key );
                            drawSide( g2, explodeArea, arc, frontExplode, backExplode, key, true );
                            break;
                        case 12: // ANTICLOCKWISE
                            if( backCode == 12 ) {
                                drawSide( g2, explodeArea, arc, frontExplode, backExplode, key, false );
                                if( lastSegment && (Math.sin( Math.toRadians( ast ) ) < 0.0) && (Math.cos( Math.toRadians( ast ) ) > 0.0) ) { // 2.Q.
                                    GeneralPath polygon3 = getDetachPath( 0, arcListIndex, arcList, depth, false );
                                    Area sub = new Area( polygon1 );
                                    sub.subtract( new Area( polygon3 ) );
                                    drawSideArea( g2, sub, key );
                                } else {
                                    drawSideArea( g2, polygon1, key );
                                }
                                if( lastSegment && (Math.sin( Math.toRadians( aend ) ) < 0.0) && (Math.cos( Math.toRadians( aend ) ) < 0.0) ) { // 3.Q.
                                    GeneralPath polygon3 = getDetachPath( 0, arcListIndex, arcList, depth, true );
                                    Area sub = new Area( polygon2 );
                                    sub.subtract( new Area( polygon3 ) );
                                    drawSideArea( g2, sub, key );
                                } else {
                                    drawSideArea( g2, polygon2, key );
                                }
                                /*
                                 * drawSide( g2, explodeArea, arc, frontExplode, backExplode, paint, outlinePaint, outlineStroke, true, false );
                                 */
                                if( lastSegment && (Math.sin( Math.toRadians( ast ) ) < 0.0) && (Math.cos( Math.toRadians( ast ) ) > 0.0) ) { // 2.Q.
                                    drawSegmentSide( g2, startIndex, arcListIndex, arcList, // Korrektur
                                    state, depth, front, back, true, false ); // isFront
                                }
                                if( lastSegment && (Math.sin( Math.toRadians( aend ) ) < 0.0) && (Math.cos( Math.toRadians( aend ) ) < 0.0) ) { // 3.Q.
                                    drawSegmentSide( g2, startIndex, arcListIndex, arcList, // Korrektur
                                    state, depth, front, back, true, false ); // isFront
                                }
                                drawSide( g2, explodeArea, arc, frontExplode, backExplode, key, true );
                            }
                            break;
                        case 4:
                            // beginnt bei case 3: Reihenfolge ???

                            if( !lastSegment ) { // so einbauen
                                drawSide( g2, explodeArea, arc, frontExplode, backExplode, key, false );
                            }
                            if( Math.cos( Math.toRadians( aend ) ) > 0.0 ) { // sichtbar
                                drawSideArea( g2, polygon2, key );
                            }
                            if( firstSegment && (Math.cos( Math.toRadians( ast ) ) > 0.0) ) { // 2.Q.
                                drawLastSegStartSide( g2, arcListIndex, arcList, // Start-Seite von lastSegment
                                pieArea, depth, front, back );
                            }
                            if( Math.cos( Math.toRadians( ast ) ) < 0 ) { // beginnt links
                                boolean isNextLast = isNextLastSegment( currentIndex + 1, arcListIndex );
                                if( isNextLast ) { // könnte drawLastSegStartSide() überschreiben
                                    GeneralPath polygon3 = getDetachPath( currentIndex + 1, arcListIndex, arcList, depth, false ); // End
                                    Area sub = new Area( polygon1 );
                                    //TODO bug
                                    sub.subtract( new Area( polygon3 ) ); 
                                    drawSideArea( g2, sub, key );
                                } else {
                                    drawSideArea( g2, polygon1, key );
                                    if( lastSegment ) {
                                        Area frontExplodeRett = frontExplode;
                                        Area backExplodeRett = backExplode;
                                        drawSegmentSide( g2, startIndex, arcListIndex, arcList, // Korrektur
                                        state, depth, front, back, true, true ); // isFront, Ende
                                        frontExplode = frontExplodeRett;
                                        backExplode = backExplodeRett;
                                    }
                                }
                            } else {
                                drawSideArea( g2, polygon1, key );
                            }
                            drawSide( g2, explodeArea, arc, frontExplode, backExplode, key, true );
                            break;
                        case 14:
                            if( backCode == 13 ) { // (Start links mit 14)
                                if( firstSegment ) { // Start-Seite von lastSegment
                                    drawLastSegStartSide( g2, arcListIndex, arcList, pieArea, depth, front, back );
                                }
                                if( Math.cos( Math.toRadians( aend ) ) > 0 ) { // beginnt rechts?)
                                    drawSideArea( g2, polygon2, key );
                                    drawSide( g2, explodeArea, arc, frontExplode, backExplode, key, false );
                                } else {
                                    drawSide( g2, explodeArea, arc, frontExplode, backExplode, key, false );
                                    if( lastSegment && (Math.sin( Math.toRadians( aend ) ) > 0.0) ) { // 4.Q.
                                        GeneralPath polygon3 = getDetachPath( 0, arcListIndex, arcList, depth, true );
                                        Area sub = new Area( polygon2 );
                                        sub.subtract( new Area( polygon3 ) );
                                        drawSideArea( g2, sub, key );
                                    } else {
                                        drawSideArea( g2, polygon2, key );
                                    }
                                }
                                if( lastSegment && (Math.cos( Math.toRadians( ast ) ) > 0.0) ) { // rechts
                                    GeneralPath polygon3 = getDetachPath( 0, arcListIndex, arcList, depth, false );
                                    Area sub = new Area( polygon1 );
                                    sub.subtract( new Area( polygon3 ) );
                                    drawSideArea( g2, sub, key ); // überschreibt Außenseite
                                    Area frontExplodeRett = frontExplode;
                                    Area backExplodeRett = backExplode;
                                    drawSegmentSide( g2, startIndex, arcListIndex, arcList, // Korrektur vordere Seitenfläche
                                    state, depth, front, back, true, true ); // isFront, Ende
                                    frontExplode = frontExplodeRett;
                                    backExplode = backExplodeRett;
                                } else {
                                    drawSideArea( g2, polygon1, key );
                                }
                                drawSide( g2, explodeArea, arc, frontExplode, backExplode, key, true );
                            }
                            break; // evtl. noch andere ?
                        case 16: // ANTICLOCKWISE: starts at back and wraps right around to the back again
                            drawSide( g2, explodeArea, arc, frontExplode, backExplode, key, false );
                            drawSideArea( g2, polygon1, key );
                            drawSideArea( g2, polygon2, key );
                            drawSide( g2, explodeArea, arc, frontExplode, backExplode, key, true );
                            break;
                        case 8: // CLOCKWISE
                            if( backCode == 7 ) { // Kombination (wie 17/18)
                                if( firstSegment && (Math.cos( Math.toRadians( aend ) ) < 0.0) ) { // Start-Seite von lastSegment
                                    drawLastSegStartSide( g2, arcListIndex, arcList, pieArea, depth, front, back );
                                }
                                if( lastSegment && (Math.cos( Math.toRadians( aend ) ) > 0.0) ) {
                                    // wird beim 1. Segment behandelt
                                    if( Math.sin( Math.toRadians( aend ) ) < 0.0 ) {
                                        GeneralPath polygon3 = getDetachPath( 0, arcListIndex, arcList, depth, true );
                                        Area sub = new Area( polygon2 );
                                        sub.subtract( new Area( polygon3 ) );
                                        drawSideArea( g2, sub, key );
                                        // überschreibt Außenseite
                                        Area frontExplodeRett = frontExplode;
                                        Area backExplodeRett = backExplode;
                                        drawSegmentSide( g2, startIndex, arcListIndex, arcList, // Korrektur
                                        state, depth, front, back, true, false ); // isFront
                                        frontExplode = frontExplodeRett;
                                        backExplode = backExplodeRett;
                                    }
                                } else {
                                    drawSideArea( g2, polygon2, key );
                                }
                                drawSide( g2, explodeArea, arc, frontExplode, backExplode, key, true );
                            }
                        case 18: // ANTICLOCKWISE
                            if( backCode == 17 ) { // Kombination
                                if( firstSegment && (Math.cos( Math.toRadians( ast ) ) < 0.0) ) { // -> Start-Seite von lastSegment
                                    /*
                                     * drawLastSegStartSide( g2, arcListIndex, arcList, pieArea, depth, front, back );
                                     */
                                }
                                if( Math.cos( Math.toRadians( ast ) ) > 0 ) { // (beginnt rechts)
                                    if( !lastSegment ) {
                                        drawSide( g2, explodeArea, arc, frontExplode, backExplode, key, false );
                                        drawSideArea( g2, polygon1, key );
                                    }
                                    if( lastSegment ) { // bringt nichts -> muß Start-Segment sein
                                        GeneralPath polygon3 = getDetachPath( 0, arcListIndex, arcList, depth, false );
                                        Area sub = new Area( polygon1 );
                                        sub.subtract( new Area( polygon3 ) );
                                        drawSideArea( g2, sub, key );
                                    }
                                } else {
                                    if( !lastSegment ) {
                                        drawSideArea( g2, polygon1, key );
                                    }
                                    drawSide( g2, explodeArea, arc, frontExplode, backExplode, key, false );
                                }
                                if( lastSegment && Math.sin( Math.toRadians( aend ) ) < 0 && Math.cos( Math.toRadians( aend ) ) < 0 ) { // Sicherung; bei firstSegment
                                    // bei firstSegment, langt nicht, schneidet auch Außenfläche
                                    drawSideArea( g2, polygon2, key );
                                    Area frontExplodeRett = frontExplode;
                                    Area backExplodeRett = backExplode;
                                    drawSegmentSide( g2, startIndex, arcListIndex, arcList, // Korrektur
                                    state, depth, front, back, true, false ); // isFront
                                    frontExplode = frontExplodeRett;
                                    backExplode = backExplodeRett;
                                } else {
                                    drawSideArea( g2, polygon2, key );
                                }
                                drawSide( g2, explodeArea, arc, frontExplode, backExplode, key, true );
                            }
                            // evtl. noch andere Varianten ?
                            break;
                        default: // Sicherung
                            drawSideArea( g2, polygon1, key );
                            drawSide( g2, explodeArea, arc, frontExplode, backExplode, key, false );
                            drawSide( g2, explodeArea, arc, frontExplode, backExplode, key, true );
                            drawSideArea( g2, polygon2, key );
                    }
                }
            }

        }

        // cycle through once drawing only the sides at the back...
        if( (getMaximumExplodePercent() == 0.0) ) { // Ausgangsvariante bleibt
            int cat = 0;
            iterator = arcList.iterator();
            while( iterator.hasNext() ) {
                Arc2D segment = (Arc2D)iterator.next();
                if( segment != null ) {
                    Comparable key = getSectionKey( cat );
                    drawSide( g2, pieArea, segment, front, back, key, false );
                }
                cat++;
            }

            // cycle through again drawing only the sides at the front...
            cat = 0;
            iterator = arcList.iterator();
            while( iterator.hasNext() ) {
                Arc2D segment = (Arc2D)iterator.next();
                if( segment != null ) {
                    Comparable key = getSectionKey( cat );
                    drawSide( g2, pieArea, segment, front, back, key, true );
                }
                cat++;
            }
        }
        g2.setClip( oldClip );

        // draw the sections at the top of the pie (and set up tooltips)...
        Arc2D.Double upperArc;
        for( int currentIndex = 0; currentIndex < categoryCount; currentIndex++ ) {

            int sectionIndex = arcListIndex[currentIndex]; // aktuelle Reihenfolge
            if( sectionIndex == -1 ) { // Kennzeichen für null-Werte
                continue;
            }

            arc = arcList.get( sectionIndex );
            if( arc == null ) {
                continue;
            }
            Comparable currentKey = (Comparable)sectionKeys.get( sectionIndex );
            if( getExplodePercent( currentKey ) == 0.0 ) {
                upperArc = new Arc2D.Double( arcX, arcY, pieArea.getWidth(), pieArea.getHeight() - depth, arc.getAngleStart(), arc.getAngleExtent(), Arc2D.PIE );
            } else {
                upperArc = new Arc2D.Double( arc.getX(), arc.getY() - depth, arc.getWidth(), arc.getHeight(), arc.getAngleStart(), arc.getAngleExtent(), Arc2D.PIE );
            }
            getPiePainter().paintArc( g2, this, currentKey, upperArc );
            // add a tooltip for the section...
            if( info != null ) {
                EntityCollection entities = info.getOwner().getEntityCollection();
                if( entities != null ) {
                    String tip = null;
                    PieToolTipGenerator tipster = getToolTipGenerator();
                    if( tipster != null ) {
                        // @mgs: using the method's return value was missing
                        tip = tipster.generateToolTip( dataset, currentKey );
                    }
                    String url = null;
                    if( getURLGenerator() != null ) {
                        url = getURLGenerator().generateURL( dataset, currentKey, getPieIndex() );
                    }
                    PieSectionEntity entity = new PieSectionEntity( upperArc, dataset, getPieIndex(), sectionIndex, currentKey, tip, url );
                    entities.add( entity );
                }
            }
            List keys = dataset.getKeys();
            Rectangle2D adjustedPlotArea = new Rectangle2D.Double( originalPlotArea.getX(), originalPlotArea.getY(), originalPlotArea.getWidth(), originalPlotArea.getHeight() - depth );
            drawLabels( g2, keys, totalValue, adjustedPlotArea, linkArea, state );
        }

        g2.setClip( savedClip );
        g2.setComposite( originalComposite );
        drawOutline( g2, originalPlotArea );
    }

    /**
     * Ermittlung des Start-Segments.
     * Eingestellten getStartAngle() berücksichtigen -> Zeichen-Start bei 90°.
     * @param arcList segments
     * @return index in der liste.
     */
    private int getStartSegment( ArrayList arcList ) {
        int categoryCount = arcList.size();
        int segmentCount = 0;
        int minCount = 4; // 3? darunter Priorität für überstumpfen Winkel
        for( int i = 0; i < categoryCount; i++ ) {
            Arc2D.Double arc = (Arc2D.Double)arcList.get( i );
            if( arc == null ) {
                continue;
            } else {
                segmentCount++;
            }
        }
        if( segmentCount < 2 ) { // "<=" zu aufwendig bei überstumpfen Winkeln
            return 0;
        }
        int beg = 0;
        double cosAlt = 1.0;
        for( int categoryIndex = 0; categoryIndex < categoryCount; categoryIndex++ ) {
            Arc2D.Double arc = (Arc2D.Double)arcList.get( categoryIndex );
            if( arc == null ) {
                continue;
            }
            double start = arc.getAngleStart();
            double extent = arc.getAngleExtent();
            double endAng = start + extent;

            double sinAngS = Math.sin( Math.toRadians( start ) );
            double cosAngS = Math.cos( Math.toRadians( start ) );
            double sinAngE = Math.sin( Math.toRadians( endAng ) );
            double cosAngE = Math.cos( Math.toRadians( endAng ) );

            
           // System.out.println( "\n"+ " startAng: "+ start+" extent: "+ extent+" endAng: "+ endAng );
           //  System.out.println( categoryIndex+" sinAS: "+ sinAngS+" sinAE: "+ sinAngE );
           //   System.out.println( categoryIndex+" cosAS: "+ cosAngS+" cosAE: "+ cosAngE );
             

            if( isAngleAtFront( start ) && !isAngleAtBack( endAng ) && ((extent >= 180.0) || (extent <= -180.0)) ) { // 12, 2
                beg = categoryIndex;
                break;
            }
            if( getDirection() == Rotation.CLOCKWISE && isAngleAtBack( start ) ) { // 7/8
                if( cosAngS < 0.0 ) {
                    if( (cosAngE > 0.0) || (sinAngE < 0 && cosAngE < 0.0) ) {
                        beg = categoryIndex;
                        break;
                    }
                }
            }
            if( isAngleAtBack( start ) && isAngleAtBack( endAng ) ) {
                if( getDirection() == Rotation.ANTICLOCKWISE ) {
                    if( (extent > 180.0) && (cosAngS > 0.0) && (cosAngE > 0.0)  ) { // 16  Q1 -> Q2/Q1
                        beg = categoryIndex;
                        break;
                    }
                    if( (extent > 180.0) && (cosAngE < 0.0) && (segmentCount < minCount) ) { // 16 ???
                        beg = categoryIndex;
                        break;
                    }
                    if( (extent > 180.0) && (cosAngE > 0.0) && (segmentCount < minCount) ) { // 1.Q. 16
                        beg = categoryIndex;
                        break;
                    }
                } else {
                    if( (extent < -180.0) && (cosAngE > 0.0) && (segmentCount < minCount) ) { // 6 ???
                        beg = categoryIndex;
                        break;
                    }
                    if( (extent < -180.0) && (cosAngE < 0.0) && (segmentCount < minCount) ) { // 6 ???
                        beg = categoryIndex;
                        break;
                    }
                }
            }
            if( isAngleAtBack( start ) && isAngleAtFront( endAng ) ) {
                if( getDirection() == Rotation.ANTICLOCKWISE ) { // 17/18
                    if( cosAngS > 0.0 ) { // 1.Q.
                        if( sinAngE < 0.0 ) {
                            beg = categoryIndex;
                            break;
                        } else {
                            continue; // 2.Q.
                        }
                    }
                } else { // 7/8
                    if( cosAngE < 0.0 ) { // 3.Q.
                        continue;
                    }
                }
            }
            if( isAngleAtFront( start ) && isAngleAtBack( endAng ) ) {
                if( getDirection() == Rotation.ANTICLOCKWISE ) {
                    if( cosAngE < 0.0 ) { // 4.Q. 13/14
                        beg = categoryIndex;
                        break;
                    }
                }
            }
            if( sinAngS < 0.0 && sinAngE < 0.0 ) { // vorn
                continue;
            }
            if( cosAngS < 0.0 && cosAngE < 0.0 ) { // beide im 4.Q.
                if( isAngleAtFront( start ) && isAngleAtBack( endAng ) && (extent > 0.0) ) {
                    continue; // 13/14
                } else if( isAngleAtBack( start ) && isAngleAtBack( endAng ) && (extent < 0.0) ) {
                    // 3/4
                } else {
                    continue; // stimmt nicht immer
                }
            }
            if( isAngleAtFront( start ) && isAngleAtBack( endAng ) && (extent < 0.0) ) { // 3/4
                if( cosAngS > 0.0 ) {
                    // continue; // nein
                }
                if( cosAngE > 0.0 ) { // 1.Q.
                    beg = categoryIndex;
                    break;
                }
            }
            // 90°: Betrachtung von links und rechts
            Arc2D.Double arcAlt = (Arc2D.Double)arcList.get( beg );
            if ( arcAlt == null ) {
                beg = categoryIndex;
                if ( Math.abs( cosAngS ) < Math.abs( cosAngE ) ) {
                    cosAlt = Math.abs( cosAngS );
                } else {
                    cosAlt = Math.abs( cosAngE );
                }
                continue;
            }
            if( sinAngS > 0.0 ) {
                double startAlt = arcAlt.getAngleStart();
                double cosStartAlt = Math.cos( Math.toRadians( startAlt ) );
                if( getDirection() == Rotation.CLOCKWISE ) {
                    if( cosAngS < 0.0 ) {
                        if( cosStartAlt > 0.0 ) { // 1.Q. könnte überschrieben werden
                            beg = categoryIndex;
                            cosAlt = Math.abs( cosAngS );
                            continue;
                        }
                        if( cosAngE > 0.0 ) { // Q4 -> Q1, Q2, 7/8
                            beg = categoryIndex;
                            break;
                        }
                    }
                    if( cosAngS > 0.0 && cosStartAlt < 0.0 ) { // 4.Q. hat Vorrang
                        continue;
                    }
                }
                if( Math.abs( cosAngS ) <= cosAlt ) { // 0 ( == bei ANTICLOCKWISE )
                    beg = categoryIndex;
                    cosAlt = Math.abs( cosAngS );
                    if( (getDirection() == Rotation.CLOCKWISE) && (cosAlt == 0) ) {
                        break;
                    }
                }
            }
            if( getDirection() == Rotation.CLOCKWISE ) {
                if( sinAngS < 0.0 && sinAngE > 0.0 ) { // 3/4
                    if( cosAngS > 0 ) { // 2.Q.
                        continue;
                    }
                }
            }
            if( sinAngE > 0.0 ) {
                double endAlt = arcAlt.getAngleStart() + arcAlt.getAngleExtent();
                double cosEndAlt = Math.cos( Math.toRadians( endAlt ) );
                if( getDirection() == Rotation.ANTICLOCKWISE ) {
                    if( cosAngE < 0.0 ) {
                        if( cosEndAlt > 0.0 && (Math.abs( cosAngE ) < cosEndAlt) ) { // 1.Q. könnte überschrieben werden
                            beg = categoryIndex;
                            cosAlt = Math.abs( cosAngE ); // näher an 90°
                            continue;
                        }
                    }
                    if( cosAngE > 0.0 && cosEndAlt < 0.0 ) { // 4.Q. hat Vorrang
                        continue;
                    }
                }
                if( Math.abs( cosAngE ) < cosAlt ) { // 0
                    beg = categoryIndex;
                    cosAlt = Math.abs( cosAngE );
                    if( (getDirection() == Rotation.ANTICLOCKWISE) && (cosAlt == 0) ) {
                        break;
                    }
                }
            }
        }
        //  System.out.println( "\n\tStart-Index: " + beg + " categoryCount: " + categoryCount+" Plot-StartAngle: "+ this.getStartAngle() );
        return beg; // 2. Umspeichern: im 1. Q. anfangen ??? prüfen
    }

    // Index-Array für Abarbeitung der Segmente
    // Reihenfolge 90->270(Uhrzeiger) + Rest 90->270(Gegenrichtung)
    // null-Werte bekommen den Index -1
    private int[] getEndTo270( int[] arcListIndex, ArrayList arcList ) {
        int categoryCount = arcList.size();
        int[] arcListIndex270 = new int[categoryCount];
        for( int i = 0; i < categoryCount; i++ ) {
            arcListIndex270[i] = -1;
        }
        int i = 0;
        int iend = categoryCount;
        for( ; i < categoryCount; i++ ) {
            Arc2D.Double arc = (Arc2D.Double)arcList.get( arcListIndex[i] ); // Start ab 90°
            if( arc == null ) {
                continue;
            }
            double startAng = arc.getAngleStart();
            double cosAngS = Math.cos( Math.toRadians( startAng ) );
            double endAng = startAng + arc.getAngleExtent();
            double cosAngE = Math.cos( Math.toRadians( endAng ) );
            // System.out.println( "\t"+getSectionKey(arcListIndex[i])+" Start-Index: " + i + " cosAng: "+cosAng );
            if( i == 0 ) { // 1. kann links von 90° sein
                arcListIndex270[i] = arcListIndex[i];
            } else {
                if( (getDirection() == Rotation.CLOCKWISE && cosAngE > 0.0) || (getDirection() == Rotation.ANTICLOCKWISE && cosAngS > 0.0) ) { // 1. + 2. Quadrant
                    arcListIndex270[i] = arcListIndex[i];
                } else {
                    iend = i;
                    break;
                }
            }
        }
        /*
         * if ( iend == 1 && (getDirection() == Rotation.CLOCKWISE) ) { // Sonderfall extent > 180° Arc2D.Double arc = (Arc2D.Double) arcList.get( arcListIndex[0] ); double startAng =
         * arc.getAngleStart(); double cosAngS = Math.cos(Math.toRadians( startAng )); double endAng = startAng + arc.getAngleExtent(); double cosAngE = Math.cos(Math.toRadians( endAng )); if (
         * (cosAngS > 0) && (Math.abs( arc.getAngleExtent() ) > 180.0) && (cosAngE < 0) && (Math.sin(Math.toRadians(endAng)) > 0) ) { // 4.Q. // return arcListIndex; // bringt nichts } }
         */
        for( int j = categoryCount - 1; j >= iend; j-- ) {
            // System.out.println( "\t"+getSectionKey(arcListIndex[j])+" Start-Index270 >>>: " + i + " arcListIndex[j]: " + arcListIndex[j] );
            if( (Arc2D.Double)arcList.get( arcListIndex[j] ) == null ) {
                continue;
            }
            arcListIndex270[i++] = arcListIndex[j];
        }
        return arcListIndex270;
    }

    /**
     * Innere Trennfläche für subtract ( z.Z. case: 5, 15 )
     * @param index
     * @param arcListIndex
     * @param arcList
     * @param depth
     * @param startSide
     * @return
     */
    private GeneralPath getDetachPath( int index, int[] arcListIndex, ArrayList arcList, int depth, boolean startSide ) {
        for( ; index < arcListIndex.length; index++ ) {
            if( arcListIndex[index] == -1 ) {
                continue;
            }
            index = arcListIndex[index];
            break;
        }
        Arc2D.Double arc = (Arc2D.Double)arcList.get( index );
        Point2D p3 = arc.getStartPoint(); // Start
        if( !startSide ) {
            p3 = arc.getEndPoint();
        }
        GeneralPath polygon3 = getDetachPath( arc, p3, depth );

        return polygon3;
    }

    // innere Trennfläche
    /**
     * Returns the detached side area as path.
     * @param arc the arc
     * @param p the point
     * @param depth the pie depth
     * @return the path
     */
    private GeneralPath getDetachPath( Arc2D arc, Point2D p, int depth ) {
        GeneralPath polygon = new GeneralPath();
        polygon.moveTo( (float)arc.getCenterX(), (float)arc.getCenterY() );
        polygon.lineTo( (float)arc.getCenterX(), (float)arc.getCenterY() - depth );
        polygon.lineTo( (float)p.getX(), (float)p.getY() - depth );
        polygon.lineTo( (float)p.getX(), (float)p.getY() );
        polygon.closePath();
        return polygon;
    }

    // nach drawANTILastSegStartStartSide: Start-Seitenfläche nicht zeichnen
    private boolean isLastSegment( int index, int[] arcListIndex ) {
        boolean isLast = false;
        for( int i = arcListIndex.length - 1; i >= index; i-- ) {
            if( arcListIndex[i] == -1 ) { // null
                continue;
            }
            if( arcListIndex[i] == index ) {
                isLast = true;
            }
            break;
        }
        return isLast;
    }

    private boolean isNextLastSegment( int currentIndex, int[] arcListIndex ) {
        boolean isNextLast = false;
        if( currentIndex < arcListIndex.length ) {
            isNextLast = isLastSegment( arcListIndex[currentIndex], arcListIndex );
        }
        return isNextLast;
    }

    // Erneuerung Seitenfläche
    // toEnd: Segment-Ende korrigieren
    /**
     * Repaints the side of a pie section.
     * @param g2 the graphics device
     * @param startIndex the index of current arc
     * @param arcListIndex the index array of all arcs
     * @param arcList the array of all arcs
     * @param state the PiePlotState of current arc
     * @param frontU the front of the pie
     * @param backU the back of the pie
     * @param depth the depth factor
     * @param isFront draw the front?
     * @param toEnd draw to end of segment?
     * @see drawSide()
     * @see getDepthFactor ()
     */
    private void drawSegmentSide( Graphics2D g2, int startIndex, int[] arcListIndex, ArrayList arcList, PiePlotState state, int depth, Area frontU, Area backU, boolean isFront, boolean toEnd ) {
        Arc2D.Double segment = (Arc2D.Double)arcList.get( startIndex );
        Comparable keyS = getSectionKey( startIndex );
        Rectangle2D pieArea = state.getPieArea();
        Area front = frontU;
        Area back = backU;
        if( getExplodePercent( keyS ) != 0.0 ) {
            createExplodeArea( new Rectangle2D.Double( segment.getX(), segment.getY(), segment.getWidth(), segment.getHeight() ), depth );
            pieArea = state.getExplodedPieArea();
            front = frontExplode;
            back = backExplode;
        }

        // grob, besser: Korrektur auf Quadranten abstimmen
        Arc2D.Double segment1 = (Arc2D.Double)segment.clone();
        if( toEnd ) { // Korrektur am Bogen-Ende
            segment1.setAngleStart( segment.getAngleStart() + (segment.getAngleExtent() / 2) );
            segment1.setAngleExtent( segment.getAngleExtent() / 2 );
        } else {
            segment1.setAngleExtent( segment.getAngleExtent() / 2 ); // PRÜFEN
        }

        if( isFront ) {
            drawSide( g2, pieArea, segment1, front, back, keyS, true );
        } else {
            drawSide( g2, pieArea, segment1, front, back, keyS, false );
        }
    }

    // ANTI/CLOCKWISE: letztes Segment beginnt im 1.Q.: 17/18
    // 1. Segment zeichnet die Start-fläche des letzten
    private int lastIndex = 0;

    private void drawLastSegStartSide( Graphics2D g2, int[] arcListIndex, ArrayList arcList, Rectangle2D pieArea, int depth, Area frontU, Area backU ) {
        lastIndex = 0;
        for( int i = arcListIndex.length - 1; i >= 0; i-- ) {
            if( arcListIndex[i] == -1 ) { // null
                continue;
            }
            lastIndex = i;
            break;
        }
        if( lastIndex == 0 ) {
            return;
        }
        lastIndex = arcListIndex[lastIndex];

        Arc2D.Double segment = (Arc2D.Double)arcList.get( lastIndex );
        if( segment == null ) { // Sicherung
            return;
        }
        double startAng = segment.getAngleStart();
        double sinAngS = Math.sin( Math.toRadians( startAng ) );
        double cosAngS = Math.cos( Math.toRadians( startAng ) );
        double endAng = startAng + segment.getAngleExtent();
        double sinAngE = Math.sin( Math.toRadians( endAng ) );
        double cosAngE = Math.cos( Math.toRadians( endAng ) );

        Comparable key = getSectionKey( lastIndex );

        if( getDirection() == Rotation.ANTICLOCKWISE ) {
            if( sinAngS > 0 && cosAngS > 0 ) { // 1. Q. 17/18
                Area front = frontU;
                Area back = backU;
                if( getExplodePercent( key ) != 0.0 ) {
                    createExplodeArea( new Rectangle2D.Double( segment.getX(), segment.getY(), segment.getWidth(), segment.getHeight() ), depth );
                    front = frontExplode;
                    back = backExplode;
                }
                // hintere Seitenfläche - FALSCH bei explode! -> mit drawLastSegStartSide()
                drawSide( g2, pieArea, segment, front, back, key, false );

                // innere Trenn-fläche
                Point2D p1 = segment.getStartPoint();
                GeneralPath polygon1 = getDetachPath( segment, p1, depth ); // Start
                drawSideArea( g2, polygon1, key );
            }
            if( cosAngS < 0 ) {
                Point2D p1 = segment.getStartPoint();
                GeneralPath polygon1 = getDetachPath( segment, p1, depth ); // Start
                drawSideArea( g2, polygon1, key );
            }
            if( sinAngE < 0 && cosAngE < 0 ) { // 3. Q. 17/18
                Point2D p2 = segment.getEndPoint();
                GeneralPath polygon2 = getDetachPath( segment, p2, depth ); // Ende
                drawSideArea( g2, polygon2, key );
            }
        }
        if( getDirection() == Rotation.CLOCKWISE ) {
            if( cosAngS < 0 ) {
                Point2D p1 = segment.getEndPoint();
                GeneralPath polygon1 = getDetachPath( segment, p1, depth ); // Ende
                drawSideArea( g2, polygon1, key );
            }
            if( sinAngS < 0 && cosAngS < 0 ) { // 3. Q. 7/8
                Point2D p2 = segment.getStartPoint();
                GeneralPath polygon2 = getDetachPath( segment, p2, depth ); // Start
                drawSideArea( g2, polygon2, key );
            }
            if( sinAngE < 0 && cosAngE > 0 ) { // 2. Q. 7/8
                Point2D p1 = segment.getStartPoint();
                GeneralPath polygon1 = getDetachPath( segment, p1, depth ); // Start
                drawSideArea( g2, polygon1, key );

                Point2D p2 = segment.getEndPoint();
                GeneralPath polygon2 = getDetachPath( segment, p2, depth ); // Ende
                drawSideArea( g2, polygon2, key );
            }
        }
    }

    /**
     * Draws the side of a pie section.
     * @param g2 the graphics device
     * @param plotArea the plot area
     * @param arc the arc
     * @param front the front of the pie
     * @param back the back of the pie
     * @param key the section key
     * @param frontOrBack draws front or back side
     */
    private void drawSide( Graphics2D g2, Rectangle2D plotArea, Arc2D arc, Area front, Area back, Comparable key, boolean frontOrBack ) {

        double start = arc.getAngleStart();
        double extent = arc.getAngleExtent();
        double end = start + extent;
        Paint paint = lookupSectionPaint( key );
        Paint outlinePaint = lookupSectionOutlinePaint( key );
        Stroke outlineStroke = lookupSectionOutlineStroke( key );
        g2.setStroke( outlineStroke );

        // for CLOCKWISE charts, the extent will be negative...
        if( extent < 0.0 ) {
            if( isAngleAtFront( start ) ) { // start at front
                if( !isAngleAtBack( end ) ) {
                    if( extent > -180.0 ) { // the segment is entirely at the
                        // front of the chart
                        if( frontOrBack ) {
                            Area side = new Area( new Rectangle2D.Double( arc.getEndPoint().getX(), plotArea.getY(), arc.getStartPoint().getX() - arc.getEndPoint().getX(), plotArea.getHeight() ) );
                            drawAreaWithIntersect( g2, side, front, key );
                        }
                    } else { // the segment starts at the front, and wraps all
                        if( frontOrBack ) {
                            // the way around
                            // the back and finishes at the front again
                            Area side1 = new Area( new Rectangle2D.Double( plotArea.getX(), plotArea.getY(), arc.getStartPoint().getX() - plotArea.getX(), plotArea.getHeight() ) );
                            side1.intersect( front );
                            Area side2 = new Area( new Rectangle2D.Double( arc.getEndPoint().getX(), plotArea.getY(), plotArea.getMaxX() - arc.getEndPoint().getX(), plotArea.getHeight() ) );
                            side2.intersect( front );
                            g2.setPaint( paint );
                            g2.fill( side1 );
                            g2.fill( side2 );
                            if( getSectionOutlinesVisible() ) {
                                g2.setPaint( outlinePaint );
                                g2.draw( side1 );
                                g2.draw( side2 );
                            }
                        } else {
                            drawArea( g2, back, key );
                        }
                    }
                } else { // starts at the front, finishes at the back (going
                    // around the left side)
                    if( !frontOrBack ) {
                        Area side2 = new Area( new Rectangle2D.Double( plotArea.getX(), plotArea.getY(), arc.getEndPoint().getX() - plotArea.getX(), plotArea.getHeight() ) );
                        drawAreaWithIntersect( g2, side2, back, key );
                    } else {
                        Area side1 = new Area( new Rectangle2D.Double( plotArea.getX(), plotArea.getY(), arc.getStartPoint().getX() - plotArea.getX(), plotArea.getHeight() ) );
                        drawAreaWithIntersect( g2, side1, front, key );
                    }
                }
            } else { // the segment starts at the back (still extending CLOCKWISE)
                if( !isAngleAtFront( end ) ) {
                    if( extent > -180.0 ) { // whole segment stays at the back
                        if( !frontOrBack ) {
                            Area side = new Area( new Rectangle2D.Double( arc.getStartPoint().getX(), plotArea.getY(), arc.getEndPoint().getX() - arc.getStartPoint().getX(), plotArea.getHeight() ) );
                            drawAreaWithIntersect( g2, side, back, key );
                        }
                    } else { // starts at the back, wraps around front, and
                        if( !frontOrBack ) {
                            // finishes at back again
                            Area side1 = new Area( new Rectangle2D.Double( arc.getStartPoint().getX(), plotArea.getY(), plotArea.getMaxX() - arc.getStartPoint().getX(), plotArea.getHeight() ) );
                            side1.intersect( back );
                            Area side2 = new Area( new Rectangle2D.Double( plotArea.getX(), plotArea.getY(), arc.getEndPoint().getX() - plotArea.getX(), plotArea.getHeight() ) );
                            side2.intersect( back );
                            g2.setPaint( paint );
                            g2.fill( side1 );
                            g2.fill( side2 );
                            if( getSectionOutlinesVisible() ) {
                                g2.setPaint( outlinePaint );
                                g2.draw( side1 );
                                g2.draw( side2 );
                            }
                        } else {
                            drawArea( g2, front, key );
                        }
                    }
                } else { // starts at back, finishes at front (CLOCKWISE)
                    if( !frontOrBack ) {
                        Area side1 = new Area( new Rectangle2D.Double( arc.getStartPoint().getX(), plotArea.getY(), plotArea.getMaxX() - arc.getStartPoint().getX(), plotArea.getHeight() ) );
                        drawAreaWithIntersect( g2, side1, back, key );
                    } else {
                        Area side2 = new Area( new Rectangle2D.Double( arc.getEndPoint().getX(), plotArea.getY(), plotArea.getMaxX() - arc.getEndPoint().getX(), plotArea.getHeight() ) );
                        drawAreaWithIntersect( g2, side2, front, key );
                    }
                }
            }
        } else if( extent > 0.0 ) { // the pie sections are arranged ANTICLOCKWISE
            if( isAngleAtFront( start ) ) { // segment starts at the front
                if( !isAngleAtBack( end ) ) { // and finishes at the front
                    if( extent < 180.0 ) { // segment only occupies the front
                        if( frontOrBack ) {
                            Area side = new Area( new Rectangle2D.Double( arc.getStartPoint().getX(), plotArea.getY(), arc.getEndPoint().getX() - arc.getStartPoint().getX(), plotArea.getHeight() ) );
                            drawAreaWithIntersect( g2, side, front, key );
                        }
                    } else { // segments wraps right around the back...
                        if( frontOrBack ) {
                            Area side1 = new Area( new Rectangle2D.Double( arc.getStartPoint().getX(), plotArea.getY(), plotArea.getMaxX() - arc.getStartPoint().getX(), plotArea.getHeight() ) );
                            side1.intersect( front );
                            Area side2 = new Area( new Rectangle2D.Double( plotArea.getX(), plotArea.getY(), arc.getEndPoint().getX() - plotArea.getX(), plotArea.getHeight() ) );
                            side2.intersect( front );
                            g2.setPaint( paint );
                            g2.fill( side1 );
                            g2.fill( side2 );
                            if( getSectionOutlinesVisible() ) {
                                g2.setPaint( outlinePaint );
                                g2.draw( side1 );
                                g2.draw( side2 );
                            }
                        } else {
                            drawArea( g2, back, key );
                        }
                    }
                } else { // segments starts at front and finishes at back...
                    if( !frontOrBack ) {
                        Area side2 = new Area( new Rectangle2D.Double( arc.getEndPoint().getX(), plotArea.getY(), plotArea.getMaxX() - arc.getEndPoint().getX(), plotArea.getHeight() ) );
                        drawAreaWithIntersect( g2, side2, back, key );
                    } else {
                        Area side1 = new Area( new Rectangle2D.Double( arc.getStartPoint().getX(), plotArea.getY(), plotArea.getMaxX() - arc.getStartPoint().getX(), plotArea.getHeight() ) );
                        drawAreaWithIntersect( g2, side1, front, key );
                    }
                }
            } else { // segment starts at back
                if( !isAngleAtFront( end ) ) {
                    if( extent < 180.0 ) { // and finishes at back
                        if( !frontOrBack ) {
                            Area side = new Area( new Rectangle2D.Double( arc.getEndPoint().getX(), plotArea.getY(), arc.getStartPoint().getX() - arc.getEndPoint().getX(), plotArea.getHeight() ) );
                            drawAreaWithIntersect( g2, side, back, key );
                        }
                    } else { // starts at back and wraps right around to the back again
                        if( !frontOrBack ) {
                            Area side1 = new Area( new Rectangle2D.Double( plotArea.getX(), plotArea.getY(), arc.getStartPoint().getX() - plotArea.getX(), plotArea.getHeight() ) );
                            side1.intersect( back );
                            Area side2 = new Area( new Rectangle2D.Double( arc.getEndPoint().getX(), plotArea.getY(), plotArea.getMaxX() - arc.getEndPoint().getX(), plotArea.getHeight() ) );
                            side2.intersect( back );
                            g2.setPaint( paint );
                            g2.fill( side1 );
                            g2.fill( side2 );
                            if( getSectionOutlinesVisible() ) {
                                g2.setPaint( outlinePaint );
                                g2.draw( side1 );
                                g2.draw( side2 );
                            }
                        } else {
                            drawArea( g2, front, key );
                        }
                    }
                } else { // starts at the back and finishes at the front
                    // (wrapping the left side)
                    if( !frontOrBack ) {
                        Area side1 = new Area( new Rectangle2D.Double( plotArea.getX(), plotArea.getY(), arc.getStartPoint().getX() - plotArea.getX(), plotArea.getHeight() ) );
                        drawAreaWithIntersect( g2, side1, back, key );
                    } else {
                        Area side2 = new Area( new Rectangle2D.Double( plotArea.getX(), plotArea.getY(), arc.getEndPoint().getX() - plotArea.getX(), plotArea.getHeight() ) );
                        drawAreaWithIntersect( g2, side2, front, key );
                    }
                }
            }
        }
    }
    
    /**
     * Draws the area with intersection of second area.
     * @param g2 the graphics
     * @param area the area
     * @param intersect the intersection area
     * @param key the section key
     */
    private void drawAreaWithIntersect(Graphics2D g2, Area area, Area intersect, Comparable key) {
        if (intersect != null) {
            area.intersect( intersect );
        }
        drawArea( g2, area, key );
    }
       
    /**
     * Draws the side shape of a section.
     * @param g2 the graphics
     * @param shape the shape
     * @param key the section key
     */
    private void drawSideArea( Graphics2D g2, Shape shape, Comparable key ) {
        getPiePainter().paintShape( g2, this, key, shape, true );
    }
    
    /**
     * Draws the section shape or arc.
     * @param g2 the graphics
     * @param shape the side shape or top/bottom arc
     * @param key the section key
     */
    private void drawArea(Graphics2D g2, Shape shape, Comparable key) {
        getPiePainter().paintShape( g2, this, key, shape, false );
    }

    // explode-Seite aus Seitenfläche entfernen
    /**
     * Identify the paint radius.
     * @param g2
     * @param plotArea
     * @param arc the segment
     * @param front
     * @param back
     * @param drawFront
     * @param drawBack
     * @param cutSide <code>true</code> remove the segment
     * @return -1; nichts
     * @see drawSide()
     */

    // return 1; Uhrzeiger, start-front, end-front
    // return 2; Uhrzeiger, start-front, über gesamt-end, end-front
    // return 3; Uhrzeiger, start-front, end-back (nach links) bei drawback
    // return 4; Uhrzeiger, start-front, end-back ( wie 3 ) bei drawfront
    // return 5; Uhrzeiger, start-back, end-back, 1. Quad.
    // return 6; Uhrzeiger, start-back, end-back, über gesamt-front
    // return 7; Uhrzeiger, start-back, end-front, bei drawback 
    // return 8; Uhrzeiger, start-back, end-front, ( wie 7 ) bei drawfront Rotation.ANTICLOCKWISE
    // return 11; start-front, end-front
    // return 12; start-front, über gesamt-end, end-front 
    // return 13; start-front, end-back (nach links) bei drawback
    // return 14; start-front, end-back ( wie 3 ) bei drawfront
    // return 15; start-back, end-back, 1. Quad.
    // return 16; start-back, end-back, über gesamt-front
    // return 17; start-back, end-front, bei drawback
    // return 18; start-back, end-front, ( wie 7 ) bei drawfront 
    // return -1; nichts
     

    private int subtractSide( Graphics2D g2, Rectangle2D plotArea, Arc2D arc, Area front, Area back, boolean drawFront, boolean drawBack, boolean cutSide ) {

        double start = arc.getAngleStart();
        double extent = arc.getAngleExtent();
        double end = start + extent;

        // for CLOCKWISE charts, the extent will be negative...
        if( extent < 0.0 ) {

            if( isAngleAtFront( start ) ) { // start at front

                if( !isAngleAtBack( end ) ) {

                    if( extent > -180.0 ) { // the segment is entirely at the front of the chart
                        if( drawFront ) {
                            Area side = new Area( new Rectangle2D.Double( arc.getEndPoint().getX(), plotArea.getY(), arc.getStartPoint().getX() - arc.getEndPoint().getX(), plotArea.getHeight() ) );
                            if( cutSide ) {
                                side.intersect( front );
                                frontPie.subtract( side );
                            }
                            return 1;
                        }
                    } else { // the segment starts at the front, and wraps all the way around
                        // the back and finishes at the front again
                        Area side1 = new Area( new Rectangle2D.Double( plotArea.getX(), plotArea.getY(), arc.getStartPoint().getX() - plotArea.getX(), plotArea.getHeight() ) );
                        if( cutSide ) {
                            side1.intersect( front );
                            frontPie.subtract( side1 );
                        }
                        Area side2 = new Area( new Rectangle2D.Double( arc.getEndPoint().getX(), plotArea.getY(), plotArea.getMaxX() - arc.getEndPoint().getX(), plotArea.getHeight() ) );
                        if( cutSide ) {
                            side2.intersect( front );
                            frontPie.subtract( side2 );
                        }
                        if( cutSide ) {
                            backPie.subtract( back );
                        }
                        return 2;
                    }
                } else { // starts at the front, finishes at the back (going around the left side)
                    if( drawBack ) {
                        Area side2 = new Area( new Rectangle2D.Double( plotArea.getX(), plotArea.getY(), arc.getEndPoint().getX() - plotArea.getX(), plotArea.getHeight() ) );
                        if( cutSide ) {
                            side2.intersect( back );
                            backPie.subtract( side2 );
                        }
                        return 3;
                    }
                    if( drawFront ) {
                        Area side1 = new Area( new Rectangle2D.Double( plotArea.getX(), plotArea.getY(), arc.getStartPoint().getX() - plotArea.getX(), plotArea.getHeight() ) );
                        if( cutSide ) {
                            side1.intersect( front );
                            frontPie.subtract( side1 );
                        }
                        return 4;
                    }
                }
            } else { // the segment starts at the back (still extending CLOCKWISE)
                if( !isAngleAtFront( end ) ) {
                    if( extent > -180.0 ) { // whole segment stays at the back
                        if( drawBack ) {
                            Area side = new Area( new Rectangle2D.Double( arc.getStartPoint().getX(), plotArea.getY(), arc.getEndPoint().getX() - arc.getStartPoint().getX(), plotArea.getHeight() ) );
                            if( cutSide ) {
                                side.intersect( back );
                                backPie.subtract( side );
                            }
                            return 5; // Uhrzeiger, start-back, end-back
                        }
                    } else { // starts at the back, wraps around front, and
                        // finishes at back again
                        Area side1 = new Area( new Rectangle2D.Double( arc.getStartPoint().getX(), plotArea.getY(), plotArea.getMaxX() - arc.getStartPoint().getX(), plotArea.getHeight() ) );
                        if( cutSide ) {
                            side1.intersect( back );
                            backPie.subtract( side1 );
                        }
                        Area side2 = new Area( new Rectangle2D.Double( plotArea.getX(), plotArea.getY(), arc.getEndPoint().getX() - plotArea.getX(), plotArea.getHeight() ) );
                        if( cutSide ) {
                            side2.intersect( back );
                            backPie.subtract( side2 );
                        }
                        if( cutSide ) {
                            frontPie.subtract( front );
                        }
                        return 6;
                    }
                } else { // starts at back, finishes at front (CLOCKWISE)

                    if( drawBack ) {
                        Area side1 = new Area( new Rectangle2D.Double( arc.getStartPoint().getX(), plotArea.getY(), plotArea.getMaxX() - arc.getStartPoint().getX(), plotArea.getHeight() ) );
                        if( cutSide ) {
                            side1.intersect( back );
                            backPie.subtract( side1 );
                        }
                        return 7;
                    }
                    if( drawFront ) {
                        Area side2 = new Area( new Rectangle2D.Double( arc.getEndPoint().getX(), plotArea.getY(), plotArea.getMaxX() - arc.getEndPoint().getX(), plotArea.getHeight() ) );
                        if( cutSide ) {
                            side2.intersect( front );
                            frontPie.subtract( side2 );
                        }
                        return 8;
                    }

                }
            }
        } else if( extent > 0.0 ) { // the pie sections are arranged ANTICLOCKWISE

            if( isAngleAtFront( start ) ) { // segment starts at the front

                if( !isAngleAtBack( end ) ) { // and finishes at the front

                    if( extent < 180.0 ) { // segment only occupies the front
                        if( drawFront ) {
                            Area side = new Area( new Rectangle2D.Double( arc.getStartPoint().getX(), plotArea.getY(), arc.getEndPoint().getX() - arc.getStartPoint().getX(), plotArea.getHeight() ) );
                            if( cutSide ) {
                                side.intersect( front );
                                frontPie.subtract( side );
                            }
                            return 11;
                        }
                    } else { // segments wraps right around the back...
                        Area side1 = new Area( new Rectangle2D.Double( arc.getStartPoint().getX(), plotArea.getY(), plotArea.getMaxX() - arc.getStartPoint().getX(), plotArea.getHeight() ) );
                        if( cutSide ) {
                            side1.intersect( front );
                            frontPie.subtract( side1 );
                        }
                        Area side2 = new Area( new Rectangle2D.Double( plotArea.getX(), plotArea.getY(), arc.getEndPoint().getX() - plotArea.getX(), plotArea.getHeight() ) );
                        if( cutSide ) {
                            side2.intersect( front );
                            frontPie.subtract( side2 );
                        }
                        if( cutSide ) {
                            backPie.subtract( back ); // wird überschrieben
                        }
                        return 12;
                    }
                } else { // segments starts at front and finishes at back...
                    if( drawBack ) {
                        Area side2 = new Area( new Rectangle2D.Double( arc.getEndPoint().getX(), plotArea.getY(), plotArea.getMaxX() - arc.getEndPoint().getX(), plotArea.getHeight() ) );
                        if( cutSide ) {
                            side2.intersect( back );
                            backPie.subtract( side2 );
                        }
                        return 13;
                    }

                    if( drawFront ) {
                        Area side1 = new Area( new Rectangle2D.Double( arc.getStartPoint().getX(), plotArea.getY(), plotArea.getMaxX() - arc.getStartPoint().getX(), plotArea.getHeight() ) );
                        if( cutSide ) {
                            side1.intersect( front );
                            frontPie.subtract( side1 );
                        }
                        return 14;
                    }
                }
            } else { // segment starts at back

                if( !isAngleAtFront( end ) ) {
                    if( extent < 180.0 ) { // and finishes at back
                        if( drawBack ) {
                            Area side = new Area( new Rectangle2D.Double( arc.getEndPoint().getX(), plotArea.getY(), arc.getStartPoint().getX() - arc.getEndPoint().getX(), plotArea.getHeight() ) );
                            if( cutSide ) {
                                side.intersect( back );
                                backPie.subtract( side );
                            }
                            return 15;
                        }
                    } else { // starts at back and wraps right around to the back again
                        Area side1 = new Area( new Rectangle2D.Double( plotArea.getX(), plotArea.getY(), arc.getStartPoint().getX() - plotArea.getX(), plotArea.getHeight() ) );
                        if( cutSide ) { // links
                            side1.intersect( back );
                            backPie.subtract( side1 );
                        }
                        Area side2 = new Area( new Rectangle2D.Double( arc.getEndPoint().getX(), plotArea.getY(), plotArea.getMaxX() - arc.getEndPoint().getX(), plotArea.getHeight() ) );
                        if( cutSide ) { // rechts
                            side2.intersect( back );
                            backPie.subtract( side2 );
                        }
                        if( cutSide ) {
                            frontPie.subtract( front );
                        }
                        return 16;
                    }
                } else { // starts at the back and finishes at the front
                    // (wrapping the left side)
                    if( drawBack ) {
                        Area side1 = new Area( new Rectangle2D.Double( plotArea.getX(), plotArea.getY(), arc.getStartPoint().getX() - plotArea.getX(), plotArea.getHeight() ) );
                        if( cutSide ) {
                            side1.intersect( back );
                            backPie.subtract( side1 );
                        }
                        return 17;
                    }

                    if( drawFront ) {
                        Area side2 = new Area( new Rectangle2D.Double( plotArea.getX(), plotArea.getY(), arc.getEndPoint().getX() - plotArea.getX(), plotArea.getHeight() ) );
                        if( cutSide ) {
                            side2.intersect( front );
                            frontPie.subtract( side2 );
                        }
                        return 18;
                    }
                }
            }
        }
        return -1;
    }

    private void createExplodeArea( Rectangle2D pieArea, int depth ) {

        Ellipse2D top = new Ellipse2D.Double( pieArea.getX(), pieArea.getY() - depth, pieArea.getWidth(), pieArea.getHeight() );

        Ellipse2D bottom = new Ellipse2D.Double( pieArea.getX(), pieArea.getY(), pieArea.getWidth(), pieArea.getHeight() );

        Rectangle2D lower = new Rectangle2D.Double( top.getX(), top.getCenterY(), pieArea.getWidth(), bottom.getMaxY() - top.getCenterY() );

        Rectangle2D upper = new Rectangle2D.Double( pieArea.getX(), top.getY(), pieArea.getWidth(), bottom.getCenterY() - top.getY() );

        Area a = new Area( top );
        a.add( new Area( lower ) );
        Area b = new Area( bottom );
        b.add( new Area( upper ) );
        Area pie = new Area( a );
        pie.intersect( b );

        frontExplode = new Area( pie );
        frontExplode.subtract( new Area( top ) );

        backExplode = new Area( pie );
        backExplode.subtract( new Area( bottom ) );
    }

    /**
     * Returns a short string describing the type of plot.
     * @return <i>Pie 3D Plot</i>.
     */
    @Override
    public String getPlotType() {
        return localizationResources.getString( "Pie_3D_Plot" );
    }

    /**
     * A utility method that returns true if the angle represents a point at the front of the 3D pie chart. 0 - 180 degrees is the back, 180 - 360 is the front.
     * @param angle the angle
     * @return A boolean.
     */
    private boolean isAngleAtFront( double angle ) {
        return (Math.sin( Math.toRadians( angle ) ) < 0.0);
    }

    /**
     * A utility method that returns true if the angle represents a point at the back of the 3D pie chart. 0 - 180 degrees is the back, 180 - 360 is the front.
     * @param angle the angle
     * @return <code>true</code> if the angle is at the back of the pie.
     */
    private boolean isAngleAtBack( double angle ) {
        return (Math.sin( Math.toRadians( angle ) ) > 0.0);
    }

}
