package com.davidparry.factory.admin;

import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * The Prometheus tab. It reads the samples and alerts {@link PrometheusClient} loaded from the
 * configured server. It does not scrape this process itself.
 */
@RestController
@RequestMapping("/api/admin/prometheus")
@CrossOrigin(origins = { "http://localhost:5173", "http://127.0.0.1:5173" })
public class PrometheusController {

    private final PrometheusClient prometheus;

    public PrometheusController(PrometheusClient prometheus) {
        this.prometheus = prometheus;
    }

    /** Every series and alert stored over the named window. */
    @GetMapping
    public PrometheusClient.PrometheusView prometheus(
            @RequestParam(name = "window", defaultValue = "15m") String window) {
        return this.prometheus.read(window);
    }
}
