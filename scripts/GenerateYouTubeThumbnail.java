import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.Iterator;
import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.FileImageOutputStream;

/**
 * Generates YouTube Studio compliant (< 2 MB) high-CTR Thumbnails for Monday's
 * Value-First Shiva Peace video:
 *   1. 1280x720 (16:9) YouTube Custom Thumbnail (safe from bottom-right duration badge)
 *   2. 1080x1920 (9:16) YouTube Shorts Vertical Cover Thumbnail
 */
public class GenerateYouTubeThumbnail {

    private static final File ROOT = new File("/Users/bhuwanjoshi/work/worship");
    private static final File SHRINE_DIR = new File(ROOT, "android/app/src/main/assets/shrine");
    private static final File PLAY_DIR = new File(ROOT, "play_store");
    private static final File OUT_DIR = new File(ROOT, "marketing/youtube_shorts/thumbnails");

    private static final Color OBSIDIAN_UMBER = new Color(0x0D, 0x0B, 0x0A);
    private static final Color SACRED_GOLD = new Color(0xD8, 0xAF, 0x52);
    private static final Color BRIGHT_GOLD = new Color(0xFF, 0xE0, 0x82);
    private static final Color HONEY_SAFFRON = new Color(0xFF, 0x9E, 0x2C);
    private static final Color KARPURA_IVORY = new Color(0xFF, 0xFD, 0xF8);
    private static final Color SANDALWOOD_DUST = new Color(0xDF, 0xD2, 0xC0);

    private static final String FONT_DEVA = "Kohinoor Devanagari";

    public static void main(String[] args) throws Exception {
        System.setProperty("java.awt.headless", "true");
        OUT_DIR.mkdirs();

        BufferedImage bg = loadShrine("backgrounds/divya_darshan.webp");
        BufferedImage shiva = trimAlpha(loadShrine("idols/shiva.webp"));
        BufferedImage lota = loadShrine("accessories/copper_lota.webp");
        BufferedImage mogra = loadShrine("flowers/mogra_flower.webp");
        BufferedImage appIcon = ImageIO.read(new File(PLAY_DIR, "icon_512x512.png"));

        File thumb16x9 = new File(OUT_DIR, "w2_02_monday_shiva_youtube_1280x720.jpg");
        render1280x720(bg, shiva, lota, mogra, appIcon, thumb16x9);

        File thumb9x16 = new File(OUT_DIR, "w2_02_monday_shiva_shorts_1080x1920.jpg");
        render1080x1920(bg, shiva, lota, mogra, appIcon, thumb9x16);

        System.out.printf("[OK] %s (%.1f KB)%n", thumb16x9.getAbsolutePath(), thumb16x9.length() / 1024.0);
        System.out.printf("[OK] %s (%.1f KB)%n", thumb9x16.getAbsolutePath(), thumb9x16.length() / 1024.0);
    }

