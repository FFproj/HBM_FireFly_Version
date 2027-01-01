import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;

/** Convert indexed/palette PNGs to RGBA (Minecraft's texture loader mishandles some palettes). */
public final class ConvertPng {
    public static void main(String[] args) throws Exception {
        for (String path : args) {
            BufferedImage src = ImageIO.read(new File(path));
            if (src == null) throw new IllegalArgumentException("not a PNG: " + path);
            BufferedImage out = new BufferedImage(src.getWidth(), src.getHeight(),
                BufferedImage.TYPE_INT_ARGB);
            out.getGraphics().drawImage(src, 0, 0, null);
            ImageIO.write(out, "png", new File(path));
            System.out.println("converted " + path);
        }
    }
}
