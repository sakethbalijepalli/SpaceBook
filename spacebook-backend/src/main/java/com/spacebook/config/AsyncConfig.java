package com.spacebook.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.task.TaskExecutor;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

/**
 * Configures the thread pool backing {@code @Async} task execution.
 */
@Configuration
public class AsyncConfig {
    /**
     * Bounded executor for @Async work (e.g. notification dispatch) so bursts
     * cannot exhaust resources via Spring's default unbounded executor.
     *
     * <p>On shutdown the executor drains queued tasks (up to the termination timeout)
     * so in-flight booking notifications aren't dropped during deploys/restarts.
     */
    @Bean(name = "taskExecutor")
    public TaskExecutor taskExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(2);
        executor.setMaxPoolSize(8);
        executor.setQueueCapacity(100);
        executor.setThreadNamePrefix("sb-async-");
        executor.setWaitForTasksToCompleteOnShutdown(true);
        executor.setAwaitTerminationSeconds(30);
        executor.initialize();
        return executor;
    }
}
