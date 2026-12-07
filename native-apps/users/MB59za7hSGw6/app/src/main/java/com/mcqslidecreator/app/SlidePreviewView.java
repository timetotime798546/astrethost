package com.mcqslidecreator.app;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.text.Layout;
import android.text.StaticLayout;
import android.text.TextPaint;
import android.util.AttributeSet;
import android.view.View;

public class SlidePreviewView extends View {

    private SlidePage slidePage;
    private SlideTemplate template;
    private int pageNumber = 1;

    public SlidePreviewView(Context context) {
        super(context);
        init();
    }

    public SlidePreviewView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public SlidePreviewView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    private void init() {
        slidePage = new SlidePage();
        template = SlideTemplate.getTemplateById(0);
    }

    public void setSlideData(SlidePage page, int pageNumber) {
        this.slidePage = page;
        this.pageNumber = pageNumber;
        if (page != null) {
            this.template = SlideTemplate.getTemplateById(page.getTemplateId());
        }
        invalidate();
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int width = MeasureSpec.getSize(widthMeasureSpec);
        // Force 16:9 Aspect Ratio
        int height = (int) (width * 9.0f / 16.0f);
        setMeasuredDimension(width, height);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        if (getWidth() <= 0 || getHeight() <= 0 || slidePage == null || template == null) {
            return;
        }

        // Scale canvas from virtual 1920x1080 resolution to view dimensions
        float scale = (float) getWidth() / 1920.0f;
        canvas.save();
        canvas.scale(scale, scale);

        drawSlideToCanvas(canvas, slidePage, template, pageNumber);

        canvas.restore();
    }

