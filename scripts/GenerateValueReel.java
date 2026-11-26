import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;
import java.io.BufferedOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.*;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.FileImageOutputStream;

/**
 * Full-Week Value-First Spiritual Mini-Film + Soft Pavitra Mandir Bridge Renderer
 * (1080x1920, 30fps, Monday..Saturday).
 *
 * Visually grounded sanctum architecture ported directly from Android's MandirAltarView,
 * ShrineSpace, TempleSceneLayout & WaterFlowOverlay:
 *  - Multi-layer feathered warm-umber contact shadows under EVERY object on the altar & marble floor
 *  - Three authentic Step-2 rituals: Copper Lota Jal Abhishek (-64 deg lip physics), Morning Temple
 *    Shodhan (Nirmalya purification sweep -> fresh blooms), and deity-matched Pushparpan & Deepdan
 *  - Smooth pickup/lift animations for Bell, Aarti Thali, and Shankh with reactive floor shadows
 *  - Live animated deity-specific sanctum inside the Beat 5A Android phone frame + gentle Play Store nudge
 *
 * Usage:
 *   java scripts/GenerateValueReel.java monday
 *   java scripts/GenerateValueReel.java tue-sat
 *   java scripts/GenerateValueReel.java all
 */
public class GenerateValueReel {

    private static final File ROOT = new File("/Users/bhuwanjoshi/work/worship");
    private static final File SHRINE_DIR = new File(ROOT, "android/app/src/main/assets/shrine");
    private static final File PLAY_DIR = new File(ROOT, "play_store");
    private static final File OUT_DIR = new File(ROOT, "marketing/facebook_reels_week2");
    private static final File VO_DIR = new File(OUT_DIR, "value_vo");
    private static final File VIDEO_DIR = new File(OUT_DIR, "videos");
    private static final File COVER_DIR = new File(OUT_DIR, "covers");
    private static final File PREVIEW_DIR = new File(OUT_DIR, "previews");
    private static final File AUDIO_SCRIPT = new File(ROOT, "scripts/generate_value_reel_audio.py");

    // Garbhagriha Chiaroscuro Palette (pavitra-mandir-design)
    private static final Color OBSIDIAN_UMBER = new Color(0x0D, 0x0B, 0x0A);
    private static final Color SACRED_GOLD = new Color(0xD8, 0xAF, 0x52);
    private static final Color BRIGHT_GOLD = new Color(0xFF, 0xE0, 0x82);
    private static final Color HONEY_SAFFRON = new Color(0xFF, 0x9E, 0x2C);
    private static final Color KARPURA_IVORY = new Color(0xFF, 0xFD, 0xF8);
    private static final Color SANDALWOOD_DUST = new Color(0xCF, 0xC2, 0xB2);
    private static final Color RITUAL_INK = new Color(0x26, 0x1C, 0x16);
    private static final Color PLAY_GREEN = new Color(0x01, 0x87, 0x5F);

    // Exact Copper Lota constants ported from Android TempleSceneLayout.kt
    private static final float LOTA_REST_X = 0.648f;
    private static final float LOTA_REST_BOTTOM_Y = 0.896f;
    private static final float LOTA_REST_WIDTH = 0.088f;
    private static final float LOTA_POUR_WIDTH = 0.112f;
    private static final float LOTA_PIVOT_X = 0.30f;
    private static final float LOTA_PIVOT_Y = 0.26f;
    private static final float LOTA_POUR_ANGLE_DEG = -64f;
    private static final float LOTA_LIP_OUTER_U = 0.128f;
    private static final float LOTA_LIP_OUTER_V = 0.144f;
    private static final float LOTA_LIP_INNER_U = 0.215f;
    private static final float LOTA_LIP_INNER_V = 0.135f;
    private static final float LOTA_SPOUT_LEAD_X = 0.022f;

    private static final String FONT_DEVA = "Kohinoor Devanagari";
    private static final String FONT_LATIN = "Avenir Next";

    private static final int W = 1080;
    private static final int H = 1920;
    private static final int FPS = 30;

    private static final Map<String, BufferedImage> IMAGE_CACHE = new HashMap<>();

    private record BeatRange(String id, float start, float end) {}

    private record Timeline(float totalDuration, Map<String, BeatRange> beats) {
        BeatRange get(String id) { return beats.get(id); }
        BeatRange getStep2() {
            BeatRange r = beats.get("step2_ritual");
            return r != null ? r : beats.get("step2_abhishek");
        }
    }

    private record DayValueSpec(
        String dayKey,
        String slug,
        String ritualMode,        // "abhishek", "pushparpan", "shodhan"
        String flowerPalette,     // "mogra", "marigold_rose", "rose_mogra", "orchid_mogra"
        String shrineId,
        boolean bigIdolShrine,
        String idolId,
        boolean singleDeity,
        String garlandId,
        String lampId,
        String incenseId,
        String aartiId,
        String shankhId,
        String prasadId,
        // Copy fields
        String hookBadge,
        String hookLine1,
        String hookLine2,
        String hookSubtitle,
        String saveHint,
        String step1Pill,
        String step1Title,
        String breatheInPrompt,
        String step2Pill,
        String step2Title,
        String step2Quote1,
        String step2Quote2,
        String step3Pill,
        String step3Title,
        String step3Quote1,
        String step3Quote2,
        String bridgeBadge,
        String bridgeLine1,
        String bridgeLine2,
        String phoneDockLabel,
        String blessingDayLine,
        String commentMantra
    ) {}

    private static final Map<String, DayValueSpec> SPECS = new LinkedHashMap<>();
    static {
        SPECS.put("monday", new DayValueSpec(
            "monday", "w2_02_monday_shiva_peace_value", "abhishek", "mogra",
            "divya_darshan", true, "shiva", true, "mogra",
            "brass", "dhoop", "traditional", "ivory", "halwa",
            "सोमवार प्रातः शांति सूत्र  •  MONDAY CALM",
            "सोमवार की भागदौड़ में", "मन बेचैन लगे?", "सुबह बस ३ छोटे शिव नियम अपनाएँ...",
            "वीडियो सेव (Save) करें — हर सोमवार सुबह काम आएगा",
            "नियम १ / ३  •  गहरी सांस और मंत्र", "एक गहरी सांस लें — \"ॐ नमः शिवाय\"",
            "मन में शांत भाव से बोलें — \"ॐ नमः शिवाय\"",
            "नियम २ / ३  •  तनाव का विसर्जन", "महादेव को जल अर्पित कर चिंता छोड़ दें",
            "\"जैसे जल शिव को शीतल करता है,", "वैसे ही समर्पण मन के तनाव को शांत करता है।\"",
            "नियम ३ / ३  •  सकारात्मक शुरुआत", "दीपक और शंखनाद से दिन शुरू करें",
            "\"दिन की शुरुआत फ़ोन के शोर से नहीं,", "शांति और महादेव के आशीर्वाद से करें।\"",
            "घर से दूर हों या व्यस्त सुबह...", "रोज़ की यह शांत शिव पूजा", "अब अपने फ़ोन पर भी करें",
            "पवित्र मंदिर • सोमवार शिव पूजा", "आपका सोमवार और पूरा सप्ताह मंगलमय हो", "हर हर महादेव"
        ));
        SPECS.put("tuesday", new DayValueSpec(
            "tuesday", "w2_03_tuesday_hanuman_courage_value", "pushparpan", "marigold_rose",
            "carved", false, "hanuman", true, "marigold",
            "brass", "agarbatti", "golden", "swarna", "laddu",
            "मंगलवार साहस सूत्र  •  TUESDAY COURAGE",
            "डर या आलस्य सताए?", "सुबह ३ हनुमान नियम अपनाएँ", "आत्मविश्वास और सकारात्मक ऊर्जा का अचूक मार्ग...",
            "वीडियो सेव (Save) करें — हर मंगलवार काम आएगा",
            "नियम १ / ३  •  साहस और संकल्प", "गहरी सांस लें — \"जय बजरंगबली\"",
            "मन में दृढ़ भाव से बोलें — \"जय बजरंगबली\"",
            "नियम २ / ३  •  भय से मुक्ति", "पुष्प और दीप जलाकर डर त्याग दें",
            "\"जहाँ हनुमान जी का स्मरण होता है,", "वहाँ भय, आलस्य और संकट नहीं टिकते।\"",
            "नियम ३ / ३  •  अटूट आत्मविश्वास", "आरती व शंखनाद से आत्मविश्वास जगाएँ",
            "\"दिन की शुरुआत चिंता से नहीं,", "बजरंगबली के बल और विश्वास से करें।\"",
            "व्यस्त सुबह या सफ़र में...", "बिना Ads के हनुमान पूजा व चालीसा", "अब अपने फ़ोन पर भी करें",
            "पवित्र मंदिर • मंगलवार हनुमान पूजा", "संकटमोचन हनुमान जी आपके सभी कष्ट हरें", "जय बजरंगबली"
        ));
        SPECS.put("wednesday", new DayValueSpec(
            "wednesday", "w2_04_wednesday_ganesha_shodhan_value", "shodhan", "marigold_rose",
            "marble", false, "ganesh_hanuman", false, "marigold",
            "peacock", "kamal_dhoop", "traditional", "ivory", "modak",
            "बुधवार शुभ आरंभ सूत्र  •  WEDNESDAY CLARITY",
            "हर काम में सफलता चाहिए?", "सुबह ३ गणेश नियम अपनाएँ", "असली घर के मंदिर जैसी शुद्धि और ताज़गी...",
            "वीडियो सेव (Save) करें — हर बुधवार काम आएगा",
            "नियम १ / ३  •  शांत संकल्प", "गहरी सांस लें — \"ॐ गं गणपतये नमः\"",
            "शांत मन से बोलें — \"ॐ गं गणपतये नमः\"",
            "नियम २ / ३  •  प्रातः शुद्धि व ताज़गी", "पुराने फूल व उलझनें हटाकर नया आरंभ करें",
            "\"जैसे सुबह मंदिर की शुद्धि नई ऊर्जा लाती है,", "वैसे ही कल की चिंता छोड़ने से मार्ग खुलता है।\"",
            "नियम ३ / ३  •  मंगल आरंभ", "दीपक, मोदक और शंखनाद से आरंभ करें",
            "\"विघ्नहर्ता के आशीर्वाद से शुरू हुआ दिन,", "हर कार्य को सरल और सफल बना देता है।\"",
            "घर से दूर हों या सफ़र में...", "प्रातः मंदिर शुद्धि से लाइव आरती तक", "अब अपने फ़ोन पर भी करें",
            "पवित्र मंदिर • बुधवार श्री गणेश पूजा", "श्री गणेश जी आपके हर कार्य को मंगलमय करें", "गणपति बप्पा मोरया"
        ));
        SPECS.put("thursday", new DayValueSpec(
            "thursday", "w2_05_thursday_radha_krishna_sound_value", "pushparpan", "rose_mogra",
            "kamal_peeth", true, "radha_krishna", false, "rose_jasmine",
            "peacock", "kamal_dhoop", "golden", "swarna", "laddu_bowl",
            "गुरुवार शांति सूत्र  •  432 Hz SOUND CALM",
            "मन में बहुत शोर है?", "३ राधा-कृष्ण शांति नियम", "तनाव और बेचैनी शांत करने का मधुर तरीका...",
            "वीडियो सेव (Save) करें — जब मन बेचैन हो तब सुनें",
            "नियम १ / ३  •  प्रेम और शांति", "एक गहरी सांस लें — \"राधे राधे\"",
            "प्रेम भाव से बोलें — \"राधे राधे\"",
            "नियम २ / ३  •  हृदय में कृतज्ञता", "गुलाब पुष्प अर्पित कर आभार व्यक्त करें",
            "\"जब हृदय में प्रेम और आभार होता है,", "तब मन की सारी बेचैनी अपने आप मिट जाती है।\"",
            "नियम ३ / ३  •  ४३२ Hz ध्वनि शांति", "शंखनाद व बांसुरी से मन को शांत करें",
            "\"पावन शंखनाद की मधुर ध्वनि,", "तनाव घटाकर भीतर गहरी शांति भर देती है।\"",
            "रोज़ सुबह २ मिनट की शांति...", "राधा-कृष्ण पूजा और मधुर भजन", "अब अपने फ़ोन पर भी सुनें",
            "पवित्र मंदिर • गुरुवार राधा-कृष्ण दर्शन", "श्री राधा-कृष्ण आपके जीवन में आनंद और शांति भरें", "राधे राधे"
        ));
        SPECS.put("friday", new DayValueSpec(
            "friday", "w2_06_friday_maa_durga_parents_value", "pushparpan", "marigold_rose",
            "swarna_peeth", true, "durga", true, "lotus_pearl",
            "brass", "dhoop", "karpura", "ivory", "halwa",
            "शुक्रवार गृह-शांति सूत्र  •  FAMILY PEACE",
            "घर में सुख-शांति चाहिए?", "शुक्रवार के ३ पावन नियम", "माता-पिता की सुबह को खास बनाने का छोटा उपाय...",
            "अपने परिवार व माता-पिता के साथ ज़रूर शेयर करें",
            "नियम १ / ३  •  शक्ति का आभार", "शांत सांस लें — \"जय माता दी\"",
            "श्रद्धा से बोलें — \"जय माता दी\"",
            "नियम २ / ३  •  माता-पिता का सम्मान", "बड़ों का आशीर्वाद लें और दीप जलाएँ",
            "\"जिस घर में माता-पिता प्रसन्न रहते हैं,", "वहाँ माँ शक्ति और लक्ष्मी स्वयं वास करती हैं।\"",
            "नियम ३ / ३  •  गृह शुद्धि व आरती", "महा-आरती व शंखनाद से शुभता लाएँ",
            "\"रोज़ की दो मिनट की शांत आरती,", "पूरे परिवार के मन को प्रेम से जोड़ देती है।\"",
            "अपने व माता-पिता के फ़ोन के लिए...", "०% विज्ञापन • बड़े स्पष्ट हिंदी बटन", "पवित्र मंदिर — सबसे सुरक्षित पूजा ऐप",
            "पवित्र मंदिर • शुक्रवार माँ दुर्गा पूजा", "माँ दुर्गा आपके घर में सुख-समृद्धि व शांति लाएँ", "जय माता दी"
        ));
        SPECS.put("saturday", new DayValueSpec(
            "saturday", "w2_07_saturday_shani_sandhya_value", "pushparpan", "orchid_mogra",
            "diwali", false, "shanidev", true, "mogra",
            "brass", "dhoop", "golden", "swarna", "halwa",
            "शनिवार संध्या दीपदान  •  EVENING UNWIND",
            "शाम को मन भारी लगे?", "शनिवार संध्या के ३ नियम", "दिन भर की थकान और नकारात्मकता उतारने का सरल उपाय...",
            "वीडियो सेव (Save) करें — हर शनिवार शाम काम आएगा",
            "नियम १ / ३  •  संध्या विश्राम", "२ मिनट रुकें — \"जय शनिदेव\"",
            "शांत भाव से बोलें — \"जय शनिदेव\"",
            "नियम २ / ३  •  संध्या दीपदान", "दीपक व लोबान धूप से थकान उतारें",
            "\"संध्या का एक छोटा सा दीपक,", "दिन भर के अंधकार और चिंता को दूर कर देता है।\"",
            "नियम ३ / ३  •  संध्या आरती व स्थिरता", "नीले पुष्प, आरती व शंख से शांत बनें",
            "\"सच्चे कर्म और शाम के दो मिनट की प्रार्थना,", "जीवन में स्थिरता और न्याय का बल देती है।\"",
            "घर पर हों या सफ़र में...", "रोज़ संध्या दीपदान और शांत आरती", "अब अपने फ़ोन पर भी करें",
            "पवित्र मंदिर • शनिवार शनिदेव पूजा", "श्री शनिदेव महाराज आपके जीवन में स्थिरता व कृपा लाएँ", "जय शनिदेव"
        ));
    }

