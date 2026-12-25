package ir.mineheaven.caldrex.common;

import java.util.ArrayDeque;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executor;

/**
 * Runs tasks that share the same key one after another (FIFO) while tasks with
 * different keys still run in parallel on the given executor. Used so that all
 * commands of one player are processed in order: two /login commands of the same
 * player can never run at the same time.
 *
 * A lane exists only while it has work, so nothing is leaked for offline players.
 */
public final class PlayerTaskQueue {
    /** Max tasks waiting per key. More than this is spam and is rejected. */
    public static final int DEFAULT_MAX_PENDING = 16;

    private static final class Lane {
        final ArrayDeque<Runnable> tasks = new ArrayDeque<>();
        boolean running;
    }

    private final ConcurrentHashMap<Object, Lane> lanes = new ConcurrentHashMap<>();
    private final int maxPending;

    public PlayerTaskQueue() {
        this(DEFAULT_MAX_PENDING);
    }

    public PlayerTaskQueue(int maxPending) {
        this.maxPending = Math.max(1, maxPending);
    }

    /**
     * @return true if the task was accepted, false if the key already has too many waiting tasks
     */
    public boolean submit(Object key, Executor executor, Runnable task) {
        Objects.requireNonNull(key, "key");
        Objects.requireNonNull(executor, "executor");
        Objects.requireNonNull(task, "task");

        boolean[] accepted = {false};
        boolean[] start = {false};

        this.lanes.compute(key, (k, lane) -> {
            Lane current = lane == null ? new Lane() : lane;

            if (current.tasks.size() >= this.maxPending) {
                return current.running || !current.tasks.isEmpty() ? current : null;
            }

            current.tasks.add(task);
            accepted[0] = true;

            if (!current.running) {
                current.running = true;
                start[0] = true;
            }

            return current;
        });

        if (start[0]) {
            try {
                executor.execute(() -> this.drain(key));
            } catch (RuntimeException exception) {
                this.lanes.remove(key);
                throw exception;
            }
        }

        return accepted[0];
    }

    /** Number of keys that currently have queued or running work (for tests). */
    public int activeLanes() {
        return this.lanes.size();
    }

    private void drain(Object key) {
        while (true) {
            Runnable[] next = new Runnable[1];

            this.lanes.compute(key, (k, lane) -> {
                if (lane == null) {
                    return null;
                }

                next[0] = lane.tasks.poll();

                if (next[0] == null) {
                    lane.running = false;
                    return null;
                }

                return lane;
            });

            if (next[0] == null) {
                return;
            }

            try {
                next[0].run();
            } catch (Throwable throwable) {
                throwable.printStackTrace();
            }
        }
    }
}
