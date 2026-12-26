/*
    File: TaskRunner.java

    Date          Author        Changes
    2026-12-24    Darian Coman  Created
*/

package circuitsim.assistant;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

import circuitsim.exceptions.AssistantException;
import circuitsim.exceptions.CircuitException;
import circuitsim.io.BlockLibrary;
import circuitsim.model.Circuit;

/**
 * Gives the 14 tasks to the assistant and shows how many it solves, how long it takes and what it costs. Started with
 * <code>.\build.ps1 tasks</code>, it uses the real Claude and the key of this computer, so it costs money and asks
 * first.
 *
 * @author Darian Coman
 * @version 3.0
 **/
public class TaskRunner {

    /** What happened with one task. **/
    public static class Result {

        /** The mistake, or null if the task is solved. **/
        private final String mistake;

        /** The last answer. **/
        private final String answer;

        /** The price in dollars. **/
        private final double cost;

        /**
         * Keeps a result.
         *
         * @param mistake the mistake, or null
         * @param answer  the last answer
         * @param cost    the price in dollars
         **/
        Result(String mistake, String answer, double cost) {
            this.mistake = mistake;
            this.answer = answer;
            this.cost = cost;
        }

        /**
         * Returns what is wrong.
         *
         * @return the mistake, or null if the task is solved
         **/
        public String getMistake() {
            return mistake;
        }

        /**
         * Returns the answer.
         *
         * @return the text for the user, or an empty one
         **/
        public String getAnswer() {
            return answer;
        }
    }

    /**
     * Runs all the tasks with the real Claude, after the user agrees.
     *
     * @param args not used
     * @throws Exception if the tasks cannot be read
     **/
    public static void main(String[] args) throws Exception {
        ModelFactory factory = new ModelFactory();
        if (!factory.isAvailable()) {
            System.out.println(ModelFactory.MISSING);
            return;
        }
        if (!factory.hasKey()) {
            System.out.println("There is no key on this computer. Put it in the variable ANTHROPIC_API_KEY.");
            return;
        }
        System.out.println("This sends 14 questions to Claude (" + ClaudeModel.MODEL + ") and uses the credit of your "
                + "account. The estimate is about $3.\nWrite yes to continue:");
        Scanner scanner = new Scanner(System.in);
        if (!scanner.hasNextLine() || !scanner.nextLine().trim().equalsIgnoreCase("yes")) {
            System.out.println("Nothing was sent.");
            return;
        }
        int solved = 0;
        double cost = 0;
        List<AssistantTask> tasks = AssistantTasks.createAll();
        for (AssistantTask task : tasks) {
            long start = System.nanoTime();
            Result result = run(task, factory.create(null));
            double seconds = (System.nanoTime() - start) / 1e9;
            solved += result.mistake == null ? 1 : 0;
            cost += result.cost;
            System.out.printf("%-24s %-10s %5.0f s   $%.3f   %s%n", task.getName(),
                    result.mistake != null ? "NOT SOLVED" : task.isExplanation() ? "read it" : "solved", seconds,
                    result.cost, result.mistake == null ? "" : result.mistake);
            if (task.isExplanation()) {
                System.out.println(result.answer + "\n");
            }
        }
        System.out.printf("%d of %d without a mistake, about $%.2f%n", solved, tasks.size(), cost);
    }

    /**
     * Gives one task to the assistant, in a new conversation, and checks the result.
     *
     * @param task  the task
     * @param model the one who answers
     * @return the result
     * @throws Exception if the board of the task cannot be read
     **/
    public static Result run(AssistantTask task, AssistantModel model) throws Exception {
        Assistant assistant = new Assistant(model, null);
        Workspace workspace = createWorkspace(AssistantTasks.read(task.getBoard()));
        try {
            String answer = assistant.ask(task.getQuestion(), workspace, new AssistantListener() {
                @Override
                public void textReceived(String piece) {
                    // only the last answer is interesting
                }

                @Override
                public void progressChanged(String text) {
                    // the table shows only the results
                }
            });
            return new Result(task.findMistake(workspace), answer, assistant.getCost());
        } catch (AssistantException e) {
            return new Result(e.getMessage(), "", assistant.getCost());
        }
    }

    /**
     * Copies a board together with the blocks that come with the program.
     *
     * @param board the board
     * @return the workspace
     * @throws CircuitException if the blocks cannot be read
     * @throws java.io.IOException if the blocks cannot be read
     **/
    private static Workspace createWorkspace(Circuit board) throws CircuitException, java.io.IOException {
        return new Workspace(board, new ArrayList<>(new BlockLibrary(new File("build/no_blocks.circ")).getBlocks()));
    }
}
