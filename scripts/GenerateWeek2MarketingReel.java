import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;
import java.io.BufferedOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.OutputStream;
import java.util.*;
import java.util.List;
import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.FileImageOutputStream;

/**
 * Week 2 High-Converting Facebook Reels + Built-In Google Play Download Ad Generator
 * for Pavitra Mandir (com.pavitramandir.app).
 *
 * 3-Act Architecture (18.0s, 1080x1920, 30fps, synced 432 Hz devotional + tactile UI audio):
 *   Act 1 (0.0s - 3.0s): Scroll-Stopping Sacred Light Reveal & App Promise
 *   Act 2 (3.0s - 10.4s): Live Interactive Puja Demo (Animated Tap Pointer + Real Ritual Dock)
 *     - Beat 2A (3.0s - 5.6s): Tap to Ring Bell & Light Panchmukhi Diya + Dhoop
 *     - Beat 2B (5.6s - 8.2s): Tap for Pushparpan & Live Golden Aarti (or Jal Abhishek)
 *     - Beat 2C (8.2s - 10.4s): Tap for 432 Hz Swarna Shankh Naad
 *   Act 2D (10.4s - 12.8s): Real Android App Proof Showcase (9 Deities, 8 Shrines, Bhajan Player, 0% Ads)
 *   Act 3 (12.8s - 18.0s): Dedicated Google Play Download Ad Finale
 *     - Real Pavitra Mandir Icon + Animated "Pavitra Mandir" Play Store Search + Green Install Tap
 *     - Clear Dual-Path CTA (Works for both Organic Reels & Boosted Meta App Install Ads)
 *
 * Usage:
 *   java scripts/GenerateWeek2MarketingReel.java sunday
 *   java scripts/GenerateWeek2MarketingReel.java all
 */
public class GenerateWeek2MarketingReel {

    private static final File ROOT = new File("/Users/bhuwanjoshi/work/worship");
    private static final File SHRINE_DIR = new File(ROOT, "android/app/src/main/assets/shrine");
    private static final File PLAY_DIR = new File(ROOT, "play_store");
    private static final File OUT_DIR = new File(ROOT, "marketing/facebook_reels_week2");
    private static final File VIDEO_DIR = new File(OUT_DIR, "videos");
    private static final File COVER_DIR = new File(OUT_DIR, "covers");
    private static final File PREVIEW_DIR = new File(OUT_DIR, "previews");
    private static final File AUDIO_SCRIPT = new File(ROOT, "scripts/generate_week2_audio.py");

    // Garbhagriha Chiaroscuro Palette (pavitra-mandir-design)
    private static final Color OBSIDIAN_UMBER = new Color(0x0D, 0x0B, 0x0A);
    private static final Color TEAK_DEEP = new Color(0x14, 0x0D, 0x0A);
    private static final Color TEAK_WOOD = new Color(0x22, 0x14, 0x0F);
    private static final Color SACRED_GOLD = new Color(0xD8, 0xAF, 0x52);
    private static final Color BRIGHT_GOLD = new Color(0xFF, 0xE0, 0x82);
    private static final Color HONEY_SAFFRON = new Color(0xFF, 0x9E, 0x2C);
    private static final Color TERRACOTTA_SAFFRON = new Color(0xD8, 0x58, 0x16);
    private static final Color KARPURA_IVORY = new Color(0xFF, 0xFD, 0xF8);
    private static final Color SANDALWOOD_DUST = new Color(0xCF, 0xC2, 0xB2);
    private static final Color RITUAL_INK = new Color(0x26, 0x1C, 0x16);
    private static final Color RITUAL_GOLD = new Color(0xB3, 0x83, 0x3B);
    private static final Color PLAY_GREEN = new Color(0x01, 0x87, 0x5F);
    private static final Color PLAY_GREEN_ACTIVE = new Color(0x02, 0xA3, 0x72);

    private static final String FONT_DEVA = "Kohinoor Devanagari";
    private static final String FONT_LATIN = "Avenir Next";

    private static final int W = 1080;
    private static final int H = 1920;
    private static final int FPS = 30;
    private static final float DURATION = 18.0f;
    private static final int TOTAL_FRAMES = Math.round(FPS * DURATION); // 540 frames

    private static final Map<String, BufferedImage> IMAGE_CACHE = new HashMap<>();

    private record Week2Spec(
        String dayKey,
        String slug,
        String dayBadge,
        String hookLine1,
        String hookLine2,
        String hookSubtitle,
        String beat2ATitle,
        String beat2BTitle,
        String beat2BButton,
        String beat2CTitle,
        String commentMantra,
        String shrineId,
        boolean bigIdolShrine,
        String idolId,
        String garlandId,
        String lampId,
        String incenseId,
        String aartiId,
        String shankhId,
        String prasadId,
        String ritualMode // "aarti" or "abhishek"
    ) {}

    private static final Map<String, Week2Spec> SPECS = new LinkedHashMap<>();
    static {
        SPECS.put("sunday", new Week2Spec(
            "sunday",
            "w2_01_sunday_ram_darbar_ad",
            "रविवार विशेष दर्शन  •  100% FREE & AD-FREE APP",
            "अपने फ़ोन में सजाएँ",
            "अपना पवित्र मंदिर",
            "आज रविवार — खुद करें श्री राम दरबार की लाइव पूजा",
            "घंटी बजाएँ और घी दीपक जलाएँ",
            "पुष्प चढ़ाएँ और लाइव आरती करें",
            "पुष्पांजलि व स्वर्ण आरती करें",
            "४३२ Hz शंखनाद से पावन ऊर्जा",
            "जय श्री राम",
            "swarna_peeth", true, "ram_darbar", "marigold",
            "peacock", "kamal_dhoop", "golden", "swarna", "laddu_bowl",
            "aarti"
        ));
        SPECS.put("monday", new Week2Spec(
            "monday",
            "w2_02_monday_shiva_abhishek_ad",
            "सोमवार महादेव दर्शन  •  100% FREE & AD-FREE APP",
            "घर बैठे फ़ोन पर करें",
            "भगवान शिव का अभिषेक",
            "बिना किसी Ads के रोज़ सुबह २ मिनट की शांत पूजा",
            "मंदिर घंटी बजाएँ व पंचमुखी दीप जलाएँ",
            "ताम्र कलश से करें शिव जलाभिषेक",
            "पवित्र जल अभिषेक व आरती करें",
            "४३२ Hz शंखनाद से शिव साधना",
            "हर हर महादेव",
            "divya_darshan", true, "shiva", "mogra",
            "brass", "dhoop", "traditional", "ivory", "halwa",
            "abhishek"
        ));
        SPECS.put("tuesday", new Week2Spec(
            "tuesday",
            "w2_03_tuesday_hanuman_aarti_ad",
            "मंगलवार हनुमान दर्शन  •  100% FREE & AD-FREE APP",
            "आरती के बीच Ads से",
            "हमेशा के लिए मुक्ति!",
            "फ़ोन पर खुद करें संकटमोचन हनुमान जी की शांत पूजा",
            "घंटी बजाएँ और घी दीपक जलाएँ",
            "गेंदा पुष्प चढ़ाएँ व दिव्य आरती करें",
            "पुष्पांजलि व हनुमान आरती करें",
            "४३२ Hz शंखनाद व हनुमान चालीसा",
            "जय बजरंगबली",
            "carved", false, "hanuman", "marigold",
            "brass", "agarbatti", "golden", "swarna", "laddu",
            "aarti"
        ));
        SPECS.put("wednesday", new Week2Spec(
            "wednesday",
            "w2_04_wednesday_ganesha_puja_ad",
            "बुधवार श्री गणेश दर्शन  •  100% FREE & AD-FREE APP",
            "सुबह की शुरुआत करें",
            "श्री गणेश लाइव पूजा से",
            "असली मंदिर जैसा अनुभव — अब आपके फ़ोन में निशुल्क",
            "मंदिर घंटी व एकमुखी घी दीप जलाएँ",
            "ताज़े पुष्प व केसर मोदक भोग चढ़ाएँ",
            "पुष्पांजलि व गणेश आरती करें",
            "४३२ Hz शंखनाद से मंगल आरंभ",
            "गणपति बप्पा मोरया",
            "marble", false, "ganesh_hanuman", "marigold",
            "peacock", "kamal_dhoop", "traditional", "ivory", "modak",
            "aarti"
        ));
        SPECS.put("thursday", new Week2Spec(
            "thursday",
            "w2_05_thursday_radha_krishna_ad",
            "गुरुवार राधा-कृष्ण दर्शन  •  100% FREE & AD-FREE APP",
            "२ मिनट की शांति —",
            "श्री राधा-कृष्ण लाइव दर्शन",
            "कमल पीठ मंदिर, मधुर भजन व ४३२ Hz शंखनाद",
            "मंदिर घंटी व मोर दीपस्तंभ जलाएँ",
            "गुलाब पुष्प व स्वर्ण आरती अर्पित करें",
            "गुलाब पुष्पांजलि व आरती करें",
            "४३२ Hz स्वर्ण शंखनाद सुनें",
            "राधे राधे",
            "kamal_peeth", true, "radha_krishna", "rose_jasmine",
            "peacock", "kamal_dhoop", "golden", "swarna", "laddu",
            "aarti"
        ));
        SPECS.put("friday", new Week2Spec(
            "friday",
            "w2_06_friday_lakshmi_durga_ad",
            "शुक्रवार माँ शक्ति दर्शन  •  0% ADS FOR PARENTS",
            "माता-पिता के फ़ोन में",
            "लगाएँ १००% सुरक्षित मंदिर",
            "०% विज्ञापन • बड़े स्पष्ट हिंदी बटन • ९ देवी-देवता",
            "घंटी बजाएँ और अखंड दीप प्रज्वलित करें",
            "कमल व गुलाब पुष्प से महा-आरती करें",
            "पुष्पांजलि व महा-आरती करें",
            "४३२ Hz शंखनाद व देवी आरती",
            "जय माता दी",
            "swarna_peeth", true, "durga", "lotus_pearl",
            "brass", "dhoop", "karpura", "ivory", "halwa",
            "aarti"
        ));
        SPECS.put("saturday", new Week2Spec(
            "saturday",
            "w2_07_saturday_shani_dev_ad",
            "शनिवार शनिदेव दर्शन  •  100% FREE & AD-FREE APP",
            "शनिवार संध्या दीपदान",
            "अब अपने फ़ोन पर करें",
            "सरसों तेल दीपक • नीले पुष्प • बिना किसी Ads के",
            "घंटी बजाएँ और पंचमुखी दीप जलाएँ",
            "नीले ऑर्किड पुष्प व शनिदेव आरती करें",
            "नीले पुष्प व संध्या आरती करें",
            "४३२ Hz स्वर्ण शंखनाद से शांति",
            "जय शनिदेव",
            "diwali", false, "shanidev", "mogra",
            "brass", "dhoop", "golden", "swarna", "halwa",
            "aarti"
        ));
    }

    public static void main(String[] args) throws Exception {
        System.setProperty("java.awt.headless", "true");
        VIDEO_DIR.mkdirs();
        COVER_DIR.mkdirs();
        PREVIEW_DIR.mkdirs();

        String target = args.length > 0 ? args[0].toLowerCase(Locale.ROOT) : "sunday";
        List<Week2Spec> toRender = new ArrayList<>();
        if (target.equals("all")) {
            toRender.addAll(SPECS.values());
        } else if (SPECS.containsKey(target)) {
            toRender.add(SPECS.get(target));
        } else {
            throw new IllegalArgumentException("Unknown dayKey: " + target + " (use sunday..saturday or all)");
        }

        boolean exportPreviews = toRender.size() == 1;
        for (Week2Spec spec : toRender) {
            renderOneReel(spec, exportPreviews);
        }
    }

