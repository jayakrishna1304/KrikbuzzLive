package org.example.krikbuzzlive.chat;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Fast, offline moderation: threats, personal insults and profanity, with the usual tricks
 * handled (sh1t, f u c k, fuuuuck). It runs first and also acts as the fallback when the AI
 * moderator (next step) is slow or down. It aims to block ABUSE, not banter: "that was a
 * stupid shot" is fine, "you are stupid" is not.
 */
public final class ModerationRules {

    private ModerationRules() {}

    /** Blocked even inside a longer word (motherfucker, fuckers). All 3+ letters. */
    private static final Set<String> STEMS = Set.of(
            "fuck", "fuk", "fck", "shit", "bitch", "bastard", "asshole", "dickhead", "slut", "whore",
            "retard", "madarchod", "behenchod", "bhenchod", "chutiya", "bhosdike", "bhosdi", "loudey","lund","gandu","Dengey","ne ammani denga","sulli","modda","puku","lanja","erripuka","thevadiyan payyan","chunni","munda","kojja");

    /** Blocked only as a whole word (so class, pass, assist, Scunthorpe are safe). */
    private static final Set<String> EXACT = Set.of(
            "ass", "dick", "cunt", "cunts", "twat", "wanker", "prick", "bollocks", "douche", "douchebag",
            "idiot", "idiots", "moron", "morons", "imbecile", "dumbass", "jackass", "scumbag", "pussy",
            "randi", "harami", "haramkhor", "kamina","Dengey","ne amman denga","sulli","modda","puku","lanja","erripuka","thevadiyan payyan","chunni","munda","kojja","cheeku", "gudha denga","gudha","lanjodka");

    private static final Set<String> STEMS_SQUEEZED = squeezeAll(STEMS, 3);
    private static final Set<String> EXACT_SQUEEZED = squeezeAll(EXACT, 4);

    private record Rule(Pattern pattern, String reason) {}

    private static final List<Rule> PATTERNS = List.of(
            new Rule(Pattern.compile("\\b(kill|murder|rape|stab|shoot|hang|burn|strangle)\\s+(you|u|ur|your|him|her|them|yourself|urself)\\b"), "threat"),
            new Rule(Pattern.compile("\\bgo\\s+(and\\s+)?(die|kill\\s+yourself|kill\\s+urself|hang\\s+yourself)\\b"), "threat"),
            new Rule(Pattern.compile("\\bk+y+s+\\b"), "threat"),
            new Rule(Pattern.compile("\\b(i|we)('ll|\\s+will|'m\\s+going\\s+to|\\s+am\\s+going\\s+to|\\s+are\\s+going\\s+to)\\s+(kill|murder|hurt|find|stab|shoot)\\b"), "threat"),
            new Rule(Pattern.compile("\\b(you|u|ur|you're|youre|you\\s+are|u\\s+r|u\\s+are)\\s+(a\\s+|an\\s+|such\\s+a\\s+|so\\s+|really\\s+|total\\s+)?"
                    + "(stupid|dumb|useless|worthless|pathetic|ugly|disgusting|trash|garbage|idiot|moron|loser|scum|clown|joke)\\b"), "personal insult"),
            new Rule(Pattern.compile("\\bgo\\s+back\\s+to\\s+(your|ur)\\s+country\\b"), "hate speech"));

    public static ModerationResult check(String text) {
        if (text == null || text.isBlank()) return ModerationResult.ok();
        String lower = text.toLowerCase(Locale.ROOT).replace('\u2019', '\'');

        for (Rule r : PATTERNS) {
            if (r.pattern().matcher(lower).find()) return ModerationResult.blocked(r.reason());
        }
        for (String token : tokens(lower)) {
            if (isAbusive(token)) return ModerationResult.blocked("abusive language");
        }
        return ModerationResult.ok();
    }

    private static boolean isAbusive(String token) {
        if (EXACT.contains(token) || EXACT.contains(collapseTo2(token))) return true;
        if (token.length() < 3) return false;
        String squeezed = squeeze(token);
        if (token.length() >= 4 && EXACT_SQUEEZED.contains(squeezed)) return true;
        for (String stem : STEMS) {
            if (token.contains(stem)) return true;
        }
        for (String stem : STEMS_SQUEEZED) {
            if (squeezed.contains(stem)) return true;
        }
        return false;
    }

    /** lower-case text -> words. Undoes leetspeak (sh1t, @ss) and glues "f u c k" back together. */
    static List<String> tokens(String lower) {
        StringBuilder mapped = new StringBuilder(lower.length());
        for (char ch : lower.toCharArray()) {
            mapped.append(switch (ch) {
                case '0' -> 'o';
                case '1' -> 'i';
                case '3' -> 'e';
                case '4' -> 'a';
                case '5' -> 's';
                case '7' -> 't';
                case '@' -> 'a';
                case '$' -> 's';
                default -> ch;
            });
        }
        List<String> words = new ArrayList<>();
        StringBuilder cur = new StringBuilder();
        for (int i = 0; i < mapped.length(); i++) {
            char ch = mapped.charAt(i);
            if (Character.isLetter(ch)) {
                cur.append(ch);
            } else if (cur.length() > 0) {
                words.add(cur.toString());
                cur.setLength(0);
            }
        }
        if (cur.length() > 0) words.add(cur.toString());

        List<String> out = new ArrayList<>();
        StringBuilder run = new StringBuilder();
        for (String w : words) {
            if (w.length() == 1) {
                run.append(w);
            } else {
                if (run.length() > 0) {
                    out.add(run.toString());
                    run.setLength(0);
                }
                out.add(w);
            }
        }
        if (run.length() > 0) out.add(run.toString());
        return out;
    }

    /** fuuuuck -> fuck */
    static String squeeze(String s) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            if (i == 0 || s.charAt(i) != s.charAt(i - 1)) sb.append(s.charAt(i));
        }
        return sb.toString();
    }

    /** assss -> ass  (runs longer than 2 become 2) */
    static String collapseTo2(String s) {
        StringBuilder sb = new StringBuilder();
        int run = 0;
        for (int i = 0; i < s.length(); i++) {
            run = (i > 0 && s.charAt(i) == s.charAt(i - 1)) ? run + 1 : 1;
            if (run <= 2) sb.append(s.charAt(i));
        }
        return sb.toString();
    }

    private static Set<String> squeezeAll(Set<String> words, int minLength) {
        Set<String> out = new HashSet<>();
        for (String w : words) {
            if (w.length() >= minLength) out.add(squeeze(w));
        }
        return out;
    }
}