    private static void render1280x720(
        BufferedImage bg, BufferedImage shiva, BufferedImage lota, BufferedImage mogra, BufferedImage appIcon, File out
    ) throws IOException {
        int w = 1280, h = 720;
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        configureQuality(g);

        // 1. Deep Obsidian Garbhagriha Base
        g.setPaint(new GradientPaint(0, 0, new Color(0x0B, 0x08, 0x07), w, h, new Color(0x1C, 0x11, 0x0A)));
        g.fillRect(0, 0, w, h);

        // 2. Right-side Divya Darshan stone & golden halo sanctum seamlessly feathered into left dark canvas
        int sanctumW = 760;
        int sanctumX = w - sanctumW + 30;
        // Crop upper golden halo & carved stone altar portion of divya_darshan.webp (940x1673 -> top 0..920)
        g.drawImage(bg, sanctumX, -20, sanctumX + sanctumW, h + 40, 0, 12, bg.getWidth(), 860, null);

        // Smooth horizontal obsidian feather on left side of sanctum so left text pops at AAA contrast
        g.setPaint(new GradientPaint(440, 0, new Color(11, 8, 7, 255), 800, 0, new Color(11, 8, 7, 0)));
        g.fillRect(0, 0, 810, h);
        g.setPaint(new GradientPaint(0, h - 180, new Color(11, 8, 7, 0), 0, h, new Color(11, 8, 7, 210)));
        g.fillRect(0, h - 180, w, 180);

        // 3. Radiant Golden Prabhamandal Halo centered cleanly behind Bhagwan Shiva on right (cx = 945, cy = 315)
        float shivaCx = 948f;
        float haloCy = 295f;
        float haloR = 265f;
        g.setPaint(new RadialGradientPaint(
            new Point2D.Float(shivaCx, haloCy), haloR,
            new float[]{0f, 0.48f, 0.80f, 1f},
            new Color[]{
                new Color(255, 248, 215, 195),
                new Color(255, 212, 95, 125),
                new Color(255, 168, 42, 45),
                new Color(13, 11, 10, 0)
            }
        ));
        g.fill(new Ellipse2D.Float(shivaCx - haloR, haloCy - haloR, haloR * 2, haloR * 2));

        // 4. Majestic Close-Up of Bhagwan Shiva seated on right (x = 710..1186, y = 135..695)
        float idolH = 555f;
        float idolW = idolH * ((float) shiva.getWidth() / shiva.getHeight());
        int idolX = Math.round(shivaCx - idolW / 2f);
        int idolY = 148;
        // Grounded pedestal shadow
        for (int i = 0; i < 8; i++) {
            float sc = 1f - i * 0.08f;
            float sw = idolW * 0.96f * sc, sh = 34f * sc;
            g.setColor(new Color(0x16, 0x0C, 0x06, 22));
            g.fill(new Ellipse2D.Float(shivaCx - sw / 2f, idolY + idolH - 12 - sh / 2f, sw, sh));
        }
        g.drawImage(shiva, idolX, idolY, Math.round(idolW), Math.round(idolH), null);

        // 5. Accurately tilted (-64 deg counter-clockwise) Copper Lota pouring shimmering Jal Abhishek onto Shiva's Jata!
        drawTiltedLotaAndWater(g, lota, shivaCx + 2f, idolY + 26f, 118f);

        // 6. Delicate white Mogra petals for atmospheric depth
        drawRotatedSprite(g, mogra, 705, 165, 42, -18f, 0.88f);
        drawRotatedSprite(g, mogra, 1192, 235, 38, 24f, 0.86f);
        drawRotatedSprite(g, mogra, 745, 515, 36, 40f, 0.82f);
        drawRotatedSprite(g, mogra, 1168, 560, 40, -32f, 0.80f);

        // 7. LEFT HALF: HIGH-CTR YOUTUBE TYPOGRAPHY (Readable even on tiny 160px phone thumbnails!)
        int lx = 64;

        // Top Saffron-Gold Pill Badge
        String badge = "सोमवार प्रातः शांति सूत्र";
        g.setFont(new Font(FONT_DEVA, Font.BOLD, 28));
        int bw = g.getFontMetrics().stringWidth(badge) + 74;
        RoundRectangle2D.Float pill = new RoundRectangle2D.Float(lx, 76, bw, 56, 56, 56);
        g.setColor(new Color(28, 17, 10, 235));
        g.fill(pill);
        g.setStroke(new BasicStroke(2.5f));
        g.setColor(SACRED_GOLD);
        g.draw(pill);
        g.setColor(HONEY_SAFFRON);
        g.fill(new Ellipse2D.Float(lx + 22, 98, 12, 12));
        g.setColor(BRIGHT_GOLD);
        g.drawString(badge, lx + 46, 113);

        // Line 1: Emotional Relatable Question (Huge Ivory)
        g.setFont(new Font(FONT_DEVA, Font.BOLD, 74));
        drawShadowLeft(g, "मन बेचैन लगे?", lx, 240, KARPURA_IVORY, 5);

        // Line 2: Hero Golden Value Promise (Giant Temple Gold with warm outer glow!)
        g.setFont(new Font(FONT_DEVA, Font.BOLD, 96));
        g.setColor(new Color(255, 178, 48, 70));
        g.drawString("३ शिव नियम", lx + 3, 362);
        drawShadowLeft(g, "३ शिव नियम", lx, 358, BRIGHT_GOLD, 6);

        // Accent gold underline bar
        g.setPaint(new GradientPaint(lx, 386, BRIGHT_GOLD, lx + 460, 386, new Color(216, 175, 82, 0)));
        g.fill(new RoundRectangle2D.Float(lx, 382, 460, 6, 6, 6));

        // Line 3: Instant practical takeaway
        g.setFont(new Font(FONT_DEVA, Font.BOLD, 44));
        drawShadowLeft(g, "सुबह बस २ मिनट करें", lx, 452, new Color(0xFF, 0xEC, 0xC4), 4);

        g.setFont(new Font(FONT_DEVA, Font.PLAIN, 30));
        drawShadowLeft(g, "सांस • महादेव जलाभिषेक • ४३२ Hz शंखनाद", lx, 506, SANDALWOOD_DUST, 3);

        // Bottom-left subtle brand & mantra strip (100% clear of YouTube's bottom-right timestamp!)
        int by = 576;
        RoundRectangle2D.Float bCard = new RoundRectangle2D.Float(lx, by, 540, 84, 22f, 22f);
        g.setColor(new Color(22, 14, 10, 225));
        g.fill(bCard);
        g.setStroke(new BasicStroke(2.0f));
        g.setColor(new Color(216, 175, 82, 170));
        g.draw(bCard);

        drawRoundedImage(g, appIcon, lx + 14, by + 12, 60, 60, 14f);
        g.setFont(new Font(FONT_DEVA, Font.BOLD, 30));
        g.setColor(KARPURA_IVORY);
        g.drawString("पवित्र मंदिर", lx + 90, by + 40);
        g.setFont(new Font(FONT_DEVA, Font.BOLD, 22));
        g.setColor(BRIGHT_GOLD);
        g.drawString("हर हर महादेव  •  100% शांति (0% Ads)", lx + 90, by + 70);

        // Subtle outer temple-gold frame hairline
        g.setStroke(new BasicStroke(4f));
        g.setColor(new Color(216, 175, 82, 95));
        g.drawRect(8, 8, w - 16, h - 16);

        g.dispose();
        saveJpg(img, out, 0.94f);
    }