    public static void main(String[] args) throws Exception {
        System.setProperty("java.awt.headless", "true");
        VIDEO_DIR.mkdirs();
        COVER_DIR.mkdirs();
        PREVIEW_DIR.mkdirs();

        String target = args.length > 0 ? args[0].toLowerCase(Locale.ROOT) : "tue-sat";
        List<DayValueSpec> toRender = new ArrayList<>();
        if (target.equals("all")) {
            toRender.addAll(SPECS.values());
        } else if (target.equals("tue-sat")) {
            for (String k : List.of("tuesday", "wednesday", "thursday", "friday", "saturday")) {
                toRender.add(SPECS.get(k));
            }
        } else if (SPECS.containsKey(target)) {
            toRender.add(SPECS.get(target));
        } else {
            throw new IllegalArgumentException("Unknown target: " + target + " (use monday..saturday, tue-sat, or all)");
        }

        for (DayValueSpec spec : toRender) {
            renderDayReel(spec);
        }
    }

    private static void renderDayReel(DayValueSpec spec) throws Exception {
        File timelineFile = new File(VO_DIR, spec.dayKey() + "/timeline.json");
        Timeline tl = parseTimeline(timelineFile);
        int totalFrames = Math.round(tl.totalDuration() * FPS);

        System.out.printf("==> Building Grounded Value-First Reel [%s]: %s (%.2fs, %d frames @ %dfps)%n",
            spec.dayKey(), spec.slug(), tl.totalDuration(), totalFrames, FPS);

        File audioWav = new File("/tmp/" + spec.slug() + "_audio.wav");
        Process ap = new ProcessBuilder(
            "/opt/homebrew/bin/python3", AUDIO_SCRIPT.getAbsolutePath(),
            spec.dayKey(), audioWav.getAbsolutePath(), spec.ritualMode()
        ).inheritIO().start();
        if (ap.waitFor() != 0) {
            throw new RuntimeException("Audio mix failed for " + spec.slug());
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

        BeatRange b3 = tl.getStep2();
        BeatRange b4 = tl.get("step3_shankh");
        BeatRange b5 = tl.get("soft_bridge");

        // Export 2 clean QA verification stills per day (Step 2 ritual climax + Beat 5A Live Phone Bridge)
        int qaFrameRitual = Math.round((b3.start() + 3.2f) * FPS);
        int qaFrameShankh = Math.round((b4.start() + 3.0f) * FPS);
        int qaFramePhone = Math.round((b5.start() + 2.0f) * FPS);
        int coverFrame = spec.ritualMode().equals("abhishek") ? qaFrameRitual : qaFrameShankh;

        try (OutputStream out = new BufferedOutputStream(proc.getOutputStream(), 1024 * 1024)) {
            for (int f = 0; f < totalFrames; f++) {
                float t = f / (float) FPS;
                Graphics2D g = frameImg.createGraphics();
                configureQuality(g);
                renderFrame(g, spec, tl, t);
                g.dispose();

                if (f == coverFrame) {
                    savePng(frameImg, coverOut);
                }
                if (f == qaFrameRitual) {
                    savePng(frameImg, new File(PREVIEW_DIR, spec.dayKey() + "_qa_ritual.png"));
                } else if (f == qaFramePhone) {
                    savePng(frameImg, new File(PREVIEW_DIR, spec.dayKey() + "_qa_phone.png"));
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

    private static void renderFrame(Graphics2D g, DayValueSpec spec, Timeline tl, float t) throws IOException {
        BeatRange b1 = tl.get("hook");
        BeatRange b2 = tl.get("step1_breathe");
        BeatRange b3 = tl.getStep2();
        BeatRange b4 = tl.get("step3_shankh");
        BeatRange b5 = tl.get("soft_bridge");

        g.setColor(OBSIDIAN_UMBER);
        g.fillRect(0, 0, W, H);

        if (t < b5.start()) {
            renderValueSanctum(g, spec, b1, b2, b3, b4, t);
            if (t > b5.start() - 0.35f) {
                float fade = clamp01((t - (b5.start() - 0.35f)) / 0.35f);
                g.setColor(new Color(13, 11, 10, Math.round(fade * 255)));
                g.fillRect(0, 0, W, H);
            }
        } else {
            float lt = t - b5.start();
            float splitT = 3.90f;
            if (lt < splitT) {
                renderSoftPhoneBridge(g, spec, lt, t);
                if (lt < 0.30f) {
                    float fadeIn = 1f - clamp01(lt / 0.30f);
                    g.setColor(new Color(13, 11, 10, Math.round(fadeIn * 255)));
                    g.fillRect(0, 0, W, H);
                }
                if (lt > splitT - 0.30f) {
                    float fadeOut = clamp01((lt - (splitT - 0.30f)) / 0.30f);
                    g.setColor(new Color(13, 11, 10, Math.round(fadeOut * 255)));
                    g.fillRect(0, 0, W, H);
                }
            } else {
                float endT = lt - splitT;
                renderGentleDownloadNudge(g, spec, endT);
                if (endT < 0.30f) {
                    float fadeIn = 1f - clamp01(endT / 0.30f);
                    g.setColor(new Color(13, 11, 10, Math.round(fadeIn * 255)));
                    g.fillRect(0, 0, W, H);
                }
            }
        }
    }

    // =========================================================================
    // BEATS 1 - 4: GROUNDED SANCTUM + PURE DAILY VALUE OVERLAYS
    // =========================================================================
    private static void renderValueSanctum(
        Graphics2D g, DayValueSpec spec, BeatRange b1, BeatRange b2, BeatRange b3, BeatRange b4, float t
    ) throws IOException {
        float zoom = 1.03f + 0.050f * (t / b4.end());

        boolean inHook = t < b2.start();
        boolean inBreathe = t >= b2.start() && t < b3.start();
        boolean inStep2 = t >= b3.start() && t < b4.start();
        boolean inStep3 = t >= b4.start();

        float step2Local = inStep2 ? (t - b3.start()) : 0f;

        // Mode-aware ritual dynamics
        float witherFactor = 0f;
        float shodhanSweep = -1f;
        boolean litFlames;
        int litWicks;
        boolean showSmoke;
        float bathProgress = -1f;
        float petalIntensity;

        if (spec.ritualMode().equals("abhishek")) {
            litFlames = inStep3 || (inStep2 && t > b3.end() - 0.4f);
            litWicks = inStep3 ? Math.min(5, 1 + (int) ((t - b4.start()) * 3.0f)) : (litFlames ? 1 : 0);
            showSmoke = inStep3;
            if (inStep2) bathProgress = clamp01(step2Local / Math.max(0.5f, b3.end() - b3.start()));
            petalIntensity = inHook ? 0.20f : (inBreathe ? 0.30f : (inStep2 ? 0.95f : 0.70f));
        } else if (spec.ritualMode().equals("shodhan")) {
            // Wednesday Ganesha: Overnight dried Nirmalya -> golden purification sweep -> fresh blossoms!
            if (inHook || inBreathe) {
                witherFactor = 1.0f;
                litFlames = false;
                litWicks = 0;
                showSmoke = false;
                petalIntensity = 0f;
            } else if (inStep2) {
                if (step2Local < 1.85f) {
                    witherFactor = 1.0f;
                    litFlames = false;
                    litWicks = 0;
                    showSmoke = false;
                    petalIntensity = 0f;
                } else if (step2Local < 3.05f) {
                    shodhanSweep = (step2Local - 1.85f) / 1.20f;
                    witherFactor = 1.0f - smoothstep(shodhanSweep);
                    litFlames = shodhanSweep > 0.35f;
                    litWicks = litFlames ? Math.min(5, 1 + (int) ((shodhanSweep - 0.35f) * 8f)) : 0;
                    showSmoke = shodhanSweep > 0.45f;
                    petalIntensity = shodhanSweep * 1.1f;
                } else {
                    witherFactor = 0f;
                    litFlames = true;
                    litWicks = 5;
                    showSmoke = true;
                    petalIntensity = 1.05f;
                }
            } else {
                witherFactor = 0f;
                litFlames = true;
                litWicks = 5;
                showSmoke = true;
                petalIntensity = 0.85f;
            }
        } else {
            // Pushparpan & Deepdan (Tuesday, Thursday, Friday, Saturday)
            litFlames = inStep2 || inStep3;
            litWicks = inStep3 ? 5 : (inStep2 ? Math.min(5, 1 + (int) (step2Local * 2.2f)) : 0);
            showSmoke = inStep2 || inStep3;
            petalIntensity = inHook ? 0.22f : (inBreathe ? 0.32f : (inStep2 ? 1.15f : 0.80f));
        }

        float aartiProgress = -1f;
        if (inStep3 && t >= b4.start() + 0.25f && t <= b4.start() + 4.35f) {
            aartiProgress = clamp01((t - (b4.start() + 0.25f)) / 4.10f);
        }

        float shankhLift = 0f;
        float shankhPhase = 0f;
        if (inStep3 && t >= b4.start() + 1.45f) {
            float st = t - (b4.start() + 1.45f);
            shankhLift = easeOutCubic(clamp01(st / 0.45f));
            shankhPhase = st * 1.25f;
        }

        float bellLift = 0f;
        float bellSwing = 0f;
        if (t < 2.2f) {
            bellLift = clamp01(Math.min(t / 0.25f, (2.2f - t) / 0.45f));
            bellSwing = (float) (Math.sin(t * 9.5) * 14.0 * Math.exp(-t * 0.85));
        } else if (inStep3 && t < b4.start() + 2.4f) {
            float bt = t - b4.start();
            bellLift = clamp01(Math.min(bt / 0.25f, (2.4f - bt) / 0.45f));
            bellSwing = (float) (Math.sin(bt * 9.5) * 15.0 * Math.exp(-bt * 0.85));
        }

        int sceneTopY = spec.bigIdolShrine() ? 252 : 186;
        g.setColor(OBSIDIAN_UMBER);
        g.fillRect(0, 0, W, sceneTopY + 8);

        Graphics2D sg = (Graphics2D) g.create();
        sg.translate(0, sceneTopY);
        renderGroundedAltar(
            sg, W, H - sceneTopY, zoom, t, spec,
            litFlames, litWicks, showSmoke, bathProgress,
            aartiProgress, shankhLift, shankhPhase, bellLift, bellSwing,
            witherFactor, petalIntensity
        );
        sg.dispose();

        // Shodhan Golden Purification Light Sweep (Wednesday Ganesha!)
        if (shodhanSweep >= 0f && shodhanSweep <= 1f) {
            int sweepY = Math.round(360 + shodhanSweep * 1020);
            g.setPaint(new RadialGradientPaint(
                new Point2D.Float(W / 2f, sweepY), 480f,
                new float[]{0f, 0.48f, 1f},
                new Color[]{new Color(255, 240, 165, 145), new Color(255, 190, 68, 62), new Color(255, 190, 68, 0)}
            ));
            g.fillRect(0, Math.max(0, sweepY - 480), W, 960);
        }

        // Seamless obsidian feather at top edge (zero seam, zero ghost halo!)
        g.setPaint(new GradientPaint(0, sceneTopY - 12, OBSIDIAN_UMBER, 0, sceneTopY + 115, new Color(13, 11, 10, 0)));
        g.fillRect(0, sceneTopY - 12, W, 127);

        // Beat 1 serene dawn mist
        if (t < b2.start() + 0.65f) {
            float mistStrength;
            if (t < b2.start() - 0.35f) {
                mistStrength = 0.58f - 0.14f * clamp01(t / b1.end());
            } else {
                float lift = easeOutCubic(clamp01((t - (b2.start() - 0.35f)) / 1.00f));
                mistStrength = 0.44f * (1f - lift);
            }
            if (mistStrength > 0.01f) {
                g.setColor(new Color(10, 9, 12, Math.round(mistStrength * 255)));
                g.fillRect(0, 0, W, H);
            }
        }

        // Top & bottom Garbhagriha vignettes
        g.setPaint(new GradientPaint(0, 0, new Color(10, 8, 7, 250), 0, sceneTopY + 135, new Color(10, 8, 7, 0)));
        g.fillRect(0, 0, W, sceneTopY + 135);
        g.setPaint(new GradientPaint(0, H - 640, new Color(10, 8, 7, 0), 0, H - 215, new Color(10, 8, 7, 248)));
        g.fillRect(0, H - 640, W, 640);

        if (inHook) {
            drawHookOverlay(g, spec, b1, t);
        } else if (inBreathe) {
            drawGuidedBreathingOverlay(g, spec, b2, t);
        } else if (inStep2) {
            drawWisdomStepOverlay(g, b3, t, 2, spec.step2Pill(), spec.step2Title(), spec.step2Quote1(), spec.step2Quote2());
        } else {
            drawWisdomStepOverlay(g, b4, t, 3, spec.step3Pill(), spec.step3Title(), spec.step3Quote1(), spec.step3Quote2());
        }
    }

    /**
     * Renders any shrine + deity with 100% grounded perspective placement,
     * multi-layer warm-umber contact shadows, warm floor reflections, and
     * physically accurate ritual animations.
     */
    private static void renderGroundedAltar(
        Graphics2D g, int width, int height, float zoom, float t, DayValueSpec spec,
        boolean litFlames, int litWickCount, boolean showSmoke, float bathProgress,
        float aartiProgress, float shankhLift, float shankhPhase,
        float bellLift, float bellSwing, float witherFactor, float petalIntensity
    ) throws IOException {
        float imageRatio = 1672f / 940f;
        float imageWidth = Math.max((float) width, (float) height / imageRatio) * zoom;
        float leftOffset = (width - imageWidth) / 2f;

        // 1. Shrine Background
        BufferedImage bg = loadShrineAsset("backgrounds/" + spec.shrineId() + ".png");
        int bgW = Math.round(imageWidth);
        int bgH = Math.round(imageWidth * ((float) bg.getHeight() / bg.getWidth()));
        g.drawImage(bg, Math.round(leftOffset), 0, bgW, bgH, null);

        // Warm sanctuary ambient aura (adds subtle royal sapphire-gold hue for Saturday Shani Dev)
        float pulse = 0.88f + 0.12f * (float) Math.sin(t * 2.4);
        float glowBoost = litFlames ? 1.15f : 0.58f;
        Color auraCore = spec.dayKey().equals("saturday")
            ? new Color(255, 188, 72, Math.round(48 * pulse * glowBoost))
            : new Color(255, 200, 92, Math.round(52 * pulse * glowBoost));
        g.setPaint(new RadialGradientPaint(
            new Point2D.Float(width / 2f, imageWidth * 0.44f), imageWidth * 0.54f,
            new float[]{0f, 0.55f, 1f},
            new Color[]{auraCore, new Color(216, 130, 38, Math.round(22 * pulse * glowBoost)), new Color(13, 11, 10, 0)}
        ));
        g.fillRect(0, 0, width, height);

        // 2. Garland Pillars & Toran Arch (for standard shrines: carved, marble, diwali)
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

            Composite oldGC = g.getComposite();
            if (witherFactor > 0.05f) {
                g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 1f - 0.50f * witherFactor));
            }
            g.drawImage(garland, topLeftX, topLeftY, topLeftX + sideDstW, topLeftY + sideDstH, 0, 0, sideSrcW, sh, null);
            g.drawImage(garland, rightPillarX, topLeftY, rightPillarX + sideDstW, topLeftY + sideDstH, sw - sideSrcW, 0, sw, sh, null);
            int archX = Math.round(leftOffset + (fLeft + pillarW * 0.85f) * imageWidth);
            int archW = Math.max(1, Math.round(((fRight - pillarW * 0.85f) - (fLeft + pillarW * 0.85f)) * imageWidth));
            g.drawImage(garland, archX, topLeftY, archX + archW, Math.round(topH * imageWidth), topSrcX, 0, topSrcX + topSrcW, topSrcH, null);
            g.setComposite(oldGC);
        }

        // 3. Deity Idol seated FIRMLY on carved altar top with grounded pedestal shadow
        BufferedImage idol = loadShrineAsset("idols/" + spec.idolId() + ".png");
        float idolAspect = (float) idol.getWidth() / Math.max(1f, idol.getHeight());
        float maxW, maxH, idolBottom;
        if (spec.bigIdolShrine()) {
            maxW = spec.singleDeity() ? 0.54f : 0.60f;
            maxH = 0.545f;
            idolBottom = 0.690f;
        } else {
            maxW = spec.singleDeity() ? 0.425f : 0.495f;
            maxH = 0.435f;
            idolBottom = 0.682f;
        }
        float idolW = Math.min(maxW, maxH * idolAspect);
        float idolH = idolW / idolAspect;
        float idolLeft = 0.5f - idolW / 2f;
        float idolTop = idolBottom - idolH;

        // Breathing Prabhamandal behind deity crown
        float hx = leftOffset + 0.50f * imageWidth;
        float hy = (idolTop + 0.22f * idolH) * imageWidth;
        float haloR = imageWidth * (spec.bigIdolShrine() ? 0.185f : 0.150f) * (1f + 0.045f * (float) Math.sin(t * 2.2));
        g.setPaint(new RadialGradientPaint(
            new Point2D.Float(hx, hy), haloR,
            new float[]{0f, 0.52f, 0.82f, 1f},
            new Color[]{
                new Color(255, 250, 224, 155),
                new Color(255, 226, 118, 86),
                new Color(255, 198, 58, 36),
                new Color(255, 198, 58, 0)
            }
        ));
        g.fill(new Ellipse2D.Float(hx - haloR, hy - haloR, haloR * 2, haloR * 2));

        // Grounded pedestal contact shadow directly under deity throne on stone altar ledge
        drawContactShadow(g, leftOffset + 0.50f * imageWidth, (idolBottom - 0.004f) * imageWidth,
            idolW * 0.96f * imageWidth, 0.040f * imageWidth, 1.35f);

        g.drawImage(
            idol,
            Math.round(leftOffset + idolLeft * imageWidth),
            Math.round(idolTop * imageWidth),
            Math.round(idolW * imageWidth),
            Math.round(idolH * imageWidth),
            null
        );

        // 4. Offered Flowers resting naturally ON the altar top ledge (with grounded micro-shadows!)
        BufferedImage flPrimary = loadPaletteFlower(spec.flowerPalette(), 0);
        BufferedImage flSecondary = loadPaletteFlower(spec.flowerPalette(), 1);
        BufferedImage flAccent = loadPaletteFlower(spec.flowerPalette(), 2);
        float[] fCols = {-0.088f, -0.044f, 0f, 0.044f, 0.088f};
        float[] fRows = {0.002f, 0.007f, 0.010f, 0.007f, 0.002f};
        for (int s = 0; s < fCols.length; s++) {
            float fx = 0.50f + fCols[s] + witherFactor * 0.012f * (s % 2 == 0 ? 1 : -1);
            float fy = idolBottom + fRows[s] + witherFactor * 0.008f;
            float fSize = 0.048f * (1f - 0.25f * witherFactor);
            float fAlpha = 1f - 0.45f * witherFactor;
            drawContactShadow(g, leftOffset + fx * imageWidth, (fy + 0.014f) * imageWidth,
                0.054f * imageWidth, 0.017f * imageWidth, 0.92f * fAlpha);
            BufferedImage fl = (s == 2) ? flAccent : (s % 2 == 0 ? flPrimary : flSecondary);
            drawSprite(g, fl, fx, fy, fSize, imageWidth, leftOffset, false, s * 22f - 28f + witherFactor * 36f, fAlpha);
        }

        // =====================================================================
        // 5. GROUNDED MARBLE FLOOR CONTACT SHADOWS & LIGHT REFLECTIONS (y >= 0.875)
        // =====================================================================
        float incenseX = spec.bigIdolShrine() ? 0.250f : 0.290f;
        float incenseBottomY = 0.878f;
        float lampX = spec.bigIdolShrine() ? 0.790f : 0.768f;
        float lampBottomY = 0.884f;
        float plateX = 0.500f, plateY = 0.985f, plateW = 0.455f;
        float bellRestX = 0.195f, bellRestBottomY = 0.972f;
        float aartiRestX = 0.758f, aartiRestBottomY = 0.992f;

        float waterTravel = bathProgress >= 0f ? waterLotaTravel(bathProgress) : 0f;
        float aartiLift = aartiProgress >= 0f ? pickupCurve(aartiProgress) : 0f;

        // Warm golden floor reflection beneath lit Standing Diya
        if (litFlames) {
            float rx = leftOffset + lampX * imageWidth;
            float ry = (lampBottomY + 0.016f) * imageWidth;
            float rad = 0.14f * imageWidth * (0.94f + 0.06f * (float) Math.sin(t * 5.2));
            g.setPaint(new RadialGradientPaint(
                new Point2D.Float(rx, ry), rad,
                new float[]{0f, 0.55f, 1f},
                new Color[]{new Color(255, 198, 72, 62), new Color(255, 152, 36, 26), new Color(255, 152, 36, 0)}
            ));
            g.fill(new Ellipse2D.Float(rx - rad, ry - rad * 0.42f, rad * 2f, rad * 0.84f));
        }

        drawContactShadow(g, leftOffset + incenseX * imageWidth, (incenseBottomY - 0.004f) * imageWidth,
            0.118f * imageWidth, 0.032f * imageWidth, 1.25f);
        drawContactShadow(g, leftOffset + lampX * imageWidth, (lampBottomY - 0.005f) * imageWidth,
            0.135f * imageWidth, 0.036f * imageWidth, 1.30f);
        if (waterTravel < 0.98f) {
            drawContactShadow(g, leftOffset + LOTA_REST_X * imageWidth, (LOTA_REST_BOTTOM_Y - 0.004f) * imageWidth,
                0.108f * imageWidth, 0.030f * imageWidth, 1.20f * (1f - waterTravel));
        }
        drawContactShadow(g, leftOffset + plateX * imageWidth, (plateY + 0.022f) * imageWidth,
            plateW * 1.03f * imageWidth, plateW * 0.64f * imageWidth, 1.45f);
        drawContactShadow(g, leftOffset + bellRestX * imageWidth, (bellRestBottomY - 0.004f) * imageWidth,
            (0.110f + 0.024f * bellLift) * imageWidth, (0.034f + 0.008f * bellLift) * imageWidth,
            1.25f * (1f - 0.48f * bellLift));
        if (aartiLift < 0.98f) {
            drawContactShadow(g, leftOffset + aartiRestX * imageWidth, (aartiRestBottomY - 0.006f) * imageWidth,
                0.145f * imageWidth, 0.044f * imageWidth, 1.25f * (1f - aartiLift));
        }

        // =====================================================================
        // 6. GROUNDED FLOOR PROPS (Back-to-Front Depth Order)
        // =====================================================================
        String incenseAsset = switch (spec.incenseId()) {
            case "dhoop" -> "incense/dhoop_dani.png";
            case "kamal_dhoop" -> "incense/kamal_dhoop.png";
            case "mayur_dhoop" -> "incense/mayur_dhoop.png";
            default -> "incense/agarbatti.png";
        };
        float incenseW = spec.incenseId().equals("kamal_dhoop") ? 0.102f : 0.090f;
        drawSprite(g, loadShrineAsset(incenseAsset), incenseX, incenseBottomY, incenseW, imageWidth, leftOffset, true, 0f, 1f);
        if (showSmoke) {
            drawAnimatedIncenseSmoke(g, leftOffset + incenseX * imageWidth, (incenseBottomY - incenseW * 1.08f) * imageWidth, imageWidth, t);
        }

        String lampAsset = switch (spec.lampId()) {
            case "peacock" -> "lamps/peacock_lamp.png";
            case "golden" -> "lamps/golden_oil.png";
            default -> "lamps/brass_diya.png";
        };
        BufferedImage lampBmp = loadShrineAsset(lampAsset);
        float lampW = 0.104f;
        float lampH = lampW * ((float) lampBmp.getHeight() / lampBmp.getWidth());
        drawSprite(g, lampBmp, lampX, lampBottomY, lampW, imageWidth, leftOffset, true, 0f, 1f);
        if (litFlames) {
            float[][] wicks = spec.lampId().equals("golden")
                ? new float[][]{{lampX, lampBottomY - lampH * 0.80f}}
                : new float[][]{
                    {lampX - lampW * 0.44f, lampBottomY - lampH * 0.77f},
                    {lampX - lampW * 0.15f, lampBottomY - lampH * 0.73f},
                    {lampX - lampW * 0.14f, lampBottomY - lampH * 0.81f},
                    {lampX + lampW * 0.41f, lampBottomY - lampH * 0.80f},
                    {lampX + lampW * 0.39f, lampBottomY - lampH * 0.74f}
                };
            for (int wi = 0; wi < Math.min(wicks.length, litWickCount); wi++) {
                drawAnimatedDiyaFlame(g, leftOffset + wicks[wi][0] * imageWidth, wicks[wi][1] * imageWidth, imageWidth * 0.022f, t, wi * 1.7f);
            }
        }

        BufferedImage lotaBmp = loadShrineAsset("accessories/copper_lota.png");
        float lotaAspect = (float) lotaBmp.getHeight() / Math.max(1f, lotaBmp.getWidth());
        if (bathProgress < 0f) {
            drawSprite(g, lotaBmp, LOTA_REST_X, LOTA_REST_BOTTOM_Y, LOTA_REST_WIDTH, imageWidth, leftOffset, true, 0f, 1f);
        }

        // Brass Puja Thali + Offerings
        drawSprite(g, loadShrineAsset("accessories/plate.png"), plateX, plateY, plateW, imageWidth, leftOffset, false, 0f, 1f);
        drawSprite(g, flPrimary, plateX - 0.132f, plateY - 0.014f, 0.058f, imageWidth, leftOffset, false, -14f, 1f);
        drawSprite(g, flSecondary, plateX - 0.150f, plateY + 0.020f, 0.054f, imageWidth, leftOffset, false, 18f, 1f);
        drawSprite(g, flAccent, plateX - 0.104f, plateY + 0.032f, 0.056f, imageWidth, leftOffset, false, 8f, 1f);

        String prasadAsset = switch (spec.prasadId()) {
            case "halwa" -> "prasad/halwa.png";
            case "modak" -> "prasad/modak.png";
            case "laddu_bowl" -> "prasad/laddu_bowl.png";
            default -> "prasad/laddu.png";
        };
        drawSprite(g, loadShrineAsset(prasadAsset), plateX, plateY + 0.052f, 0.118f, imageWidth, leftOffset, false, 0f, 1f);

        // Shankh Stand & Animated 432 Hz Shankh
        float shankhRestX = plateX + 0.122f;
        float shankhRestY = plateY + 0.002f;
        drawSprite(g, loadShrineAsset("accessories/shankh_stand.png"), shankhRestX, plateY + 0.024f, 0.114f, imageWidth, leftOffset, false, 0f, 1f);
        String shankhAsset = spec.shankhId().equals("swarna") ? "shankh/swarna.png"
            : (spec.shankhId().equals("ivory") ? "shankh/ivory.png" : "shankh/classic.png");
        if (shankhLift > 0.01f) {
            float sx = shankhRestX + (0.50f - shankhRestX) * shankhLift;
            float sy = shankhRestY + (0.64f - shankhRestY) * shankhLift;
            float sw = 0.114f + 0.028f * shankhLift;
            float rot = (-16f + 2.5f * (float) Math.sin(t * 6.0)) * shankhLift;
            if (shankhLift > 0.65f) {
                float spx = leftOffset + sx * imageWidth, spy = sy * imageWidth;
                float ringAlphaScale = clamp01((shankhLift - 0.65f) / 0.35f);
                for (int r = 0; r < 4; r++) {
                    float wf = (shankhPhase + r * 0.25f) % 1.0f;
                    float rad = imageWidth * (0.055f + wf * 0.24f);
                    g.setStroke(new BasicStroke(Math.max(2.4f, imageWidth * 0.0036f)));
                    g.setColor(new Color(255, 228, 145, Math.round((1f - wf) * 200 * ringAlphaScale)));
                    g.draw(new Ellipse2D.Float(spx - rad, spy - rad, rad * 2, rad * 2));
                }
            }
            drawSprite(g, loadShrineAsset(shankhAsset), sx, sy, sw, imageWidth, leftOffset, false, rot, 1f);
        } else {
            drawSprite(g, loadShrineAsset(shankhAsset), shankhRestX, shankhRestY, 0.114f, imageWidth, leftOffset, false, 0f, 1f);
        }

        // Grounded Brass Bell (lifts smoothly only while ringing)
        float bellCurrBottomY = bellRestBottomY - 0.055f * bellLift;
        drawSprite(g, loadShrineAsset("accessories/bell.png"), bellRestX, bellCurrBottomY, 0.088f, imageWidth, leftOffset, true, bellSwing * bellLift, 1f);
        if (bellLift > 0.2f && Math.abs(bellSwing) > 2.0f) {
            float bx = leftOffset + bellRestX * imageWidth;
            float by = (bellCurrBottomY - 0.065f) * imageWidth;
            g.setStroke(new BasicStroke(2.4f));
            g.setColor(new Color(255, 224, 130, Math.min(185, Math.round(Math.abs(bellSwing) * 11f * bellLift))));
            float arcR = imageWidth * 0.066f;
            g.draw(new Arc2D.Float(bx - arcR, by - arcR, arcR * 2, arcR * 2, -45, 90, Arc2D.OPEN));
            g.draw(new Arc2D.Float(bx - arcR, by - arcR, arcR * 2, arcR * 2, 135, 90, Arc2D.OPEN));
        }

        // Grounded Aarti Thali (lifts smoothly to orbit deity in Beat 4)
        String aartiAsset = switch (spec.aartiId()) {
            case "karpura" -> "aarti/karpura.png";
            case "golden" -> "aarti/golden.png";
            default -> "aarti/traditional.png";
        };
        BufferedImage aartiBmp = loadShrineAsset(aartiAsset);
        float aartiW = 0.124f;
        float aartiH = aartiW * ((float) aartiBmp.getHeight() / Math.max(1f, aartiBmp.getWidth()));
        float aartiRestCenterY = aartiRestBottomY - aartiH / 2f;
        float aartiX = aartiRestX, aartiY = aartiRestCenterY;
        if (aartiProgress >= 0f) {
            double ang = -Math.PI / 2.0 + clamp01((aartiProgress - 0.14f) / 0.72f) * Math.PI * 2.2;
            float orbitX = 0.50f + 0.205f * (float) Math.cos(ang);
            float orbitY = 0.45f + 0.155f * (float) Math.sin(ang);
            aartiX = aartiRestX + (orbitX - aartiRestX) * aartiLift;
            aartiY = aartiRestCenterY + (orbitY - aartiRestCenterY) * aartiLift;
            drawContactShadow(g, leftOffset + aartiX * imageWidth, (aartiRestBottomY - 0.015f) * imageWidth,
                0.155f * imageWidth, 0.044f * imageWidth, 0.42f * aartiLift);
        }
        drawSprite(g, aartiBmp, aartiX, aartiY, aartiW, imageWidth, leftOffset, false, 0f, 1f);
        if (litFlames || aartiProgress >= 0f) {
            drawAnimatedDiyaFlame(g, leftOffset + aartiX * imageWidth, (aartiY - 0.062f) * imageWidth, imageWidth * 0.029f, t, 3.8f);
        }

        // Optional Copper Lota Abhishek (Monday Shiva)
        if (bathProgress >= 0f) {
            renderAbhishekLotaAndWater(g, lotaBmp, lotaAspect, idolTop, idolH, bathProgress, t, imageWidth, leftOffset);
        }

        // Floating Deity-Matched Flower Petals
        if (petalIntensity > 0.05f) {
            int count = Math.round(9 * petalIntensity);
            for (int p = 0; p < count; p++) {
                float speed = 0.20f + (p % 4) * 0.045f;
                float yf = ((t * speed) + p * 0.149f) % 1.08f - 0.06f;
                if (yf < 0.01f || yf > 0.94f) continue;
                float bx = 0.10f + ((p * 0.193f) % 0.80f) + 0.022f * (float) Math.sin(t * 2.1f + p);
                BufferedImage fl = (p % 3 == 0) ? flPrimary : (p % 3 == 1 ? flSecondary : flAccent);
                drawSprite(g, fl, bx, yf, 0.038f, imageWidth, leftOffset, false, (t * 40f + p * 41f) % 360f, 0.86f);
            }
        }
    }

    private static void renderAbhishekLotaAndWater(
        Graphics2D g, BufferedImage lotaBmp, float lotaAspect,
        float idolTop, float idolH, float bathProgress, float t, float imageWidth, float leftOffset
    ) {
        float lotaRestHeight = LOTA_REST_WIDTH * lotaAspect;
        float restCx = LOTA_REST_X;
        float restCy = LOTA_REST_BOTTOM_Y - lotaRestHeight / 2f;

        float impactX = 0.504f;
        float impactY = idolTop + 0.036f * idolH;
        float sourceX = impactX + 0.018f;
        float sourceY = idolTop - 0.028f;

        float[] offsetLip = lotaPointOnSprite(0f, 0f, LOTA_POUR_WIDTH, lotaAspect, 1f, LOTA_LIP_OUTER_U, LOTA_LIP_OUTER_V);
        float pourCx = (sourceX + LOTA_SPOUT_LEAD_X) - offsetLip[0];
        float pourCy = sourceY - offsetLip[1];

        float travel = waterLotaTravel(bathProgress);
        float tilt = waterLotaTilt(bathProgress);
        float currCx = restCx + (pourCx - restCx) * travel;
        float currCy = restCy + (pourCy - restCy) * travel - 0.030f * (float) Math.sin(Math.PI * travel);
        float currW = LOTA_REST_WIDTH + (LOTA_POUR_WIDTH - LOTA_REST_WIDTH) * travel;

        float pourTilt = tilt * (1f + 0.035f * (float) Math.sin(t * 3.8));
        float[] lipInner = lotaPointOnSprite(currCx, currCy, currW, lotaAspect, pourTilt, LOTA_LIP_INNER_U, LOTA_LIP_INNER_V);
        float[] lipOuter = lotaPointOnSprite(currCx, currCy, currW, lotaAspect, pourTilt, LOTA_LIP_OUTER_U, LOTA_LIP_OUTER_V);

        float streamHead = clamp01((bathProgress - 0.155f) / 0.065f);
        float streamTail = clamp01((bathProgress - 0.780f) / 0.065f);
        float pourIntensity = smoothstep(clamp01(Math.min((bathProgress - 0.14f) / 0.08f, (0.83f - bathProgress) / 0.08f)));

        if (streamHead > streamTail + 0.01f) {
            float ox = leftOffset + lipOuter[0] * imageWidth;
            float oy = lipOuter[1] * imageWidth;
            float ix = leftOffset + lipInner[0] * imageWidth;
            float iy = lipInner[1] * imageWidth;
            float tx = leftOffset + impactX * imageWidth;
            float ty = impactY * imageWidth;
            float ctrlX = ox - 0.022f * imageWidth;
            float ctrlY = oy + (ty - oy) * 0.24f;

            int segs = 28;
            Path2D.Float arcPath = new Path2D.Float();
            boolean started = false;
            for (int i = 0; i <= segs; i++) {
                float f = i / (float) segs;
                if (f < streamTail || f > streamHead) continue;
                float inv = 1f - f;
                float px = inv * inv * ox + 2f * inv * f * ctrlX + f * f * tx;
                float py = inv * inv * oy + 2f * inv * f * ctrlY + f * f * ty;
                float wobble = (float) Math.sin(f * 16f - t * 18f) * 1.6f * (float) Math.sin(Math.PI * f);
                if (!started) { arcPath.moveTo(px + wobble, py); started = true; }
                else arcPath.lineTo(px + wobble, py);
            }

            g.setStroke(new BasicStroke(Math.max(13f, imageWidth * 0.016f) * (0.55f + 0.45f * pourIntensity), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.setColor(new Color(190, 236, 252, Math.round(78 * pourIntensity)));
            g.draw(arcPath);

            g.setStroke(new BasicStroke(Math.max(5.5f, imageWidth * 0.0074f) * (0.55f + 0.45f * pourIntensity), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.setPaint(new GradientPaint(ox, oy, new Color(242, 252, 255, Math.round(238 * pourIntensity)),
                tx, ty, new Color(210, 242, 255, Math.round(180 * pourIntensity))));
            g.draw(arcPath);

            g.setStroke(new BasicStroke(Math.max(2.0f, imageWidth * 0.0024f), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.setColor(new Color(255, 254, 252, Math.round(215 * pourIntensity)));
            g.draw(arcPath);

            if (streamHead > 0.92f) {
                float splashAlpha = pourIntensity * clamp01((streamHead - 0.92f) / 0.08f);
                float mistR = imageWidth * 0.052f;
                g.setPaint(new RadialGradientPaint(
                    new Point2D.Float(tx, ty + 4f), mistR,
                    new float[]{0f, 0.55f, 1f},
                    new Color[]{new Color(240, 252, 255, Math.round(135 * splashAlpha)), new Color(200, 238, 255, Math.round(60 * splashAlpha)), new Color(200, 238, 255, 0)}
                ));
                g.fill(new Ellipse2D.Float(tx - mistR, ty - mistR * 0.55f, mistR * 2f, mistR * 1.15f));

                g.setColor(new Color(245, 253, 255, Math.round(210 * splashAlpha)));
                for (int d = 0; d < 8; d++) {
                    float df = ((t * 2.4f) + d / 8f) % 1.0f;
                    float side = (d % 2 == 0) ? -1f : 1f;
                    float spread = (0.018f + (d % 3) * 0.014f) * imageWidth;
                    float dx = tx + side * spread * df;
                    float dy = ty - 0.014f * imageWidth * (float) Math.sin(df * Math.PI) + df * df * 0.048f * imageWidth;
                    float r = (1f - df) * 4.2f + 1.5f;
                    g.fill(new Ellipse2D.Float(dx - r, dy - r, r * 2f, r * 2f));
                }
            }

            drawCopperLotaRotated(g, lotaBmp, currCx, currCy, currW, lotaAspect, LOTA_POUR_ANGLE_DEG * pourTilt, imageWidth, leftOffset);

            if (streamTail < 0.08f) {
                float mAlpha = (1f - streamTail / 0.08f) * pourIntensity;
                Path2D.Float men = new Path2D.Float();
                men.moveTo(ix, iy);
                men.quadTo(ix * 0.45f + ox * 0.55f, iy * 0.45f + oy * 0.55f - imageWidth * 0.002f, ox, oy);
                g.setStroke(new BasicStroke(Math.max(5.5f, imageWidth * 0.0076f), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.setColor(new Color(236, 250, 255, Math.round(215 * mAlpha)));
                g.draw(men);
                g.setStroke(new BasicStroke(Math.max(2.0f, imageWidth * 0.0022f), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.setColor(new Color(255, 254, 250, Math.round(210 * mAlpha)));
                g.draw(men);
            }
        } else {
            drawCopperLotaRotated(g, lotaBmp, currCx, currCy, currW, lotaAspect, LOTA_POUR_ANGLE_DEG * pourTilt, imageWidth, leftOffset);
        }
    }

    private static BufferedImage loadPaletteFlower(String palette, int slot) throws IOException {
        return switch (palette) {
            case "marigold_rose" -> loadShrineAsset(slot == 0 ? "flowers/sunflower.png" : (slot == 1 ? "flowers/marigold_yellow.png" : "flowers/rose.png"));
            case "rose_mogra" -> loadShrineAsset(slot == 0 ? "flowers/rose.png" : (slot == 1 ? "flowers/mogra_flower.png" : "flowers/peony.png"));
            case "orchid_mogra" -> loadShrineAsset(slot == 0 ? "flowers/orchid.png" : (slot == 1 ? "flowers/mogra_flower.png" : "flowers/marigold_yellow.png"));
            default -> loadShrineAsset(slot == 2 ? "flowers/marigold_yellow.png" : "flowers/mogra_flower.png");
        };
    }

    private static void drawContactShadow(Graphics2D g, float cx, float cy, float width, float height, float intensity) {
        if (intensity <= 0.01f) return;
        for (int i = 0; i < 9; i++) {
            float scale = 1f - i * 0.085f;
            float w = width * scale, h = height * scale;
            int alpha = Math.max(1, Math.min(255, Math.round(13f * intensity)));
            g.setColor(new Color(0x22, 0x13, 0x09, alpha));
            g.fill(new Ellipse2D.Float(cx - w / 2f, cy - h / 2f, w, h));
        }
    }

    private static float[] lotaPointOnSprite(float cx, float cy, float w, float aspect, float tilt, float u, float v) {
        float h = w * aspect;
        float pivotX = cx + (LOTA_PIVOT_X - 0.5f) * w;
        float pivotY = cy + (LOTA_PIVOT_Y - 0.5f) * h;
        float dx = (u - LOTA_PIVOT_X) * w;
        float dy = (v - LOTA_PIVOT_Y) * h;
        double rad = Math.toRadians(LOTA_POUR_ANGLE_DEG * tilt);
        float c = (float) Math.cos(rad), s = (float) Math.sin(rad);
        return new float[]{pivotX + dx * c - dy * s, pivotY + dx * s + dy * c};
    }

    private static void drawCopperLotaRotated(
        Graphics2D g, BufferedImage bmp, float cxFrac, float cyFrac, float wFrac, float aspect,
        float rotDeg, float imageWidth, float leftOffset
    ) {
        float pw = imageWidth * wFrac, ph = pw * aspect;
        float px = leftOffset + cxFrac * imageWidth - pw / 2f;
        float py = cyFrac * imageWidth - ph / 2f;
        AffineTransform oldTx = g.getTransform();
        g.rotate(Math.toRadians(rotDeg), px + LOTA_PIVOT_X * pw, py + LOTA_PIVOT_Y * ph);
        g.drawImage(bmp, Math.round(px), Math.round(py), Math.round(pw), Math.round(ph), null);
        g.setTransform(oldTx);
    }

    private static float waterLotaTravel(float p) {
        p = clamp01(p);
        if (p < 0.14f) return smoothstep(p / 0.14f);
        if (p > 0.86f) return smoothstep((1f - p) / 0.14f);
        return 1f;
    }

    private static float waterLotaTilt(float p) {
        p = clamp01(p);
        return smoothstep(clamp01(Math.min((p - 0.10f) / 0.10f, (0.86f - p) / 0.09f)));
    }

    private static float pickupCurve(float p) {
        p = clamp01(p);
        if (p < 0.16f) return smoothstep(p / 0.16f);
        if (p > 0.84f) return smoothstep((1f - p) / 0.16f);
        return 1f;
    }

    // =========================================================================
    // VALUE OVERLAYS (Beats 1..4)
    // =========================================================================
    private static void drawHookOverlay(Graphics2D g, DayValueSpec spec, BeatRange b1, float t) {
        float lt = t - b1.start();
        float dur = b1.end() - b1.start();
        float alpha = Math.min(clamp01(lt / 0.45f), 1f - clamp01((lt - (dur - 0.35f)) / 0.35f));
        int dy = Math.round((1f - easeOutCubic(clamp01(lt / 0.65f))) * 24f);

        Composite oc = g.getComposite();
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, Math.max(0f, alpha)));

        drawGoldPillBadge(g, W / 2, 158 + dy, spec.hookBadge(), 22);

        Font h1 = fitFont(g, FONT_DEVA, Font.BOLD, 58, 42, spec.hookLine1(), W - 96);
        g.setFont(h1);
        drawShadowCentered(g, spec.hookLine1(), W / 2, 274 + dy, KARPURA_IVORY);

        Font h2 = fitFont(g, FONT_DEVA, Font.BOLD, 58, 42, spec.hookLine2(), W - 96);
        g.setFont(h2);
        drawShadowCentered(g, spec.hookLine2(), W / 2, 344 + dy, BRIGHT_GOLD);

        Font sub = fitFont(g, FONT_DEVA, Font.BOLD, 29, 21, spec.hookSubtitle(), W - 96);
        g.setFont(sub);
        drawShadowCentered(g, spec.hookSubtitle(), W / 2, 400 + dy, new Color(0xFF, 0xEC, 0xC8));

        int cx = 60, cw = 880, cy = 1446, ch = 122;
        RoundRectangle2D.Float card = new RoundRectangle2D.Float(cx, cy, cw, ch, 28f, 28f);
        g.setPaint(new GradientPaint(cx, cy, new Color(26, 18, 13, 224), cx, cy + ch, new Color(16, 11, 8, 236)));
        g.fill(card);
        g.setStroke(new BasicStroke(2.0f));
        g.setColor(new Color(216, 175, 82, 175));
        g.draw(card);

        g.setFont(new Font(FONT_DEVA, Font.BOLD, 28));
        g.setColor(KARPURA_IVORY);
        drawCentered(g, "अगले २० सेकंड साथ जुड़ें — अभी शांति महसूस करें", cx + cw / 2, cy + 54);
        Font shF = fitFont(g, FONT_DEVA, Font.PLAIN, 23, 18, spec.saveHint(), cw - 48);
        g.setFont(shF);
        g.setColor(BRIGHT_GOLD);
        drawCentered(g, spec.saveHint(), cx + cw / 2, cy + 94);

        g.setComposite(oc);
    }

    private static void drawGuidedBreathingOverlay(Graphics2D g, DayValueSpec spec, BeatRange b2, float t) {
        float lt = t - b2.start();
        float dur = b2.end() - b2.start();
        float alpha = Math.min(clamp01(lt / 0.35f), 1f - clamp01((lt - (dur - 0.30f)) / 0.30f));
        int dy = Math.round((1f - easeOutCubic(clamp01(lt / 0.45f))) * 18f);

        Composite oc = g.getComposite();
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, Math.max(0f, alpha)));

        drawGoldPillBadge(g, W / 2, 156 + dy, spec.step1Pill(), 22);
        Font tf = fitFont(g, FONT_DEVA, Font.BOLD, 50, 34, spec.step1Title(), W - 96);
        g.setFont(tf);
        drawShadowCentered(g, spec.step1Title(), W / 2, 266 + dy, KARPURA_IVORY);
        drawStepDots(g, 1, 296 + dy);

        int bx = 60, bw = 880, by = 1384, bh = 196;
        RoundRectangle2D.Float panel = new RoundRectangle2D.Float(bx, by, bw, bh, 32f, 32f);
        g.setPaint(new GradientPaint(bx, by, new Color(24, 17, 13, 235), bx, by + bh, new Color(15, 11, 9, 245)));
        g.fill(panel);
        g.setStroke(new BasicStroke(2.2f));
        g.setColor(SACRED_GOLD);
        g.draw(panel);

        float inhaleDur = Math.min(3.15f, dur * 0.56f);
        boolean inhaling = lt < inhaleDur;
        float breathFrac = inhaling
            ? easeInOutSine(lt / inhaleDur)
            : 1f - easeInOutSine((lt - inhaleDur) / Math.max(0.5f, dur - inhaleDur));

        float orbCx = bx + 114, orbCy = by + bh / 2f;
        float orbR = 30f + breathFrac * 36f;

        g.setPaint(new RadialGradientPaint(
            new Point2D.Float(orbCx, orbCy), orbR * 1.45f,
            new float[]{0f, 0.55f, 1f},
            new Color[]{new Color(255, 245, 200, 210), new Color(255, 195, 75, 115), new Color(216, 145, 45, 0)}
        ));
        g.fill(new Ellipse2D.Float(orbCx - orbR * 1.45f, orbCy - orbR * 1.45f, orbR * 2.9f, orbR * 2.9f));

        g.setStroke(new BasicStroke(3.0f));
        g.setColor(BRIGHT_GOLD);
        g.draw(new Ellipse2D.Float(orbCx - orbR, orbCy - orbR, orbR * 2, orbR * 2));
        g.setColor(new Color(255, 250, 230, 190));
        g.fill(new Ellipse2D.Float(orbCx - orbR * 0.42f, orbCy - orbR * 0.42f, orbR * 0.84f, orbR * 0.84f));

        int tx = bx + 220;
        g.setFont(new Font(FONT_DEVA, Font.BOLD, 37));
        g.setColor(inhaling ? BRIGHT_GOLD : KARPURA_IVORY);
        g.drawString(inhaling ? "गहरी सांस अंदर लें..." : "धीरे-धीरे सांस छोड़ें...", tx, by + 72);

        String subLine = inhaling ? spec.breatheInPrompt() : "मन के सारे विचार शांत होने दें";
        Font sf = fitFont(g, FONT_DEVA, Font.BOLD, 25, 19, subLine, bw - 250);
        g.setFont(sf);
        g.setColor(new Color(0xFF, 0xEC, 0xC6));
        g.drawString(subLine, tx, by + 118);

        int barX = tx, barY = by + 148, barW = bw - 260, barH = 12;
        g.setColor(new Color(255, 253, 248, 45));
        g.fill(new RoundRectangle2D.Float(barX, barY, barW, barH, 6f, 6f));
        g.setColor(BRIGHT_GOLD);
        g.fill(new RoundRectangle2D.Float(barX, barY, Math.max(12f, barW * breathFrac), barH, 6f, 6f));

        g.setComposite(oc);
    }

    private static void drawWisdomStepOverlay(
        Graphics2D g, BeatRange br, float t, int stepNum,
        String pillText, String title, String quoteLine1, String quoteLine2
    ) {
        float lt = t - br.start();
        float dur = br.end() - br.start();
        float alpha = Math.min(clamp01(lt / 0.35f), 1f - clamp01((lt - (dur - 0.30f)) / 0.30f));
        int dy = Math.round((1f - easeOutCubic(clamp01(lt / 0.45f))) * 18f);

        Composite oc = g.getComposite();
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, Math.max(0f, alpha)));

        drawGoldPillBadge(g, W / 2, 156 + dy, pillText, 22);
        Font tf = fitFont(g, FONT_DEVA, Font.BOLD, 50, 32, title, W - 96);
        g.setFont(tf);
        drawShadowCentered(g, title, W / 2, 266 + dy, KARPURA_IVORY);
        drawStepDots(g, stepNum, 296 + dy);

        int bx = 60, bw = 880, by = 1418, bh = 166;
        RoundRectangle2D.Float card = new RoundRectangle2D.Float(bx, by, bw, bh, 30f, 30f);
        g.setPaint(new GradientPaint(bx, by, new Color(25, 17, 12, 232), bx, by + bh, new Color(15, 10, 8, 244)));
        g.fill(card);
        g.setStroke(new BasicStroke(2.2f));
        g.setColor(SACRED_GOLD);
        g.draw(card);

        g.setColor(BRIGHT_GOLD);
        g.fill(new RoundRectangle2D.Float(bx + bw / 2f - 48, by + 18, 96, 5, 5, 5));

        Font qf1 = fitFont(g, FONT_DEVA, Font.BOLD, 30, 22, quoteLine1, bw - 60);
        g.setFont(qf1);
        g.setColor(KARPURA_IVORY);
        drawCentered(g, quoteLine1, bx + bw / 2, by + 80);

        Font qf2 = fitFont(g, FONT_DEVA, Font.BOLD, 30, 22, quoteLine2, bw - 60);
        g.setFont(qf2);
        g.setColor(BRIGHT_GOLD);
        drawCentered(g, quoteLine2, bx + bw / 2, by + 128);

        g.setComposite(oc);
    }

    // =========================================================================
    // BEAT 5A — WARM CONTEXTUAL BRIDGE (GROUNDED LIVE DEITY SANCTUM IN PHONE!)
    // =========================================================================
    private static void renderSoftPhoneBridge(Graphics2D g, DayValueSpec spec, float lt, float globalT) throws IOException {
        g.setPaint(new GradientPaint(0, 0, OBSIDIAN_UMBER, 0, H, new Color(0x1D, 0x13, 0x0C)));
        g.fillRect(0, 0, W, H);

        g.setPaint(new RadialGradientPaint(
            new Point2D.Float(W / 2f, 880f), 580f,
            new float[]{0f, 0.55f, 1f},
            new Color[]{new Color(216, 175, 82, 95), new Color(216, 120, 32, 34), new Color(13, 11, 10, 0)}
        ));
        g.fillRect(0, 0, W, H);

        float slide = easeOutCubic(clamp01(lt / 0.50f));
        int dy = Math.round((1f - slide) * 24f);

        drawGoldPillBadge(g, W / 2, 162 + dy, spec.bridgeBadge(), 23);
        Font b1f = fitFont(g, FONT_DEVA, Font.BOLD, 54, 38, spec.bridgeLine1(), W - 96);
        g.setFont(b1f);
        drawShadowCentered(g, spec.bridgeLine1(), W / 2, 276 + dy, KARPURA_IVORY);
        Font b2f = fitFont(g, FONT_DEVA, Font.BOLD, 54, 38, spec.bridgeLine2(), W - 96);
        g.setFont(b2f);
        drawShadowCentered(g, spec.bridgeLine2(), W / 2, 344 + dy, BRIGHT_GOLD);

        int pw = 490, ph = 910;
        int px = 255;
        int py = Math.round(405 + (1f - slide) * 45 + (float) Math.sin(lt * 2.2) * 6f);

        g.setColor(new Color(0, 0, 0, 165));
        g.fill(new RoundRectangle2D.Float(px + 14, py + 20, pw, ph, 52f, 52f));

        RoundRectangle2D.Float bezel = new RoundRectangle2D.Float(px, py, pw, ph, 50f, 50f);
        g.setColor(new Color(0x1A, 0x15, 0x12));
        g.fill(bezel);
        g.setStroke(new BasicStroke(3.6f));
        g.setColor(SACRED_GOLD);
        g.draw(bezel);

        int pad = 13;
        int sw = pw - pad * 2, sh = ph - pad * 2;
        BufferedImage miniScreen = new BufferedImage(sw, sh, BufferedImage.TYPE_INT_RGB);
        Graphics2D mg = miniScreen.createGraphics();
        configureQuality(mg);
        mg.setColor(OBSIDIAN_UMBER);
        mg.fillRect(0, 0, sw, sh);
        Graphics2D mSub = (Graphics2D) mg.create();
        int topShift = spec.bigIdolShrine() ? 32 : 18;
        mSub.translate(0, topShift);
        renderGroundedAltar(
            mSub, sw, sh - topShift, 1.03f, globalT, spec,
            true, 5, true, -1f,
            (lt % 3.6f) / 3.6f, 0.9f, lt * 1.15f, 0f, 0f, 0f, 0.80f
        );
        mSub.dispose();
        mg.setPaint(new GradientPaint(0, 0, OBSIDIAN_UMBER, 0, 68, new Color(13, 11, 10, 0)));
        mg.fillRect(0, 0, sw, 68);
        mg.setPaint(new GradientPaint(0, sh - 160, new Color(13, 11, 10, 0), 0, sh, new Color(13, 11, 10, 235)));
        mg.fillRect(0, sh - 160, sw, 160);
        RoundRectangle2D.Float miniDock = new RoundRectangle2D.Float(22, sh - 92, sw - 44, 68, 22f, 22f);
        mg.setColor(new Color(255, 252, 245, 238));
        mg.fill(miniDock);
        Font mdF = fitFont(mg, FONT_DEVA, Font.BOLD, 22, 16, spec.phoneDockLabel(), sw - 70);
        mg.setFont(mdF);
        mg.setColor(RITUAL_INK);
        drawCentered(mg, spec.phoneDockLabel(), sw / 2, sh - 50);
        mg.dispose();

        Shape clip = new RoundRectangle2D.Float(px + pad, py + pad, sw, sh, 38f, 38f);
        Shape prevClip = g.getClip();
        g.setClip(clip);
        g.drawImage(miniScreen, px + pad, py + pad, null);
        g.setColor(new Color(14, 12, 11));
        g.fill(new Ellipse2D.Float(px + pw / 2f - 9, py + pad + 12, 18, 18));
        g.setClip(prevClip);

        int cx = 60, cw = 880, cy = 1368, ch = 170;
        RoundRectangle2D.Float bar = new RoundRectangle2D.Float(cx, cy, cw, ch, 30f, 30f);
        g.setPaint(new GradientPaint(cx, cy, new Color(255, 253, 248, 244), cx, cy + ch, new Color(245, 234, 212, 244)));
        g.fill(bar);
        g.setStroke(new BasicStroke(2.2f));
        g.setColor(SACRED_GOLD);
        g.draw(bar);

        BufferedImage icon = loadPlayAsset("icon_512x512.png");
        drawRoundedImage(g, icon, cx + 26, cy + 25, 120, 120, 26f);

        int tx = cx + 170;
        g.setFont(new Font(FONT_DEVA, Font.BOLD, 36));
        g.setColor(RITUAL_INK);
        g.drawString("पवित्र मंदिर (Pavitra Mandir)", tx, cy + 68);

        g.setFont(new Font(FONT_DEVA, Font.BOLD, 24));
        g.setColor(new Color(0x88, 0x54, 0x16));
        g.drawString("१००% निशुल्क  •  ०% विज्ञापन (No Ads)  •  ९ देवी-देवता", tx, cy + 108);

        g.setFont(new Font(FONT_DEVA, Font.PLAIN, 22));
        g.setColor(PLAY_GREEN);
        g.drawString("माता-पिता के लिए सरल • बड़े स्पष्ट हिंदी बटन", tx, cy + 144);
    }

    // =========================================================================
    // BEAT 5B — GENTLE, CLASSY PAVITRA MANDIR DOWNLOAD NUDGE & BLESSING
    // =========================================================================
    private static void renderGentleDownloadNudge(Graphics2D g, DayValueSpec spec, float et) throws IOException {
        g.setPaint(new GradientPaint(0, 0, new Color(0x0B, 0x09, 0x08), 0, H, new Color(0x1E, 0x13, 0x0B)));
        g.fillRect(0, 0, W, H);

        float pulse = 0.90f + 0.10f * (float) Math.sin(et * 3.0);
        g.setPaint(new RadialGradientPaint(
            new Point2D.Float(W / 2f, 380f), 430f * pulse,
            new float[]{0f, 0.55f, 1f},
            new Color[]{new Color(255, 204, 88, 122), new Color(216, 130, 34, 46), new Color(13, 11, 10, 0)}
        ));
        g.fillRect(0, 0, W, 900);

        for (int e = 0; e < 16; e++) {
            float ey = 1720f - (((et * (75f + (e % 4) * 22f)) + e * 127f) % 1620f);
            float ex = 70f + ((e * 181f) % 940f) + (float) Math.sin(et * 2.0 + e) * 16f;
            float er = 2.4f + (e % 3) * 1.4f;
            g.setColor(new Color(255, 224, 130, 75 + (e % 4) * 20));
            g.fill(new Ellipse2D.Float(ex, ey, er * 2, er * 2));
        }

        drawGoldPillBadge(g, W / 2, 162, "१००% निशुल्क और विज्ञापन-मुक्त  •  FREE & AD-FREE", 22);

        float sc = 0.85f + 0.15f * easeOutCubic(clamp01(et / 0.45f));
        BufferedImage icon = loadPlayAsset("icon_512x512.png");
        int iconS = Math.round(186 * sc);
        int ix = (W - iconS) / 2, iy = 242 + (186 - iconS) / 2;
        g.setStroke(new BasicStroke(4f));
        g.setColor(new Color(255, 220, 120, 175));
        g.draw(new RoundRectangle2D.Float(ix - 6, iy - 6, iconS + 12, iconS + 12, 42f, 42f));
        drawRoundedImage(g, icon, ix, iy, iconS, iconS, 38f);

        g.setFont(new Font(FONT_DEVA, Font.BOLD, 58));
        drawShadowCentered(g, "पवित्र मंदिर", W / 2, 502, KARPURA_IVORY);

        g.setFont(new Font(FONT_LATIN, Font.BOLD, 30));
        drawShadowCentered(g, "Pavitra Mandir: Puja & Aarti", W / 2, 548, BRIGHT_GOLD);

        float cardIn = easeOutCubic(clamp01((et - 0.12f) / 0.45f));
        int cardX = 60, cardW = 880, cardY = Math.round(602 + (1f - cardIn) * 32), cardH = 496;
        Composite oc = g.getComposite();
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, cardIn));

        g.setColor(new Color(0, 0, 0, 125));
        g.fill(new RoundRectangle2D.Float(cardX + 8, cardY + 14, cardW, cardH, 34f, 34f));

        RoundRectangle2D.Float playCard = new RoundRectangle2D.Float(cardX, cardY, cardW, cardH, 34f, 34f);
        g.setColor(new Color(0xFF, 0xFE, 0xFB));
        g.fill(playCard);
        g.setStroke(new BasicStroke(2.8f));
        g.setColor(SACRED_GOLD);
        g.draw(playCard);

        drawPlayStoreTriangle(g, cardX + 50, cardY + 52, 32);
        g.setFont(new Font(FONT_DEVA, Font.BOLD, 28));
        g.setColor(new Color(0x3C, 0x40, 0x43));
        g.drawString("Google Play Store पर सर्च करें", cardX + 92, cardY + 62);

        int sbX = cardX + 34, sbY = cardY + 100, sbW = cardW - 68, sbH = 88;
        RoundRectangle2D.Float sb = new RoundRectangle2D.Float(sbX, sbY, sbW, sbH, 44f, 44f);
        g.setColor(new Color(0xF1, 0xF3, 0xF4));
        g.fill(sb);
        g.setStroke(new BasicStroke(2.2f));
        g.setColor(PLAY_GREEN);
        g.draw(sb);
        drawSearchIcon(g, sbX + 46, sbY + 44, 15, new Color(0x5F, 0x63, 0x68));

        String fullQ = "Pavitra Mandir";
        int chars = et < 0.25f ? 0 : Math.min(fullQ.length(), 1 + (int) ((et - 0.25f) / 0.095f));
        String shown = fullQ.substring(0, chars);
        g.setFont(new Font(FONT_LATIN, Font.BOLD, 34));
        g.setColor(new Color(0x1F, 0x1F, 0x1F));
        g.drawString(shown, sbX + 86, sbY + 56);
        if (et < 2.2f && ((int) (et * 4f) % 2 == 0)) {
            int curX = sbX + 90 + g.getFontMetrics().stringWidth(shown);
            g.setColor(PLAY_GREEN);
            g.fillRect(curX, sbY + 22, 3, 44);
        }

        int chkY = cardY + 220;
        String[] checks = {"निशुल्क (Free)", "०% विज्ञापन", "९ देवी-देवता"};
        g.setFont(new Font(FONT_DEVA, Font.BOLD, 24));
        int gap = 18, totalW = 0;
        int[] cws = new int[checks.length];
        for (int i = 0; i < checks.length; i++) {
            cws[i] = g.getFontMetrics().stringWidth(checks[i]) + 68;
            totalW += cws[i];
        }
        totalW += gap * (checks.length - 1);
        int cx = cardX + (cardW - totalW) / 2;
        for (int i = 0; i < checks.length; i++) {
            RoundRectangle2D.Float pill = new RoundRectangle2D.Float(cx, chkY, cws[i], 50, 25f, 25f);
            g.setColor(new Color(0xF6, 0xF0, 0xE2));
            g.fill(pill);
            drawCheckCircleIcon(g, cx + 24, chkY + 25, 13, PLAY_GREEN, Color.WHITE);
            g.setColor(RITUAL_INK);
            g.drawString(checks[i], cx + 46, chkY + 34);
            cx += cws[i] + gap;
        }

        int ibX = cardX + 34, ibY = cardY + 302, ibW = cardW - 68, ibH = 98;
        float btnPulse = 1f + 0.014f * (float) Math.sin(et * 4.5);
        AffineTransform oldTx = g.getTransform();
        g.translate(ibX + ibW / 2.0, ibY + ibH / 2.0);
        g.scale(btnPulse, btnPulse);
        g.translate(-(ibX + ibW / 2.0), -(ibY + ibH / 2.0));
        RoundRectangle2D.Float btn = new RoundRectangle2D.Float(ibX, ibY, ibW, ibH, 49f, 49f);
        g.setPaint(new GradientPaint(ibX, ibY, PLAY_GREEN, ibX + ibW, ibY + ibH, new Color(0x01, 0x6B, 0x4B)));
        g.fill(btn);
        g.setFont(new Font(FONT_DEVA, Font.BOLD, 34));
        g.setColor(Color.WHITE);
        drawCentered(g, "निशुल्क डाउनलोड करें  •  Free on Play Store", ibX + ibW / 2, ibY + 61);
        g.setTransform(oldTx);

        g.setFont(new Font(FONT_DEVA, Font.BOLD, 23));
        g.setColor(new Color(0x5F, 0x63, 0x68));
        drawCentered(g, "सीधा डाउनलोड लिंक पहले कमेंट (Pinned Comment) में भी है", cardX + cardW / 2, cardY + 452);

        g.setComposite(oc);

        int fy = 1146, fh = 290;
        RoundRectangle2D.Float foot = new RoundRectangle2D.Float(cardX, fy, cardW, fh, 30f, 30f);
        g.setPaint(new GradientPaint(cardX, fy, new Color(34, 21, 14, 235), cardX, fy + fh, new Color(20, 12, 9, 245)));
        g.fill(foot);
        g.setStroke(new BasicStroke(2.2f));
        g.setColor(SACRED_GOLD);
        g.draw(foot);

        g.setFont(new Font(FONT_DEVA, Font.BOLD, 30));
        g.setColor(KARPURA_IVORY);
        drawCentered(g, "यह शांति अपने परिवार व प्रियजनों संग शेयर करें", cardX + cardW / 2, fy + 66);

        Font bdf = fitFont(g, FONT_DEVA, Font.PLAIN, 24, 19, spec.blessingDayLine(), cardW - 60);
        g.setFont(bdf);
        g.setColor(SANDALWOOD_DUST);
        drawCentered(g, spec.blessingDayLine(), cardX + cardW / 2, fy + 114);

        RoundRectangle2D.Float mantraPill = new RoundRectangle2D.Float(cardX + 76, fy + 148, cardW - 152, 62, 31f, 31f);
        g.setColor(new Color(216, 175, 82, 46));
        g.fill(mantraPill);
        g.setStroke(new BasicStroke(1.8f));
        g.setColor(BRIGHT_GOLD);
        g.draw(mantraPill);
        String mpText = "कमेंट में श्रद्धा से लिखें — \"" + spec.commentMantra() + "\"";
        Font mpf = fitFont(g, FONT_DEVA, Font.BOLD, 30, 22, mpText, cardW - 180);
        g.setFont(mpf);
        g.setColor(BRIGHT_GOLD);
        drawCentered(g, mpText, cardX + cardW / 2, fy + 189);

        float bounce = (float) Math.abs(Math.sin(et * 4.2)) * 10f;
        drawDownChevron(g, cardX + cardW / 2, Math.round(fy + 244 + bounce), 17, BRIGHT_GOLD);
    }

    // =========================================================================
    // Timeline Parser & Shared Drawing Utilities
    // =========================================================================
    private static Timeline parseTimeline(File f) throws IOException {
        String s = Files.readString(f.toPath(), StandardCharsets.UTF_8);
        Matcher mTot = Pattern.compile("\"total_duration\"\\s*:\\s*([0-9.]+)").matcher(s);
        if (!mTot.find()) throw new IOException("Missing total_duration in " + f);
        float total = Float.parseFloat(mTot.group(1));

        Map<String, BeatRange> map = new LinkedHashMap<>();
        Pattern bp = Pattern.compile(
            "\"id\"\\s*:\\s*\"([^\"]+)\".*?\"beat_start\"\\s*:\\s*([0-9.]+).*?\"beat_end\"\\s*:\\s*([0-9.]+)",
            Pattern.DOTALL
        );
        Matcher mb = bp.matcher(s);
        while (mb.find()) {
            map.put(mb.group(1), new BeatRange(mb.group(1), Float.parseFloat(mb.group(2)), Float.parseFloat(mb.group(3))));
        }
        return new Timeline(total, map);
    }

    private static void drawStepDots(Graphics2D g, int activeStep1Based, int y) {
        int barW = 240, barX = (W - barW) / 2;
        for (int i = 0; i < 3; i++) {
            int sx = barX + i * 85;
            g.setColor((i + 1) <= activeStep1Based ? BRIGHT_GOLD : new Color(255, 253, 248, 70));
            g.fill(new RoundRectangle2D.Float(sx, y, 70, 7, 7, 7));
        }
    }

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
        g.setColor(HONEY_SAFFRON);
        g.fill(new Ellipse2D.Float(px + 18, topY + ph / 2f - 5, 10, 10));
        g.setColor(new Color(0xFF, 0xEC, 0xB3));
        g.drawString(text, px + 38, topY + 32);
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
        float x0 = cx - s * 0.45f, y0 = cy - s * 0.52f;
        float x1 = cx + s * 0.55f, y1 = cy;
        float x2 = cx - s * 0.45f, y2 = cy + s * 0.52f;
        float mx = cx + s * 0.08f, my = cy;
        Path2D.Float b = new Path2D.Float(); b.moveTo(x0, y0); b.lineTo(mx, my); b.lineTo(x2, y2); b.closePath();
        g.setColor(new Color(0x42, 0x85, 0xF4)); g.fill(b);
        Path2D.Float gr = new Path2D.Float(); gr.moveTo(x0, y0); gr.lineTo(x1, y1); gr.lineTo(mx, my); gr.closePath();
        g.setColor(new Color(0x34, 0xA8, 0x53)); g.fill(gr);
        Path2D.Float r = new Path2D.Float(); r.moveTo(x2, y2); r.lineTo(mx, my); r.lineTo(x1, y1); r.closePath();
        g.setColor(new Color(0xEA, 0x43, 0x35)); g.fill(r);
        Path2D.Float y = new Path2D.Float(); y.moveTo(mx, my); y.lineTo(x1, y1); y.lineTo(mx + (x1 - mx) * 0.35f, cy - s * 0.18f); y.closePath();
        g.setColor(new Color(0xFB, 0xBC, 0x04)); g.fill(y);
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
        float fx = cx + wx, hr = radius * 2.5f * sh;
        g.setPaint(new RadialGradientPaint(
            new Point2D.Float(fx, cy), hr,
            new float[]{0f, 0.35f, 0.70f, 1f},
            new Color[]{new Color(0xFF, 0xFD, 0xF8, 245), new Color(0xFF, 0xC1, 0x07, 212), new Color(0xFF, 0x6D, 0x00, 118), new Color(0xFF, 0x9E, 0x2C, 0)}
        ));
        g.fill(new Ellipse2D.Float(fx - hr, cy - hr, hr * 2f, hr * 2f));
        Path2D.Float fl = new Path2D.Float();
        float fw = radius * 0.52f, fh = radius * 1.18f * sh;
        fl.moveTo(fx + wx * 0.4f, cy - fh);
        fl.curveTo(fx + fw, cy - fh * 0.2f, fx + fw * 0.9f, cy + fh * 0.55f, cx, cy + fh * 0.65f);
        fl.curveTo(fx - fw * 0.9f, cy + fh * 0.55f, fx - fw, cy - fh * 0.2f, fx + wx * 0.4f, cy - fh);
        fl.closePath();
        g.setColor(new Color(0xFF, 0xDF, 0x70)); g.fill(fl);
        g.setColor(KARPURA_IVORY); g.fill(new Ellipse2D.Float(cx - fw * 0.35f, cy - fh * 0.25f, fw * 0.70f, fh * 0.65f));
    }

    private static void drawAnimatedIncenseSmoke(Graphics2D g, float x, float y, float u, float t) {
        g.setStroke(new BasicStroke(Math.max(2.2f, u * 0.0032f), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        for (int i = 0; i < 2; i++) {
            float sway = (float) Math.sin(t * 2.0 + i * 1.8) * u * 0.012f;
            float dx = (i == 0 ? -1 : 1) * u * 0.007f;
            Path2D.Float wisp = new Path2D.Float();
            wisp.moveTo(x + dx, y);
            wisp.curveTo(x + dx - u * 0.016f + sway, y - u * 0.050f, x + dx + u * 0.020f - sway, y - u * 0.105f, x + dx - u * 0.005f + sway * 1.3f, y - u * 0.165f);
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
        g.setColor(new Color(0, 0, 0, 220));
        drawCentered(g, text, cx, baselineY + 4);
        g.setColor(fg);
        drawCentered(g, text, cx, baselineY);
    }

    private static void drawCentered(Graphics2D g, String text, int cx, int baselineY) {
        g.drawString(text, cx - g.getFontMetrics().stringWidth(text) / 2, baselineY);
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

    private static float clamp01(float v) { return Math.max(0f, Math.min(1f, v)); }
    private static float smoothstep(float t) { float x = clamp01(t); return x * x * (3f - 2f * x); }
    private static float easeOutCubic(float t) { float i = 1f - clamp01(t); return 1f - i * i * i; }
    private static float easeInOutSine(float t) { return (float) (-(Math.cos(Math.PI * clamp01(t)) - 1.0) / 2.0); }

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
        if (!f.exists() && relPath.endsWith(".png")) f = new File(SHRINE_DIR, relPath.substring(0, relPath.length() - 4) + ".webp");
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

    private static BufferedImage readRasterImage(File f) throws IOException {
        BufferedImage direct = ImageIO.read(f);
        if (direct != null) return direct;
        File tmpPng = File.createTempFile("val_webp_", ".png");
        try {
            Process p = new ProcessBuilder("dwebp", "-quiet", f.getAbsolutePath(), "-o", tmpPng.getAbsolutePath())
                .redirectErrorStream(true).start();
            if (p.waitFor() != 0) throw new IOException("dwebp failed for " + f);
            return ImageIO.read(tmpPng);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("Interrupted decoding " + f, e);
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
                    if (x < minX) minX = x; if (x > maxX) maxX = x;
                    if (y < minY) minY = y; if (y > maxY) maxY = y;
                }
            }
        }
        return (maxX < minX || maxY < minY) ? src : src.getSubimage(minX, minY, maxX - minX + 1, maxY - minY + 1);
    }

    private static void drawSprite(
        Graphics2D g, BufferedImage bmp, float cxFrac, float cyFrac, float widthFrac,
        float imageWidth, float leftOffset, boolean bottomAligned, float rotDeg, float alpha
    ) {
        float aspect = (float) bmp.getHeight() / Math.max(1f, bmp.getWidth());
        float pw = imageWidth * widthFrac, ph = pw * aspect;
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
