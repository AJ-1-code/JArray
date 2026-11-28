package jarray.examples;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import jarray.JArray;

/**
 * Reads a list of GitHub repositories (a tab-separated file: name, language, stars, forks, open issues, license,
 * topics, description) and writes a summary: totals, the most starred and most forked repository, stars per language,
 * and how many repositories mention some keywords.
 *
 * Written twice, the way a person would write it: once with plain Java arrays ({@link WithArrays}) and once with
 * JArrays ({@link WithJArray}). Both print exactly the same report. Run {@link #main} to see it.
 *
 * The data in {@code repos.tsv} is a snapshot of the 50 most-starred repositories, taken from GitHub's search API.
 */
public final class RepoStatsExample {

    private RepoStatsExample() {}

    public static final String[] KEYWORDS = {"framework", "learn", "awesome", "tool", "web", "api", "game", "open"};

    //  Version 1: plain Java arrays
    public static final class WithArrays {

        public static String report(List<String> lines) {

            // The first line is the header. With arrays we have to know how many repositories there are
            // BEFORE we can make the arrays, so we count the lines first.
            int n = lines.size() - 1;
            String[] names = new String[n];
            String[] languages = new String[n];
            int[] stars = new int[n];
            int[] forks = new int[n];
            String[] words = new String[n];            // topics + description, in lower case, for keyword searching

            for (int i = 0; i < n; i++) {
                String[] parts = lines.get(i + 1).split("\t", -1);
                names[i] = parts[0];
                languages[i] = parts[1].isEmpty() ? "Unknown" : parts[1];
                stars[i] = Integer.parseInt(parts[2]);
                forks[i] = Integer.parseInt(parts[3]);
                words[i] = (parts[6] + " " + parts[7]).toLowerCase();
            }

            // totals, and the best repositories
            long totalStars = 0;
            long totalForks = 0;
            int mostStarred = 0;
            int mostForked = 0;
            int bestRatio = 0;
            for (int i = 0; i < n; i++) {
                totalStars += stars[i];
                totalForks += forks[i];
                if (stars[i] > stars[mostStarred]) mostStarred = i;
                if (forks[i] > forks[mostForked]) mostForked = i;
                if ((double) forks[i] / stars[i] > (double) forks[bestRatio] / stars[bestRatio]) bestRatio = i;
            }

            // stars per language: keep a list of the languages we have seen so far, and a total for each
            String[] languageNames = new String[n];
            int[] languageRepos = new int[n];
            long[] languageStars = new long[n];
            int languageCount = 0;
            for (int i = 0; i < n; i++) {
                int found = -1;
                for (int j = 0; j < languageCount; j++) {
                    if (languageNames[j].equals(languages[i])) {
                        found = j;
                    }
                }
                if (found == -1) {
                    languageNames[languageCount] = languages[i];
                    found = languageCount;
                    languageCount++;
                }
                languageRepos[found]++;
                languageStars[found] += stars[i];
            }

            // the report
            String text = "Repositories: " + n + "\n";
            text += String.format("Total stars: %,d%n", totalStars);
            text += String.format("Total forks: %,d%n", totalForks);
            text += String.format("Average stars: %,d%n", totalStars / n);
            text += String.format("Most starred: %s (%,d stars)%n", names[mostStarred], stars[mostStarred]);
            text += String.format("Most forked: %s (%,d forks)%n", names[mostForked], forks[mostForked]);
            text += String.format("Best fork-to-star ratio: %s (%.2f)%n", names[bestRatio], (double) forks[bestRatio] / stars[bestRatio]);
            text += "Languages:\n";
            for (int j = 0; j < languageCount; j++) {
                text += String.format("  %s: %d repos, %,d stars%n", languageNames[j], languageRepos[j], languageStars[j]);
            }
            text += "Keywords (repositories mentioning them):\n";
            for (int k = 0; k < KEYWORDS.length; k++) {
                int count = 0;
                for (int i = 0; i < n; i++) {
                    if (words[i].contains(KEYWORDS[k])) {
                        count++;
                    }
                }
                text += "  " + KEYWORDS[k] + ": " + count + "\n";
            }
            return text;
        }
    }