    public static void drawSlideToCanvas(Canvas canvas, SlidePage page, SlideTemplate template, int pageNumber) {
        // Virtual Canvas Coordinates: 1920 x 1080

        // 1. Fill slide background
        Paint bgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        bgPaint.setColor(template.getCanvasBgColor());
        canvas.drawRect(0, 0, 1920, 1080, bgPaint);

        // 2. Header Bar Elements
        // Left Tag/Badge
        if (page.getSubjectTag() != null && !page.getSubjectTag().trim().isEmpty()) {
            Paint tagBg = new Paint(Paint.ANTI_ALIAS_FLAG);
            tagBg.setColor(template.getBadgeBgColor());
            RectF tagRect = new RectF(60, 35, 300, 105);
            canvas.drawRoundRect(tagRect, 18, 18, tagBg);

            Paint tagText = new Paint(Paint.ANTI_ALIAS_FLAG);
            tagText.setColor(template.getBadgeTextColor());
            tagText.setTextSize(34);
            tagText.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
            tagText.setTextAlign(Paint.Align.CENTER);
            canvas.drawText(page.getSubjectTag(), 180, 82, tagText);
        }

        // Center Title Banner
        if (page.getHeaderBanner() != null && !page.getHeaderBanner().trim().isEmpty()) {
            Paint bannerBg = new Paint(Paint.ANTI_ALIAS_FLAG);
            bannerBg.setColor(template.getHeaderBgColor());
            RectF bannerRect = new RectF(330, 35, 1590, 105);
            canvas.drawRoundRect(bannerRect, 18, 18, bannerBg);

            Paint bannerText = new Paint(Paint.ANTI_ALIAS_FLAG);
            bannerText.setColor(template.getHeaderTextColor());
            bannerText.setTextSize(32);
            bannerText.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
            bannerText.setTextAlign(Paint.Align.CENTER);

            String bannerStr = page.getHeaderBanner();
            if (bannerStr.length() > 55) {
                bannerStr = bannerStr.substring(0, 52) + "...";
            }
            canvas.drawText(bannerStr, 960, 81, bannerText);
        }

        // Right Logo / Channel Watermark
        if (page.getLogoText() != null && !page.getLogoText().trim().isEmpty()) {
            Paint logoBg = new Paint(Paint.ANTI_ALIAS_FLAG);
            logoBg.setColor(template.getBadgeBgColor());
            RectF logoRect = new RectF(1620, 35, 1860, 105);
            canvas.drawRoundRect(logoRect, 18, 18, logoBg);

            Paint logoText = new Paint(Paint.ANTI_ALIAS_FLAG);
            logoText.setColor(template.getBadgeTextColor());
            logoText.setTextSize(30);
            logoText.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
            logoText.setTextAlign(Paint.Align.CENTER);
            canvas.drawText(page.getLogoText(), 1740, 80, logoText);
        }

        // 3. Main White Container Card
        Paint cardBg = new Paint(Paint.ANTI_ALIAS_FLAG);
        cardBg.setColor(template.getCardBgColor());
        RectF cardRect = new RectF(60, 130, 1860, 1030);
        canvas.drawRoundRect(cardRect, 24, 24, cardBg);

        Paint cardBorder = new Paint(Paint.ANTI_ALIAS_FLAG);
        cardBorder.setStyle(Paint.Style.STROKE);
        cardBorder.setStrokeWidth(3);
        cardBorder.setColor(template.getCardBorderColor());
        canvas.drawRoundRect(cardRect, 24, 24, cardBorder);

        // 4. Question Text (Auto Multiline Hindi & English Support)
        String qPrefix = "Q" + pageNumber + ". ";
        String qTextStr = qPrefix + (page.getQuestionText() != null ? page.getQuestionText() : "");

        TextPaint qPaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        qPaint.setColor(template.getQuestionTextColor());
        qPaint.setTextSize(46);
        qPaint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));

        StaticLayout qLayout = new StaticLayout(qTextStr, qPaint, 1720, Layout.Alignment.ALIGN_NORMAL, 1.2f, 0f, false);

        canvas.save();
        canvas.translate(100, 160);
        qLayout.draw(canvas);
        canvas.restore();

        int qHeight = qLayout.getHeight();
        int optionsStartY = Math.max(160 + qHeight + 35, 430);

        // 5. Four Vertical Options Cards (A, B, C, D)
        String[] options = new String[]{
                page.getOptionA(), page.getOptionB(), page.getOptionC(), page.getOptionD()
        };
        String[] letters = new String[]{"A", "B", "C", "D"};

        int optSpacing = 132;
        int maxOptionBottom = 1000;
        if (optionsStartY + (3 * optSpacing) + 110 > maxOptionBottom) {
            optSpacing = 115;
            optionsStartY = Math.max(160 + qHeight + 20, 390);
        }

        for (int i = 0; i < 4; i++) {
            int optY = optionsStartY + (i * optSpacing);
            boolean isCorrect = (page.getCorrectAnswerIndex() == i);

            // Option background card
            Paint optBg = new Paint(Paint.ANTI_ALIAS_FLAG);
            optBg.setColor(isCorrect ? template.getCorrectOptionBgColor() : template.getOptionBgColor());
            RectF optRect = new RectF(100, optY, 1820, optY + 105);
            canvas.drawRoundRect(optRect, 16, 16, optBg);

            // Option border
            Paint optBorder = new Paint(Paint.ANTI_ALIAS_FLAG);
            optBorder.setStyle(Paint.Style.STROKE);
            optBorder.setStrokeWidth(isCorrect ? 4 : 2);
            optBorder.setColor(isCorrect ? template.getCorrectOptionBorderColor() : template.getOptionBorderColor());
            canvas.drawRoundRect(optRect, 16, 16, optBorder);

            // Letter Pill (A, B, C, D)
            Paint letterBg = new Paint(Paint.ANTI_ALIAS_FLAG);
            letterBg.setColor(isCorrect ? template.getCorrectOptionBorderColor() : template.getBadgeBgColor());
            RectF letterRect = new RectF(120, optY + 18, 195, optY + 88);
            canvas.drawRoundRect(letterRect, 12, 12, letterBg);

            Paint letterText = new Paint(Paint.ANTI_ALIAS_FLAG);
            letterText.setColor(isCorrect ? 0xFFFFFFFF : template.getBadgeTextColor());
            letterText.setTextSize(36);
            letterText.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
            letterText.setTextAlign(Paint.Align.CENTER);
            canvas.drawText(letters[i], 157, optY + 65, letterText);

            // Option Text Content
            String optTextStr = options[i] != null ? options[i] : "";
            TextPaint optPaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
            optPaint.setColor(isCorrect ? template.getCorrectOptionTextColor() : template.getOptionTextColor());
            optPaint.setTextSize(38);
            optPaint.setTypeface(Typeface.create(Typeface.DEFAULT, isCorrect ? Typeface.BOLD : Typeface.NORMAL));

            StaticLayout optLayout = new StaticLayout(optTextStr, optPaint, isCorrect ? 1340 : 1560, Layout.Alignment.ALIGN_NORMAL, 1.1f, 0f, false);
            canvas.save();
            canvas.translate(220, optY + 22);
            optLayout.draw(canvas);
            canvas.restore();

            // Correct Answer Highlight Badge
            if (isCorrect) {
                Paint checkBg = new Paint(Paint.ANTI_ALIAS_FLAG);
                checkBg.setColor(template.getCorrectOptionBorderColor());
                RectF checkRect = new RectF(1580, optY + 22, 1800, optY + 83);
                canvas.drawRoundRect(checkRect, 14, 14, checkBg);

                Paint checkText = new Paint(Paint.ANTI_ALIAS_FLAG);
                checkText.setColor(0xFFFFFFFF);
                checkText.setTextSize(28);
                checkText.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
                checkText.setTextAlign(Paint.Align.CENTER);
                canvas.drawText("✓ Correct", 1690, optY + 62, checkText);
            }
        }
    }
}