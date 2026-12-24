/*
 * Copyright (c) 2026 by Naohide Sano, All rights reserved.
 *
 * Programmed by Naohide Sano
 */

package vavi.games.minecraft.video;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.font.TextLayout;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import javax.imageio.ImageIO;

import vavi.games.minecraft.video.VideoScript.Slide;


/**
 * Draws slides and subtitles.
 *
 * @author <a href="mailto:umjammer@gmail.com">Naohide Sano</a> (nsano)
 * @version 0.00 2026-12-24 nsano initial version <br>
 */
class Painter {

    static final int SLIDE_WIDTH = 1280, SLIDE_HEIGHT = 720;

    private static final String HEADING = "Hiragino Sans W7", TEXT = "Hiragino Sans W5", MONO = "Menlo", SUBTITLE = "Hiragino Sans W8";

    private static Graphics2D graphics(BufferedImage image) {
        Graphics2D g = image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        return g;
    }

    /** breaks at the last punctuation in the line, otherwise anywhere but before punctuation */
    static List<String> wrap(String text, FontMetrics metrics, int width) {
        List<String> lines = new ArrayList<>();
        for (String paragraph : text.split("\n")) {
            String rest = paragraph;
            while (metrics.stringWidth(rest) > width) {
                int end = 1;
                while (end < rest.length() && metrics.stringWidth(rest.substring(0, end + 1)) <= width) end++;
                int cut = -1;
                for (int i = end; i > end / 5 && cut < 0; i--) {
                    if ("、。！？ 」".indexOf(rest.charAt(i - 1)) >= 0) cut = i;
                }
                if (cut < 0) {
                    cut = end;
                    while (cut > 1 && ("、。！？」ーっゃゅょァィゥェォッャュョ".indexOf(rest.charAt(cut)) >= 0
                            || isAscii(rest.charAt(cut)) && isAscii(rest.charAt(cut - 1)))) cut--;
                    if (cut == 1) cut = end;
                }
                lines.add(rest.substring(0, cut).strip());
                rest = rest.substring(cut).strip();
            }
            lines.add(rest);
        }
        return lines;
    }

    private static boolean isAscii(char c) {
        return c > ' ' && c < 0x7f;
    }

    static void slide(Slide slide, Path directory, Path png) throws IOException {
        BufferedImage image = new BufferedImage(SLIDE_WIDTH, SLIDE_HEIGHT, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = graphics(image);
        g.setPaint(new GradientPaint(0, 0, new Color(0x2a3a60), 0, SLIDE_HEIGHT, new Color(0x40588c)));
        g.fillRect(0, 0, SLIDE_WIDTH, SLIDE_HEIGHT);
        int y = 40;
        if (slide.title() != null) {
            g.setFont(new Font(HEADING, Font.PLAIN, 58));
            g.setColor(new Color(0xffd75e));
            for (String s : wrap(slide.title(), g.getFontMetrics(), SLIDE_WIDTH - 120)) {
                g.drawString(s, 60, y + 58);
                y += 74;
            }
            g.setColor(new Color(0xd04040));
            g.fillRect(60, y + 6, SLIDE_WIDTH - 120, 5);
            y += 40;
        }
        if (slide.image() != null) {
            BufferedImage picture = ImageIO.read(directory.resolve(slide.image()).toFile());
            boolean beside = slide.body() != null;
            int w = beside ? 620 : SLIDE_WIDTH - 120, h = SLIDE_HEIGHT - y - 40;
            double scale = Math.min((double) w / picture.getWidth(), (double) h / picture.getHeight());
            int pw = (int) (picture.getWidth() * scale), ph = (int) (picture.getHeight() * scale);
            int px = beside ? SLIDE_WIDTH - 60 - pw : (SLIDE_WIDTH - pw) / 2, py = y + (h - ph) / 2;
            if (picture.getWidth() < 200) { // pixel art
                g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
            }
            g.drawImage(picture, px, py, pw, ph, null);
            g.setColor(Color.white);
            g.setStroke(new BasicStroke(4));
            g.drawRect(px, py, pw, ph);
        }
        if (slide.body() != null) {
            int width = SLIDE_WIDTH - 130 - (slide.image() != null ? 640 : 0);
            g.setFont(new Font(TEXT, Font.PLAIN, 44));
            for (String item : slide.body()) {
                g.setColor(new Color(0xff8a8a));
                g.fillOval(64, y + 24, 16, 16);
                g.setColor(Color.white);
                for (String s : wrap(item, g.getFontMetrics(), width - 40)) {
                    g.drawString(s, 100, y + 48);
                    y += 60;
                }
                y += 16;
            }
        }
        if (slide.code() != null) {
            int size = 34;
            int height = slide.code().size() * (size + 12) + 40;
            g.setColor(new Color(0x0c1018));
            g.fillRoundRect(60, y, SLIDE_WIDTH - 120, height, 20, 20);
            y += 20;
            for (String s : slide.code()) {
                g.setFont(new Font(MONO, Font.PLAIN, size));
                if (g.getFont().canDisplayUpTo(s) >= 0) g.setFont(new Font(TEXT, Font.PLAIN, size - 4));
                g.setColor(s.strip().startsWith("#") || s.strip().startsWith("//") ? new Color(0x7fb070) : new Color(0xcfe3ff));
                g.drawString(s, 84, y + size);
                y += size + 12;
            }
        }
        g.dispose();
        ImageIO.write(image, "png", png.toFile());
    }

    /** height of the subtitle strip at the bottom of the video */
    static int subtitleHeight(int videoHeight) {
        return videoHeight * 26 / 100 / 2 * 2;
    }

    /** @param text null for an empty strip */
    static void subtitle(String text, String color, int width, int videoHeight, Path png) throws IOException {
        int height = subtitleHeight(videoHeight);
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        if (text != null) {
            Graphics2D g = graphics(image);
            int size = videoHeight * 62 / 1080;
            g.setFont(new Font(SUBTITLE, Font.PLAIN, size));
            List<String> lines = wrap(text, g.getFontMetrics(), width * 88 / 100);
            float lineHeight = size * 1.35f;
            float y = height - size * 0.75f - (lines.size() - 1) * lineHeight;
            for (String s : lines) {
                TextLayout layout = new TextLayout(s, g.getFont(), g.getFontRenderContext());
                Shape shape = layout.getOutline(AffineTransform.getTranslateInstance((width - layout.getAdvance()) / 2, y));
                g.setColor(Color.white);
                g.setStroke(new BasicStroke(size * 0.34f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.draw(shape);
                g.setColor(Color.decode(color));
                g.setStroke(new BasicStroke(size * 0.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.draw(shape);
                g.setColor(Color.white);
                g.fill(shape);
                y += lineHeight;
            }
            g.dispose();
        }
        ImageIO.write(image, "png", png.toFile());
    }
}
