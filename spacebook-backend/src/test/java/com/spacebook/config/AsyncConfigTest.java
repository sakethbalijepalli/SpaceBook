package com.spacebook.config;

import org.junit.jupiter.api.Test;
import org.springframework.core.task.TaskExecutor;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import static org.junit.jupiter.api.Assertions.*;

class AsyncConfigTest {

    private final AsyncConfig asyncConfig = new AsyncConfig();

    @Test
    void taskExecutor_returnsNonNull() {
        TaskExecutor executor = asyncConfig.taskExecutor();
        assertNotNull(executor, "taskExecutor bean must not be null");
    }

    @Test
    void taskExecutor_isThreadPoolTaskExecutor() {
        TaskExecutor executor = asyncConfig.taskExecutor();
        assertInstanceOf(ThreadPoolTaskExecutor.class, executor,
                "taskExecutor must be a ThreadPoolTaskExecutor");
    }

    @Test
    void taskExecutor_corePoolSize_isTwo() {
        ThreadPoolTaskExecutor executor = (ThreadPoolTaskExecutor) asyncConfig.taskExecutor();
        assertEquals(2, executor.getCorePoolSize(),
                "Core pool size must be 2 to avoid idle thread waste");
    }

    @Test
    void taskExecutor_maxPoolSize_isEight() {
        ThreadPoolTaskExecutor executor = (ThreadPoolTaskExecutor) asyncConfig.taskExecutor();
        assertEquals(8, executor.getMaxPoolSize(),
                "Max pool size must be 8 to bound thread growth during bursts");
    }

    @Test
    void taskExecutor_queueCapacity_isOneHundred() {
        ThreadPoolTaskExecutor executor = (ThreadPoolTaskExecutor) asyncConfig.taskExecutor();
        assertEquals(100, executor.getQueueCapacity(),
                "Queue capacity must be 100 to absorb notification bursts");
    }

    @Test
    void taskExecutor_threadNamePrefix_isSbAsync() {
        ThreadPoolTaskExecutor executor = (ThreadPoolTaskExecutor) asyncConfig.taskExecutor();
        assertTrue(executor.getThreadNamePrefix().startsWith("sb-async-"),
                "Thread name prefix must be sb-async- for easy identification in logs");
    }

    @Test
    void taskExecutor_canExecuteTask() throws InterruptedException {
        TaskExecutor executor = asyncConfig.taskExecutor();
        boolean[] ran = {false};

        executor.execute(() -> ran[0] = true);

        // Give the thread pool a moment to execute the task
        Thread.sleep(200);
        assertTrue(ran[0], "Executor must actually run submitted tasks");
    }
}