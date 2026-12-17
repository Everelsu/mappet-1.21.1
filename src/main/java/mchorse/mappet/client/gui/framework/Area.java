package mchorse.mappet.client.gui.framework;

/**
 * Rectangular layout bounds modeled after McHorse's BBS/McLib Area.
 */
public class Area {
    public int x;
    public int y;
    public int w;
    public int h;

    public Area() {}

    public Area(int x, int y, int w, int h) {
        this.set(x, y, w, h);
    }

    public Area set(int x, int y, int w, int h) {
        this.x = x;
        this.y = y;
        this.w = Math.max(0, w);
        this.h = Math.max(0, h);
        return this;
    }

    public int ex() {
        return this.x + this.w;
    }

    public int ey() {
        return this.y + this.h;
    }

    public int mx() {
        return this.x + this.w / 2;
    }

    public int my() {
        return this.y + this.h / 2;
    }

    public boolean isInside(double mx, double my) {
        return mx >= this.x && mx < this.ex() && my >= this.y && my < this.ey();
    }

    public Area copy() {
        return new Area(this.x, this.y, this.w, this.h);
    }
}
