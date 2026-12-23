import javax.imageio.ImageIO;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.LinearGradientPaint;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.io.File;

/**
 * Renders the HabitFlow adaptive icon layers (background + foreground) as PNGs
 * for every launcher density. Geometry is authored in a 108x108 viewport.
 *
 * Usage: java tools/icon/IconGen.java app/src/main/res
 */
public class IconGen {
    static final String[] DENSITIES = {"mdpi", "hdpi", "xhdpi", "xxhdpi", "xxxhdpi"};
    static final int[] SIZES = {108, 162, 216, 324, 432};

    public static void main(String[] args) throws Exception {
        File res = new File(args.length > 0 ? args[0] : "app/src/main/res");
        for (int i = 0; i < DENSITIES.length; i++) {
            File dir = new File(res, "mipmap-" + DENSITIES[i]);
            if (!dir.mkdirs() && !dir.isDirectory()) {
                throw new IllegalStateException("Cannot create " + dir);
            }
            ImageIO.write(renderBackground(SIZES[i]), "png", new File(dir, "ic_launcher_background.png"));
            ImageIO.write(renderForeground(SIZES[i]), "png", new File(dir, "ic_launcher_foreground.png"));
        }
    }

    static Graphics2D setup(BufferedImage img) {
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g.setRenderingHint(RenderingHints.KEY_COLOR_RENDERING, RenderingHints.VALUE_COLOR_RENDER_QUALITY);
        return g;
    }

    static BufferedImage renderBackground(int px) {
        BufferedImage img = new BufferedImage(px, px, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = setup(img);
        g.scale(px / 108.0, px / 108.0);

        g.setPaint(new LinearGradientPaint(
                new Point2D.Double(10, 0), new Point2D.Double(98, 108),
                new float[]{0f, 0.5f, 1f},
                new Color[]{new Color(0x0B, 0x3A, 0x30), new Color(0x17, 0x6B, 0x52), new Color(0x2F, 0xA0, 0x70)}));
        g.fill(new Rectangle2D.Double(0, 0, 108, 108));

        g.setPaint(new RadialGradientPaint(
                new Point2D.Double(78, 26), 48f, new float[]{0f, 0.5f, 1f},
                new Color[]{new Color(255, 203, 99, 0x55), new Color(255, 223, 160, 0x1F), new Color(255, 203, 99, 0)}));
        g.fill(new Rectangle2D.Double(0, 0, 108, 108));

        Path2D hillBack = new Path2D.Double();
        hillBack.moveTo(0, 84);
        hillBack.curveTo(20, 74, 38, 76, 56, 85);
        hillBack.curveTo(76, 95, 92, 86, 108, 76);
        hillBack.lineTo(108, 108);
        hillBack.lineTo(0, 108);
        hillBack.closePath();
        g.setColor(new Color(188, 245, 202, 0x1F));
        g.fill(hillBack);

        Path2D hillFront = new Path2D.Double();
        hillFront.moveTo(0, 94);
        hillFront.curveTo(24, 86, 44, 90, 64, 97);
        hillFront.curveTo(82, 103, 96, 98, 108, 92);
        hillFront.lineTo(108, 108);
        hillFront.lineTo(0, 108);
        hillFront.closePath();
        g.setColor(new Color(0x23, 0xA8, 0x76, 0x2E));
        g.fill(hillFront);

        g.dispose();
        return img;
    }

    static BufferedImage renderForeground(int px) {
        BufferedImage img = new BufferedImage(px, px, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = setup(img);
        g.scale(px / 108.0, px / 108.0);

        g.setPaint(new RadialGradientPaint(
                new Point2D.Double(54, 54), 29f, new float[]{0f, 1f},
                new Color[]{new Color(188, 245, 202, 0x33), new Color(188, 245, 202, 0)}));
        g.fill(new Ellipse2D.Double(54 - 29, 54 - 29, 58, 58));

        g.setColor(new Color(0x10, 0x34, 0x3A, 0x40));
        g.setStroke(new BasicStroke(7.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(new Ellipse2D.Double(54 - 22, 54 - 22, 44, 44));

        g.setColor(new Color(0xBC, 0xF5, 0xCA));
        g.setStroke(new BasicStroke(5.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(new Arc2D.Double(54 - 22, 54 - 22, 44, 44, 25, -270, Arc2D.OPEN));

        Path2D check = new Path2D.Double();
        check.moveTo(43.8, 55.6);
        check.lineTo(51.6, 62.8);
        check.lineTo(65.2, 46.4);

        g.setColor(new Color(0x10, 0x34, 0x3A, 0x3D));
        g.setStroke(new BasicStroke(7.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.translate(0.5, 1.0);
        g.draw(check);
        g.translate(-0.5, -1.0);

        g.setColor(Color.WHITE);
        g.setStroke(new BasicStroke(7f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(check);

        g.setPaint(new RadialGradientPaint(
                new Point2D.Double(59.8, 31.6), 8.5f, new float[]{0f, 1f},
                new Color[]{new Color(0xFF, 0xDF, 0x8F), new Color(0xF6, 0xB4, 0x3F)}));
        g.fill(new Ellipse2D.Double(61.5 - 5.5, 33.3 - 5.5, 11, 11));

        g.setColor(new Color(255, 255, 255, 0x8C));
        g.fill(new Ellipse2D.Double(59.5 - 1.7, 31.2 - 1.7, 3.4, 3.4));

        g.dispose();
        return img;
    }
}
