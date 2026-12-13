package org.example;

import org.example.entity.GrantRecord;
import org.hibernate.Session;
import org.hibernate.Transaction;
import java.io.IOException;
import java.math.BigDecimal;
import java.util.List;

public class Main {
    public static void main(String[] args) {
        try {
            CsvGrantReader reader = new CsvGrantReader();
            List<GrantRecord> records = reader.readFromResources("/grants.csv");

            // Это сохранение данных в SQLite
            Transaction tx = null;
            try (Session session = HibernateUtil.getSessionFactory().openSession()) {
                tx = session.beginTransaction();
                for (GrantRecord record : records) {
                    if (record.getCompany() != null && record.getCompany().getId() == null) {
                        session.persist(record.getCompany());
                    }
                    if (record.getBusinessType() != null && record.getBusinessType().getId() == null) {
                        session.persist(record.getBusinessType());
                    }
                    session.persist(record);
                }
                tx.commit();
            } catch (Exception e) {
                if (tx != null && tx.isActive()) {
                    tx.rollback();
                }
                throw e;
            }

            try (Session session = HibernateUtil.getSessionFactory().openSession()) {
                List<GrantRecord> fromDb = session.createQuery("from GrantRecord", GrantRecord.class).getResultList();
                System.out.println("Записей в SQLite после сохранения: " + fromDb.size());
            }

            // Тут выполняем аналитические запросы к наполненной бд
            GrantAnalyticsRepository analytics = new GrantAnalyticsRepository(HibernateUtil.getSessionFactory());

            analytics.findAverageGrantByType("Salon/Barbershop")
                    .ifPresentOrElse(
                            avg -> System.out.printf("Средний размер гранта для \"Salon/Barbershop\": $%,.2f%n", avg),
                            () -> System.out.println("Записей для \"Salon/Barbershop\" не найдено")
                    );

            analytics.findTopTypeWhereMax(new BigDecimal("55000.00"))
                    .ifPresentOrElse(
                            top -> System.out.printf(
                                    "Тип бизнеса с наибольшим числом рабочих мест при гранте <= $55,000.00: %s (%d рабочих мест)%n",
                                    top.businessType(), top.totalJobs()
                            ),
                            () -> System.out.println("Подходящих записей с грантом <= $55,000.00 не найдено")
                    );

            List<GrantAnalyticsRepository.YearAverageJobs> avgJobsByYear = analytics.findAverageJobsByFiscalYear();
            avgJobsByYear.forEach(y ->
                    System.out.printf("Фискальный год %d: среднее число рабочих мест = %.2f%n", y.fiscalYear(), y.averageJobs())
            );

            if (!avgJobsByYear.isEmpty()) {
                JobsChartBuilder chartBuilder = new JobsChartBuilder();
                var chart = chartBuilder.createAverageJobsByYearChart(avgJobsByYear);
                chartBuilder.showChartInWindow(chart);
                chartBuilder.saveChartAsPng(chart, "avg_jobs_by_year.png", 800, 500);
            }

        } catch (IOException e) {
            throw new RuntimeException(e);
        } finally {
            HibernateUtil.shutdown();
        }
    }
}