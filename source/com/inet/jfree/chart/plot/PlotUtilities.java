/* ===========================================================
 * JFreeChart : a free chart library for the Java(tm) platform
 * ===========================================================
 *
 * (C) Copyright 2000-2008, by Object Refinery Limited and Contributors.
 *
 * Project Info:  http://www.jfree.org/jfreechart/index.html
 *
 * This library is free software; you can redistribute it and/or modify it
 * under the terms of the GNU Lesser General Public License as published by
 * the Free Software Foundation; either version 2.1 of the License, or
 * (at your option) any later version.
 *
 * This library is distributed in the hope that it will be useful, but
 * WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY
 * or FITNESS FOR A PARTICULAR PURPOSE. See the GNU Lesser General Public
 * License for more details.
 *
 * You should have received a copy of the GNU Lesser General Public
 * License along with this library; if not, write to the Free Software
 * Foundation, Inc., 51 Franklin Street, Fifth Floor, Boston, MA  02110-1301,
 * USA.
 *
 * [Java is a trademark or registered trademark of Sun Microsystems, Inc.
 * in the United States and other countries.]
 *
 * ------------------
 * PlotUtilities.java
 * ------------------
 * (C) Copyright 2007, 2008, by Sergei Ivanov and Contributors.
 *
 * Original Author:  Sergei Ivanov;
 * Contributor(s):   David Gilbert (for Object Refinery Limited);
 *
 * Changes
 * -------
 * 26-Sep-2007 : Version 1, contributed by Sergei Ivanov (see patch
 *               1772932) (DG);
 *
 */

package com.inet.jfree.chart.plot;

import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Paint;
import java.awt.Transparency;

import com.inet.jfree.data.general.DatasetUtilities;
import com.inet.jfree.data.xy.XYDataset;

/**
 * Some utility methods related to the plot classes.
 *
 * @since 1.0.7
 */
public class PlotUtilities {
    
    private final static int    ADDFAKTOR     = 20;

    private final static double MULFAKTOR     = 0.8;

    private final static double LESSMULFAKTOR = 0.9;

    /**
     * Returns <code>true</code> if all the datasets belonging to the specified
     * plot are empty or <code>null</code>, and <code>false</code> otherwise.
     *
     * @param plot  the plot (<code>null</code> permitted).
     *
     * @return A boolean.
     *
     * @since 1.0.7
     */
    public static boolean isEmptyOrNull(XYPlot plot) {
        if (plot != null) {
            for (int i = 0, n = plot.getDatasetCount(); i < n; i++) {
                final XYDataset dataset = plot.getDataset(i);
                if (!DatasetUtilities.isEmptyOrNull(dataset)) {
                    return false;
                }
            }
        }
        return true;
    }
    
    /**
     * Returns a new Paint, that is a darker version of this paint.
     * @param paint the paint
     * @return the darker
     */
    public static Paint getDarker( Paint paint ) {
        if( paint.getTransparency() != Transparency.OPAQUE ) {
            return paint;
        }
        if( paint instanceof Color ) {
            return darker( (Color)paint, ADDFAKTOR, MULFAKTOR );
        } else if( paint instanceof GradientPaint ) {
            GradientPaint gPaint = (GradientPaint)paint;
            Color c1 = gPaint.getColor1();
            Color c2 = gPaint.getColor2();
            return new GradientPaint( gPaint.getPoint1(), darker( c1, ADDFAKTOR, MULFAKTOR ), gPaint.getPoint2(), darker( c2, ADDFAKTOR, MULFAKTOR ), gPaint.isCyclic() );
        }
        return paint;
    }    

    /**
     * Returns a darker color then the input color.
     * @param c color
     * @param add the add
     * @param multi the multi
     * @return darker color
     */
    private static Color darker( Color c, int add, double multi ) {
        int r = c.getRed();
        int g = c.getGreen();
        int b = c.getBlue();

        r = Math.max( (int)(r * multi) - add, 0 );
        g = Math.max( (int)(g * multi) - add, 0 );
        b = Math.max( (int)(b * multi) - add, 0 );

        return new Color( r, g, b );
    }

    /**
     * Returns a new Paint, that is a less darker version of this paint.
     * @param paint the paint
     * @return the less darker
     */
    public static Paint getLessDarker( Paint paint ) {
        if( paint.getTransparency() != Transparency.OPAQUE ) {
            return paint;
        }
        if( paint instanceof Color ) {
            return darker( (Color)paint, ADDFAKTOR / 2, LESSMULFAKTOR );
        } else if( paint instanceof GradientPaint ) {
            GradientPaint gPaint = (GradientPaint)paint;
            Color c1 = gPaint.getColor1();
            Color c2 = gPaint.getColor2();
            return new GradientPaint( gPaint.getPoint1(), darker( c1, ADDFAKTOR / 2, LESSMULFAKTOR ), gPaint.getPoint2(), darker( c2, ADDFAKTOR / 2, LESSMULFAKTOR ), gPaint.isCyclic() );
        }
        return paint;
    }

    /**
     * Returns a brigther color then the input color.
     * @param c color
     * @param add the add
     * @param multi the multi
     * @return brighter color
     */
    private static Color brigther( Color c, int add, double multi ) {
        int r = c.getRed();
        int g = c.getGreen();
        int b = c.getBlue();

        r = Math.min( (int)(r * (1 / multi)) + add, 255 );
        g = Math.min( (int)(g * (1 / multi)) + add, 255 );
        b = Math.min( (int)(b * (1 / multi)) + add, 255 );

        return new Color( r, g, b );
    }

    /**
     * Returns a new Paint, that is a brighter version of this paint.
     * @param paint the paint
     * @return the brighter
     */
    public static Paint getBrighter( Paint paint ) {
        if( paint.getTransparency() != Transparency.OPAQUE ) {
            return paint;
        }
        if( paint instanceof Color ) {
            return brigther( (Color)paint, ADDFAKTOR, MULFAKTOR );
        } else if( paint instanceof GradientPaint ) {
            GradientPaint gPaint = (GradientPaint)paint;
            Color c1 = gPaint.getColor1();
            Color c2 = gPaint.getColor2();
            return new GradientPaint( gPaint.getPoint1(), brigther( c1, ADDFAKTOR, MULFAKTOR ), gPaint.getPoint2(), brigther( c2, ADDFAKTOR, MULFAKTOR ), gPaint.isCyclic() );
        }
        return paint;
    }

    /**
     * Returns a new Paint, that is a less brighter version of this paint.
     * @param paint the paint
     * @return the less brighter
     */
    public static Paint getLessBrighter( Paint paint ) {
        if( paint.getTransparency() != Transparency.OPAQUE ) {
            return paint;
        }
        if( paint instanceof Color ) {
            return brigther( (Color)paint, ADDFAKTOR / 2, LESSMULFAKTOR );
        } else if( paint instanceof GradientPaint ) {
            GradientPaint gPaint = (GradientPaint)paint;
            Color c1 = gPaint.getColor1();
            Color c2 = gPaint.getColor2();
            return new GradientPaint( gPaint.getPoint1(), brigther( c1, ADDFAKTOR / 2, LESSMULFAKTOR ), gPaint.getPoint2(), brigther( c2, ADDFAKTOR / 2, LESSMULFAKTOR ), gPaint.isCyclic() );
        }
        return paint;
    }

}
