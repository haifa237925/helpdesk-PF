package com.example.helpdesk.service;

import com.example.helpdesk.domain.Priority;
import org.springframework.stereotype.Component;

import java.text.Normalizer;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/** Propose une priorité à partir de mots-clés (règles simples, hors ligne et explicables). */
@Component
public class PriorityAdvisor {

    public record Suggestion(Priority priority, List<String> keywords) { }

    private record Rule(Priority priority, List<String> words) { }

    /** De la plus urgente à la moins urgente : la première règle qui correspond gagne. */
    private static final List<Rule> RULES = List.of(
            new Rule(Priority.CRITICAL, List.of("urgent", "production", "piratage", "fuite de donnees", "tout est bloque", "serveur en panne")),
            new Rule(Priority.HIGH, List.of("impossible", "erreur", "panne", "bloque", "ne fonctionne pas", "ne marche pas")),
            new Rule(Priority.LOW, List.of("question", "comment", "information", "suggestion")));

    public Suggestion suggest(String text) {
        String normalized = normalize(text);
        for (Rule rule : RULES) {
            List<String> found = rule.words().stream().filter(word -> contains(normalized, word)).toList();
            if (!found.isEmpty()) {
                return new Suggestion(rule.priority(), found);
            }
        }
        return new Suggestion(Priority.MEDIUM, List.of());
    }

    /** Mot entier seulement : "commentaire" ne doit pas déclencher "comment". */
    private static boolean contains(String text, String word) {
        return Pattern.compile("\\b" + Pattern.quote(word) + "\\b").matcher(text).find();
    }

    /** Minuscules et sans accents : "Bloqué" est reconnu comme "bloque". */
    private static String normalize(String text) {
        if (text == null) {
            return "";
        }
        return Normalizer.normalize(text, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT);
    }
}
