/**
 * Name........: MultiColumnLegendTitle
 * Description.: 
 * Author......: Max Herfort
 * Web.........: https://www.inetsoftware.de
 * Company.....: i-net software GmbH
 * License.....: GNU LGPL 2.1 or later, see licence-LGPL.txt
 */
package com.inet.jfree.chart.title;

import java.awt.Graphics2D;
import java.awt.geom.Rectangle2D;
import java.util.Iterator;
import java.util.List;

import org.jfree.ui.RectangleEdge;
import org.jfree.ui.RectangleInsets;
import org.jfree.ui.Size2D;

import com.inet.jfree.chart.LegendItem;
import com.inet.jfree.chart.MultiColumnLegendItem;
import com.inet.jfree.chart.block.Block;
import com.inet.jfree.chart.block.BlockContainer;
import com.inet.jfree.chart.block.BorderArrangement;
import com.inet.jfree.chart.block.CenterArrangement;
import com.inet.jfree.chart.block.LabelBlock;
import com.inet.jfree.chart.block.RectangleConstraint;

/**
 * A chart title that displays a legend for the data in the chart and allows multi column arragement.
 */
public class MultiColumnLegendTitle extends LegendTitle {
    
    /**
     * Creates a new multi column legend title with settings of {@link LegendTitle}.
     * 
     * @param legend the original legend
     */
    public MultiColumnLegendTitle(LegendTitle legend) {
        super(legend.getSources()[0]);
        super.setMargin(legend.getMargin());
        super.setFrame(legend.getFrame());
        super.setBackgroundPaint(legend.getBackgroundPaint());
        super.setPosition(legend.getPosition());
    }

    /**
     * Creates a legend item block.
     * 
     * @param item  the legend item
     * 
     * @return The block.
     */
    @Override
    protected Block createLegendItemBlock(LegendItem item) {
        BlockContainer result = null;
        LegendGraphic lg = new LegendGraphic(item.getShape(), 
                item.getFillPaint());
        lg.setShapeFilled(item.isShapeFilled());
        lg.setLine(item.getLine());
        lg.setLineStroke(item.getLineStroke());
        lg.setLinePaint(item.getLinePaint());
        lg.setLineVisible(item.isLineVisible());
        lg.setShapeVisible(item.isShapeVisible());
        lg.setShapeOutlineVisible(item.isShapeOutlineVisible());
        lg.setOutlinePaint(item.getOutlinePaint());
        lg.setOutlineStroke(item.getOutlineStroke());
        lg.setPadding(getLegendItemGraphicPadding());

        LegendItemBlockContainer legendItem = new LegendItemBlockContainer(new BorderArrangement(), item.getDataset(), item.getSeriesKey());
        lg.setShapeAnchor(getLegendItemGraphicAnchor());
        lg.setShapeLocation(getLegendItemGraphicLocation());
        legendItem.add(lg, getLegendItemGraphicEdge());
        // Jede Zeile der Legende ist ein LegendItemBlockContainer.
        // Es enthält ein LegendGraphic (shape) [links], LegendItemBlockContainer [zentrum], LabelBlock (die letzte Spalte) [rechts].
        // Das innere LegendItemBlockContainer hat entweder nur ein LabelBlock [zentrum] (die erste Spalte) bei zwei Spalten,
        // oder bei drei Spalten widerrum ein LegendItemBlockContainer [zentrum] und ein LabelBlock (die mittlere Spalte) [rechts].
        if (item instanceof MultiColumnLegendItem) {
            List labels = ((MultiColumnLegendItem)item).getLabels();            
            LegendItemBlockContainer currentLegendItem = legendItem;
            if (!labels.isEmpty()) {               
                for(int i=labels.size()-1; i>=0; i--){
                    LegendItemBlockContainer tempLegendItem = null;
                    if (i == labels.size() - 1) {
                        tempLegendItem = currentLegendItem;
                    } else {
                        tempLegendItem = new LegendItemBlockContainer(new BorderArrangement(), item.getDataset(), item.getSeriesKey());
                        currentLegendItem.add(tempLegendItem);
                    }
                    String key = (String) labels.get(i);
                    LabelBlock labelBlock = new LabelBlock(key, getItemFont(), getItemPaint());
                    labelBlock.setPadding(getItemLabelPadding());
                    if (i == 0) {
                        tempLegendItem.add(labelBlock);
                    } else {
                        tempLegendItem.add(labelBlock, RectangleEdge.RIGHT);
                        currentLegendItem = tempLegendItem;
                    }
                        
                }
            }   
        } else {
            LabelBlock labelBlock = new LabelBlock(item.getLabel(), getItemFont(), getItemPaint());
            labelBlock.setPadding(getItemLabelPadding());
            legendItem.add(labelBlock);
        } 
        legendItem.setToolTipText(item.getToolTipText());
        legendItem.setURLText(item.getURLText());
        
        result = new BlockContainer(new CenterArrangement());
        result.add(legendItem);
        
        return result;
    }
    
