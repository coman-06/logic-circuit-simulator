/*
    File: ChallengeProgress.java

    Date          Author        Changes
    2026-12-24    Darian Coman  Created
*/

package circuitsim.challenge;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.Properties;

/**
 * Remembers the best result of every challenge, also after the program is closed.
 *
 * @author Darian Coman
 * @version 3.0
 **/
public class ChallengeProgress {

    /** Where the results are kept. **/
    public static final File PROGRESS_FILE =
            new File(System.getProperty("user.home"), "logic-circuit-simulator-challenges.properties");

    /** The file with the results. **/
    private final File file;

    /** The number of stars by the title of the challenge. **/
    private final Properties results = new Properties();

    /**
     * Reads the results. If the file is missing or damaged, there are no results yet.
     *
     * @param file the file with the results
     **/
    public ChallengeProgress(File file) {
        this.file = file;
        if (file.exists()) {
            try (InputStream input = new FileInputStream(file)) {
                results.load(input);
            } catch (IOException | IllegalArgumentException e) {
                results.clear();
            }
        }
    }

    /**
     * Returns the best result of a challenge.
     *
     * @param challenge the challenge
     * @return 0 to 3 stars; 0 if it was not solved yet
     **/
    public int getStars(Challenge challenge) {
        String text = results.getProperty(challenge.getTitle(), "0");
        return text.matches("[1-3]") ? Integer.parseInt(text) : 0;
    }

    /**
     * Remembers a result, unless there is already a better one.
     *
     * @param challenge the challenge
     * @param stars     the number of stars
     * @throws IOException if the file cannot be written; the result is still known until the program is closed
     **/
    public void record(Challenge challenge, int stars) throws IOException {
        if (stars <= getStars(challenge)) {
            return;
        }
        results.setProperty(challenge.getTitle(), String.valueOf(stars));
        try (OutputStream output = new FileOutputStream(file)) {
            results.store(output, "Logic Circuit Simulator: solved challenges");
        }
    }
}