    //  Version 2: JArrays
    public static final class WithJArray {

        public static String report(List<String> lines) {

            // A JArray grows by itself, so we can just add each repository as we read it.
            JArray names = new JArray();
            JArray languages = new JArray();
            JArray stars = new JArray();
            JArray forks = new JArray();
            JArray words = new JArray();               // topics + description, in lower case, for keyword searching

            for (int i = 1; i < lines.size(); i++) {   // line 0 is the header
                String[] parts = lines.get(i).split("\t", -1);
                names.add(parts[0]);
                languages.add(parts[1].isEmpty() ? "Unknown" : parts[1]);
                stars.add(Integer.parseInt(parts[2]));
                forks.add(Integer.parseInt(parts[3]));
                words.add((parts[6] + " " + parts[7]).toLowerCase());
            }
            int n = names.getSize();

            // totals, and the best repositories
            long totalStars = 0;
            long totalForks = 0;
            int mostStarred = 0;
            int mostForked = 0;
            int bestRatio = 0;
            for (int i = 0; i < n; i++) {
                totalStars += stars.getInt(i);
                totalForks += forks.getInt(i);
                if (stars.getInt(i) > stars.getInt(mostStarred)) mostStarred = i;
                if (forks.getInt(i) > forks.getInt(mostForked)) mostForked = i;
                if ((double) forks.getInt(i) / stars.getInt(i) > (double) forks.getInt(bestRatio) / stars.getInt(bestRatio)) bestRatio = i;
            }

            // stars per language: a JArray of the languages we have seen so far, and a total for each
            JArray languageNames = new JArray();
            JArray languageStars = new JArray();
            for (int i = 0; i < n; i++) {
                int found = languageNames.indexOf(languages.get(i));     // -1 means "not seen yet"
                if (found == -1) {
                    languageNames.add(languages.get(i));
                    languageStars.add(0L);
                    found = languageNames.getSize() - 1;
                }
                languageStars.setAt(found, languageStars.getLong(found) + stars.getInt(i));
            }

            // the report
            String text = "Repositories: " + n + "\n";
            text += String.format("Total stars: %,d%n", totalStars);
            text += String.format("Total forks: %,d%n", totalForks);
            text += String.format("Average stars: %,d%n", totalStars / n);
            text += String.format("Most starred: %s (%,d stars)%n", names.get(mostStarred), stars.getInt(mostStarred));
            text += String.format("Most forked: %s (%,d forks)%n", names.get(mostForked), forks.getInt(mostForked));
            text += String.format("Best fork-to-star ratio: %s (%.2f)%n", names.get(bestRatio), (double) forks.getInt(bestRatio) / stars.getInt(bestRatio));
            text += "Languages:\n";
            for (int j = 0; j < languageNames.getSize(); j++) {
                text += String.format("  %s: %d repos, %,d stars%n", languageNames.get(j), languages.count(languageNames.get(j)), languageStars.getLong(j));
            }
            text += "Keywords (repositories mentioning them):\n";
            for (String keyword : KEYWORDS) {
                int count = 0;
                for (int i = 0; i < n; i++) {
                    if (((String) words.get(i)).contains(keyword)) {
                        count++;
                    }
                }
                text += "  " + keyword + ": " + count + "\n";
            }
            return text;
        }
    }

    /** The repositories file that ships with this example. */
    public static List<String> readBundledData() throws IOException {
        try (InputStream in = RepoStatsExample.class.getResourceAsStream("/repos.tsv")) {
            return Arrays.asList(new String(in.readAllBytes(), StandardCharsets.UTF_8).split("\n"));
        }
    }

    public static void main(String[] args) throws IOException {
        List<String> lines = args.length > 0 ? Files.readAllLines(Path.of(args[0])) : readBundledData();
        String withArrays = WithArrays.report(lines);
        String withJArray = WithJArray.report(lines);
        System.out.print(withJArray);
        System.out.println();
        System.out.println("Plain arrays give exactly the same report: " + withArrays.equals(withJArray));
    }
}
