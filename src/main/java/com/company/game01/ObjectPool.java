package com.company.game01;

import java.util.ArrayDeque;
import java.util.Queue;
import java.util.function.Supplier;

public class ObjectPool<T> {
    private final Queue<T> queue;
    private final Supplier<T> supplier;
    private final int initPoolSize;
    private final int maxPoolSize;

    public ObjectPool(Queue<T> queue, Supplier<T> supplier, int initPoolSize, int maxPoolSize) {
        if (queue == null || supplier == null || maxPoolSize < initPoolSize)
            throw new IllegalArgumentException("对象池初始异常，请检查！");
        this.queue = queue; // new ConcurrentLinkedQueue<>();
        this.supplier = supplier;
        this.initPoolSize = initPoolSize;
        this.maxPoolSize = maxPoolSize;
    }

    public ObjectPool(Supplier<T> supplier, int initPoolSize, int maxPoolSize) {
        this(new ArrayDeque<>(initPoolSize), supplier, initPoolSize, maxPoolSize);
        for (int i = 0; i < this.initPoolSize; i++) {
            queue.offer(supplier.get());
        }
    }

    public T get() {
        T object = queue.poll();
        if (object != null) return object;
        return supplier.get();
    }

    public void ret(T t) {
        if (queue.size() < maxPoolSize) queue.offer(t);
    }
}

// private Class<T> clazz = (Class<T>) ClassUtil.getTypeArgument(this.getClass());
