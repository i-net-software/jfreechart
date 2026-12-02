package com.inet.jfree.data.xy;


/**
 * @author MaxH
 * 
 * Represents one (x, y, z) data item for an {@link XYZSeries}.
 */
public class XYZDataItem extends XYDataItem {
    
    /** The z-value. */
    private Number z;
    
    /**
     * Constructs a new xyz data item.
     *
     * @param x  the x-value (<code>null</code> NOT permitted)
     * @param y  the y-value (<code>null</code> permitted)
     * @param z  the z-value (<code>null</code> permitted)
     */
    public XYZDataItem(Number x, Number y, Number z) {
        super(x, y);
        this.z = z;
    }

    /**
     * Constructs a new xyz data item.
     *
     * @param x  the x-value
     * @param y  the y-value
     * @param z  the z-value
     */
    public XYZDataItem(double x, double y, double z) {
        this(new Double(x), new Double(y), new Double(z));
    }
    
    /**
     * Returns the z-value.
     *
     * @return The z-value (possibly <code>null</code>).
     */
    public Number getZ() {
        return this.z;
    }
}
