package de.erikschwob.fittrack.service;

import de.erikschwob.fittrack.model.BodyMetric;
import de.erikschwob.fittrack.repository.BodyMetricRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class BodyMetricService {

    private final BodyMetricRepository metrics;

    public BodyMetricService(BodyMetricRepository metrics) {
        this.metrics = metrics;
    }

    @Transactional(readOnly = true)
    public Page<BodyMetric> find(Pageable paging) {
        return metrics.findAll(paging);
    }

    /**
     * Records a measurement. At most one entry per day: a second record for the
     * same date is rejected rather than silently overwriting the first.
     */
    public BodyMetric record(BodyMetric metric) {
        metrics.findByMeasuredOn(metric.getMeasuredOn()).ifPresent(existing -> {
            throw new DuplicateException("A body metric for " + metric.getMeasuredOn() + " already exists");
        });
        return metrics.save(metric);
    }
}