    /**
     * Arranges the contents of the block, within the given constraints, and 
     * returns the block size.
     * 
     * @param g2  the graphics device
     * @param constraint  the constraint (<code>null</code> not permitted)
     * 
     * @return The block size (in Java2D units, never <code>null</code>).
     */
    @Override
    public Size2D arrange(Graphics2D g2, RectangleConstraint constraint) {
        Size2D result = new Size2D();
        fetchLegendItems();
        if (this.getItemContainer().isEmpty()) {
            return result;   
        }
        BlockContainer container = this.getItemContainer();
        RectangleConstraint c = null;
        if (this.getMaxWidth() != 0.0) {
            c = toMaxConstraint(constraint, getPosition(), this.getMaxWidth());       
        } else {
            c = toContentConstraint(constraint);
        }                   
        Size2D size = container.arrange(g2, c);
        result.height = calculateTotalHeight(size.height);
        result.width = calculateTotalWidth(size.width);
        
        
        BlockContainer blockContainer = this.getItemContainer();
        double maxWidth = 0.0;
        List blocks = blockContainer.getBlocks();
        //Find max width of first column
        for (int i=0; i<blocks.size(); i++) {
            BlockContainer block = (BlockContainer)blocks.get(i);
            LegendItemBlockContainer legendItem = getInternLegendItemBlockContainer(block, 2, 0);
            if (legendItem != null && maxWidth < legendItem.getBounds().getWidth()) {
                maxWidth = legendItem.getBounds().getWidth();
            }
        }
        //Set max width to all labels of first column
        for (int i=0; i<blocks.size(); i++) {
            BlockContainer block = (BlockContainer)blocks.get(i);
            LegendItemBlockContainer legendItem = getInternLegendItemBlockContainer(block, 2, 0);
            if (legendItem != null) {
                Rectangle2D rec = legendItem.getBounds();
                RectangleInsets padding = legendItem.getPadding();
                double newRigthPadding = padding.getRight()+ maxWidth - rec.getWidth() + 10;
                padding = new RectangleInsets(padding.getUnitType(), padding.getTop(), padding.getLeft(), padding.getBottom(), newRigthPadding);
                legendItem.setPadding(padding);
            }
        }
        
        size = container.arrange(g2, c);
        maxWidth = 0.0;
        
        //Find max width of second column
        for (int i=0; i<blocks.size(); i++) {
            BlockContainer block = (BlockContainer)blocks.get(i);
            LegendItemBlockContainer legendItem = getInternLegendItemBlockContainer(block, 1, 0);
            if (legendItem != null && maxWidth < legendItem.getBounds().getWidth()) {
                maxWidth = legendItem.getBounds().getWidth();
            }
        }
        //Set max width to all labels of second column
        for (int i=0; i<blocks.size(); i++) {
            BlockContainer block = (BlockContainer)blocks.get(i);
            LegendItemBlockContainer legendItem = getInternLegendItemBlockContainer(block, 1, 0);
            if (legendItem != null) {
                Rectangle2D rec = legendItem.getBounds();
                RectangleInsets padding = legendItem.getPadding();
                double newRigthPadding = padding.getRight()+ maxWidth - rec.getWidth() + 10;
                padding = new RectangleInsets(padding.getUnitType(), padding.getTop(), padding.getLeft(), padding.getBottom(), newRigthPadding);
                legendItem.setPadding(padding);
            }
        }
        
        size = container.arrange(g2, c);
        result.height = calculateTotalHeight(size.height);
        result.width = calculateTotalWidth(size.width);
        return result;
    }
    
    /**
     * Finds the first {@link LegendItemBlockContainer} in the depth of block hierarchy.
     * 
     * @param blockContainer a container of blocks (<code>null</code> not permitted)
     * @param depth the depth on this searches of {@link LegendItemBlockContainer}
     * @param currentDepth a recursive counter to set the starting searching depth
     * @return the {@link LegendItemBlockContainer} or .
     */
    private LegendItemBlockContainer getInternLegendItemBlockContainer(BlockContainer blockContainer, int depth, int currentDepth) {
        if (blockContainer == null) {
            throw new IllegalArgumentException("Null 'blockContainer' argument.");  
        }
        Iterator iterator = blockContainer.getBlocks().iterator();
        while(iterator.hasNext()) {
            Block block = (Block)iterator.next();
            if (block instanceof LegendItemBlockContainer) { 
                if(depth <= currentDepth) {
                    return (LegendItemBlockContainer)block;
                } else {
                    return this.getInternLegendItemBlockContainer((LegendItemBlockContainer)block, depth, currentDepth+1);
                }
            }
        }        
        return null;
    }
}
