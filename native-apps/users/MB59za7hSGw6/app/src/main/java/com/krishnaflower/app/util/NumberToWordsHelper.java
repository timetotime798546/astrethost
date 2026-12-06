package com.krishnaflower.app.util;

public final class NumberToWordsHelper {

    private static final String[] EN_UNITS = {
            "", "One", "Two", "Three", "Four", "Five", "Six", "Seven", "Eight", "Nine",
            "Ten", "Eleven", "Twelve", "Thirteen", "Fourteen", "Fifteen", "Sixteen",
            "Seventeen", "Eighteen", "Nineteen"
    };

    private static final String[] EN_TENS = {
            "", "", "Twenty", "Thirty", "Forty", "Fifty", "Sixty", "Seventy", "Eighty", "Ninety"
    };

    private static final String[] HI_WORDS_0_TO_99 = {
            "शून्य", "एक", "दो", "तीन", "चार", "पाँच", "छह", "सात", "आठ", "नौ",
            "दस", "ग्यारह", "बारह", "तेरह", "चौदह", "पंद्रह", "सोलह", "सत्रह", "अठारह", "उन्नीस",
            "बीस", "इक्कीस", "बाईस", "तेईस", "चौबीस", "पच्चीस", "छब्बीस", "सत्ताईस", "अट्ठाईस", "उनतीस",
            "तीस", "इकतीस", "बत्तीस", "तैंतीस", "चौंतीस", "पैंतीस", "छत्तीस", "सैंतीस", "अड़तीस", "उनतालीस",
            "चालीस", "इकतालीस", "बयालीस", "तैंतालीस", "चवालीस", "पैंतालीस", "छियालीस", "सैंतालीस", "अड़तालीस", "उनचास",
            "पचास", "इक्यावन", "बावन", "तिरपन", "चौवन", "पचपन", "छप्पन", "सत्तावन", "अट्ठावन", "उनसठ",
            "साठ", "इकसठ", "बासठ", "तिरसठ", "चौंसठ", "पैंसठ", "छियासठ", "सड़सठ", "अड़सठ", "उनहत्तर",
            "सत्तर", "इकहत्तर", "बहत्तर", "तिहत्तर", "चौहत्तर", "पचहत्तर", "छहत्तर", "सतहत्तर", "अठहत्तर", "उनासी",
            "अस्सी", "इक्यासी", "बयासी", "तिरासी", "चौरासी", "पचासी", "छियासी", "सत्तासी", "अट्ठासी", "नवासी",
            "नब्बे", "इक्यानवे", "बानवे", "तिरानवे", "चौरानवे", "पचानवे", "छियानवे", "सत्तानवे", "अट्ठानवे", "निन्यानवे"
    };

    private NumberToWordsHelper() {
    }

    public static String convertRupees(double amount, boolean hindi) {
        long rounded = Math.round(Math.max(0.0, amount));
        if (hindi) {
            if (rounded == 0L) {
                return "शून्य रुपये मात्र";
            }
            return convertHindiNumber(rounded).trim() + " रुपये मात्र";
        } else {
            if (rounded == 0L) {
                return "Zero Rupees Only";
            }
            return convertEnglishNumber(rounded).trim() + " Rupees Only";
        }
    }

    private static String convertEnglishNumber(long n) {
        if (n < 20) {
            return EN_UNITS[(int) n];
        }
        if (n < 100) {
            return EN_TENS[(int) (n / 10)] + (n % 10 != 0 ? " " + EN_UNITS[(int) (n % 10)] : "");
        }
        if (n < 1000) {
            return EN_UNITS[(int) (n / 100)] + " Hundred" + (n % 100 != 0 ? " " + convertEnglishNumber(n % 100) : "");
        }
        if (n < 100000) {
            return convertEnglishNumber(n / 1000) + " Thousand" + (n % 1000 != 0 ? " " + convertEnglishNumber(n % 1000) : "");
        }
        if (n < 10000000) {
            return convertEnglishNumber(n / 100000) + " Lakh" + (n % 100000 != 0 ? " " + convertEnglishNumber(n % 100000) : "");
        }
        return convertEnglishNumber(n / 10000000) + " Crore" + (n % 10000000 != 0 ? " " + convertEnglishNumber(n % 10000000) : "");
    }

    private static String convertHindiNumber(long n) {
        if (n < 100) {
            return HI_WORDS_0_TO_99[(int) n];
        }
        if (n < 1000) {
            return HI_WORDS_0_TO_99[(int) (n / 100)] + " सौ" + (n % 100 != 0 ? " " + convertHindiNumber(n % 100) : "");
        }
        if (n < 100000) {
            return convertHindiNumber(n / 1000) + " हजार" + (n % 1000 != 0 ? " " + convertHindiNumber(n % 1000) : "");
        }
        if (n < 10000000) {
            return convertHindiNumber(n / 100000) + " लाख" + (n % 100000 != 0 ? " " + convertHindiNumber(n % 100000) : "");
        }
        return convertHindiNumber(n / 10000000) + " करोड़" + (n % 10000000 != 0 ? " " + convertHindiNumber(n % 10000000) : "");
    }
}
