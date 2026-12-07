package com.mcqslidecreator.app;

public class SlidePage {
    private String subjectTag;
    private String headerBanner;
    private String logoText;
    private String questionText;
    private String optionA;
    private String optionB;
    private String optionC;
    private String optionD;
    private int correctAnswerIndex; // -1: None, 0: A, 1: B, 2: C, 3: D
    private int templateId;

    public SlidePage() {
        this.subjectTag = "EVS";
        this.headerBanner = "CTET EVS महा टेस्ट: PYQs + MCQ";
        this.logoText = "LIVE";
        this.questionText = "Which of the following is considered a primary consumer in an ecosystem?";
        this.optionA = "Green Plants & Algae";
        this.optionB = "Herbivorous Animals (e.g. Deer, Rabbit)";
        this.optionC = "Carnivorous Animals (e.g. Lion, Tiger)";
        this.optionD = "Decomposers & Fungi";
        this.correctAnswerIndex = 1;
        this.templateId = 0;
    }

    public SlidePage(String subjectTag, String headerBanner, String logoText,
                     String questionText, String optionA, String optionB,
                     String optionC, String optionD, int correctAnswerIndex, int templateId) {
        this.subjectTag = subjectTag;
        this.headerBanner = headerBanner;
        this.logoText = logoText;
        this.questionText = questionText;
        this.optionA = optionA;
        this.optionB = optionB;
        this.optionC = optionC;
        this.optionD = optionD;
        this.correctAnswerIndex = correctAnswerIndex;
        this.templateId = templateId;
    }

    public String getSubjectTag() {
        return subjectTag;
    }

    public void setSubjectTag(String subjectTag) {
        this.subjectTag = subjectTag;
    }

    public String getHeaderBanner() {
        return headerBanner;
    }

    public void setHeaderBanner(String headerBanner) {
        this.headerBanner = headerBanner;
    }

    public String getLogoText() {
        return logoText;
    }

    public void setLogoText(String logoText) {
        this.logoText = logoText;
    }

    public String getQuestionText() {
        return questionText;
    }

    public void setQuestionText(String questionText) {
        this.questionText = questionText;
    }

    public String getOptionA() {
        return optionA;
    }

    public void setOptionA(String optionA) {
        this.optionA = optionA;
    }

    public String getOptionB() {
        return optionB;
    }

    public void setOptionB(String optionB) {
        this.optionB = optionB;
    }

    public String getOptionC() {
        return optionC;
    }

    public void setOptionC(String optionC) {
        this.optionC = optionC;
    }

    public String getOptionD() {
        return optionD;
    }

    public void setOptionD(String optionD) {
        this.optionD = optionD;
    }

    public int getCorrectAnswerIndex() {
        return correctAnswerIndex;
    }

    public void setCorrectAnswerIndex(int correctAnswerIndex) {
        this.correctAnswerIndex = correctAnswerIndex;
    }

    public int getTemplateId() {
        return templateId;
    }

    public void setTemplateId(int templateId) {
        this.templateId = templateId;
    }
}