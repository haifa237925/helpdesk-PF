package com.example.helpdesk.service;

import com.example.helpdesk.service.notification.VirtualThreadNotificationService;
import org.junit.jupiter.api.Test;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.assertj.core.api.Assertions.assertThat;

class VirtualThreadNotificationServiceTest {

    @Test
    void delegatesToVirtualThread() throws InterruptedException {
        CountDownLatch done = new CountDownLatch(1);
        AtomicBoolean wasVirtual = new AtomicBoolean(false);
        VirtualThreadNotificationService service = new VirtualThreadNotificationService((to, msg) -> {
            wasVirtual.set(Thread.currentThread().isVirtual());
            done.countDown();
        });

        service.notify("alice@client.tn", "hello");

        assertThat(done.await(2, TimeUnit.SECONDS)).isTrue();
        assertThat(wasVirtual).isTrue();
        service.shutdown();
    }

    @Test
    void doesNotPropagateDelegateFailure() throws InterruptedException {
        CountDownLatch done = new CountDownLatch(1);
        VirtualThreadNotificationService service = new VirtualThreadNotificationService((to, msg) -> {
            done.countDown();
            throw new IllegalStateException("smtp down");
        });

        service.notify("x@y.z", "msg");

        assertThat(done.await(2, TimeUnit.SECONDS)).isTrue();
        service.shutdown();
    }
}
