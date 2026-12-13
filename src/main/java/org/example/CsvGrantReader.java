package org.example;

import com.opencsv.CSVReader;
import org.example.entity.BusinessType;
import org.example.entity.Company;
import org.example.entity.GrantRecord;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.StringReader;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class CsvGrantReader {

    public List<GrantRecord> readFromResources(String resourcePath) {
        InputStream inputStream = getClass().getResourceAsStream(resourcePath);
        if (inputStream == null) {
            throw new IllegalArgumentException("Файл не найден в resources: " + resourcePath);
        }

        List<GrantRecord> result = new ArrayList<>();
        Map<String, BusinessType> businessTypeCache = new HashMap<>();
        Map<String, Company> companyCache = new HashMap<>();

        try (BufferedReader br = new BufferedReader(new InputStreamReader(inputStream, StandardCharsets.UTF_8))) {
            String line;
            boolean isHeader = true;

            while ((line = br.readLine()) != null) {
                if (isHeader) {
                    isHeader = false;
                    continue;
                }
                if (line.isBlank()) {
                    continue;
                }

                String normalizedLine = normalizeCsvLine(line);
                try (CSVReader csvReader = new CSVReader(new StringReader(normalizedLine))) {
                    String[] row = csvReader.readNext();
                    if (row == null || row.length < 6) {
                        continue;
                    }
                    if (isBlank(row[0]) && isBlank(row[2]) && isBlank(row[3]) && isBlank(row[4])) {
                        continue;
                    }

                    String companyName = emptyToNull(row[0]);
                    String streetName = emptyToNull(row[1]);
                    String businessTypeName = emptyToNull(row[4]);

                    Company company = null;
                    if (companyName != null) {
                        String companyKey = companyName + "||" + (streetName != null ? streetName : "");
                        company = companyCache.computeIfAbsent(companyKey, k -> new Company(companyName, streetName));
                    }

                    BusinessType businessType = null;
                    if (businessTypeName != null) {
                        businessType = businessTypeCache.computeIfAbsent(businessTypeName, BusinessType::new);
                    }

                    GrantRecord record = new GrantRecord();
                    record.setCompany(company);
                    record.setBusinessType(businessType);
                    record.setGrantAmount(parseCurrency(row[2]));
                    record.setFiscalYear(parseInt(row[3]));
                    record.setJobsCount(parseInt(row[5]));
                    result.add(record);
                }
            }
        } catch (Exception e) {
            throw new RuntimeException("Ошибка при чтении CSV: " + resourcePath, e);
        }

        return result;
    }

    private String normalizeCsvLine(String line) {
        String trimmed = line.trim();
        if (trimmed.startsWith("\"") && trimmed.endsWith("\"") && trimmed.length() >= 2) {
            trimmed = trimmed.substring(1, trimmed.length() - 1);
            trimmed = trimmed.replace("\"\"", "\"");
        }
        return trimmed;
    }

    private BigDecimal parseCurrency(String raw) {
        String cleaned = emptyToNull(raw);
        if (cleaned == null) {
            return null;
        }
        String digitsAndDot = cleaned.replace("$", "").replace(",", "").trim();
        return new BigDecimal(digitsAndDot);
    }

    private Integer parseInt(String raw) {
        String cleaned = emptyToNull(raw);
        return cleaned == null ? null : Integer.valueOf(cleaned);
    }

    //обрезает лишние пробелы
    private String emptyToNull(String value) {

        return isBlank(value) ? null : value.trim();
    }

    private boolean isBlank(String value) {

        return value == null || value.trim().isEmpty();
    }
}