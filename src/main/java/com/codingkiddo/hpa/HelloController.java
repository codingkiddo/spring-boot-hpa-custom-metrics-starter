package com.codingkiddo.hpa;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class HelloController {
    private final Counter counter;

    public HelloController(MeterRegistry registry) {
        this.counter = Counter.builder("app_requests_total")
                .description("Total /hello hits")
                .register(registry);
    }

    @GetMapping("/hello")
    public String hello() {
        counter.increment();
        return "hi";
    }
}
