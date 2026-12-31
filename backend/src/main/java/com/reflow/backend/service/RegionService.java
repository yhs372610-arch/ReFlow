package com.reflow.backend.service;

import com.reflow.backend.dto.RegionDetailResponse;
import com.reflow.backend.dto.RegionResponse;
import com.reflow.backend.entity.AnnualWaste;
import com.reflow.backend.entity.MonthlyWaste;
import com.reflow.backend.entity.Region;
import com.reflow.backend.entity.WasteType;
import com.reflow.backend.exception.RegionNotFoundException;
import com.reflow.backend.repository.AnnualWasteRepository;
import com.reflow.backend.repository.MonthlyWasteRepository;
import com.reflow.backend.repository.RegionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;

// 부산 구·군과 김해시의 폐기물 자료를 조회한다.
@Service
@Transactional(readOnly = true)
public class RegionService {

    private final RegionRepository regionRepository;
    private final AnnualWasteRepository annualWasteRepository;
    private final MonthlyWasteRepository monthlyWasteRepository;

    public RegionService(RegionRepository regionRepository,
                         AnnualWasteRepository annualWasteRepository,
                         MonthlyWasteRepository monthlyWasteRepository) {
        this.regionRepository = regionRepository;
        this.annualWasteRepository = annualWasteRepository;
        this.monthlyWasteRepository = monthlyWasteRepository;
    }

    public List<RegionResponse> getRegions() {
        return regionRepository.findAllByOrderByCode().stream().map(this::toRegion).toList();
    }

    public RegionDetailResponse getDetail(String code) {
        Region region = regionRepository.findById(code).orElseThrow(RegionNotFoundException::new);
        List<RegionDetailResponse.Annual> annual = annualWasteRepository.findByRegionCodeOrderByWasteYear(code)
                .stream().map(this::toAnnual).toList();
        return new RegionDetailResponse(toRegion(region), annual,
                toMonthly(monthlyWasteRepository.findByRegionCodeOrderByWasteMonth(code)));
    }

    private RegionResponse toRegion(Region region) {
        return new RegionResponse(region.getCode(), region.getProvince(), region.getDistrict());
    }

    private RegionDetailResponse.Annual toAnnual(AnnualWaste waste) {
        return new RegionDetailResponse.Annual(waste.getWasteYear(), waste.getTotalTon(), waste.getMixedTon(),
                toPercent(waste.getMixedBurnableTon(), waste.getMixedTon()),
                waste.getRecyclableTon(), waste.getFoodTon());
    }

    private BigDecimal toPercent(BigDecimal part, BigDecimal whole) {
        if (whole.signum() == 0) {
            return null;
        }
        return part.multiply(BigDecimal.valueOf(100)).divide(whole, 1, RoundingMode.HALF_UP);
    }

    // 종류별로 나누고, 자료가 없는 종류는 넣지 않는다.
    private List<RegionDetailResponse.Monthly> toMonthly(List<MonthlyWaste> wastes) {
        List<RegionDetailResponse.Monthly> result = new ArrayList<>();
        for (WasteType type : WasteType.values()) {
            List<RegionDetailResponse.Amount> records = wastes.stream()
                    .filter(waste -> waste.getWasteType() == type)
                    .map(waste -> new RegionDetailResponse.Amount(
                            YearMonth.from(waste.getWasteMonth()).toString(), waste.getAmountTon()))
                    .toList();
            if (!records.isEmpty()) {
                result.add(new RegionDetailResponse.Monthly(type, records));
            }
        }
        return result;
    }
}
