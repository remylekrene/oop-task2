package poker.stats;

import java.io.BufferedWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;

/** вывод отчета в текст и json */
public final class ReportWriter {

    private static final ObjectMapper MAPPER = new ObjectMapper().enable(SerializationFeature.INDENT_OUTPUT);

    private ReportWriter() {
    }

    /** таблица строкой */
    public static String toText(TournamentReport report) {
        StringWriter sw = new StringWriter();
        PrintWriter out = new PrintWriter(sw);
        out.printf("Столов: %d, раздач: %d%n", report.tables(), report.hands());
        out.printf("Средний банк: %.1f, самый большой банк: %d%n", report.averagePot(), report.maxPot());
        out.printf("Доля раздач со вскрытием: %.1f%%%n", report.showdownRate() * 100);
        out.println();
        out.printf("%-10s %10s %10s %12s %12s %10s%n", "Стратегия", "Раздач", "Банков", "Доля побед",
                "Итог фишек", "bb/100");
        for (StrategyStats s : report.strategies()) {
            out.printf("%-10s %10d %10d %11.1f%% %12d %10.1f%n", s.strategy(), s.handsPlayed(), s.potsWon(),
                    s.winShare() * 100, s.profit(), s.bbPer100());
        }
        out.flush();
        return sw.toString();
    }

    /** сохранить в json */
    public static void writeJson(TournamentReport report, Path file) throws IOException {
        try (BufferedWriter w = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
            MAPPER.writeValue(w, report);
        }
    }

    /** загрузить из json */
    public static TournamentReport readJson(Path file) throws IOException {
        try (var r = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            return MAPPER.readValue(r, TournamentReport.class);
        }
    }

    /** сохранить таблицу в файл */
    public static void writeText(TournamentReport report, Path file) throws IOException {
        Files.writeString(file, toText(report), StandardCharsets.UTF_8);
    }
}