    private static void render1080x1920(
        BufferedImage bg, BufferedImage shiva, BufferedImage lota, BufferedImage mogra, BufferedImage appIcon, File out
    ) throws IOException {
        int w = 1080, h = 1920;
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        configureQuality(g);

        g.setColor(OBSIDIAN_UMBER);
        g.fillRect(0, 0, w, h);

        // Shifted Divya Darshan background (clean obsidian header above so Lota clears giant title!)
        int topY = 395;
        int bgW = 1140;
        int bgH = Math.round(bgW * ((float) bg.getHeight() / bg.getWidth()));
        g.drawImage(bg, (w - bgW) / 2, topY, bgW, bgH, null);
        g.setPaint(new GradientPaint(0, topY - 10, OBSIDIAN_UMBER, 0, topY + 130, new Color(13, 11, 10, 0)));
        g.fillRect(0, topY - 10, w, 140);

        // Radiant Prabhamandal halo behind Shiva
        float cx = w / 2f;
        float haloCy = topY + 345f;
        g.setPaint(new RadialGradientPaint(
            new Point2D.Float(cx, haloCy), 300f,
            new float[]{0f, 0.52f, 0.85f, 1f},
            new Color[]{new Color(255, 248, 220, 175), new Color(255, 215, 102, 98), new Color(255, 175, 45, 35), new Color(13, 11, 10, 0)}
        ));
        g.fill(new Ellipse2D.Float(cx - 300f, haloCy - 300f, 600f, 600f));

        // Bhagwan Shiva seated majestically on carved altar
        float idolH = 650f;
        float idolW = idolH * ((float) shiva.getWidth() / shiva.getHeight());
        int idolX = Math.round(cx - idolW / 2f);
        int idolY = topY + 175;
        for (int i = 0; i < 8; i++) {
            float sc = 1f - i * 0.08f;
            float sw = idolW * 0.96f * sc, sh = 42f * sc;
            g.setColor(new Color(0x16, 0x0C, 0x06, 22));
            g.fill(new Ellipse2D.Float(cx - sw / 2f, idolY + idolH - 10 - sh / 2f, sw, sh));
        }
        g.drawImage(shiva, idolX, idolY, Math.round(idolW), Math.round(idolH), null);

        // Accurately tilted Copper Lota Jal Abhishek on Shiva's crown
        drawTiltedLotaAndWater(g, lota, cx + 4f, idolY + 30f, 134f);

        // Mogra blossoms on altar ledge & floating
        float ledgeY = idolY + idolH + 4f;
        for (int i = -2; i <= 2; i++) {
            drawRotatedSprite(g, mogra, cx + i * 54f, ledgeY + (2 - Math.abs(i)) * 5f, 52, i * 24f, 1f);
        }
        drawRotatedSprite(g, mogra, 165, 620, 48, -20f, 0.85f);
        drawRotatedSprite(g, mogra, 920, 560, 44, 30f, 0.85f);
        drawRotatedSprite(g, mogra, 880, 980, 42, -35f, 0.80f);

        // Top & bottom deep vignettes for huge mobile-grid legibility
        g.setPaint(new GradientPaint(0, 0, new Color(10, 8, 7, 252), 0, 490, new Color(10, 8, 7, 0)));
        g.fillRect(0, 0, w, 490);
        g.setPaint(new GradientPaint(0, h - 620, new Color(10, 8, 7, 0), 0, h - 180, new Color(10, 8, 7, 248)));
        g.fillRect(0, h - 620, w, 620);

        // GIANT CENTER-TOP SHORTS COVER HEADLINE (pops even in 3-column YouTube Shorts grid!)
        String pillText = "सोमवार प्रातः शांति सूत्र";
        g.setFont(new Font(FONT_DEVA, Font.BOLD, 30));
        int pw = g.getFontMetrics().stringWidth(pillText) + 76;
        RoundRectangle2D.Float pill = new RoundRectangle2D.Float((w - pw) / 2f, 128, pw, 58, 58, 58);
        g.setColor(new Color(26, 16, 10, 236));
        g.fill(pill);
        g.setStroke(new BasicStroke(2.5f));
        g.setColor(SACRED_GOLD);
        g.draw(pill);
        g.setColor(HONEY_SAFFRON);
        g.fill(new Ellipse2D.Float((w - pw) / 2f + 22, 151, 12, 12));
        g.setColor(BRIGHT_GOLD);
        g.drawString(pillText, (w - pw) / 2f + 46, 167);

        g.setFont(new Font(FONT_DEVA, Font.BOLD, 82));
        drawShadowCentered(g, "मन बेचैन लगे?", w / 2, 286, KARPURA_IVORY, 5);

        g.setFont(new Font(FONT_DEVA, Font.BOLD, 108));
        drawShadowCentered(g, "३ शिव नियम", w / 2, 404, BRIGHT_GOLD, 6);

        // Bottom crisp Shorts-safe badge (y = 1410..1585)
        int bx = 86, bw = w - 172, by = 1415, bh = 166;
        RoundRectangle2D.Float bCard = new RoundRectangle2D.Float(bx, by, bw, bh, 32f, 32f);
        g.setPaint(new GradientPaint(bx, by, new Color(28, 18, 12, 238), bx, by + bh, new Color(16, 11, 8, 246)));
        g.fill(bCard);
        g.setStroke(new BasicStroke(2.6f));
        g.setColor(SACRED_GOLD);
        g.draw(bCard);

        drawRoundedImage(g, appIcon, bx + 28, by + 30, 106, 106, 24f);
        g.setFont(new Font(FONT_DEVA, Font.BOLD, 42));
        g.setColor(KARPURA_IVORY);
        g.drawString("सुबह बस २ मिनट करें", bx + 160, by + 76);
        g.setFont(new Font(FONT_DEVA, Font.BOLD, 30));
        g.setColor(BRIGHT_GOLD);
        g.drawString("पवित्र मंदिर  •  हर हर महादेव", bx + 160, by + 126);

        g.dispose();
        saveJpg(img, out, 0.94f);
    }

