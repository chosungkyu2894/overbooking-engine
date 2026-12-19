package com.overbooking.engine.flight.controller;

import com.overbooking.engine.common.error.BusinessException;
import com.overbooking.engine.common.error.ErrorCode;
import com.overbooking.engine.flight.domain.FlightStatus;
import com.overbooking.engine.flight.dto.FlightCreateRequest;
import com.overbooking.engine.flight.dto.FlightResponse;
import com.overbooking.engine.flight.dto.FlightSearchRequest;
import com.overbooking.engine.flight.service.FlightService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(FlightController.class)
class FlightControllerTest {

    private static final LocalDateTime DEPARTURE = LocalDateTime.of(2027, 1, 10, 9, 0);

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private FlightService flightService;

    private static FlightResponse flightResponse(Long id, String flightNumber, LocalDateTime departureAt) {
        return new FlightResponse(id, flightNumber, "ICN", "CJU",
                departureAt, departureAt.plusMinutes(70), 180, 198, 0, FlightStatus.SCHEDULED);
    }

    @Nested
    @DisplayName("항공편 등록 POST /api/admin/flights")
    class Create {

        private static final String VALID_BODY = """
                {
                  "flightNumber": "KE1201",
                  "origin": "ICN",
                  "destination": "CJU",
                  "departureAt": "2027-01-10T09:00:00",
                  "arrivalAt": "2027-01-10T10:10:00",
                  "capacity": 180
                }
                """;

        @Test
        @DisplayName("정상 요청이면 201과 Location 헤더, 등록된 항공편을 돌려준다")
        void created() throws Exception {
            given(flightService.create(any(FlightCreateRequest.class)))
                    .willReturn(flightResponse(1L, "KE1201", DEPARTURE));

            mockMvc.perform(post("/api/admin/flights")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(VALID_BODY))
                    .andExpect(status().isCreated())
                    .andExpect(header().string("Location", "/api/flights/1"))
                    .andExpect(jsonPath("$.id").value(1))
                    .andExpect(jsonPath("$.bookingLimit").value(198))
                    .andExpect(jsonPath("$.status").value("SCHEDULED"));
        }

        @Test
        @DisplayName("입력 형식이 틀리면 400과 틀린 칸 목록을 돌려주고, 서비스는 호출하지 않는다")
        void invalidInput() throws Exception {
            String body = """
                    {
                      "flightNumber": "KE1201",
                      "origin": "icn",
                      "destination": "CJU",
                      "departureAt": "2027-01-10T09:00:00",
                      "arrivalAt": "2027-01-10T10:10:00",
                      "capacity": 0
                    }
                    """;

            mockMvc.perform(post("/api/admin/flights")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(body))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("INVALID_INPUT"))
                    .andExpect(jsonPath("$.errors.length()").value(2))
                    .andExpect(jsonPath("$.errors[?(@.field == 'origin')]").exists())
                    .andExpect(jsonPath("$.errors[?(@.field == 'capacity')]").exists());

            verify(flightService, never()).create(any());
        }

        @Test
        @DisplayName("날짜를 해석할 수 없으면 400을 돌려준다")
        void unreadableBody() throws Exception {
            String body = VALID_BODY.replace("2027-01-10T09:00:00", "내일");

            mockMvc.perform(post("/api/admin/flights")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(body))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("INVALID_INPUT"))
                    .andExpect(jsonPath("$.message").value("요청 본문의 형식이 올바르지 않습니다."));
        }

        @Test
        @DisplayName("같은 편명·출발 시각이 이미 있으면 409를 돌려준다")
        void duplicate() throws Exception {
            given(flightService.create(any(FlightCreateRequest.class)))
                    .willThrow(new BusinessException(ErrorCode.DUPLICATE_FLIGHT));

            mockMvc.perform(post("/api/admin/flights")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(VALID_BODY))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.code").value("DUPLICATE_FLIGHT"));
        }

        @Test
        @DisplayName("엔티티 규칙(도착 > 출발)을 어기면 400과 엔티티의 메시지를 돌려준다")
        void entityRuleViolation() throws Exception {
            given(flightService.create(any(FlightCreateRequest.class)))
                    .willThrow(new IllegalArgumentException("도착 시각은 출발 시각보다 늦어야 합니다."));

            mockMvc.perform(post("/api/admin/flights")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(VALID_BODY))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("INVALID_INPUT"))
                    .andExpect(jsonPath("$.message").value("도착 시각은 출발 시각보다 늦어야 합니다."));
        }
    }

    @Nested
    @DisplayName("항공편 단건 조회 GET /api/flights/{id}")
    class Get {

        @Test
        @DisplayName("있으면 200과 항공편을 돌려준다")
        void found() throws Exception {
            given(flightService.get(1L)).willReturn(flightResponse(1L, "KE1201", DEPARTURE));

            mockMvc.perform(get("/api/flights/1"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.flightNumber").value("KE1201"))
                    .andExpect(jsonPath("$.departureAt").value("2027-01-10T09:00:00"));
        }

        @Test
        @DisplayName("없으면 404를 돌려준다")
        void notFound() throws Exception {
            given(flightService.get(999L)).willThrow(new BusinessException(ErrorCode.FLIGHT_NOT_FOUND));

            mockMvc.perform(get("/api/flights/999"))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value("FLIGHT_NOT_FOUND"));
        }
    }

    @Nested
    @DisplayName("항공편 검색 GET /api/flights")
    class Search {

        @Test
        @DisplayName("쿼리 파라미터를 검색 조건으로 묶어 서비스에 넘기고, 결과 목록을 돌려준다")
        void search() throws Exception {
            FlightSearchRequest condition = new FlightSearchRequest("ICN", "CJU", LocalDate.of(2027, 1, 10));
            given(flightService.search(condition)).willReturn(List.of(
                    flightResponse(4L, "KE1207", DEPARTURE.withHour(7)),
                    flightResponse(1L, "KE1201", DEPARTURE)));

            mockMvc.perform(get("/api/flights")
                            .param("origin", "ICN")
                            .param("destination", "CJU")
                            .param("date", "2027-01-10"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.length()").value(2))
                    .andExpect(jsonPath("$[0].flightNumber").value("KE1207"))
                    .andExpect(jsonPath("$[1].flightNumber").value("KE1201"));
        }

        @Test
        @DisplayName("날짜가 없으면 400을 돌려준다")
        void missingDate() throws Exception {
            mockMvc.perform(get("/api/flights")
                            .param("origin", "ICN")
                            .param("destination", "CJU"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errors[0].field").value("date"));

            verify(flightService, never()).search(any());
        }

        @Test
        @DisplayName("날짜 형식이 틀리면 내부 메시지 대신 '형식이 올바르지 않습니다.'를 돌려준다")
        void invalidDateFormat() throws Exception {
            mockMvc.perform(get("/api/flights")
                            .param("origin", "ICN")
                            .param("destination", "CJU")
                            .param("date", "tomorrow"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errors[0].field").value("date"))
                    .andExpect(jsonPath("$.errors[0].reason").value("형식이 올바르지 않습니다."));
        }
    }
}