    private static void renderOneReel(Week2Spec spec, boolean exportPreviews) throws Exception {
        System.out.printf("==> Generating Week 2 Video + Download Ad: %s (%s)%n", spec.slug(), spec.dayKey());

        File audioWav = new File("/tmp/" + spec.slug() + "_audio.wav");
        Process ap = new ProcessBuilder(
            "/opt/homebrew/bin/python3", AUDIO_SCRIPT.getAbsolutePath(),
            spec.ritualMode(), audioWav.getAbsolutePath(), spec.dayKey()
        ).inheritIO().start();
        if (ap.waitFor() != 0) {
            throw new RuntimeException("Audio generation failed for " + spec.slug());
        }

        File mp4Out = new File(VIDEO_DIR, spec.slug() + ".mp4");
        File coverOut = new File(COVER_DIR, spec.slug() + "_cover.png");

        List<String> cmd = List.of(
            "/opt/homebrew/bin/ffmpeg", "-y", "-loglevel", "error",
            "-f", "rawvideo", "-pix_fmt", "rgb24",
            "-s", W + "x" + H, "-r", String.valueOf(FPS),
            "-i", "-",
            "-i", audioWav.getAbsolutePath(),
            "-c:v", "libx264", "-preset", "medium", "-crf", "19",
            "-pix_fmt", "yuv420p", "-profile:v", "high", "-movflags", "+faststart",
            "-c:a", "aac", "-b:a", "192k", "-ar", "44100", "-ac", "2",
            "-shortest",
            mp4Out.getAbsolutePath()
        );

        Process proc = new ProcessBuilder(cmd).redirectError(ProcessBuilder.Redirect.INHERIT).start();
        BufferedImage frameImg = new BufferedImage(W, H, BufferedImage.TYPE_INT_RGB);
        int[] pixels = ((DataBufferInt) frameImg.getRaster().getDataBuffer()).getData();
        byte[] rgbBuf = new byte[W * H * 3];

        // Preview timestamps to visually verify every act, tap ripple & transition
        Set<Integer> previewFrames = exportPreviews
            ? Set.of(
                Math.round(1.6f * FPS),   // Act 1: Sacred Light Reveal & App Hook
                Math.round(3.65f * FPS),  // Act 2A: Live Finger Tap + Ripple on Ritual Dock
                Math.round(7.1f * FPS),   // Act 2B: Pushparpan & Golden Aarti
                Math.round(11.6f * FPS),  // Act 2D: 2-Phone Real App Proof Showcase
                Math.round(15.60f * FPS), // Act 3A: Play Store Green Install Tap + Ripple
                Math.round(16.6f * FPS)   // Act 3B: Final Download Ad CTA
            )
            : Set.of();

        int coverFrame = Math.round(7.1f * FPS);

        try (OutputStream out = new BufferedOutputStream(proc.getOutputStream(), 1024 * 1024)) {
            for (int f = 0; f < TOTAL_FRAMES; f++) {
                float t = f / (float) FPS;
                Graphics2D g = frameImg.createGraphics();
                configureQuality(g);
                renderFrame(g, spec, t);
                g.dispose();

                if (f == coverFrame) {
                    savePng(frameImg, coverOut);
                }
                if (previewFrames.contains(f)) {
                    String label = String.format("%s_t%04.1fs.png", spec.dayKey(), t);
                    savePng(frameImg, new File(PREVIEW_DIR, label));
                }

                int bi = 0;
                for (int p = 0; p < pixels.length; p++) {
                    int rgb = pixels[p];
                    rgbBuf[bi++] = (byte) ((rgb >> 16) & 0xFF);
                    rgbBuf[bi++] = (byte) ((rgb >> 8) & 0xFF);
                    rgbBuf[bi++] = (byte) (rgb & 0xFF);
                }
                out.write(rgbBuf);
            }
        }

        if (proc.waitFor() != 0) {
            throw new RuntimeException("ffmpeg failed for " + spec.slug());
        }
        audioWav.delete();
        System.out.printf("   [OK] %s (%.2f MB) + cover %s%n",
            mp4Out.getAbsolutePath(), mp4Out.length() / (1024.0 * 1024.0), coverOut.getName());
    }

    // =========================================================================
    // Master 3-Act Frame Router
    // =========================================================================
    private static void renderFrame(Graphics2D g, Week2Spec spec, float t) throws IOException {
        g.setColor(OBSIDIAN_UMBER);
        g.fillRect(0, 0, W, H);

        if (t < 10.40f) {
            // Act 1 (0..3.0s) + Act 2A/2B/2C (3.0..10.4s): Live Interactive Sanctum
            renderSanctumActs(g, spec, t);
            // Smooth golden-obsidian crossfade out into Beat 2D (10.15..10.40s)
            if (t > 10.12f) {
                float fade = clamp01((t - 10.12f) / 0.28f);
                g.setColor(new Color(13, 11, 10, Math.round(fade * 255)));
                g.fillRect(0, 0, W, H);
            }
        } else if (t < 12.80f) {
            // Beat 2D (10.4..12.8s): 2-Phone Real App Feature Proof Showcase
            float localT = t - 10.40f;
            renderAppProofShowcase(g, spec, localT);
            if (localT < 0.24f) {
                float fadeIn = 1f - clamp01(localT / 0.24f);
                g.setColor(new Color(13, 11, 10, Math.round(fadeIn * 255)));
                g.fillRect(0, 0, W, H);
            }
            if (localT > 2.14f) {
                float fadeOut = clamp01((localT - 2.14f) / 0.26f);
                g.setColor(new Color(13, 11, 10, Math.round(fadeOut * 255)));
                g.fillRect(0, 0, W, H);
            }
        } else {
            // Act 3 (12.8..18.0s): Dedicated Google Play Download Ad Finale
            float localT = t - 12.80f;
            renderDownloadAdFinale(g, spec, localT);
            if (localT < 0.26f) {
                float fadeIn = 1f - clamp01(localT / 0.26f);
                g.setColor(new Color(13, 11, 10, Math.round(fadeIn * 255)));
                g.fillRect(0, 0, W, H);
            }
        }
    }

    // =========================================================================
    // ACT 1 & ACT 2A/2B/2C — Sacred Reveal + Live Interactive Puja Demo
    // =========================================================================
    private static void renderSanctumActs(Graphics2D g, Week2Spec spec, float t) throws IOException {
        // Dynamic camera motion: dramatic pull-out in Act 1 (1.16 -> 1.03), then slow breathing zoom-in (1.03 -> 1.08)
        float cameraZoom;
        if (t < 1.6f) {
            cameraZoom = 1.16f - 0.13f * easeOutCubic(t / 1.6f);
        } else {
            cameraZoom = 1.03f + 0.055f * ((t - 1.6f) / 8.8f);
        }

        // Interactive Ritual State driven by finger taps at 3.60s, 6.05s, 8.60s
        boolean lampsLit = (t >= 3.60f);
        int litWicks = lampsLit ? Math.min(5, 1 + (int) ((t - 3.60f) * 3.8f)) : 0;
        boolean showSmoke = (t >= 3.68f);

        float bellSwingDeg = 0f;
        if (t < 2.2f) {
            bellSwingDeg = (float) (Math.sin(t * 10.0) * 15.0 * Math.exp(-t * 0.9));
        } else if (t >= 3.60f && t < 6.0f) {
            float bt = t - 3.60f;
            bellSwingDeg = (float) (Math.sin(bt * 10.5) * 18.0 * Math.exp(-bt * 0.85));
        }

        boolean showAbhishek = spec.ritualMode().equals("abhishek") && t >= 6.05f && t < 8.55f;
        float aartiOrbit = -1f;
        if (t >= 6.05f && t < 8.65f) {
            aartiOrbit = (t - 6.05f) / 2.60f;
        }
        float petalIntensity = (t >= 6.05f) ? 1.15f : (t >= 0.4f ? 0.25f : 0f);
        boolean activeShankh = (t >= 8.60f);
        float shankhPhase = activeShankh ? (t - 8.60f) * 1.45f : 0f;

        // Seamless obsidian-to-amber header backdrop above shifted sanctum (eliminates any horizontal seam line!)
        int sceneTopY = spec.bigIdolShrine() ? 245 : 165;
        BufferedImage bg = loadShrineAsset("backgrounds/" + spec.shrineId() + ".png");
        // Vertically mirror the very top strip of the shrine background so pixel colors match 100% at y = sceneTopY
        g.drawImage(bg, 0, 0, W, sceneTopY + 2, 0, Math.max(1, bg.getHeight() / 6), bg.getWidth(), 0, null);

        Graphics2D sg = (Graphics2D) g.create();
        sg.translate(0, sceneTopY);
        renderAnimatedAltar(
            sg, W, H - sceneTopY, cameraZoom, t, spec,
            lampsLit, litWicks, showSmoke, showAbhishek,
            aartiOrbit, activeShankh, shankhPhase, bellSwingDeg, petalIntensity
        );
        sg.dispose();

        // Soft feather band directly over y = sceneTopY so even textured backgrounds blend invisibly
        g.setPaint(new GradientPaint(0, 0, new Color(11, 8, 6, 252), 0, sceneTopY + 120, new Color(11, 8, 6, 0)));
        g.fillRect(0, 0, W, sceneTopY + 120);

        // Opening 0.0 -> 0.85s Golden Divine Light Reveal (Garbhagriha Chiaroscuro)
        if (t < 1.05f) {
            float reveal = easeOutCubic(clamp01(t / 0.85f));
            int darkAlpha = Math.round((1f - reveal) * 235);
            g.setColor(new Color(13, 11, 10, darkAlpha));
            g.fillRect(0, 0, W, H);

            // Golden sunbeam flash peeking through at 0.08..0.85s
            float burst = (float) Math.sin(clamp01(t / 0.95f) * Math.PI);
            if (burst > 0.01f) {
                RadialGradientPaint bloom = new RadialGradientPaint(
                    new Point2D.Float(W / 2f, 620f), 580f,
                    new float[]{0f, 0.45f, 1f},
                    new Color[]{
                        new Color(255, 240, 180, Math.round(burst * 145)),
                        new Color(255, 175, 55, Math.round(burst * 65)),
                        new Color(13, 11, 10, 0)
                    }
                );
                g.setPaint(bloom);
                g.fillRect(0, 0, W, H);
            }
        }

        // Top & Bottom Garbhagriha Vignettes for AAA text legibility
        g.setPaint(new GradientPaint(0, 0, new Color(10, 7, 5, 245), 0, 440, new Color(10, 7, 5, 0)));
        g.fillRect(0, 0, W, 440);

        g.setPaint(new GradientPaint(0, H - 640, new Color(10, 7, 5, 0), 0, H - 220, new Color(10, 7, 5, 245)));
        g.fillRect(0, H - 640, W, 640);

        // Dynamic Top Hook Banner (changes cleanly for Act 1 vs Beats 2A/2B/2C)
        drawAct1And2TopHeader(g, spec, t);

        // Bottom Interactive App Dock (Act 1: Brand App Lockup; Act 2: Interactive Ritual Tap Button + Pointer)
        drawAct1And2BottomDock(g, spec, t);
    }

