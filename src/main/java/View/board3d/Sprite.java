package View.board3d;

import java.awt.image.BufferedImage;
import java.util.stream.IntStream;

/**
 * A picture of one object (a piece or a die) seen from the camera's direction, with a
 * transparent background (bonus). It is drawn by ray marching the object alone, lit by the
 * same lamp and room as the table, so it fits on the table when it is placed there.
 * <p>
 * {@link #anchorX} and {@link #anchorY} are the pixel of the object's origin (the middle of
 * a piece's base), and {@link #pixelsPerUnit} its scale.
 */
public final class Sprite {

    public final BufferedImage image;
    public final double anchorX;
    public final double anchorY;
    public final double pixelsPerUnit;
    /** True if this picture shows a finished piece with its hat. */
    public boolean hatted;

    private Sprite(BufferedImage image, double anchorX, double anchorY, double pixelsPerUnit) {
        this.image = image;
        this.anchorX = anchorX;
        this.anchorY = anchorY;
        this.pixelsPerUnit = pixelsPerUnit;
    }

    /**
     * A picture that is already made, for example with another program.
     *
     * @param anchorX       x of the pixel of the object's origin
     * @param anchorY       y of the pixel of the object's origin
     * @param pixelsPerUnit the scale of the picture
     */
    public static Sprite of(BufferedImage image, double anchorX, double anchorY, double pixelsPerUnit) {
        return new Sprite(image, anchorX, anchorY, pixelsPerUnit);
    }

    /**
     * Draws an object seen along the camera's forward direction (parallel rays).
     *
     * @param sdf           the object, around the origin
     * @param camera        gives the direction it is seen from
     * @param pixelsPerUnit scale of the picture
     * @param halfWidth     half the object's width (table units)
     * @param bottom        lowest z of the object
     * @param top           highest z of the object
     */
    public static Sprite render(Shader.Sdf sdf, Camera3D camera, double pixelsPerUnit,
                                double halfWidth, double bottom, double top) {
        double[] f = camera.forward(), r = camera.right(), u = camera.up();
        // extent of the object's box on the screen axes
        double minU = 1e9, maxU = -1e9, minV = 1e9, maxV = -1e9;
        for (double x : new double[] {-halfWidth, halfWidth}) {
            for (double y : new double[] {-halfWidth, halfWidth}) {
                for (double z : new double[] {bottom, top}) {
                    double a = x * r[0] + y * r[1] + z * r[2], b = x * u[0] + y * u[1] + z * u[2];
                    minU = Math.min(minU, a);
                    maxU = Math.max(maxU, a);
                    minV = Math.min(minV, b);
                    maxV = Math.max(maxV, b);
                }
            }
        }
        double pad = 2 / pixelsPerUnit;
        minU -= pad;
        maxU += pad;
        minV -= pad;
        maxV += pad;
        int w = (int) Math.ceil((maxU - minU) * pixelsPerUnit);
        int h = (int) Math.ceil((maxV - minV) * pixelsPerUnit);
        int[] argb = new int[w * h];
        double pixel = 1 / pixelsPerUnit;
        double[] toCam = camera.towardsCamera();
        double fu = minU, fv = maxV;
        IntStream.range(0, h).parallel().forEach(j -> {
            Shader.Work work = new Shader.Work();
            Shader.Hit hit = new Shader.Hit();
            double[] diffuse = new double[3], direct = new double[3];
            for (int i = 0; i < w; i++) {
                double a = fu + (i + 0.5) * pixel, b = fv - (j + 0.5) * pixel;
                double ox = r[0] * a + u[0] * b - f[0] * 2;
                double oy = r[1] * a + u[1] * b - f[1] * 2;
                double oz = r[2] * a + u[2] * b - f[2] * 2;
                // march, remembering the closest pass for soft edges
                double t = 1.5, closest = 1e9, tc = t;
                boolean found = false;
                for (int k = 0; k < 200 && t < 2.6; k++) {
                    double d = sdf.map(ox + f[0] * t, oy + f[1] * t, oz + f[2] * t, hit);
                    if (d < closest) {
                        closest = d;
                        tc = t;
                    }
                    if (d < 0.00005) {
                        found = true;
                        break;
                    }
                    t += d * 0.9;
                }
                double alpha = found ? 1 : Shader.clamp(0.5 - closest / pixel, 0, 1);
                if (alpha <= 0) {
                    continue;
                }
                if (!found) {
                    t = tc;   // an edge pixel: shade the point the ray passed closest to
                }
                double x = ox + f[0] * t, y = oy + f[1] * t, z = oz + f[2] * t;
                sdf.map(x, y, z, hit);
                Shader.light(sdf, x, y, z, toCam[0], toCam[1], toCam[2], hit.material, hit.id, true, true,
                        work, diffuse, direct);
                double cr = work.s.r * diffuse[0] + direct[0];
                double cg = work.s.g * diffuse[1] + direct[1];
                double cb = work.s.b * diffuse[2] + direct[2];
                int ia = (int) Math.round(alpha * 255);
                argb[j * w + i] = (ia << 24) | (Shader.toSrgb(cr) << 16) | (Shader.toSrgb(cg) << 8) | Shader.toSrgb(cb);
            }
        });
        BufferedImage image = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        image.setRGB(0, 0, w, h, argb, 0, w);
        return new Sprite(image, -minU * pixelsPerUnit, maxV * pixelsPerUnit, pixelsPerUnit);
    }
}