    /** Exact -64 deg counter-clockwise Copper Lota + curved water arc + crown splash. */
    private static void drawTiltedLotaAndWater(Graphics2D g, BufferedImage lota, float crownX, float crownY, float lotaW) {
        float aspect = (float) lota.getHeight() / Math.max(1f, lota.getWidth());
        float lotaH = lotaW * aspect;
        float pivotU = 0.30f, pivotV = 0.26f;
        float lipOuterU = 0.128f, lipOuterV = 0.144f;
        float lipInnerU = 0.215f, lipInnerV = 0.135f;
        double rad = Math.toRadians(-64.0);
        float c = (float) Math.cos(rad), s = (float) Math.sin(rad);

        // Solve center so outer lip sits cleanly above & right of crown
        float desiredLipX = crownX + lotaW * 0.40f;
        float desiredLipY = crownY - lotaW * 0.62f;

        float offPx = (pivotU - 0.5f) * lotaW;
        float offPy = (pivotV - 0.5f) * lotaH;
        float dxO = (lipOuterU - pivotU) * lotaW;
        float dyO = (lipOuterV - pivotV) * lotaH;
        float relOx = offPx + dxO * c - dyO * s;
        float relOy = offPy + dxO * s + dyO * c;

        float cx = desiredLipX - relOx;
        float cy = desiredLipY - relOy;

        float dxI = (lipInnerU - pivotU) * lotaW;
        float dyI = (lipInnerV - pivotV) * lotaH;
        float ix = cx + offPx + dxI * c - dyI * s;
        float iy = cy + offPy + dxI * s + dyI * c;
        float ox = desiredLipX, oy = desiredLipY;

        // Parabolic gravity water stream from tilted lip onto Shiva's jata
        float ctrlX = ox - lotaW * 0.24f;
        float ctrlY = oy + (crownY - oy) * 0.24f;
        Path2D.Float arc = new Path2D.Float();
        arc.moveTo(ox, oy);
        arc.quadTo(ctrlX, ctrlY, crownX, crownY);

        g.setStroke(new BasicStroke(16f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(new Color(190, 236, 252, 85));
        g.draw(arc);
        g.setStroke(new BasicStroke(7.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setPaint(new GradientPaint(ox, oy, new Color(242, 252, 255, 240), crownX, crownY, new Color(210, 242, 255, 195)));
        g.draw(arc);
        g.setStroke(new BasicStroke(2.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(new Color(255, 255, 252, 225));
        g.draw(arc);

        // Luminous crown splash mist & droplets
        float mr = lotaW * 0.45f;
        g.setPaint(new RadialGradientPaint(
            new Point2D.Float(crownX, crownY + 4), mr,
            new float[]{0f, 0.55f, 1f},
            new Color[]{new Color(242, 252, 255, 155), new Color(200, 238, 255, 65), new Color(200, 238, 255, 0)}
        ));
        g.fill(new Ellipse2D.Float(crownX - mr, crownY - mr * 0.5f, mr * 2f, mr * 1.1f));
        g.setColor(new Color(245, 253, 255, 225));
        float[][] drops = {{-18, -6, 3.8f}, {16, -4, 3.5f}, {-28, 8, 3.0f}, {26, 10, 3.2f}, {-10, -12, 2.8f}, {12, -10, 2.8f}};
        for (float[] d : drops) {
            g.fill(new Ellipse2D.Float(crownX + d[0] - d[2], crownY + d[1] - d[2], d[2] * 2, d[2] * 2));
        }

        // Draw Copper Lota rotated -64 deg around exact lip pivot
        float px = cx - lotaW / 2f, py = cy - lotaH / 2f;
        AffineTransform oldTx = g.getTransform();
        g.rotate(rad, px + pivotU * lotaW, py + pivotV * lotaH);
        g.drawImage(lota, Math.round(px), Math.round(py), Math.round(lotaW), Math.round(lotaH), null);
        g.setTransform(oldTx);

        // Overflowing meniscus curling out of open copper mouth
        Path2D.Float men = new Path2D.Float();
        men.moveTo(ix, iy);
        men.quadTo(ix * 0.45f + ox * 0.55f, iy * 0.45f + oy * 0.55f - 2.5f, ox, oy);
        g.setStroke(new BasicStroke(7.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(new Color(236, 250, 255, 220));
        g.draw(men);
        g.setStroke(new BasicStroke(2.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(new Color(255, 255, 250, 225));
        g.draw(men);
    }

    private static void drawShadowLeft(Graphics2D g, String text, int x, int y, Color fg, int off) {
        g.setColor(new Color(0, 0, 0, 225));
        g.drawString(text, x + off, y + off);
        g.setColor(fg);
        g.drawString(text, x, y);
    }

    private static void drawShadowCentered(Graphics2D g, String text, int cx, int y, Color fg, int off) {
        int sw = g.getFontMetrics().stringWidth(text);
        g.setColor(new Color(0, 0, 0, 225));
        g.drawString(text, cx - sw / 2 + off, y + off);
        g.setColor(fg);
        g.drawString(text, cx - sw / 2, y);
    }

    private static void drawRoundedImage(Graphics2D g, BufferedImage img, int x, int y, int w, int h, float arc) {
        Shape clip = new RoundRectangle2D.Float(x, y, w, h, arc, arc);
        Shape prev = g.getClip();
        g.setClip(clip);
        g.drawImage(img, x, y, w, h, null);
        g.setClip(prev);
    }

    private static void drawRotatedSprite(Graphics2D g, BufferedImage bmp, float cx, float cy, float size, float rotDeg, float alpha) {
        float h = size * ((float) bmp.getHeight() / Math.max(1f, bmp.getWidth()));
        AffineTransform ot = g.getTransform();
        Composite oc = g.getComposite();
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));
        g.rotate(Math.toRadians(rotDeg), cx, cy);
        g.drawImage(bmp, Math.round(cx - size / 2f), Math.round(cy - h / 2f), Math.round(size), Math.round(h), null);
        g.setTransform(ot);
        g.setComposite(oc);
    }

    private static void configureQuality(Graphics2D g) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
    }

    private static BufferedImage loadShrine(String rel) throws IOException {
        File f = new File(SHRINE_DIR, rel);
        BufferedImage direct = ImageIO.read(f);
        if (direct != null) return direct;
        File tmp = File.createTempFile("yt_webp_", ".png");
        try {
            Process p = new ProcessBuilder("dwebp", "-quiet", f.getAbsolutePath(), "-o", tmp.getAbsolutePath())
                .redirectErrorStream(true).start();
            if (p.waitFor() != 0) throw new IOException("dwebp failed: " + f);
            return ImageIO.read(tmp);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException(e);
        } finally {
            tmp.delete();
        }
    }

    private static BufferedImage trimAlpha(BufferedImage src) {
        int w = src.getWidth(), h = src.getHeight();
        int minX = w, minY = h, maxX = -1, maxY = -1;
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                if (((src.getRGB(x, y) >>> 24) & 0xFF) >= 24) {
                    if (x < minX) minX = x; if (x > maxX) maxX = x;
                    if (y < minY) minY = y; if (y > maxY) maxY = y;
                }
            }
        }
        return (maxX < minX || maxY < minY) ? src : src.getSubimage(minX, minY, maxX - minX + 1, maxY - minY + 1);
    }

    private static void saveJpg(BufferedImage img, File dest, float quality) throws IOException {
        Iterator<ImageWriter> writers = ImageIO.getImageWritersByFormatName("jpg");
        ImageWriter writer = writers.next();
        try (FileImageOutputStream out = new FileImageOutputStream(dest)) {
            writer.setOutput(out);
            ImageWriteParam param = writer.getDefaultWriteParam();
            param.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
            param.setCompressionQuality(quality);
            writer.write(null, new IIOImage(img, null, null), param);
        } finally {
            writer.dispose();
        }
    }
}