    private static void renderAnimatedAltar(
        Graphics2D g, int width, int height, float zoom, float t, Week2Spec spec,
        boolean litFlames, int litWickCount, boolean showSmoke, boolean showAbhishek,
        float aartiOrbitProgress, boolean activeShankh, float shankhWavePhase,
        float bellSwingDeg, float petalIntensity
    ) throws IOException {
        float imageRatio = 1672f / 940f;
        float imageWidth = Math.max((float) width, (float) height / imageRatio) * zoom;
        float leftOffset = (width - imageWidth) / 2f;

        // 1. Shrine Background
        BufferedImage bg = loadShrineAsset("backgrounds/" + spec.shrineId() + ".png");
        int bgW = Math.round(imageWidth);
        int bgH = Math.round(imageWidth * ((float) bg.getHeight() / bg.getWidth()));
        g.drawImage(bg, Math.round(leftOffset), 0, bgW, bgH, null);

        // Warm sanctuary ambient light pulse (brightens dramatically when diyas ignite!)
        float ambientStrength = litFlames ? 1.0f : 0.45f;
        float pulse = (0.88f + 0.12f * (float) Math.sin(t * 3.4)) * ambientStrength;
        RadialGradientPaint sanctumGlow = new RadialGradientPaint(
            new Point2D.Float(width / 2f, imageWidth * 0.48f), imageWidth * 0.56f,
            new float[]{0f, 0.55f, 1f},
            new Color[]{
                new Color(255, 195, 78, Math.round(62 * pulse)),
                new Color(216, 120, 28, Math.round(28 * pulse)),
                new Color(13, 11, 10, 0)
            }
        );
        g.setPaint(sanctumGlow);
        g.fillRect(0, 0, width, height);

        // 2. Garland Frame (for standard shrines; Big Idol shrines like swarna_peeth show full luminous wall)
        if (!spec.bigIdolShrine()) {
            String garlandPath = switch (spec.garlandId()) {
                case "rose_jasmine" -> "garlands/rose_jasmine.png";
                case "lotus_pearl" -> "garlands/lotus_pearl.png";
                case "mogra" -> "garlands/mogra.png";
                default -> "garlands/marigold.png";
            };
            BufferedImage garland = loadShrineAsset(garlandPath);
            float fLeft = spec.shrineId().equals("carved") ? 0.140f : 0.145f;
            float fTop = 0.025f;
            float fRight = spec.shrineId().equals("carved") ? 0.860f : 0.855f;
            float fBottom = 0.655f;
            float pillarW = 0.088f;
            float topH = 0.165f;

            int sw = garland.getWidth(), sh = garland.getHeight();
            int sideSrcW = Math.max(1, (int) (sw * 0.125f));
            int topSrcX = (int) (sw * 0.1065f);
            int topSrcW = Math.max(1, (int) (sw * (1f - 2f * 0.1065f)));
            int topSrcH = Math.max(1, (int) (sh * 0.275f));

            int topLeftX = Math.round(leftOffset + fLeft * imageWidth);
            int topLeftY = Math.round(fTop * imageWidth);
            int rightPillarX = Math.round(leftOffset + (fRight - pillarW) * imageWidth);
            int sideDstW = Math.max(1, Math.round(pillarW * imageWidth));
            int sideDstH = Math.max(1, Math.round((fBottom - fTop) * imageWidth));

            g.drawImage(garland, topLeftX, topLeftY, topLeftX + sideDstW, topLeftY + sideDstH, 0, 0, sideSrcW, sh, null);
            g.drawImage(garland, rightPillarX, topLeftY, rightPillarX + sideDstW, topLeftY + sideDstH, sw - sideSrcW, 0, sw, sh, null);

            float archLeft = fLeft + pillarW * 0.85f;
            float archRight = fRight - pillarW * 0.85f;
            int archX = Math.round(leftOffset + archLeft * imageWidth);
            int archW = Math.max(1, Math.round((archRight - archLeft) * imageWidth));
            int archH = Math.max(1, Math.round(topH * imageWidth));
            g.drawImage(garland, archX, topLeftY, archX + archW, topLeftY + archH, topSrcX, 0, topSrcX + topSrcW, topSrcH, null);
        }

        // 3. Idol Placement (matches Android ShrineSpace.kt bigIdol vs standard proportions!)
        BufferedImage idol = loadShrineAsset("idols/" + spec.idolId() + ".png");
        float aspect = (float) idol.getWidth() / Math.max(1f, idol.getHeight());
        boolean singleDeity = spec.idolId().equals("shiva") || spec.idolId().equals("lakshmi")
            || spec.idolId().equals("durga") || spec.idolId().equals("hanuman") || spec.idolId().equals("shanidev");

        float maxW, maxH, idolBottom;
        if (spec.bigIdolShrine()) {
            maxW = singleDeity ? 0.54f : 0.62f;
            maxH = 0.545f;
            idolBottom = 0.692f;
        } else {
            maxW = singleDeity ? 0.405f : 0.485f;
            maxH = 0.420f;
            idolBottom = 0.680f;
        }
        float idolW = Math.min(maxW, maxH * aspect);
        float idolH = idolW / aspect;
        float idolLeft = 0.5f - idolW / 2f;
        float idolTop = idolBottom - idolH;

        // Prabhamandal Halo behind deity crown (blooms softly behind, never washes out faces)
        float haloCenterX = leftOffset + 0.50f * imageWidth;
        float haloCenterY = (idolTop + 0.21f * idolH) * imageWidth;
        float haloPulse = 1.0f + 0.05f * (float) Math.sin(t * 2.8);
        float haloR = imageWidth * (spec.bigIdolShrine() ? 0.195f : 0.145f) * haloPulse;
        RadialGradientPaint haloGrad = new RadialGradientPaint(
            new Point2D.Float(haloCenterX, haloCenterY), haloR,
            new float[]{0f, 0.52f, 0.82f, 1f},
            new Color[]{
                new Color(255, 251, 227, 160),
                new Color(255, 231, 119, 95),
                new Color(255, 202, 58, 42),
                new Color(255, 202, 58, 0)
            }
        );
        g.setPaint(haloGrad);
        g.fill(new Ellipse2D.Float(haloCenterX - haloR, haloCenterY - haloR, haloR * 2, haloR * 2));
        g.setStroke(new BasicStroke(Math.max(1.8f, imageWidth * 0.0022f)));
        g.setColor(new Color(255, 238, 155, 130));
        g.draw(new Ellipse2D.Float(haloCenterX - haloR * 0.68f, haloCenterY - haloR * 0.68f, haloR * 1.36f, haloR * 1.36f));

        // Draw Idol (no clumsy overlaid red tilak box since our murtis already have authentic painted tilaks!)
        g.drawImage(
            idol,
            Math.round(leftOffset + idolLeft * imageWidth),
            Math.round(idolTop * imageWidth),
            Math.round(idolW * imageWidth),
            Math.round(idolH * imageWidth),
            null
        );

        // 4. Incense & Standing Lamp on altar marble floor
        String incenseAsset = switch (spec.incenseId()) {
            case "dhoop" -> "incense/dhoop_dani.png";
            case "kamal_dhoop" -> "incense/kamal_dhoop.png";
            case "mayur_dhoop" -> "incense/mayur_dhoop.png";
            default -> "incense/agarbatti.png";
        };
        float incenseW = spec.incenseId().equals("kamal_dhoop") ? 0.104f : 0.090f;
        float incenseX = spec.bigIdolShrine() ? 0.255f : 0.305f;
        float floorItemY = spec.bigIdolShrine() ? 0.815f : 0.860f;
        drawSprite(g, loadShrineAsset(incenseAsset), incenseX, floorItemY, incenseW, imageWidth, leftOffset, true, 0f, 1f);

        String lampAsset = switch (spec.lampId()) {
            case "peacock" -> "lamps/peacock_lamp.png";
            case "golden" -> "lamps/golden_oil.png";
            default -> "lamps/brass_diya.png";
        };
        BufferedImage lampBmp = loadShrineAsset(lampAsset);
        float lampW = 0.102f;
        float lampH = lampW * ((float) lampBmp.getHeight() / lampBmp.getWidth());
        float lampX = spec.bigIdolShrine() ? 0.785f : 0.765f;
        drawSprite(g, lampBmp, lampX, floorItemY + 0.008f, lampW, imageWidth, leftOffset, true, 0f, 1f);

        if (litFlames) {
            float[][] wicks = spec.lampId().equals("golden")
                ? new float[][]{{lampX, floorItemY + 0.008f - lampH * 0.80f}}
                : new float[][]{
                    {lampX - lampW * 0.44f, floorItemY + 0.008f - lampH * 0.77f},
                    {lampX - lampW * 0.15f, floorItemY + 0.008f - lampH * 0.73f},
                    {lampX - lampW * 0.14f, floorItemY + 0.008f - lampH * 0.81f},
                    {lampX + lampW * 0.41f, floorItemY + 0.008f - lampH * 0.80f},
                    {lampX + lampW * 0.39f, floorItemY + 0.008f - lampH * 0.74f}
                };
            for (int wi = 0; wi < Math.min(wicks.length, litWickCount); wi++) {
                drawAnimatedDiyaFlame(g, leftOffset + wicks[wi][0] * imageWidth, wicks[wi][1] * imageWidth, imageWidth * 0.023f, t, wi * 1.7f);
            }
        }
        if (showSmoke) {
            drawAnimatedIncenseSmoke(g, leftOffset + incenseX * imageWidth, (floorItemY - incenseW * 1.05f) * imageWidth, imageWidth, t);
        }

        // 5. Offered flowers at deity lotus feet
        BufferedImage marigold1 = loadShrineAsset("flowers/sunflower.png");
        BufferedImage marigold2 = loadShrineAsset("flowers/marigold_yellow.png");
        BufferedImage rose = loadShrineAsset("flowers/rose.png");
        BufferedImage mogra = loadShrineAsset("flowers/mogra_flower.png");
        BufferedImage orchid = loadShrineAsset("flowers/orchid.png");
        float[] cols = new float[]{-0.085f, -0.042f, 0f, 0.042f, 0.085f, -0.025f, 0.025f};
        float[] rows = new float[]{0.004f, 0.012f, 0.018f, 0.012f, 0.004f, 0.026f, 0.026f};
        for (int s = 0; s < cols.length; s++) {
            BufferedImage fl = spec.idolId().equals("shanidev")
                ? (s % 2 == 0 ? orchid : mogra)
                : (s % 3 == 0 ? marigold1 : (s % 3 == 1 ? marigold2 : (s % 2 == 0 ? rose : mogra)));
            drawSprite(g, fl, 0.50f + cols[s], idolBottom + rows[s], 0.064f, imageWidth, leftOffset, false, (s * 19f) - 25f, 1f);
        }

        // 6. Ornate Brass Puja Thali (neatly positioned above interactive dock with zero clipping)
        float plateY = spec.bigIdolShrine() ? 0.935f : 1.015f;
        drawSprite(g, loadShrineAsset("accessories/plate.png"), 0.50f, plateY, 0.455f, imageWidth, leftOffset, false, 0f, 1f);

        float[][] plateFlowers = new float[][]{
            {0.50f - 0.140f, plateY - 0.032f},
            {0.50f - 0.155f, plateY + 0.002f},
            {0.50f - 0.108f, plateY - 0.014f},
            {0.50f - 0.128f, plateY + 0.024f},
            {0.50f - 0.100f, plateY + 0.046f}
        };
        for (int i = 0; i < plateFlowers.length; i++) {
            BufferedImage bmp = spec.idolId().equals("shanidev")
                ? (i % 2 == 0 ? orchid : marigold2)
                : (i == 4 ? loadShrineAsset("flowers/peony.png") : (i % 2 == 0 ? marigold1 : marigold2));
            drawSprite(g, bmp, plateFlowers[i][0], plateFlowers[i][1], i == 4 ? 0.078f : 0.058f, imageWidth, leftOffset, false, i * 16f - 18f, 1f);
        }

        // Brass Shankh Stand + 432 Hz Animated Shankh
        drawSprite(g, loadShrineAsset("accessories/shankh_stand.png"), 0.620f, plateY + 0.024f, 0.116f, imageWidth, leftOffset, false, 0f, 1f);
        String shankhAsset = spec.shankhId().equals("swarna") ? "shankh/swarna.png"
            : (spec.shankhId().equals("ivory") ? "shankh/ivory.png" : "shankh/classic.png");
        if (activeShankh) {
            float sx = 0.50f, sy = spec.bigIdolShrine() ? 0.66f : 0.72f;
            float spx = leftOffset + sx * imageWidth;
            float spy = sy * imageWidth;
            for (int r = 0; r < 4; r++) {
                float wf = (shankhWavePhase + r * 0.25f) % 1.0f;
                float rad = imageWidth * (0.055f + wf * 0.24f);
                int alpha = Math.round((1f - wf) * 205);
                g.setStroke(new BasicStroke(Math.max(2.5f, imageWidth * 0.0038f)));
                g.setColor(new Color(255, 224, 130, Math.max(0, Math.min(255, alpha))));
                g.draw(new Ellipse2D.Float(spx - rad, spy - rad, rad * 2, rad * 2));
            }
            drawSprite(g, loadShrineAsset(shankhAsset), sx, sy, 0.145f, imageWidth, leftOffset, false, -18f + 3f * (float) Math.sin(t * 7.0), 1f);
        } else {
            drawSprite(g, loadShrineAsset(shankhAsset), 0.620f, plateY + 0.002f, 0.118f, imageWidth, leftOffset, false, 0f, 1f);
        }

        // Swinging Brass Bell
        float bellX = 0.18f;
        float bellY = Math.abs(bellSwingDeg) > 1.2f ? (plateY - 0.14f) : (plateY - 0.09f);
        drawSprite(g, loadShrineAsset("accessories/bell.png"), bellX, bellY, 0.088f, imageWidth, leftOffset, false, bellSwingDeg, 1f);
        if (Math.abs(bellSwingDeg) > 2.2f) {
            float bx = leftOffset + bellX * imageWidth;
            float by = bellY * imageWidth;
            g.setStroke(new BasicStroke(2.6f));
            g.setColor(new Color(255, 220, 125, Math.min(200, Math.round(Math.abs(bellSwingDeg) * 12f))));
            float arcR = imageWidth * 0.068f;
            g.draw(new Arc2D.Float(bx - arcR, by - arcR, arcR * 2, arcR * 2, -45, 90, Arc2D.OPEN));
            g.draw(new Arc2D.Float(bx - arcR, by - arcR, arcR * 2, arcR * 2, 135, 90, Arc2D.OPEN));
        }

        // Prasad Bowl
        String prasadAsset = switch (spec.prasadId()) {
            case "halwa" -> "prasad/halwa.png";
            case "modak" -> "prasad/modak.png";
            case "laddu_bowl" -> "prasad/laddu_bowl.png";
            default -> "prasad/laddu.png";
        };
        drawSprite(g, loadShrineAsset(prasadAsset), 0.50f, plateY + 0.056f, 0.122f, imageWidth, leftOffset, false, 0f, 1f);

        // Orbiting Panch-Aarti Thali with Luminous Flame
        String aartiAsset = switch (spec.aartiId()) {
            case "karpura" -> "aarti/karpura.png";
            case "golden" -> "aarti/golden.png";
            default -> "aarti/traditional.png";
        };
        float aartiX, aartiY;
        if (aartiOrbitProgress >= 0f && aartiOrbitProgress <= 1f) {
            double angle = -Math.PI / 2.0 + aartiOrbitProgress * Math.PI * 2.6;
            aartiX = 0.50f + 0.21f * (float) Math.cos(angle);
            aartiY = 0.44f + 0.16f * (float) Math.sin(angle);
            // Soft golden light trail ring
            float trailCx = leftOffset + 0.50f * imageWidth;
            float trailCy = 0.44f * imageWidth;
            g.setStroke(new BasicStroke(3.0f));
            g.setColor(new Color(255, 215, 115, 72));
            g.draw(new Ellipse2D.Float(trailCx - 0.21f * imageWidth, trailCy - 0.16f * imageWidth, 0.42f * imageWidth, 0.32f * imageWidth));
        } else {
            aartiX = 0.725f;
            aartiY = plateY - 0.055f;
        }
        drawSprite(g, loadShrineAsset(aartiAsset), aartiX, aartiY, 0.124f, imageWidth, leftOffset, false, 0f, 1f);
        if (litFlames || aartiOrbitProgress >= 0f) {
            drawAnimatedDiyaFlame(g, leftOffset + aartiX * imageWidth, (aartiY - 0.065f) * imageWidth, imageWidth * 0.030f, t, 4.2f);
        }

        // Optional Copper Lota Abhishek stream (for Monday Shiva)
        if (showAbhishek) {
            float crownX = 0.50f;
            float crownY = idolTop + 0.04f * idolH;
            float lotaY = crownY - 0.075f;
            float streamPxX = leftOffset + crownX * imageWidth;
            float streamTopY = (lotaY + 0.025f) * imageWidth;
            float streamBotY = (idolBottom - 0.03f) * imageWidth;
            g.setStroke(new BasicStroke(Math.max(4.5f, imageWidth * 0.007f), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.setPaint(new GradientPaint(streamPxX, streamTopY, new Color(215, 244, 255, 235), streamPxX, streamBotY, new Color(215, 244, 255, 55)));
            g.draw(new Line2D.Float(streamPxX, streamTopY, streamPxX, streamBotY));
            g.setColor(new Color(240, 252, 255, 225));
            for (int dr = 0; dr < 6; dr++) {
                float df = ((t * 2.5f) + dr / 6f) % 1.0f;
                float dy = streamTopY + df * (streamBotY - streamTopY);
                float dx = streamPxX + (float) Math.sin(df * 18 + dr) * 3.5f;
                g.fill(new Ellipse2D.Float(dx - 3.5f, dy - 6f, 7f, 12f));
            }
            drawSprite(g, loadShrineAsset("accessories/copper_lota.png"), crownX + 0.018f, lotaY, 0.095f, imageWidth, leftOffset, false, 25f, 1f);
        }

        // Gentle Pushparpan Falling Flower Shower
        if (petalIntensity > 0.05f) {
            int petalCount = Math.round(12 * petalIntensity);
            for (int p = 0; p < petalCount; p++) {
                float speed = 0.24f + (p % 4) * 0.055f;
                float yFrac = ((t * speed) + (p * 0.137f)) % 1.10f - 0.08f;
                if (yFrac < 0.01f || yFrac > 0.94f) continue;
                float baseX = 0.12f + ((p * 0.193f) % 0.76f);
                float sway = 0.025f * (float) Math.sin(t * 2.4f + p * 1.4f);
                BufferedImage flBmp = spec.idolId().equals("shanidev")
                    ? (p % 2 == 0 ? orchid : mogra)
                    : (p % 3 == 0 ? marigold1 : (p % 3 == 1 ? rose : mogra));
                drawSprite(g, flBmp, baseX + sway, yFrac, 0.042f, imageWidth, leftOffset, false, (t * 50f + p * 37f) % 360f, 0.90f);
            }
        }
    }

    private static void drawAct1And2TopHeader(Graphics2D g, Week2Spec spec, float t) {
        if (t < 3.0f) {
            // Act 1: Scroll-stopping bold 2-line hook
            float slide = easeOutCubic(clamp01((t - 0.15f) / 0.55f));
            int dy = Math.round((1f - slide) * 28f);
            float alpha = clamp01((t - 0.10f) / 0.40f);
            if (t > 2.72f) alpha *= 1f - clamp01((t - 2.72f) / 0.28f);

            Composite oldComp = g.getComposite();
            g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));

            drawGoldPillBadge(g, W / 2, 156 + dy, spec.dayBadge(), 23);

            // Bold 2-line Devanagari display hook
            Font hFont = new Font(FONT_DEVA, Font.BOLD, 60);
            g.setFont(hFont);
            drawShadowCentered(g, spec.hookLine1(), W / 2, 264 + dy, KARPURA_IVORY);
            drawShadowCentered(g, spec.hookLine2(), W / 2, 334 + dy, BRIGHT_GOLD);

            // Warm ivory subtitle
            Font sFont = fitFont(g, FONT_DEVA, Font.BOLD, 27, 20, spec.hookSubtitle(), W - 100);
            g.setFont(sFont);
            drawShadowCentered(g, spec.hookSubtitle(), W / 2, 386 + dy, new Color(0xFF, 0xEC, 0xC4));

            g.setComposite(oldComp);
        } else {
            // Act 2A / 2B / 2C: Crisp step header synced to each interactive tap
            String pillText;
            String title;
            float beatLocal;
            float beatDur;
            if (t < 5.60f) {
                pillText = "चरण १ / ३  •  LIVE INTERACTIVE PUJA";
                title = spec.beat2ATitle();
                beatLocal = t - 3.00f;
                beatDur = 2.60f;
            } else if (t < 8.20f) {
                pillText = "चरण २ / ३  •  LIVE INTERACTIVE PUJA";
                title = spec.beat2BTitle();
                beatLocal = t - 5.60f;
                beatDur = 2.60f;
            } else {
                pillText = "चरण ३ / ३  •  432 Hz SACRED SOUND";
                title = spec.beat2CTitle();
                beatLocal = t - 8.20f;
                beatDur = 2.20f;
            }

            float inAlpha = clamp01(beatLocal / 0.25f);
            float outAlpha = 1f - clamp01((beatLocal - (beatDur - 0.22f)) / 0.22f);
            float alpha = Math.min(inAlpha, outAlpha);
            int dy = Math.round((1f - easeOutCubic(clamp01(beatLocal / 0.35f))) * 18f);

            Composite oldComp = g.getComposite();
            g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, Math.max(0f, alpha)));

