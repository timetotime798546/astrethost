package com.mcqslidecreator.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

public class MainActivity extends Activity {

    private List<SlidePage> pages;
    private int currentPageIndex = 0;

    private SlidePreviewView slidePreviewView;
    private TextView tvPageIndicator;
    private Button btnPrevPage, btnNextPage, btnAddPage, btnDeletePage, btnBulkImport;
    private Button btnSavePdf, btnShareWhatsapp;
    private LinearLayout layoutTemplatesContainer;

    private EditText etSubjectTag, etHeaderBanner, etLogoText;
    private EditText etQuestionText, etOptionA, etOptionB, etOptionC, etOptionD;
    private RadioGroup rgCorrectAnswer;
    private RadioButton rbNone, rbOptA, rbOptB, rbOptC, rbOptD;

    private boolean isUpdatingFields = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        initData();
        initViews();
        setupTemplateSelector();
        setupListeners();
        loadCurrentPageToUI();
    }

    private void initData() {
        pages = new ArrayList<>();
        // Add default sample page 1
        pages.add(new SlidePage(
                "EVS",
                "CTET EVS महा टेस्ट: PYQs + MCQ",
                "LIVE",
                "Which of the following is considered a primary consumer in an ecosystem?",
                "Green Plants & Algae",
                "Herbivorous Animals (e.g. Deer, Rabbit)",
                "Carnivorous Animals (e.g. Lion, Tiger)",
                "Decomposers & Fungi",
                1,
                0
        ));
    }

    private void initViews() {
        slidePreviewView = findViewById(R.id.slidePreviewView);
        tvPageIndicator = findViewById(R.id.tvPageIndicator);
        btnPrevPage = findViewById(R.id.btnPrevPage);
        btnNextPage = findViewById(R.id.btnNextPage);
        btnAddPage = findViewById(R.id.btnAddPage);
        btnDeletePage = findViewById(R.id.btnDeletePage);
        btnBulkImport = findViewById(R.id.btnBulkImport);
        btnSavePdf = findViewById(R.id.btnSavePdf);
        btnShareWhatsapp = findViewById(R.id.btnShareWhatsapp);
        layoutTemplatesContainer = findViewById(R.id.layoutTemplatesContainer);

        etSubjectTag = findViewById(R.id.etSubjectTag);
        etHeaderBanner = findViewById(R.id.etHeaderBanner);
        etLogoText = findViewById(R.id.etLogoText);
        etQuestionText = findViewById(R.id.etQuestionText);
        etOptionA = findViewById(R.id.etOptionA);
        etOptionB = findViewById(R.id.etOptionB);
        etOptionC = findViewById(R.id.etOptionC);
        etOptionD = findViewById(R.id.etOptionD);

        rgCorrectAnswer = findViewById(R.id.rgCorrectAnswer);
        rbNone = findViewById(R.id.rbNone);
        rbOptA = findViewById(R.id.rbOptA);
        rbOptB = findViewById(R.id.rbOptB);
        rbOptC = findViewById(R.id.rbOptC);
        rbOptD = findViewById(R.id.rbOptD);
    }

    private void setupTemplateSelector() {
        layoutTemplatesContainer.removeAllViews();
        List<SlideTemplate> templates = SlideTemplate.getAllTemplates();
        for (int i = 0; i < templates.size(); i++) {
            final SlideTemplate t = templates.get(i);
            Button btn = new Button(this);
            btn.setText(t.getName());
            btn.setTextSize(12);
            btn.setPadding(24, 12, 24, 12);

            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
            );
            params.setMargins(8, 0, 8, 0);
            btn.setLayoutParams(params);

            final int templateIndex = i;
            btn.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    pages.get(currentPageIndex).setTemplateId(templateIndex);
                    slidePreviewView.setSlideData(pages.get(currentPageIndex), currentPageIndex + 1);
                    Toast.makeText(MainActivity.this, "Template: " + t.getName(), Toast.LENGTH_SHORT).show();
                }
            });

            layoutTemplatesContainer.addView(btn);
        }
    }

    private void setupListeners() {
        // Page Navigation
        btnPrevPage.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (currentPageIndex > 0) {
                    currentPageIndex--;
                    loadCurrentPageToUI();
                }
            }
        });

        btnNextPage.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (currentPageIndex < pages.size() - 1) {
                    currentPageIndex++;
                    loadCurrentPageToUI();
                }
            }
        });

        btnAddPage.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                SlidePage current = pages.get(currentPageIndex);
                SlidePage newPage = new SlidePage();
                newPage.setSubjectTag(current.getSubjectTag());
                newPage.setHeaderBanner(current.getHeaderBanner());
                newPage.setLogoText(current.getLogoText());
                newPage.setTemplateId(current.getTemplateId());
                newPage.setQuestionText("Question text goes here...");
                newPage.setOptionA("Option A");
                newPage.setOptionB("Option B");
                newPage.setOptionC("Option C");
                newPage.setOptionD("Option D");
                newPage.setCorrectAnswerIndex(-1);

                pages.add(newPage);
                currentPageIndex = pages.size() - 1;
                loadCurrentPageToUI();
                Toast.makeText(MainActivity.this, "New Page Added (Page " + pages.size() + ")", Toast.LENGTH_SHORT).show();
            }
        });

        btnDeletePage.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (pages.size() <= 1) {
                    Toast.makeText(MainActivity.this, "Minimum 1 page required", Toast.LENGTH_SHORT).show();
                    return;
                }
                pages.remove(currentPageIndex);
                if (currentPageIndex >= pages.size()) {
                    currentPageIndex = pages.size() - 1;
                }
                loadCurrentPageToUI();
                Toast.makeText(MainActivity.this, "Page deleted", Toast.LENGTH_SHORT).show();
            }
        });

        btnBulkImport.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showBulkImportDialog();
            }
        });

        // Live updating text watchers
        TextWatcher liveWatcher = new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (isUpdatingFields) return;
                SlidePage page = pages.get(currentPageIndex);
                page.setSubjectTag(etSubjectTag.getText().toString());
                page.setHeaderBanner(etHeaderBanner.getText().toString());
                page.setLogoText(etLogoText.getText().toString());
                page.setQuestionText(etQuestionText.getText().toString());
                page.setOptionA(etOptionA.getText().toString());
                page.setOptionB(etOptionB.getText().toString());
                page.setOptionC(etOptionC.getText().toString());
                page.setOptionD(etOptionD.getText().toString());

                slidePreviewView.setSlideData(page, currentPageIndex + 1);
            }

            @Override
            public void afterTextChanged(Editable s) {}
        };

        etSubjectTag.addTextChangedListener(liveWatcher);
        etHeaderBanner.addTextChangedListener(liveWatcher);
        etLogoText.addTextChangedListener(liveWatcher);
        etQuestionText.addTextChangedListener(liveWatcher);
        etOptionA.addTextChangedListener(liveWatcher);
        etOptionB.addTextChangedListener(liveWatcher);
        etOptionC.addTextChangedListener(liveWatcher);
        etOptionD.addTextChangedListener(liveWatcher);

        rgCorrectAnswer.setOnCheckedChangeListener(new RadioGroup.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(RadioGroup group, int checkedId) {
                if (isUpdatingFields) return;
                SlidePage page = pages.get(currentPageIndex);
                if (checkedId == R.id.rbOptA) page.setCorrectAnswerIndex(0);
                else if (checkedId == R.id.rbOptB) page.setCorrectAnswerIndex(1);
                else if (checkedId == R.id.rbOptC) page.setCorrectAnswerIndex(2);
                else if (checkedId == R.id.rbOptD) page.setCorrectAnswerIndex(3);
                else page.setCorrectAnswerIndex(-1);

                slidePreviewView.setSlideData(page, currentPageIndex + 1);
            }
        });

        // PDF Actions
        btnSavePdf.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                exportPdf(false);
            }
        });

        btnShareWhatsapp.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                exportPdf(true);
            }
        });
    }

    private void loadCurrentPageToUI() {
        isUpdatingFields = true;

        SlidePage page = pages.get(currentPageIndex);
        tvPageIndicator.setText("Page " + (currentPageIndex + 1) + " of " + pages.size());

        etSubjectTag.setText(page.getSubjectTag());
        etHeaderBanner.setText(page.getHeaderBanner());
        etLogoText.setText(page.getLogoText());
        etQuestionText.setText(page.getQuestionText());
        etOptionA.setText(page.getOptionA());
        etOptionB.setText(page.getOptionB());
        etOptionC.setText(page.getOptionC());
        etOptionD.setText(page.getOptionD());

        switch (page.getCorrectAnswerIndex()) {
            case 0: rbOptA.setChecked(true); break;
            case 1: rbOptB.setChecked(true); break;
            case 2: rbOptC.setChecked(true); break;
            case 3: rbOptD.setChecked(true); break;
            default: rbNone.setChecked(true); break;
        }

        slidePreviewView.setSlideData(page, currentPageIndex + 1);

        isUpdatingFields = false;
    }

    private void showBulkImportDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        LayoutInflater inflater = getLayoutInflater();
        View view = inflater.inflate(R.layout.dialog_bulk_import, null);
        final EditText etBulkText = view.findViewById(R.id.etBulkText);

        builder.setView(view)
                .setTitle("Quick Import Question")
                .setPositiveButton("Parse & Fill", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        parseBulkText(etBulkText.getText().toString());
                    }
                })
                .setNegativeButton("Cancel", null)
                .create()
                .show();
    }

    private void parseBulkText(String raw) {
        if (raw == null || raw.trim().isEmpty()) return;

        String[] lines = raw.split("\n");
        String qStr = "";
        String optA = "", optB = "", optC = "", optD = "";
        int correctIdx = -1;

        for (String line : lines) {
            String trimmed = line.trim();
            if (trimmed.isEmpty()) continue;

            String lower = trimmed.toLowerCase();
            if (lower.startsWith("a.") || lower.startsWith("a)") || lower.startsWith("option a:")) {
                optA = trimmed.substring(trimmed.indexOf('.') > 0 ? trimmed.indexOf('.') + 1 : 2).trim();
            } else if (lower.startsWith("b.") || lower.startsWith("b)") || lower.startsWith("option b:")) {
                optB = trimmed.substring(trimmed.indexOf('.') > 0 ? trimmed.indexOf('.') + 1 : 2).trim();
            } else if (lower.startsWith("c.") || lower.startsWith("c)") || lower.startsWith("option c:")) {
                optC = trimmed.substring(trimmed.indexOf('.') > 0 ? trimmed.indexOf('.') + 1 : 2).trim();
            } else if (lower.startsWith("d.") || lower.startsWith("d)") || lower.startsWith("option d:")) {
                optD = trimmed.substring(trimmed.indexOf('.') > 0 ? trimmed.indexOf('.') + 1 : 2).trim();
            } else if (lower.startsWith("ans") || lower.startsWith("answer")) {
                if (lower.contains("a")) correctIdx = 0;
                else if (lower.contains("b")) correctIdx = 1;
                else if (lower.contains("c")) correctIdx = 2;
                else if (lower.contains("d")) correctIdx = 3;
            } else {
                if (qStr.isEmpty()) {
                    qStr = trimmed;
                } else {
                    qStr += " " + trimmed;
                }
            }
        }

        SlidePage current = pages.get(currentPageIndex);
        if (!qStr.isEmpty()) current.setQuestionText(qStr);
        if (!optA.isEmpty()) current.setOptionA(optA);
        if (!optB.isEmpty()) current.setOptionB(optB);
        if (!optC.isEmpty()) current.setOptionC(optC);
        if (!optD.isEmpty()) current.setOptionD(optD);
        if (correctIdx != -1) current.setCorrectAnswerIndex(correctIdx);

        loadCurrentPageToUI();
        Toast.makeText(this, "Quick Import Successful!", Toast.LENGTH_SHORT).show();
    }

    private void exportPdf(final boolean shareDirectly) {
        Toast.makeText(this, "Generating 16:9 PDF Presentation...", Toast.LENGTH_SHORT).show();

        PdfGenerator.generatePdf(this, pages, new PdfGenerator.PdfCallback() {
            @Override
            public void onSuccess(File cacheFile, Uri mediaStoreUri) {
                if (shareDirectly) {
                    sharePdfFile(cacheFile);
                } else {
                    Toast.makeText(MainActivity.this, "PDF Saved to Downloads!", Toast.LENGTH_LONG).show();
                    promptOpenPdf(cacheFile);
                }
            }

            @Override
            public void onError(Exception e) {
                Toast.makeText(MainActivity.this, "Failed to generate PDF: " + e.getMessage(), Toast.LENGTH_LONG).show();
            }
        });
    }

    private void sharePdfFile(File file) {
        try {
            Uri contentUri = Uri.parse("content://com.mcqslidecreator.app.fileprovider/" + file.getName());

            Intent intent = new Intent(Intent.ACTION_SEND);
            intent.setType("application/pdf");
            intent.putExtra(Intent.EXTRA_STREAM, contentUri);
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);

            // Attempt direct WhatsApp share first
            intent.setPackage("com.whatsapp");
            try {
                startActivity(intent);
            } catch (Exception e) {
                // Fallback to standard share chooser
                intent.setPackage(null);
                startActivity(Intent.createChooser(intent, "Share MCQ Presentation PDF"));
            }
        } catch (Exception e) {
            Toast.makeText(this, "Error sharing file: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private void promptOpenPdf(final File file) {
        new AlertDialog.Builder(this)
                .setTitle("PDF Generated Successfully")
                .setMessage("Your 16:9 MCQ presentation PDF has been saved. Would you like to open it now?")
                .setPositiveButton("Open PDF", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        try {
                            Uri contentUri = Uri.parse("content://com.mcqslidecreator.app.fileprovider/" + file.getName());
                            Intent openIntent = new Intent(Intent.ACTION_VIEW);
                            openIntent.setDataAndType(contentUri, "application/pdf");
                            openIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                            startActivity(openIntent);
                        } catch (Exception e) {
                            Toast.makeText(MainActivity.this, "No PDF viewer app found", Toast.LENGTH_SHORT).show();
                        }
                    }
                })
                .setNegativeButton("Close", null)
                .show();
    }
}