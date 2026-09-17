package com.academiax.course.service;

import com.academiax.course.entity.Course;
import com.academiax.course.entity.CourseStatus;
import com.academiax.course.repository.CourseRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDateTime;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest
@ActiveProfiles("test")
public class CourseConcurrencyTests {

    @Autowired
    private CourseRepository courseRepository;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @AfterEach
    void tearDown() {
        courseRepository.deleteAll();
    }

    @Test
    void testConcurrentSeatReservation_NoOverAllocation() throws InterruptedException {
        TransactionTemplate transactionTemplate = new TransactionTemplate(transactionManager);

        Long courseId = transactionTemplate.execute(status -> {
            Course course = new Course(null, "CONC101", "Concurrent Java", "Concurrency Test Course", "instructor1", 5, 5, LocalDateTime.now().plusDays(5), CourseStatus.ACTIVE);
            return courseRepository.save(course).getId();
        });

        int threadCount = 10;
        ExecutorService executor = Executors.newFixedThreadPool(threadCount);
        CountDownLatch latch = new CountDownLatch(1);
        CountDownLatch finishLatch = new CountDownLatch(threadCount);

        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger failureCount = new AtomicInteger(0);

        for (int i = 0; i < threadCount; i++) {
            executor.submit(() -> {
                try {
                    latch.await();
                    Boolean reserved = transactionTemplate.execute(status -> {
                        int rows = courseRepository.reserveSeatAtomically(courseId, CourseStatus.ACTIVE, LocalDateTime.now());
                        return rows > 0;
                    });
                    if (Boolean.TRUE.equals(reserved)) {
                        successCount.incrementAndGet();
                    } else {
                        failureCount.incrementAndGet();
                    }
                } catch (Exception e) {
                    failureCount.incrementAndGet();
                } finally {
                    finishLatch.countDown();
                }
            });
        }

        latch.countDown();
        finishLatch.await();
        executor.shutdown();

        Course updatedCourse = courseRepository.findById(courseId).orElseThrow();

        assertEquals(5, successCount.get(), "Exactly 5 threads should succeed in reserving seats");
        assertEquals(5, failureCount.get(), "Exactly 5 threads should fail when capacity is reached");
        assertEquals(0, updatedCourse.getAvailableSeats(), "Available seats must be 0");
    }
}
