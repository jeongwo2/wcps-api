package com.ruda.wcp.module.operation.batch.service;

import java.io.ByteArrayInputStream;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDate;
import java.time.Year;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashSet;
import java.util.Set;
import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

import com.ruda.wcp.module.operation.batch.mapper.BatchJobMapper;
import com.ruda.wcp.global.validation.YesNo;

@Service
public class HolidaySyncService {
    private final BatchJobMapper mapper;
    private final TransactionTemplate transaction;
    private final String serviceKey;
    private final HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();

    public HolidaySyncService(BatchJobMapper mapper, TransactionTemplate transaction,
            @Value("${WCP_HOLIDAY_SERVICE_KEY:}") String serviceKey) {
        this.mapper = mapper;
        this.transaction = transaction;
        this.serviceKey = serviceKey;
    }

    public String synchronize(String operator) {
        if (serviceKey.isBlank()) throw new IllegalStateException("공휴일 API 인증키가 설정되지 않았습니다.");
        Set<Holiday> holidays = new LinkedHashSet<>();
        int year = Year.now().getValue();
        try {
            for (int y = year; y <= year + 1; y++) {
                for (int m = 1; m <= 12; m++) holidays.addAll(fetchMonth(y, m));
            }
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("공휴일 조회가 중단되었습니다.");
        } catch (Exception ex) {
            throw new IllegalStateException("특일 정보 조회 또는 응답 검증에 실패했습니다.");
        }
        Integer inserted = transaction.execute(status -> {
            int count = 0;
            for (Holiday holiday : holidays) count += mapper.insertLegalHoliday(holiday.date(), holiday.name(), operator);
            return count;
        });
        return "법정 공휴일 동기화 완료: 조회 " + holidays.size() + "건, 신규 " + inserted + "건";
    }

    private Set<Holiday> fetchMonth(int year, int month) throws Exception {
        String query = "?serviceKey=" + URLEncoder.encode(serviceKey, StandardCharsets.UTF_8)
                + "&solYear=" + year + "&solMonth=" + String.format("%02d", month) + "&numOfRows=100&pageNo=1";
        HttpRequest request = HttpRequest.newBuilder(URI.create(
                "https://apis.data.go.kr/B090041/openapi/service/SpcdeInfoService/getRestDeInfo" + query))
                .timeout(Duration.ofSeconds(15)).GET().build();
        HttpResponse<byte[]> response = client.send(request, HttpResponse.BodyHandlers.ofByteArray());
        if (response.statusCode() != 200) throw new IllegalStateException("HTTP error");
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        factory.setFeature("http://xml.org/sax/features/external-general-entities", false);
        factory.setFeature("http://xml.org/sax/features/external-parameter-entities", false);
        factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_DTD, "");
        factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "");
        Element root = factory.newDocumentBuilder().parse(new ByteArrayInputStream(response.body())).getDocumentElement();
        if (!"00".equals(text(root, "resultCode"))) throw new IllegalStateException("API error");
        int total = Integer.parseInt(text(root, "totalCount"));
        NodeList items = root.getElementsByTagName("item");
        if (total != items.getLength()) throw new IllegalStateException("Incomplete response");
        Set<Holiday> result = new LinkedHashSet<>();
        for (int i = 0; i < items.getLength(); i++) {
            Element item = (Element) items.item(i);
            if (!YesNo.Y.equals(text(item, "isHoliday"))) continue;
            LocalDate date = LocalDate.parse(text(item, "locdate"), DateTimeFormatter.BASIC_ISO_DATE);
            String name = text(item, "dateName");
            if (date.getYear() != year || date.getMonthValue() != month || name.isBlank() || name.length() > 100)
                throw new IllegalStateException("Invalid holiday");
            result.add(new Holiday(date, name));
        }
        return result;
    }

    private static String text(Element element, String name) {
        NodeList values = element.getElementsByTagName(name);
        if (values.getLength() != 1) throw new IllegalStateException("Missing response field");
        return values.item(0).getTextContent().trim();
    }

    private record Holiday(LocalDate date, String name) { }
}
