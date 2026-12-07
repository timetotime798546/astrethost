package com.mcqslidecreator.app;

import java.util.ArrayList;
import java.util.List;

public class SlideTemplate {
    private int id;
    private String name;
    private int canvasBgColor;
    private int headerBgColor;
    private int headerTextColor;
    private int badgeBgColor;
    private int badgeTextColor;
    private int cardBgColor;
    private int cardBorderColor;
    private int questionTextColor;
    private int optionBgColor;
    private int optionBorderColor;
    private int optionTextColor;
    private int correctOptionBgColor;
    private int correctOptionBorderColor;
    private int correctOptionTextColor;

    public SlideTemplate(int id, String name, int canvasBgColor, int headerBgColor, int headerTextColor,
                         int badgeBgColor, int badgeTextColor, int cardBgColor, int cardBorderColor,
                         int questionTextColor, int optionBgColor, int optionBorderColor, int optionTextColor,
                         int correctOptionBgColor, int correctOptionBorderColor, int correctOptionTextColor) {
        this.id = id;
        this.name = name;
        this.canvasBgColor = canvasBgColor;
        this.headerBgColor = headerBgColor;
        this.headerTextColor = headerTextColor;
        this.badgeBgColor = badgeBgColor;
        this.badgeTextColor = badgeTextColor;
        this.cardBgColor = cardBgColor;
        this.cardBorderColor = cardBorderColor;
        this.questionTextColor = questionTextColor;
        this.optionBgColor = optionBgColor;
        this.optionBorderColor = optionBorderColor;
        this.optionTextColor = optionTextColor;
        this.correctOptionBgColor = correctOptionBgColor;
        this.correctOptionBorderColor = correctOptionBorderColor;
        this.correctOptionTextColor = correctOptionTextColor;
    }

    public static List<SlideTemplate> getAllTemplates() {
        List<SlideTemplate> templates = new ArrayList<>();
        
        // 0: Light Minimalist (Ref: White/Grey card, Emerald badges, Maroon/Dark Q text)
        templates.add(new SlideTemplate(
                0, "Light Minimalist",
                0xFFF4F6F9, // canvasBg
                0xFF2E7D32, // headerBg (Emerald)
                0xFFFFFFFF, // headerText
                0xFFFF6F00, // badgeBg (Amber/Orange)
                0xFFFFFFFF, // badgeText
                0xFFFFFFFF, // cardBg
                0xFFE0E0E0, // cardBorder
                0xFF880E4F, // questionText (Crimson/Maroon)
                0xFFF8F9FA, // optionBg
                0xFFD6D8DB, // optionBorder
                0xFF212529, // optionText
                0xFFE8F5E9, // correctBg
                0xFF2E7D32, // correctBorder
                0xFF1B5E20  // correctText
        ));

        // 1: Navy Educational (Dark Navy background, Yellow Q text, Clean White card)
        templates.add(new SlideTemplate(
                1, "Navy Educational",
                0xFF0F172A, // canvasBg (Dark Navy)
                0xFF1E293B, // headerBg
                0xFFF8FAFC, // headerText
                0xFF0284C7, // badgeBg (Sky Blue)
                0xFFFFFFFF, // badgeText
                0xFFFFFFFF, // cardBg
                0xFFCBD5E1, // cardBorder
                0xFF0F172A, // questionText
                0xFFF1F5F9, // optionBg
                0xFFCBD5E1, // optionBorder
                0xFF334155, // optionText
                0xFFDCFCE7, // correctBg
                0xFF16A34A, // correctBorder
                0xFF14532D  // correctText
        ));

        // 2: Emerald Exam (Emerald theme, Warm container)
        templates.add(new SlideTemplate(
                2, "Emerald Exam",
                0xFFE6F4EA, // canvasBg
                0xFF064E3B, // headerBg
                0xFFECFDF5, // headerText
                0xFF047857, // badgeBg
                0xFFFFFFFF, // badgeText
                0xFFFFFFFF, // cardBg
                0xFFA7F3D0, // cardBorder
                0xFF065F46, // questionText
                0xFFF0FDF4, // optionBg
                0xFFA7F3D0, // optionBorder
                0xFF064E3B, // optionText
                0xFFD1FAE5, // correctBg
                0xFF059669, // correctBorder
                0xFF064E3B  // correctText
        ));

        // 3: Crimson Classroom (Deep Crimson theme, High contrast)
        templates.add(new SlideTemplate(
                3, "Crimson Classroom",
                0xFFFFF1F2, // canvasBg
                0xFF9F1239, // headerBg
                0xFFFFFFFF, // headerText
                0xFFBE123C, // badgeBg
                0xFFFFFFFF, // badgeText
                0xFFFFFFFF, // cardBg
                0xFFFECDD3, // cardBorder
                0xFF881337, // questionText
                0xFFFFF1F2, // optionBg
                0xFFFECDD3, // optionBorder
                0xFF4C0519, // optionText
                0xFFDCFCE7, // correctBg
                0xFF15803D, // correctBorder
                0xFF14532D  // correctText
        ));

        // 4: Sunset Modern (Warm Amber & Dark Charcoal)
        templates.add(new SlideTemplate(
                4, "Sunset Modern",
                0xFFFFFBEB, // canvasBg
                0xFFD97706, // headerBg
                0xFFFFFFFF, // headerText
                0xFFB45309, // badgeBg
                0xFFFFFFFF, // badgeText
                0xFFFFFFFF, // cardBg
                0xFFFDE68A, // cardBorder
                0xFF78350F, // questionText
                0xFFFEF3C7, // optionBg
                0xFFFDE68A, // optionBorder
                0xFF451A03, // optionText
                0xFFDCFCE7, // correctBg
                0xFF16A34A, // correctBorder
                0xFF14532D  // correctText
        ));

        return templates;
    }

    public static SlideTemplate getTemplateById(int id) {
        List<SlideTemplate> list = getAllTemplates();
        for (SlideTemplate t : list) {
            if (t.getId() == id) {
                return t;
            }
        }
        return list.get(0);
    }

    public int getId() { return id; }
    public String getName() { return name; }
    public int getCanvasBgColor() { return canvasBgColor; }
    public int getHeaderBgColor() { return headerBgColor; }
    public int getHeaderTextColor() { return headerTextColor; }
    public int getBadgeBgColor() { return badgeBgColor; }
    public int getBadgeTextColor() { return badgeTextColor; }
    public int getCardBgColor() { return cardBgColor; }
    public int getCardBorderColor() { return cardBorderColor; }
    public int getQuestionTextColor() { return questionTextColor; }
    public int getOptionBgColor() { return optionBgColor; }
    public int getOptionBorderColor() { return optionBorderColor; }
    public int getOptionTextColor() { return optionTextColor; }
    public int getCorrectOptionBgColor() { return correctOptionBgColor; }
    public int getCorrectOptionBorderColor() { return correctOptionBorderColor; }
    public int getCorrectOptionTextColor() { return correctOptionTextColor; }
}