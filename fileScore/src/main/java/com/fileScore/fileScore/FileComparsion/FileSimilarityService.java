package com.fileScore.fileScore.FileComparsion;

import com.fileScore.fileScore.AppConfig;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;

/**
 * Service for calculating similarity scores between text files based on word overlap.
 *
 * This service compares a reference file (File A) against multiple files in a pool directory
 * and calculates similarity scores based on the percentage of common words. The similarity
 * score represents what percentage of words from File A are also found in each pool file.
 *
 * @author Osama Mohamed Abdelbar
 * @version 1.0
 * @since 2025
 */
@Service
public class FileSimilarityService {
    /** Application configuration containing file paths */
    private final AppConfig config;

    public FileSimilarityService(AppConfig config) {
        this.config = config;
    }

    /**
     * Regular expression pattern to match valid words containing only alphabetic characters.
     * Used to filter out non-word tokens during text processing.
     */
    private static final Pattern WORD_PATTERN = Pattern.compile("[a-zA-Z]+");

    /**
     * Extracts all unique words from a given text file.
     *
     * This method reads the file line by line, splits each line into words,
     * removes non-alphabetic characters, converts to lowercase, and filters
     * out any tokens that don't match the word pattern.
     *
     * @param filePath the path to the text file to process
     * @return a Set of unique words found in the file (lowercase, alphabetic only)
     * @throws IOException if an error occurs while reading the file
     *
     * @example
     * Given a file containing "Hello, World! 123 Test":
     * Returns: {"hello", "world", "test"}
     */
    private Set<String> extractWords(Path filePath) throws IOException {
        try (Stream<String> lines = Files.lines(filePath)) {
            return lines.flatMap(line -> Arrays.stream(line.split("\\s+")))
                    .map(word -> word.replaceAll("[^a-zA-Z]", "").toLowerCase())
                    .filter(w -> WORD_PATTERN.matcher(w).matches())
                    .collect(HashSet::new, HashSet::add, HashSet::addAll);
        }
    }

    /**
     * Calculates the similarity score between a pool file and the reference file's word set.
     *
     * The similarity score is calculated as the percentage of words from the reference file
     * that are also present in the pool file. This method extracts words from the pool file
     * and counts how many of them match words from the reference file.
     *
     * @param poolFile the path to the file in the pool to compare against
     * @param fileASet the set of unique words from the reference file (File A)
     * @return the similarity score as a percentage (0.0 to 100.0)
     * @throws IOException if an error occurs while reading the pool file
     *
     * @example
     * If File A has words {"hello", "world", "test"} and pool file has {"hello", "world", "example"}:
     * Common words: {"hello", "world"} = 2
     * Score: (2 / 3) * 100 = 66.67%
     */
    private double calculateScore(Path poolFile, Set<String> fileASet) throws IOException {
        Set<String> poolWords = new HashSet<>();

        try (Stream<String> lines = Files.lines(poolFile)) {
            for (String line : (Iterable<String>) lines::iterator) {
                for (String rawWord : line.split("\\s+")) {
                    String word = rawWord.replaceAll("[^a-zA-Z]", "").toLowerCase();
                    if (WORD_PATTERN.matcher(word).matches()) {
                        poolWords.add(word);
                    }
                }
            }
        }

        // Count distinct common words
        long common = poolWords.stream()
                .filter(fileASet::contains)
                .count();

        return calculateScorePercentage(fileASet, common);
    }

    /**
     * Calculates the similarity score as a percentage based on common word count.
     *
     * This method computes what percentage of the reference file's words are found
     * in the comparison file. A higher percentage indicates greater similarity.
     *
     * @param fileASet the set of words from the reference file
     * @param common the number of words that are common between the files
     * @return the similarity score as a percentage (0.0 to 100.0)
     *
     * @example
     * If File A has 10 words and 3 are common with another file:
     * Score = (3 / 10) * 100 = 30.0%
     */
    public double calculateScorePercentage(Set<String> fileASet, long common) {
        if (fileASet.isEmpty()) return 0.0;
        double score = (common * 100.0) / fileASet.size();
        return score;
    }

    /**
     * Performs similarity analysis between a reference file and all files in a pool directory.
     *
     * This is the main method of the service that orchestrates the entire similarity calculation
     * process. It reads the reference file (File A), extracts its words, then compares it against
     * all .txt files in the pool directory using parallel processing for better performance.
     *
     * The method returns comprehensive results including:
     * - Names of files with the highest similarity score
     * - The maximum similarity score achieved
     * - Individual scores for all compared files
     *
     * @return a Map containing the similarity analysis results with the following keys:
     *         - "mostMatchFileNames": List of filenames that achieved the highest score
     *         - "mostMatchScore": Double representing the highest similarity score found
     *         - "scores": Map of filename to similarity score for all compared files
     * @throws IOException if an error occurs while reading files or directories
     *
     * @example
     * Example return value:
     * {
     *   "mostMatchFileNames": ["document1.txt", "document2.txt"],
     *   "mostMatchScore": 85.5,
     *   "scores": {
     *     "document1.txt": 85.5,
     *     "document2.txt": 85.5,
     *     "document3.txt": 72.1,
     *     "document4.txt": 45.8
     *   }
     * }
     */
    public Map<String, Object> similarity() throws IOException {
        Path fileAPath = Path.of(config.getFileAPath());
        Path poolDirPath = Path.of(config.getFilePoolDir());


        Set<String> fileASet = extractWords(fileAPath);

        Map<String, Double> scores = new ConcurrentHashMap<>();

        try (DirectoryStream<Path> stream = Files.newDirectoryStream(poolDirPath, "*.txt")) {

            StreamSupport.stream(stream.spliterator(), true) // parallel = true
                    .forEach(file -> {
                        try {
                            double score = calculateScore(file, fileASet);
                            scores.put(file.getFileName().toString(), score);
                        } catch (IOException e) {
                            throw new RuntimeException("Error processing " + file, e);
                        }
                    });
        }


        double maxScore = scores.values().stream()
                .max(Double::compareTo)
                .orElse(0.0);

        List<String> mostMatchFileNames = scores.entrySet().stream()
                .filter(entry -> entry.getValue() == maxScore)
                .map(Map.Entry::getKey)
                .toList();


        Map<String, Object> response = new LinkedHashMap<>();
        response.put("mostMatchFileNames", mostMatchFileNames);
        response.put("mostMatchScore", maxScore);
        response.put("scores", scores);
        return response;
    }

}