            drawGoldPillBadge(g, W / 2, 162 + dy, pillText, 22);

            Font hFont = fitFont(g, FONT_DEVA, Font.BOLD, 52, 36, title, W - 96);
            g.setFont(hFont);
            drawShadowCentered(g, title, W / 2, 274 + dy, KARPURA_IVORY);

            // Mini 3-step progress bar dots
            int barW = 240, barX = (W - barW) / 2, barY = 304 + dy;
            int activeIdx = t < 5.60f ? 0 : (t < 8.20f ? 1 : 2);
            for (int i = 0; i < 3; i++) {
                int segW = 70;
                int sx = barX + i * 85;
                g.setColor(i <= activeIdx ? BRIGHT_GOLD : new Color(255, 253, 248, 70));
                g.fill(new RoundRectangle2D.Float(sx, barY, segW, 7, 7, 7));
            }

            g.setComposite(oldComp);
        }
    }

    private static void drawAct1And2BottomDock(Graphics2D g, Week2Spec spec, float t) throws IOException {
        // Safe zone: x = 54..924 (w = 870), y = 1396..1582 (clear of FB right icons & bottom caption!)
        int dockX = 54, dockW = 870, dockY = 1400, dockH = 178;

        // Frosted RitualGlassPanel
        RoundRectangle2D.Float panel = new RoundRectangle2D.Float(dockX, dockY, dockW, dockH, 30f, 30f);
        g.setPaint(new GradientPaint(dockX, dockY, new Color(255, 253, 248, 244), dockX, dockY + dockH, new Color(245, 234, 212, 244)));
        g.fill(panel);
        g.setStroke(new BasicStroke(2.2f));
        g.setColor(RITUAL_GOLD);
        g.draw(panel);

        if (t < 3.0f) {
            // Act 1: Clean App Identity Lockup (establishes immediately that this is a real Android App!)
            BufferedImage appIcon = loadPlayAsset("icon_512x512.png");
            drawRoundedImage(g, appIcon, dockX + 26, dockY + 28, 120, 120, 26f);

            int tx = dockX + 168;
            g.setFont(new Font(FONT_DEVA, Font.BOLD, 34));
            g.setColor(RITUAL_INK);
            g.drawString("पवित्र मंदिर", tx, dockY + 66);

            g.setFont(new Font(FONT_LATIN, Font.BOLD, 22));
            g.setColor(new Color(0x8A, 0x56, 0x16));
            g.drawString("Pavitra Mandir: Puja & Aarti  •  Android App", tx, dockY + 100);

            // 3 compact trust badges + Play Store cue pill
            String[] tags = {"100% Free", "0% Ads", "9 देवी-देवता", "Google Play"};
            int cx = tx;
            g.setFont(new Font(FONT_DEVA, Font.BOLD, 19));
            for (int ti = 0; ti < tags.length; ti++) {
                String tag = tags[ti];
                int tw = g.getFontMetrics().stringWidth(tag) + 30;
                RoundRectangle2D.Float chip = new RoundRectangle2D.Float(cx, dockY + 116, tw, 38, 18f, 18f);
                g.setColor(ti == 3 ? PLAY_GREEN : RITUAL_INK);
                g.fill(chip);
                g.setColor(ti == 3 ? Color.WHITE : BRIGHT_GOLD);
                g.drawString(tag, cx + 15, dockY + 141);
                cx += tw + 11;
            }
        } else {
            // Act 2: Authentic Interactive Ritual Button + Animated Finger Tap!
            String stepTag, btnLabel, doneLabel;
            float tapTime;
            int iconType; // 0 = bell/diya, 1 = flower/aarti, 2 = shankh
            if (t < 5.60f) {
                stepTag = "पवित्र मंदिर ऐप  •  टच करें और लाइव पूजा करें";
                btnLabel = "घंटी बजाएँ व पंचमुखी दीप जलाएँ";
                doneLabel = "घंटी व पंचमुखी दीप प्रज्वलित";
                tapTime = 3.60f;
                iconType = 0;
            } else if (t < 8.20f) {
                stepTag = "पवित्र मंदिर ऐप  •  ताज़े पुष्प व दिव्य आरती";
                btnLabel = spec.beat2BButton();
                doneLabel = spec.ritualMode().equals("abhishek") ? "शिव अभिषेक व आरती जारी..." : "पुष्पांजलि व स्वर्ण आरती जारी...";
                tapTime = 6.05f;
                iconType = 1;
            } else {
                stepTag = "पवित्र मंदिर ऐप  •  ४३२ Hz आध्यात्मिक शंखनाद";
                btnLabel = "४३२ Hz स्वर्ण शंखनाद बजाएँ";
                doneLabel = "४३२ Hz शंखनाद गूंज रहा है...";
                tapTime = 8.60f;
                iconType = 2;
            }

            boolean tapped = t >= tapTime;
            float sinceTap = t - tapTime;

            // Header row inside glass dock
            g.setFont(new Font(FONT_DEVA, Font.BOLD, 22));
            g.setColor(new Color(0x88, 0x54, 0x16));
            g.drawString(stepTag, dockX + 28, dockY + 42);

            // Primary tactile button (min 84px tall!)
            int bx = dockX + 26, by = dockY + 62, bw = dockW - 52, bh = 90;
            // Slight press bounce right at tapTime
            float pressScale = (sinceTap >= -0.06f && sinceTap <= 0.14f)
                ? 1f - 0.035f * (float) Math.sin(clamp01((sinceTap + 0.06f) / 0.20f) * Math.PI)
                : 1f;

            AffineTransform oldTx = g.getTransform();
            g.translate(bx + bw / 2.0, by + bh / 2.0);
            g.scale(pressScale, pressScale);
            g.translate(-(bx + bw / 2.0), -(by + bh / 2.0));

            RoundRectangle2D.Float btn = new RoundRectangle2D.Float(bx, by, bw, bh, 22f, 22f);
            if (tapped) {
                g.setPaint(new GradientPaint(bx, by, new Color(0x2F, 0x1E, 0x12), bx + bw, by, new Color(0x4A, 0x2F, 0x16)));
            } else {
                g.setPaint(new GradientPaint(bx, by, new Color(0x26, 0x1C, 0x16), bx + bw, by, new Color(0x36, 0x24, 0x17)));
            }
            g.fill(btn);
            g.setStroke(new BasicStroke(tapped ? 3.0f : 2.0f));
            g.setColor(tapped ? BRIGHT_GOLD : SACRED_GOLD);
            g.draw(btn);

            // Vector icon inside button
            int iconX = bx + 48, iconY = by + bh / 2;
            if (tapped) {
                drawCheckCircleIcon(g, iconX, iconY, 20, BRIGHT_GOLD, RITUAL_INK);
            } else if (iconType == 0) {
                drawDiyaIcon(g, iconX, iconY, 22);
            } else if (iconType == 1) {
                drawFlowerIcon(g, iconX, iconY, 20);
            } else {
                drawShankhWaveIcon(g, iconX, iconY, 20);
            }

            String activeText = tapped ? doneLabel : btnLabel;
            Font bf = fitFont(g, FONT_DEVA, Font.BOLD, 30, 22, activeText, bw - 120);
            g.setFont(bf);
            g.setColor(tapped ? BRIGHT_GOLD : KARPURA_IVORY);
            g.drawString(activeText, bx + 88, by + 56);

            g.setTransform(oldTx);

            // Expanding Golden Tap Ripple right at tapTime (0..0.55s)
            float tapCenterX = bx + bw * 0.78f;
            float tapCenterY = by + bh * 0.52f;
            if (sinceTap >= 0f && sinceTap <= 0.58f) {
                float rp = sinceTap / 0.58f;
                float r1 = 22f + rp * 95f;
                int alpha = Math.round((1f - rp) * 220);
                g.setStroke(new BasicStroke(4.0f * (1f - rp * 0.5f)));
                g.setColor(new Color(255, 224, 130, alpha));
                g.draw(new Ellipse2D.Float(tapCenterX - r1, tapCenterY - r1, r1 * 2, r1 * 2));
            }

            // Animated Touch Pointer entering smoothly before tapTime and lifting softly after
            if (sinceTap >= -0.45f && sinceTap <= 0.55f) {
                float px, py, pAlpha;
                boolean pressed = (sinceTap >= -0.05f && sinceTap <= 0.14f);
                if (sinceTap < 0f) {
                    float move = easeOutCubic(clamp01((sinceTap + 0.45f) / 0.42f));
                    px = tapCenterX + (1f - move) * 110f;
                    py = tapCenterY + (1f - move) * 130f;
                    pAlpha = clamp01((sinceTap + 0.45f) / 0.15f);
                } else {
                    float lift = easeOutCubic(clamp01((sinceTap - 0.14f) / 0.41f));
                    px = tapCenterX + lift * 45f;
                    py = tapCenterY + lift * 75f;
                    pAlpha = 1f - clamp01((sinceTap - 0.25f) / 0.30f);
                }
                drawTouchPointer(g, px, py, pressed, pAlpha);
            }
        }
    }

    // =========================================================================
    // BEAT 2D (10.4s - 12.8s) — Real Android App Proof Showcase (2 Phone Frames)
    // =========================================================================
    private static void renderAppProofShowcase(Graphics2D g, Week2Spec spec, float lt) throws IOException {
        // Luxury Garbhagriha radial sanctum canvas
        g.setPaint(new GradientPaint(0, 0, OBSIDIAN_UMBER, 0, H, new Color(0x1E, 0x12, 0x0A)));
        g.fillRect(0, 0, W, H);

        RadialGradientPaint centerAura = new RadialGradientPaint(
            new Point2D.Float(W / 2f, 890f), 620f,
            new float[]{0f, 0.55f, 1f},
            new Color[]{new Color(216, 175, 82, 92), new Color(216, 108, 22, 34), new Color(13, 11, 10, 0)}
        );
        g.setPaint(centerAura);
        g.fillRect(0, 0, W, H);

        // Top Header (Safe zone y = 160..350)
        float headEase = easeOutCubic(clamp01(lt / 0.38f));
        int hdy = Math.round((1f - headEase) * 24f);
        drawGoldPillBadge(g, W / 2, 162 + hdy, "पवित्र मंदिर ऐप में और भी बहुत कुछ", 23);

        Font titleF = new Font(FONT_DEVA, Font.BOLD, 50);
        g.setFont(titleF);
        drawShadowCentered(g, "९ देवी-देवता • ८ मंदिर • आरती व भजन", W / 2, 272 + hdy, KARPURA_IVORY);

        g.setFont(new Font(FONT_DEVA, Font.BOLD, 27));
        drawShadowCentered(g, "सब कुछ एक ही ऐप में — १००% निशुल्क और विज्ञापन-मुक्त", W / 2, 326 + hdy, BRIGHT_GOLD);

        // Two Real In-App Android Phone Mockups (cropped below Play Store banner y=256..2280!)
        BufferedImage shotCustom = loadCroppedAppScreen("screenshots/05_mandir_sajaye_customizer.png");
        BufferedImage shotMusic = loadCroppedAppScreen("screenshots/06_bhajan_aarti_player.png");

        float leftIn = easeOutCubic(clamp01((lt - 0.08f) / 0.55f));
        float rightIn = easeOutCubic(clamp01((lt - 0.25f) / 0.55f));
        float floatWave = (float) Math.sin(lt * 2.6) * 7f;

        // Left Phone: Mandir Sajaye (8/9 Deities & Shrines Customizer)
        int pw = 420, ph = 795;
        int lx = Math.round(78 - (1f - leftIn) * 140);
        int ly = Math.round(418 + (1f - leftIn) * 60 + floatWave);
        drawPhoneMockup(g, shotCustom, lx, ly, pw, ph, -3.2f, leftIn);

        // Right Phone: Bhajan, Aarti & Hanuman Chalisa Player (shifted left enough to stay clear of FB right rail!)
        int rx = Math.round(496 + (1f - rightIn) * 140);
        int ry = Math.round(466 + (1f - rightIn) * 60 - floatWave);
        drawPhoneMockup(g, shotMusic, rx, ry, pw, ph, 3.0f, rightIn);

        // Feature Callout Badges (y = 1320..1560, safe left zone x = 56..924)
        float chipIn = easeOutCubic(clamp01((lt - 0.48f) / 0.45f));
        Composite oldComp = g.getComposite();
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, chipIn));

        int boxX = 60, boxW = 880, boxY = 1338, boxH = 232;
        RoundRectangle2D.Float trustCard = new RoundRectangle2D.Float(boxX, boxY, boxW, boxH, 28f, 28f);
        g.setPaint(new GradientPaint(boxX, boxY, new Color(34, 21, 14, 236), boxX, boxY + boxH, new Color(20, 13, 9, 244)));
        g.fill(trustCard);
        g.setStroke(new BasicStroke(2.2f));
        g.setColor(SACRED_GOLD);
        g.draw(trustCard);

        // 3 high-impact icons + copy columns inside trustCard
        String[][] pillars = {
            {"०% विज्ञापन", "Zero Ads Forever"},
            {"९ देवी-देवता", "8 Sacred Shrines"},
            {"माता-पिता अनुकूल", "बड़े स्पष्ट हिंदी बटन"}
        };
        int colW = boxW / 3;
        for (int i = 0; i < 3; i++) {
            int cx = boxX + i * colW + colW / 2;
            int iy = boxY + 52;
            if (i == 0) drawNoAdsIcon(g, cx, iy, 25);
            else if (i == 1) drawDiyaIcon(g, cx, iy, 25);
            else drawCheckCircleIcon(g, cx, iy, 23, BRIGHT_GOLD, RITUAL_INK);

            g.setFont(new Font(FONT_DEVA, Font.BOLD, 28));
            g.setColor(KARPURA_IVORY);
            drawCentered(g, pillars[i][0], cx, boxY + 116);

            g.setFont(new Font(FONT_DEVA, Font.PLAIN, 21));
            g.setColor(BRIGHT_GOLD);
            drawCentered(g, pillars[i][1], cx, boxY + 150);

            if (i < 2) {
                g.setColor(new Color(216, 175, 82, 75));
                g.drawLine(boxX + (i + 1) * colW, boxY + 26, boxX + (i + 1) * colW, boxY + 162);
            }
        }

        // Clean horizontal gold hairline above bottom teaser
        g.setColor(new Color(216, 175, 82, 75));
        g.drawLine(boxX + 34, boxY + 174, boxX + boxW - 34, boxY + 174);

        // Bottom teaser line leading right into Act 3 Download Ad
        g.setFont(new Font(FONT_DEVA, Font.BOLD, 25));
        g.setColor(new Color(0xFF, 0xEA, 0xB8));
        drawCentered(g, "कैसे डाउनलोड करें? आगे देखें  >>>", boxX + boxW / 2, boxY + 210);

        g.setComposite(oldComp);
    }

    // =========================================================================
    // ACT 3 (12.8s - 18.0s) — DEDICATED GOOGLE PLAY DOWNLOAD AD FINALE
    // =========================================================================
    private static void renderDownloadAdFinale(Graphics2D g, Week2Spec spec, float lt) throws IOException {
        // 1. Luxury Obsidian & Golden Temple Aura Backdrop
        g.setPaint(new GradientPaint(0, 0, new Color(0x0B, 0x08, 0x07), 0, H, new Color(0x1F, 0x13, 0x0B)));
        g.fillRect(0, 0, W, H);

        float auraPulse = 0.90f + 0.10f * (float) Math.sin(lt * 3.5);
        RadialGradientPaint topHalo = new RadialGradientPaint(
            new Point2D.Float(W / 2f, 360f), 420f * auraPulse,
            new float[]{0f, 0.55f, 1f},
            new Color[]{new Color(255, 198, 78, 125), new Color(216, 128, 30, 48), new Color(13, 11, 10, 0)}
        );
        g.setPaint(topHalo);
        g.fillRect(0, 0, W, 860);

        // Subtle rising sacred golden embers in background
        for (int e = 0; e < 18; e++) {
            float ey = 1750f - (((lt * (95f + (e % 5) * 28f)) + e * 113f) % 1650f);
            float ex = 70f + ((e * 179f) % 940f) + (float) Math.sin(lt * 2.2 + e) * 18f;
            float er = 2.5f + (e % 3) * 1.6f;
            g.setColor(new Color(255, 224, 130, 85 + (e % 4) * 24));
            g.fill(new Ellipse2D.Float(ex, ey, er * 2, er * 2));
        }

        // 2. Top Attention Badge (y = 158)
        drawGoldPillBadge(g, W / 2, 156, "अभी निशुल्क डाउनलोड करें  •  100% FREE ON ANDROID", 22);

        // 3. Hero App Icon + Brand Lockup (y = 228..560, scales in cleanly 0.0 -> 0.45s)
        float heroScale = 0.78f + 0.22f * easeOutBack(clamp01(lt / 0.48f));
        BufferedImage appIcon = loadPlayAsset("icon_512x512.png");
        int iconSize = Math.round(182 * heroScale);
        int iconX = (W - iconSize) / 2;
        int iconY = 232 + (182 - iconSize) / 2;

        // Golden glow ring behind icon
        g.setStroke(new BasicStroke(4f));
        g.setColor(new Color(255, 220, 120, 170));
        g.draw(new RoundRectangle2D.Float(iconX - 6, iconY - 6, iconSize + 12, iconSize + 12, 42f, 42f));
        drawRoundedImage(g, appIcon, iconX, iconY, iconSize, iconSize, 38f);

        g.setFont(new Font(FONT_DEVA, Font.BOLD, 56));
        drawShadowCentered(g, "पवित्र मंदिर", W / 2, 482, KARPURA_IVORY);

        g.setFont(new Font(FONT_LATIN, Font.BOLD, 31));
        drawShadowCentered(g, "Pavitra Mandir: Puja & Aarti", W / 2, 526, BRIGHT_GOLD);

        // 4. SIMULATED GOOGLE PLAY STORE SEARCH & INSTALL CARD (Safe left zone x = 60..940, y = 568..1194)
        float cardIn = easeOutCubic(clamp01((lt - 0.20f) / 0.45f));
        int cardX = 60, cardW = 880, cardY = Math.round(568 + (1f - cardIn) * 44), cardH = 626;

        Composite oldComp = g.getComposite();
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, cardIn));

        // Drop shadow behind Play card
        g.setColor(new Color(0, 0, 0, 130));
        g.fill(new RoundRectangle2D.Float(cardX + 8, cardY + 14, cardW, cardH, 36f, 36f));

        // Crisp Sandalwood-White Play Store Surface
        RoundRectangle2D.Float playCard = new RoundRectangle2D.Float(cardX, cardY, cardW, cardH, 34f, 34f);
        g.setColor(new Color(0xFF, 0xFE, 0xFB));
        g.fill(playCard);
        g.setStroke(new BasicStroke(3.0f));
        g.setColor(SACRED_GOLD);
        g.draw(playCard);

        // Header strip inside Play card: Google Play logo + label
        drawPlayStoreTriangle(g, cardX + 46, cardY + 46, 30);
        g.setFont(new Font(FONT_LATIN, Font.BOLD, 28));
        g.setColor(new Color(0x3C, 0x40, 0x43));
        g.drawString("Google Play", cardX + 86, cardY + 56);

        g.setFont(new Font(FONT_DEVA, Font.BOLD, 22));
        g.setColor(PLAY_GREEN);
        g.drawString("100% Free  •  0% Ads", cardX + cardW - 255, cardY + 54);

        // Animated Play Store Search Bar (typing "Pavitra Mandir" from lt = 0.50s to 1.65s!)
        int sbX = cardX + 30, sbY = cardY + 86, sbW = cardW - 60, sbH = 82;
        RoundRectangle2D.Float searchBar = new RoundRectangle2D.Float(sbX, sbY, sbW, sbH, 41f, 41f);
        g.setColor(new Color(0xF1, 0xF3, 0xF4));
        g.fill(searchBar);
        g.setStroke(new BasicStroke(2.2f));
        g.setColor(lt >= 0.45f && lt <= 1.95f ? PLAY_GREEN : new Color(0xDA, 0xDC, 0xE0));
        g.draw(searchBar);

        drawSearchIcon(g, sbX + 42, sbY + 41, 14, new Color(0x5F, 0x63, 0x68));

        String fullQuery = "Pavitra Mandir";
        int typedChars;
        if (lt < 0.50f) {
            typedChars = 0;
        } else {
            typedChars = Math.min(fullQuery.length(), 1 + (int) ((lt - 0.50f) / 0.082f));
        }
        String visibleQuery = fullQuery.substring(0, typedChars);
        g.setFont(new Font(FONT_LATIN, Font.BOLD, 32));
        if (typedChars == 0) {
            g.setColor(new Color(0x80, 0x86, 0x8B));
            g.drawString("Search apps & games...", sbX + 80, sbY + 52);
        } else {
            g.setColor(new Color(0x1F, 0x1F, 0x1F));
            g.drawString(visibleQuery, sbX + 80, sbY + 52);
            // Blinking cursor during/just after typing
            if (lt < 2.2f && ((int) (lt * 4.5f) % 2 == 0)) {
                int curX = sbX + 82 + g.getFontMetrics().stringWidth(visibleQuery);
                g.setColor(PLAY_GREEN);
                g.fillRect(curX, sbY + 20, 3, 42);
            }
        }

        // Play Store Listing Result Row (pops in crisply as typing completes at lt = 1.65s!)
        float resIn = easeOutCubic(clamp01((lt - 1.55f) / 0.42f));
        if (resIn > 0.01f) {
            Composite prevC = g.getComposite();
            g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, cardIn * resIn));

            int ry = Math.round(cardY + 204 + (1f - resIn) * 26);
            // Divider line
            g.setColor(new Color(0xE8, 0xEA, 0xED));
            g.drawLine(cardX + 32, ry - 14, cardX + cardW - 32, ry - 14);

            // Listing Icon
            drawRoundedImage(g, appIcon, cardX + 34, ry + 8, 128, 128, 28f);

            int infoX = cardX + 186;
            g.setFont(new Font(FONT_LATIN, Font.BOLD, 33));
            g.setColor(new Color(0x1F, 0x1F, 0x1F));
            g.drawString("Pavitra Mandir: Puja & Aarti", infoX, ry + 44);

            g.setFont(new Font(FONT_DEVA, Font.BOLD, 24));
            g.setColor(PLAY_GREEN);
            g.drawString("पवित्र मंदिर  •  100% Ad-Free", infoX, ry + 82);

            // Clean metadata pills (Free • No Ads • 9 Deities • Offline Bhajan)
            g.setFont(new Font(FONT_LATIN, Font.BOLD, 21));
            g.setColor(new Color(0x5F, 0x63, 0x68));
            g.drawString("FREE   •   0% Ads   •   9 Deities & Bhajans", infoX, ry + 118);

            // 3 Trust Feature Checks — evenly centered across Play card width
            int chkY = ry + 162;
            String[] checks = {"निशुल्क (Free)", "०% विज्ञापन", "८-चरणीय पूजा"};
            g.setFont(new Font(FONT_DEVA, Font.BOLD, 23));
            int gap = 18;
            int totalW = 0;
            int[] cws = new int[checks.length];
            for (int ci = 0; ci < checks.length; ci++) {
                cws[ci] = g.getFontMetrics().stringWidth(checks[ci]) + 68;
                totalW += cws[ci];
            }
            totalW += gap * (checks.length - 1);
            int cx = cardX + (cardW - totalW) / 2;
            for (int ci = 0; ci < checks.length; ci++) {
                int cw = cws[ci];
                RoundRectangle2D.Float pill = new RoundRectangle2D.Float(cx, chkY, cw, 48, 24f, 24f);
                g.setColor(new Color(0xF6, 0xF0, 0xE2));
                g.fill(pill);
                drawCheckCircleIcon(g, cx + 23, chkY + 24, 12, PLAY_GREEN, Color.WHITE);
                g.setColor(RITUAL_INK);
                g.drawString(checks[ci], cx + 46, chkY + 32);
                cx += cw + gap;
            }

            // Full-Width Iconic Google Play Green INSTALL Button!
            float installTapTime = 2.75f; // global t = 15.55s!
            boolean installedTapped = lt >= installTapTime;
            float sinceTap = lt - installTapTime;

            int ibX = cardX + 34, ibY = ry + 232, ibW = cardW - 68, ibH = 104;
            float pulseScale = installedTapped
                ? (sinceTap < 0.22f ? 1f - 0.04f * (float) Math.sin(clamp01(sinceTap / 0.22f) * Math.PI) : 1f)
                : (1f + 0.018f * (float) Math.sin(lt * 6.5));

            AffineTransform oldTx = g.getTransform();
            g.translate(ibX + ibW / 2.0, ibY + ibH / 2.0);
            g.scale(pulseScale, pulseScale);
            g.translate(-(ibX + ibW / 2.0), -(ibY + ibH / 2.0));

            RoundRectangle2D.Float installBtn = new RoundRectangle2D.Float(ibX, ibY, ibW, ibH, 52f, 52f);
            g.setPaint(new GradientPaint(
                ibX, ibY, installedTapped ? PLAY_GREEN_ACTIVE : PLAY_GREEN,
                ibX + ibW, ibY + ibH, installedTapped ? new Color(0x01, 0x7A, 0x55) : new Color(0x01, 0x6B, 0x4B)
            ));
            g.fill(installBtn);
            if (installedTapped) {
                g.setStroke(new BasicStroke(4.0f));
                g.setColor(BRIGHT_GOLD);
                g.draw(installBtn);
            }

            // Button text
            String btnText = installedTapped
                ? "✓  अभी डाउनलोड करें  •  Install Now"
                : "Install  •  निशुल्क डाउनलोड करें";
            g.setFont(new Font(FONT_DEVA, Font.BOLD, 34));
            g.setColor(Color.WHITE);
            drawCentered(g, btnText, ibX + ibW / 2, ibY + 64);

            g.setTransform(oldTx);

            // Expanding golden tap ripple on Install button (lt = 2.75..3.45s)
            float tapX = ibX + ibW * 0.72f;
            float tapY = ibY + ibH * 0.52f;
            if (sinceTap >= 0f && sinceTap <= 0.70f) {
                float rp = sinceTap / 0.70f;
                float rr = 24f + rp * 115f;
                g.setStroke(new BasicStroke(4.5f * (1f - rp * 0.5f)));
                g.setColor(new Color(255, 224, 130, Math.round((1f - rp) * 235)));
                g.draw(new Ellipse2D.Float(tapX - rr, tapY - rr, rr * 2, rr * 2));
            }

            // Touch pointer gliding to tap green Install button (lt = 2.25..3.55s)
            if (sinceTap >= -0.50f && sinceTap <= 0.80f) {
                float px, py, pAlpha;
                boolean pressed = (sinceTap >= -0.05f && sinceTap <= 0.16f);
                if (sinceTap < 0f) {
                    float m = easeOutCubic(clamp01((sinceTap + 0.50f) / 0.46f));
                    px = tapX + (1f - m) * 120f;
                    py = tapY + (1f - m) * 140f;
                    pAlpha = clamp01((sinceTap + 0.50f) / 0.15f);
                } else {
                    float lift = easeOutCubic(clamp01((sinceTap - 0.16f) / 0.50f));
                    px = tapX + lift * 50f;
                    py = tapY + lift * 85f;
                    pAlpha = 1f - clamp01((sinceTap - 0.35f) / 0.40f);
                }
                drawTouchPointer(g, px, py, pressed, pAlpha);
            }

            g.setComposite(prevC);
        }

        g.setComposite(oldComp);

        // 5. DUAL-PATH CONVERSION FOOTER (y = 1236..1574, safe left zone x = 58..924 — well above FB caption!)
        float footIn = easeOutCubic(clamp01((lt - 0.65f) / 0.45f));
        Composite fc = g.getComposite();
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, footIn));

        int fy = 1236, fh = 244;
        RoundRectangle2D.Float footCard = new RoundRectangle2D.Float(cardX, fy, cardW, fh, 28f, 28f);
        g.setPaint(new GradientPaint(cardX, fy, new Color(36, 22, 14, 240), cardX, fy + fh, new Color(22, 13, 9, 248)));
        g.fill(footCard);
        g.setStroke(new BasicStroke(2.4f));
        g.setColor(SACRED_GOLD);
        g.draw(footCard);

        g.setFont(new Font(FONT_DEVA, Font.BOLD, 30));
        g.setColor(BRIGHT_GOLD);
        drawCentered(g, "Play Store पर सर्च करें:  \"Pavitra Mandir\"", cardX + cardW / 2, fy + 58);

        g.setFont(new Font(FONT_DEVA, Font.BOLD, 25));
        g.setColor(KARPURA_IVORY);
        drawCentered(g, "या नीचे Install बटन / Pinned Comment लिंक दबाएँ", cardX + cardW / 2, fy + 104);

        // Devotional Comment Prompt (boosts comments so Facebook pushes Reel past 200 views!)
        RoundRectangle2D.Float mantraPill = new RoundRectangle2D.Float(cardX + 86, fy + 130, cardW - 172, 54, 27f, 27f);
        g.setColor(new Color(216, 175, 82, 42));
        g.fill(mantraPill);
        g.setStroke(new BasicStroke(1.6f));
        g.setColor(SACRED_GOLD);
        g.draw(mantraPill);
        g.setFont(new Font(FONT_DEVA, Font.BOLD, 26));
        g.setColor(new Color(0xFF, 0xF0, 0xC2));
        drawCentered(g, "कमेंट में श्रद्धा से लिखें — \"" + spec.commentMantra() + "\"", cardX + cardW / 2, fy + 166);

        // Animated bouncing downward chevron arrow pointing cleanly to FB Link / Install CTA
        float bounce = (float) Math.abs(Math.sin(lt * 5.0)) * 12f;
        drawDownChevron(g, cardX + cardW / 2, Math.round(fy + 206 + bounce), 18, BRIGHT_GOLD);

        g.setComposite(fc);
    }

    // =========================================================================
    // Custom Vector Icons & UI Helpers (Zero broken Unicode emojis!)
    // =========================================================================
    private static void drawGoldPillBadge(Graphics2D g, int centerX, int topY, String text, int fontSize) {
        Font f = fitFont(g, FONT_DEVA, Font.BOLD, fontSize, 17, text, W - 120);
        g.setFont(f);
        int pw = g.getFontMetrics().stringWidth(text) + 64;
        int ph = 48;
        int px = centerX - pw / 2;
        RoundRectangle2D.Float pill = new RoundRectangle2D.Float(px, topY, pw, ph, ph, ph);
        g.setColor(new Color(22, 14, 9, 228));
        g.fill(pill);
        g.setStroke(new BasicStroke(2.0f));
        g.setColor(SACRED_GOLD);
        g.draw(pill);

        // Glowing saffron dot on left
        g.setColor(HONEY_SAFFRON);
        g.fill(new Ellipse2D.Float(px + 18, topY + ph / 2f - 5, 10, 10));

        g.setColor(new Color(0xFF, 0xEC, 0xB3));
        g.drawString(text, px + 38, topY + 32);
    }

    private static void drawPhoneMockup(Graphics2D g, BufferedImage screen, int x, int y, int w, int h, float rotDeg, float alpha) {
        if (alpha <= 0.01f) return;
        AffineTransform oldTx = g.getTransform();
        Composite oldComp = g.getComposite();
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, clamp01(alpha)));
        g.rotate(Math.toRadians(rotDeg), x + w / 2.0, y + h / 2.0);

        // Drop shadow
        g.setColor(new Color(0, 0, 0, 155));
        g.fill(new RoundRectangle2D.Float(x + 12, y + 18, w, h, 46f, 46f));

        // Titanium-gold outer bezel
        RoundRectangle2D.Float bezel = new RoundRectangle2D.Float(x, y, w, h, 44f, 44f);
        g.setColor(new Color(0x19, 0x15, 0x13));
        g.fill(bezel);
        g.setStroke(new BasicStroke(3.2f));
        g.setColor(SACRED_GOLD);
        g.draw(bezel);

        // Inner clipped real app screen
        int pad = 11;
        Shape innerClip = new RoundRectangle2D.Float(x + pad, y + pad, w - pad * 2, h - pad * 2, 34f, 34f);
        Shape prevClip = g.getClip();
        g.setClip(innerClip);
        g.drawImage(screen, x + pad, y + pad, w - pad * 2, h - pad * 2, null);
        // Subtle top camera punch-hole
        g.setColor(new Color(14, 12, 11));
        g.fill(new Ellipse2D.Float(x + w / 2f - 8, y + pad + 10, 16, 16));
        g.setClip(prevClip);

        g.setTransform(oldTx);
        g.setComposite(oldComp);
    }

    private static void drawTouchPointer(Graphics2D g, float x, float y, boolean pressed, float alpha) {
        if (alpha <= 0.01f) return;
        Composite oldComp = g.getComposite();
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, clamp01(alpha)));

        float r = pressed ? 24f : 30f;
        // Soft luminous golden outer halo
        g.setPaint(new RadialGradientPaint(
            new Point2D.Float(x, y), r * 1.55f,
            new float[]{0f, 0.6f, 1f},
            new Color[]{new Color(255, 224, 130, 170), new Color(255, 180, 60, 75), new Color(255, 180, 60, 0)}
        ));
        g.fill(new Ellipse2D.Float(x - r * 1.55f, y - r * 1.55f, r * 3.1f, r * 3.1f));

        // Sleek frosted ivory touch-dot (modern iOS/Android promo pointer style!)
        g.setColor(pressed ? BRIGHT_GOLD : new Color(255, 253, 248, 240));
        g.fill(new Ellipse2D.Float(x - r, y - r, r * 2, r * 2));
        g.setStroke(new BasicStroke(3.2f));
        g.setColor(RITUAL_INK);
        g.draw(new Ellipse2D.Float(x - r, y - r, r * 2, r * 2));

        // Inner crisp dot
        g.setColor(pressed ? TERRACOTTA_SAFFRON : RITUAL_GOLD);
        g.fill(new Ellipse2D.Float(x - 7, y - 7, 14, 14));

        g.setComposite(oldComp);
    }

    private static void drawDiyaIcon(Graphics2D g, int cx, int cy, int r) {
        // Flame
        Path2D.Float fl = new Path2D.Float();
        fl.moveTo(cx, cy - r * 0.95f);
        fl.curveTo(cx + r * 0.45f, cy - r * 0.25f, cx + r * 0.35f, cy + r * 0.12f, cx, cy + r * 0.16f);
        fl.curveTo(cx - r * 0.35f, cy + r * 0.12f, cx - r * 0.45f, cy - r * 0.25f, cx, cy - r * 0.95f);
        g.setColor(HONEY_SAFFRON);
        g.fill(fl);
        g.setColor(KARPURA_IVORY);
        g.fill(new Ellipse2D.Float(cx - r * 0.14f, cy - r * 0.40f, r * 0.28f, r * 0.40f));

        // Brass bowl
        Path2D.Float bowl = new Path2D.Float();
        bowl.moveTo(cx - r * 0.85f, cy + r * 0.15f);
        bowl.quadTo(cx, cy + r * 1.05f, cx + r * 0.85f, cy + r * 0.15f);
        bowl.closePath();
        g.setColor(SACRED_GOLD);
        g.fill(bowl);
    }

    private static void drawFlowerIcon(Graphics2D g, int cx, int cy, int r) {
        for (int i = 0; i < 6; i++) {
            double ang = i * Math.PI / 3.0;
            float px = cx + (float) Math.cos(ang) * r * 0.55f;
            float py = cy + (float) Math.sin(ang) * r * 0.55f;
            g.setColor(i % 2 == 0 ? HONEY_SAFFRON : BRIGHT_GOLD);
            g.fill(new Ellipse2D.Float(px - r * 0.36f, py - r * 0.36f, r * 0.72f, r * 0.72f));
        }
        g.setColor(TERRACOTTA_SAFFRON);
        g.fill(new Ellipse2D.Float(cx - r * 0.26f, cy - r * 0.26f, r * 0.52f, r * 0.52f));
    }

    private static void drawShankhWaveIcon(Graphics2D g, int cx, int cy, int r) {
        g.setColor(BRIGHT_GOLD);
        g.fill(new Ellipse2D.Float(cx - 5, cy - 5, 10, 10));
        g.setStroke(new BasicStroke(2.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(SACRED_GOLD);
        g.draw(new Ellipse2D.Float(cx - r * 0.55f, cy - r * 0.55f, r * 1.1f, r * 1.1f));
        g.setColor(new Color(255, 224, 130, 165));
        g.draw(new Ellipse2D.Float(cx - r, cy - r, r * 2f, r * 2f));
    }

    private static void drawNoAdsIcon(Graphics2D g, int cx, int cy, int r) {
        g.setColor(new Color(0xA8, 0x24, 0x24, 55));
        g.fill(new Ellipse2D.Float(cx - r, cy - r, r * 2f, r * 2f));
        g.setFont(new Font(FONT_LATIN, Font.BOLD, Math.round(r * 0.75f)));
        g.setColor(KARPURA_IVORY);
        drawCentered(g, "AD", cx, cy + Math.round(r * 0.28f));
        g.setStroke(new BasicStroke(3.8f));
        g.setColor(new Color(0xE0, 0x48, 0x3E));
        g.draw(new Ellipse2D.Float(cx - r, cy - r, r * 2f, r * 2f));
        float d = r * 0.70f;
        g.draw(new Line2D.Float(cx - d, cy - d, cx + d, cy + d));
    }

    private static void drawCheckCircleIcon(Graphics2D g, int cx, int cy, int r, Color bg, Color tickColor) {
        g.setColor(bg);
        g.fill(new Ellipse2D.Float(cx - r, cy - r, r * 2f, r * 2f));
        g.setStroke(new BasicStroke(Math.max(2.4f, r * 0.20f), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(tickColor);
        Path2D.Float tick = new Path2D.Float();
        tick.moveTo(cx - r * 0.44f, cy + r * 0.02f);
        tick.lineTo(cx - r * 0.12f, cy + r * 0.36f);
        tick.lineTo(cx + r * 0.48f, cy - r * 0.34f);
        g.draw(tick);
    }

    private static void drawPlayStoreTriangle(Graphics2D g, int cx, int cy, int s) {
        // 4-color Google Play triangle emblem
        float x0 = cx - s * 0.45f, y0 = cy - s * 0.52f;
        float x1 = cx + s * 0.55f, y1 = cy;
        float x2 = cx - s * 0.45f, y2 = cy + s * 0.52f;
        float mx = cx + s * 0.08f, my = cy;

        Path2D.Float blue = new Path2D.Float();
        blue.moveTo(x0, y0); blue.lineTo(mx, my); blue.lineTo(x2, y2); blue.closePath();
        g.setColor(new Color(0x42, 0x85, 0xF4)); g.fill(blue);

        Path2D.Float green = new Path2D.Float();
        green.moveTo(x0, y0); green.lineTo(x1, y1); green.lineTo(mx, my); green.closePath();
        g.setColor(new Color(0x34, 0xA8, 0x53)); g.fill(green);

        Path2D.Float red = new Path2D.Float();
        red.moveTo(x2, y2); red.lineTo(mx, my); red.lineTo(x1, y1); red.closePath();
        g.setColor(new Color(0xEA, 0x43, 0x35)); g.fill(red);

        Path2D.Float yellow = new Path2D.Float();
        yellow.moveTo(mx, my); yellow.lineTo(x1, y1); yellow.lineTo(mx + (x1 - mx) * 0.35f, cy - s * 0.18f); yellow.closePath();
        g.setColor(new Color(0xFB, 0xBC, 0x04)); g.fill(yellow);
    }

    private static void drawSearchIcon(Graphics2D g, int cx, int cy, int r, Color c) {
        g.setStroke(new BasicStroke(3.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(c);
        g.draw(new Ellipse2D.Float(cx - r, cy - r, r * 1.85f, r * 1.85f));
        g.draw(new Line2D.Float(cx + r * 0.62f, cy + r * 0.62f, cx + r * 1.35f, cy + r * 1.35f));
    }

    private static void drawDownChevron(Graphics2D g, int cx, int cy, int size, Color c) {
        g.setStroke(new BasicStroke(4.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(c);
        Path2D.Float p = new Path2D.Float();
        p.moveTo(cx - size, cy - size * 0.45f);
        p.lineTo(cx, cy + size * 0.45f);
        p.lineTo(cx + size, cy - size * 0.45f);
        g.draw(p);
    }

    private static void drawAnimatedDiyaFlame(Graphics2D g, float cx, float cy, float radius, float t, float phase) {
        float wx = (float) (Math.sin(t * 11.3 + phase) * 2.4 + Math.cos(t * 17.1 + phase) * 0.9);
        float sh = 1.0f + 0.075f * (float) Math.sin(t * 14.5 + phase * 1.3);
        float fx = cx + wx;
        float hr = radius * 2.5f * sh;
        g.setPaint(new RadialGradientPaint(
            new Point2D.Float(fx, cy), hr,
            new float[]{0f, 0.35f, 0.70f, 1f},
            new Color[]{
                new Color(0xFF, 0xFD, 0xF8, 245),
                new Color(0xFF, 0xC1, 0x07, 212),
                new Color(0xFF, 0x6D, 0x00, 118),
                new Color(0xFF, 0x9E, 0x2C, 0)
            }
        ));
        g.fill(new Ellipse2D.Float(fx - hr, cy - hr, hr * 2f, hr * 2f));

        Path2D.Float flame = new Path2D.Float();
        float fw = radius * 0.52f, fh = radius * 1.18f * sh;
        flame.moveTo(fx + wx * 0.4f, cy - fh);
        flame.curveTo(fx + fw, cy - fh * 0.2f, fx + fw * 0.9f, cy + fh * 0.55f, cx, cy + fh * 0.65f);
        flame.curveTo(fx - fw * 0.9f, cy + fh * 0.55f, fx - fw, cy - fh * 0.2f, fx + wx * 0.4f, cy - fh);
        flame.closePath();
        g.setColor(new Color(0xFF, 0xDF, 0x70));
        g.fill(flame);
        g.setColor(KARPURA_IVORY);
        g.fill(new Ellipse2D.Float(cx - fw * 0.35f, cy - fh * 0.25f, fw * 0.70f, fh * 0.65f));
    }

    private static void drawAnimatedIncenseSmoke(Graphics2D g, float x, float y, float u, float t) {
        g.setStroke(new BasicStroke(Math.max(2.2f, u * 0.0032f), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        for (int i = 0; i < 2; i++) {
            float sway = (float) Math.sin(t * 2.2 + i * 1.8) * u * 0.012f;
            float dx = (i == 0 ? -1 : 1) * u * 0.007f;
            Path2D.Float wisp = new Path2D.Float();
            wisp.moveTo(x + dx, y);
            wisp.curveTo(
                x + dx - u * 0.016f + sway, y - u * 0.050f,
                x + dx + u * 0.020f - sway, y - u * 0.105f,
                x + dx - u * 0.005f + sway * 1.3f, y - u * 0.165f
            );
            g.setColor(new Color(238, 230, 220, 82 - i * 22));
            g.draw(wisp);
        }
    }

    private static void drawRoundedImage(Graphics2D g, BufferedImage img, int x, int y, int w, int h, float arc) {
        Shape clip = new RoundRectangle2D.Float(x, y, w, h, arc, arc);
        Shape prev = g.getClip();
        g.setClip(clip);
        g.drawImage(img, x, y, w, h, null);
        g.setClip(prev);
    }

    private static void drawShadowCentered(Graphics2D g, String text, int cx, int baselineY, Color fg) {
        g.setColor(new Color(0, 0, 0, 215));
        drawCentered(g, text, cx, baselineY + 4);
        g.setColor(fg);
        drawCentered(g, text, cx, baselineY);
    }

    private static void drawCentered(Graphics2D g, String text, int cx, int baselineY) {
        int sw = g.getFontMetrics().stringWidth(text);
        g.drawString(text, cx - sw / 2, baselineY);
    }

    private static Font fitFont(Graphics2D g, String family, int style, int maxSize, int minSize, String text, int maxWidth) {
        int sz = maxSize;
        Font f = new Font(family, style, sz);
        g.setFont(f);
        while (g.getFontMetrics().stringWidth(text) > maxWidth && sz > minSize) {
            sz -= 2;
            f = new Font(family, style, sz);
            g.setFont(f);
        }
        return f;
    }

    private static float clamp01(float v) {
        return Math.max(0f, Math.min(1f, v));
    }

    private static float easeOutCubic(float t) {
        float inv = 1f - clamp01(t);
        return 1f - inv * inv * inv;
    }

    private static float easeOutBack(float t) {
        float c1 = 1.70158f;
        float c3 = c1 + 1f;
        float x = clamp01(t) - 1f;
        return 1f + c3 * x * x * x + c1 * x * x;
    }

    private static void configureQuality(Graphics2D g) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
    }

    private static BufferedImage loadShrineAsset(String relPath) throws IOException {
        String key = "shrine:" + relPath;
        if (IMAGE_CACHE.containsKey(key)) return IMAGE_CACHE.get(key);
        File f = new File(SHRINE_DIR, relPath);
        if (!f.exists() && relPath.endsWith(".png")) {
            f = new File(SHRINE_DIR, relPath.substring(0, relPath.length() - 4) + ".webp");
        }
        if (!f.exists()) throw new IOException("Missing shrine asset: " + f.getAbsolutePath());
        BufferedImage img = readRasterImage(f);
        if (relPath.startsWith("idols/")) img = trimAlpha(img);
        IMAGE_CACHE.put(key, img);
        return img;
    }

    private static BufferedImage loadPlayAsset(String relPath) throws IOException {
        String key = "play:" + relPath;
        if (IMAGE_CACHE.containsKey(key)) return IMAGE_CACHE.get(key);
        BufferedImage img = readRasterImage(new File(PLAY_DIR, relPath));
        IMAGE_CACHE.put(key, img);
        return img;
    }

    private static BufferedImage loadCroppedAppScreen(String relPath) throws IOException {
        String key = "cropped:" + relPath;
        if (IMAGE_CACHE.containsKey(key)) return IMAGE_CACHE.get(key);
        BufferedImage full = loadPlayAsset(relPath);
        // Crop cleanly below Play Store marketing header (y=258..2280) so phone mockups show 100% real in-app UI
        BufferedImage sub = full.getSubimage(0, 258, full.getWidth(), full.getHeight() - 258);
        IMAGE_CACHE.put(key, sub);
        return sub;
    }

    private static BufferedImage readRasterImage(File f) throws IOException {
        BufferedImage direct = ImageIO.read(f);
        if (direct != null) return direct;
        File tmpPng = File.createTempFile("w2_webp_", ".png");
        try {
            Process p = new ProcessBuilder("dwebp", "-quiet", f.getAbsolutePath(), "-o", tmpPng.getAbsolutePath())
                .redirectErrorStream(true).start();
            if (p.waitFor() != 0) throw new IOException("dwebp failed for " + f.getAbsolutePath());
            BufferedImage img = ImageIO.read(tmpPng);
            if (img == null) throw new IOException("Unreadable decoded image: " + f.getAbsolutePath());
            return img;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("Interrupted decoding " + f.getAbsolutePath(), e);
        } finally {
            tmpPng.delete();
        }
    }

    private static BufferedImage trimAlpha(BufferedImage src) {
        int w = src.getWidth(), h = src.getHeight();
        int minX = w, minY = h, maxX = -1, maxY = -1;
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                if (((src.getRGB(x, y) >>> 24) & 0xFF) >= 24) {
                    if (x < minX) minX = x;
                    if (x > maxX) maxX = x;
                    if (y < minY) minY = y;
                    if (y > maxY) maxY = y;
                }
            }
        }
        if (maxX < minX || maxY < minY) return src;
        return src.getSubimage(minX, minY, maxX - minX + 1, maxY - minY + 1);
    }

    private static void drawSprite(
        Graphics2D g, BufferedImage bmp, float cxFrac, float cyFrac, float widthFrac,
        float imageWidth, float leftOffset, boolean bottomAligned, float rotDeg, float alpha
    ) {
        float aspect = (float) bmp.getHeight() / Math.max(1f, bmp.getWidth());
        float pw = imageWidth * widthFrac;
        float ph = pw * aspect;
        float px = leftOffset + cxFrac * imageWidth - pw / 2f;
        float py = bottomAligned ? (cyFrac * imageWidth - ph) : (cyFrac * imageWidth - ph / 2f);
        AffineTransform oldTx = g.getTransform();
        Composite oldComp = g.getComposite();
        if (alpha < 0.999f) g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, clamp01(alpha)));
        if (Math.abs(rotDeg) > 0.01f) g.rotate(Math.toRadians(rotDeg), px + pw / 2f, py + ph / 2f);
        g.drawImage(bmp, Math.round(px), Math.round(py), Math.round(pw), Math.round(ph), null);
        g.setTransform(oldTx);
        g.setComposite(oldComp);
    }

    private static void savePng(BufferedImage img, File dest) throws IOException {
        dest.getParentFile().mkdirs();
        Iterator<ImageWriter> writers = ImageIO.getImageWritersByFormatName("png");
        if (writers.hasNext()) {
            ImageWriter writer = writers.next();
            try (FileImageOutputStream out = new FileImageOutputStream(dest)) {
                writer.setOutput(out);
                ImageWriteParam param = writer.getDefaultWriteParam();
                if (param.canWriteCompressed()) {
                    param.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
                    param.setCompressionQuality(0.15f);
                }
                writer.write(null, new IIOImage(img, null, null), param);
            } finally {
                writer.dispose();
            }
        } else {
            ImageIO.write(img, "png", dest);
        }
    }
}
