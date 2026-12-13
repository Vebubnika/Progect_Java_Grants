package org.example;

import org.hibernate.Session;
import org.hibernate.SessionFactory;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public class GrantAnalyticsRepository {

    private final SessionFactory sessionFactory;

    public GrantAnalyticsRepository(SessionFactory sessionFactory) {
        this.sessionFactory = sessionFactory;
    }

    public Optional<Double> findAverageGrantByType(String businessTypeName) {
        try (Session session = sessionFactory.openSession()) {
            Double avg = session.createQuery(
                            "select avg(g.grantAmount) " +
                                    "from GrantRecord g " +
                                    "where g.businessType.name = :name",
                            Double.class)
                    .setParameter("name", businessTypeName)
                    .getSingleResult();
            return Optional.ofNullable(avg);
        }
    }

    public Optional<BusinessJobsResult> findTopTypeWhereMax(BigDecimal maxGrant) {
        try (Session session = sessionFactory.openSession()) {
            List<Object[]> rows = session.createQuery(
                            "select g.businessType.name, sum(g.jobsCount) " +
                                    "from GrantRecord g " +
                                    "where g.grantAmount <= :maxGrant and g.businessType is not null " +
                                    "group by g.businessType.id, g.businessType.name " +
                                    "order by sum(g.jobsCount) desc",
                            Object[].class)
                    .setParameter("maxGrant", maxGrant)
                    .setMaxResults(1)
                    .getResultList();

            if (rows.isEmpty()) {
                return Optional.empty();
            }

            Object[] row = rows.get(0);
            String type = (String) row[0];
            Long totalJobs = row[1] != null ? ((Number) row[1]).longValue() : 0L;
            return Optional.of(new BusinessJobsResult(type, totalJobs));
        }
    }

    public List<YearAverageJobs> findAverageJobsByFiscalYear() {
        try (Session session = sessionFactory.openSession()) {
            List<Object[]> rows = session.createQuery(
                            "select g.fiscalYear, avg(g.jobsCount) " +
                                    "from GrantRecord g " +
                                    "where g.fiscalYear is not null " +
                                    "group by g.fiscalYear " +
                                    "order by g.fiscalYear asc",
                            Object[].class)
                    .getResultList();

            return rows.stream()
                    .map(r -> new YearAverageJobs(
                            ((Number) r[0]).intValue(),
                            r[1] != null ? ((Number) r[1]).doubleValue() : 0.0
                    ))
                    .toList();
        }
    }

    public record BusinessJobsResult(String businessType, long totalJobs) {}

    public record YearAverageJobs(int fiscalYear, double averageJobs) {}
}