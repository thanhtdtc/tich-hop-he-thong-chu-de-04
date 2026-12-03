package com.ptit.integration.portal.service;

import com.ptit.integration.portal.dto.*;
import com.ptit.integration.portal.exception.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.NestedExceptionUtils;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

@Service
public class PortalService {
    private static final Logger log = LoggerFactory.getLogger(PortalService.class);
    private static final Pattern ID = Pattern.compile("^B\\d{2}DC[A-Z]{2}\\d{3}$");

    private final WebClient academic;
    private final WebClient finance;

    public PortalService(@Qualifier("academicClient") WebClient academic,
            @Qualifier("financeClient") WebClient finance) {
        this.academic = academic;
        this.finance = finance;
    }

    public SummaryResponse summary(String id) {
        // 0. Kiểm tra đầu vào: sai thì dừng ngay, không gọi API nào
        if (!ID.matcher(id).matches())
            throw new BadRequestException("Mã sinh viên sai định dạng");

        // 1. Academic: dữ liệu THIẾT YẾU, lỗi thì báo lỗi
        long t0 = System.currentTimeMillis();
        StudentDto student;
        try {
            student = academic.get().uri("/api/students/{id}", id)
                    .retrieve().bodyToMono(StudentDto.class).block();
            log.info("[Portal] GET academic /api/students/{} -> 200 ({} ms)",
                    id, System.currentTimeMillis() - t0);
        } catch (WebClientResponseException.NotFound e) {
            throw new NotFoundException("Không tìm thấy sinh viên " + id);
        } catch (Exception e) {
            log.warn("[Portal] GET academic /api/students/{} -> LỖI {} ({} ms)", id,
                    NestedExceptionUtils.getMostSpecificCause(e).getClass().getSimpleName(),
                    System.currentTimeMillis() - t0);
            throw new ServiceUnavailableException("Hệ thống đào tạo không phản hồi");
        }

        // 2. Finance: dữ liệu BỔ SUNG, lỗi thì chỉ cảnh báo
        List<String> warnings = new ArrayList<>();
        List<TuitionDto> tuitions = null;
        long t1 = System.currentTimeMillis();
        try {
            tuitions = finance.get().uri("/api/tuitions/{id}", id)
                    .retrieve().bodyToFlux(TuitionDto.class).collectList().block();
            log.info("[Portal] GET finance /api/tuitions/{} -> 200 ({} ms)",
                    id, System.currentTimeMillis() - t1);
        } catch (WebClientResponseException.NotFound e) {
            warnings.add("Sinh viên chưa có khoản học phí");
        } catch (Exception e) {
            log.warn("[Portal] GET finance /api/tuitions/{} -> LỖI {} ({} ms)", id,
                    NestedExceptionUtils.getMostSpecificCause(e).getClass().getSimpleName(),
                    System.currentTimeMillis() - t1);
            warnings.add("Không lấy được học phí: Finance API không phản hồi");
        }

        return new SummaryResponse(student, tuitions, warnings);
    }
}