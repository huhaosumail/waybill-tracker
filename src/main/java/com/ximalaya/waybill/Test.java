package com.ximalaya.waybill;

import java.time.Duration;
import java.util.Objects;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/**
 * Java 编程题：实现一个带超时控制的熔断器
 * <p>
 * 请实现一个线程安全的 Java Circuit Breaker，包含两个状态：CLOSED 和 OPEN。
 * <p>
 * 主要考察：
 * 1. 熔断器结构设计
 * 2. CLOSED/OPEN 状态转换
 * 3. 将异常和执行超时都计为失败
 * 4. state 和 failureCount 等状态更新的原子性
 * 5. 并发调用下的线程安全
 * <p>
 * CLOSED：
 * - 请求可以执行。
 * - 调用成功后，连续失败次数重置为 0。
 * - 调用抛异常，计为一次失败。
 * - 调用超过 executionTimeout，也计为一次失败。
 * - 连续失败次数达到 failureThreshold 后，切换到 OPEN。
 * <p>
 * OPEN：
 * - 如果还没有超过 resetTimeout，立即拒绝请求。
 * - 被拒绝时，不执行被保护的调用。
 * - 超过 resetTimeout 后，切回 CLOSED，重置失败次数，并允许当前请求执行。
 */
public class Test {

    enum State {
        CLOSED, OPEN
    }

    private final int failureThreshold;
    private final long resetTimeoutMillis;
    private final long executionTimeoutMillis;
    private final ExecutorService executor;

    private final Object lock = new Object();

    private State state = State.CLOSED;
    private int failureCount;
    /** OPEN 状态下记录熔断开启时刻，用于判断是否可半自动恢复 */
    private long openedAt;

    public Test(int failureThreshold, Duration resetTimeout, Duration executionTimeout,
                ExecutorService executor) {
        if (failureThreshold <= 0) {
            throw new IllegalArgumentException("failureThreshold must be > 0");
        }
        if (resetTimeout == null || resetTimeout.isZero() || resetTimeout.isNegative()) {
            throw new IllegalArgumentException("resetTimeout must be > 0");
        }
        if (executionTimeout == null || executionTimeout.isZero() || executionTimeout.isNegative()) {
            throw new IllegalArgumentException("executionTimeout must be > 0");
        }
        this.failureThreshold = failureThreshold;
        this.resetTimeoutMillis = resetTimeout.toMillis();
        this.executionTimeoutMillis = executionTimeout.toMillis();
        this.executor = Objects.requireNonNull(executor, "executor");
    }

    /** 默认配置，便于本地调试 */
    public Test() {
        this(100, Duration.ofSeconds(1), Duration.ofMillis(500), Executors.newCachedThreadPool());
    }

    /**
     * Required API:
     * {@code <T> T execute(Callable<T> action) throws Exception;}
     */
    public <T> T execute(Callable<T> action) throws Exception {
        Objects.requireNonNull(action, "action");

        synchronized (lock) {
            if (state == State.OPEN) {
                if (System.currentTimeMillis() - openedAt < resetTimeoutMillis) {
                    throw new CircuitBreakerOpenException("circuit breaker is OPEN");
                }
                state = State.CLOSED;
                failureCount = 0;
            }
        }

        Future<T> future = executor.submit(action);
        try {
            T result = future.get(executionTimeoutMillis, TimeUnit.MILLISECONDS);
            onSuccess();
            return result;
        } catch (TimeoutException e) {
            future.cancel(true);
            onFailure();
            throw e;
        } catch (ExecutionException e) {
            onFailure();
            Throwable cause = e.getCause();
            if (cause instanceof Exception exception) {
                throw exception;
            }
            if (cause instanceof Error error) {
                throw error;
            }
            throw e;
        } catch (InterruptedException e) {
            future.cancel(true);
            Thread.currentThread().interrupt();
            onFailure();
            throw e;
        }
    }

    private void onSuccess() {
        synchronized (lock) {
            if (state == State.CLOSED) {
                failureCount = 0;
            }
        }
    }

    private void onFailure() {
        synchronized (lock) {
            if (state != State.CLOSED) {
                return;
            }
            failureCount++;
            if (failureCount >= failureThreshold) {
                state = State.OPEN;
                openedAt = System.currentTimeMillis();
            }
        }
    }

    State currentState() {
        synchronized (lock) {
            return state;
        }
    }

    int currentFailureCount() {
        synchronized (lock) {
            return failureCount;
        }
    }

    public static class CircuitBreakerOpenException extends RuntimeException {
        public CircuitBreakerOpenException(String message) {
            super(message);
        }
    }

    public static void main(String[] args) throws Exception {
        Test breaker = new Test(2, Duration.ofMillis(200), Duration.ofMillis(100),
                Executors.newCachedThreadPool());
        System.out.println(breaker.execute(() -> "ok"));
    }
}
