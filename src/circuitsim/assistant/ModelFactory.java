/*
    File: ModelFactory.java

    Date          Author        Changes
    2026-12-24    Darian Coman  Created
*/

package circuitsim.assistant;

import java.io.File;

import circuitsim.exceptions.AssistantException;

/**
 * Creates the connection to Claude, if the library for it is there. The library is large, so it is not inside the
 * program; without it, everything else works.
 *
 * @author Darian Coman
 * @version 3.0
 **/
public class ModelFactory {

    /** A class of the library. **/
    private static final String LIBRARY_CLASS = "com.anthropic.client.okhttp.AnthropicOkHttpClient";

    /** What the user reads if the library is not there. **/
    public static final String MISSING = "The library of the assistant is missing. The folder \"assistant\" must be "
            + "next to the program. From the source code, run once: .\\build.ps1 libs";

    /**
     * Tells whether the library can be found.
     *
     * @return true if the assistant can be used
     **/
    public boolean isAvailable() {
        try {
            Class.forName(LIBRARY_CLASS);
            return true;
        } catch (ClassNotFoundException e) {
            return false;
        } catch (LinkageError e) {                          // a part of the library is missing
            return false;
        }
    }

    /**
     * Tells whether this computer already has a key, so that the user does not have to write one: in a variable, or
     * from the sign-in program of Anthropic. The key itself is not read here.
     *
     * @return true if there is a key
     **/
    public boolean hasKey() {
        if (isSet(System.getProperty("anthropic.apiKey")) || isSet(System.getenv("ANTHROPIC_API_KEY"))
                || isSet(System.getenv("ANTHROPIC_AUTH_TOKEN"))) {
            return true;
        }
        String folder = System.getenv("ANTHROPIC_CONFIG_DIR");
        if (isSet(folder)) {
            return hasSignIn(new File(folder));
        }
        String programs = System.getenv("APPDATA");
        return hasSignIn(new File(System.getProperty("user.home"), ".config/anthropic"))
                || isSet(programs) && hasSignIn(new File(programs, "Anthropic"));
    }

    /**
     * Tells whether a setting has a value.
     *
     * @param value the value, or null
     * @return true if it is not empty
     **/
    private static boolean isSet(String value) {
        return value != null && !value.trim().isEmpty();
    }

    /**
     * Tells whether the sign-in program left something in its folder.
     *
     * @param folder its folder
     * @return true if somebody signed in
     **/
    private static boolean hasSignIn(File folder) {
        String[] files = new File(folder, "credentials").list();
        return files != null && files.length > 0;
    }

    /**
     * Creates a model.
     *
     * @param key the key written by the user, or null to use the one of this computer
     * @return the model
     * @throws AssistantException if the library is missing or the key cannot be used
     **/
    public AssistantModel create(String key) throws AssistantException {
        if (!isAvailable()) {
            throw new AssistantException(MISSING);
        }
        return new ClaudeModel(key);
    }
}
